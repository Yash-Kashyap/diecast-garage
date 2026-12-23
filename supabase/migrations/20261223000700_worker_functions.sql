-- 0007: functions used only by the Cloudflare Worker (it calls them with the secret key).
-- They are SECURITY DEFINER so they can reach app_private, and they are NOT callable by anon or
-- authenticated users: execute is revoked from everyone except service_role.

create index variants_barcode_norm_idx on public.variants (ltrim(barcode, '0'));

-- Per-user daily counter. Returns 0 = allowed, 1 = over the limit, 2 = banned user.
-- The day rolls over at midnight India time.
create or replace function public.worker_hit_limit(p_user uuid, p_bucket text, p_limit integer)
returns smallint
language plpgsql
security definer
set search_path = ''
as $$
declare
  n integer;
  is_banned boolean;
begin
  select coalesce(f.banned, false) into is_banned
    from app_private.user_flags f where f.user_id = p_user;
  if coalesce(is_banned, false) then
    return 2;
  end if;

  insert into app_private.rate_limits as r (user_id, bucket, day, count)
  values (p_user, p_bucket, (now() at time zone 'Asia/Kolkata')::date, 1)
  on conflict (user_id, bucket, day) do update set count = r.count + 1
  returning r.count into n;

  if n > p_limit then
    return 1;
  end if;
  return 0;
end;
$$;

create or replace function public.worker_find_by_barcode(p_barcode text)
returns table (casting_id uuid, variant_id uuid, slug text, name text, first_year smallint,
               variant_year smallint, toy_number text, colour_name text, series_name text)
language sql
stable
security definer
set search_path = ''
as $$
  select c.id, v.id, c.slug, c.name, c.first_year, v.year, v.toy_number, v.colour_name, s.name
    from public.variants v
    join public.castings c on c.id = v.casting_id and c.status = 'published'
    left join public.series s on s.id = v.series_id
   where v.barcode is not null
     and ltrim(v.barcode, '0') = ltrim(p_barcode, '0')
   order by v.year desc nulls last
   limit 10;
$$;

create or replace function public.worker_find_by_toy_numbers(p_numbers text[])
returns table (casting_id uuid, variant_id uuid, slug text, name text, first_year smallint,
               variant_year smallint, toy_number text, colour_name text, series_name text)
language sql
stable
security definer
set search_path = ''
as $$
  select c.id, v.id, c.slug, c.name, c.first_year, v.year, v.toy_number, v.colour_name, s.name
    from public.variants v
    join public.castings c on c.id = v.casting_id and c.status = 'published'
    left join public.series s on s.id = v.series_id
   where v.toy_number is not null
     and upper(v.toy_number) = any (select upper(x) from unnest(p_numbers) as x)
   order by v.year desc nulls last
   limit 10;
$$;

-- Candidate castings whose name or alias appears inside a block of OCR text (word similarity).
create or replace function public.worker_text_candidates(p_text text, p_limit integer default 8)
returns table (casting_id uuid, slug text, name text, first_year smallint, score real)
language sql
stable
security definer
set search_path = ''
as $$
  with t as (select lower(extensions.unaccent(left(coalesce(p_text, ''), 2000))) as txt)
  select c.id, c.slug, c.name, c.first_year,
         greatest(
           extensions.word_similarity(lower(c.name), t.txt),
           coalesce((select max(extensions.word_similarity(lower(a.alias), t.txt))
                       from public.casting_aliases a where a.casting_id = c.id), 0)
         )::real as score
    from public.castings c
   cross join t
   where c.status = 'published' and char_length(t.txt) >= 3
   order by score desc, c.name
   limit least(greatest(p_limit, 1), 20);
$$;

-- Used when the catalogue is small enough to hand the whole list to the vision model.
create or replace function public.worker_all_casting_names(p_limit integer default 400)
returns table (casting_id uuid, slug text, name text, first_year smallint)
language sql
stable
security definer
set search_path = ''
as $$
  select c.id, c.slug, c.name, c.first_year
    from public.castings c
   where c.status = 'published'
   order by c.name
   limit least(greatest(p_limit, 1), 1000);
$$;

create or replace function public.worker_cache_get(p_key text)
returns jsonb
language sql
stable
security definer
set search_path = ''
as $$
  select c.result from app_private.scan_cache c
   where c.key = p_key and c.expires_at > now();
$$;

create or replace function public.worker_cache_put(p_key text, p_result jsonb, p_ttl_seconds integer)
returns void
language sql
security definer
set search_path = ''
as $$
  insert into app_private.scan_cache as c (key, result, expires_at)
  values (p_key, p_result, now() + make_interval(secs => least(greatest(p_ttl_seconds, 60), 2592000)))
  on conflict (key) do update set result = excluded.result, expires_at = excluded.expires_at;
$$;

create or replace function public.worker_record_scan(
  p_user uuid, p_source public.scan_source, p_casting uuid, p_variant uuid, p_confidence integer)
returns uuid
language sql
security definer
set search_path = ''
as $$
  insert into public.scan_results (user_id, source, casting_id, variant_id, confidence)
  values (p_user, p_source, p_casting, p_variant, least(greatest(p_confidence, 0), 100))
  returning id;
$$;

-- Lock every worker_* function down to the secret key only.
do $$
declare
  f record;
begin
  for f in
    select p.oid::regprocedure as sig
      from pg_proc p join pg_namespace n on n.oid = p.pronamespace
     where n.nspname = 'public' and p.proname like 'worker\_%'
  loop
    execute format('revoke all on function %s from public, anon, authenticated', f.sig);
    execute format('grant execute on function %s to service_role', f.sig);
  end loop;
end $$;
