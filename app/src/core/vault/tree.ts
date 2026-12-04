import type { FolderId, VaultFolder } from './types.ts';

export interface FolderNode {
  readonly folder: VaultFolder;
  readonly children: readonly FolderNode[];
}

/**
 * Builds the folder tree from a flat list.
 *
 * Folders whose parent is missing, or that sit inside a cycle created by
 * corrupted data, are surfaced at the root instead of being dropped — silently
 * losing a user's folder would be worse than showing it in the wrong place.
 */
export function buildTree(folders: readonly VaultFolder[]): readonly FolderNode[] {
  const byId = new Map<FolderId, VaultFolder>();
  for (const folder of folders) byId.set(folder.id, folder);

  const effectiveParent = new Map<FolderId, FolderId | null>();
  for (const folder of folders) {
    const parentExists = folder.parentId !== null && byId.has(folder.parentId);
    effectiveParent.set(folder.id, parentExists ? folder.parentId : null);
  }

  // Anything unreachable from the root is part of a cycle: promote it.
  const reachable = new Set<FolderId>();
  const markReachable = (id: FolderId | null): void => {
    const children = folders.filter((folder) => effectiveParent.get(folder.id) === id);
    for (const child of children) {
      if (reachable.has(child.id)) continue;
      reachable.add(child.id);
      markReachable(child.id);
    }
  };
  markReachable(null);
  for (const folder of folders) {
    if (!reachable.has(folder.id)) effectiveParent.set(folder.id, null);
  }

  const build = (parentId: FolderId | null, seen: Set<FolderId>): FolderNode[] =>
    folders
      .filter((folder) => effectiveParent.get(folder.id) === parentId && !seen.has(folder.id))
      .sort((a, b) => a.name.localeCompare(b.name, 'fa'))
      .map((folder) => {
        const nextSeen = new Set(seen);
        nextSeen.add(folder.id);
        return { folder, children: build(folder.id, nextSeen) };
      });

  return build(null, new Set());
}

/** Ids of a folder and everything beneath it. Used for cascading deletes. */
export function collectDescendants(
  folders: readonly VaultFolder[],
  rootId: FolderId,
): readonly FolderId[] {
  const result: FolderId[] = [rootId];
  const queue: FolderId[] = [rootId];
  while (queue.length > 0) {
    const current = queue.shift() as FolderId;
    for (const folder of folders) {
      if (folder.parentId === current && !result.includes(folder.id)) {
        result.push(folder.id);
        queue.push(folder.id);
      }
    }
  }
  return result;
}

/** Root → folder path, used for the breadcrumb bar. */
export function folderPath(
  folders: readonly VaultFolder[],
  folderId: FolderId | null,
): readonly VaultFolder[] {
  const byId = new Map(folders.map((folder) => [folder.id, folder]));
  const path: VaultFolder[] = [];
  let cursor = folderId;
  const guard = new Set<FolderId>();
  while (cursor) {
    if (guard.has(cursor)) break;
    guard.add(cursor);
    const folder = byId.get(cursor);
    if (!folder) break;
    path.unshift(folder);
    cursor = folder.parentId;
  }
  return path;
}

/** Prevents moving a folder into itself or one of its own descendants. */
export function canMoveFolder(
  folders: readonly VaultFolder[],
  folderId: FolderId,
  targetParentId: FolderId | null,
): boolean {
  if (folderId === targetParentId) return false;
  if (targetParentId === null) return true;
  const descendants = collectDescendants(folders, folderId);
  return !descendants.includes(targetParentId);
}

/** Rejects empty names and duplicate siblings, which the UI relies on. */
export function isValidFolderName(
  folders: readonly VaultFolder[],
  name: string,
  parentId: FolderId | null,
  ignoreId?: FolderId,
): boolean {
  const trimmed = name.trim();
  if (trimmed.length === 0 || trimmed.length > 60) return false;
  return !folders.some(
    (folder) =>
      folder.id !== ignoreId &&
      folder.parentId === parentId &&
      folder.name.trim().toLowerCase() === trimmed.toLowerCase(),
  );
}
