import type { ReactNode } from 'react';

export function TopBar({
  title,
  onBack,
  actions,
}: {
  title: string;
  onBack?: () => void;
  actions?: ReactNode;
}) {
  return (
    <div className="topbar">
      {onBack ? (
        <button className="icon-btn" onClick={onBack} aria-label="back" type="button">
          <span aria-hidden="true">‹</span>
        </button>
      ) : null}
      <h1 className="topbar-title">{title}</h1>
      {actions}
    </div>
  );
}

export function Sheet({ children, onClose }: { children: ReactNode; onClose: () => void }) {
  return (
    <div
      className="sheet-backdrop"
      onClick={onClose}
      role="presentation"
    >
      <div
        className="sheet"
        role="dialog"
        aria-modal="true"
        onClick={(event) => event.stopPropagation()}
      >
        <div className="sheet-handle" />
        {children}
      </div>
    </div>
  );
}

export function Toast({ message }: { message: string }) {
  return (
    <div className="toast" role="status">
      {message}
    </div>
  );
}

export function Notice({ children, tone = 'info' }: { children: ReactNode; tone?: 'info' | 'warn' }) {
  return (
    <div className={tone === 'warn' ? 'notice notice-warn' : 'notice'}>
      <span className="notice-icon" aria-hidden="true">
        {tone === 'warn' ? '⚠' : 'ⓘ'}
      </span>
      <div>{children}</div>
    </div>
  );
}

export function PasscodeDots({ length, filled }: { length: number; filled: number }) {
  return (
    <div className="passcode-display" aria-label={`${filled} / ${length}`}>
      {Array.from({ length }, (_, index) => (
        <span key={index} data-filled={index < filled} />
      ))}
    </div>
  );
}

export function Keypad({ onDigit, onDelete }: { onDigit: (digit: string) => void; onDelete: () => void }) {
  const digits = ['1', '2', '3', '4', '5', '6', '7', '8', '9'];
  return (
    <div className="keypad">
      {digits.map((digit) => (
        <button key={digit} type="button" onClick={() => onDigit(digit)}>
          {digit}
        </button>
      ))}
      <span />
      <button type="button" onClick={() => onDigit('0')}>
        0
      </button>
      <button type="button" onClick={onDelete} aria-label="delete">
        ⌫
      </button>
    </div>
  );
}

export function ProgressDots({ count, active }: { count: number; active: number }) {
  return (
    <div className="progress-dots">
      {Array.from({ length: count }, (_, index) => (
        <span key={index} data-active={index === active} />
      ))}
    </div>
  );
}
