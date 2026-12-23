// Usage: node worker/scripts/live-smoke.ts <path-to-test.jpg>
// Runs the real Worker code in-process against the REAL Supabase project and the REAL Gemini API:
// anonymous sign-in, JWT check via JWKS, database functions, vision call, cache, limits.
// It cleans up everything it creates. Prints results only, never keys or tokens.
import fs from 'node:fs';
import path from 'node:path';
import { readKeys, connect } from '../../tools/db.mjs';
import { handle } from '../src/index.ts';
import type { Env } from '../src/types.ts';
import { sha256Hex } from '../src/text.ts';

const imagePath = process.argv[2];
if (!imagePath) throw new Error('usage: node worker/scripts/live-smoke.ts <test.jpg>');
const image = new Uint8Array(fs.readFileSync(imagePath));

const keys = readKeys();
const toml = fs.readFileSync(path.join(import.meta.dirname, '..', 'wrangler.toml'), 'utf8');
const tomlVar = (n: string) => new RegExp(`^${n}\\s*=\\s*"([^"]*)"`, 'm').exec(toml)?.[1] ?? '';
const env: Env = {
  SUPABASE_URL: keys['SUPABASE_PROJECT_URL'] ?? '',
  SUPABASE_SECRET_KEY: keys['SUPABASE_SECRET_KEY'] ?? '',
  GEMINI_API_KEY: keys['GEMINI_API_KEY'] ?? '',
  OPENROUTER_API_KEY: keys['OPENROUTER_API_KEY'] || undefined,
  GEMINI_MODEL: tomlVar('GEMINI_MODEL'),
  GEMINI_MODEL_FALLBACK: tomlVar('GEMINI_MODEL_FALLBACK'),
  OPENROUTER_MODEL: tomlVar('OPENROUTER_MODEL'),
  SCAN_DAILY_LIMIT: tomlVar('SCAN_DAILY_LIMIT'),
  VISION_DAILY_LIMIT: tomlVar('VISION_DAILY_LIMIT'),
  VISION_GLOBAL_DAILY_CAP: tomlVar('VISION_GLOBAL_DAILY_CAP'),
};
const pub = keys['SUPABASE_PUBLISHABLE_KEY'] ?? '';

let failed = 0;
const check = (name: string, ok: boolean, extra = '') => {
  console.log(`${ok ? 'ok  ' : 'FAIL'}  ${name}${extra ? ` (${extra})` : ''}`);
  if (!ok) failed++;
};

const su = await fetch(`${env.SUPABASE_URL}/auth/v1/signup`, {
  method: 'POST', headers: { apikey: pub, 'Content-Type': 'application/json' }, body: '{}',
});
const session = (await su.json()) as { access_token?: string; user?: { id: string } };
if (!session.access_token || !session.user) throw new Error(`anonymous sign-in failed (HTTP ${su.status})`);
const token = session.access_token;
const uid = session.user.id;

async function scan(fields: Record<string, string>, withImage: boolean, bearer: string | null = token) {
  const form = new FormData();
  if (withImage) form.append('image', new File([image], 'scan.jpg', { type: 'image/jpeg' }));
  for (const [k, v] of Object.entries(fields)) form.append(k, v);
  const headers: Record<string, string> = {};
  if (bearer) headers['authorization'] = `Bearer ${bearer}`;
  const t0 = Date.now();
  const res = await handle(new Request('https://api.local/v1/scan', { method: 'POST', body: form, headers }), env);
  return { status: res.status, ms: Date.now() - t0, body: (await res.json()) as Record<string, any> };
}

let visionCalls = 0;
try {
  const bad = await scan({}, true, null);
  check('no token is rejected', bad.status === 401, `HTTP ${bad.status}`);

  const empty = await scan({}, false);
  check('empty request is rejected', empty.status === 400, `HTTP ${empty.status}`);

  const text = await scan({ ocr_text: 'MATTEL TWIN MILL 2020 MADE IN MALAYSIA' }, false);
  check('text path finds Twin Mill without any model call', text.status === 200 && text.body.source === 'text' && text.body.match?.name === 'Twin Mill',
    `HTTP ${text.status}, source ${text.body.source}, match ${text.body.match?.name}, ${text.body.match?.confidence}%`);
  check('scan was recorded for the user', typeof text.body.scan_id === 'string');

  const v1 = await scan({}, true); visionCalls++;
  console.log(`      vision answer: source=${v1.body.source} match=${v1.body.match?.name ?? 'none'} (${v1.body.match?.confidence ?? 0}%) alternatives=${(v1.body.alternatives ?? []).map((a: any) => a.name).join(', ') || 'none'} guess=${v1.body.guess ?? ''} notice=${v1.body.notice ?? ''} [${v1.ms} ms]`);
  check('vision path returns a well-formed answer', v1.status === 200 && ['vision', 'text'].includes(v1.body.source) && Array.isArray(v1.body.alternatives));
  check('vision provider reachable (no vision_unavailable notice)', v1.body.notice !== 'vision_unavailable', v1.body.notice ?? 'reachable');

  const v2 = await scan({}, true);
  check('repeat scan of the same image is served from the cache (fast)', v2.status === 200 && v2.ms < v1.ms, `${v2.ms} ms vs ${v1.ms} ms`);
} finally {
  const { client } = await connect();
  try {
    const hash = await sha256Hex(image);
    await client.query(`delete from app_private.scan_cache where key = $1`, [`scan:v1:${hash}`]);
    await client.query(`delete from app_private.rate_limits where user_id = $1`, [uid]);
    await client.query(
      `update app_private.rate_limits set count = greatest(count - $1, 0)
        where user_id = '00000000-0000-0000-0000-000000000000' and bucket = 'vision_global'
          and day = (now() at time zone 'Asia/Kolkata')::date`, [visionCalls]);
  } finally {
    await client.end();
  }
  const del = await fetch(`${env.SUPABASE_URL}/auth/v1/admin/users/${uid}`, {
    method: 'DELETE', headers: { apikey: env.SUPABASE_SECRET_KEY, Authorization: `Bearer ${env.SUPABASE_SECRET_KEY}` },
  });
  check('test user and test data cleaned up', del.status === 200, `HTTP ${del.status}`);
}
console.log(failed ? `\n${failed} check(s) failed` : '\nall checks passed');
process.exit(failed ? 1 : 0);
