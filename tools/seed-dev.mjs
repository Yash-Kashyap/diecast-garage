// Usage: node tools/seed-dev.mjs up | down | status
// Development-only catalogue so the scanner has something to match. Every row is tagged
// facts_source = 'dev-seed-unverified' so it can be removed with `down` before launch.
// The names and first years are from memory and NOT checked: do not publish them as real data.
import { connect } from './db.mjs';

const TAG = 'dev-seed-unverified';
const slug = (s) => s.toLowerCase().replace(/[^a-z0-9]+/g, '-').replace(/^-|-$/g, '');
const ORIGINAL_16 = ['Beatnik Bandit', 'Custom Barracuda', 'Custom Camaro', 'Custom Corvette', 'Custom Cougar',
  'Custom Firebird', 'Custom Fleetside', 'Custom Mustang', 'Custom T-Bird', 'Custom Volkswagen', 'Deora',
  'Ford J-Car', 'Hot Heap', 'Python', 'Silhouette', "Splittin' Image"];
const cars = [
  ...ORIGINAL_16.map((name) => ({ name, year: 1968 })),
  { name: 'Twin Mill', year: 1969 },
  { name: 'Bone Shaker', year: 2006 },
];
const aliases = { 'twin-mill': ['Twinmill'], 'bone-shaker': ['Boneshaker'], 'splittin-image': ['Splitting Image'] };

const cmd = process.argv[2] || 'status';
const { client } = await connect();
try {
  if (cmd === 'up') {
    for (const c of cars) {
      await client.query(
        `insert into public.castings (slug, name, first_year, status, facts_source) values ($1,$2,$3,'published',$4)
         on conflict (slug) do nothing`, [slug(c.name), c.name, c.year, TAG]);
    }
    for (const [s, list] of Object.entries(aliases)) {
      for (const a of list) {
        await client.query(
          `insert into public.casting_aliases (casting_id, alias, kind)
           select id, $2, 'misspelling' from public.castings where slug = $1 and facts_source = $3
           on conflict do nothing`, [s, a, TAG]);
      }
    }
  } else if (cmd === 'down') {
    const r = await client.query(`delete from public.castings where facts_source = $1`, [TAG]);
    console.log(`removed ${r.rowCount} castings (aliases and variants cascade)`);
  }
  const n = (await client.query(`select count(*)::int n from public.castings where facts_source = $1`, [TAG])).rows[0].n;
  console.log(`dev seed rows present: ${n}`);
} finally {
  await client.end();
}
