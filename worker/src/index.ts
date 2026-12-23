import type { JWTVerifyGetKey } from 'jose';
import { authenticate } from './auth.ts';
import { createDb } from './db.ts';
import type { DbApi } from './db.ts';
import { HttpError, runScan } from './scan.ts';
import type { Limits } from './scan.ts';
import { clampInt, cleanOcr, isJpeg, normalizeBarcode } from './text.ts';
import type { Env } from './types.ts';
import { createVision } from './vision.ts';
import type { VisionFn } from './vision.ts';

const MAX_IMAGE_BYTES = 1_500_000;
const MAX_REQUEST_BYTES = 2_500_000;

/** Overrides used by the tests; production passes nothing. */
export interface Deps {
  keys?: JWTVerifyGetKey;
  db?: DbApi;
  vision?: VisionFn;
  fetchFn?: typeof fetch;
}

function corsHeaders(request: Request, env: Env): Record<string, string> {
  const origin = request.headers.get('origin');
  const allowed = (env.ALLOWED_ORIGINS ?? '').split(',').map((s) => s.trim()).filter(Boolean);
  if (origin && allowed.includes(origin)) {
    return {
      'Access-Control-Allow-Origin': origin,
      'Access-Control-Allow-Headers': 'authorization, content-type',
      'Access-Control-Allow-Methods': 'GET, POST, OPTIONS',
      'Access-Control-Max-Age': '600',
      Vary: 'Origin',
    };
  }
  return {};
}

function json(body: unknown, status: number, extra: Record<string, string> = {}): Response {
  return new Response(JSON.stringify(body), {
    status,
    headers: { 'Content-Type': 'application/json', 'Cache-Control': 'no-store', ...extra },
  });
}

function limitsFor(env: Env, anonymous: boolean): Limits {
  const scanDaily = clampInt(env.SCAN_DAILY_LIMIT, 1, 10000, 60);
  const visionDaily = clampInt(env.VISION_DAILY_LIMIT, 0, 10000, 15);
  const visionGlobalCap = clampInt(env.VISION_GLOBAL_DAILY_CAP, 0, 1000000, 400);
  // Anonymous accounts are free to create, so they get half the allowance of signed-in users.
  return anonymous
    ? { scanDaily: Math.max(1, Math.floor(scanDaily / 2)), visionDaily: Math.floor(visionDaily / 2), visionGlobalCap }
    : { scanDaily, visionDaily, visionGlobalCap };
}

async function handleScan(request: Request, env: Env, deps: Deps, cors: Record<string, string>): Promise<Response> {
  const user = await authenticate(request, env, deps.keys);
  if (!user) return json({ error: 'unauthorized' }, 401, cors);

  const declared = Number(request.headers.get('content-length') ?? '0');
  if (declared > MAX_REQUEST_BYTES) return json({ error: 'too_large' }, 413, cors);
  const type = request.headers.get('content-type') ?? '';
  if (!type.toLowerCase().startsWith('multipart/form-data')) return json({ error: 'bad_request' }, 400, cors);

  let form: FormData;
  try {
    form = await request.formData();
  } catch {
    return json({ error: 'bad_request' }, 400, cors);
  }

  let image: Uint8Array | null = null;
  const file: unknown = form.get('image');
  if (file instanceof File) {
    if (file.size > MAX_IMAGE_BYTES) return json({ error: 'too_large' }, 413, cors);
    image = new Uint8Array(await file.arrayBuffer());
    if (!isJpeg(image)) return json({ error: 'bad_image' }, 400, cors);
  }
  const ocrRaw = form.get('ocr_text');
  const barcodeRaw = form.get('barcode');
  const ocrText = cleanOcr(typeof ocrRaw === 'string' ? ocrRaw : '');
  const barcode = normalizeBarcode(typeof barcodeRaw === 'string' ? barcodeRaw : null);
  if (!image && !ocrText && !barcode) return json({ error: 'empty' }, 400, cors);

  const result = await runScan(
    user,
    { image, ocrText, barcode },
    { db: deps.db ?? createDb(env, deps.fetchFn), vision: deps.vision ?? createVision(env, deps.fetchFn) },
    limitsFor(env, user.anonymous),
  );
  return json(result, 200, cors);
}

export async function handle(request: Request, env: Env, deps: Deps = {}): Promise<Response> {
  const cors = corsHeaders(request, env);
  const url = new URL(request.url);
  try {
    if (request.method === 'OPTIONS') return new Response(null, { status: 204, headers: cors });
    if (request.method === 'GET' && url.pathname === '/health') return json({ ok: true }, 200, cors);
    if (request.method === 'POST' && url.pathname === '/v1/scan') return await handleScan(request, env, deps, cors);
    return json({ error: 'not_found' }, 404, cors);
  } catch (e) {
    if (e instanceof HttpError) return json({ error: e.code }, e.status, cors);
    // Never log request bodies, images or keys: only the error type and message.
    console.error(`unhandled error: ${e instanceof Error ? `${e.name}: ${e.message}` : 'unknown'}`);
    return json({ error: 'server_error' }, 500, cors);
  }
}

export default {
  fetch: (request: Request, env: Env): Promise<Response> => handle(request, env),
};
