// Usage: node tools/auth-smoke.mjs
// Real end-to-end check against Supabase Auth and the Data API (not simulated roles):
//  1. anonymous sign-in works and returns a JWT, 2. the JWT is signed with an asymmetric key (JWKS),
//  3. the new user got a profile row, 4. the Data API enforces our rules for that user,
//  5. the throw-away test user is deleted again. Prints statuses only, never keys or tokens.
import { readKeys } from './db.mjs';

const k = readKeys();
const base = k.SUPABASE_PROJECT_URL;
const pub = k.SUPABASE_PUBLISHABLE_KEY;
const sec = k.SUPABASE_SECRET_KEY;
for (const [n, v] of Object.entries({ SUPABASE_PROJECT_URL: base, SUPABASE_PUBLISHABLE_KEY: pub, SUPABASE_SECRET_KEY: sec })) {
  if (!v) throw new Error(`${n} is empty`);
}

let failed = 0;
const check = (name, ok, extra = '') => {
  console.log(`${ok ? 'ok  ' : 'FAIL'}  ${name}${extra ? ` (${extra})` : ''}`);
  if (!ok) failed++;
};
const j = async (res) => { try { return await res.json(); } catch { return null; } };

// 1. anonymous sign-in
const su = await fetch(`${base}/auth/v1/signup`, {
  method: 'POST',
  headers: { apikey: pub, 'Content-Type': 'application/json' },
  body: '{}',
});
const session = await j(su);
check('anonymous sign-in returns a session', su.status === 200 && !!session?.access_token, `HTTP ${su.status}`);
if (!session?.access_token) { console.log(JSON.stringify({ error: session?.msg || session?.error_description || session?.error })); process.exit(1); }
const token = session.access_token;
const uid = session.user.id;
check('user is flagged anonymous', session.user.is_anonymous === true);

try {
  // 2. signing algorithm of the JWT
  const header = JSON.parse(Buffer.from(token.split('.')[0], 'base64url').toString());
  check('JWT uses an asymmetric signature (JWKS), not the shared secret', ['ES256', 'RS256', 'EdDSA'].includes(header.alg), `alg ${header.alg}`);
  const jwks = await fetch(`${base}/auth/v1/.well-known/jwks.json`);
  const keys = (await j(jwks))?.keys ?? [];
  check('JWKS endpoint publishes a public key', jwks.status === 200 && keys.length > 0, `${keys.length} key(s)`);

  // 3/4. Data API as that user
  const h = { apikey: pub, Authorization: `Bearer ${token}` };
  const prof = await fetch(`${base}/rest/v1/profiles?select=id&id=eq.${uid}`, { headers: h });
  const profRows = await j(prof);
  check('signup trigger created the profile row', prof.status === 200 && profRows?.length === 1);

  const cast = await fetch(`${base}/rest/v1/castings?select=id&limit=1`, { headers: h });
  check('user can read the catalogue endpoint', cast.status === 200);

  const priv = await fetch(`${base}/rest/v1/moderators?select=*`, { headers: h });
  check('private tables are not reachable through the API', priv.status === 404 || priv.status === 401 || priv.status === 403, `HTTP ${priv.status}`);

  const mod = await fetch(`${base}/rest/v1/castings`, {
    method: 'POST',
    headers: { ...h, 'Content-Type': 'application/json', Prefer: 'return=minimal' },
    body: JSON.stringify({ slug: 'zz-smoke', name: 'Zz Smoke' }),
  });
  check('a normal user cannot create catalogue rows', mod.status === 403 || mod.status === 401, `HTTP ${mod.status}`);

  const spoof = await fetch(`${base}/rest/v1/garage_items`, {
    method: 'POST',
    headers: { ...h, 'Content-Type': 'application/json', Prefer: 'return=minimal' },
    body: JSON.stringify({ user_id: '00000000-0000-4000-8000-0000000000aa', casting_id: '00000000-0000-4000-8000-0000000000bb' }),
  });
  check('a user cannot write a garage row for another user', spoof.status >= 400, `HTTP ${spoof.status}`);

  const anonOnly = await fetch(`${base}/rest/v1/garage_items?select=id`, { headers: { apikey: pub } });
  check('publishable key alone (no login) cannot read garages', anonOnly.status === 401 || anonOnly.status === 403, `HTTP ${anonOnly.status}`);
} finally {
  // 5. clean up the test user with the secret key
  const del = await fetch(`${base}/auth/v1/admin/users/${uid}`, {
    method: 'DELETE',
    headers: { apikey: sec, Authorization: `Bearer ${sec}` },
  });
  check('throw-away test user deleted', del.status === 200, `HTTP ${del.status}`);
}
console.log(failed ? `\n${failed} check(s) failed` : '\nall checks passed');
process.exit(failed ? 1 : 0);
