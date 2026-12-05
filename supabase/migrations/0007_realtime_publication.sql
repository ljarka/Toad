-- Enable Realtime postgres_changes for the community feed (T-008 realtime prepend).
-- Without this, subscribing to INSERT on public.mushroom_photos fails with
-- "Unable to subscribe to changes with given parameters".

do $$
begin
  if not exists (
    select 1 from pg_publication_tables
    where pubname = 'supabase_realtime'
      and schemaname = 'public'
      and tablename = 'mushroom_photos'
  ) then
    alter publication supabase_realtime add table public.mushroom_photos;
  end if;
end $$;
