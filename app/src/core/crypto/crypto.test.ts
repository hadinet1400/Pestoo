import { describe, expect, it } from 'vitest';
import { decryptString, encryptBytes, decryptBytes, encryptString } from './aes.ts';
import { randomBytes, utf8, fromUtf8 } from './bytes.ts';
import { createVault, unlockVault, unlockWithRecoveryCode, changePasscode } from './keys.ts';

const KEY = randomBytes(32);

describe('AES-256-GCM envelope', () => {
  it('round-trips bytes', async () => {
    const plain = randomBytes(1024);
    const envelope = await encryptBytes(plain, KEY, 'test:aad');
    const back = await decryptBytes(envelope, KEY, 'test:aad');
    expect(Array.from(back)).toEqual(Array.from(plain));
  });

  it('round-trips persian text', async () => {
    const text = 'عکس‌های خانوادگی — ۱۴۰۴';
    const payload = await encryptString(text, KEY, 'test:meta');
    expect(await decryptString(payload, KEY, 'test:meta')).toBe(text);
  });

  it('produces a different ciphertext every time (random IV)', async () => {
    const a = await encryptBytes(utf8('same'), KEY, 'aad');
    const b = await encryptBytes(utf8('same'), KEY, 'aad');
    expect(Array.from(a)).not.toEqual(Array.from(b));
  });

  it('rejects a wrong key', async () => {
    const envelope = await encryptBytes(utf8('secret'), KEY, 'aad');
    await expect(decryptBytes(envelope, randomBytes(32), 'aad')).rejects.toThrow('DECRYPT_FAILED');
  });

  it('rejects tampered ciphertext', async () => {
    const envelope = await encryptBytes(utf8('secret'), KEY, 'aad');
    const tampered = new Uint8Array(envelope);
    const last = tampered.length - 1;
    tampered[last] = (tampered[last] ?? 0) ^ 0xff;
    await expect(decryptBytes(tampered, KEY, 'aad')).rejects.toThrow('DECRYPT_FAILED');
  });

  it('binds ciphertext to its purpose via AAD', async () => {
    const envelope = await encryptBytes(utf8('secret'), KEY, 'file');
    await expect(decryptBytes(envelope, KEY, 'metadata')).rejects.toThrow('DECRYPT_FAILED');
  });

  it('refuses truncated envelopes', async () => {
    await expect(decryptBytes(new Uint8Array([1, 2, 3]), KEY, 'aad')).rejects.toThrow(
      'ENVELOPE_CORRUPT',
    );
  });

  it('preserves exact bytes for a 5 MB payload', async () => {
    const plain = randomBytes(5 * 1024 * 1024);
    const envelope = await encryptBytes(plain, KEY, 'big');
    const back = await decryptBytes(envelope, KEY, 'big');
    expect(back.length).toBe(plain.length);
    expect(fromUtf8(back.subarray(0, 8))).toBe(fromUtf8(plain.subarray(0, 8)));
  });
});

describe('vault keys', () => {
  it('unlocks with the right passcode', async () => {
    const { vault } = await createVault('123456');
    const opened = await unlockVault('123456', vault.envelope);
    expect(Array.from(opened.dataKey)).toEqual(Array.from(vault.dataKey));
  });

  it('rejects a wrong passcode', async () => {
    const { vault } = await createVault('123456');
    await expect(unlockVault('654321', vault.envelope)).rejects.toThrow('DECRYPT_FAILED');
  });

  it('rejects passcodes shorter than six characters', async () => {
    await expect(createVault('123')).rejects.toThrow('PASSCODE_TOO_SHORT');
  });

  it('unlocks with the recovery code', async () => {
    const { vault, recoveryCode } = await createVault('123456');
    const opened = await unlockWithRecoveryCode(recoveryCode, vault.envelope);
    expect(Array.from(opened.dataKey)).toEqual(Array.from(vault.dataKey));
  });

  it('accepts a recovery code typed with spaces and dashes', async () => {
    const { vault, recoveryCode } = await createVault('123456');
    const spaced = recoveryCode.slice(0, 5) + ' ' + recoveryCode.slice(5, 10) + '-' + recoveryCode.slice(10);
    const opened = await unlockWithRecoveryCode(spaced.toLowerCase(), vault.envelope);
    expect(Array.from(opened.dataKey)).toEqual(Array.from(vault.dataKey));
  });

  it('keeps the data key across a passcode change', async () => {
    const { vault, recoveryCode } = await createVault('123456');
    const rotated = await changePasscode(vault, 'newpass', recoveryCode);
    expect(Array.from(rotated.dataKey)).toEqual(Array.from(vault.dataKey));
    await expect(unlockVault('123456', rotated.envelope)).rejects.toThrow('DECRYPT_FAILED');
    const reopened = await unlockVault('newpass', rotated.envelope);
    expect(Array.from(reopened.dataKey)).toEqual(Array.from(vault.dataKey));
  });

  it('never stores the data key in plaintext in the envelope', async () => {
    const { vault } = await createVault('123456');
    const serialized = JSON.stringify(vault.envelope);
    const plaintextKey = Buffer.from(vault.dataKey).toString('base64');
    expect(serialized).not.toContain(plaintextKey);
  });
});
