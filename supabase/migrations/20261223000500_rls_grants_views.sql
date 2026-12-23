-- 0005: row level security, explicit grants, views.
-- Project setting "grant API access to new tables automatically" is OFF, so every grant below is deliberate.

-- ------------------------------------------------------------------ enable RLS everywhere
alter table public.real_cars           enable row level security;
alter table public.series              enable row level security;
alter table public.castings            enable row level security;
alter table public.casting_aliases     enable row level security;
alter table public.variants            enable row level security;
alter table public.images              enable row level security;
alter table public.listing_cache       enable row level security;
alter table public.profiles            enable row level security;
alter table public.garage_items        enable row level security;
alter table public.wishlist            enable row level security;
alter table public.image_votes         enable row level security;
alter table public.scan_results        enable row level security;
alter table public.catalog_suggestions enable row level security;

alter table app_private.moderators   enable row level security;
alter table app_private.user_flags   enable row level security;
alter table app_private.reports      enable row level security;
alter table app_private.takedowns    enable row level security;
alter table app_private.audit_log    enable row level security;
alter table app_private.rate_limits  enable row level security;
alter table app_private.scan_cache   enable row level security;
alter table app_private.scan_samples enable row level security;
alter table app_private.r2_deletions enable row level security;
-- app_private tables get NO policies and NO grants for anon/authenticated: only the secret key
-- (service_role, which bypasses RLS) and SECURITY DEFINER functions can touch them.

-- ------------------------------------------------------------------ catalogue: public read
grant select on public.real_cars, public.series, public.castings, public.casting_aliases,
                public.variants, public.images, public.listing_cache
  to anon, authenticated;

create policy real_cars_read on public.real_cars for select to anon, authenticated using (true);
create policy series_read    on public.series    for select to anon, authenticated using (true);

create policy castings_read_anon on public.castings for select to anon
  using (status = 'published');
create policy castings_read_auth on public.castings for select to authenticated
  using (status = 'published');

create policy aliases_read_anon on public.casting_aliases for select to anon
  using (exists (select 1 from public.castings c where c.id = casting_id and c.status = 'published'));
create policy aliases_read_auth on public.casting_aliases for select to authenticated
  using (exists (select 1 from public.castings c where c.id = casting_id and c.status = 'published'));

create policy variants_read_anon on public.variants for select to anon
  using (exists (select 1 from public.castings c where c.id = casting_id and c.status = 'published'));
create policy variants_read_auth on public.variants for select to authenticated
  using (exists (select 1 from public.castings c where c.id = casting_id and c.status = 'published'));

create policy images_read_anon on public.images for select to anon
  using (status = 'approved');
create policy images_read_auth on public.images for select to authenticated
  using (status = 'approved' or uploader_id = (select auth.uid()));

create policy listing_cache_read_anon on public.listing_cache for select to anon
  using (expires_at > now());
create policy listing_cache_read_auth on public.listing_cache for select to authenticated
  using (expires_at > now());

-- ------------------------------------------------------------------ catalogue: moderator write
grant insert, update, delete on public.real_cars, public.series, public.castings,
                                public.casting_aliases, public.variants
  to authenticated;
grant update (status) on public.images to authenticated;

create policy real_cars_mod   on public.real_cars       for all to authenticated
  using (app_private.is_moderator()) with check (app_private.is_moderator());
create policy series_mod      on public.series          for all to authenticated
  using (app_private.is_moderator()) with check (app_private.is_moderator());
create policy castings_mod    on public.castings        for all to authenticated
  using (app_private.is_moderator()) with check (app_private.is_moderator());
create policy aliases_mod     on public.casting_aliases for all to authenticated
  using (app_private.is_moderator()) with check (app_private.is_moderator());
create policy variants_mod    on public.variants        for all to authenticated
  using (app_private.is_moderator()) with check (app_private.is_moderator());
-- Moderators approve/reject images and may see every image. Uploads are inserted only by the Worker.
create policy images_mod_read   on public.images for select to authenticated
  using (app_private.is_moderator());
create policy images_mod_update on public.images for update to authenticated
  using (app_private.is_moderator()) with check (app_private.is_moderator());

-- ------------------------------------------------------------------ profiles
grant select (id, handle, avatar_r2_key, country, created_at) on public.profiles to anon, authenticated;
grant update (handle, avatar_r2_key, country) on public.profiles to authenticated;

create policy profiles_read   on public.profiles for select to anon, authenticated using (true);
create policy profiles_update on public.profiles for update to authenticated
  using (id = (select auth.uid())) with check (id = (select auth.uid()));

-- ------------------------------------------------------------------ owner-only user data
grant select, insert, update, delete on public.garage_items, public.wishlist to authenticated;

create policy garage_owner   on public.garage_items for all to authenticated
  using (user_id = (select auth.uid())) with check (user_id = (select auth.uid()));
create policy wishlist_owner on public.wishlist for all to authenticated
  using (user_id = (select auth.uid())) with check (user_id = (select auth.uid()));

grant select, insert, delete on public.image_votes to authenticated;
create policy votes_read   on public.image_votes for select to authenticated
  using (user_id = (select auth.uid()));
create policy votes_insert on public.image_votes for insert to authenticated
  with check (
    user_id = (select auth.uid())
    and exists (select 1 from public.images i where i.id = image_id and i.status = 'approved')
  );
create policy votes_delete on public.image_votes for delete to authenticated
  using (user_id = (select auth.uid()));

-- scan_results rows are inserted by the Worker; the user can read them and confirm/correct them.
grant select on public.scan_results to authenticated;
grant update (confirmed, corrected_to_casting_id) on public.scan_results to authenticated;
create policy scan_read   on public.scan_results for select to authenticated
  using (user_id = (select auth.uid()));
create policy scan_update on public.scan_results for update to authenticated
  using (user_id = (select auth.uid())) with check (user_id = (select auth.uid()));

grant select, insert on public.catalog_suggestions to authenticated;
create policy suggestions_read   on public.catalog_suggestions for select to authenticated
  using (user_id = (select auth.uid()));
create policy suggestions_insert on public.catalog_suggestions for insert to authenticated
  with check (user_id = (select auth.uid()) and status = 'open');

-- ------------------------------------------------------------------ views
-- security_invoker: the view runs with the caller's rights, so RLS on the base tables still applies.
create view public.castings_with_cover
with (security_invoker = true) as
select c.id, c.slug, c.name, c.first_year, c.body_type, c.updated_at,
       i.id          as cover_image_id,
       i.kind        as cover_kind,
       i.r2_key      as cover_r2_key,
       i.source_url  as cover_source_url,
       i.credit_text as cover_credit,
       i.license     as cover_license
  from public.castings c
  left join lateral (
        select im.*
          from public.images im
         where im.casting_id = c.id and im.status = 'approved'
         order by case im.kind when 'user_photo' then 0 when 'real_car' then 1 else 2 end,
                  im.votes desc, im.created_at
         limit 1
       ) i on true;

grant select on public.castings_with_cover to anon, authenticated;

-- ------------------------------------------------------------------ secret key (service_role)
grant all on all tables    in schema public      to service_role;
grant all on all tables    in schema app_private to service_role;
grant all on all sequences in schema public      to service_role;
grant all on all sequences in schema app_private to service_role;
grant execute on all functions in schema app_private to service_role;
