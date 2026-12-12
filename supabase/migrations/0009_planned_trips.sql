-- T-017: planned routes (pre-trip sketch). Private to the owner (no sharing yet).
-- Apply via `scripts/db.sh apply` or paste into the Supabase SQL Editor. Idempotent.

create table if not exists public.planned_trips (
  id         uuid primary key default gen_random_uuid(),
  user_id    uuid references public.profiles(id) on delete cascade not null default auth.uid(),
  title      text,
  route      geography(LineString, 4326) not null,
  created_at timestamptz not null default now()
);
create index if not exists planned_trips_user_id_idx on public.planned_trips (user_id, created_at desc);

alter table public.planned_trips enable row level security;
drop policy if exists "planned_trips_own" on public.planned_trips;
create policy "planned_trips_own" on public.planned_trips
  for all using (auth.uid() = user_id) with check (auth.uid() = user_id);

grant select, insert, update, delete on public.planned_trips to authenticated, service_role;

-- A recorded trip may follow a plan; deleting the plan keeps the trip.
alter table public.trips
  add column if not exists planned_trip_id uuid references public.planned_trips(id) on delete set null;
