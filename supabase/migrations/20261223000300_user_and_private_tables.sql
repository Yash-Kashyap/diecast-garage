-- 0003: user-owned tables (public schema, RLS by owner) and private moderation tables (app_private).

-- ---------------------------------------------------------------- user tables

create table public.profiles (
  id             uuid primary key references auth.users (id) on delete cascade,
  handle         text unique check (handle ~ '^[a-z0-9_]{3,20}$'),
  avatar_r2_key  text,
  country        text not null default 'IN' check (char_length(country) = 2),
  created_at     timestamptz not null default now()
);

create table public.garage_items (
  id         uuid primary key default gen_random_uuid(),
  user_id    uuid not null default auth.uid() references auth.users (id) on delete cascade,
  casting_id uuid not null references public.castings (id) on delete cascade,
  variant_id uuid references public.variants (id) on delete set null,
  qty        integer not null default 1 check (qty between 1 and 9999),
  condition  public.condition_kind not null default 'loose',
  notes      text check (notes is null or char_length(notes) <= 500),
  added_at   timestamptz not null default now(),
  constraint garage_items_unique unique nulls not distinct (user_id, casting_id, variant_id)
);

create table public.wishlist (
  id         uuid primary key default gen_random_uuid(),
  user_id    uuid not null default auth.uid() references auth.users (id) on delete cascade,
  casting_id uuid not null references public.castings (id) on delete cascade,
  variant_id uuid references public.variants (id) on delete set null,
  added_at   timestamptz not null default now(),
  constraint wishlist_unique unique nulls not distinct (user_id, casting_id, variant_id)
);

create table public.image_votes (
  image_id uuid not null references public.images (id) on delete cascade,
  user_id  uuid not null default auth.uid() references auth.users (id) on delete cascade,
  value    smallint not null default 1 check (value = 1),
  primary key (image_id, user_id)
);

create table public.scan_results (
  id                       uuid primary key default gen_random_uuid(),
  user_id                  uuid not null references auth.users (id) on delete cascade,
  source                   public.scan_source not null,
  casting_id               uuid references public.castings (id) on delete set null,
  variant_id               uuid references public.variants (id) on delete set null,
  confidence               smallint check (confidence between 0 and 100),
  confirmed                boolean not null default false,
  corrected_to_casting_id  uuid references public.castings (id) on delete set null,
  created_at               timestamptz not null default now()
);

create table public.catalog_suggestions (
  id         uuid primary key default gen_random_uuid(),
  user_id    uuid not null default auth.uid() references auth.users (id) on delete cascade,
  name       text not null check (char_length(name) between 1 and 120),
  year       smallint check (year between 1968 and 2100),
  toy_number text check (toy_number is null or char_length(toy_number) <= 30),
  notes      text check (notes is null or char_length(notes) <= 500),
  status     public.review_status not null default 'open',
  created_at timestamptz not null default now()
);

create index garage_items_user_idx   on public.garage_items (user_id);
create index garage_items_casting_idx on public.garage_items (casting_id);
create index garage_items_variant_idx on public.garage_items (variant_id);
create index wishlist_user_idx       on public.wishlist (user_id);
create index wishlist_casting_idx    on public.wishlist (casting_id);
create index wishlist_variant_idx    on public.wishlist (variant_id);
create index image_votes_user_idx    on public.image_votes (user_id);
create index scan_results_user_idx   on public.scan_results (user_id, created_at desc);
create index scan_results_casting_idx on public.scan_results (casting_id);
create index scan_results_variant_idx on public.scan_results (variant_id);
create index scan_results_corrected_idx on public.scan_results (corrected_to_casting_id);
create index suggestions_user_idx    on public.catalog_suggestions (user_id);

-- ------------------------------------------------------------- private tables

create table app_private.moderators (
  user_id    uuid primary key references auth.users (id) on delete cascade,
  created_at timestamptz not null default now()
);

create table app_private.user_flags (
  user_id             uuid primary key references auth.users (id) on delete cascade,
  trust_level         integer not null default 0,
  banned              boolean not null default false,
  upload_quota_per_day integer not null default 5,
  birth_year          smallint,
  parental_consent    boolean not null default false,
  updated_at          timestamptz not null default now()
);

create table app_private.reports (
  id          uuid primary key default gen_random_uuid(),
  image_id    uuid not null references public.images (id) on delete cascade,
  reporter_id uuid,
  reason      public.report_reason not null,
  note        text check (note is null or char_length(note) <= 1000),
  status      public.review_status not null default 'open',
  created_at  timestamptz not null default now()
);

create table app_private.takedowns (
  id                 uuid primary key default gen_random_uuid(),
  image_id           uuid references public.images (id) on delete set null,
  claimant_name      text not null,
  claimant_email     text not null,
  work_description   text not null,
  url                text,
  statement_accepted boolean not null,
  status             public.review_status not null default 'open',
  created_at         timestamptz not null default now()
);

create table app_private.audit_log (
  id        bigint generated always as identity primary key,
  actor_id  uuid,
  action    text not null,
  entity    text not null,
  entity_id text,
  at        timestamptz not null default now()
);

create table app_private.rate_limits (
  user_id uuid not null,
  bucket  text not null,
  day     date not null default current_date,
  count   integer not null default 0,
  primary key (user_id, bucket, day)
);

create table app_private.scan_cache (
  key        text primary key,
  result     jsonb not null,
  expires_at timestamptz not null
);

create table app_private.scan_samples (
  id         uuid primary key default gen_random_uuid(),
  user_id    uuid not null references auth.users (id) on delete cascade,
  r2_key     text not null,
  consent    boolean not null,
  created_at timestamptz not null default now()
);

-- Objects the Worker must delete from R2 after an account or image is removed.
create table app_private.r2_deletions (
  id         bigint generated always as identity primary key,
  r2_key     text not null,
  created_at timestamptz not null default now()
);

create index reports_image_idx      on app_private.reports (image_id);
create index takedowns_image_idx    on app_private.takedowns (image_id);
create index scan_samples_user_idx  on app_private.scan_samples (user_id);
create index scan_cache_expiry_idx  on app_private.scan_cache (expires_at);

create trigger set_updated_at before update on app_private.user_flags
  for each row execute function app_private.set_updated_at();
