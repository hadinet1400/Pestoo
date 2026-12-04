/**
 * Byte helpers shared by the crypto layer.
 * Everything here is synchronous and dependency-free so it can run in the
 * WebView, in Node tests, and (later) in the native bridge without changes.
 */

export function utf8(text: string): Uint8Array {
  return new TextEncoder().encode(text);
}

export function fromUtf8(bytes: Uint8Array): string {
  return new TextDecoder().decode(bytes);
}

/**
 * WebCrypto caps a single getRandomValues call at 65,536 bytes, so larger
 * buffers are filled in chunks. Without this, any real media file would throw.
 */
const RANDOM_CHUNK = 65_536;

export function randomBytes(length: number): Uint8Array {
  const out = new Uint8Array(length);
  for (let offset = 0; offset < length; offset += RANDOM_CHUNK) {
    crypto.getRandomValues(out.subarray(offset, Math.min(offset + RANDOM_CHUNK, length)));
  }
  return out;
}

export function toBase64(bytes: Uint8Array): string {
  let binary = '';
  for (const byte of bytes) binary += String.fromCharCode(byte);
  return btoa(binary);
}

export function fromBase64(text: string): Uint8Array {
  const binary = atob(text);
  const out = new Uint8Array(binary.length);
  for (let i = 0; i < binary.length; i += 1) out[i] = binary.charCodeAt(i);
  return out;
}

/** Constant-time comparison — avoids leaking match position on unlock. */
export function timingSafeEqual(a: Uint8Array, b: Uint8Array): boolean {
  if (a.length !== b.length) return false;
  let diff = 0;
  for (let i = 0; i < a.length; i += 1) diff |= (a[i] ?? 0) ^ (b[i] ?? 0);
  return diff === 0;
}

export function concatBytes(...parts: Uint8Array[]): Uint8Array {
  const total = parts.reduce((sum, part) => sum + part.length, 0);
  const out = new Uint8Array(total);
  let offset = 0;
  for (const part of parts) {
    out.set(part, offset);
    offset += part.length;
  }
  return out;
}

/**
 * TypeScript 5.7 widens Uint8Array to a possibly SharedArrayBuffer-backed view,
 * which WebCrypto rejects at the type level. Every buffer we create here is
 * backed by a plain ArrayBuffer, so the cast is accurate rather than a workaround.
 */
export function bufferSource(bytes: Uint8Array): BufferSource {
  return bytes as unknown as BufferSource;
}

/** Wipes a key buffer after use. Best-effort: JS engines may still copy. */
export function wipe(bytes: Uint8Array | null | undefined): void {
  if (!bytes) return;
  bytes.fill(0);
}

const BASE32_ALPHABET = 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789';

/** Human-friendly recovery code: 20 symbols, no ambiguous 0/O/1/I. */
export function generateRecoveryCode(): string {
  const bytes = randomBytes(20);
  let out = '';
  for (const byte of bytes) out += BASE32_ALPHABET[byte % BASE32_ALPHABET.length];
  return out;
}

export function normalizeRecoveryCode(input: string): string {
  return input.replace(/[\s-]/g, '').toUpperCase();
}
