// Usage: node tools/migrate.mjs status | up
// Applies supabase/migrations/*.sql in filename order, each in its own transaction, and records them in
// supabase_migrations.schema_migrations (the same table the Supabase CLI uses).
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { connect } from './db.mjs';

const here = path.dirname(fileURLToPath(import.meta.url));
const dir = path.join(here, '..', 'supabase', 'migrations');
const cmd = process.argv[2] || 'status';

const files = fs.readdirSync(dir).filter((f) => f.endsWith('.sql')).sort();
const { client, host } = await connect();
console.log(`connected via ${host}`);

await client.query(`
  create schema if not exists supabase_migrations;
  create table if not exists supabase_migrations.schema_migrations (
    version text primary key, statements text[], name text
  );`);
const done = new Set((await client.query('select version from supabase_migrations.schema_migrations')).rows.map((r) => r.version));

const pending = [];
for (const f of files) {
  const version = f.split('_')[0];
  const state = done.has(version) ? 'applied' : 'PENDING';
  console.log(`${state.padEnd(8)} ${f}`);
  if (!done.has(version)) pending.push({ f, version });
}

if (cmd === 'up') {
  for (const { f, version } of pending) {
    const sql = fs.readFileSync(path.join(dir, f), 'utf8');
    try {
      await client.query('begin');
      await client.query(sql);
      await client.query(
        'insert into supabase_migrations.schema_migrations (version, name, statements) values ($1, $2, $3)',
        [version, f.replace(/^\d+_/, '').replace(/\.sql$/, ''), [sql]],
      );
      await client.query('commit');
      console.log(`applied  ${f}`);
    } catch (e) {
      await client.query('rollback');
      console.error(`FAILED   ${f}: ${e.message}${e.position ? ` (at char ${e.position})` : ''}`);
      await client.end();
      process.exit(1);
    }
  }
  if (!pending.length) console.log('nothing to apply');
}
await client.end();
