import { useEffect, useRef, useState } from 'react';
import geodeBg from '../assets/images/minecraft_amethyst_mine_shaders_1798660109571.jpg';
import type { AuroraStyleId, TabId } from '../types/launcher';

interface AmethystBackdropProps {
  activeTab: TabId;
  intensity: 'low' | 'balanced' | 'ultra';
  isLaunching: boolean;
  auroraSky?: boolean;
  auroraStyle?: AuroraStyleId;
  auroraIntensity?: number;
}

interface Mote {
  x: number;
  y: number;
  r: number;
  vx: number;
  vy: number;
  phase: number;
  speed: number;
  color: string;
  baseAlpha: number;
}

const MOTE_COLORS = [
  '216, 200, 255', // lavender crystal
  '245, 208, 254', // pale rose glint
  '254, 243, 199', // warm dust speck
  '196, 181, 253', // amethyst sheen
];

const TAB_SCRIM_OPACITY: Record<TabId, number> = {
  play: 0.14,
  mods: 0.62,
  cosmetics: 0.56,
  logs: 0.74,
  settings: 0.64,
};

const TAB_GLOW: Record<TabId, { x: string; y: string; color: string }> = {
  play: { x: '68%', y: '56%', color: 'rgba(167, 139, 250, 0.2)' },
  mods: { x: '72%', y: '24%', color: 'rgba(167, 139, 250, 0.14)' },
  cosmetics: { x: '24%', y: '52%', color: 'rgba(192, 132, 252, 0.18)' },
  logs: { x: '50%', y: '86%', color: 'rgba(124, 58, 237, 0.12)' },
  settings: { x: '80%', y: '34%', color: 'rgba(167, 139, 250, 0.14)' },
};

export function AmethystBackdrop({
  activeTab,
  intensity,
  isLaunching,
  auroraSky = true,
  auroraStyle = 'violet_mint',
  auroraIntensity = 0.85,
}: AmethystBackdropProps) {
  const [reduced, setReduced] = useState(false);
  const parallaxRef = useRef<HTMLDivElement>(null);
  const canvasRef = useRef<HTMLCanvasElement>(null);
  const launchRef = useRef(isLaunching);
  const tabRef = useRef(activeTab);

  useEffect(() => {
    launchRef.current = isLaunching;
  }, [isLaunching]);

  useEffect(() => {
    tabRef.current = activeTab;
  }, [activeTab]);

  useEffect(() => {
    if (typeof window === 'undefined' || !window.matchMedia) return;
    const mq = window.matchMedia('(prefers-reduced-motion: reduce)');
    setReduced(mq.matches);
    const handler = (e: MediaQueryListEvent) => setReduced(e.matches);
    mq.addEventListener('change', handler);
    return () => mq.removeEventListener('change', handler);
  }, []);

  // Smooth damped pointer parallax on the geode artwork
  useEffect(() => {
    if (reduced || intensity === 'low') {
      if (parallaxRef.current) {
        parallaxRef.current.style.transform = 'translate3d(0, 0, 0) scale(1.04)';
      }
      return;
    }

    let targetX = 0;
    let targetY = 0;
    let currentX = 0;
    let currentY = 0;
    let raf = 0;

    const maxX = intensity === 'ultra' ? 14 : 9;
    const maxY = intensity === 'ultra' ? 9 : 6;

    const onMove = (e: PointerEvent) => {
      const nx = (e.clientX / Math.max(window.innerWidth, 1) - 0.5) * 2;
      const ny = (e.clientY / Math.max(window.innerHeight, 1) - 0.5) * 2;
      targetX = -nx * maxX;
      targetY = -ny * maxY;
    };

    const onLeave = () => {
      targetX = 0;
      targetY = 0;
    };

    const tick = () => {
      currentX += (targetX - currentX) * 0.045;
      currentY += (targetY - currentY) * 0.045;
      if (parallaxRef.current) {
        parallaxRef.current.style.transform = `translate3d(${currentX.toFixed(2)}px, ${currentY.toFixed(2)}px, 0) scale(1.055)`;
      }
      raf = requestAnimationFrame(tick);
    };

    window.addEventListener('pointermove', onMove, { passive: true });
    window.addEventListener('pointerleave', onLeave);
    raf = requestAnimationFrame(tick);

    return () => {
      cancelAnimationFrame(raf);
      window.removeEventListener('pointermove', onMove);
      window.removeEventListener('pointerleave', onLeave);
    };
  }, [intensity, reduced]);

  // Sparse ambient crystal dust motes drifting across the cavern
  useEffect(() => {
    const canvas = canvasRef.current;
    if (!canvas || reduced || intensity === 'low') return;
    const ctx = canvas.getContext('2d');
    if (!ctx) return;

    let width = 0;
    let height = 0;
    let dpr = 1;

    const resize = () => {
      dpr = Math.min(window.devicePixelRatio || 1, 2);
      width = window.innerWidth;
      height = window.innerHeight;
      canvas.width = Math.floor(width * dpr);
      canvas.height = Math.floor(height * dpr);
      canvas.style.width = `${width}px`;
      canvas.style.height = `${height}px`;
      ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
    };

    resize();
    window.addEventListener('resize', resize);

    const count = intensity === 'ultra' ? 54 : 32;
    const motes: Mote[] = Array.from({ length: count }, (_, i) => ({
      x: Math.random() * width,
      y: Math.random() * height,
      r: 0.7 + Math.random() * 1.9,
      vx: (Math.random() - 0.35) * 0.14,
      vy: -(0.12 + Math.random() * 0.28),
      phase: Math.random() * Math.PI * 2,
      speed: 0.009 + Math.random() * 0.018,
      color: MOTE_COLORS[i % MOTE_COLORS.length],
      baseAlpha: 0.18 + Math.random() * 0.42,
    }));

    let raf = 0;
    let prev = performance.now();

    const frame = (now: number) => {
      const dt = Math.min(40, now - prev) / 16.667;
      prev = now;
      ctx.clearRect(0, 0, width, height);

      const speedMul = launchRef.current ? 2.4 : 1;
      const tabAlpha = tabRef.current === 'play' ? 1 : 0.45;

      for (const m of motes) {
        m.x += m.vx * dt * speedMul;
        m.y += m.vy * dt * speedMul;
        m.phase += m.speed * dt;

        if (m.y < -12) {
          m.y = height + 10;
          m.x = Math.random() * width;
        }
        if (m.x < -12) m.x = width + 10;
        if (m.x > width + 12) m.x = -10;

        const twinkle = 0.55 + 0.45 * Math.sin(m.phase);
        const alpha = m.baseAlpha * twinkle * tabAlpha * (launchRef.current ? 1.35 : 1);

        // Soft halo
        const grad = ctx.createRadialGradient(m.x, m.y, 0, m.x, m.y, m.r * 3.8);
        grad.addColorStop(0, `rgba(${m.color}, ${Math.min(1, alpha)})`);
        grad.addColorStop(0.45, `rgba(${m.color}, ${(alpha * 0.28).toFixed(3)})`);
        grad.addColorStop(1, `rgba(${m.color}, 0)`);
        ctx.fillStyle = grad;
        ctx.beginPath();
        ctx.arc(m.x, m.y, m.r * 3.8, 0, Math.PI * 2);
        ctx.fill();
      }

      raf = requestAnimationFrame(frame);
    };

    raf = requestAnimationFrame(frame);

    return () => {
      cancelAnimationFrame(raf);
      window.removeEventListener('resize', resize);
    };
  }, [intensity, reduced]);

  const glow = TAB_GLOW[activeTab];
  const scrimAlpha = TAB_SCRIM_OPACITY[activeTab];
  const brightness =
    intensity === 'low' ? 0.62 : intensity === 'ultra' ? 1.05 : 0.92;
  const saturate = intensity === 'low' ? 0.78 : intensity === 'ultra' ? 1.18 : 1.06;

  return (
    <div
      className="fixed inset-0 pointer-events-none z-0 overflow-hidden bg-[#08060d]"
      aria-hidden="true"
    >
      {/* Parallax Wrapper holding the custom amethyst geode cavern artwork */}
      <div
        ref={parallaxRef}
        className="absolute inset-0 will-change-transform"
        style={{ transform: 'translate3d(0, 0, 0) scale(1.055)' }}
      >
        <img
          src={geodeBg}
          alt=""
          className={`w-full h-full object-cover object-center select-none ${
            !reduced && intensity !== 'low' ? 'geode-drift' : ''
          }`}
          style={{
            filter: `brightness(${brightness}) saturate(${saturate}) contrast(1.04)`,
          }}
        />
      </div>

      {/* Directional Readability Gradient: crisp dark left fade for typography, crystal-clear window over mineshaft & amethyst geode */}
      <div
        className="absolute inset-0 transition-opacity duration-700"
        style={{
          background:
            'linear-gradient(98deg, rgba(7, 5, 12, 0.82) 0%, rgba(9, 6, 15, 0.52) 34%, rgba(11, 8, 18, 0.08) 64%, rgba(8, 6, 13, 0.28) 100%)',
        }}
      />

      {/* Top & bottom subtle cinema vignette */}
      <div
        className="absolute inset-0"
        style={{
          background:
            'linear-gradient(180deg, rgba(7, 5, 12, 0.56) 0%, transparent 18%, transparent 76%, rgba(7, 5, 12, 0.72) 100%)',
        }}
      />

      {/* Adaptive Tab Dimming Scrim so Mods / Logs / Settings stay effortless to read */}
      <div
        className="absolute inset-0 bg-[#08060d] transition-opacity duration-500 ease-out"
        style={{ opacity: scrimAlpha }}
      />

      {/* Soft shifting amethyst crystal bounce light */}
      <div
        className="absolute inset-0 transition-all duration-1000 ease-out"
        style={{
          opacity: isLaunching ? 1 : intensity === 'low' ? 0.35 : 0.75,
          background: `radial-gradient(52% 48% at ${glow.x} ${glow.y}, ${glow.color} 0%, transparent 72%)`,
        }}
      />

      {/* Subtle Floating Crystal Dust Motes Canvas */}
      {!reduced && intensity !== 'low' && (
        <canvas
          ref={canvasRef}
          className="absolute inset-0 w-full h-full opacity-90"
        />
      )}

      {/* Editable Aurora Borealis sky curtains */}
      {auroraSky && (
        <div
          className="absolute inset-x-0 top-0 h-[68%] overflow-hidden transition-all duration-700"
          style={{
            opacity: Math.max(0.18, Math.min(1, auroraIntensity * 0.85)),
            filter:
              auroraStyle === 'emerald'
                ? 'hue-rotate(-40deg) saturate(1.1)'
                : auroraStyle === 'cosmic'
                  ? 'hue-rotate(36deg) saturate(1.15)'
                  : auroraStyle === 'rose'
                    ? 'hue-rotate(78deg) saturate(1.05)'
                    : auroraStyle === 'gold'
                      ? 'hue-rotate(148deg) saturate(0.95) brightness(1.06)'
                      : 'none',
            maskImage: 'linear-gradient(180deg, rgba(0,0,0,0.95) 0%, rgba(0,0,0,0.6) 58%, transparent 100%)',
            WebkitMaskImage: 'linear-gradient(180deg, rgba(0,0,0,0.95) 0%, rgba(0,0,0,0.6) 58%, transparent 100%)',
          }}
        >
          <div className="aurora-band aurora-band-1" />
          <div className="aurora-band aurora-band-2" />
          <div className="aurora-band aurora-band-3" />
          <div className="aurora-rays" />
        </div>
      )}

      {/* Faint Diagonal Top-Light Rim */}
      <div
        className="absolute inset-0 opacity-35"
        style={{
          background:
            'radial-gradient(70% 42% at 50% -10%, rgba(216, 200, 255, 0.16) 0%, transparent 65%)',
        }}
      />
    </div>
  );
}
