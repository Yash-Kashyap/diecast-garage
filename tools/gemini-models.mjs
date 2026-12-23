// Usage: node tools/gemini-models.mjs
// Lists the Gemini models your key can call with generateContent (names only), so the Worker's
// GEMINI_MODEL settings can be chosen from what really exists today. Never prints the key.
import { readKeys } from './db.mjs';

const key = readKeys().GEMINI_API_KEY;
if (!key) throw new Error('GEMINI_API_KEY is empty in the secrets file');
const names = [];
let pageToken = '';
do {
  const res = await fetch(`https://generativelanguage.googleapis.com/v1beta/models?pageSize=200${pageToken ? `&pageToken=${pageToken}` : ''}`, {
    headers: { 'x-goog-api-key': key },
  });
  if (!res.ok) { console.error(`HTTP ${res.status}`); process.exit(1); }
  const body = await res.json();
  for (const m of body.models ?? []) {
    if ((m.supportedGenerationMethods ?? []).includes('generateContent')) names.push(m.name.replace(/^models\//, ''));
  }
  pageToken = body.nextPageToken ?? '';
} while (pageToken);
const interesting = names.filter((n) => /^gemini-/.test(n) && !/embedding|tts|image-generation|live|audio|robotics|computer-use|thinking-exp/.test(n));
console.log(`${names.length} models support generateContent; Gemini text/vision candidates:`);
for (const n of interesting.sort()) console.log('  ' + n);
