import { useState } from 'react';
import { useI18n } from '../../i18n/index.tsx';
import { Notice, TopBar } from '../components/common.tsx';

export function CreatePasscode({
  onCreate,
}: {
  onCreate: (passcode: string) => Promise<void>;
}) {
  const { t } = useI18n();
  const [passcode, setPasscode] = useState('');
  const [confirm, setConfirm] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const submit = async () => {
    setError(null);
    if (passcode.length < 6) {
      setError(t('passcodeTooShort'));
      return;
    }
    if (passcode !== confirm) {
      setError(t('passcodeMismatch'));
      return;
    }
    setBusy(true);
    try {
      await onCreate(passcode);
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="screen">
      <div className="spacer" />
      <h1 className="h1">{t('createTitle')}</h1>
      <p className="muted">{t('createBody')}</p>

      <div className="field">
        <label className="field-label" htmlFor="passcode">
          {t('unlockTitle')}
        </label>
        <input
          id="passcode"
          type="password"
          inputMode="numeric"
          autoComplete="new-password"
          value={passcode}
          onChange={(event) => setPasscode(event.target.value)}
        />
      </div>

      <div className="field">
        <label className="field-label" htmlFor="confirm">
          {t('createConfirm')}
        </label>
        <input
          id="confirm"
          type="password"
          inputMode="numeric"
          autoComplete="new-password"
          value={confirm}
          onChange={(event) => setConfirm(event.target.value)}
          onKeyDown={(event) => {
            if (event.key === 'Enter') void submit();
          }}
        />
      </div>

      {error ? <p className="error-text">{error}</p> : null}

      <div className="spacer" />
      <button
        className="btn btn-primary btn-block"
        type="button"
        disabled={busy}
        onClick={() => void submit()}
      >
        {busy ? t('encrypting') : t('createButton')}
      </button>
    </div>
  );
}

export function ShowRecoveryCode({
  code,
  onDone,
}: {
  code: string;
  onDone: () => void;
}) {
  const { t } = useI18n();
  const [copied, setCopied] = useState(false);

  return (
    <div className="screen">
      <div className="spacer" />
      <h1 className="h1">{t('recoveryTitle')}</h1>
      <p className="muted">{t('recoveryBody')}</p>

      <div className="recovery-code">{code}</div>

      <Notice tone="warn">{t('recoveryWarning')}</Notice>

      <button
        className="btn"
        type="button"
        onClick={() => {
          void navigator.clipboard?.writeText(code).then(
            () => setCopied(true),
            () => setCopied(false),
          );
        }}
      >
        {copied ? t('recoveryCopied') : t('recoveryCopy')}
      </button>

      <div className="spacer" />
      <button className="btn btn-primary btn-block" type="button" onClick={onDone}>
        {t('recoverySaved')}
      </button>
    </div>
  );
}

export function Unlock({
  onUnlock,
  onUnlockWithRecovery,
  onBack,
}: {
  onUnlock: (passcode: string) => Promise<void>;
  onUnlockWithRecovery: (code: string) => Promise<void>;
  onBack?: () => void;
}) {
  const { t } = useI18n();
  const [mode, setMode] = useState<'passcode' | 'recovery'>('passcode');
  const [value, setValue] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const submit = async () => {
    if (!value.trim()) return;
    setError(null);
    setBusy(true);
    try {
      if (mode === 'passcode') await onUnlock(value);
      else await onUnlockWithRecovery(value);
    } catch {
      setError(mode === 'passcode' ? t('unlockWrong') : t('unlockWrong'));
      setValue('');
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="screen">
      {onBack ? <TopBar title="" onBack={onBack} /> : null}
      <div className="spacer" />
      <div style={{ textAlign: 'center', fontSize: 40 }} aria-hidden="true">
        🔒
      </div>
      <h1 className="h1" style={{ textAlign: 'center' }}>
        {mode === 'passcode' ? t('unlockTitle') : t('recoveryTitle')}
      </h1>

      <div className="field" style={{ maxWidth: 420, width: '100%', margin: '0 auto' }}>
        <label className="field-label" htmlFor="unlock-input">
          {mode === 'passcode' ? t('unlockTitle') : t('recoveryInputLabel')}
        </label>
        <input
          id="unlock-input"
          type={mode === 'passcode' ? 'password' : 'text'}
          inputMode={mode === 'passcode' ? 'numeric' : 'text'}
          autoComplete="current-password"
          className={mode === 'recovery' ? 'mono' : undefined}
          value={value}
          onChange={(event) => setValue(event.target.value)}
          onKeyDown={(event) => {
            if (event.key === 'Enter') void submit();
          }}
        />
        {error ? <p className="error-text">{error}</p> : null}
      </div>

      <div className="spacer" />
      <div style={{ display: 'flex', flexDirection: 'column', gap: 10, maxWidth: 420, width: '100%', margin: '0 auto' }}>
        <button className="btn btn-primary btn-block" type="button" disabled={busy} onClick={() => void submit()}>
          {busy ? t('encrypting') : mode === 'passcode' ? t('unlockButton') : t('recoveryUnlockButton')}
        </button>
        <button
          className="btn btn-ghost"
          type="button"
          onClick={() => {
            setMode(mode === 'passcode' ? 'recovery' : 'passcode');
            setValue('');
            setError(null);
          }}
        >
          {mode === 'passcode' ? t('unlockUseRecovery') : t('back')}
        </button>
      </div>
    </div>
  );
}
