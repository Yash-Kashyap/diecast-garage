// Shared database connection for the tools. Reads secrets from the owner's secrets file at run time;
// nothing is printed or stored. Override the file with KEYS_FILE, the host with PG_HOST.
import fs from 'node:fs';
import pg from 'pg';

const KEYS_FILE = process.env.KEYS_FILE || 'E:/Secrets/diecast-garage/keys.txt';

export function readKeys() {
  const out = {};
  for (const line of fs.readFileSync(KEYS_FILE, 'utf8').split(/\r?\n/)) {
    if (!line || line.startsWith('#')) continue;
    const i = line.indexOf('=');
    if (i > 0) out[line.slice(0, i).trim()] = line.slice(i + 1).trim();
  }
  return out;
}

// Connects through the Supabase session pooler (IPv4 friendly, works with SET ROLE).
export async function connect() {
  const keys = readKeys();
  for (const need of ['SUPABASE_PROJECT_URL', 'SUPABASE_DB_PASSWORD']) {
    if (!keys[need]) throw new Error(`${need} is empty in ${KEYS_FILE}`);
  }
  const ref = new URL(keys.SUPABASE_PROJECT_URL).hostname.split('.')[0];
  const hosts = process.env.PG_HOST
    ? [process.env.PG_HOST]
    : ['aws-1-ap-south-1.pooler.supabase.com', 'aws-0-ap-south-1.pooler.supabase.com'];
  let lastErr;
  for (const host of hosts) {
    const client = new pg.Client({
      host,
      port: 5432,
      user: `postgres.${ref}`,
      password: keys.SUPABASE_DB_PASSWORD,
      database: 'postgres',
      // TODO: pin the Supabase CA certificate instead of skipping verification.
      ssl: { rejectUnauthorized: false },
      connectionTimeoutMillis: 15000,
    });
    try {
      await client.connect();
      return { client, host, ref };
    } catch (e) {
      lastErr = new Error(`${host}: ${e.message}`);
      try { await client.end(); } catch { /* ignore */ }
    }
  }
  throw lastErr;
}
