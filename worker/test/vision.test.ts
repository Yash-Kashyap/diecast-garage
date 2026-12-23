import test from 'node:test';
import assert from 'node:assert/strict';
import { createVision } from '../src/vision.ts';
import type { Env } from '../src/types.ts';

const env: Env = { SUPABASE_URL: 'x', SUPABASE_SECRET_KEY: 'x', GEMINI_API_KEY: 'k', GEMINI_MODEL: 'gemini-3.5-flash-lite', GEMINI_MODEL_FALLBACK: 'gemini-3.1-flash-lite' };
const input = { imageB64: 'AAAA', candidates: [{ label: 'C1', text: 'Deora' }], ocrText: '' };
const ok = (label: string) => new Response(JSON.stringify({ candidates: [{ content: { parts: [{ text: JSON.stringify({ ranked: [{ label, confidence: 80 }], guess: '', visible_text: '' }) }] } }] }), { status: 200 });

function router(handler: (url: string, body: any) => Response) {
  const calls: { url: string; body: any }[] = [];
  const fn = (async (url: string | URL | Request, init?: RequestInit) => {
    const body = init?.body ? JSON.parse(String(init.body)) : null;
    calls.push({ url: String(url), body });
    return handler(String(url), body);
  }) as typeof fetch;
  return { fn, calls };
}

test('gemini 3 models get the minimal thinking level and the key travels in a header, not the URL', async () => {
  const { fn, calls } = router(() => ok('C1'));
  const out = await createVision(env, fn)(input);
  assert.equal(out?.ranked[0]?.label, 'C1');
  assert.equal(calls[0]?.body.generationConfig.thinkingConfig.thinkingLevel, 'minimal');
  assert.ok(!calls[0]?.url.includes('key='));
});

test('HTTP 400 on the thinking setting is retried once without it', async () => {
  const { fn, calls } = router((_u, body) => (body.generationConfig.thinkingConfig ? new Response('{}', { status: 400 }) : ok('C1')));
  const out = await createVision(env, fn)(input);
  assert.equal(out?.provider, 'gemini:gemini-3.5-flash-lite');
  assert.equal(calls.length, 2);
  assert.equal(calls[1]?.body.generationConfig.thinkingConfig, undefined);
});

test('primary model failing falls back to the second model', async () => {
  const { fn, calls } = router((url) => (url.includes('3.5-flash-lite') ? new Response('{}', { status: 503 }) : ok('C1')));
  const out = await createVision(env, fn)(input);
  assert.equal(out?.provider, 'gemini:gemini-3.1-flash-lite');
  assert.equal(calls.length, 2);
});

test('every provider failing returns null; an unusable reply also falls through', async () => {
  const bad = router(() => new Response(JSON.stringify({ candidates: [{ content: { parts: [{ text: 'sorry, no json' }] } }] }), { status: 200 }));
  assert.equal(await createVision(env, bad.fn)(input), null);
  assert.equal(bad.calls.length, 2);
});

test('older models (not gemini-3) never receive a thinking setting', async () => {
  const { fn, calls } = router(() => ok('C1'));
  await createVision({ ...env, GEMINI_MODEL: 'gemini-2.5-flash', GEMINI_MODEL_FALLBACK: '' }, fn)(input);
  assert.equal(calls[0]?.body.generationConfig.thinkingConfig, undefined);
});
