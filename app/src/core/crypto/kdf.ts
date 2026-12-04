import { bufferSource, utf8, randomBytes } from './bytes.ts';

/**
 * Passcode stretching.
 *
 * PBKDF2-HMAC-SHA512 is used because it is available natively in every WebView
 * and in Node, with no WASM payload. Iterations are high enough to make offline
 * guessing expensive while keeping unlock under ~1s on a mid-range phone.
 *
 * If we later ship Argon2id as a WASM module, the stored `kdf` tag lets old
 * vaults keep working and migrate on next unlock.
 */

export const KDF_ID = 'pbkdf2-sha512' as const;
/**
 * 310k iterations of HMAC-SHA512 stays above current OWASP guidance for this
 * PRF while keeping unlock around one second on a mid-range Android phone.
 */
export const KDF_ITERATIONS = 310_000;
export const SALT_BYTES = 16;

export interface KdfParams {
  readonly kdf: typeof KDF_ID;
  readonly iterations: number;
  readonly salt: Uint8Array;
}

export function createKdfParams(): KdfParams {
  return {
    kdf: KDF_ID,
    iterations: KDF_ITERATIONS,
    salt: randomBytes(SALT_BYTES),
  };
}

/** Derives a 32-byte key from the user passcode. Never leaves the device. */
export async function deriveKey(passcode: string, params: KdfParams): Promise<Uint8Array> {
  if (passcode.length < 6) {
    throw new Error('PASSCODE_TOO_SHORT');
  }
  const baseKey = await crypto.subtle.importKey(
    'raw',
    bufferSource(utf8(passcode)),
    'PBKDF2',
    false,
    ['deriveBits'],
  );
  const bits = await crypto.subtle.deriveBits(
    {
      name: 'PBKDF2',
      salt: bufferSource(params.salt),
      iterations: params.iterations,
      hash: 'SHA-512',
    },
    baseKey,
    256,
  );
  return new Uint8Array(bits);
}
