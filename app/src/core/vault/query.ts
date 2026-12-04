import { detectKind, type FileKind, type VaultFile, type VaultQuery } from './types.ts';

/**
 * Persian/Arabic-aware normalization.
 *
 * Iranian users type the same word several ways: Arabic yeh vs Persian yeh,
 * Arabic kaf vs Persian kaf, with or without ZWNJ, with diacritics, and with
 * either digit set. All of them must find the same file.
 */
export function normalizeForSearch(input: string): string {
  return input
    .toLowerCase()
    .replace(/[ً-ْٰـ]/g, '') // harakat + tatweel
    .replace(/ي/g, 'ی') // Arabic yeh → Persian yeh
    .replace(/ك/g, 'ک') // Arabic kaf → Persian kaf
    .replace(/ة/g, 'ه') // teh marbuta → heh
    .replace(/[أإآ]/g, 'ا') // alef variants
    .replace(/‌/g, ' ') // ZWNJ → space
    .replace(/[۰-۹]/g, (d) => String(d.charCodeAt(0) - 0x06f0)) // Persian digits
    .replace(/[٠-٩]/g, (d) => String(d.charCodeAt(0) - 0x0660)) // Arabic digits
    .replace(/\s+/g, ' ')
    .trim();
}

function matchesText(file: VaultFile, needle: string): boolean {
  if (needle.length === 0) return true;
  const haystack = normalizeForSearch([file.name, ...file.tags].join(' '));
  // Every token must appear somewhere: "سفر ۱۴۰۳" narrows rather than widens.
  return needle.split(' ').every((token) => haystack.includes(token));
}

function compare(a: VaultFile, b: VaultFile, key: NonNullable<VaultQuery['sort']>): number {
  switch (key) {
    case 'size':
      return a.size - b.size;
    case 'date':
      return a.modifiedAt - b.modifiedAt;
    case 'name':
    default:
      return a.name.localeCompare(b.name, 'fa');
  }
}

export function queryFiles(
  files: readonly VaultFile[],
  query: VaultQuery = {},
): readonly VaultFile[] {
  const needle = normalizeForSearch(query.search ?? '');
  const kinds = query.kinds && query.kinds.length > 0 ? new Set<FileKind>(query.kinds) : null;
  const tags = query.tags && query.tags.length > 0 ? query.tags.map(normalizeForSearch) : null;

  const filtered = files.filter((file) => {
    const inTrash = file.deletedAt !== undefined && file.deletedAt !== null;
    const scope = query.scope ?? 'active';
    if (scope === 'active' && inTrash) return false;
    if (scope === 'trash' && !inTrash) return false;
    if (query.folderId !== undefined && file.folderId !== query.folderId) return false;
    if (query.favoritesOnly && !file.favorite) return false;
    if (kinds && !kinds.has(detectKind(file.mime, file.name))) return false;
    if (tags) {
      const fileTags = file.tags.map(normalizeForSearch);
      if (!tags.every((tag) => fileTags.includes(tag))) return false;
    }
    return matchesText(file, needle);
  });

  const sortKey = query.sort ?? 'date';
  const direction = query.direction ?? (sortKey === 'name' ? 'asc' : 'desc');
  const sign = direction === 'asc' ? 1 : -1;

  return [...filtered].sort((a, b) => sign * compare(a, b, sortKey));
}

/** Files directly inside a folder (null = vault root). */
export function filesInFolder(
  files: readonly VaultFile[],
  folderId: string | null,
): readonly VaultFile[] {
  return files.filter((file) => file.folderId === folderId && !file.deletedAt);
}

export interface FolderStats {
  readonly fileCount: number;
  readonly totalSize: number;
}

export function folderStats(files: readonly VaultFile[], folderId: string | null): FolderStats {
  let fileCount = 0;
  let totalSize = 0;
  for (const file of files) {
    if (file.folderId === folderId && !file.deletedAt) {
      fileCount += 1;
      totalSize += file.size;
    }
  }
  return { fileCount, totalSize };
}

export function formatBytes(bytes: number, locale: 'fa' | 'en'): string {
  const units = ['B', 'KB', 'MB', 'GB', 'TB'];
  let value = bytes;
  let unit = 0;
  while (value >= 1024 && unit < units.length - 1) {
    value /= 1024;
    unit += 1;
  }
  const digits = value >= 100 || unit === 0 ? 0 : 1;
  return `${new Intl.NumberFormat(locale === 'fa' ? 'fa-IR' : 'en-US', {
    maximumFractionDigits: digits,
  }).format(value)} ${units[unit]}`;
}
