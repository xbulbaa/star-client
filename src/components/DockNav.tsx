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

const INFLUENCE_RADIUS = 96;
const MAX_ICON_BOOST = 0.16;
const MAX_ROW_SPREAD = 2;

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
        const centerLocal = el.offsetTop + el.offsetHeight / 2;
        const dist = Math.abs(pointerY - centerLocal);
        if (dist >= INFLUENCE_RADIUS) return 0;
        const norm = dist / INFLUENCE_RADIUS;
        return Math.pow(Math.cos(norm * Math.PI * 0.5), 1.8);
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
        glowOpacity: pointerY !== null ? Math.min(1, maxInf * 1.1) : maxInf,
      });

      if (needsMore) {
        rafRef.current = requestAnimationFrame(tick);
      } else {
        rafRef.current = null;
      }
    };

    rafRef.current = requestAnimationFrame(tick);
  };

  const handlePointerMove = (e: React.PointerEvent<HTMLElement>) => {
    if (reducedMotion || e.pointerType !== 'mouse' || !navRef.current) return;
    const navRect = navRef.current.getBoundingClientRect();
    const scaleY = navRect.height / Math.max(navRef.current.offsetHeight, 1);
    targetCursorY.current = (e.clientY - navRect.top) / Math.max(scaleY, 0.001);
    ensureLoop();
  };

  const handlePointerLeave = () => {
    targetCursorY.current = null;
    ensureLoop();
  };

  const yOffsets = items.map((_, i) => {
    let shift = 0;
    for (let j = 0; j < items.length; j++) {
      if (j === i) continue;
      const push = renderState.influences[j] * MAX_ROW_SPREAD;
      if (j < i) shift += push * 0.5;
      else shift -= push * 0.5;
    }
    return shift;
  });

  return (
    <nav
      ref={navRef}
      aria-label="Nawigacja główna"
      onPointerMove={handlePointerMove}
      onPointerLeave={handlePointerLeave}
      className="relative flex flex-col gap-1.5 pt-4 border-t border-[#d8b4fe]/[0.09] overflow-visible"
    >
      {/* Subtle sliding amethyst wash */}
      <div
        aria-hidden="true"
        className="pointer-events-none absolute -left-2 right-0 h-24 rounded-full blur-2xl"
        style={{
          top: `${renderState.glowY - 48}px`,
          opacity: renderState.glowOpacity * 0.22,
          background:
            'radial-gradient(circle at 24% 50%, rgba(182, 138, 255, 0.45), transparent 72%)',
        }}
      />

      {items.map((item, idx) => {
        const Icon = item.icon;
        const isActive = activeTab === item.id;
        const t = reducedMotion ? 0 : renderState.influences[idx] ?? 0;
        const yOffset = reducedMotion ? 0 : yOffsets[idx] ?? 0;

        const tileScale = 1 + t * MAX_ICON_BOOST;
        const strokeWidth = 1.7 + t * 0.3;
        const labelShiftX = t * 5;
        const rowShiftX = t * 2;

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
            className={`relative group flex items-center gap-3 w-full px-2.5 py-2 rounded-xl text-[13px] cursor-pointer whitespace-nowrap will-change-transform focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[#c59bf0] transition-colors ${
              isActive
                ? 'bg-[#a875f5]/[0.14] text-[#f5f0ff] border border-[#c59bf0]/[0.24]'
                : t > 0.28
                  ? 'bg-[#d8b4fe]/[0.045] text-[#f3effa] border border-[#d8b4fe]/[0.08]'
                  : 'text-[#a397ba] hover:text-[#f3effa] border border-transparent'
            }`}
          >
            {/* Minimalist vertical indicator */}
            <span
              className="absolute left-0 top-1/2 -translate-y-1/2 -translate-x-1.5 w-[3px] rounded-full bg-[#c59bf0] transition-all duration-200"
              style={{
                height: isActive ? `${14 + t * 6}px` : `${Math.round(t * 8)}px`,
                opacity: isActive ? 1 : Math.max(0, (t - 0.52) * 1.3),
              }}
              aria-hidden="true"
            />

            {/* Minimal icon tile */}
            <span
              className="relative w-8 h-8 rounded-[9px] inline-flex items-center justify-center shrink-0 will-change-transform border transition-colors duration-150"
              style={{
                transform: `scale(${tileScale.toFixed(3)}) translateZ(0)`,
                transformOrigin: 'left center',
                background: isActive
                  ? 'rgba(182, 138, 255, 0.2)'
                  : t > 0.1
                    ? `rgba(216, 180, 254, ${(0.04 + t * 0.08).toFixed(2)})`
                    : 'rgba(255, 255, 255, 0.025)',
                borderColor: isActive
                  ? 'rgba(197, 155, 240, 0.36)'
                  : t > 0.1
                    ? `rgba(216, 180, 254, ${(0.08 + t * 0.18).toFixed(2)})`
                    : 'rgba(216, 180, 254, 0.06)',
              }}
            >
              <Icon
                strokeWidth={strokeWidth}
                className={`w-4 h-4 transition-colors duration-150 ${
                  isActive || t > 0.3
                    ? 'text-[#d8b4fe]'
                    : 'text-[#9689b0] group-hover:text-[#d8b4fe]'
                }`}
              />
            </span>

            <span
              className="flex-1 text-left will-change-transform transition-colors duration-150"
              style={{
                transform: `translate3d(${labelShiftX.toFixed(2)}px, 0, 0)`,
                fontWeight: isActive ? 600 : 500,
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
