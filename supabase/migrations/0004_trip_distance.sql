-- T-013: trip distance column (route geography already exists from 0001_initial_schema.sql).
-- Apply via Supabase CLI (`supabase db push`) or paste into the Supabase SQL Editor.

alter table trips add column if not exists distance_m double precision;
