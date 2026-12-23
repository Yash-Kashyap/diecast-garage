-- 0001: extensions, private schema, enums.
-- See SCHEMA_SPEC.md (outside this repo) for the reasoning behind every choice.

create extension if not exists pg_trgm with schema extensions;
create extension if not exists unaccent with schema extensions;

-- app_private holds moderation data, personal data of reporters, rate limits and caches.
-- It is NOT in the Data API exposed schemas. authenticated only gets USAGE so that
-- RLS policies can call the helper function app_private.is_moderator(); no table grants.
create schema if not exists app_private;
revoke all on schema app_private from public, anon, authenticated;
grant usage on schema app_private to authenticated, service_role;

create type public.casting_status as enum ('draft', 'published');
create type public.alias_kind     as enum ('base_text', 'old_name', 'misspelling', 'local');
create type public.th_kind        as enum ('none', 'th', 'sth');
create type public.image_kind     as enum ('user_photo', 'real_car', 'illustration');
create type public.image_status   as enum ('pending', 'approved', 'rejected', 'taken_down');
create type public.image_license  as enum ('user_grant', 'cc0', 'cc_by', 'cc_by_sa', 'own');
create type public.store_kind     as enum ('amazon', 'flipkart');
create type public.condition_kind as enum ('mint_carded', 'loose', 'played');
create type public.scan_source    as enum ('barcode', 'text', 'vision');
create type public.review_status  as enum ('open', 'resolved', 'dismissed');
create type public.report_reason  as enum ('copyright', 'inappropriate', 'wrong_car', 'other');

create or replace function app_private.set_updated_at()
returns trigger
language plpgsql
set search_path = ''
as $$
begin
  new.updated_at = now();
  return new;
end;
$$;
revoke all on function app_private.set_updated_at() from public;
