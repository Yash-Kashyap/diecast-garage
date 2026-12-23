import { createRemoteJWKSet, jwtVerify } from 'jose';
import type { JWTVerifyGetKey } from 'jose';
import type { Env } from './types.ts';

export interface AuthUser {
  id: string;
  anonymous: boolean;
}

let cached: { url: string; keys: JWTVerifyGetKey } | null = null;

function defaultKeys(env: Env): JWTVerifyGetKey {
  const url = `${env.SUPABASE_URL}/auth/v1/.well-known/jwks.json`;
  if (!cached || cached.url !== url) cached = { url, keys: createRemoteJWKSet(new URL(url)) };
  return cached.keys;
}

/**
 * Verifies the Supabase access token with the project's public signing key (JWKS), so the Worker never holds
 * a shared JWT secret. Returns null for a missing, malformed, expired or wrongly signed token.
 */
export async function authenticate(
  request: Request,
  env: Env,
  keys?: JWTVerifyGetKey,
): Promise<AuthUser | null> {
  const header = request.headers.get('authorization') ?? '';
  const m = /^Bearer\s+(.+)$/i.exec(header);
  if (!m || !m[1]) return null;
  try {
    const { payload } = await jwtVerify(m[1], keys ?? defaultKeys(env), {
      issuer: `${env.SUPABASE_URL}/auth/v1`,
      audience: 'authenticated',
      algorithms: ['ES256', 'RS256', 'EdDSA'],
    });
    if (payload.role !== 'authenticated' || typeof payload.sub !== 'string') return null;
    return { id: payload.sub, anonymous: payload['is_anonymous'] === true };
  } catch {
    return null;
  }
}
