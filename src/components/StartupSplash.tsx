import { useEffect, useState } from 'react';
import geodeBg from '../assets/images/minecraft_amethyst_mine_shaders_1798660109571.jpg';

const AMETYST_LOGO = '/assets/aistudio/ametyst_logo.png';

interface StartupSplashProps {
  phase: 'loading' | 'exiting';
  reducedMotion?: boolean;
  onReady: () => void;
}

export function StartupSplash({
  phase,
  reducedMotion = false,
  onReady,
}: StartupSplashProps) {
  const [progress, setProgress] = useState(reducedMotion ? 100 : 0);

  useEffect(() => {
    if (reducedMotion) {
      const t = window.setTimeout(onReady, 240);
      return () => window.clearTimeout(t);
    }

    const duration = 1220;
    const start = performance.now();
    let raf = 0;
    let done = false;

    const tick = (now: number) => {
      const elapsed = now - start;
      const t = Math.min(1, elapsed / duration);
      const eased = 1 - Math.pow(1 - t, 3);
      setProgress(Math.round(eased * 100));
      if (t < 1) {
        raf = requestAnimationFrame(tick);
      } else if (!done) {
        done = true;
        window.setTimeout(onReady, 130);
      }
    };

    raf = requestAnimationFrame(tick);
    return () => cancelAnimationFrame(raf);
  }, [onReady, reducedMotion]);

  const handleSkip = () => {
    if (phase === 'loading') onReady();
  };

  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if (e.code === 'Space' || e.code === 'Enter' || e.code === 'Escape') {
        handleSkip();
      }
    };
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  });

  return (
    <div
      onClick={handleSkip}
      role="status"
      aria-label="Ładowanie launchera Ametyst"
      className={`fixed inset-0 z-[100] flex flex-col items-center justify-center bg-[#08060d] overflow-hidden cursor-pointer select-none ${
        phase === 'exiting' ? 'splash-exit pointer-events-none' : ''
      }`}
    >
      {/* Dimmed Minecraft amethyst mineshaft backdrop */}
      <img
        src={geodeBg}
        alt=""
        aria-hidden="true"
        className="pointer-events-none absolute inset-0 w-full h-full object-cover object-center opacity-34 scale-105 blur-[4px]"
      />
      <div
        aria-hidden="true"
        className="pointer-events-none absolute inset-0"
        style={{
          background:
            'radial-gradient(circle at 50% 48%, rgba(30, 18, 52, 0.42) 0%, rgba(8, 6, 13, 0.88) 58%, rgba(6, 4, 10, 0.98) 100%)',
        }}
      />

      {/* Ambient crystal bloom behind shard */}
      <div
        aria-hidden="true"
        className="pointer-events-none absolute w-[380px] h-[380px] rounded-full blur-3xl"
        style={{
          background:
            'radial-gradient(circle, rgba(196,181,253,0.3) 0%, rgba(139,92,246,0.12) 44%, transparent 72%)',
        }}
      />

      <div className="relative flex flex-col items-center">
        {/* Crystalline halo ring + rotating diamond + floating shard */}
        <div className="splash-crystal-wrap relative flex items-center justify-center w-32 h-32">
          <div
            aria-hidden="true"
            className="splash-ring absolute inset-1 rounded-full border border-[#d8cbff]/28 shadow-[0_0_44px_rgba(167,139,250,0.26)]"
          />
          <div
            aria-hidden="true"
            className="splash-diamond absolute w-20 h-20 rounded-xl border border-white/[0.12]"
          />
          <img
            src={AMETYST_LOGO}
            alt="Ametyst"
            className="splash-crystal relative w-20 h-20 object-contain pixelated drop-shadow-[0_14px_38px_rgba(196,181,253,0.58)]"
          />
        </div>

        {/* Wordmark with refined tracking settle + tiny 'client' subtitle */}
        <div className="mt-5 flex flex-col items-center">
          <h1
            className="splash-title text-[34px] font-semibold leading-none text-[#faf8ff] drop-shadow-[0_6px_26px_rgba(0,0,0,0.65)]"
            style={{ fontFamily: 'var(--font-display)' }}
          >
            Ametyst
          </h1>
          <span
            className="splash-reveal mt-1.5 text-[10px] font-mono uppercase tracking-[0.34em] text-[#c4b5fd]/85"
            style={{ animationDelay: '180ms' }}
          >
            client
          </span>
        </div>

        {/* Luminous hairline progress bar with traveling highlight */}
        <div
          className="splash-reveal relative mt-7 w-48 h-[2px] rounded-full bg-white/[0.1] overflow-hidden"
          style={{ animationDelay: '220ms' }}
        >
          <div
            className="relative h-full rounded-full bg-gradient-to-r from-[#a78bfa] via-[#d8cbff] to-[#f5d0fe] shadow-[0_0_12px_rgba(196,181,253,0.9)] overflow-hidden transition-[width] duration-75"
            style={{ width: `${progress}%` }}
          >
            <div
              aria-hidden="true"
              className="splash-bar-shimmer absolute inset-y-0 w-1/2 bg-gradient-to-r from-transparent via-white/80 to-transparent"
            />
          </div>
        </div>
      </div>
    </div>
  );
}
