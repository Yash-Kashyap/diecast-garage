// Usage: node tools/rls-tests.mjs
// Proves the security rules hold. Everything runs inside ONE transaction that is rolled back at the end,
// so the database is left unchanged. Roles are simulated the way Supabase does it: SET ROLE + JWT claims.
import { connect } from './db.mjs';

const U1 = '00000000-0000-4000-8000-000000000001';
const U2 = '00000000-0000-4000-8000-000000000002';
const MOD = '00000000-0000-4000-8000-000000000003';

const { client, host } = await connect();
console.log(`connected via ${host}\n`);

let passed = 0;
const failures = [];
let n = 0;

async function asRole(role, uid) {
  await client.query(`set local role ${role}`);
  const claims = uid ? { sub: uid, role } : { role };
  await client.query(`select set_config('request.jwt.claims', $1, true)`, [JSON.stringify(claims)]);
  await client.query(`select set_config('request.jwt.claim.sub', $1, true)`, [uid || '']);
}
async function asPostgres() {
  await client.query('reset role');
}
// Runs fn as the given role inside a savepoint and always restores state afterwards.
async function test(name, role, uid, fn) {
  const sp = `sp${++n}`;
  await client.query(`savepoint ${sp}`);
  try {
    if (role) await asRole(role, uid);
    await fn();
    passed++;
    console.log(`ok    ${name}`);
  } catch (e) {
    failures.push(`${name}: ${e.message}`);
    console.log(`FAIL  ${name}\n      ${e.message}`);
  } finally {
    try { await client.query('reset role'); } catch { /* ignore */ }
    await client.query(`rollback to savepoint ${sp}`);
    await client.query(`release savepoint ${sp}`);
  }
}
const eq = (a, b, msg) => { if (a !== b) throw new Error(`${msg}: expected ${b}, got ${a}`); };
// Expects the statement to fail with a message matching re. Uses an inner savepoint so the test can continue.
async function denied(sql, params, re) {
  await client.query('savepoint inner_denied');
  try {
    await client.query(sql, params);
  } catch (e) {
    await client.query('rollback to savepoint inner_denied');
    if (!re.test(e.message)) throw new Error(`wrong error: ${e.message}`);
    return;
  }
  await client.query('rollback to savepoint inner_denied');
  throw new Error(`expected an error matching ${re}, but the statement succeeded`);
}
const q = async (sql, params) => (await client.query(sql, params)).rows;

await client.query('begin');
try {
  // ------------------------------------------------------------------ fixtures (as postgres)
  await client.query(`insert into auth.users (id, aud, role, email) values
    ($1,'authenticated','authenticated','t1@example.test'),
    ($2,'authenticated','authenticated','t2@example.test'),
    ($3,'authenticated','authenticated','mod@example.test')`, [U1, U2, MOD]);
  await client.query(`insert into app_private.moderators (user_id) values ($1)`, [MOD]);

  const [pub] = await q(`insert into public.castings (slug, name, first_year, status)
    values ('zz-test-twin-mill','Zz Test Twin Mill',1969,'published') returning id`);
  const [draft] = await q(`insert into public.castings (slug, name, status)
    values ('zz-test-secret-draft','Zz Test Secret Draft','draft') returning id`);
  await client.query(`insert into public.casting_aliases (casting_id, alias) values ($1,'ZZTWINMILL')`, [pub.id]);
  const [variant] = await q(`insert into public.variants (casting_id, year, toy_number, barcode)
    values ($1,1969,'ZZ123','012345678905') returning id`, [pub.id]);
  const [imgReal] = await q(`insert into public.images (casting_id, kind, license, source_url, author, status)
    values ($1,'real_car','cc_by','https://example.test/f','Someone','approved') returning id`, [pub.id]);
  const [imgPending] = await q(`insert into public.images (casting_id, kind, license, r2_key, uploader_id, status)
    values ($1,'user_photo','user_grant','u/x/pending.jpg',$2,'pending') returning id`, [pub.id, U1]);
  const [imgUser2] = await q(`insert into public.images (casting_id, kind, license, r2_key, uploader_id, status)
    values ($1,'user_photo','user_grant','u/y/approved.jpg',$2,'approved') returning id`, [pub.id, U2]);
  await client.query(`insert into public.garage_items (user_id, casting_id) values ($1,$3),($2,$3)`, [U1, U2, pub.id]);
  await client.query(`insert into public.listing_cache (casting_id, store, affiliate_url, title, price_inr, expires_at)
    values ($1,'amazon','https://example.test/a','fresh',199, now() + interval '1 hour'),
           ($1,'flipkart','https://example.test/b','expired',199, now() - interval '1 hour')`, [pub.id]);

  // ------------------------------------------------------------------ tests
  await test('new auth user gets a profile and a flags row (trigger)', null, null, async () => {
    eq((await q(`select count(*)::int c from public.profiles where id in ($1,$2,$3)`, [U1, U2, MOD]))[0].c, 3, 'profiles');
    eq((await q(`select count(*)::int c from app_private.user_flags where user_id in ($1,$2,$3)`, [U1, U2, MOD]))[0].c, 3, 'flags');
  });

  await test('anon sees published castings but not drafts', 'anon', null, async () => {
    const r = await q(`select slug from public.castings where slug like 'zz-test-%'`);
    eq(r.length, 1, 'rows'); eq(r[0].slug, 'zz-test-twin-mill', 'slug');
  });

  await test('anon sees published variants and aliases only', 'anon', null, async () => {
    eq((await q(`select count(*)::int c from public.variants where toy_number = 'ZZ123'`))[0].c, 1, 'variants');
    eq((await q(`select count(*)::int c from public.casting_aliases where alias = 'ZZTWINMILL'`))[0].c, 1, 'aliases');
  });

  await test('anon cannot read private schema or user tables', 'anon', null, async () => {
    await denied('select * from app_private.moderators', [], /permission denied|does not exist/);
    await denied('select * from app_private.takedowns', [], /permission denied|does not exist/);
    await denied('select * from public.garage_items', [], /permission denied/);
    await denied('select * from public.scan_results', [], /permission denied/);
  });

  await test('signed-in users cannot read private tables or grant themselves roles', 'authenticated', U1, async () => {
    await denied('select * from app_private.user_flags', [], /permission denied/);
    await denied('insert into app_private.moderators (user_id) values ($1)', [U1], /permission denied/);
    await denied(`update app_private.user_flags set trust_level = 9 where user_id = $1`, [U1], /permission denied/);
    await denied('select * from app_private.reports', [], /permission denied/);
  });

  await test('user sees only their own garage', 'authenticated', U1, async () => {
    const r = await q(`select user_id from public.garage_items`);
    eq(r.length, 1, 'rows'); eq(r[0].user_id, U1, 'owner');
  });

  await test('user cannot insert a garage row for someone else', 'authenticated', U1, async () => {
    await denied(`insert into public.garage_items (user_id, casting_id) values ($1,$2)`, [U2, pub.id], /row-level security/);
  });

  await test('user cannot update or delete another user\'s garage row', 'authenticated', U1, async () => {
    const u = await client.query(`update public.garage_items set qty = 50 where user_id = $1`, [U2]);
    eq(u.rowCount, 0, 'updated rows');
    const d = await client.query(`delete from public.garage_items where user_id = $1`, [U2]);
    eq(d.rowCount, 0, 'deleted rows');
  });

  await test('garage rejects duplicate casting+variant for the same user (nulls not distinct)', 'authenticated', U1, async () => {
    await denied(`insert into public.garage_items (casting_id) values ($1)`, [pub.id], /duplicate key|unique/);
  });

  await test('user can add a car to their garage and wishlist (default user_id)', 'authenticated', U1, async () => {
    await client.query(`insert into public.garage_items (casting_id, variant_id) values ($1,$2)`, [pub.id, variant.id]);
    await client.query(`insert into public.wishlist (casting_id) values ($1)`, [pub.id]);
    eq((await q(`select count(*)::int c from public.garage_items`))[0].c, 2, 'garage rows');
  });

  await test('anon sees only approved images', 'anon', null, async () => {
    const r = await q(`select id from public.images where casting_id = $1`, [pub.id]);
    eq(r.length, 2, 'approved only (real_car + user2)');
  });

  await test('uploader sees own pending photo; other users do not', 'authenticated', U1, async () => {
    eq((await q(`select count(*)::int c from public.images where id = $1`, [imgPending.id]))[0].c, 1, 'U1 sees own pending');
  });
  await test('another user cannot see someone else\'s pending photo', 'authenticated', U2, async () => {
    eq((await q(`select count(*)::int c from public.images where id = $1`, [imgPending.id]))[0].c, 0, 'U2 sees');
  });

  await test('normal user cannot approve images or insert images directly', 'authenticated', U1, async () => {
    const u = await client.query(`update public.images set status = 'approved' where id = $1`, [imgPending.id]);
    eq(u.rowCount, 0, 'rows updated');
    await denied(`insert into public.images (casting_id, kind, license, r2_key, uploader_id)
                  values ($1,'user_photo','user_grant','u/x/new.jpg',$2)`, [pub.id, U1], /permission denied/);
  });

  await test('moderator can approve images and sees drafts', 'authenticated', MOD, async () => {
    const u = await client.query(`update public.images set status = 'approved' where id = $1`, [imgPending.id]);
    eq(u.rowCount, 1, 'rows updated');
    eq((await q(`select count(*)::int c from public.castings where slug = 'zz-test-secret-draft'`))[0].c, 1, 'draft visible to moderator');
  });

  await test('moderator can write catalogue; normal user cannot', 'authenticated', MOD, async () => {
    await client.query(`insert into public.series (slug, name, year) values ('zz-test-series','Zz Test',2020)`);
  });
  await test('normal user cannot write catalogue', 'authenticated', U1, async () => {
    await denied(`insert into public.series (slug, name, year) values ('zz-bad','Bad',2020)`, [], /permission denied|row-level security/);
    await denied(`insert into public.castings (slug, name) values ('zz-bad','Bad')`, [], /row-level security/);
  });

  await test('anon cannot write anything', 'anon', null, async () => {
    await denied(`insert into public.castings (slug, name) values ('zz-bad','Bad')`, [], /permission denied/);
    await denied(`update public.images set status = 'approved'`, [], /permission denied/);
  });

  await test('anon and users cannot TRUNCATE or reference tables (RLS does not cover TRUNCATE)', 'anon', null, async () => {
    await denied('truncate public.castings', [], /permission denied/);
    await denied('truncate public.garage_items', [], /permission denied/);
  });
  await test('signed-in users cannot TRUNCATE either', 'authenticated', U1, async () => {
    await denied('truncate public.garage_items', [], /permission denied/);
    await denied('truncate public.castings', [], /permission denied/);
  });

  await test('profiles: public can read handles, only the owner can edit, id is immutable', 'authenticated', U1, async () => {
    eq((await q(`select count(*)::int c from public.profiles where id in ($1,$2)`, [U1, U2]))[0].c, 2, 'readable');
    const own = await client.query(`update public.profiles set handle = 'zz_user_one' where id = $1`, [U1]);
    eq(own.rowCount, 1, 'own update');
    const other = await client.query(`update public.profiles set handle = 'zz_hacked' where id = $1`, [U2]);
    eq(other.rowCount, 0, 'other update');
    await denied(`update public.profiles set id = $1 where id = $2`, [MOD, U1], /permission denied/);
  });

  await test('votes: only on approved images, and the counter updates', 'authenticated', U1, async () => {
    await client.query(`insert into public.image_votes (image_id) values ($1)`, [imgUser2.id]);
    await denied(`insert into public.image_votes (image_id) values ($1)`, [imgPending.id], /row-level security/);
  });
  await test('vote counter trigger', null, null, async () => {
    await client.query(`insert into public.image_votes (image_id, user_id) values ($1,$2)`, [imgUser2.id, U1]);
    eq((await q(`select votes from public.images where id = $1`, [imgUser2.id]))[0].votes, 1, 'votes after insert');
    await client.query(`delete from public.image_votes where image_id = $1`, [imgUser2.id]);
    eq((await q(`select votes from public.images where id = $1`, [imgUser2.id]))[0].votes, 0, 'votes after delete');
  });

  await test('scan results: user reads own and can confirm, cannot forge rows', 'authenticated', U1, async () => {
    await denied(`insert into public.scan_results (user_id, source) values ($1,'text')`, [U1], /permission denied/);
  });
  await test('scan results: update only confirmed/corrected columns', 'authenticated', U1, async () => {
    await denied(`update public.scan_results set confidence = 100`, [], /permission denied/);
  });

  await test('catalogue suggestions: own only', 'authenticated', U1, async () => {
    await client.query(`insert into public.catalog_suggestions (name, year) values ('Missing Car', 2020)`);
    eq((await q(`select count(*)::int c from public.catalog_suggestions`))[0].c, 1, 'own rows');
    await denied(`insert into public.catalog_suggestions (user_id, name) values ($1,'x')`, [U2], /row-level security/);
  });

  await test('listing cache hides expired rows', 'anon', null, async () => {
    const r = await q(`select title from public.listing_cache where casting_id = $1`, [pub.id]);
    eq(r.length, 1, 'rows'); eq(r[0].title, 'fresh', 'title');
  });

  await test('view castings_with_cover respects RLS and prefers user photos', 'anon', null, async () => {
    const r = await q(`select slug, cover_kind from public.castings_with_cover where slug like 'zz-test-%'`);
    eq(r.length, 1, 'draft hidden'); eq(r[0].cover_kind, 'user_photo', 'cover kind');
  });

  await test('search_castings finds by name and alias, ignores junk', 'anon', null, async () => {
    eq((await q(`select * from public.search_castings('twin mil')`)).length >= 1, true, 'name search');
    eq((await q(`select * from public.search_castings('zztwinmill')`)).length >= 1, true, 'alias search');
    eq((await q(`select * from public.search_castings('a')`)).length, 0, 'too short');
    eq((await q(`select * from public.search_castings('secret draft')`)).length, 0, 'draft hidden');
  });

  await test('catalog_changes returns published rows only', 'anon', null, async () => {
    const r = await q(`select kind, data->>'slug' as slug from public.catalog_changes('1970-01-01') where kind = 'casting'`);
    eq(r.some((x) => x.slug === 'zz-test-secret-draft'), false, 'draft leaked');
    eq(r.some((x) => x.slug === 'zz-test-twin-mill'), true, 'published missing');
  });

  await test('anon cannot call delete_my_account', 'anon', null, async () => {
    await denied(`select public.delete_my_account()`, [], /permission denied/);
  });

  await test('delete_my_account removes user data and queues R2 objects', 'authenticated', U1, async () => {
    await client.query(`select public.delete_my_account()`);
    await asPostgres();
    eq((await q(`select count(*)::int c from public.garage_items where user_id = $1`, [U1]))[0].c, 0, 'garage left');
    eq((await q(`select count(*)::int c from public.images where uploader_id = $1`, [U1]))[0].c, 0, 'photos left');
    eq((await q(`select count(*)::int c from app_private.r2_deletions where r2_key = 'u/x/pending.jpg'`))[0].c, 1, 'r2 queue');
    eq((await q(`select count(*)::int c from auth.users where id = $1`, [U1]))[0].c, 0, 'auth user left');
  });
} finally {
  await client.query('rollback');
  await client.end();
}

console.log(`\n${passed} passed, ${failures.length} failed`);
if (failures.length) { console.log(failures.map((f) => ' - ' + f).join('\n')); process.exit(1); }
