export type FolderId = string;
export type FileId = string;

export interface VaultFolder {
  readonly id: FolderId;
  readonly name: string;
  readonly parentId: FolderId | null;
  readonly createdAt: number;
}

export interface VaultFile {
  readonly id: FileId;
  readonly name: string;
  readonly folderId: FolderId | null;
  readonly mime: string;
  readonly size: number;
  readonly createdAt: number;
  readonly modifiedAt: number;
  readonly tags: readonly string[];
  readonly favorite: boolean;
  /** Key of the encrypted blob in local storage. Never a plaintext path. */
  readonly storageKey: string;
  readonly width?: number;
  readonly height?: number;
  readonly durationMs?: number;
  /** Set when moved to trash; purged after the retention window. */
  readonly deletedAt?: number | null;
}

export type FileKind = 'image' | 'video' | 'audio' | 'document' | 'archive' | 'other';

export type SortKey = 'name' | 'size' | 'date';
export type SortDirection = 'asc' | 'desc';
/** active = live files, trash = deleted files, all = both. */
export type VaultScope = 'active' | 'trash' | 'all';

export interface VaultQuery {
  readonly search?: string;
  readonly folderId?: FolderId | null;
  readonly kinds?: readonly FileKind[];
  readonly tags?: readonly string[];
  readonly favoritesOnly?: boolean;
  readonly scope?: VaultScope;
  readonly sort?: SortKey;
  readonly direction?: SortDirection;
}

export const TRASH_RETENTION_DAYS = 30;

export function detectKind(mime: string, name = ''): FileKind {
  const lower = mime.toLowerCase();
  if (lower.startsWith('image/')) return 'image';
  if (lower.startsWith('video/')) return 'video';
  if (lower.startsWith('audio/')) return 'audio';

  const ext = name.slice(name.lastIndexOf('.') + 1).toLowerCase();
  if (['zip', 'rar', '7z', 'tar', 'gz'].includes(ext)) return 'archive';
  if (
    ['pdf', 'doc', 'docx', 'xls', 'xlsx', 'ppt', 'pptx', 'txt', 'rtf', 'csv', 'md'].includes(ext)
  ) {
    return 'document';
  }
  return 'other';
}

export function isExpired(file: VaultFile, now: number): boolean {
  // deletedAt can legitimately be 0, so test for null/undefined rather than falsiness.
  if (file.deletedAt === undefined || file.deletedAt === null) return false;
  return now - file.deletedAt > TRASH_RETENTION_DAYS * 24 * 60 * 60 * 1000;
}
