import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { useI18n } from '../../i18n/index.tsx';
import { formatBytes, folderStats, queryFiles } from '../../core/vault/query.ts';
import { folderPath } from '../../core/vault/tree.ts';
import type { VaultService } from '../../core/vault/service.ts';
import {
  detectKind,
  type FileKind,
  type SortKey,
  type VaultFile,
  type VaultFolder,
  type VaultScope,
} from '../../core/vault/types.ts';
import { Notice, Sheet, Toast, TopBar } from '../components/common.tsx';

const KIND_ICON: Record<FileKind, string> = {
  image: '🖼',
  video: '🎬',
  audio: '🎵',
  document: '📄',
  archive: '🗜',
  other: '📎',
};

const KIND_FILTERS: readonly { kind: FileKind; labelKey: 'filterImages' | 'filterVideos' | 'filterAudio' | 'filterDocs' | 'filterArchives' }[] = [
  { kind: 'image', labelKey: 'filterImages' },
  { kind: 'video', labelKey: 'filterVideos' },
  { kind: 'audio', labelKey: 'filterAudio' },
  { kind: 'document', labelKey: 'filterDocs' },
  { kind: 'archive', labelKey: 'filterArchives' },
];

function formatDate(timestamp: number, locale: 'fa' | 'en'): string {
  return new Intl.DateTimeFormat(locale === 'fa' ? 'fa-IR' : 'en-US', {
    year: 'numeric',
    month: 'short',
    day: 'numeric',
  }).format(new Date(timestamp));
}

export function Vault({
  vault,
  onLock,
  onOpenSettings,
}: {
  vault: VaultService;
  onLock: () => void;
  onOpenSettings: () => void;
}) {
  const { t, locale } = useI18n();
  const [files, setFiles] = useState<readonly VaultFile[]>([]);
  const [folders, setFolders] = useState<readonly VaultFolder[]>([]);
  const [folderId, setFolderId] = useState<string | null>(null);
  const [search, setSearch] = useState('');
  const [scope, setScope] = useState<VaultScope>('active');
  const [kinds, setKinds] = useState<readonly FileKind[]>([]);
  const [sort, setSort] = useState<SortKey>('date');
  const [selected, setSelected] = useState<VaultFile | null>(null);
  const [toast, setToast] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const [newFolderOpen, setNewFolderOpen] = useState(false);
  const [newFolderName, setNewFolderName] = useState('');
  const [sortOpen, setSortOpen] = useState(false);
  const fileInput = useRef<HTMLInputElement>(null);

  const reload = useCallback(async () => {
    const [nextFiles, nextFolders] = await Promise.all([vault.listFiles(), vault.listFolders()]);
    setFiles(nextFiles);
    setFolders(nextFolders);
  }, [vault]);

  useEffect(() => {
    void reload();
    void vault.purgeExpiredTrash().then((count) => {
      if (count > 0) void reload();
    });
  }, [reload, vault]);

  useEffect(() => {
    if (!toast) return;
    const timer = setTimeout(() => setToast(null), 2200);
    return () => clearTimeout(timer);
  }, [toast]);

  const visibleFiles = useMemo(
    () =>
      queryFiles(files, {
        search,
        folderId: search.trim() ? undefined : folderId,
        kinds,
        scope,
        sort,
        direction: sort === 'name' ? 'asc' : 'desc',
      }),
    [files, search, folderId, kinds, scope, sort],
  );

  const childFolders = useMemo(() => {
    if (scope !== 'active' || search.trim()) return [];
    return folders
      .filter((folder) => folder.parentId === folderId)
      .sort((a, b) => a.name.localeCompare(b.name, 'fa'));
  }, [folders, folderId, scope, search]);

  const breadcrumb = useMemo(() => folderPath(folders, folderId), [folders, folderId]);

  const addFiles = async (list: FileList | null) => {
    if (!list || list.length === 0) return;
    setBusy(true);
    let added = 0;
    try {
      for (const file of Array.from(list)) {
        try {
          const bytes = new Uint8Array(await file.arrayBuffer());
          await vault.addFile({
            name: file.name,
            mime: file.type || 'application/octet-stream',
            bytes,
            folderId,
          });
          added += 1;
        } catch {
          setToast(t('addFileError'));
        }
      }
      if (added > 0) setToast(t('filesAdded', { count: added }));
      await reload();
    } finally {
      setBusy(false);
      if (fileInput.current) fileInput.current.value = '';
    }
  };

  const createFolder = async () => {
    try {
      const created = await vault.createFolder(newFolderName, folderId);
      setFolderId(created.id);
      setNewFolderOpen(false);
      setNewFolderName('');
      await reload();
    } catch {
      setToast(t('emptySearch'));
    }
  };

  const title =
    scope === 'trash' ? t('trash') : breadcrumb.length > 0 ? breadcrumb[breadcrumb.length - 1]?.name ?? t('home') : t('home');

  return (
    <div className="screen" style={{ paddingBottom: 110 }}>
      <TopBar
        title={title}
        onBack={folderId && scope === 'active' ? () => setFolderId(breadcrumb[breadcrumb.length - 2]?.id ?? null) : undefined}
        actions={
          <>
            <button className="icon-btn" type="button" onClick={onOpenSettings} aria-label={t('settings')}>
              ⚙
            </button>
            <button className="icon-btn" type="button" onClick={onLock} aria-label={t('lockNow')}>
              🔒
            </button>
          </>
        }
      />

      <div className="search-bar">
        <span aria-hidden="true">🔍</span>
        <input
          value={search}
          onChange={(event) => setSearch(event.target.value)}
          placeholder={t('searchPlaceholder')}
          aria-label={t('searchPlaceholder')}
        />
      </div>

      <div className="chip-row">
        <button className="chip" aria-pressed={scope === 'active'} type="button" onClick={() => { setScope('active'); setFolderId(null); }}>
          {t('allFiles')}
        </button>
        <button className="chip" aria-pressed={scope === 'trash'} type="button" onClick={() => setScope('trash')}>
          {t('trash')}
        </button>
        {KIND_FILTERS.map((item) => (
          <button
            key={item.kind}
            className="chip"
            aria-pressed={kinds.includes(item.kind)}
            type="button"
            onClick={() =>
              setKinds(kinds.includes(item.kind) ? kinds.filter((k) => k !== item.kind) : [...kinds, item.kind])
            }
          >
            {t(item.labelKey)}
          </button>
        ))}
        <button className="chip" type="button" onClick={() => setSortOpen(true)}>
          {t('sortBy')} · {t(sort === 'name' ? 'sortName' : sort === 'size' ? 'sortSize' : 'sortDate')}
        </button>
      </div>

      {scope === 'active' && !search.trim() && childFolders.length > 0 ? (
        <div>
          <div className="section-title">
            <span>{t('folders')}</span>
            <button type="button" className="btn-ghost" onClick={() => setNewFolderOpen(true)} style={{ fontSize: 12 }}>
              + {t('newFolder')}
            </button>
          </div>
          <div className="grid" style={{ marginTop: 8 }}>
            {childFolders.map((folder) => {
              const counts = folderStats(files, folder.id);
              return (
                <button key={folder.id} className="folder-card" type="button" onClick={() => setFolderId(folder.id)}>
                  <span className="folder-icon" aria-hidden="true">
                    📁
                  </span>
                  <span className="folder-name">{folder.name}</span>
                  <span className="file-sub">{t('itemsCount', { count: counts.fileCount })}</span>
                </button>
              );
            })}
          </div>
        </div>
      ) : null}

      <div className="list">
        {visibleFiles.length === 0 ? (
          <div className="center-screen" style={{ padding: '48px 0', gap: 8 }}>
            <div style={{ fontSize: 34 }} aria-hidden="true">
              {scope === 'trash' ? '🗑' : search ? '🔎' : '📂'}
            </div>
            <p className="muted" style={{ fontWeight: 600 }}>
              {scope === 'trash' ? t('emptyTrash') : search ? t('emptySearch') : t('emptyTitle')}
            </p>
            {!search && scope === 'active' ? <p className="faint">{t('emptyBody')}</p> : null}
          </div>
        ) : (
          visibleFiles.map((file) => (
            <button key={file.id} className="file-row" type="button" onClick={() => setSelected(file)}>
              <span className="file-thumb" aria-hidden="true">
                {KIND_ICON[detectKind(file.mime, file.name)]}
              </span>
              <span className="file-meta">
                <span className="file-name">{file.name}</span>
                <span className="file-sub">
                  {formatBytes(file.size, locale)} · {formatDate(file.modifiedAt, locale)}
                  {file.favorite ? ' · ★' : ''}
                </span>
              </span>
            </button>
          ))
        )}
      </div>

      {scope === 'active' ? (
        <>
          <button className="fab" type="button" onClick={() => fileInput.current?.click()} aria-label={t('addFiles')}>
            +
          </button>
          <input
            ref={fileInput}
            type="file"
            multiple
            hidden
            onChange={(event) => void addFiles(event.target.files)}
          />
        </>
      ) : null}

      {busy ? <Toast message={t('encrypting')} /> : toast ? <Toast message={toast} /> : null}

      {sortOpen ? (
        <Sheet onClose={() => setSortOpen(false)}>
          <h2 className="h2">{t('sortBy')}</h2>
          {(['name', 'size', 'date'] as const).map((key) => (
            <button
              key={key}
              className="btn btn-block"
              style={sort === key ? { borderColor: 'var(--accent)', color: 'var(--accent)' } : undefined}
              type="button"
              onClick={() => {
                setSort(key);
                setSortOpen(false);
              }}
            >
              {t(key === 'name' ? 'sortName' : key === 'size' ? 'sortSize' : 'sortDate')}
            </button>
          ))}
        </Sheet>
      ) : null}

      {newFolderOpen ? (
        <Sheet onClose={() => setNewFolderOpen(false)}>
          <h2 className="h2">{t('newFolder')}</h2>
          <div className="field">
            <label className="field-label" htmlFor="folder-name">
              {t('folderName')}
            </label>
            <input
              id="folder-name"
              value={newFolderName}
              onChange={(event) => setNewFolderName(event.target.value)}
              onKeyDown={(event) => {
                if (event.key === 'Enter') void createFolder();
              }}
            />
          </div>
          <div style={{ display: 'flex', gap: 10 }}>
            <button className="btn" style={{ flex: 1 }} type="button" onClick={() => setNewFolderOpen(false)}>
              {t('cancel')}
            </button>
            <button className="btn btn-primary" style={{ flex: 1 }} type="button" onClick={() => void createFolder()}>
              {t('create')}
            </button>
          </div>
        </Sheet>
      ) : null}

      {selected ? (
        <FileDetail
          vault={vault}
          file={selected}
          folders={folders}
          onClose={() => setSelected(null)}
          onChanged={async () => {
            await reload();
            setSelected(null);
          }}
        />
      ) : null}
    </div>
  );
}

function FileDetail({
  vault,
  file,
  folders,
  onClose,
  onChanged,
}: {
  vault: VaultService;
  file: VaultFile;
  folders: readonly VaultFolder[];
  onClose: () => void;
  onChanged: () => Promise<void>;
}) {
  const { t, locale } = useI18n();
  const [previewUrl, setPreviewUrl] = useState<string | null>(null);
  const [previewError, setPreviewError] = useState(false);
  const [moveOpen, setMoveOpen] = useState(false);
  const kind = detectKind(file.mime, file.name);

  useEffect(() => {
    let url: string | null = null;
    let cancelled = false;
    if (kind === 'image' || kind === 'video' || kind === 'audio') {
      void vault
        .readFileBytes(file.id)
        .then((bytes) => {
          if (cancelled) return;
          const blob = new Blob([bytes as unknown as BlobPart], { type: file.mime });
          url = URL.createObjectURL(blob);
          setPreviewUrl(url);
        })
        .catch(() => setPreviewError(true));
    }
    return () => {
      cancelled = true;
      if (url) URL.revokeObjectURL(url);
    };
  }, [file, kind, vault]);

  const folderName =
    file.folderId === null
      ? t('rootFolder')
      : folders.find((folder) => folder.id === file.folderId)?.name ?? t('rootFolder');

  return (
    <Sheet onClose={onClose}>
      <h2 className="h2">{t('detailTitle')}</h2>

      {previewUrl && kind === 'image' ? (
        <img src={previewUrl} alt={file.name} style={{ width: '100%', borderRadius: 'var(--radius)' }} />
      ) : null}
      {previewUrl && kind === 'video' ? (
        <video src={previewUrl} controls style={{ width: '100%', borderRadius: 'var(--radius)' }} />
      ) : null}
      {previewUrl && kind === 'audio' ? <audio src={previewUrl} controls style={{ width: '100%' }} /> : null}
      {previewError ? <Notice tone="warn">{t('addFileError')}</Notice> : null}

      <div className="card" style={{ padding: 0 }}>
        <div className="row" style={{ paddingInline: 16 }}>
          <span className="row-label">{t('fieldName')}</span>
          <span className="row-value">{file.name}</span>
        </div>
        <div className="row" style={{ paddingInline: 16 }}>
          <span className="row-label">{t('fieldType')}</span>
          <span className="row-value">{file.mime}</span>
        </div>
        <div className="row" style={{ paddingInline: 16 }}>
          <span className="row-label">{t('fieldSize')}</span>
          <span className="row-value">{formatBytes(file.size, locale)}</span>
        </div>
        <div className="row" style={{ paddingInline: 16 }}>
          <span className="row-label">{t('fieldCreated')}</span>
          <span className="row-value">{formatDate(file.createdAt, locale)}</span>
        </div>
        <div className="row" style={{ paddingInline: 16 }}>
          <span className="row-label">{t('fieldModified')}</span>
          <span className="row-value">{formatDate(file.modifiedAt, locale)}</span>
        </div>
        <div className="row" style={{ paddingInline: 16 }}>
          <span className="row-label">{t('fieldFolder')}</span>
          <span className="row-value">{folderName}</span>
        </div>
        <div className="row" style={{ paddingInline: 16 }}>
          <span className="row-label">{t('fieldStorage')}</span>
          <span className="row-value">{t('storageEncrypted')}</span>
        </div>
      </div>

      <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 10 }}>
        <button
          className="btn"
          type="button"
          onClick={async () => {
            await vault.updateFile(file.id, { favorite: !file.favorite });
            await onChanged();
          }}
        >
          {file.favorite ? t('favoriteRemove') : t('favoriteAdd')}
        </button>
        <button className="btn" type="button" onClick={() => setMoveOpen(true)}>
          {t('moveTo')}
        </button>
        {file.deletedAt ? (
          <>
            <button
              className="btn"
              type="button"
              onClick={async () => {
                await vault.restoreFile(file.id);
                await onChanged();
              }}
            >
              {t('restore')}
            </button>
            <button
              className="btn btn-danger"
              type="button"
              onClick={async () => {
                await vault.purgeFile(file.id);
                await onChanged();
              }}
            >
              {t('delete')}
            </button>
          </>
        ) : (
          <button
            className="btn btn-danger"
            style={{ gridColumn: '1 / -1' }}
            type="button"
            onClick={async () => {
              await vault.trashFile(file.id);
              await onChanged();
            }}
          >
            {t('delete')}
          </button>
        )}
      </div>

      {moveOpen ? (
        <div className="list">
          <span className="field-label">{t('moveTo')}</span>
          <button
            className="btn btn-block"
            type="button"
            onClick={async () => {
              await vault.updateFile(file.id, { folderId: null });
              await onChanged();
            }}
          >
            {t('rootFolder')}
          </button>
          {folders.map((folder) => (
            <button
              key={folder.id}
              className="btn btn-block"
              type="button"
              onClick={async () => {
                await vault.updateFile(file.id, { folderId: folder.id });
                await onChanged();
              }}
            >
              {folder.name}
            </button>
          ))}
        </div>
      ) : null}
    </Sheet>
  );
}
