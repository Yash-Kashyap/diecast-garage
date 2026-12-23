# DieCast Garage

A collector's app and website for die-cast toy cars: browse a catalogue, keep a garage and wishlist, and scan a car to identify it.

Unofficial fan project. Not affiliated with, endorsed by or sponsored by Mattel. Hot Wheels is a trademark of Mattel, Inc.

## Status

Early development. The database layer is done; the scan API, website and Android app are not built yet.

## Layout

| Path | What |
|---|---|
| `supabase/migrations/` | PostgreSQL schema, row level security, grants, views and RPCs (applied in filename order) |
| `tools/migrate.mjs` | Applies the migrations to the Supabase project |
| `tools/rls-tests.mjs` | Security tests: proves users cannot read or change each other's data. Runs in a transaction that is rolled back |
| `tools/audit.mjs` | Read-only snapshot of the live database's security settings |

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
