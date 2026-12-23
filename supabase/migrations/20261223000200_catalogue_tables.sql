-- 0002: catalogue tables (public read, moderator write).
-- Facts only: names, years, numbers. No prose copied from third-party wikis.

create table public.real_cars (
  id           uuid primary key default gen_random_uuid(),
  make         text not null,
  model        text not null,
  years        text,
  wikidata_qid text,
  updated_at   timestamptz not null default now()
);

create table public.series (
  id         uuid primary key default gen_random_uuid(),
  slug       text not null unique,
  name       text not null,
  year       smallint check (year between 1968 and 2100),
  segment    text,
  updated_at timestamptz not null default now()
);

create table public.castings (
  id            uuid primary key default gen_random_uuid(),
  slug          text not null unique check (slug ~ '^[a-z0-9]+(-[a-z0-9]+)*$'),
  name          text not null check (char_length(name) between 1 and 120),
  first_year    smallint check (first_year between 1968 and 2100),
  body_type     text,
  designer      text,
  real_car_id   uuid references public.real_cars (id) on delete set null,
  status        public.casting_status not null default 'draft',
  facts_source  text not null default 'unverified',
  created_at    timestamptz not null default now(),
  updated_at    timestamptz not null default now()
);

create table public.casting_aliases (
  id         uuid primary key default gen_random_uuid(),
  casting_id uuid not null references public.castings (id) on delete cascade,
  alias      text not null check (char_length(alias) between 1 and 120),
  kind       public.alias_kind not null default 'base_text',
  updated_at timestamptz not null default now(),
  unique (casting_id, alias)
);

-- Barcode and toy number belong to a specific release (year, series, colour), not to the casting.
create table public.variants (
  id               uuid primary key default gen_random_uuid(),
  casting_id       uuid not null references public.castings (id) on delete cascade,
  series_id        uuid references public.series (id) on delete set null,
  year             smallint check (year between 1968 and 2100),
  colour_name      text,
  colour_hex       text check (colour_hex is null or colour_hex ~ '^#[0-9A-Fa-f]{6}$'),
  toy_number       text,
  barcode          text check (barcode is null or barcode ~ '^[0-9]{8,14}$'),
  collector_number text,
  treasure_hunt    public.th_kind not null default 'none',
  notes            text,
  updated_at       timestamptz not null default now()
);

create table public.images (
  id          uuid primary key default gen_random_uuid(),
  casting_id  uuid not null references public.castings (id) on delete cascade,
  variant_id  uuid references public.variants (id) on delete set null,
  kind        public.image_kind not null,
  r2_key      text,
  source_url  text,
  license     public.image_license not null,
  license_url text,
  author      text,
  credit_text text,
  width       integer check (width is null or width > 0),
  height      integer check (height is null or height > 0),
  phash       text,
  status      public.image_status not null default 'pending',
  uploader_id uuid references auth.users (id) on delete cascade,
  votes       integer not null default 0,
  created_at  timestamptz not null default now(),
  updated_at  timestamptz not null default now(),
  constraint images_user_photo_chk
    check (kind <> 'user_photo' or (r2_key is not null and uploader_id is not null and license = 'user_grant')),
  constraint images_real_car_chk
    check (kind <> 'real_car' or (license in ('cc0', 'cc_by', 'cc_by_sa') and source_url is not null and author is not null)),
  constraint images_illustration_chk
    check (kind <> 'illustration' or license = 'own')
);

-- Short-lived affiliate listing data (no price history in v1).
create table public.listing_cache (
  id            uuid primary key default gen_random_uuid(),
  casting_id    uuid not null references public.castings (id) on delete cascade,
  variant_id    uuid references public.variants (id) on delete cascade,
  store         public.store_kind not null,
  affiliate_url text not null,
  title         text not null,
  price_inr     integer check (price_inr is null or price_inr >= 0),
  fetched_at    timestamptz not null default now(),
  expires_at    timestamptz not null
);

-- Indexes
create index castings_status_updated_idx on public.castings (status, updated_at);
create index castings_name_trgm_idx      on public.castings using gin (name extensions.gin_trgm_ops);
create index aliases_alias_trgm_idx      on public.casting_aliases using gin (alias extensions.gin_trgm_ops);
create index aliases_casting_idx         on public.casting_aliases (casting_id);
create index variants_casting_idx        on public.variants (casting_id);
create index variants_toy_number_idx     on public.variants (toy_number);
create index variants_barcode_idx        on public.variants (barcode);
create index variants_updated_idx        on public.variants (updated_at);
create index series_updated_idx          on public.series (updated_at);
create index images_casting_status_idx   on public.images (casting_id, status);
create index images_uploader_idx         on public.images (uploader_id);
create index images_variant_idx          on public.images (variant_id);
create index listing_cache_casting_idx   on public.listing_cache (casting_id, expires_at);
create index listing_cache_variant_idx   on public.listing_cache (variant_id);
create index castings_real_car_idx       on public.castings (real_car_id);
create index variants_series_idx         on public.variants (series_id);

-- updated_at triggers
create trigger set_updated_at before update on public.real_cars       for each row execute function app_private.set_updated_at();
create trigger set_updated_at before update on public.series          for each row execute function app_private.set_updated_at();
create trigger set_updated_at before update on public.castings        for each row execute function app_private.set_updated_at();
create trigger set_updated_at before update on public.casting_aliases for each row execute function app_private.set_updated_at();
create trigger set_updated_at before update on public.variants        for each row execute function app_private.set_updated_at();
create trigger set_updated_at before update on public.images          for each row execute function app_private.set_updated_at();
