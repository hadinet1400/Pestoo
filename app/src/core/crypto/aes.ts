import { bufferSource, concatBytes, fromBase64, randomBytes, toBase64, utf8 } from './bytes.ts';

/**
 * AES-256-GCM envelope.
 *
 * Wire format (v1):  [version:1][iv:12][ciphertext+tag]
 * AAD binds the ciphertext to its purpose, so a wrapped key blob can never be
 * replayed as a file payload (or vice versa).
 */

const VERSION = 1;
const IV_BYTES = 12;

async function importAesKey(raw: Uint8Array, usage: KeyUsage[]): Promise<CryptoKey> {
  return crypto.subtle.importKey('raw', bufferSource(raw), { name: 'AES-GCM' }, false, usage);
}

export async function encryptBytes(
  plaintext: Uint8Array,
  key: Uint8Array,
  aad: string,
): Promise<Uint8Array> {
  const iv = randomBytes(IV_BYTES);
  const cryptoKey = await importAesKey(key, ['encrypt']);
  const ciphertext = new Uint8Array(
    await crypto.subtle.encrypt(
      { name: 'AES-GCM', iv: bufferSource(iv), additionalData: bufferSource(utf8(aad)), tagLength: 128 },
      cryptoKey,
      bufferSource(plaintext),
    ),
  );
  return concatBytes(new Uint8Array([VERSION]), iv, ciphertext);
}

export async function decryptBytes(
  envelope: Uint8Array,
  key: Uint8Array,
  aad: string,
): Promise<Uint8Array> {
  if (envelope.length < 1 + IV_BYTES + 16) {
    throw new Error('ENVELOPE_CORRUPT');
  }
  const version = envelope[0];
  if (version !== VERSION) {
    throw new Error('ENVELOPE_VERSION_UNSUPPORTED');
  }
  const iv = envelope.subarray(1, 1 + IV_BYTES);
  const ciphertext = envelope.subarray(1 + IV_BYTES);
  const cryptoKey = await importAesKey(key, ['decrypt']);
  try {
    const plaintext = await crypto.subtle.decrypt(
      { name: 'AES-GCM', iv: bufferSource(iv), additionalData: bufferSource(utf8(aad)), tagLength: 128 },
      cryptoKey,
      bufferSource(ciphertext),
    );
    return new Uint8Array(plaintext);
  } catch {
    // Wrong key or tampered payload — indistinguishable by design.
    throw new Error('DECRYPT_FAILED');
  }
}

export async function encryptString(
  plaintext: string,
  key: Uint8Array,
  aad: string,
): Promise<string> {
  return toBase64(await encryptBytes(utf8(plaintext), key, aad));
}

export async function decryptString(
  payload: string,
  key: Uint8Array,
  aad: string,
): Promise<string> {
  const plaintext = await decryptBytes(fromBase64(payload), key, aad);
  return new TextDecoder().decode(plaintext);
}
