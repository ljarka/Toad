-- 0010: move PostGIS out of `public`, which the Data API exposes.
-- public.spatial_ref_sys is owned by supabase_admin, so RLS cannot be enabled on it and the
-- anon/authenticated write grants cannot be revoked. PostGIS does not support SET SCHEMA, so it
-- is dropped and re-created. Geography columns are held as hex EWKB text meanwhile.
-- One DO block = one transaction: any failure leaves the database as it was.
-- No-op once PostGIS is outside `public`.
do $migration$
declare
  geo_signature constant text := $q$
    select md5(coalesce(string_agg(row_sig, ',' order by row_sig), '')) from (
      select 'p' || id || ':' || location::text as row_sig from public.mushroom_photos
      union all
      select 't' || id || ':' || coalesce(route::text, '-') || ':' || coalesce(car_location::text, '-')
        from public.trips
      union all
      select 'l' || id || ':' || route::text from public.planned_trips
    ) s
  $q$;
  before_sig text;
  after_sig text;
begin
  if not exists (
    select 1 from pg_extension e join pg_namespace n on n.oid = e.extnamespace
    where e.extname = 'postgis' and n.nspname = 'public'
  ) then
    return;
  end if;

  lock table public.mushroom_photos, public.trips, public.planned_trips in access exclusive mode;
  execute geo_signature into before_sig;

  drop index if exists public.mushroom_photos_location_gix;
  alter table public.mushroom_photos alter column location type text using location::text;
  alter table public.trips
    alter column route type text using route::text,
    alter column car_location type text using car_location::text;
  alter table public.planned_trips alter column route type text using route::text;

  -- No CASCADE on purpose: this fails if anything still depends on PostGIS.
  drop extension postgis;
  create extension postgis with schema extensions;

  alter table public.mushroom_photos
    alter column location type extensions.geography(Point, 4326) using location::extensions.geography;
  alter table public.trips
    alter column route type extensions.geography(LineString, 4326) using route::extensions.geography,
    alter column car_location type extensions.geography(Point, 4326) using car_location::extensions.geography;
  alter table public.planned_trips
    alter column route type extensions.geography(LineString, 4326) using route::extensions.geography;
  create index mushroom_photos_location_gix on public.mushroom_photos using gist (location);

  execute geo_signature into after_sig;
  if after_sig is distinct from before_sig then
    raise exception 'geography data changed during the PostGIS move';
  end if;

  -- Leftover of the interim write guard; its trigger went away with the old spatial_ref_sys.
  drop function if exists public.toad_guard_spatial_ref_sys();
end
$migration$;

notify pgrst, 'reload schema';
