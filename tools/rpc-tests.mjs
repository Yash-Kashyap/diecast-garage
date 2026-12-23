// Usage: node tools/rpc-tests.mjs
// Tests the worker_* database functions and proves normal users cannot call them.
// Runs in one transaction that is rolled back, so the database is left unchanged.
import { connect } from './db.mjs';

const U1 = '00000000-0000-4000-8000-0000000000a1';
const BANNED = '00000000-0000-4000-8000-0000000000a2';

const { client, host } = await connect();
console.log(`connected via ${host}\n`);
let passed = 0;
const failures = [];
let n = 0;
const q = async (sql, params) => (await client.query(sql, params)).rows;
const eq = (a, b, msg) => { if (JSON.stringify(a) !== JSON.stringify(b)) throw new Error(`${msg}: expected ${JSON.stringify(b)}, got ${JSON.stringify(a)}`); };

async function test(name, role, fn) {
  const sp = `sp${++n}`;
  await client.query(`savepoint ${sp}`);
  try {
    if (role) {
      await client.query(`set local role ${role}`);
      await client.query(`select set_config('request.jwt.claims', $1, true)`, [JSON.stringify({ sub: U1, role })]);
    }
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
async function denied(sql, params) {
  await client.query('savepoint d');
  try { await client.query(sql, params); } catch (e) {
    await client.query('rollback to savepoint d');
    if (!/permission denied/.test(e.message)) throw new Error(`wrong error: ${e.message}`);
    return;
  }
  await client.query('rollback to savepoint d');
  throw new Error('expected permission denied, but the call succeeded');
}

await client.query('begin');
try {
  await client.query(`insert into auth.users (id, aud, role, email) values
    ($1,'authenticated','authenticated','r1@example.test'), ($2,'authenticated','authenticated','r2@example.test')`, [U1, BANNED]);
  await client.query(`update app_private.user_flags set banned = true where user_id = $1`, [BANNED]);

  const [c1] = await q(`insert into public.castings (slug, name, first_year, status) values ('zz-rpc-twin-mill','Zz Rpc Twin Mill',1969,'published') returning id`);
  const [c2] = await q(`insert into public.castings (slug, name, first_year, status) values ('zz-rpc-bone-shaker','Zz Rpc Bone Shaker',2006,'published') returning id`);
  const [cd] = await q(`insert into public.castings (slug, name, status) values ('zz-rpc-draft-car','Zz Rpc Draft Car','draft') returning id`);
  await client.query(`insert into public.casting_aliases (casting_id, alias) values ($1,'Zz Rpc Twinmill')`, [c1.id]);
  const [s1] = await q(`insert into public.series (slug, name, year) values ('zz-rpc-series','Zz Series',2020) returning id`);
  await client.query(`insert into public.variants (casting_id, series_id, year, toy_number, barcode, colour_name) values
     ($1,$3,2020,'ZZA12','0887961234567','Red'), ($2,null,2021,'ZZB34','887961999999','Blue'), ($4,null,2022,'ZZD99','887961000001','Grey')`,
    [c1.id, c2.id, s1.id, cd.id]);

  await test('barcode lookup ignores leading zeros and returns series name', null, async () => {
    const a = await q(`select * from public.worker_find_by_barcode('887961234567')`);
    eq(a.length, 1, 'rows'); eq(a[0].toy_number, 'ZZA12', 'toy number'); eq(a[0].series_name, 'Zz Series', 'series');
    const b = await q(`select * from public.worker_find_by_barcode('0887961999999')`);
    eq(b.length, 1, 'rows with leading zero'); eq(b[0].colour_name, 'Blue', 'colour');
  });
  await test('barcode lookup hides draft castings', null, async () => {
    eq((await q(`select * from public.worker_find_by_barcode('887961000001')`)).length, 0, 'draft leaked');
  });
  await test('toy number lookup is case-insensitive and published-only', null, async () => {
    const r = await q(`select toy_number from public.worker_find_by_toy_numbers(array['zza12','ZZD99','nope'])`);
    eq(r.map((x) => x.toy_number), ['ZZA12'], 'numbers');
  });
  await test('text candidates rank a name found inside noisy OCR text', null, async () => {
    // Filter to this test's own rows: the live catalogue may hold other (dev seed) castings.
    const r = (await q(`select name, score from public.worker_text_candidates('MATTEL 2020 zz rpc twin mill made in malaysia', 20)`))
      .filter((x) => x.name.startsWith('Zz Rpc'));
    eq(r[0].name, 'Zz Rpc Twin Mill', 'top candidate');
    eq(r.some((x) => x.name === 'Zz Rpc Draft Car'), false, 'draft leaked');
  });
  await test('text candidates find a casting through its alias', null, async () => {
    const r = (await q(`select name from public.worker_text_candidates('zz rpc twinmill', 20)`))
      .filter((x) => x.name.startsWith('Zz Rpc'));
    eq(r[0].name, 'Zz Rpc Twin Mill', 'alias match');
  });
  await test('text candidates return nothing useful for tiny input', null, async () => {
    eq((await q(`select * from public.worker_text_candidates('a', 3)`)).length, 0, 'rows');
  });
  await test('all_casting_names lists published only', null, async () => {
    const r = await q(`select name from public.worker_all_casting_names(1000) where name like 'Zz Rpc%'`);
    eq(r.map((x) => x.name), ['Zz Rpc Bone Shaker', 'Zz Rpc Twin Mill'], 'names');
  });
  await test('rate limit: allowed up to the limit, then blocked', null, async () => {
    const out = [];
    for (let i = 0; i < 4; i++) out.push((await q(`select public.worker_hit_limit($1,'t',3) as r`, [U1]))[0].r);
    eq(out, [0, 0, 0, 1], 'sequence');
  });
  await test('rate limit: banned user is refused', null, async () => {
    eq((await q(`select public.worker_hit_limit($1,'t',100) as r`, [BANNED]))[0].r, 2, 'banned');
  });
  await test('cache: put, get, and expiry', null, async () => {
    await client.query(`select public.worker_cache_put('k1', '{"a":1}'::jsonb, 600)`);
    eq((await q(`select public.worker_cache_get('k1') as r`))[0].r, { a: 1 }, 'hit');
    eq((await q(`select public.worker_cache_get('missing') as r`))[0].r, null, 'miss');
    await client.query(`update app_private.scan_cache set expires_at = now() - interval '1 minute' where key = 'k1'`);
    eq((await q(`select public.worker_cache_get('k1') as r`))[0].r, null, 'expired');
  });
  await test('record_scan stores a result for the user', null, async () => {
    const id = (await q(`select public.worker_record_scan($1,'barcode',$2,null,250) as id`, [U1, c1.id]))[0].id;
    const row = (await q(`select source, confidence, user_id from public.scan_results where id = $1`, [id]))[0];
    eq([row.source, row.confidence, row.user_id], ['barcode', 100, U1], 'stored (confidence clamped)');
  });

  for (const role of ['anon', 'authenticated']) {
    await test(`${role} cannot call any worker_* function`, role, async () => {
      await denied(`select public.worker_hit_limit($1,'t',1)`, [U1]);
      await denied(`select * from public.worker_find_by_barcode('887961234567')`);
      await denied(`select * from public.worker_text_candidates('twin mill', 3)`);
      await denied(`select public.worker_cache_get('k')`);
      await denied(`select public.worker_record_scan($1,'text',null,null,50)`, [U1]);
      await denied(`select * from public.worker_all_casting_names(10)`);
    });
  }
} finally {
  await client.query('rollback');
  await client.end();
}
console.log(`\n${passed} passed, ${failures.length} failed`);
if (failures.length) { console.log(failures.map((f) => ' - ' + f).join('\n')); process.exit(1); }
