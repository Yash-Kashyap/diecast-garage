-- 0004: helper functions, triggers and RPCs.

-- Moderator check used by RLS policies. SECURITY DEFINER so it can read app_private.moderators
-- even though callers have no table grants. Empty search_path: everything is schema-qualified.
create or replace function app_private.is_moderator()
returns boolean
language sql
stable
security definer
set search_path = ''
as $$
  select exists (
    select 1 from app_private.moderators m where m.user_id = (select auth.uid())
  );
$$;
revoke all on function app_private.is_moderator() from public, anon;
grant execute on function app_private.is_moderator() to authenticated, service_role;

-- Every new auth user (including anonymous sign-ins) gets a profile and a flags row.
create or replace function app_private.handle_new_user()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
begin
  insert into public.profiles (id) values (new.id) on conflict do nothing;
  insert into app_private.user_flags (user_id) values (new.id) on conflict do nothing;
  return new;
end;
$$;
revoke all on function app_private.handle_new_user() from public, anon, authenticated;

create trigger on_auth_user_created
  after insert on auth.users
  for each row execute function app_private.handle_new_user();

-- Keep images.votes in sync with image_votes.
create or replace function app_private.refresh_image_votes()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
declare
  target uuid := coalesce(new.image_id, old.image_id);
begin
  update public.images i
     set votes = (select coalesce(sum(v.value), 0) from public.image_votes v where v.image_id = target)
   where i.id = target;
  return null;
end;
$$;
revoke all on function app_private.refresh_image_votes() from public, anon, authenticated;

create trigger image_votes_refresh
  after insert or delete on public.image_votes
  for each row execute function app_private.refresh_image_votes();

-- Account deletion (required by Google Play). Cascades remove garage, wishlist, votes, scans
-- and the user's community photos; their R2 objects are queued for the Worker to delete.
create or replace function public.delete_my_account()
returns void
language plpgsql
security definer
set search_path = ''
as $$
declare
  uid uuid := auth.uid();
begin
  if uid is null then
    raise exception 'not authenticated' using errcode = '28000';
  end if;
  insert into app_private.r2_deletions (r2_key)
    select i.r2_key from public.images i where i.uploader_id = uid and i.r2_key is not null;
  insert into app_private.r2_deletions (r2_key)
    select p.avatar_r2_key from public.profiles p where p.id = uid and p.avatar_r2_key is not null;
  delete from auth.users where id = uid;
end;
$$;
revoke all on function public.delete_my_account() from public, anon;
grant execute on function public.delete_my_account() to authenticated;

-- Fuzzy name search over castings and their aliases. SECURITY INVOKER: RLS still applies,
-- so anonymous callers only ever see published castings.
create or replace function public.search_castings(q text, lim integer default 20)
returns table (id uuid, slug text, name text, first_year smallint, score real)
language sql
stable
set search_path = ''
as $$
  with t as (select extensions.unaccent(btrim(search_castings.q)) as term)
  select c.id, c.slug, c.name, c.first_year,
         greatest(
           extensions.similarity(c.name, t.term),
           coalesce((select max(extensions.similarity(a.alias, t.term))
                       from public.casting_aliases a where a.casting_id = c.id), 0)
         )::real as score
    from public.castings c
   cross join t
   where char_length(t.term) >= 2
     and (
          position(lower(t.term) in lower(c.name)) > 0
       or extensions.similarity(c.name, t.term) > 0.2
       or exists (select 1 from public.casting_aliases a
                   where a.casting_id = c.id
                     and (position(lower(t.term) in lower(a.alias)) > 0
                          or extensions.similarity(a.alias, t.term) > 0.3))
     )
   order by score desc, c.name
   limit least(greatest(search_castings.lim, 1), 50);
$$;
revoke all on function public.search_castings(text, integer) from public;
grant execute on function public.search_castings(text, integer) to anon, authenticated, service_role;

-- Incremental catalogue sync for the Android app (Room cache).
-- v1 limitation: deletions are not reported; the app does a full resync now and then.
create or replace function public.catalog_changes(since timestamptz, lim integer default 500)
returns table (kind text, id uuid, updated_at timestamptz, data jsonb)
language sql
stable
set search_path = ''
as $$
  (select 'series'::text, s.id, s.updated_at, to_jsonb(s) from public.series s
    where s.updated_at > catalog_changes.since)
  union all
  (select 'casting'::text, c.id, c.updated_at, to_jsonb(c) from public.castings c
    where c.updated_at > catalog_changes.since)
  union all
  (select 'alias'::text, a.id, a.updated_at, to_jsonb(a) from public.casting_aliases a
    where a.updated_at > catalog_changes.since)
  union all
  (select 'variant'::text, v.id, v.updated_at, to_jsonb(v) from public.variants v
    where v.updated_at > catalog_changes.since)
  order by 3, 2
  limit least(greatest(catalog_changes.lim, 1), 1000);
$$;
revoke all on function public.catalog_changes(timestamptz, integer) from public;
grant execute on function public.catalog_changes(timestamptz, integer) to anon, authenticated, service_role;
