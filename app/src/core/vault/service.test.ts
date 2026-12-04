import { beforeEach, describe, expect, it } from 'vitest';
import { MemoryStorage } from '../storage/db.ts';
import { VaultService } from './service.ts';
import { utf8, fromUtf8 } from '../crypto/bytes.ts';

const PASSCODE = '123456';

let storage: MemoryStorage;
let vault: VaultService;

beforeEach(() => {
  storage = new MemoryStorage();
  vault = new VaultService(storage);
});

async function freshUnlocked(): Promise<void> {
  await vault.createVault(PASSCODE);
}

describe('vault service', () => {
  it('starts uninitialised', async () => {
    expect(await vault.isInitialized()).toBe(false);
    expect(vault.isUnlocked()).toBe(false);
  });

  it('initialises and unlocks with the passcode', async () => {
    await freshUnlocked();
    expect(await vault.isInitialized()).toBe(true);
    vault.lock();
    expect(vault.isUnlocked()).toBe(false);
    await vault.unlock(PASSCODE);
    expect(vault.isUnlocked()).toBe(true);
  });

  it('refuses a wrong passcode and stays locked', async () => {
    await freshUnlocked();
    vault.lock();
    await expect(vault.unlock('000000')).rejects.toThrow('DECRYPT_FAILED');
    expect(vault.isUnlocked()).toBe(false);
  });

  it('encrypts file content at rest and decrypts it on demand', async () => {
    await freshUnlocked();
    const content = utf8('این یک فایل محرمانه است');
    const file = await vault.addFile({ name: 'محرمانه.txt', mime: 'text/plain', bytes: content });

    const raw = await storage.getBlob(file.storageKey);
    expect(raw).not.toBeNull();
    // Ciphertext must not contain the plaintext bytes anywhere.
    expect(Buffer.from(raw as Uint8Array).toString('utf8')).not.toContain('محرمانه');

    const decrypted = await vault.readFileBytes(file.id);
    expect(fromUtf8(decrypted)).toBe('این یک فایل محرمانه است');
  });

  it('refuses to read files while locked', async () => {
    await freshUnlocked();
    const file = await vault.addFile({ name: 'a.txt', mime: 'text/plain', bytes: utf8('x') });
    vault.lock();
    await expect(vault.readFileBytes(file.id)).rejects.toThrow('VAULT_LOCKED');
    await expect(vault.listFiles()).rejects.toThrow('VAULT_LOCKED');
  });

  it('cannot decrypt a blob moved to another file id', async () => {
    await freshUnlocked();
    const a = await vault.addFile({ name: 'a.txt', mime: 'text/plain', bytes: utf8('A') });
    const b = await vault.addFile({ name: 'b.txt', mime: 'text/plain', bytes: utf8('B') });
    const blobA = await storage.getBlob(a.storageKey);
    await storage.putBlob(b.storageKey, blobA as Uint8Array);
    await expect(vault.readFileBytes(b.id)).rejects.toThrow('DECRYPT_FAILED');
  });

  it('creates folders and rejects duplicate sibling names', async () => {
    await freshUnlocked();
    const travel = await vault.createFolder('سفر', null);
    await vault.createFolder('کار', null);
    expect(await vault.listFolders()).toHaveLength(2);
    await expect(vault.createFolder('سفر', null)).rejects.toThrow('INVALID_FOLDER_NAME');
    await expect(vault.createFolder('سفر', travel.id)).resolves.toBeDefined();
  });

  it('cascades folder deletion to nested files and blobs', async () => {
    await freshUnlocked();
    const parent = await vault.createFolder('والد', null);
    const child = await vault.createFolder('فرزند', parent.id);
    const file = await vault.addFile({
      name: 'x.txt',
      mime: 'text/plain',
      bytes: utf8('x'),
      folderId: child.id,
    });
    await vault.deleteFolder(parent.id);
    expect(await vault.listFolders()).toHaveLength(0);
    expect(await vault.listFiles()).toHaveLength(0);
    expect(await storage.getBlob(file.storageKey)).toBeNull();
  });

  it('moves files to trash and restores them', async () => {
    await freshUnlocked();
    const file = await vault.addFile({ name: 'x.txt', mime: 'text/plain', bytes: utf8('x') });
    await vault.trashFile(file.id);
    const trashed = (await vault.listFiles())[0];
    expect(trashed?.deletedAt).toBeTypeOf('number');
    await vault.restoreFile(file.id);
    expect((await vault.listFiles())[0]?.deletedAt).toBeNull();
  });

  it('purges only trash older than the retention window', async () => {
    await freshUnlocked();
    const old = await vault.addFile({ name: 'old.txt', mime: 'text/plain', bytes: utf8('o') });
    const recent = await vault.addFile({ name: 'new.txt', mime: 'text/plain', bytes: utf8('n') });
    await vault.updateFile(old.id, { deletedAt: Date.now() - 40 * 24 * 60 * 60 * 1000 });
    await vault.trashFile(recent.id);

    const purged = await vault.purgeExpiredTrash();
    expect(purged).toBe(1);
    const remaining = await vault.listFiles();
    expect(remaining.map((file) => file.name)).toEqual(['new.txt']);
  });

  it('keeps content readable after a passcode change', async () => {
    const { recoveryCode } = await vault.createVault(PASSCODE);
    const file = await vault.addFile({ name: 'k.txt', mime: 'text/plain', bytes: utf8('کلید') });
    await vault.changePasscode('newpass', recoveryCode);
    vault.lock();
    await expect(vault.unlock(PASSCODE)).rejects.toThrow('DECRYPT_FAILED');
    await vault.unlock('newpass');
    expect(fromUtf8(await vault.readFileBytes(file.id))).toBe('کلید');
  });

  it('unlocks with the recovery code and reads existing content', async () => {
    const { recoveryCode } = await vault.createVault(PASSCODE);
    const file = await vault.addFile({ name: 'r.txt', mime: 'text/plain', bytes: utf8('بازیابی') });
    vault.lock();
    await vault.unlockWithRecovery(recoveryCode);
    expect(fromUtf8(await vault.readFileBytes(file.id))).toBe('بازیابی');
  });

  it('wipes everything on deleteEverything', async () => {
    await freshUnlocked();
    await vault.addFile({ name: 'x.txt', mime: 'text/plain', bytes: utf8('x') });
    await vault.createFolder('f', null);
    await vault.deleteEverything();
    expect(await vault.isInitialized()).toBe(false);
    expect(vault.isUnlocked()).toBe(false);
    await vault.unlock(PASSCODE).catch(() => undefined);
    expect(await storage.listFiles()).toHaveLength(0);
  });

  it('remembers onboarding state', async () => {
    expect(await vault.isOnboarded()).toBe(false);
    await vault.markOnboarded();
    expect(await vault.isOnboarded()).toBe(true);
  });
});
