// The scan pipeline: barcode, then printed text, then a vision model that may only choose from a candidate list.
// Every step that costs money or quota comes after the free steps, and results are cached by image hash.
import type { AuthUser } from './auth.ts';
import type { DbApi } from './db.ts';
import type {
  AlternativeOut,
  CastingNameRow,
  MatchOut,
  ScanResponse,
  ScanSource,
  TextCandidateRow,
  VariantRow,
} from './types.ts';
import { extractToyNumbers, sha256Hex, toBase64 } from './text.ts';
import type { VisionCandidate, VisionFn } from './vision.ts';

export class HttpError extends Error {
  status: number;
  code: string;
  constructor(status: number, code: string) {
    super(code);
    this.status = status;
    this.code = code;
  }
}

export interface ScanInput {
  image: Uint8Array | null;
  ocrText: string;
  barcode: string | null;
}
export interface Limits {
  scanDaily: number;
  visionDaily: number;
  visionGlobalCap: number;
}
export interface ScanDeps {
  db: DbApi;
  vision: VisionFn;
}

const GLOBAL_USER = '00000000-0000-0000-0000-000000000000';
const MAX_VISION_CANDIDATES = 400;
const MIN_VISION_CONFIDENCE = 35;
const VISION_CONFIDENCE_CAP = 85;
const CACHE_HIT_TTL = 7 * 24 * 3600;
const CACHE_MISS_TTL = 3600;

const normName = (s: string) => s.toLowerCase().replace(/[^a-z0-9]+/g, '');

const yearOf = (row: { variant_year?: number | null; first_year: number | null }) =>
  row.variant_year ?? row.first_year ?? null;

function toMatch(row: VariantRow, confidence: number, includeVariant: boolean): MatchOut {
  return {
    casting_id: row.casting_id,
    variant_id: includeVariant ? row.variant_id : null,
    slug: row.slug,
    name: row.name,
    year: includeVariant ? yearOf(row) : row.first_year,
    toy_number: includeVariant ? row.toy_number : null,
    series: includeVariant ? row.series_name : null,
    confidence,
  };
}

function distinctCastings(rows: VariantRow[]): Map<string, VariantRow[]> {
  const map = new Map<string, VariantRow[]>();
  for (const r of rows) map.set(r.casting_id, [...(map.get(r.casting_id) ?? []), r]);
  return map;
}

function altFromCandidate(c: TextCandidateRow): AlternativeOut {
  return {
    casting_id: c.casting_id,
    slug: c.slug,
    name: c.name,
    year: c.first_year,
    confidence: Math.min(70, Math.round(c.score * 70)),
  };
}

/** Exact database hit for a set of rows that all belong to one casting. */
function exactMatch(rows: VariantRow[], confidence: number): MatchOut | null {
  const groups = distinctCastings(rows);
  if (groups.size !== 1) return null;
  const only = [...groups.values()][0] ?? [];
  const first = only[0];
  if (!first) return null;
  return toMatch(first, confidence, only.length === 1);
}

export async function runScan(
  user: AuthUser,
  input: ScanInput,
  deps: ScanDeps,
  limits: Limits,
): Promise<ScanResponse> {
  const { db } = deps;

  const gate = await db.hitLimit(user.id, 'scan', limits.scanDaily);
  if (gate === 2) throw new HttpError(403, 'banned');
  if (gate === 1) throw new HttpError(429, 'daily_limit');

  const finish = async (
    source: ScanSource,
    match: MatchOut | null,
    alternatives: AlternativeOut[],
    extra: Partial<ScanResponse> = {},
  ): Promise<ScanResponse> => {
    const scanId = await db
      .recordScan({
        user: user.id,
        source,
        casting: match?.casting_id ?? null,
        variant: match?.variant_id ?? null,
        confidence: match?.confidence ?? 0,
      })
      .catch(() => null);
    return {
      scan_id: scanId,
      match,
      alternatives: alternatives.filter((a) => a.casting_id !== match?.casting_id).slice(0, 3),
      source,
      needs_confirmation: !match || match.confidence < 90 || source === 'vision',
      ...extra,
    };
  };

  // 1. Barcode: exact, free, offline-friendly.
  if (input.barcode) {
    const rows = await db.findByBarcode(input.barcode);
    if (rows.length) {
      const exact = exactMatch(rows, 98);
      if (exact) return finish('barcode', exact, []);
      const groups = [...distinctCastings(rows).values()].map((g) => g[0]).filter((r): r is VariantRow => !!r);
      return finish(
        'barcode',
        null,
        groups.slice(0, 3).map((r) => ({
          casting_id: r.casting_id,
          slug: r.slug,
          name: r.name,
          year: r.first_year,
          confidence: 60,
        })),
      );
    }
  }

  // 2. Printed text: toy number exact match, then name found in the OCR text.
  const numbers = extractToyNumbers(input.ocrText);
  if (numbers.length) {
    const rows = await db.findByToyNumbers(numbers);
    const exact = rows.length ? exactMatch(rows, 95) : null;
    if (exact) return finish('text', exact, []);
  }
  const textCands = input.ocrText.length >= 3 ? await db.textCandidates(input.ocrText, 8) : [];
  const top = textCands[0];
  const second = textCands[1];
  if (top && top.score >= 0.85 && (!second || top.score - second.score >= 0.15)) {
    const confidence = Math.min(92, Math.round(top.score * 92));
    return finish(
      'text',
      {
        casting_id: top.casting_id,
        variant_id: null,
        slug: top.slug,
        name: top.name,
        year: top.first_year,
        toy_number: null,
        series: null,
        confidence,
      },
      textCands.slice(1).map(altFromCandidate),
    );
  }
  const textAlternatives = textCands.filter((c) => c.score >= 0.3).map(altFromCandidate);

  // 3. Vision model, only from here on.
  if (!input.image) {
    return finish('text', null, textAlternatives, { notice: 'no_image' });
  }
  const imageHash = await sha256Hex(input.image);
  const cacheKey = `scan:v1:${imageHash}`;
  const cached = await db.cacheGet(cacheKey).catch(() => null);
  if (isCachedResult(cached)) {
    return finish('vision', cached.match, cached.alternatives, cached.guess ? { guess: cached.guess } : {});
  }

  const userGate = await db.hitLimit(user.id, 'vision', limits.visionDaily);
  if (userGate !== 0) return finish('text', null, textAlternatives, { notice: 'vision_limit' });
  const globalGate = await db.hitLimit(GLOBAL_USER, 'vision_global', limits.visionGlobalCap);
  if (globalGate !== 0) return finish('text', null, textAlternatives, { notice: 'vision_unavailable' });

  // Candidate list: OCR candidates first, then the rest of a small catalogue (a big one needs retrieval, later).
  const allNames: CastingNameRow[] = await db.allCastingNames(MAX_VISION_CANDIDATES).catch(() => []);
  const catalogueIsSmall = allNames.length < MAX_VISION_CANDIDATES;
  const ordered: { casting_id: string; slug: string; name: string; first_year: number | null }[] = [];
  const seen = new Set<string>();
  for (const c of textCands) {
    if (c.score >= 0.25 && !seen.has(c.casting_id)) { seen.add(c.casting_id); ordered.push(c); }
  }
  if (catalogueIsSmall) {
    for (const n of allNames) if (!seen.has(n.casting_id)) { seen.add(n.casting_id); ordered.push(n); }
  }
  const labelMap = new Map<string, (typeof ordered)[number]>();
  const nameMap = new Map<string, (typeof ordered)[number]>();
  const candidates: VisionCandidate[] = ordered.slice(0, MAX_VISION_CANDIDATES).map((c, i) => {
    const label = `C${i + 1}`;
    labelMap.set(label, c);
    if (!nameMap.has(normName(c.name))) nameMap.set(normName(c.name), c);
    return { label, text: c.first_year ? `${c.name} (${c.first_year})` : c.name };
  });
  // Some models answer with the candidate's name instead of its label. Either is accepted, but only
  // if it exactly matches something we offered: the model can never introduce a casting of its own.
  const resolve = (answer: string) =>
    labelMap.get(answer.trim().toUpperCase()) ?? nameMap.get(normName(answer.replace(/\(\d{4}\)\s*$/, '')));

  const out = await deps
    .vision({ imageB64: toBase64(input.image), candidates, ocrText: input.ocrText })
    .catch(() => null);
  if (!out) return finish('text', null, textAlternatives, { notice: 'vision_unavailable' });

  // Only labels we offered are accepted: the model can never introduce an id of its own.
  const picks = out.ranked
    .map((r) => ({ row: resolve(r.label), confidence: Math.min(VISION_CONFIDENCE_CAP, r.confidence) }))
    .filter((p): p is { row: (typeof ordered)[number]; confidence: number } => !!p.row);

  let match: MatchOut | null = null;
  const best = picks[0];
  if (best && best.confidence >= MIN_VISION_CONFIDENCE) {
    match = {
      casting_id: best.row.casting_id,
      variant_id: null,
      slug: best.row.slug,
      name: best.row.name,
      year: best.row.first_year,
      toy_number: null,
      series: null,
      confidence: best.confidence,
    };
  }

  // A toy number the model read off the base or card is checked against the database; an exact hit wins.
  const readNumbers = extractToyNumbers(out.visibleText);
  if (readNumbers.length) {
    const rows = await db.findByToyNumbers(readNumbers).catch(() => []);
    const exact = rows.length ? exactMatch(rows, 90) : null;
    if (exact) match = exact;
  }

  const alternatives: AlternativeOut[] = picks
    .filter((p) => p.row.casting_id !== match?.casting_id)
    .map((p) => ({
      casting_id: p.row.casting_id,
      slug: p.row.slug,
      name: p.row.name,
      year: p.row.first_year,
      confidence: p.confidence,
    }));
  for (const a of textAlternatives) {
    if (alternatives.length >= 3) break;
    if (!alternatives.some((x) => x.casting_id === a.casting_id)) alternatives.push(a);
  }

  const guess = match ? '' : out.guess;
  const response = await finish('vision', match, alternatives, guess ? { guess } : {});
  await db
    .cachePut(
      cacheKey,
      { match: response.match, alternatives: response.alternatives, guess: guess || undefined },
      match ? CACHE_HIT_TTL : CACHE_MISS_TTL,
    )
    .catch(() => undefined);
  return response;
}

interface CachedResult {
  match: MatchOut | null;
  alternatives: AlternativeOut[];
  guess?: string;
}
function isCachedResult(v: unknown): v is CachedResult {
  if (typeof v !== 'object' || v === null) return false;
  const r = v as Record<string, unknown>;
  return 'match' in r && Array.isArray(r['alternatives']);
}
