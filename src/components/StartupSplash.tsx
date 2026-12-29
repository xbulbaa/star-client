import { useEffect, useMemo, useRef, useState } from 'react';
import singularityLogo from '../assets/images/singularity_logo_1798233020105.jpg';

interface StartupSplashProps {
  /** 'loading' while splash bar runs, 'exiting' during warp-out handoff */
  phase: 'loading' | 'exiting';
  reducedMotion?: boolean;
  onReady: () => void;
}

const BOOT_STAGES: Array<{ at: number; label: string }> = [
  { at: 0, label: 'Inicjalizacja rdzenia...' },
  { at: 26, label: 'Ładowanie sceny czarnej dziury...' },
  { at: 54, label: 'Synchronizacja profili i modów...' },
  { at: 80, label: 'Uzbrajanie interfejsu 3D...' },
  { at: 100, label: 'Gotowe' },
];

const BRAND_LETTERS = ['V', 'O', 'I', 'D'];

function getStageLabel(progress: number): string {
  let current = BOOT_STAGES[0].label;
  for (const stage of BOOT_STAGES) {
    if (progress >= stage.at) current = stage.label;
  }
  return current;
}

interface WarpStar {
  x: number;
  y: number;
  z: number;
  pz: number;
  tint: string;
}

export function StartupSplash({ phase, reducedMotion = false, onReady }: StartupSplashProps) {
  const [progress, setProgress] = useState(reducedMotion ? 100 : 0);
  const canvasRef = useRef<HTMLCanvasElement | null>(null);
  const speedRef = useRef(0.35);
  const phaseRef = useRef(phase);
  const calledReadyRef = useRef(false);

  useEffect(() => {
    phaseRef.current = phase;
  }, [phase]);

  const burstRays = useMemo(
    () =>
      Array.from({ length: 16 }, (_, i) => ({
        id: i,
        angleDeg: i * 22.5 + (i % 2) * 5,
        length: 130 + (i % 3) * 65,
      })),
    [],
  );

  // Allow skipping splash with click or Space/Enter
  const triggerReady = () => {
    if (calledReadyRef.current) return;
    calledReadyRef.current = true;
    setProgress(100);
    onReady();
  };

  useEffect(() => {
    const onKeyDown = (e: KeyboardEvent) => {
      if (e.key === ' ' || e.key === 'Enter' || e.key === 'Escape') {
        if (phaseRef.current === 'loading') {
          if (calledReadyRef.current) return;
          calledReadyRef.current = true;
          setProgress(100);
          onReady();
        }
      }
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [onReady]);

  // Progress driver
  useEffect(() => {
    if (reducedMotion) {
      const id = window.setTimeout(() => {
        if (!calledReadyRef.current) {
          calledReadyRef.current = true;
          onReady();
        }
      }, 520);
      return () => window.clearTimeout(id);
    }

    const totalMs = 1750;
    const holdMs = 240;
    const start = performance.now();
    let rafId = 0;
    let doneTimer = 0;

    const tick = (now: number) => {
      if (calledReadyRef.current) return;
      const elapsed = now - start;
      const t = Math.min(1, elapsed / totalMs);
      const eased =
        t < 0.22
          ? (t / 0.22) * 0.24
          : t < 0.52
            ? 0.24 + ((t - 0.22) / 0.3) * 0.31
            : t < 0.84
              ? 0.55 + ((t - 0.52) / 0.32) * 0.34
              : 0.89 + (1 - Math.pow(1 - (t - 0.84) / 0.16, 2.4)) * 0.11;

      // Accelerate hyperspace warp stars smoothly as progress approaches 100%
      speedRef.current = 0.28 + eased * eased * 2.15;
      setProgress(Math.min(100, Math.round(eased * 100)));

      if (t < 1) {
        rafId = window.requestAnimationFrame(tick);
      } else {
        setProgress(100);
        speedRef.current = 3.2;
        doneTimer = window.setTimeout(() => {
          if (!calledReadyRef.current) {
            calledReadyRef.current = true;
            onReady();
          }
        }, holdMs);
      }
    };

    rafId = window.requestAnimationFrame(tick);

    return () => {
      window.cancelAnimationFrame(rafId);
      if (doneTimer) window.clearTimeout(doneTimer);
    };
  }, [onReady, reducedMotion]);

  // 60fps Hyperspace Warp Starfield Canvas
  useEffect(() => {
    if (reducedMotion) return;
    const canvas = canvasRef.current;
    if (!canvas) return;
    const ctx = canvas.getContext('2d');
    if (!ctx) return;

    let width = 0;
    let height = 0;
    let cx = 0;
    let cy = 0;
    let dpr = 1;
    const depth = 900;
    const starCount = 130;
    const palette = ['#ffffff', '#e0f2fe', '#7dd3fc', '#38bdf8'];

    const resize = () => {
      dpr = Math.min(window.devicePixelRatio || 1, 2);
      width = window.innerWidth;
      height = window.innerHeight;
      cx = width * 0.5;
      cy = height * 0.48;
      canvas.width = Math.max(1, Math.floor(width * dpr));
      canvas.height = Math.max(1, Math.floor(height * dpr));
      ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
    };

    resize();
    window.addEventListener('resize', resize);

    const spawnStar = (s: WarpStar, randomZ: boolean) => {
      const spread = Math.max(width, height) * 1.15;
      s.x = (Math.random() - 0.5) * spread;
      s.y = (Math.random() - 0.5) * spread;
      s.z = randomZ ? Math.random() * depth + 1 : depth;
      s.pz = s.z;
      s.tint = palette[Math.floor(Math.random() * palette.length)];
    };

    const stars: WarpStar[] = Array.from({ length: starCount }, () => {
      const s: WarpStar = { x: 0, y: 0, z: depth, pz: depth, tint: '#e0f2fe' };
      spawnStar(s, true);
      return s;
    });

    let rafId = 0;
    let lastTime = performance.now();

    const draw = (now: number) => {
      const dt = Math.min(48, now - lastTime);
      lastTime = now;

      const isExitingNow = phaseRef.current === 'exiting';
      const targetSpeed = isExitingNow ? 5.8 : speedRef.current;
      const moveZ = targetSpeed * dt * 0.92;

      ctx.clearRect(0, 0, width, height);

      const fov = 340;
      for (let i = 0; i < stars.length; i++) {
        const s = stars[i];
        s.pz = s.z;
        s.z -= moveZ;

        if (s.z <= 2) {
          spawnStar(s, false);
          continue;
        }

        const sx = cx + (s.x / s.z) * fov;
        const sy = cy + (s.y / s.z) * fov;
        const px = cx + (s.x / s.pz) * fov;
        const py = cy + (s.y / s.pz) * fov;

        if (sx < -60 || sx > width + 60 || sy < -60 || sy > height + 60) {
          spawnStar(s, false);
          continue;
        }

        const life = 1 - s.z / depth;
        const alpha = Math.min(1, life * (isExitingNow ? 1.15 : 0.92));
        const lineWidth = 0.65 + life * (isExitingNow ? 2.6 : 1.7);

        ctx.strokeStyle = s.tint;
        ctx.globalAlpha = alpha;
        ctx.lineWidth = lineWidth;
        ctx.lineCap = 'round';
        ctx.beginPath();
        ctx.moveTo(px, py);
        ctx.lineTo(sx, sy);
        ctx.stroke();
      }
      ctx.globalAlpha = 1;

      rafId = window.requestAnimationFrame(draw);
    };

    rafId = window.requestAnimationFrame(draw);

    return () => {
      window.cancelAnimationFrame(rafId);
      window.removeEventListener('resize', resize);
    };
  }, [reducedMotion]);

  const isExiting = phase === 'exiting';
  const stageLabel = getStageLabel(progress);
  const isCharged = progress >= 100;

  return (
    <div
      role="status"
      aria-label="Ekran ładowania VOID CLIENT"
      onClick={triggerReady}
      className={`fixed inset-0 z-50 flex flex-col items-center justify-center overflow-hidden select-none ${
        isExiting ? 'splash-exit pointer-events-none' : 'splash-active cursor-pointer'
      }`}
    >
      {/* Translucent cosmic veil letting the live black hole glow softly behind */}
      <div
        className="absolute inset-0 bg-[radial-gradient(circle_at_50%_47%,rgba(8,26,56,0.52)_0%,rgba(3,5,12,0.86)_48%,rgba(1,3,8,0.97)_100%)]"
        aria-hidden="true"
      />

      {/* 60fps Hyperspace Warp Starfield */}
      {!reducedMotion && (
        <canvas
          ref={canvasRef}
          className="absolute inset-0 w-full h-full pointer-events-none"
          aria-hidden="true"
        />
      )}

      {/* Perspective floor grid drifting into the singularity */}
      <div
        className="splash-grid absolute inset-x-0 bottom-0 h-[44vh] pointer-events-none opacity-38"
        aria-hidden="true"
      />

      {/* Horizontal anamorphic lens flare + double shockwave + starburst rays on exit */}
      {isExiting && (
        <>
          <div className="splash-flare-line" aria-hidden="true" />
          <div className="splash-shockwave" aria-hidden="true" />
          <div className="splash-shockwave splash-shockwave-2" aria-hidden="true" />
          <div
            className="absolute left-1/2 top-1/2 w-0 h-0 pointer-events-none"
            aria-hidden="true"
          >
            {burstRays.map((r) => (
              <span
                key={r.id}
                className="splash-burst-ray absolute origin-left rounded-full bg-gradient-to-r from-white via-sky-300 to-transparent"
                style={
                  {
                    width: `${r.length}px`,
                    '--ray-angle': `${r.angleDeg}deg`,
                  } as React.CSSProperties
                }
              />
            ))}
          </div>
        </>
      )}

      {/* Center Emblem + Wordmark + Progress Bar */}
      <div className="splash-core relative z-10 flex flex-col items-center px-6">
        {/* 3-ring holographic targeting reticle with lock-on corner brackets */}
        <div
          className={`relative w-38 h-38 sm:w-46 sm:h-46 flex items-center justify-center mb-6 transition-transform duration-300 ${
            isCharged ? 'scale-105' : 'scale-100'
          }`}
        >
          {/* 4 tactical corner brackets snapping inward at 100% */}
          <span
            className={`splash-bracket splash-bracket-tl ${isCharged ? 'splash-bracket-locked' : ''}`}
            aria-hidden="true"
          />
          <span
            className={`splash-bracket splash-bracket-tr ${isCharged ? 'splash-bracket-locked' : ''}`}
            aria-hidden="true"
          />
          <span
            className={`splash-bracket splash-bracket-bl ${isCharged ? 'splash-bracket-locked' : ''}`}
            aria-hidden="true"
          />
          <span
            className={`splash-bracket splash-bracket-br ${isCharged ? 'splash-bracket-locked' : ''}`}
            aria-hidden="true"
          />

          {/* Outer atmospheric bloom */}
          <div
            className={`absolute inset-0 rounded-full blur-3xl transition-all duration-300 splash-pulse-glow ${
              isCharged ? 'bg-sky-300/55 scale-125' : 'bg-sky-400/24'
            }`}
            aria-hidden="true"
          />

          {/* Outer segmented radar ring with precision ticks */}
          <svg
            viewBox="0 0 180 180"
            className="absolute inset-0 w-full h-full splash-ring-slow"
            aria-hidden="true"
          >
            <circle
              cx="90"
              cy="90"
              r="84"
              fill="none"
              stroke="rgba(125, 211, 252, 0.18)"
              strokeWidth="1"
              strokeDasharray="3 7"
            />
            <circle
              cx="90"
              cy="90"
              r="76"
              fill="none"
              stroke="rgba(186, 230, 253, 0.34)"
              strokeWidth="1.25"
              strokeDasharray="18 22 4 22"
            />
            {Array.from({ length: 16 }, (_, idx) => {
              const a = (idx * Math.PI * 2) / 16;
              const x1 = 90 + Math.cos(a) * 80;
              const y1 = 90 + Math.sin(a) * 80;
              const x2 = 90 + Math.cos(a) * (idx % 4 === 0 ? 88 : 84);
              const y2 = 90 + Math.sin(a) * (idx % 4 === 0 ? 88 : 84);
              return (
                <line
                  key={idx}
                  x1={x1}
                  y1={y1}
                  x2={x2}
                  y2={y2}
                  stroke={idx % 4 === 0 ? '#e0f2fe' : 'rgba(125, 211, 252, 0.5)'}
                  strokeWidth={idx % 4 === 0 ? 2 : 1}
                  strokeLinecap="round"
                />
              );
            })}
          </svg>

          {/* Middle luminous comet arc */}
          <svg
            viewBox="0 0 140 140"
            className="absolute inset-3 w-[calc(100%-24px)] h-[calc(100%-24px)] splash-ring-cw"
            aria-hidden="true"
          >
            <circle
              cx="70"
              cy="70"
              r="65"
              fill="none"
              stroke="url(#voidRingGradA)"
              strokeWidth="3"
              strokeLinecap="round"
              strokeDasharray="102 314"
            />
            <circle
              cx="70"
              cy="70"
              r="65"
              fill="none"
              stroke="rgba(224, 242, 254, 0.6)"
              strokeWidth="2.2"
              strokeLinecap="round"
              strokeDasharray="28 388"
              strokeDashoffset="205"
            />
            <defs>
              <linearGradient id="voidRingGradA" x1="0%" y1="0%" x2="100%" y2="100%">
                <stop offset="0%" stopColor="#ffffff" />
                <stop offset="45%" stopColor="#38bdf8" />
                <stop offset="100%" stopColor="rgba(56,189,248,0)" />
              </linearGradient>
            </defs>
          </svg>

          {/* Inner counter-rotating precision arc */}
          <svg
            viewBox="0 0 120 120"
            className="absolute inset-6 w-[calc(100%-48px)] h-[calc(100%-48px)] splash-ring-ccw"
            aria-hidden="true"
          >
            <circle
              cx="60"
              cy="60"
              r="54"
              fill="none"
              stroke="rgba(186, 230, 253, 0.45)"
              strokeWidth="1.6"
              strokeLinecap="round"
              strokeDasharray="28 38 14 38"
            />
          </svg>

          {/* Central beveled logo tile */}
          <div
            className={`relative w-19 h-19 sm:w-22 sm:h-22 rounded-2xl overflow-hidden border transition-all duration-300 splash-logo-tile ${
              isCharged
                ? 'border-white shadow-[0_0_58px_rgba(125,211,252,0.92),inset_0_1px_0_rgba(255,255,255,0.85)]'
                : 'border-sky-200/55 shadow-[0_0_40px_rgba(56,189,248,0.48),inset_0_1px_0_rgba(255,255,255,0.55)]'
            }`}
          >
            <img
              src={singularityLogo}
              alt="VOID CLIENT"
              referrerPolicy="no-referrer"
              className="w-full h-full object-cover"
            />
            <div className="splash-sheen absolute inset-0 pointer-events-none" aria-hidden="true" />
          </div>
        </div>

        {/* Kinetic Split-Letter Wordmark */}
        <div className="flex flex-col items-center text-center">
          <h1
            className="flex items-center justify-center gap-3 sm:gap-4 text-4xl sm:text-5xl font-bold text-white drop-shadow-[0_0_30px_rgba(56,189,248,0.6)]"
            style={{ fontFamily: 'var(--font-display)' }}
            aria-label="VOID"
          >
            {BRAND_LETTERS.map((ch, idx) => (
              <span
                key={ch}
                className="splash-letter inline-block"
                style={{ animationDelay: `${110 + idx * 75}ms` }}
              >
                {ch}
              </span>
            ))}
          </h1>
          <div className="mt-1.5 flex items-center gap-2.5 splash-subword">
            <span className="h-px w-7 bg-gradient-to-r from-transparent to-sky-300/80" aria-hidden="true" />
            <span className="text-[11px] font-mono tracking-[0.52em] pl-[0.52em] text-sky-300/95">
              CLIENT
            </span>
            <span className="h-px w-7 bg-gradient-to-l from-transparent to-sky-300/80" aria-hidden="true" />
          </div>
        </div>

        {/* Slim luminous loading bar */}
        <div className="w-68 sm:w-82 mt-8 space-y-2.5 splash-bar-wrap">
          <div className="relative h-1.5 w-full rounded-full bg-sky-200/12 border border-sky-200/20 overflow-hidden shadow-[inset_0_1px_2px_rgba(0,0,0,0.65)]">
            <div
              className="relative h-full rounded-full bg-gradient-to-r from-sky-600 via-sky-300 to-white shadow-[0_0_22px_rgba(56,189,248,0.98)] transition-[width] duration-75 ease-out"
              style={{ width: `${progress}%` }}
            >
              <span
                className="absolute right-0 top-1/2 -translate-y-1/2 w-6 h-6 rounded-full bg-white blur-[6px] pointer-events-none"
                aria-hidden="true"
              />
            </div>
          </div>

          <div className="flex items-center justify-between gap-3 text-[11px] sm:text-xs">
            <span className="text-slate-300/95 tracking-wide truncate">{stageLabel}</span>
            <span className="font-mono font-semibold text-sky-200 tabular-nums shrink-0">
              {progress}%
            </span>
          </div>
        </div>
      </div>
    </div>
  );
}
