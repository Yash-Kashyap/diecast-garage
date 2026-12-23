// Small pure helpers for barcode and OCR text. No network, no state: easy to test.

/** Keeps digits only and accepts 8 to 14 digit codes (UPC-A, EAN-13, EAN-8, ITF-14). */
export function normalizeBarcode(raw: string | null | undefined): string | null {
  if (!raw) return null;
  const digits = raw.replace(/\D/g, '');
  return digits.length >= 8 && digits.length <= 14 ? digits : null;
}

/** Removes control characters, collapses whitespace and caps the length. OCR text is untrusted input. */
export function cleanOcr(raw: string | null | undefined, max = 2000): string {
  if (!raw) return '';
  // eslint-disable-next-line no-control-regex
  return raw.replace(/[\u0000-\u001f\u007f]+/g, ' ').replace(/\s+/g, ' ').trim().slice(0, max);
}

/**
 * Finds strings that look like Hot Wheels toy numbers (a few letters plus digits, for example HKJ12 or L2619).
 * They are only ever used for exact database lookups, so a false positive costs one empty query.
 */
export function extractToyNumbers(text: string): string[] {
  const found = new Set<string>();
  const re = /\b([A-Z]{1,3}[0-9]{2,4}[A-Z]?)\b/g;
  const upper = text.toUpperCase();
  let m: RegExpExecArray | null;
  while ((m = re.exec(upper)) !== null && found.size < 6) {
    const token = m[1];
    if (token) found.add(token);
  }
  return [...found];
}

/** Standard base64 of a byte array; works in Workers and in Node without Buffer. */
export function toBase64(bytes: Uint8Array): string {
  let binary = '';
  const chunk = 0x8000;
  for (let i = 0; i < bytes.length; i += chunk) {
    binary += String.fromCharCode(...bytes.subarray(i, i + chunk));
  }
  return btoa(binary);
}

export async function sha256Hex(bytes: Uint8Array): Promise<string> {
  const digest = await crypto.subtle.digest('SHA-256', bytes);
  return [...new Uint8Array(digest)].map((b) => b.toString(16).padStart(2, '0')).join('');
}

/** True when the bytes start with the JPEG magic number. */
export function isJpeg(bytes: Uint8Array): boolean {
  return bytes.length > 4 && bytes[0] === 0xff && bytes[1] === 0xd8 && bytes[2] === 0xff;
}

export function clampInt(value: unknown, min: number, max: number, fallback: number): number {
  const n = typeof value === 'number' ? value : Number.parseInt(String(value), 10);
  if (!Number.isFinite(n)) return fallback;
  return Math.min(max, Math.max(min, Math.round(n)));
}
