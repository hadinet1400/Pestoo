import { describe, expect, it } from 'vitest';
import {
  buildTree,
  canMoveFolder,
  collectDescendants,
  folderPath,
  isValidFolderName,
} from './tree.ts';
import { filesInFolder, folderStats, formatBytes, normalizeForSearch, queryFiles } from './query.ts';
import { detectKind, isExpired, type VaultFile, type VaultFolder } from './types.ts';

const folder = (id: string, name: string, parentId: string | null = null): VaultFolder => ({
  id,
  name,
  parentId,
  createdAt: 0,
});

const file = (overrides: Partial<VaultFile> & Pick<VaultFile, 'id' | 'name'>): VaultFile => ({
  folderId: null,
  mime: 'application/octet-stream',
  size: 1000,
  createdAt: 0,
  modifiedAt: 0,
  tags: [],
  favorite: false,
  storageKey: `blob-${overrides.id}`,
  ...overrides,
});

describe('folder tree', () => {
  const folders = [
    folder('root-a', 'سفر'),
    folder('a1', 'کیش', 'root-a'),
    folder('a2', 'شمال', 'root-a'),
    folder('b1', 'کار'),
  ];

  it('nests children under their parent', () => {
    const tree = buildTree(folders);
    expect(tree).toHaveLength(2);
    const travel = tree.find((node) => node.folder.id === 'root-a');
    expect(travel?.children.map((child) => child.folder.name)).toEqual(['شمال', 'کیش']);
  });

  it('surfaces orphaned folders at the root instead of losing them', () => {
    const tree = buildTree([...folders, folder('orphan', 'بی‌والد', 'missing')]);
    expect(tree.some((node) => node.folder.id === 'orphan')).toBe(true);
  });

  it('does not hang on a corrupted cycle', () => {
    const cyclic = [folder('x', 'X', 'y'), folder('y', 'Y', 'x')];
    expect(() => buildTree(cyclic)).not.toThrow();
    expect(buildTree(cyclic)).toHaveLength(2);
  });

  it('collects descendants for cascading deletes', () => {
    expect([...collectDescendants(folders, 'root-a')].sort()).toEqual(['a1', 'a2', 'root-a']);
  });

  it('builds the breadcrumb path', () => {
    expect(folderPath(folders, 'a1').map((f) => f.name)).toEqual(['سفر', 'کیش']);
  });

  it('blocks moving a folder into its own descendant', () => {
    expect(canMoveFolder(folders, 'root-a', 'a1')).toBe(false);
    expect(canMoveFolder(folders, 'a1', 'root-a')).toBe(true);
    expect(canMoveFolder(folders, 'a1', null)).toBe(true);
    expect(canMoveFolder(folders, 'a1', 'a1')).toBe(false);
  });

  it('rejects duplicate sibling names but allows duplicates elsewhere', () => {
    expect(isValidFolderName(folders, 'سفر', null)).toBe(false);
    expect(isValidFolderName(folders, 'سفر', 'b1')).toBe(true);
    expect(isValidFolderName(folders, '   ', null)).toBe(false);
    expect(isValidFolderName(folders, 'سفر', null, 'root-a')).toBe(true);
  });
});

describe('search normalization', () => {
  it('treats Arabic and Persian yeh/kaf as the same letter', () => {
    expect(normalizeForSearch('كيك')).toBe(normalizeForSearch('کیک'));
  });

  it('ignores diacritics, ZWNJ and digit script', () => {
    expect(normalizeForSearch('عكس‌هاي ۱۴۰۳')).toBe(normalizeForSearch('عکس های 1403'));
  });
});

describe('query', () => {
  const files = [
    file({ id: '1', name: 'عکس سفر.jpg', mime: 'image/jpeg', size: 300, modifiedAt: 30, tags: ['سفر'] }),
    file({ id: '2', name: 'ویدیو تولد.mp4', mime: 'video/mp4', size: 900, modifiedAt: 20, folderId: 'f1' }),
    file({ id: '3', name: 'قرارداد.pdf', mime: 'application/pdf', size: 100, modifiedAt: 10, favorite: true }),
    file({ id: '4', name: 'حذف‌شده.jpg', mime: 'image/jpeg', size: 50, deletedAt: 5 }),
  ];

  it('excludes trash by default and shows it on request', () => {
    expect(queryFiles(files)).toHaveLength(3);
    expect(queryFiles(files, { scope: 'all' })).toHaveLength(4);
    expect(queryFiles(files, { scope: 'trash' }).map((f) => f.id)).toEqual(['4']);
  });

  it('finds files by name regardless of Arabic/Persian spelling', () => {
    expect(queryFiles(files, { search: 'عكس' }).map((f) => f.id)).toEqual(['1']);
  });

  it('finds files by tag', () => {
    expect(queryFiles(files, { search: 'سفر' }).map((f) => f.id)).toEqual(['1']);
  });

  it('narrows with multiple tokens', () => {
    expect(queryFiles(files, { search: 'عکس سفر' })).toHaveLength(1);
    expect(queryFiles(files, { search: 'عکس تولد' })).toHaveLength(0);
  });

  it('filters by kind', () => {
    expect(queryFiles(files, { kinds: ['video'] }).map((f) => f.id)).toEqual(['2']);
    expect(queryFiles(files, { kinds: ['image', 'document'] }).map((f) => f.id).sort()).toEqual(['1', '3']);
  });

  it('filters by folder and favourites', () => {
    expect(queryFiles(files, { folderId: 'f1' }).map((f) => f.id)).toEqual(['2']);
    expect(queryFiles(files, { favoritesOnly: true }).map((f) => f.id)).toEqual(['3']);
  });

  it('sorts by name, size and date in both directions', () => {
    expect(queryFiles(files, { sort: 'size', direction: 'asc' }).map((f) => f.size)).toEqual([100, 300, 900]);
    expect(queryFiles(files, { sort: 'size', direction: 'desc' }).map((f) => f.size)).toEqual([900, 300, 100]);
    expect(queryFiles(files, { sort: 'date', direction: 'asc' }).map((f) => f.id)).toEqual(['3', '2', '1']);
  });

  it('does not mutate the input array', () => {
    const original = [...files];
    queryFiles(files, { sort: 'size', direction: 'asc' });
    expect(files).toEqual(original);
  });
});

describe('file helpers', () => {
  it('detects kind from mime and extension', () => {
    expect(detectKind('image/png')).toBe('image');
    expect(detectKind('video/mp4')).toBe('video');
    expect(detectKind('audio/mpeg')).toBe('audio');
    expect(detectKind('application/octet-stream', 'backup.zip')).toBe('archive');
    expect(detectKind('application/octet-stream', 'report.docx')).toBe('document');
    expect(detectKind('application/octet-stream', 'unknown')).toBe('other');
  });

  it('expires trash after the retention window', () => {
    const day = 24 * 60 * 60 * 1000;
    const trashed = file({ id: 't', name: 'x.jpg', deletedAt: 0 });
    expect(isExpired(trashed, 10 * day)).toBe(false);
    expect(isExpired(trashed, 40 * day)).toBe(true);
    expect(isExpired(file({ id: 'n', name: 'y.jpg' }), 40 * day)).toBe(false);
  });

  it('lists folder contents and totals', () => {
    const files = [
      file({ id: '1', name: 'a', folderId: 'f', size: 100 }),
      file({ id: '2', name: 'b', folderId: 'f', size: 200 }),
      file({ id: '3', name: 'c', folderId: 'f', size: 999, deletedAt: 1 }),
    ];
    expect(filesInFolder(files, 'f')).toHaveLength(2);
    expect(folderStats(files, 'f')).toEqual({ fileCount: 2, totalSize: 300 });
  });

  it('formats sizes in both locales', () => {
    expect(formatBytes(1536, 'en')).toBe('1.5 KB');
    expect(formatBytes(0, 'en')).toBe('0 B');
    expect(formatBytes(1536, 'fa')).toContain('KB');
  });
});
