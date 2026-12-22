#!/usr/bin/env zsh
# Toad — direct Supabase Postgres maintenance (migrations, diagnostics, test-account confirmation).
#
# Credential: connection string in local.properties as `supabase.db_url` (gitignored),
# or env TOAD_DB_URL. Get it from Supabase dashboard -> Connect -> "Session pooler"
# (port 5432), e.g. postgresql://postgres.<ref>:<password>@aws-0-<region>.pooler.supabase.com:5432/postgres
#
# Usage:
#   scripts/db.sh apply                 # idempotent schema repair: 0001 if fresh, then 0002-0010 + policies
#   scripts/db.sh query "SQL"           # ad-hoc diagnostics
#   scripts/db.sh confirm-user EMAIL    # mark a registered account's e-mail confirmed (dev only)
set -euo pipefail
cd "$(dirname "$0")/.."

PSQL="$(command -v psql || echo /opt/homebrew/opt/libpq/bin/psql)"
[[ -x "$PSQL" ]] || { echo "psql missing: brew install libpq" >&2; exit 1; }

url="${TOAD_DB_URL:-}"
if [[ -z "$url" && -f local.properties ]]; then
  url="$(sed -n 's/^supabase\.db_url=//p' local.properties | head -1)"
fi
[[ -n "$url" ]] || { echo "Set supabase.db_url in local.properties (or TOAD_DB_URL)" >&2; exit 1; }

run() { "$PSQL" "$url" -X -q -v ON_ERROR_STOP=1 "$@"; }

cmd="${1:-apply}"
case "$cmd" in
  apply)
    fresh="$(run -tAc "select (to_regclass('public.mushroom_photos') is null)::int")"
    if [[ "$fresh" == "1" ]]; then
      echo "== 0001 (fresh schema)"
      run -f supabase/migrations/0001_initial_schema.sql
    else
      echo "== 0001 skipped (tables exist); ensuring policies below"
    fi
    for m in 0002_auth_trigger 0003_species_sync_and_map_rpc 0004_trip_distance 0005_api_grants 0006_repair_profiles 0007_realtime_publication 0008_photos_for_trip_rpc 0009_planned_trips 0010_move_postgis_to_extensions; do
      echo "== $m"
      run -f "supabase/migrations/$m.sql"
    done
    echo "== ensure RLS policies + storage bucket (idempotent)"
    run <<'SQL'
      drop policy if exists profiles_public_read on public.profiles;
      create policy profiles_public_read on public.profiles for select using (true);
      drop policy if exists profiles_own_write on public.profiles;
      create policy profiles_own_write on public.profiles for all using (auth.uid() = id) with check (auth.uid() = id);
      drop policy if exists species_public_read on public.species;
      create policy species_public_read on public.species for select using (true);
      drop policy if exists trips_read_public_or_own on public.trips;
      create policy trips_read_public_or_own on public.trips for select using (is_public = true or auth.uid() = user_id);
      drop policy if exists trips_own_write on public.trips;
      create policy trips_own_write on public.trips for all using (auth.uid() = user_id) with check (auth.uid() = user_id);
      drop policy if exists mushroom_photos_read_public_or_own on public.mushroom_photos;
      create policy mushroom_photos_read_public_or_own on public.mushroom_photos for select using (is_public = true or auth.uid() = user_id);
      drop policy if exists mushroom_photos_own_write on public.mushroom_photos;
      create policy mushroom_photos_own_write on public.mushroom_photos for all using (auth.uid() = user_id) with check (auth.uid() = user_id);
      insert into storage.buckets (id, name, public) values ('mushroom-photos', 'mushroom-photos', true)
        on conflict (id) do nothing;
      drop policy if exists mushroom_photos_storage_owner_upload on storage.objects;
      create policy mushroom_photos_storage_owner_upload on storage.objects for insert
        with check (bucket_id = 'mushroom-photos' and auth.uid()::text = (storage.foldername(name))[1]);
      drop policy if exists mushroom_photos_storage_owner_delete on storage.objects;
      create policy mushroom_photos_storage_owner_delete on storage.objects for delete
        using (bucket_id = 'mushroom-photos' and auth.uid()::text = (storage.foldername(name))[1]);
      drop policy if exists mushroom_photos_storage_public_read on storage.objects;
      create policy mushroom_photos_storage_public_read on storage.objects for select
        using (bucket_id = 'mushroom-photos');
SQL
    echo "== verify"
    run -c "select
        (select count(*) from public.species) as species,
        (select count(*) from public.profiles) as profiles,
        (select count(*) from pg_trigger where tgrelid = 'auth.users'::regclass and not tgisinternal) as auth_triggers,
        (select count(*) from information_schema.role_table_grants
          where table_schema = 'public' and table_name = 'mushroom_photos'
            and grantee = 'authenticated' and privilege_type = 'INSERT') as auth_insert_grant;"
    echo "apply: OK"
    ;;
  query)
    run -c "${2:?usage: scripts/db.sh query \"SQL\"}"
    ;;
  confirm-user)
    email="${2:?usage: scripts/db.sh confirm-user EMAIL}"
    run -c "update auth.users set email_confirmed_at = now()
            where email = :'email' and email_confirmed_at is null" -v email="$email"
    echo "confirm-user: OK ($email)"
    ;;
  create-test-user)
    # Dev-only: seed a confirmed account directly (bypasses e-mail rate limits).
    # The on_auth_user_created trigger creates the profiles row.
    email="${2:?usage: scripts/db.sh create-test-user EMAIL USERNAME PASSWORD}"
    username="${3:?username}"
    password="${4:?password}"
    run -v email="$email" -v username="$username" -v password="$password" <<'SQL'
      insert into auth.users (
        id, instance_id, aud, role, email, encrypted_password, email_confirmed_at,
        raw_app_meta_data, raw_user_meta_data, created_at, updated_at,
        confirmation_token, recovery_token, email_change_token_new, email_change,
        email_change_token_current, reauthentication_token, phone, phone_change,
        phone_change_token, email_change_confirm_status, is_sso_user
      )
      select
        gen_random_uuid(), '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated',
        :'email', extensions.crypt(:'password', extensions.gen_salt('bf')), now(),
        '{"provider":"email","providers":["email"]}'::jsonb,
        jsonb_build_object('username', :'username'), now(), now(),
        '', '', '', '', '', '', '', '', '', 0, false
      where not exists (select 1 from auth.users where email = :'email');
SQL
    echo "create-test-user: OK ($email)"
    ;;
  *)
    echo "usage: scripts/db.sh apply | query \"SQL\" | confirm-user EMAIL | create-test-user EMAIL USERNAME PASSWORD" >&2
    exit 1
    ;;
esac
