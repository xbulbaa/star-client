import { useEffect, useRef, useState } from 'react';
import type { LucideIcon } from 'lucide-react';
import type { TabId } from '../types/launcher';

export interface DockNavItem {
  id: TabId;
  label: string;
  icon: LucideIcon;
}

interface DockNavProps {
  items: DockNavItem[];
  activeTab: TabId;
  onSelect: (id: TabId) => void;
}

const INFLUENCE_RADIUS = 104;
const MAX_ICON_BOOST = 0.22; // subtle, refined growth from 1.0x to 1.22x
const MAX_ROW_SPREAD = 3; // gentle vertical nudge between neighbors

export function DockNav({ items, activeTab, onSelect }: DockNavProps) {
  const navRef = useRef<HTMLElement>(null);
  const itemRefs = useRef<Array<HTMLButtonElement | null>>([]);
  const targetCursorY = useRef<number | null>(null);
  const currentInfluences = useRef<number[]>(items.map(() => 0));
  const currentGlowY = useRef<number>(-200);
  const rafRef = useRef<number | null>(null);
  const [reducedMotion, setReducedMotion] = useState(false);

  const [renderState, setRenderState] = useState<{
    influences: number[];
    glowY: number;
    glowOpacity: number;
  }>(() => ({
    influences: items.map(() => 0),
    glowY: -200,
    glowOpacity: 0,
  }));

  useEffect(() => {
    if (typeof window === 'undefined' || !window.matchMedia) return;
    const mq = window.matchMedia('(prefers-reduced-motion: reduce)');
    setReducedMotion(mq.matches);
    const handler = (e: MediaQueryListEvent) => setReducedMotion(e.matches);
    mq.addEventListener('change', handler);
    return () => mq.removeEventListener('change', handler);
  }, []);

  useEffect(() => {
    return () => {
      if (rafRef.current !== null) cancelAnimationFrame(rafRef.current);
    };
  }, []);

  const ensureLoop = () => {
    if (rafRef.current !== null) return;

    const tick = () => {
      const navEl = navRef.current;
      const pointerY = targetCursorY.current;
      let needsMore = false;

      const nextTargets = items.map((_, idx) => {
        if (pointerY === null || !navEl) return 0;
        const el = itemRefs.current[idx];
        if (!el) return 0;
        // Stable untransformed layout center inside nav (never chases its own transform!)
        const centerLocal = el.offsetTop + el.offsetHeight / 2;
        const dist = Math.abs(pointerY - centerLocal);
        if (dist >= INFLUENCE_RADIUS) return 0;
        const norm = dist / INFLUENCE_RADIUS;
        // Classic macOS smooth cosine bell curve
        return Math.pow(Math.cos(norm * Math.PI * 0.5), 1.75);
      });

      const nextInfluences = currentInfluences.current.map((cur, idx) => {
        const target = nextTargets[idx];
        const stiffness = pointerY !== null ? 0.24 : 0.16;
        const next = cur + (target - cur) * stiffness;
        if (Math.abs(target - next) > 0.002) {
          needsMore = true;
          return next;
        }
        return target;
      });
      currentInfluences.current = nextInfluences;

      if (pointerY !== null) {
        if (currentGlowY.current < -100) currentGlowY.current = pointerY;
        const diff = pointerY - currentGlowY.current;
        currentGlowY.current += diff * 0.28;
        if (Math.abs(diff) > 0.4) needsMore = true;
      }

      const maxInf = Math.max(...nextInfluences, 0);
      setRenderState({
        influences: nextInfluences,
        glowY: currentGlowY.current,
        glowOpacity: pointerY !== null ? Math.min(1, maxInf * 1.15) : maxInf,
      });

      if (needsMore || pointerY !== null) {
        // Keep looping while pointer moves inside nav or spring settles
        if (!needsMore && pointerY === null) {
          rafRef.current = null;
          return;
        }
        if (needsMore) {
          rafRef.current = requestAnimationFrame(tick);
        } else {
          rafRef.current = null;
        }
      } else {
        rafRef.current = null;
      }
    };

    rafRef.current = requestAnimationFrame(tick);
  };

  const handlePointerMove = (e: React.PointerEvent<HTMLElement>) => {
    if (reducedMotion || e.pointerType !== 'mouse' || !navRef.current) return;
    const navRect = navRef.current.getBoundingClientRect();
    // Convert viewport pointer Y into untransformed local nav coordinates
    const scaleY = navRect.height / Math.max(navRef.current.offsetHeight, 1);
    targetCursorY.current = (e.clientY - navRect.top) / Math.max(scaleY, 0.001);
    ensureLoop();
  };

  const handlePointerLeave = () => {
    targetCursorY.current = null;
    ensureLoop();
  };

  // Pre-compute gentle vertical push offsets so scaled icon tiles never crowd neighbors
  const yOffsets = items.map((_, i) => {
    let shift = 0;
    for (let j = 0; j < items.length; j++) {
      if (j === i) continue;
      const push = renderState.influences[j] * MAX_ROW_SPREAD;
      if (j < i) shift += push * 0.55;
      else shift -= push * 0.55;
    }
    return shift;
  });

  return (
    <nav
      ref={navRef}
      aria-label="Nawigacja główna"
      onPointerMove={handlePointerMove}
      onPointerLeave={handlePointerLeave}
      className="relative flex flex-col gap-2 pt-3 border-t border-sky-200/10 overflow-visible"
    >
      {/* Subtle sliding ambient dock light */}
      <div
        aria-hidden="true"
        className="pointer-events-none absolute -left-2 right-0 h-28 rounded-full blur-2xl"
        style={{
          top: `${renderState.glowY - 56}px`,
          opacity: renderState.glowOpacity * 0.24,
          background:
            'radial-gradient(circle at 26% 50%, rgba(56, 189, 248, 0.42), transparent 72%)',
        }}
      />

      {items.map((item, idx) => {
        const Icon = item.icon;
        const isActive = activeTab === item.id;
        const t = reducedMotion ? 0 : renderState.influences[idx] ?? 0;
        const yOffset = reducedMotion ? 0 : yOffsets[idx] ?? 0;

        const tileScale = 1 + t * MAX_ICON_BOOST;
        const strokeWidth = 1.75 + t * 0.35;
        const labelShiftX = t * 7;
        const rowShiftX = t * 3;

        return (
          <button
            key={item.id}
            ref={(el) => {
              itemRefs.current[idx] = el;
            }}
            type="button"
            onClick={() => onSelect(item.id)}
            style={{
              transform: `translate3d(${rowShiftX.toFixed(2)}px, ${yOffset.toFixed(2)}px, 0)`,
              zIndex: Math.round(1 + t * 30),
            }}
            className={`relative group flex items-center gap-3 w-full px-2.5 py-2 rounded-xl text-sm cursor-pointer whitespace-nowrap will-change-transform focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-sky-300 ${
              isActive
                ? 'bg-sky-400/13 text-white border border-sky-300/32 shadow-[0_8px_24px_rgba(56,189,248,0.12)]'
                : t > 0.25
                  ? 'bg-white/[0.045] text-white border border-sky-200/14'
                  : 'text-slate-400 hover:text-white border border-transparent'
            }`}
          >
            {/* Active indicator dot-bar */}
            <span
              className="absolute left-0 top-1/2 -translate-y-1/2 -translate-x-1.5 w-1 rounded-full bg-sky-300 transition-all duration-200"
              style={{
                height: isActive ? `${16 + t * 8}px` : `${Math.round(t * 10)}px`,
                opacity: isActive ? 1 : Math.max(0, (t - 0.5) * 1.4),
                boxShadow: isActive ? '0 0 10px rgba(125,211,252,0.9)' : undefined,
              }}
              aria-hidden="true"
            />

            {/* macOS Squircle Glass Icon Tile */}
            <span
              className="relative w-8 h-8 rounded-[10px] inline-flex items-center justify-center shrink-0 will-change-transform border transition-colors duration-150"
              style={{
                transform: `scale(${tileScale.toFixed(3)}) translateZ(0)`,
                transformOrigin: 'left center',
                background: isActive
                  ? `linear-gradient(150deg, rgba(56, 189, 248, ${(0.28 + t * 0.2).toFixed(2)}), rgba(14, 116, 144, ${(0.22 + t * 0.16).toFixed(2)}))`
                  : t > 0.08
                    ? `linear-gradient(150deg, rgba(186, 230, 253, ${(0.06 + t * 0.18).toFixed(2)}), rgba(15, 23, 42, 0.72))`
                    : 'rgba(255, 255, 255, 0.035)',
                borderColor: isActive
                  ? `rgba(125, 211, 252, ${(0.42 + t * 0.35).toFixed(2)})`
                  : t > 0.08
                    ? `rgba(186, 230, 253, ${(0.12 + t * 0.42).toFixed(2)})`
                    : 'rgba(186, 230, 253, 0.09)',
                boxShadow:
                  t > 0.1
                    ? `0 ${(4 + t * 5).toFixed(0)}px ${(10 + t * 8).toFixed(0)}px rgba(0, 0, 0, 0.35), 0 0 ${(t * 12).toFixed(0)}px rgba(56, 189, 248, ${(t * 0.22).toFixed(2)}), inset 0 1px 0 rgba(255, 255, 255, ${(0.12 + t * 0.16).toFixed(2)})`
                    : isActive
                      ? 'inset 0 1px 0 rgba(224, 242, 254, 0.2)'
                      : 'inset 0 1px 0 rgba(255, 255, 255, 0.04)',
              }}
            >
              <Icon
                strokeWidth={strokeWidth}
                className={`w-4 h-4 transition-colors duration-150 ${
                  isActive || t > 0.28
                    ? 'text-sky-200'
                    : 'text-slate-400 group-hover:text-sky-200'
                }`}
                style={{
                  color: t > 0.55 ? '#f0f9ff' : undefined,
                }}
              />
            </span>

            {/* Label glides right subtly alongside magnified icon */}
            <span
              className="flex-1 text-left will-change-transform transition-colors duration-150"
              style={{
                transform: `translate3d(${labelShiftX.toFixed(2)}px, 0, 0)`,
                fontWeight: isActive ? 600 : 500,
                color: isActive || t > 0.45 ? '#ffffff' : undefined,
              }}
            >
              {item.label}
            </span>
          </button>
        );
      })}
    </nav>
  );
}
