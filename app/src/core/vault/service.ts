import { decryptBytes, encryptBytes } from '../crypto/aes.ts';
import { randomBytes, toBase64 } from '../crypto/bytes.ts';
import {
  changePasscode,
  createVault,
  lockVault,
  unlockVault,
  unlockWithRecoveryCode,
  type VaultKeyEnvelope,
} from '../crypto/keys.ts';
import type { VaultStorage } from '../storage/db.ts';
import {
  collectDescendants,
  isValidFolderName,
} from '../vault/tree.ts';
import {
  isExpired,
  type FileId,
  type FolderId,
  type VaultFile,
  type VaultFolder,
} from '../vault/types.ts';

const ENVELOPE_META = 'key-envelope';
const ONBOARDED_META = 'onboarded';

export interface NewFileInput {
  readonly name: string;
  readonly mime: string;
  readonly bytes: Uint8Array;
  readonly folderId?: FolderId | null;
  readonly tags?: readonly string[];
}

export interface VaultSession {
  readonly dataKey: Uint8Array;
  readonly envelope: VaultKeyEnvelope;
}

function newId(): string {
  return toBase64(randomBytes(12)).replace(/[+/=]/g, '').slice(0, 16);
}

/**
 * Ties the crypto layer to storage.
 *
 * Every blob is encrypted with the vault data key and bound to its own id
 * through AAD, so a ciphertext moved to another file's record will refuse to
 * decrypt instead of silently showing the wrong content.
 */
export class VaultService {
  private session: VaultSession | null = null;

  constructor(private readonly storage: VaultStorage) {}

  async isInitialized(): Promise<boolean> {
    return (await this.storage.readMeta(ENVELOPE_META)) !== null;
  }

  async isOnboarded(): Promise<boolean> {
    return (await this.storage.readMeta(ONBOARDED_META)) === 'true';
  }

  async markOnboarded(): Promise<void> {
    await this.storage.writeMeta(ONBOARDED_META, 'true');
  }

  async createVault(passcode: string): Promise<{ recoveryCode: string }> {
    const created = await createVault(passcode);
    await this.storage.writeMeta(ENVELOPE_META, JSON.stringify(serializeEnvelope(created.vault.envelope)));
    this.session = created.vault;
    return { recoveryCode: created.recoveryCode };
  }

  async unlock(passcode: string): Promise<void> {
    const envelope = await this.loadEnvelope();
    this.session = await unlockVault(passcode, envelope);
  }

  async unlockWithRecovery(code: string): Promise<void> {
    const envelope = await this.loadEnvelope();
    this.session = await unlockWithRecoveryCode(code, envelope);
  }

  lock(): void {
    if (this.session) lockVault(this.session);
    this.session = null;
  }

  isUnlocked(): boolean {
    return this.session !== null;
  }

  private requireSession(): VaultSession {
    if (!this.session) throw new Error('VAULT_LOCKED');
    return this.session;
  }

  private async loadEnvelope(): Promise<VaultKeyEnvelope> {
    const raw = await this.storage.readMeta(ENVELOPE_META);
    if (!raw) throw new Error('VAULT_NOT_INITIALIZED');
    const parsed = JSON.parse(raw) as {
      version: 1;
      kdf: { kdf: 'pbkdf2-sha512'; iterations: number; salt: string };
      wrappedDataKey: string;
      wrappedRecoveryKey: string;
    };
    return {
      version: 1,
      kdf: {
        kdf: parsed.kdf.kdf,
        iterations: parsed.kdf.iterations,
        salt: base64ToBytes(parsed.kdf.salt),
      },
      wrappedDataKey: parsed.wrappedDataKey,
      wrappedRecoveryKey: parsed.wrappedRecoveryKey,
    };
  }

  async addFile(input: NewFileInput): Promise<VaultFile> {
    const { dataKey } = this.requireSession();
    const id = newId();
    const storageKey = `blob-${id}`;
    const ciphertext = await encryptBytes(input.bytes, dataKey, `file:${id}`);
    await this.storage.putBlob(storageKey, ciphertext);

    const now = Date.now();
    const file: VaultFile = {
      id,
      name: input.name,
      folderId: input.folderId ?? null,
      mime: input.mime,
      size: input.bytes.length,
      createdAt: now,
      modifiedAt: now,
      tags: input.tags ?? [],
      favorite: false,
      storageKey,
      deletedAt: null,
    };
    await this.storage.putFile(file);
    return file;
  }

  async readFileBytes(fileId: FileId): Promise<Uint8Array> {
    const { dataKey } = this.requireSession();
    const files = await this.storage.listFiles();
    const file = files.find((item) => item.id === fileId);
    if (!file) throw new Error('FILE_NOT_FOUND');
    const ciphertext = await this.storage.getBlob(file.storageKey);
    if (!ciphertext) throw new Error('BLOB_NOT_FOUND');
    return decryptBytes(ciphertext, dataKey, `file:${fileId}`);
  }

  async listFiles(): Promise<readonly VaultFile[]> {
    this.requireSession();
    return this.storage.listFiles();
  }

  async listFolders(): Promise<readonly VaultFolder[]> {
    this.requireSession();
    return this.storage.listFolders();
  }

  async createFolder(name: string, parentId: FolderId | null): Promise<VaultFolder> {
    this.requireSession();
    const folders = await this.storage.listFolders();
    if (!isValidFolderName(folders, name, parentId)) {
      throw new Error('INVALID_FOLDER_NAME');
    }
    const folder: VaultFolder = {
      id: newId(),
      name: name.trim(),
      parentId,
      createdAt: Date.now(),
    };
    await this.storage.putFolder(folder);
    return folder;
  }

  async deleteFolder(folderId: FolderId): Promise<void> {
    this.requireSession();
    const folders = await this.storage.listFolders();
    const ids = collectDescendants(folders, folderId);
    const files = await this.storage.listFiles();
    for (const file of files) {
      if (file.folderId && ids.includes(file.folderId)) {
        await this.storage.deleteBlob(file.storageKey);
        await this.storage.deleteFile(file.id);
      }
    }
    for (const id of ids) await this.storage.deleteFolder(id);
  }

  async renameFolder(folderId: FolderId, name: string): Promise<void> {
    this.requireSession();
    const folders = await this.storage.listFolders();
    const folder = folders.find((item) => item.id === folderId);
    if (!folder) throw new Error('FOLDER_NOT_FOUND');
    if (!isValidFolderName(folders, name, folder.parentId, folderId)) {
      throw new Error('INVALID_FOLDER_NAME');
    }
    await this.storage.putFolder({ ...folder, name: name.trim() });
  }

  async updateFile(
    fileId: FileId,
    patch: Partial<Pick<VaultFile, 'name' | 'folderId' | 'favorite' | 'tags' | 'deletedAt'>>,
  ): Promise<void> {
    this.requireSession();
    const files = await this.storage.listFiles();
    const file = files.find((item) => item.id === fileId);
    if (!file) throw new Error('FILE_NOT_FOUND');
    await this.storage.putFile({ ...file, ...patch, modifiedAt: Date.now() });
  }

  async trashFile(fileId: FileId): Promise<void> {
    await this.updateFile(fileId, { deletedAt: Date.now() });
  }

  async restoreFile(fileId: FileId): Promise<void> {
    await this.updateFile(fileId, { deletedAt: null });
  }

  async purgeFile(fileId: FileId): Promise<void> {
    this.requireSession();
    const files = await this.storage.listFiles();
    const file = files.find((item) => item.id === fileId);
    if (!file) return;
    await this.storage.deleteBlob(file.storageKey);
    await this.storage.deleteFile(fileId);
  }

  /** Permanently removes trash items past the retention window. */
  async purgeExpiredTrash(now = Date.now()): Promise<number> {
    this.requireSession();
    const files = await this.storage.listFiles();
    let purged = 0;
    for (const file of files) {
      if (isExpired(file, now)) {
        await this.purgeFile(file.id);
        purged += 1;
      }
    }
    return purged;
  }

  async changePasscode(newPasscode: string, recoveryCode: string): Promise<void> {
    const session = this.requireSession();
    const rotated = await changePasscode(session, newPasscode, recoveryCode);
    await this.storage.writeMeta(ENVELOPE_META, JSON.stringify(serializeEnvelope(rotated.envelope)));
    this.session = rotated;
  }

  /** Wipes every file, folder and key. Cannot be undone. */
  async deleteEverything(): Promise<void> {
    this.lock();
    await this.storage.clearAll();
  }
}

function serializeEnvelope(envelope: VaultKeyEnvelope) {
  return {
    version: envelope.version,
    kdf: {
      kdf: envelope.kdf.kdf,
      iterations: envelope.kdf.iterations,
      salt: toBase64(envelope.kdf.salt),
    },
    wrappedDataKey: envelope.wrappedDataKey,
    wrappedRecoveryKey: envelope.wrappedRecoveryKey,
  };
}

function base64ToBytes(value: string): Uint8Array {
  const binary = atob(value);
  const out = new Uint8Array(binary.length);
  for (let i = 0; i < binary.length; i += 1) out[i] = binary.charCodeAt(i);
  return out;
}
