import type { VaultFile, VaultFolder } from '../vault/types.ts';

/**
 * Storage contract.
 *
 * Blobs are stored separately from metadata so that listing a folder never
 * has to touch megabytes of ciphertext. Everything in here is already
 * encrypted by the caller — this layer never sees plaintext file content.
 */
export interface VaultStorage {
  readMeta(key: string): Promise<string | null>;
  writeMeta(key: string, value: string): Promise<void>;
  deleteMeta(key: string): Promise<void>;

  listFolders(): Promise<readonly VaultFolder[]>;
  putFolder(folder: VaultFolder): Promise<void>;
  deleteFolder(id: string): Promise<void>;

  listFiles(): Promise<readonly VaultFile[]>;
  putFile(file: VaultFile): Promise<void>;
  deleteFile(id: string): Promise<void>;

  putBlob(key: string, data: Uint8Array): Promise<void>;
  getBlob(key: string): Promise<Uint8Array | null>;
  deleteBlob(key: string): Promise<void>;

  clearAll(): Promise<void>;
}

const DB_NAME = 'pestoo';
const DB_VERSION = 1;

function openDatabase(): Promise<IDBDatabase> {
  return new Promise((resolve, reject) => {
    const request = indexedDB.open(DB_NAME, DB_VERSION);
    request.onupgradeneeded = () => {
      const db = request.result;
      if (!db.objectStoreNames.contains('meta')) db.createObjectStore('meta');
      if (!db.objectStoreNames.contains('folders')) db.createObjectStore('folders', { keyPath: 'id' });
      if (!db.objectStoreNames.contains('files')) db.createObjectStore('files', { keyPath: 'id' });
      if (!db.objectStoreNames.contains('blobs')) db.createObjectStore('blobs');
    };
    request.onsuccess = () => resolve(request.result);
    request.onerror = () => reject(request.error);
  });
}

function requestToPromise<T>(request: IDBRequest<T>): Promise<T> {
  return new Promise((resolve, reject) => {
    request.onsuccess = () => resolve(request.result);
    request.onerror = () => reject(request.error);
  });
}

export class IndexedDbStorage implements VaultStorage {
  private db: Promise<IDBDatabase> | null = null;

  private open(): Promise<IDBDatabase> {
    if (!this.db) this.db = openDatabase();
    return this.db;
  }

  private async store(name: string, mode: IDBTransactionMode): Promise<IDBObjectStore> {
    const db = await this.open();
    return db.transaction(name, mode).objectStore(name);
  }

  async readMeta(key: string): Promise<string | null> {
    const value = await requestToPromise((await this.store('meta', 'readonly')).get(key));
    return typeof value === 'string' ? value : null;
  }

  async writeMeta(key: string, value: string): Promise<void> {
    await requestToPromise((await this.store('meta', 'readwrite')).put(value, key));
  }

  async deleteMeta(key: string): Promise<void> {
    await requestToPromise((await this.store('meta', 'readwrite')).delete(key));
  }

  async listFolders(): Promise<readonly VaultFolder[]> {
    return requestToPromise((await this.store('folders', 'readonly')).getAll());
  }

  async putFolder(folder: VaultFolder): Promise<void> {
    await requestToPromise((await this.store('folders', 'readwrite')).put(folder));
  }

  async deleteFolder(id: string): Promise<void> {
    await requestToPromise((await this.store('folders', 'readwrite')).delete(id));
  }

  async listFiles(): Promise<readonly VaultFile[]> {
    return requestToPromise((await this.store('files', 'readonly')).getAll());
  }

  async putFile(file: VaultFile): Promise<void> {
    await requestToPromise((await this.store('files', 'readwrite')).put(file));
  }

  async deleteFile(id: string): Promise<void> {
    await requestToPromise((await this.store('files', 'readwrite')).delete(id));
  }

  async putBlob(key: string, data: Uint8Array): Promise<void> {
    await requestToPromise((await this.store('blobs', 'readwrite')).put(data, key));
  }

  async getBlob(key: string): Promise<Uint8Array | null> {
    const value = await requestToPromise((await this.store('blobs', 'readonly')).get(key));
    return value instanceof Uint8Array ? value : null;
  }

  async deleteBlob(key: string): Promise<void> {
    await requestToPromise((await this.store('blobs', 'readwrite')).delete(key));
  }

  async clearAll(): Promise<void> {
    const db = await this.open();
    const names = ['meta', 'folders', 'files', 'blobs'];
    await new Promise<void>((resolve, reject) => {
      const tx = db.transaction(names, 'readwrite');
      for (const name of names) tx.objectStore(name).clear();
      tx.oncomplete = () => resolve();
      tx.onerror = () => reject(tx.error);
    });
  }
}

/** In-memory storage for tests and for browsers where IndexedDB is blocked. */
export class MemoryStorage implements VaultStorage {
  private meta = new Map<string, string>();
  private folders = new Map<string, VaultFolder>();
  private files = new Map<string, VaultFile>();
  private blobs = new Map<string, Uint8Array>();

  async readMeta(key: string): Promise<string | null> {
    return this.meta.get(key) ?? null;
  }
  async writeMeta(key: string, value: string): Promise<void> {
    this.meta.set(key, value);
  }
  async deleteMeta(key: string): Promise<void> {
    this.meta.delete(key);
  }
  async listFolders(): Promise<readonly VaultFolder[]> {
    return [...this.folders.values()];
  }
  async putFolder(folder: VaultFolder): Promise<void> {
    this.folders.set(folder.id, folder);
  }
  async deleteFolder(id: string): Promise<void> {
    this.folders.delete(id);
  }
  async listFiles(): Promise<readonly VaultFile[]> {
    return [...this.files.values()];
  }
  async putFile(file: VaultFile): Promise<void> {
    this.files.set(file.id, file);
  }
  async deleteFile(id: string): Promise<void> {
    this.files.delete(id);
  }
  async putBlob(key: string, data: Uint8Array): Promise<void> {
    this.blobs.set(key, data);
  }
  async getBlob(key: string): Promise<Uint8Array | null> {
    return this.blobs.get(key) ?? null;
  }
  async deleteBlob(key: string): Promise<void> {
    this.blobs.delete(key);
  }
  async clearAll(): Promise<void> {
    this.meta.clear();
    this.folders.clear();
    this.files.clear();
    this.blobs.clear();
  }
}

export function createStorage(): VaultStorage {
  if (typeof indexedDB === 'undefined') return new MemoryStorage();
  return new IndexedDbStorage();
}
