import { useEffect, useMemo, useRef, useState } from 'react';
import { I18nProvider } from './i18n/index.tsx';
import { createStorage } from './core/storage/db.ts';
import { VaultService } from './core/vault/service.ts';
import { Onboarding } from './ui/screens/Onboarding.tsx';
import { CreatePasscode, ShowRecoveryCode, Unlock } from './ui/screens/Passcode.tsx';
import { Vault } from './ui/screens/Vault.tsx';
import { Settings } from './ui/screens/Settings.tsx';

type Stage = 'loading' | 'onboarding' | 'create' | 'recovery' | 'locked' | 'vault' | 'settings';

/** Re-lock after the app has been in the background for this long. */
const AUTO_LOCK_MS = 60_000;

function AppInner() {
  const vault = useMemo(() => new VaultService(createStorage()), []);
  const [stage, setStage] = useState<Stage>('loading');
  const [recoveryCode, setRecoveryCode] = useState('');
  const hiddenAt = useRef<number | null>(null);

  useEffect(() => {
    let cancelled = false;
    void (async () => {
      const [initialized, onboarded] = await Promise.all([vault.isInitialized(), vault.isOnboarded()]);
      if (cancelled) return;
      if (!initialized) setStage(onboarded ? 'create' : 'onboarding');
      else setStage('locked');
    })();
    return () => {
      cancelled = true;
    };
  }, [vault]);

  // Lock on backgrounding so a borrowed phone does not expose the vault.
  useEffect(() => {
    const onVisibility = () => {
      if (document.visibilityState === 'hidden') {
        hiddenAt.current = Date.now();
      } else if (hiddenAt.current !== null) {
        const elapsed = Date.now() - hiddenAt.current;
        hiddenAt.current = null;
        if (elapsed > AUTO_LOCK_MS && vault.isUnlocked()) {
          vault.lock();
          setStage('locked');
        }
      }
    };
    document.addEventListener('visibilitychange', onVisibility);
    return () => document.removeEventListener('visibilitychange', onVisibility);
  }, [vault]);

  switch (stage) {
    case 'loading':
      return <div className="screen center-screen" />;

    case 'onboarding':
      return (
        <Onboarding
          onDone={async () => {
            await vault.markOnboarded();
            setStage('create');
          }}
        />
      );

    case 'create':
      return (
        <CreatePasscode
          onCreate={async (passcode) => {
            const created = await vault.createVault(passcode);
            setRecoveryCode(created.recoveryCode);
            setStage('recovery');
          }}
        />
      );

    case 'recovery':
      return <ShowRecoveryCode code={recoveryCode} onDone={() => setStage('vault')} />;

    case 'locked':
      return (
        <Unlock
          onUnlock={async (passcode) => {
            await vault.unlock(passcode);
            setStage('vault');
          }}
          onUnlockWithRecovery={async (code) => {
            await vault.unlockWithRecovery(code);
            setStage('vault');
          }}
        />
      );

    case 'settings':
      return (
        <Settings
          vault={vault}
          onBack={() => setStage('vault')}
          onChanged={() => undefined}
          onLock={() => {
            vault.lock();
            setStage('locked');
          }}
          onDeleted={() => setStage('create')}
        />
      );

    case 'vault':
    default:
      return (
        <Vault
          vault={vault}
          onLock={() => {
            vault.lock();
            setStage('locked');
          }}
          onOpenSettings={() => setStage('settings')}
        />
      );
  }
}

export default function App() {
  return (
    <I18nProvider>
      <div className="app">
        <AppInner />
      </div>
    </I18nProvider>
  );
}
