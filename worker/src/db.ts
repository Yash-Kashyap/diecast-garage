import type { CastingNameRow, Env, TextCandidateRow, VariantRow } from './types.ts';

/** Everything the scan pipeline needs from the database. Implemented over Supabase RPC; faked in tests. */
export interface DbApi {
  /** 0 = allowed, 1 = over the limit, 2 = banned. */
  hitLimit(user: string, bucket: string, limit: number): Promise<0 | 1 | 2>;
  findByBarcode(barcode: string): Promise<VariantRow[]>;
  findByToyNumbers(numbers: string[]): Promise<VariantRow[]>;
  textCandidates(text: string, limit: number): Promise<TextCandidateRow[]>;
  allCastingNames(limit: number): Promise<CastingNameRow[]>;
  cacheGet(key: string): Promise<unknown | null>;
  cachePut(key: string, value: unknown, ttlSeconds: number): Promise<void>;
  recordScan(p: {
    user: string;
    source: string;
    casting: string | null;
    variant: string | null;
    confidence: number;
  }): Promise<string | null>;
}

export function createDb(env: Env, fetchFn: typeof fetch = fetch): DbApi {
  async function rpc<T>(name: string, args: Record<string, unknown>): Promise<T> {
    // The secret key goes in the apikey header only (it is not a JWT).
    const res = await fetchFn(`${env.SUPABASE_URL}/rest/v1/rpc/${name}`, {
      method: 'POST',
      headers: { apikey: env.SUPABASE_SECRET_KEY, 'Content-Type': 'application/json' },
      body: JSON.stringify(args),
      signal: AbortSignal.timeout(8000),
    });
    if (!res.ok) throw new Error(`database call ${name} failed with HTTP ${res.status}`);
    const text = await res.text();
    return (text ? JSON.parse(text) : null) as T;
  }

  return {
    async hitLimit(user, bucket, limit) {
      const r = await rpc<number>('worker_hit_limit', { p_user: user, p_bucket: bucket, p_limit: limit });
      return r === 0 || r === 1 || r === 2 ? r : 1;
    },
    findByBarcode: (barcode) => rpc<VariantRow[]>('worker_find_by_barcode', { p_barcode: barcode }),
    findByToyNumbers: (numbers) => rpc<VariantRow[]>('worker_find_by_toy_numbers', { p_numbers: numbers }),
    textCandidates: (text, limit) =>
      rpc<TextCandidateRow[]>('worker_text_candidates', { p_text: text, p_limit: limit }),
    allCastingNames: (limit) => rpc<CastingNameRow[]>('worker_all_casting_names', { p_limit: limit }),
    cacheGet: (key) => rpc<unknown | null>('worker_cache_get', { p_key: key }),
    async cachePut(key, value, ttlSeconds) {
      await rpc<null>('worker_cache_put', { p_key: key, p_result: value, p_ttl_seconds: ttlSeconds });
    },
    async recordScan(p) {
      return rpc<string | null>('worker_record_scan', {
        p_user: p.user,
        p_source: p.source,
        p_casting: p.casting,
        p_variant: p.variant,
        p_confidence: p.confidence,
      });
    },
  };
}
