import type { DbApi } from '../src/db.ts';
import type { CastingNameRow, TextCandidateRow, VariantRow } from '../src/types.ts';
import type { VisionFn, VisionInput, VisionOutput } from '../src/vision.ts';

export const USER = '11111111-1111-4111-8111-111111111111';

export function variantRow(over: Partial<VariantRow> = {}): VariantRow {
  return {
    casting_id: 'cast-twin',
    variant_id: 'var-1',
    slug: 'twin-mill',
    name: 'Twin Mill',
    first_year: 1969,
    variant_year: 2020,
    toy_number: 'HKJ12',
    colour_name: 'Red',
    series_name: 'HW Art Cars',
    ...over,
  };
}
export const cand = (id: string, name: string, score: number, year: number | null = null): TextCandidateRow => ({
  casting_id: id, slug: name.toLowerCase().replace(/\W+/g, '-'), name, first_year: year, score,
});
export const nameRow = (id: string, name: string, year: number | null = null): CastingNameRow => ({
  casting_id: id, slug: name.toLowerCase().replace(/\W+/g, '-'), name, first_year: year,
});

export interface FakeDb extends DbApi {
  calls: string[];
  limitCalls: { user: string; bucket: string; limit: number }[];
  cache: Map<string, unknown>;
  scans: { source: string; casting: string | null; confidence: number }[];
}

/** An in-memory database. Counters work like the real worker_hit_limit: the call over the limit returns 1. */
export function fakeDb(over: Partial<DbApi> & { limits?: Record<string, number> } = {}): FakeDb {
  const counters = new Map<string, number>();
  const db: FakeDb = {
    calls: [],
    limitCalls: [],
    cache: new Map(),
    scans: [],
    async hitLimit(user, bucket, limit) {
      db.limitCalls.push({ user, bucket, limit });
      const key = `${user}:${bucket}`;
      const n = (counters.get(key) ?? 0) + 1;
      counters.set(key, n);
      const forced = over.limits?.[bucket];
      if (forced === 2) return 2;
      if (forced === 1) return 1;
      return n > limit ? 1 : 0;
    },
    async findByBarcode(b) { db.calls.push(`barcode:${b}`); return over.findByBarcode ? over.findByBarcode(b) : []; },
    async findByToyNumbers(n) { db.calls.push(`toy:${n.join(',')}`); return over.findByToyNumbers ? over.findByToyNumbers(n) : []; },
    async textCandidates(t, l) { db.calls.push('text'); return over.textCandidates ? over.textCandidates(t, l) : []; },
    async allCastingNames(l) { db.calls.push('names'); return over.allCastingNames ? over.allCastingNames(l) : []; },
    async cacheGet(k) { db.calls.push('cacheGet'); return db.cache.get(k) ?? null; },
    async cachePut(k, v) { db.calls.push('cachePut'); db.cache.set(k, v); },
    async recordScan(p) {
      db.scans.push({ source: p.source, casting: p.casting, confidence: p.confidence });
      return 'scan-1';
    },
  };
  return db;
}

export interface FakeVision extends VisionFn {
  inputs: VisionInput[];
}
export function fakeVision(reply: Partial<VisionOutput> | null): FakeVision {
  const fn = (async (input: VisionInput) => {
    fn.inputs.push(input);
    if (reply === null) return null;
    return { ranked: [], visibleText: '', guess: '', provider: 'fake', ...reply } as VisionOutput;
  }) as FakeVision;
  fn.inputs = [];
  return fn;
}

export const LIMITS = { scanDaily: 60, visionDaily: 15, visionGlobalCap: 400 };
export const IMAGE = new Uint8Array([0xff, 0xd8, 0xff, 0xe0, 1, 2, 3, 4, 5, 6, 7, 8]);
export const IMAGE_2 = new Uint8Array([0xff, 0xd8, 0xff, 0xe0, 9, 9, 9, 9, 9, 9, 9, 9]);
