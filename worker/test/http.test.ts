import test from 'node:test';
import assert from 'node:assert/strict';
import { SignJWT, createLocalJWKSet, exportJWK, generateKeyPair } from 'jose';
import { handle } from '../src/index.ts';
import type { Env } from '../src/types.ts';
import { IMAGE, USER, fakeDb, fakeVision, nameRow, variantRow } from './helpers.ts';

const SUPA = 'https://project.supabase.test';
const env: Env = {
  SUPABASE_URL: SUPA,
  SUPABASE_SECRET_KEY: 'sb_secret_test',
  GEMINI_API_KEY: 'test',
  ALLOWED_ORIGINS: 'https://diecastgarage.site',
  SCAN_DAILY_LIMIT: '60',
  VISION_DAILY_LIMIT: '15',
};

const pair = await generateKeyPair('ES256');
const other = await generateKeyPair('ES256');
const jwk = { ...(await exportJWK(pair.publicKey)), kid: 'k1', alg: 'ES256', use: 'sig' };
const keys = createLocalJWKSet({ keys: [jwk] });

async function token(over: { anonymous?: boolean; key?: CryptoKey; iss?: string; aud?: string; exp?: string; role?: string } = {}) {
  return new SignJWT({ role: over.role ?? 'authenticated', is_anonymous: over.anonymous ?? false })
    .setProtectedHeader({ alg: 'ES256', kid: 'k1' })
    .setSubject(USER)
    .setIssuer(over.iss ?? `${SUPA}/auth/v1`)
    .setAudience(over.aud ?? 'authenticated')
    .setIssuedAt()
    .setExpirationTime(over.exp ?? '5m')
    .sign(over.key ?? pair.privateKey);
}

function scanRequest(opts: { token?: string | null; fields?: Record<string, string>; image?: Uint8Array | null; headers?: Record<string, string> } = {}) {
  const form = new FormData();
  const image = opts.image === undefined ? IMAGE : opts.image;
  if (image) form.append('image', new File([image], 'scan.jpg', { type: 'image/jpeg' }));
  for (const [k, v] of Object.entries(opts.fields ?? {})) form.append(k, v);
  const headers: Record<string, string> = { ...(opts.headers ?? {}) };
  if (opts.token) headers['authorization'] = `Bearer ${opts.token}`;
  return new Request('https://api.test/v1/scan', { method: 'POST', body: form, headers });
}

const mkDeps = () => ({
  keys,
  db: fakeDb({ allCastingNames: async () => [nameRow('a', 'Deora')], findByBarcode: async () => [variantRow()] }),
  vision: fakeVision({ ranked: [{ label: 'C1', confidence: 70 }] }),
});

test('GET /health', async () => {
  const r = await handle(new Request('https://api.test/health'), env, mkDeps());
  assert.equal(r.status, 200);
  assert.deepEqual(await r.json(), { ok: true });
});

test('unknown route is 404', async () => {
  const r = await handle(new Request('https://api.test/nope'), env, mkDeps());
  assert.equal(r.status, 404);
});

test('scan without a token is 401', async () => {
  const r = await handle(scanRequest({ token: null }), env, mkDeps());
  assert.equal(r.status, 401);
});

test('scan rejects tokens that are forged, expired, for another issuer or audience, or not authenticated', async () => {
  const bad = [
    await token({ key: other.privateKey }),
    await token({ exp: '-1m' }),
    await token({ iss: 'https://evil.test/auth/v1' }),
    await token({ aud: 'service' }),
    await token({ role: 'anon' }),
    'not-a-jwt',
  ];
  for (const t of bad) {
    const r = await handle(scanRequest({ token: t }), env, mkDeps());
    assert.equal(r.status, 401, `token should be rejected`);
  }
});

test('scan input validation: not multipart, not a jpeg, too large, nothing to scan', async () => {
  const t = await token();
  const notMultipart = new Request('https://api.test/v1/scan', {
    method: 'POST', headers: { authorization: `Bearer ${t}`, 'content-type': 'application/json' }, body: '{}',
  });
  assert.equal((await handle(notMultipart, env, mkDeps())).status, 400);
  assert.equal((await handle(scanRequest({ token: t, image: new Uint8Array([0x89, 0x50, 0x4e, 0x47, 1, 2, 3]) }), env, mkDeps())).status, 400);
  assert.equal((await handle(scanRequest({ token: t, image: new Uint8Array(1_600_000).fill(0xff) }), env, mkDeps())).status, 413);
  const declared = scanRequest({ token: t, headers: { 'content-length': '9000000' } });
  assert.equal((await handle(declared, env, mkDeps())).status, 413);
  assert.equal((await handle(scanRequest({ token: t, image: null }), env, mkDeps())).status, 400);
});

test('scan success path returns the documented JSON shape', async () => {
  const t = await token();
  const r = await handle(scanRequest({ token: t, image: null, fields: { barcode: '0887961234567', ocr_text: 'HKJ12' } }), env, mkDeps());
  assert.equal(r.status, 200);
  assert.equal(r.headers.get('cache-control'), 'no-store');
  const body = (await r.json()) as Record<string, unknown>;
  assert.deepEqual(Object.keys(body).sort(), ['alternatives', 'match', 'needs_confirmation', 'scan_id', 'source']);
  assert.equal(body['source'], 'barcode');
});

test('vision path works end to end with an image', async () => {
  const t = await token();
  const deps = mkDeps();
  const r = await handle(scanRequest({ token: t, fields: { ocr_text: '' } }), env, deps);
  assert.equal(r.status, 200);
  const body = (await r.json()) as { match: { name: string } | null; source: string };
  assert.equal(body.source, 'vision');
  assert.equal(body.match?.name, 'Deora');
});

test('anonymous users get half the allowance', async () => {
  const deps = mkDeps();
  await handle(scanRequest({ token: await token({ anonymous: true }), fields: { barcode: '0887961234567' } }), env, deps);
  const first = deps.db.limitCalls[0];
  assert.equal(first?.bucket, 'scan');
  assert.equal(first?.limit, 30);
  const signed = mkDeps();
  await handle(scanRequest({ token: await token(), fields: { barcode: '0887961234567' } }), env, signed);
  assert.equal(signed.db.limitCalls[0]?.limit, 60);
});

test('over the daily limit returns 429 with a stable error code', async () => {
  const deps = { ...mkDeps(), db: fakeDb({ limits: { scan: 1 } }) };
  const r = await handle(scanRequest({ token: await token(), fields: { barcode: '0887961234567' } }), env, deps);
  assert.equal(r.status, 429);
  assert.deepEqual(await r.json(), { error: 'daily_limit' });
});

test('unexpected internal errors give a generic 500 and leak nothing', async () => {
  const db = fakeDb();
  db.hitLimit = async () => { throw new Error('secret connection string postgres://user:pw@host'); };
  const orig = console.error;
  const logged: string[] = [];
  console.error = (m: string) => { logged.push(String(m)); };
  try {
    const r = await handle(scanRequest({ token: await token(), fields: { barcode: '0887961234567' } }), env, { ...mkDeps(), db });
    assert.equal(r.status, 500);
    assert.deepEqual(await r.json(), { error: 'server_error' });
  } finally {
    console.error = orig;
  }
  assert.equal(logged.length, 1);
});

test('CORS: allowed origin is echoed, other origins get no CORS headers', async () => {
  const pre = new Request('https://api.test/v1/scan', { method: 'OPTIONS', headers: { origin: 'https://diecastgarage.site' } });
  const ok = await handle(pre, env, mkDeps());
  assert.equal(ok.status, 204);
  assert.equal(ok.headers.get('access-control-allow-origin'), 'https://diecastgarage.site');
  const evil = await handle(new Request('https://api.test/v1/scan', { method: 'OPTIONS', headers: { origin: 'https://evil.test' } }), env, mkDeps());
  assert.equal(evil.headers.get('access-control-allow-origin'), null);
});
