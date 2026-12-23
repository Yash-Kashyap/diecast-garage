# DieCast Garage

A collector's app and website for die-cast toy cars: browse a catalogue, keep a garage and wishlist, and scan a car to identify it.

Unofficial fan project. Not affiliated with, endorsed by or sponsored by Mattel. Hot Wheels is a trademark of Mattel, Inc.

## Status

Early development. Done: database layer and the scan API (Cloudflare Worker). Not built yet: website and Android app.

## Layout

| Path | What |
|---|---|
| `supabase/migrations/` | PostgreSQL schema, row level security, grants, views and RPCs (applied in filename order) |
| `tools/migrate.mjs` | Applies the migrations to the Supabase project |
| `tools/rls-tests.mjs` | Security tests: proves users cannot read or change each other's data. Runs in a transaction that is rolled back |
| `tools/audit.mjs` | Read-only snapshot of the live database's security settings |
| `tools/rpc-tests.mjs` | Tests the database functions used only by the Worker, and that normal users cannot call them |
| `tools/auth-smoke.mjs` | Real end-to-end check of anonymous sign-in, token signing and API rules |
| `tools/gemini-models.mjs` | Lists the Gemini models the configured key can call (names only) |
| `tools/seed-dev.mjs` | Adds/removes a small development catalogue (tagged `dev-seed-unverified`, remove before launch) |
| `worker/` | Cloudflare Worker API: `POST /v1/scan` (barcode, then printed text, then a vision model that may only choose from a candidate list), `GET /health` |

## Running the database tools

The tools read credentials from a local secrets file outside this repository (path in `tools/db.mjs`, override with `KEYS_FILE`). Nothing secret is stored in the repo; see `.env.example` for the variable names.

```
cd tools && npm install
node tools/migrate.mjs status
node tools/migrate.mjs up
node tools/rls-tests.mjs
node tools/audit.mjs
```

Use `node` directly rather than `npm run`, because the working folder path may contain an ampersand.

## Security model in one paragraph

Every table has row level security. The public catalogue is read-only for everyone; user data (garage, wishlist, scans) is readable and writable only by its owner; moderation data lives in a private schema that the public API cannot reach. Photo uploads and the scan API go through a server (Cloudflare Worker) that holds the secret key; clients only ever hold the publishable key.

## Worker (scan API)

```
cd worker && npm install
node --test test/                       # 48 unit and HTTP tests, no network needed
node node_modules/typescript/bin/tsc -p tsconfig.json   # type check
node worker/scripts/live-smoke.ts <test.jpg>            # real Supabase + real Gemini, cleans up after itself
```

Settings are in `worker/wrangler.toml`. Secrets (`SUPABASE_SECRET_KEY`, `GEMINI_API_KEY`, optional `OPENROUTER_API_KEY`) are set with `wrangler secret put` and never stored in the repository.

How a scan is decided, cheapest first: (1) barcode lookup, (2) toy number or car name found in the text read from the photo, (3) a vision model that is shown a numbered candidate list and can only answer with an item from that list; anything it invents is discarded. Results are cached by image hash, every user has daily limits, and there is a global daily cap on vision calls.
