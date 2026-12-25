-- 0011: hide exact find locations and private photo files (ADR 0009).
-- * mushroom_photos.location now holds only a blurred point; the exact one moves to
--   photo_locations, readable by the photo's owner alone.
-- * The mushroom-photos bucket becomes private; a file is readable by its owner, or by anyone
--   when it belongs to a public photo.
-- ORDER MATTERS: app versions up to v0.8.0 load images from the public bucket URL and show no
-- photos once this is applied. Install a build with authenticated image loading first.
-- Idempotent. Not reversible by re-running older migrations.

begin;

-- 1. Exact locations, owner-only. Written solely by the trigger below.
-- The FK is deferred because the trigger runs before the photo row itself is inserted.
create table if not exists public.photo_locations (
  photo_id uuid primary key
    references public.mushroom_photos(id) on delete cascade deferrable initially deferred,
  location extensions.geography(Point, 4326) not null
);

alter table public.photo_locations enable row level security;
drop policy if exists "photo_locations_owner_read" on public.photo_locations;
create policy "photo_locations_owner_read" on public.photo_locations
  for select using (
    exists (
      select 1 from public.mushroom_photos p
      where p.id = photo_id and p.user_id = auth.uid()
    )
  );
revoke all on public.photo_locations from anon, authenticated;
grant select on public.photo_locations to anon, authenticated;
grant all on public.photo_locations to service_role;

-- 2. Blur: a random point inside the grid cell that contains the find (0.2 deg lat x 0.3 deg lon,
-- about 22 x 20 km in Poland). The point depends on nothing but the cell, so averaging many photos
-- from one spot reveals only the cell. Random rather than the cell centre so pins do not stack.
create or replace function public.blur_photo_location()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
declare
  lat double precision := extensions.st_y(new.location::extensions.geometry);
  lon double precision := extensions.st_x(new.location::extensions.geometry);
begin
  if tg_op = 'INSERT' then
    -- DO NOTHING: this runs before RLS and conflict checks, so an insert that reuses somebody
    -- else's photo id must not be able to overwrite their exact location.
    insert into public.photo_locations (photo_id, location) values (new.id, new.location)
    on conflict (photo_id) do nothing;
  else
    insert into public.photo_locations (photo_id, location) values (new.id, new.location)
    on conflict (photo_id) do update set location = excluded.location;
  end if;

  new.location := extensions.st_setsrid(
    extensions.st_makepoint(
      least((floor(lon / 0.3) + random()) * 0.3, 180),
      least((floor(lat / 0.2) + random()) * 0.2, 90)
    ),
    4326
  )::extensions.geography;
  return new;
end;
$$;
revoke all on function public.blur_photo_location() from public, anon, authenticated;

drop trigger if exists mushroom_photos_blur_location on public.mushroom_photos;
create trigger mushroom_photos_blur_location
  before insert or update of location on public.mushroom_photos
  for each row execute function public.blur_photo_location();

-- 3. Existing photos: fire the trigger once for every row not split yet.
update public.mushroom_photos p set location = p.location
where not exists (select 1 from public.photo_locations l where l.photo_id = p.id);

-- 4. Map RPCs: the owner gets the exact point (photo_locations RLS), everyone else the blurred one.
-- Same signatures as 0003 / 0008.
create or replace function public.photos_in_bbox(
  sw_lon double precision,
  sw_lat double precision,
  ne_lon double precision,
  ne_lat double precision
)
returns table (
  id uuid,
  lat double precision,
  lon double precision,
  storage_path text,
  caption text,
  species_id int,
  species_name_pl text,
  username text,
  taken_at timestamptz
)
language sql
stable
security invoker
set search_path = public, extensions
as $$
  select
    p.id,
    st_y(coalesce(l.location, p.location)::geometry) as lat,
    st_x(coalesce(l.location, p.location)::geometry) as lon,
    p.storage_path,
    p.caption,
    p.species_id,
    s.name_pl as species_name_pl,
    pr.username,
    p.taken_at
  from public.mushroom_photos p
  left join public.photo_locations l on l.photo_id = p.id
  left join public.species s on s.id = p.species_id
  left join public.profiles pr on pr.id = p.user_id
  where p.is_public = true
    and coalesce(l.location, p.location)
      && st_makeenvelope(sw_lon, sw_lat, ne_lon, ne_lat, 4326)::geography
  order by p.taken_at desc
  limit 500;
$$;

create or replace function public.photos_for_trip(trip uuid)
returns table (
  id uuid,
  lat double precision,
  lon double precision,
  storage_path text,
  caption text,
  species_id int,
  species_name_pl text,
  username text,
  taken_at timestamptz
)
language sql
stable
security invoker
set search_path = public, extensions
as $$
  select
    p.id,
    st_y(coalesce(l.location, p.location)::geometry) as lat,
    st_x(coalesce(l.location, p.location)::geometry) as lon,
    p.storage_path,
    p.caption,
    p.species_id,
    s.name_pl as species_name_pl,
    pr.username,
    p.taken_at
  from public.mushroom_photos p
  left join public.photo_locations l on l.photo_id = p.id
  left join public.species s on s.id = p.species_id
  left join public.profiles pr on pr.id = p.user_id
  where p.trip_id = trip
  order by p.taken_at asc;
$$;

-- 5. Files: private bucket, read access follows the photo row.
-- storage_path is client-supplied, so the row must also belong to the owner of the folder;
-- otherwise anyone could publish a row pointing at somebody else's private file.
create index if not exists mushroom_photos_storage_path_idx on public.mushroom_photos (storage_path);

drop policy if exists "mushroom_photos_storage_public_read" on storage.objects;
drop policy if exists "mushroom_photos_storage_read_public_or_own" on storage.objects;
create policy "mushroom_photos_storage_read_public_or_own" on storage.objects
  for select using (
    bucket_id = 'mushroom-photos'
    and (
      auth.uid()::text = (storage.foldername(name))[1]
      or exists (
        select 1 from public.mushroom_photos p
        where p.is_public
          and p.storage_path = regexp_replace(objects.name, '_thumb\.jpg$', '.jpg')
          and p.user_id::text = (storage.foldername(objects.name))[1]
      )
    )
  );
update storage.buckets set public = false where id = 'mushroom-photos';

commit;

notify pgrst, 'reload schema';
