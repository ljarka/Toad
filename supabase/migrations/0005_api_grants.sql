-- Fix "permission denied for table mushroom_photos" (Postgres 42501) on photo upload / trip save.
-- Symptom: INSERT as `authenticated` (or `anon`) fails with "permission denied for table ...",
-- which means the API roles lack table GRANTs (RLS violations read differently:
-- "new row violates row-level security policy ...").
-- Cause: tables were created by a role without Supabase's default privileges for postgres,
-- so anon/authenticated never received grants. Apply in the Supabase SQL Editor.

-- 1. Explicit privileges on everything that exists today.
grant usage on schema public to anon, authenticated, service_role;
grant select on all tables in schema public to anon, authenticated, service_role;
grant insert, update, delete on all tables in schema public to authenticated, service_role;
grant usage, select on all sequences in schema public to authenticated, service_role;
-- Only functions we own (PostGIS functions belong to other roles; blanket GRANT warns).
do $$
declare r record;
begin
  for r in
    select p.oid::regprocedure as fn
    from pg_proc p join pg_namespace n on n.oid = p.pronamespace
    where n.nspname = 'public'
      and p.proowner = (select oid from pg_roles where rolname = current_user)
  loop
    execute format('grant execute on function %s to anon, authenticated, service_role', r.fn);
  end loop;
end $$;

-- 2. Same for future objects created by the current role.
alter default privileges in schema public grant select on tables to anon, authenticated, service_role;
alter default privileges in schema public grant insert, update, delete on tables to authenticated, service_role;
alter default privileges in schema public grant usage, select on sequences to authenticated, service_role;
alter default privileges in schema public grant execute on functions to anon, authenticated, service_role;

-- Diagnostics (run separately if the error persists):
--   select tablename, tableowner from pg_tables where schemaname = 'public';
--   select grantee, privilege_type from information_schema.role_table_grants
--    where table_schema = 'public' and table_name = 'mushroom_photos';
-- If tableowner is not postgres, re-run section 1 logged in as that owner (or add
-- `alter default privileges for role <owner> in schema public ...` equivalents).
