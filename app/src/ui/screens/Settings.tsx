import { useEffect, useState } from 'react';
import { useI18n } from '../../i18n/index.tsx';
import { formatBytes } from '../../core/vault/query.ts';
import type { VaultService } from '../../core/vault/service.ts';
import { Notice, Sheet, TopBar } from '../components/common.tsx';

type Panel = 'main' | 'privacy' | 'about' | 'passcode';

export function Settings({
  vault,
  onLock,
  onBack,
  onDeleted,
  onChanged,
}: {
  vault: VaultService;
  onLock: () => void;
  onBack: () => void;
  onDeleted: () => void;
  onChanged: () => void;
}) {
  const { t, locale, setLocale } = useI18n();
  const [panel, setPanel] = useState<Panel>('main');
  const [stats, setStats] = useState({ fileCount: 0, totalSize: 0 });
  const [confirmDelete, setConfirmDelete] = useState(false);
  const [passcodeOpen, setPasscodeOpen] = useState(false);

  useEffect(() => {
    void vault.listFiles().then((files) => {
      const active = files.filter((file) => !file.deletedAt);
      setStats({
        fileCount: active.length,
        totalSize: active.reduce((sum, file) => sum + file.size, 0),
      });
    });
  }, [vault]);

  if (panel === 'privacy') {
    return (
      <div className="screen">
        <TopBar title={t('privacyTitle')} onBack={() => setPanel('main')} />
        <p className="muted">{t('privacyIntro')}</p>
        <div className="list">
          <Notice>{t('privacyNoNetwork')}</Notice>
          <Notice>{t('privacyNoKey')}</Notice>
          <Notice>{t('privacyNoAds')}</Notice>
          <Notice>{t('privacyMinimalAccess')}</Notice>
          <Notice>{t('privacyDeleteAnytime')}</Notice>
        </div>
      </div>
    );
  }

  if (panel === 'about') {
    return (
      <div className="screen">
        <TopBar title={t('aboutTitle')} onBack={() => setPanel('main')} />
        <div style={{ fontSize: 44, textAlign: 'center' }} aria-hidden="true">
          🔒
        </div>
        <h1 className="h1" style={{ textAlign: 'center' }}>
          {t('appName')}
        </h1>
        <p className="muted" style={{ textAlign: 'center' }}>
          {t('appTagline')}
        </p>
        <p className="muted">{t('aboutBody')}</p>
        <div className="row">
          <span className="row-label">{t('version')}</span>
          <span className="row-value">0.1.0</span>
        </div>
      </div>
    );
  }

  return (
    <div className="screen">
      <TopBar title={t('settings')} onBack={onBack} />

      <div className="card">
        <div className="row">
          <span className="row-label">{t('storageUsed')}</span>
          <span className="row-value">
            {t('fileCount', { count: stats.fileCount })} · {formatBytes(stats.totalSize, locale)}
          </span>
        </div>
        <div className="row">
          <span className="row-label">{t('language')}</span>
          <span style={{ display: 'flex', gap: 8 }}>
            <button className="chip" aria-pressed={locale === 'fa'} type="button" onClick={() => setLocale('fa')}>
              {t('languageFa')}
            </button>
            <button className="chip" aria-pressed={locale === 'en'} type="button" onClick={() => setLocale('en')}>
              {t('languageEn')}
            </button>
          </span>
        </div>
      </div>

      <div className="card" style={{ padding: 0 }}>
        <button className="row" style={{ paddingInline: 16, width: '100%' }} type="button" onClick={() => setPasscodeOpen(true)}>
          <span className="row-label">{t('changePasscode')}</span>
          <span className="row-value">›</span>
        </button>
        <button className="row" style={{ paddingInline: 16, width: '100%' }} type="button" onClick={() => setPanel('privacy')}>
          <span className="row-label">{t('privacy')}</span>
          <span className="row-value">›</span>
        </button>
        <button className="row" style={{ paddingInline: 16, width: '100%' }} type="button" onClick={() => setPanel('about')}>
          <span className="row-label">{t('about')}</span>
          <span className="row-value">›</span>
        </button>
      </div>

      <button className="btn btn-block" type="button" onClick={onLock}>
        {t('lockNow')}
      </button>

      <button className="btn btn-danger btn-block" type="button" onClick={() => setConfirmDelete(true)}>
        {t('deleteAll')}
      </button>

      {confirmDelete ? (
        <Sheet onClose={() => setConfirmDelete(false)}>
          <h2 className="h2">{t('deleteAll')}</h2>
          <Notice tone="warn">{t('deleteAllConfirm')}</Notice>
          <div style={{ display: 'flex', gap: 10 }}>
            <button className="btn" style={{ flex: 1 }} type="button" onClick={() => setConfirmDelete(false)}>
              {t('cancel')}
            </button>
            <button
              className="btn btn-danger"
              style={{ flex: 1 }}
              type="button"
              onClick={async () => {
                await vault.deleteEverything();
                setConfirmDelete(false);
                onDeleted();
              }}
            >
              {t('yesDelete')}
            </button>
          </div>
        </Sheet>
      ) : null}

      {passcodeOpen ? (
        <ChangePasscodeSheet
          vault={vault}
          onClose={() => setPasscodeOpen(false)}
          onDone={() => {
            setPasscodeOpen(false);
            onChanged();
          }}
        />
      ) : null}
    </div>
  );
}

function ChangePasscodeSheet({
  vault,
  onClose,
  onDone,
}: {
  vault: VaultService;
  onClose: () => void;
  onDone: () => void;
}) {
  const { t } = useI18n();
  const [next, setNext] = useState('');
  const [recovery, setRecovery] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const submit = async () => {
    if (next.length < 6) {
      setError(t('passcodeTooShort'));
      return;
    }
    setBusy(true);
    setError(null);
    try {
      await vault.changePasscode(next, recovery);
      onDone();
    } catch {
      setError(t('unlockWrong'));
    } finally {
      setBusy(false);
    }
  };

  return (
    <Sheet onClose={onClose}>
      <h2 className="h2">{t('changePasscode')}</h2>
      <div className="field">
        <label className="field-label" htmlFor="new-pass">
          {t('createTitle')}
        </label>
        <input
          id="new-pass"
          type="password"
          inputMode="numeric"
          value={next}
          onChange={(event) => setNext(event.target.value)}
        />
      </div>
      <div className="field">
        <label className="field-label" htmlFor="rec-code">
          {t('recoveryInputLabel')}
        </label>
        <input
          id="rec-code"
          className="mono"
          value={recovery}
          onChange={(event) => setRecovery(event.target.value)}
        />
      </div>
      {error ? <p className="error-text">{error}</p> : null}
      <div style={{ display: 'flex', gap: 10 }}>
        <button className="btn" style={{ flex: 1 }} type="button" onClick={onClose}>
          {t('cancel')}
        </button>
        <button className="btn btn-primary" style={{ flex: 1 }} type="button" disabled={busy} onClick={() => void submit()}>
          {t('save')}
        </button>
      </div>
    </Sheet>
  );
}
