import { useState } from 'react';
import { useI18n } from '../../i18n/index.tsx';
import type { StringKey } from '../../i18n/strings.ts';
import { ProgressDots } from '../components/common.tsx';

const SLIDES: readonly { title: StringKey; body: StringKey; icon: string }[] = [
  { title: 'onboardingTitle1', body: 'onboardingBody1', icon: '🔒' },
  { title: 'onboardingTitle2', body: 'onboardingBody2', icon: '✈️' },
  { title: 'onboardingTitle3', body: 'onboardingBody3', icon: '🔑' },
];

export function Onboarding({ onDone }: { onDone: () => void }) {
  const { t } = useI18n();
  const [index, setIndex] = useState(0);
  const slide = SLIDES[index] ?? SLIDES[0]!;
  const isLast = index === SLIDES.length - 1;

  return (
    <div className="screen center-screen">
      <div style={{ fontSize: 44 }} aria-hidden="true">
        {slide.icon}
      </div>
      <h1 className="h1">{t(slide.title)}</h1>
      <p className="muted" style={{ maxWidth: 420 }}>
        {t(slide.body)}
      </p>

      <div className="spacer" />
      <ProgressDots count={SLIDES.length} active={index} />

      <div style={{ display: 'flex', gap: 12, width: '100%', maxWidth: 420 }}>
        {index > 0 ? (
          <button className="btn" type="button" onClick={() => setIndex(index - 1)}>
            {t('back')}
          </button>
        ) : null}
        <button
          className="btn btn-primary"
          style={{ flex: 1 }}
          type="button"
          onClick={() => {
            if (isLast) onDone();
            else setIndex(index + 1);
          }}
        >
          {isLast ? t('onboardingStart') : t('onboardingNext')}
        </button>
      </div>
    </div>
  );
}
