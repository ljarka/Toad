-- Repair "violates foreign key constraint" on mushroom_photos inserts (photo upload, T-009).
-- Two possible causes, check the constraint name in the error:
--   * mushroom_photos_user_id_fkey    -> profiles row missing for the signed-in user
--                                        (0002 trigger never applied, or account predates it).
--                                        Fixed by sections 1+2 below.
--   * mushroom_photos_species_id_fkey -> species table empty (0003 not applied) while a species
--                                        tag is selected. Re-run 0003 (idempotent) in that case.
--
-- Diagnostics:
--   select count(*) from public.profiles;
--   select count(*) from public.species;
--   select id, email, created_at from auth.users order by created_at desc limit 5;

-- 1. (Re)create the signup trigger exactly as in 0002_auth_trigger.sql.
create or replace function public.handle_new_user()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
declare
  desired_username text;
begin
  desired_username := coalesce(
    nullif(trim(new.raw_user_meta_data->>'username'), ''),
    split_part(new.email, '@', 1)
  );

  insert into public.profiles (id, username)
  values (new.id, desired_username)
  on conflict (id) do nothing;

  return new;
end;
$$;

drop trigger if exists on_auth_user_created on auth.users;
create trigger on_auth_user_created
  after insert on auth.users
  for each row execute procedure public.handle_new_user();

-- 2. Backfill profiles for accounts that already exist (signup with "Confirm email"
--    never wrote a profile client-side; without the trigger none was created server-side).
--    Username falls back to the e-mail prefix, suffixed when already taken (unique constraint).
insert into public.profiles (id, username)
select
  u.id,
  case
    when exists (select 1 from public.profiles p where p.username = base.desired)
    then base.desired || '_' || substr(u.id::text, 1, 4)
    else base.desired
  end
from auth.users u
cross join lateral (
  select coalesce(
    nullif(trim(u.raw_user_meta_data->>'username'), ''),
    split_part(u.email, '@', 1)
  ) as desired
) base
on conflict (id) do nothing;
