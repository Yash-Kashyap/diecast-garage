-- 0006: remove privileges that Supabase's default grants leave on new tables.
-- Found by tools/audit.mjs: anon/authenticated held TRUNCATE, REFERENCES and TRIGGER on every public
-- table. RLS does not apply to TRUNCATE, so this is defence in depth (the Data API cannot send TRUNCATE).

revoke truncate, references, trigger on all tables in schema public from anon, authenticated;

-- Make future tables created by the migration role start with nothing for the API roles.
-- Every grant must then be written explicitly, as intended by the project settings.
alter default privileges for role postgres in schema public
  revoke all on tables from anon, authenticated;
alter default privileges for role postgres in schema public
  revoke all on sequences from anon, authenticated;
alter default privileges for role postgres in schema public
  revoke all on functions from anon, authenticated;
