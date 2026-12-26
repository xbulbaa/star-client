import { useEffect, useState } from 'react';
import { createPortal } from 'react-dom';
import {
  Download,
  Check,
  ShieldCheck,
  Maximize2,
  X,
  ChevronLeft,
  ChevronRight,
  Play,
  Globe,
  Settings,
  LayoutGrid,
  Trophy,
  BarChart3,
  Package,
  Radio,
  LogOut,
  Power,
  ArrowLeft,
  Languages,
  Gauge,
  Compass,
  Keyboard,
  Wifi,
  Clock,
  Shield,
  MousePointerClick,
  Zap,
  Search,
  Sparkles,
  Trees,
  Crosshair,
} from 'lucide-react';
import voidClientTitlePreview from '../assets/images/void_client_title_preview_1798234517627.jpg';
import voidClientEscPreview from '../assets/images/void_client_esc_frameless_preview_1798234520240.jpg';
import voidClientHudPreview from '../assets/images/void_client_hud_12_preview_1798234520736.jpg';
import {
  DEFAULT_VOID_HUD_MODULES,
  downloadVoidFabricMod,
  type VoidHudModuleConfig,
} from '../utils/voidFabricMod';

interface VoidGuiPreviewCardProps {
  enabled: boolean;
  onToggle: (next: boolean) => void;
  onLog: (level: 'INFO', source: string, message: string) => void;
}

type PreviewView = 'title' | 'esc' | 'hud' | 'live';
type LiveSubView = 'title' | 'pause' | 'modules';

const PREVIEW_IMAGES = [
  {
    id: 'title' as const,
    label: 'Menu główne',
    subtitle: 'VOID · kosmos 3D',
    src: voidClientTitlePreview,
    caption: 'Kompaktowe menu główne VOID CLIENT (styl Lunar) z lewitującymi przyciskami 3D nad kosmosem.',
  },
  {
    id: 'esc' as const,
    label: 'Menu ESC',
    subtitle: 'Bez ramki · 3D',
    src: voidClientEscPreview,
    caption: 'Menu ESC całkowicie bez zewnętrznej ramki — same latające, wypukłe przyciski 3D VOID.',
  },
  {
    id: 'hud' as const,
    label: 'Moduły HUD',
    subtitle: '12 dodatków · 3D',
    src: voidClientHudPreview,
    caption: '12 lewitujących kart 3D pod Prawym Shiftem: FPS, XYZ, Keystrokes, Ping, Zegar, Pancerz, CPS, Sprint, Zoom, Efekty, Biom, Celownik+.',
  },
];

const MODULE_META: Array<{
  key: keyof Omit<VoidHudModuleConfig, 'customTitleScreen'>;
  label: string;
  icon: typeof Gauge;
  floatClass: string;
}> = [
  { key: 'showFps', label: 'FPS', icon: Gauge, floatClass: 'void-float-1' },
  { key: 'showCoords', label: 'XYZ', icon: Compass, floatClass: 'void-float-2' },
  { key: 'showKeystrokes', label: 'Keystrokes', icon: Keyboard, floatClass: 'void-float-3' },
  { key: 'showPing', label: 'Ping', icon: Wifi, floatClass: 'void-float-1' },
  { key: 'showClock', label: 'Zegar', icon: Clock, floatClass: 'void-float-2' },
  { key: 'showArmor', label: 'Pancerz', icon: Shield, floatClass: 'void-float-3' },
  { key: 'showCps', label: 'CPS', icon: MousePointerClick, floatClass: 'void-float-2' },
  { key: 'showSprint', label: 'Sprint', icon: Zap, floatClass: 'void-float-1' },
  { key: 'showZoom', label: 'Zoom', icon: Search, floatClass: 'void-float-3' },
  { key: 'showPotions', label: 'Efekty', icon: Sparkles, floatClass: 'void-float-1' },
  { key: 'showBiome', label: 'Biom', icon: Trees, floatClass: 'void-float-2' },
  { key: 'showCrosshair', label: 'Celownik+', icon: Crosshair, floatClass: 'void-float-3' },
];

const PREVIEW_STARS = Array.from({ length: 76 }, (_, i) => {
  const s1 = Math.sin(i * 127.1 + 311.7) * 43758.5453;
  const s2 = Math.sin(i * 269.5 + 183.3) * 43758.5453;
  return {
    left: `${(s1 - Math.floor(s1)) * 100}%`,
    top: `${(s2 - Math.floor(s2)) * 100}%`,
    size: i % 6 === 0 ? 2 : 1,
    opacity: 0.25 + (i % 5) * 0.14,
  };
});

export function VoidGuiPreviewCard({
  enabled,
  onToggle,
  onLog,
}: VoidGuiPreviewCardProps) {
  const [view, setView] = useState<PreviewView>('esc');
  const [liveSub, setLiveSub] = useState<LiveSubView>('pause');
  const [modules, setModules] = useState<VoidHudModuleConfig>(DEFAULT_VOID_HUD_MODULES);
  const [downloadedKb, setDownloadedKb] = useState<number | null>(null);
  const [lightboxIdx, setLightboxIdx] = useState<number | null>(null);

  useEffect(() => {
    if (lightboxIdx === null) return;
    const onKey = (e: KeyboardEvent) => {
      if (e.key === 'Escape') setLightboxIdx(null);
      if (e.key === 'ArrowRight')
        setLightboxIdx((i) => (i === null ? null : (i + 1) % PREVIEW_IMAGES.length));
      if (e.key === 'ArrowLeft')
        setLightboxIdx((i) =>
          i === null ? null : (i - 1 + PREVIEW_IMAGES.length) % PREVIEW_IMAGES.length,
        );
    };
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, [lightboxIdx]);

  // Toggle Moduły HUD in live interactive preview with Right Shift (just like in Minecraft)
  useEffect(() => {
    if (view !== 'live' || lightboxIdx !== null) return;
    const onShiftRight = (e: KeyboardEvent) => {
      if (e.code === 'ShiftRight') {
        e.preventDefault();
        setLiveSub((prev) => (prev === 'modules' ? 'pause' : 'modules'));
      }
    };
    window.addEventListener('keydown', onShiftRight);
    return () => window.removeEventListener('keydown', onShiftRight);
  }, [view, lightboxIdx]);

  const toggleModule = (key: keyof VoidHudModuleConfig) => {
    setModules((prev) => ({ ...prev, [key]: !prev[key] }));
  };

  const handleDownloadMod = () => {
    try {
      const sizeBytes = downloadVoidFabricMod(modules);
      const kb = Math.max(1, Math.round(sizeBytes / 1024));
      setDownloadedKb(kb);
      onLog(
        'INFO',
        'Void Client',
        `Pobrano projekt moda Fabric void-client-1.2.0-fabric.zip (${kb} KB) — bezramkowe ESC 3D, menu główne Lunar, 12 modułów HUD (EQ domyślne).`,
      );
      window.setTimeout(() => setDownloadedKb(null), 3500);
    } catch {
      onLog('INFO', 'Void Client', 'Nie udało się wygenerować paczki źródłowej Void Client.');
    }
  };

  const activeImageIdx = view === 'esc' ? 1 : view === 'hud' ? 2 : 0;
  const activeImage = PREVIEW_IMAGES[activeImageIdx];

  return (
    <div className="pt-7 mt-7 border-t border-white/10 space-y-5">
      {/* Header Row */}
      <div className="flex flex-col md:flex-row md:items-end justify-between gap-3">
        <div>
          <h2
            className="text-xl font-bold text-white tracking-tight"
            style={{ fontFamily: 'var(--font-display)' }}
          >
            VOID CLIENT
          </h2>
          <p className="text-xs text-slate-400 mt-1 max-w-2xl leading-relaxed">
            Prawdziwy mod kliencki Fabric (Java + Mixin) — <strong className="text-slate-200">nie texture pack (txt)</strong>.
            Menu główne nad kosmosem, <strong className="text-slate-200">bezramkowe, lewitujące menu ESC 3D</strong>,{' '}
            <strong className="text-slate-200">12 modułów HUD</strong> pod Prawym Shiftem oraz wbudowany{' '}
            <strong className="text-sky-300">FPS Boost</strong> (Sodium, Lithium, FerriteCore, EntityCulling, ImmediatelyFast, Krypton + G1GC).
          </p>
        </div>

        {/* View Switcher */}
        <div className="inline-flex rounded-xl bg-black/50 border border-white/10 p-1 shrink-0 self-start md:self-auto">
          {(
            [
              { id: 'title', label: 'Menu główne' },
              { id: 'esc', label: 'Menu ESC' },
              { id: 'hud', label: 'Moduły HUD' },
              { id: 'live', label: 'Interaktywny 3D' },
            ] as const
          ).map((tab) => (
            <button
              key={tab.id}
              type="button"
              onClick={() => setView(tab.id)}
              className={`px-3 py-1.5 rounded-lg text-xs font-medium transition-colors cursor-pointer whitespace-nowrap ${
                view === tab.id
                  ? 'bg-sky-400/20 text-sky-100 border border-sky-300/35'
                  : 'text-slate-400 hover:text-slate-200 border border-transparent'
              }`}
            >
              {tab.label}
            </button>
          ))}
        </div>
      </div>

      {/* Large Full-Width Showcase Stage */}
      {view !== 'live' ? (
        <button
          type="button"
          onClick={() => setLightboxIdx(activeImageIdx)}
          className="group relative block w-full rounded-2xl overflow-hidden border border-sky-300/30 bg-[#02050c] aspect-[16/9] max-h-[540px] text-left cursor-pointer focus:outline-none focus:border-sky-300/75 shadow-[0_24px_60px_rgba(0,0,0,0.55)]"
        >
          <img
            src={activeImage.src}
            alt={activeImage.caption}
            className="w-full h-full object-cover transition-transform duration-500 group-hover:scale-[1.015]"
          />
          <div className="absolute inset-x-0 bottom-0 bg-gradient-to-t from-[#02050c]/95 via-[#02050c]/55 to-transparent px-5 py-4 flex items-end justify-between gap-4">
            <div>
              <div className="text-sm font-semibold text-white">{activeImage.label}</div>
              <div className="text-xs text-slate-300 mt-0.5">{activeImage.caption}</div>
            </div>
            <span className="flex items-center gap-1.5 px-3 py-1.5 rounded-lg bg-black/65 border border-sky-300/35 text-xs font-medium text-sky-200 shrink-0 group-hover:bg-sky-400/20 transition-colors">
              <Maximize2 className="w-3.5 h-3.5" />
              Powiększ
            </span>
          </div>
        </button>
      ) : (
        <div
          aria-label="Interaktywny podgląd 3D VOID CLIENT"
          className="void-3d-stage relative w-full rounded-2xl overflow-hidden border border-sky-300/30 bg-[#02050c] aspect-[16/9] max-h-[540px] flex items-center justify-center p-5 select-none shadow-[0_24px_60px_rgba(0,0,0,0.6)]"
        >
          {/* Switcher inside live stage */}
          <div className="absolute top-3.5 right-3.5 z-20 inline-flex rounded-lg bg-black/65 border border-white/15 p-0.5">
            {(
              [
                { id: 'title', label: 'Start' },
                { id: 'pause', label: 'ESC' },
                { id: 'modules', label: '12 Modułów' },
              ] as const
            ).map((sub) => (
              <button
                key={sub.id}
                type="button"
                onClick={() => setLiveSub(sub.id)}
                className={`px-2.5 py-1 rounded-md text-[11px] font-medium cursor-pointer transition-colors ${
                  liveSub === sub.id ? 'bg-sky-400/25 text-sky-100' : 'text-slate-400 hover:text-white'
                }`}
              >
                {sub.label}
              </button>
            ))}
          </div>

          {liveSub === 'title' ? (
            /* Live compact Lunar-style VOID CLIENT TitleScreen with 3D levitating buttons */
            <>
              <div
                className="pointer-events-none absolute inset-0"
                style={{
                  background:
                    'radial-gradient(ellipse 80% 58% at 50% 30%, rgba(14,75,130,0.3), rgba(4,10,24,0.86) 55%, #02040a 100%)',
                }}
              />
              {PREVIEW_STARS.map((st, idx) => (
                <span
                  key={idx}
                  className="pointer-events-none absolute rounded-full bg-sky-100"
                  style={{
                    left: st.left,
                    top: st.top,
                    width: `${st.size}px`,
                    height: `${st.size}px`,
                    opacity: st.opacity,
                  }}
                />
              ))}

              <div className="void-3d-obsidian void-float-2 absolute top-3.5 left-3.5 z-10 flex items-center gap-2 px-3 py-1.5 rounded-xl text-xs text-slate-100">
                <span className="w-2 h-2 rounded-full bg-sky-300" />
                Gracz
              </div>

              <div className="relative z-10 flex flex-col items-center gap-4">
                <div className="void-float-1 relative flex items-center justify-center mb-0.5">
                  <div
                    className="w-24 h-24 rounded-full"
                    style={{
                      background:
                        'radial-gradient(circle, #010206 42%, rgba(125,211,252,0.8) 50%, rgba(56,189,248,0.22) 60%, transparent 74%)',
                      boxShadow: '0 0 46px rgba(56,189,248,0.3)',
                    }}
                  />
                  <div
                    className="pointer-events-none absolute w-48 h-4 rounded-full border border-sky-200/45"
                    style={{
                      transform: 'rotate(-8deg)',
                      boxShadow: '0 0 18px rgba(56,189,248,0.4)',
                    }}
                  />
                </div>

                <div className="text-center void-float-3">
                  <div
                    className="text-3xl font-bold tracking-[0.22em] text-white leading-none drop-shadow-[0_6px_18px_rgba(56,189,248,0.3)]"
                    style={{ fontFamily: 'var(--font-display)' }}
                  >
                    VOID
                  </div>
                  <div className="text-[10px] font-mono tracking-[0.32em] text-sky-300/95 mt-1.5">
                    CLIENT · 1.21.4 / 1.21.8
                  </div>
                </div>

                <div className="flex flex-col sm:flex-row items-center gap-3 mt-1">
                  <button
                    type="button"
                    onClick={() => setLiveSub('pause')}
                    className="void-3d-cyan void-float-1 w-[156px] h-10 rounded-xl text-[#030712] text-sm font-bold flex items-center justify-center gap-2 cursor-pointer"
                  >
                    <Play className="w-3.5 h-3.5 fill-current" />
                    Graj
                  </button>
                  <button
                    type="button"
                    className="void-3d-obsidian void-float-2 w-[156px] h-10 rounded-xl text-slate-100 text-xs font-semibold flex items-center justify-center gap-2 cursor-pointer"
                  >
                    <Globe className="w-3.5 h-3.5 text-sky-300" />
                    Serwery
                  </button>
                </div>

                <div className="flex items-center gap-2.5 pt-1">
                  <button
                    type="button"
                    title="Ustawienia"
                    className="void-3d-obsidian void-float-1 w-9 h-9 rounded-xl flex items-center justify-center text-slate-200 cursor-pointer"
                  >
                    <Settings className="w-4 h-4" />
                  </button>
                  <button
                    type="button"
                    title="Moduły HUD"
                    onClick={() => setLiveSub('modules')}
                    className="void-3d-obsidian void-float-2 w-9 h-9 rounded-xl flex items-center justify-center text-sky-200 cursor-pointer"
                  >
                    <LayoutGrid className="w-4 h-4" />
                  </button>
                  <button
                    type="button"
                    title="Język"
                    className="void-3d-obsidian void-float-3 w-9 h-9 rounded-xl flex items-center justify-center text-slate-200 cursor-pointer"
                  >
                    <Languages className="w-4 h-4" />
                  </button>
                  <button
                    type="button"
                    title="Wyjdź"
                    className="void-3d-danger void-float-2 w-9 h-9 rounded-xl flex items-center justify-center text-rose-200 cursor-pointer"
                  >
                    <Power className="w-4 h-4" />
                  </button>
                </div>
              </div>

              <div className="absolute bottom-3 left-3.5 text-[10px] font-mono text-slate-500">
                Void Client 1.2.0
              </div>
            </>
          ) : (
            /* Live Frameless 3D ESC menu OR 12 floating 3D HUD Modules */
            <>
              <div
                className="pointer-events-none absolute inset-0"
                style={{
                  background:
                    'radial-gradient(ellipse 75% 60% at 50% 45%, rgba(56,189,248,0.14), rgba(5,10,22,0.9) 62%, #02040a 100%)',
                }}
              />

              {/* Live 3D floating corner HUD chips */}
              <div className="pointer-events-none absolute top-3.5 left-3.5 flex flex-col gap-2 z-10">
                {modules.showFps && (
                  <div className="void-3d-obsidian px-2.5 py-1 rounded-lg text-[10px] font-mono text-slate-100">
                    <span className="text-sky-300">FPS</span> 240
                  </div>
                )}
                {modules.showCoords && (
                  <div className="void-3d-obsidian px-2.5 py-1 rounded-lg text-[10px] font-mono text-slate-100">
                    <span className="text-sky-300">XYZ</span> 124 68 -42
                  </div>
                )}
                {modules.showCps && (
                  <div className="void-3d-obsidian px-2.5 py-1 rounded-lg text-[10px] font-mono text-slate-100">
                    <span className="text-sky-300">CPS</span> 12 | 9
                  </div>
                )}
                {modules.showPing && (
                  <div className="void-3d-obsidian px-2.5 py-1 rounded-lg text-[10px] font-mono text-slate-100">
                    <span className="text-sky-300">PING</span> 18ms
                  </div>
                )}
                {modules.showSprint && (
                  <div className="void-3d-obsidian px-2.5 py-1 rounded-lg text-[10px] font-mono text-sky-200">
                    SPRINT ON
                  </div>
                )}
                {modules.showBiome && (
                  <div className="void-3d-obsidian px-2.5 py-1 rounded-lg text-[10px] font-mono text-slate-100">
                    <span className="text-sky-300">BIOM</span> Tajga
                  </div>
                )}
              </div>

              {modules.showClock && (
                <div className="pointer-events-none void-3d-obsidian absolute top-14 right-3.5 px-2.5 py-1 rounded-lg text-[10px] font-mono text-slate-100 z-10">
                  22:14
                </div>
              )}

              {modules.showPotions && (
                <div className="pointer-events-none void-3d-obsidian absolute top-24 right-3.5 px-2.5 py-1 rounded-lg text-[10px] font-mono text-slate-100 z-10">
                  <span className="text-sky-300">EFEKTY</span> 2
                </div>
              )}

              {modules.showArmor && (
                <div className="pointer-events-none void-3d-obsidian absolute bottom-3.5 left-3.5 px-2.5 py-1 rounded-lg text-[10px] font-mono text-slate-100 z-10">
                  <span className="text-sky-300">ARM</span> 96%
                </div>
              )}

              {modules.showZoom && (
                <div className="pointer-events-none void-3d-obsidian absolute bottom-3.5 left-24 px-2.5 py-1 rounded-lg text-[10px] font-mono text-slate-200 z-10">
                  ZOOM [C]
                </div>
              )}

              {modules.showKeystrokes && (
                <div className="pointer-events-none absolute bottom-3.5 right-3.5 grid grid-cols-3 gap-1.5 z-10">
                  <div />
                  <div className="void-3d-cyan w-6 h-6 rounded-md flex items-center justify-center text-[10px] font-bold text-[#030712]">
                    W
                  </div>
                  <div />
                  {['A', 'S', 'D'].map((k) => (
                    <div
                      key={k}
                      className="void-3d-obsidian w-6 h-6 rounded-md flex items-center justify-center text-[10px] font-mono text-slate-200"
                    >
                      {k}
                    </div>
                  ))}
                </div>
              )}

              {modules.showCrosshair && liveSub === 'pause' && (
                <div className="pointer-events-none absolute inset-0 flex items-center justify-center opacity-20">
                  <Crosshair className="w-8 h-8 text-sky-200" />
                </div>
              )}

              {liveSub === 'pause' ? (
                /* FRAMELESS floating 3D ESC pause menu — zero outer box or border frame */
                <div className="relative z-10 w-[348px] max-w-full flex flex-col items-center gap-3.5">
                  <div className="void-float-1 flex items-center gap-3.5 mb-0.5">
                    <div className="text-center">
                      <div
                        className="text-3xl font-bold tracking-[0.18em] text-white leading-none drop-shadow-[0_6px_18px_rgba(0,0,0,0.9)]"
                        style={{ fontFamily: 'var(--font-display)' }}
                      >
                        VOID
                      </div>
                      <div className="text-[10px] font-mono tracking-[0.3em] text-sky-300 mt-1">
                        CLIENT
                      </div>
                    </div>
                    <div className="void-3d-obsidian flex items-center gap-1.5 px-2.5 py-1.5 rounded-xl text-xs text-slate-100">
                      <span className="w-2 h-2 rounded-full bg-sky-300" />
                      Gracz
                    </div>
                  </div>

                  <button
                    type="button"
                    onClick={() => setLiveSub('title')}
                    className="void-3d-cyan void-float-2 w-full h-11 rounded-xl text-[#030712] text-sm font-bold flex items-center justify-center gap-2 cursor-pointer"
                  >
                    <Play className="w-4 h-4 fill-current" />
                    Wróć do gry
                  </button>

                  <div className="w-full grid grid-cols-2 gap-3">
                    <button type="button" className="void-3d-obsidian void-float-1 h-10 rounded-xl px-3 flex items-center justify-center gap-2 text-xs font-medium text-slate-100 cursor-pointer">
                      <Settings className="w-3.5 h-3.5 text-sky-300 shrink-0" />
                      Ustawienia
                    </button>
                    <button
                      type="button"
                      onClick={() => setLiveSub('modules')}
                      className="void-3d-obsidian void-float-3 h-10 rounded-xl px-3 flex items-center justify-center gap-2 text-xs font-semibold text-white border-sky-300/65 cursor-pointer"
                    >
                      <LayoutGrid className="w-3.5 h-3.5 text-sky-300 shrink-0" />
                      Moduły HUD
                    </button>
                    <button type="button" className="void-3d-obsidian void-float-2 h-10 rounded-xl px-3 flex items-center justify-center gap-2 text-xs font-medium text-slate-100 cursor-pointer">
                      <Trophy className="w-3.5 h-3.5 text-sky-200/85 shrink-0" />
                      Postępy
                    </button>
                    <button type="button" className="void-3d-obsidian void-float-1 h-10 rounded-xl px-3 flex items-center justify-center gap-2 text-xs font-medium text-slate-100 cursor-pointer">
                      <BarChart3 className="w-3.5 h-3.5 text-sky-200/85 shrink-0" />
                      Statystyki
                    </button>
                    <button type="button" className="void-3d-obsidian void-float-3 h-10 rounded-xl px-3 flex items-center justify-center gap-2 text-xs font-medium text-slate-100 cursor-pointer">
                      <Package className="w-3.5 h-3.5 text-sky-200/85 shrink-0" />
                      Paczki zasobów
                    </button>
                    <button type="button" className="void-3d-obsidian void-float-2 h-10 rounded-xl px-3 flex items-center justify-center gap-2 text-xs font-medium text-slate-100 cursor-pointer">
                      <Radio className="w-3.5 h-3.5 text-sky-200/85 shrink-0" />
                      Open to LAN
                    </button>
                  </div>

                  <button
                    type="button"
                    onClick={() => setLiveSub('title')}
                    className="void-3d-danger void-float-3 w-[216px] h-10 rounded-xl text-rose-100 text-xs font-semibold flex items-center justify-center gap-2 cursor-pointer mt-1"
                  >
                    <LogOut className="w-3.5 h-3.5" />
                    Wyjdź do menu
                  </button>
                </div>
              ) : (
                /* Frameless 4x3 grid of 12 floating 3D HUD module cards */
                <div className="relative z-10 w-full max-w-[590px] flex flex-col items-center gap-4">
                  <div className="void-float-1 flex items-center gap-3">
                    <button
                      type="button"
                      onClick={() => setLiveSub('pause')}
                      className="void-3d-obsidian flex items-center gap-1 px-2.5 py-1 rounded-lg text-[11px] text-sky-200 cursor-pointer"
                    >
                      <ArrowLeft className="w-3 h-3" />
                      ESC
                    </button>
                    <div
                      className="text-lg font-bold tracking-[0.12em] text-white drop-shadow-[0_4px_14px_rgba(56,189,248,0.28)]"
                      style={{ fontFamily: 'var(--font-display)' }}
                    >
                      VOID · Moduły HUD
                    </div>
                  </div>

                  <div className="w-full grid grid-cols-2 sm:grid-cols-4 gap-3">
                    {MODULE_META.map((m) => {
                      const on = modules[m.key];
                      const Icon = m.icon;
                      return (
                        <button
                          key={m.key}
                          type="button"
                          onClick={() => toggleModule(m.key)}
                          className={`void-3d-obsidian ${m.floatClass} flex items-center justify-between gap-2 px-3 py-2.5 rounded-xl cursor-pointer ${
                            on ? 'border-sky-300/75 text-white' : 'opacity-65 border-white/15 text-slate-400'
                          }`}
                        >
                          <span className="flex items-center gap-1.5 min-w-0">
                            <Icon className={`w-3.5 h-3.5 shrink-0 ${on ? 'text-sky-300' : 'text-slate-500'}`} />
                            <span className="text-[11px] font-medium truncate">{m.label}</span>
                          </span>
                          <span
                            className={`w-6 h-3.5 rounded-full relative transition-colors shrink-0 ${
                              on ? 'bg-sky-400' : 'bg-slate-700'
                            }`}
                          >
                            <span
                              className={`absolute top-0.5 w-2.5 h-2.5 rounded-full bg-white transition-all ${
                                on ? 'left-3' : 'left-0.5'
                              }`}
                            />
                          </span>
                        </button>
                      );
                    })}
                  </div>
                </div>
              )}
            </>
          )}
        </div>
      )}

      {/* 3-Image Thumbnail Strip */}
      <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
        {PREVIEW_IMAGES.map((img) => (
          <button
            key={img.id}
            type="button"
            onClick={() => setView(img.id)}
            className={`group relative rounded-xl overflow-hidden border aspect-[16/9] transition-all cursor-pointer text-left ${
              view === img.id
                ? 'border-sky-300/80 ring-1 ring-sky-300/40'
                : 'border-white/10 opacity-80 hover:opacity-100 hover:border-white/30'
            }`}
          >
            <img src={img.src} alt={img.label} className="w-full h-full object-cover" />
            <div className="absolute inset-x-0 bottom-0 bg-gradient-to-t from-black/90 via-black/45 to-transparent px-3 py-2">
              <div className="text-xs font-semibold text-white leading-tight">{img.label}</div>
              <div className="text-[10px] text-sky-200/85">{img.subtitle}</div>
            </div>
          </button>
        ))}
      </div>

      {/* Bottom Controls & Download Row */}
      <div className="grid grid-cols-1 lg:grid-cols-[1.2fr_1fr] gap-3 pt-1">
        <div className="flex flex-col sm:flex-row gap-2.5">
          <label className="flex-1 flex items-center justify-between gap-3 obsidian-sub rounded-xl px-4 py-3 cursor-pointer">
            <div>
              <div className="text-xs font-semibold text-white">Menu główne Lunar (kosmos)</div>
              <div className="text-[11px] text-slate-400">Ekran startowy VOID CLIENT 3D</div>
            </div>
            <input
              type="checkbox"
              checked={modules.customTitleScreen}
              onChange={() => toggleModule('customTitleScreen')}
              className="w-4 h-4 accent-sky-400 cursor-pointer shrink-0"
            />
          </label>

          <label className="flex-1 flex items-center justify-between gap-3 obsidian-sub rounded-xl px-4 py-3 cursor-pointer">
            <div>
              <div className="text-xs font-semibold text-white">Auto-sync z aplikacją desktop</div>
              <div className="text-[11px] text-slate-400">Ładuje zbudowany <span className="font-mono">.jar</span></div>
            </div>
            <input
              type="checkbox"
              checked={enabled}
              onChange={(e) => onToggle(e.target.checked)}
              className="w-4 h-4 accent-sky-400 cursor-pointer shrink-0"
            />
          </label>
        </div>

        <div className="flex flex-wrap sm:flex-nowrap items-center justify-between gap-3 rounded-xl bg-sky-400/[0.06] border border-sky-300/20 px-4 py-3">
          <div className="flex items-start gap-2 text-[11px] text-sky-100/90 leading-snug">
            <ShieldCheck className="w-4 h-4 text-sky-300 shrink-0 mt-0.5" />
            <span>
              EQ i kontenery 100% domyślne. Paczka ma <span className="font-mono text-sky-200">BUILD.bat</span> do zbudowania <span className="font-mono text-sky-200">.jar</span>.
            </span>
          </div>
          <button
            type="button"
            onClick={handleDownloadMod}
            className="flex items-center justify-center gap-2 px-4 py-2.5 rounded-xl bg-sky-400 hover:bg-sky-300 text-[#030712] text-xs font-semibold transition-colors cursor-pointer whitespace-nowrap shrink-0"
          >
            {downloadedKb !== null ? (
              <Check className="w-3.5 h-3.5" />
            ) : (
              <Download className="w-3.5 h-3.5" />
            )}
            {downloadedKb !== null ? `Pobrano (${downloadedKb} KB)` : 'Pobierz mod Fabric (.zip)'}
          </button>
        </div>
      </div>

      {/* Clear 3-step full desktop launcher guide */}
      <div className="grid grid-cols-1 md:grid-cols-3 gap-2.5 text-[11px] text-slate-300">
        <div className="obsidian-sub rounded-xl px-3.5 py-2.5">
          <span className="font-mono text-sky-300 mr-1.5">1.</span>
          Wyeksportuj projekt na <strong className="text-white">GitHub</strong>, pobierz jako ZIP i rozpakuj na Windows.
        </div>
        <div className="obsidian-sub rounded-xl px-3.5 py-2.5">
          <span className="font-mono text-sky-300 mr-1.5">2.</span>
          Odpal <span className="font-mono text-sky-200">build-exe.bat</span> — zbuduje pełny launcher <span className="font-mono text-sky-200">.exe</span> ze skrótem na pulpit (wbudowuje <strong className="text-white">VOID CLIENT</strong> automatycznie).
        </div>
        <div className="obsidian-sub rounded-xl px-3.5 py-2.5">
          <span className="font-mono text-sky-300 mr-1.5">3.</span>
          Zaloguj się w launcherze i kliknij <strong className="text-white">Graj</strong> — w grze wciśnij <strong className="text-white">Prawy Shift</strong>, żeby otworzyć 12 modułów HUD.
        </div>
      </div>

      {/* Fullscreen Lightbox Modal */}
      {lightboxIdx !== null &&
        createPortal(
          <div
            role="dialog"
            aria-modal="true"
            aria-label="Powiększony podgląd VOID CLIENT"
            onClick={() => setLightboxIdx(null)}
            className="fixed inset-0 z-[130] bg-black/92 flex items-center justify-center p-4 md:p-8"
          >
            <div
              onClick={(e) => e.stopPropagation()}
              className="relative w-full max-w-6xl rounded-2xl overflow-hidden border border-sky-300/35 bg-[#03050a] shadow-2xl"
            >
              <button
                type="button"
                aria-label="Zamknij podgląd"
                onClick={() => setLightboxIdx(null)}
                className="absolute top-3 right-3 z-10 w-9 h-9 rounded-lg bg-black/75 border border-white/15 hover:border-sky-300/60 flex items-center justify-center text-white cursor-pointer"
              >
                <X className="w-4 h-4" />
              </button>

              <button
                type="button"
                aria-label="Poprzednie zdjęcie"
                onClick={() =>
                  setLightboxIdx((lightboxIdx - 1 + PREVIEW_IMAGES.length) % PREVIEW_IMAGES.length)
                }
                className="absolute left-3 top-1/2 -translate-y-1/2 z-10 w-10 h-10 rounded-lg bg-black/75 border border-white/15 hover:border-sky-300/60 flex items-center justify-center text-white cursor-pointer"
              >
                <ChevronLeft className="w-5 h-5" />
              </button>

              <button
                type="button"
                aria-label="Następne zdjęcie"
                onClick={() => setLightboxIdx((lightboxIdx + 1) % PREVIEW_IMAGES.length)}
                className="absolute right-3 top-1/2 -translate-y-1/2 z-10 w-10 h-10 rounded-lg bg-black/75 border border-white/15 hover:border-sky-300/60 flex items-center justify-center text-white cursor-pointer"
              >
                <ChevronRight className="w-5 h-5" />
              </button>

              <img
                src={PREVIEW_IMAGES[lightboxIdx].src}
                alt={PREVIEW_IMAGES[lightboxIdx].caption}
                className="w-full h-auto max-h-[82vh] object-contain bg-[#02050c]"
              />

              <div className="px-5 py-3 border-t border-white/10 flex items-center justify-between gap-3 text-xs text-slate-300">
                <span>
                  <strong className="text-white">{PREVIEW_IMAGES[lightboxIdx].label}:</strong>{' '}
                  {PREVIEW_IMAGES[lightboxIdx].caption}
                </span>
                <span className="font-mono text-slate-500 shrink-0">
                  {lightboxIdx + 1}/{PREVIEW_IMAGES.length}
                </span>
              </div>
            </div>
          </div>,
          document.body,
        )}
    </div>
  );
}
