-- T-015: photos attached to a trip, for the trip map pins + photo strip.
-- Mirrors photos_in_bbox (T-010) but filtered by trip_id; security invoker so the
-- mushroom_photos RLS split (public or own) still applies.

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
    st_y(p.location::geometry) as lat,
    st_x(p.location::geometry) as lon,
    p.storage_path,
    p.caption,
    p.species_id,
    s.name_pl as species_name_pl,
    pr.username,
    p.taken_at
  from public.mushroom_photos p
  left join public.species s on s.id = p.species_id
  left join public.profiles pr on pr.id = p.user_id
  where p.trip_id = trip
  order by p.taken_at asc;
$$;
