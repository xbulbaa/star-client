import { useEffect, useMemo, useState } from 'react';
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
  Users,
  Plus,
  RefreshCw,
} from 'lucide-react';
import voidClientTitlePreview from '../assets/images/ametyst_mc_title_preview_v2_1798660905272.jpg';
import voidClientEscPreview from '../assets/images/ametyst_mc_esc_preview_v3_1798661621884.jpg';
import voidClientHudPreview from '../assets/images/ametyst_mc_hud_preview_v2_1798660477532.jpg';
import mineShadersBg from '../assets/images/minecraft_amethyst_mine_shaders_1798660109571.jpg';
import { AmetystHubTab } from './AmetystHubTab';
import {
  DEFAULT_VOID_HUD_MODULES,
  downloadVoidFabricMod,
  type VoidHudModuleConfig,
} from '../utils/voidFabricMod';
import type {
  CosmeticState,
  GameProfile,
  LauncherSettings,
  MinecraftAccount,
} from '../types/launcher';

const AMETYST_LOGO = '/assets/aistudio/ametyst_logo.png';

interface VoidGuiPreviewCardProps {
  enabled: boolean;
  classicEscGui: boolean;
  fpsBoostEnabled: boolean;
  onToggle: (next: boolean) => void;
  onToggleClassicEscGui: (next: boolean) => void;
  onToggleFpsBoost: (next: boolean) => void;
  onLog: (level: 'INFO' | 'WARN', source: string, message: string) => void;
  account: MinecraftAccount | null;
  cosmetics: CosmeticState;
  settings: LauncherSettings;
  profiles: GameProfile[];
  selectedProfile: GameProfile;
  onChangeCosmetics: (next: CosmeticState) => void;
  onChangeSettings: (next: LauncherSettings) => void;
  onSelectProfile: (profile: GameProfile) => void;
  onOpenLogin: () => void;
}

type PreviewView = 'title' | 'esc' | 'hud' | 'live';
type LiveSubView = 'title' | 'pause' | 'ametyst' | 'modules' | 'modmenu' | 'ias';

interface FactoryModItem {
  id: string;
  name: string;
  version: string;
  author: string;
  category: 'core' | 'fps';
  description: string;
}

const FACTORY_MODS: FactoryModItem[] = [
  {
    id: 'ametyst',
    name: 'Ametyst Client',
    version: '1.2.0',
    author: 'Ametyst',
    category: 'core',
    description: 'Kompaktowe menu ESC, bezramkowy ekran startowy i 12 kart HUD pod Prawym Shiftem.',
  },
  {
    id: 'ias',
    name: 'In-Game Account Switcher',
    version: '9.0.2',
    author: 'VidTu',
    category: 'core',
    description: 'Szybkie przełączanie kont bez restartowania gry — wbudowane fabrycznie z dedykowanym GUI.',
  },
  {
    id: 'modmenu',
    name: 'Mod Menu',
    version: '11.0.3',
    author: 'Prospector',
    category: 'core',
    description: 'Lista i konfiguracja wszystkich zainstalowanych modów Fabric dostępna wprost z ESC.',
  },
  {
    id: 'sodium',
    name: 'Sodium',
    version: '0.6.5',
    author: 'CaffeineMC',
    category: 'fps',
    description: 'Nowoczesny silnik renderowania zwiększający FPS i eliminujący zacięcia chunków.',
  },
  {
    id: 'lithium',
    name: 'Lithium',
    version: '0.14.6',
    author: 'CaffeineMC',
    category: 'fps',
    description: 'Optymalizacja logiki gry, fizyki i AI mobów bez zmiany mechaniki Minecrafta.',
  },
  {
    id: 'ferritecore',
    name: 'FerriteCore',
    version: '7.1.1',
    author: 'malte0811',
    category: 'fps',
    description: 'Znacząco zmniejsza zużycie pamięci RAM przez modele bloków i stanów.',
  },
  {
    id: 'entityculling',
    name: 'EntityCulling',
    version: '1.7.2',
    author: 'tr7zw',
    category: 'fps',
    description: 'Pomija renderowanie niewidocznych mobów i bloków schowanych za ścianami.',
  },
  {
    id: 'immediatelyfast',
    name: 'ImmediatelyFast',
    version: '1.3.3',
    author: 'RK_01',
    category: 'fps',
    description: 'Przyspiesza rysowanie HUD, czcionek, GUI i tekstur bytów.',
  },
  {
    id: 'krypton',
    name: 'Krypton',
    version: '0.2.8',
    author: 'astei',
    category: 'fps',
    description: 'Optymalizuje stos sieciowy Netty dla niższego pingu i mniejszego narzutu CPU.',
  },
];

const PREVIEW_IMAGES = [
  {
    id: 'title' as const,
    label: 'Menu główne',
    subtitle: 'Bezramkowe · Minimal',
    src: voidClientTitlePreview,
    caption: 'Minimalistyczne, bezramkowe menu główne Ametyst nad rozmytą kopalnią ametystów na shaderach.',
  },
  {
    id: 'esc' as const,
    label: 'Menu ESC',
    subtitle: '4 przyciski · Kompaktowe',
    src: voidClientEscPreview,
    caption: 'Kompaktowe menu ESC: Wróć do gry, Ustawienia, Mod Menu i stonowany czerwony Wyjdź + mały przełącznik na klasyczne GUI.',
  },
  {
    id: 'hud' as const,
    label: 'Moduły HUD',
    subtitle: '12 kart · Prawy Shift',
    src: voidClientHudPreview,
    caption: '12 przejrzystych kart HUD pod Prawym Shiftem: FPS, XYZ, Keys, Ping, Clock, Armor, CPS, Sprint, Zoom, FX, Biome, Aim.',
  },
];

const MODULE_META: Array<{
  key: keyof Omit<VoidHudModuleConfig, 'customTitleScreen'>;
  label: string;
  icon: typeof Gauge;
}> = [
  { key: 'showFps', label: 'FPS', icon: Gauge },
  { key: 'showCoords', label: 'XYZ', icon: Compass },
  { key: 'showKeystrokes', label: 'Keys', icon: Keyboard },
  { key: 'showPing', label: 'Ping', icon: Wifi },
  { key: 'showClock', label: 'Clock', icon: Clock },
  { key: 'showArmor', label: 'Armor', icon: Shield },
  { key: 'showCps', label: 'CPS', icon: MousePointerClick },
  { key: 'showSprint', label: 'Sprint', icon: Zap },
  { key: 'showZoom', label: 'Zoom', icon: Search },
  { key: 'showPotions', label: 'FX', icon: Sparkles },
  { key: 'showBiome', label: 'Biome', icon: Trees },
  { key: 'showCrosshair', label: 'Aim', icon: Crosshair },
];

export function VoidGuiPreviewCard({
  enabled,
  classicEscGui,
  fpsBoostEnabled,
  onToggle,
  onToggleClassicEscGui,
  onToggleFpsBoost,
  onLog,
  account,
  cosmetics,
  settings,
  profiles,
  selectedProfile,
  onChangeCosmetics,
  onChangeSettings,
  onSelectProfile,
  onOpenLogin,
}: VoidGuiPreviewCardProps) {
  const [view, setView] = useState<PreviewView>('live');
  const [liveSub, setLiveSub] = useState<LiveSubView>('pause');
  const [modules, setModules] = useState<VoidHudModuleConfig>(DEFAULT_VOID_HUD_MODULES);
  const [downloadedKb, setDownloadedKb] = useState<number | null>(null);
  const [lightboxIdx, setLightboxIdx] = useState<number | null>(null);

  // Dedicated Mod Menu interactive state
  const [modQuery, setModQuery] = useState('');
  const [modFilter, setModFilter] = useState<'all' | 'core' | 'fps'>('all');
  const [selectedModId, setSelectedModId] = useState<string>('ias');
  const [enabledModIds, setEnabledModIds] = useState<Record<string, boolean>>(() =>
    Object.fromEntries(FACTORY_MODS.map((m) => [m.id, true])),
  );

  // Dedicated In-Game Account Switcher interactive state
  const [iasAccounts, setIasAccounts] = useState<Array<{ id: string; name: string; kind: 'Microsoft' | 'Offline' }>>([
    { id: 'acc-1', name: 'Gracz', kind: 'Microsoft' },
    { id: 'acc-2', name: 'AltPvP', kind: 'Offline' },
  ]);
  const [activeIasId, setActiveIasId] = useState<string>('acc-1');
  const [newIasName, setNewIasName] = useState('');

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

  const filteredFactoryMods = useMemo(() => {
    const q = modQuery.trim().toLowerCase();
    return FACTORY_MODS.filter((m) => {
      if (modFilter !== 'all' && m.category !== modFilter) return false;
      if (!q) return true;
      return (
        m.name.toLowerCase().includes(q) ||
        m.id.toLowerCase().includes(q) ||
        m.description.toLowerCase().includes(q)
      );
    });
  }, [modQuery, modFilter]);

  const selectedMod =
    filteredFactoryMods.find((m) => m.id === selectedModId) ??
    FACTORY_MODS.find((m) => m.id === selectedModId) ??
    FACTORY_MODS[0];

  const activeIasAccount =
    iasAccounts.find((a) => a.id === activeIasId) ?? iasAccounts[0];

  const toggleModule = (key: keyof VoidHudModuleConfig) => {
    setModules((prev) => ({ ...prev, [key]: !prev[key] }));
  };

  const openLiveSub = (sub: LiveSubView) => {
    setView('live');
    setLiveSub(sub);
  };

  const handleToggleClassicEsc = () => {
    const next = !classicEscGui;
    onToggleClassicEscGui(next);
    onLog(
      'INFO',
      'Ametyst',
      next
        ? 'Przełączono menu ESC na klasyczne GUI Minecrafta (zapisano w ustawieniach).'
        : 'Przywrócono kompaktowe menu ESC Ametyst (zapisano w ustawieniach).',
    );
  };

  const handleAddIasAccount = (e: React.FormEvent) => {
    e.preventDefault();
    const clean = newIasName.trim().slice(0, 16);
    if (!clean) return;
    const id = `acc-${Date.now()}`;
    setIasAccounts((prev) => [...prev, { id, name: clean, kind: 'Offline' }]);
    setActiveIasId(id);
    setNewIasName('');
    onLog('INFO', 'IAS', `Przełączono podgląd konta w In-Game Account Switcher na „${clean}”.`);
  };

  const handleDownloadMod = () => {
    try {
      const sizeBytes = downloadVoidFabricMod(modules);
      const kb = Math.max(1, Math.round(sizeBytes / 1024));
      setDownloadedKb(kb);
      onLog(
        'INFO',
        'Ametyst',
        `Pobrano projekt moda Fabric void-client-1.2.0-fabric.zip (${kb} KB) — kompaktowe ESC, dedykowane GUI Mod Menu i IAS, 12 modułów HUD.`,
      );
      window.setTimeout(() => setDownloadedKb(null), 3500);
    } catch {
      onLog('INFO', 'Ametyst', 'Nie udało się wygenerować paczki źródłowej moda.');
    }
  };

  const activeImageIdx = view === 'esc' ? 1 : view === 'hud' ? 2 : 0;
  const activeImage = PREVIEW_IMAGES[activeImageIdx];

  return (
    <div className="space-y-6">
      {/* Header Row */}
      <div className="flex flex-col md:flex-row md:items-end justify-between gap-3">
        <div>
          <h2
            className="text-lg font-semibold text-[#f7f5fa] tracking-tight"
            style={{ fontFamily: 'var(--font-display)' }}
          >
            Mod kliencki Ametyst
          </h2>
          <p className="text-xs text-[#9c90b5] mt-1 max-w-2xl leading-relaxed">
            Prawdziwy mod Fabric z <strong className="text-[#e4dbf4]">kompaktowym menu ESC</strong> (Wróć do gry, Ustawienia, Mod Menu + przełącznik klasycznego GUI),
            fabrycznymi modami <strong className="text-[#d8b4fe]">Mod Menu</strong> i <strong className="text-[#d8b4fe]">In-Game Account Switcher</strong> z osobnymi GUI oraz pełnym <strong className="text-[#d8b4fe]">FPS Boost</strong>.
          </p>
        </div>

        {/* View Switcher */}
        <div className="inline-flex rounded-xl bg-[#0c0814]/75 border border-[#d8b4fe]/[0.1] p-1 shrink-0 self-start md:self-auto">
          {(
            [
              { id: 'title', label: 'Start' },
              { id: 'esc', label: 'Menu ESC' },
              { id: 'hud', label: 'HUD' },
              { id: 'live', label: 'Interaktywne GUI' },
            ] as const
          ).map((tab) => (
            <button
              key={tab.id}
              type="button"
              onClick={() => setView(tab.id)}
              className={`px-3 py-1.5 rounded-lg text-xs font-medium transition-all duration-200 cursor-pointer whitespace-nowrap ${
                view === tab.id
                  ? 'bg-[#a875f5]/20 text-[#f3eaff] border border-[#c59bf0]/35'
                  : 'text-[#9c90b5] hover:text-[#f3effa] border border-transparent'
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
          key={activeImage.id}
          type="button"
          onClick={() => setLightboxIdx(activeImageIdx)}
          className="soft-view-in group relative block w-full rounded-2xl overflow-hidden border border-[#d8b4fe]/[0.14] bg-[#09070e] aspect-[16/9] max-h-[540px] text-left cursor-pointer focus:outline-none focus:border-[#c59bf0]/65 shadow-[0_24px_60px_rgba(0,0,0,0.5)]"
        >
          <img
            src={activeImage.src}
            alt={activeImage.caption}
            className="w-full h-full object-cover transition-transform duration-500 group-hover:scale-[1.015]"
          />
          <div className="absolute inset-x-0 bottom-0 bg-gradient-to-t from-[#09070e]/95 via-[#09070e]/50 to-transparent px-5 py-4 flex items-end justify-between gap-4">
            <div>
              <div className="text-sm font-semibold text-[#f8f5ff]">{activeImage.label}</div>
              <div className="text-xs text-[#d1c5e6] mt-0.5">{activeImage.caption}</div>
            </div>
            <span className="flex items-center gap-1.5 px-3 py-1.5 rounded-lg bg-[#0c0814]/80 border border-[#c59bf0]/35 text-xs font-medium text-[#e9d5ff] shrink-0 group-hover:bg-[#a875f5]/20 transition-colors">
              <Maximize2 className="w-3.5 h-3.5" />
              Powiększ
            </span>
          </div>
        </button>
      ) : (
        <div
          aria-label="Interaktywny podgląd klienta"
          className="relative w-full rounded-2xl overflow-hidden border border-white/[0.12] bg-[#08060d] aspect-[16/9] max-h-[540px] flex items-center justify-center p-5 select-none shadow-[0_24px_60px_rgba(0,0,0,0.55)]"
        >
          {/* Shared blurred amethyst mineshaft backdrop */}
          <img
            src={mineShadersBg}
            alt=""
            aria-hidden="true"
            className={`pointer-events-none absolute inset-0 w-full h-full object-cover scale-105 transition-all duration-300 ${
              classicEscGui && liveSub === 'pause'
                ? 'blur-[2px] brightness-[0.36] saturate-[0.35]'
                : 'blur-[7px] brightness-[0.52] saturate-[1.08]'
            }`}
          />
          <div
            aria-hidden="true"
            className="pointer-events-none absolute inset-0 transition-opacity duration-300"
            style={{
              background:
                classicEscGui && liveSub === 'pause'
                  ? 'linear-gradient(180deg, rgba(16,16,16,0.68), rgba(10,10,10,0.78))'
                  : 'radial-gradient(ellipse 68% 58% at 50% 44%, rgba(167,139,250,0.12), rgba(10,7,18,0.56) 68%, rgba(5,3,10,0.86) 100%)',
            }}
          />

          {/* Violet + subtle emerald Aurora Borealis sky overlay */}
          {settings.auroraSky && !(classicEscGui && liveSub === 'pause') && (
            <div
              aria-hidden="true"
              className="pointer-events-none absolute inset-x-0 top-0 h-[72%] overflow-hidden opacity-85"
              style={{
                maskImage: 'linear-gradient(180deg, rgba(0,0,0,0.95) 0%, transparent 100%)',
                WebkitMaskImage: 'linear-gradient(180deg, rgba(0,0,0,0.95) 0%, transparent 100%)',
              }}
            >
              <div className="aurora-band aurora-band-1" />
              <div className="aurora-band aurora-band-2" />
              <div className="aurora-rays" />
            </div>
          )}

          {/* Top-center sub-view switcher */}
          <div className="absolute top-3.5 left-1/2 -translate-x-1/2 z-20 inline-flex rounded-full bg-[#09060f]/70 backdrop-blur-md border border-white/[0.1] p-0.5 max-w-[calc(100%-170px)] overflow-x-auto">
            {(
              [
                { id: 'title', label: 'Start' },
                { id: 'pause', label: 'ESC' },
                { id: 'ametyst', label: 'Ametyst' },
                { id: 'modmenu', label: 'Mod Menu' },
                { id: 'ias', label: 'Konta (IAS)' },
                { id: 'modules', label: 'HUD' },
              ] as const
            ).map((sub) => (
              <button
                key={sub.id}
                type="button"
                onClick={() => setLiveSub(sub.id)}
                className={`px-2.5 py-1 rounded-full text-[11px] font-medium cursor-pointer transition-all duration-200 whitespace-nowrap ${
                  liveSub === sub.id
                    ? 'bg-white/[0.15] text-white shadow-[inset_0_1px_0_rgba(255,255,255,0.18)]'
                    : 'text-[#a397ba] hover:text-white'
                }`}
              >
                {sub.label}
              </button>
            ))}
          </div>

          {/* Top-right Ametyst wordmark with tiny 'client' subtitle underneath */}
          {!(classicEscGui && liveSub === 'pause') && (
            <div className="pointer-events-none absolute top-3.5 right-4 z-20 flex flex-col items-end leading-none">
              <span
                className="text-[13px] font-semibold tracking-tight text-[#f7f5fa]/95"
                style={{ fontFamily: 'var(--font-display)' }}
              >
                Ametyst
              </span>
              <span className="text-[8px] font-mono uppercase tracking-[0.28em] text-[#c4b5fd]/80 mt-0.5">
                client
              </span>
            </div>
          )}

          {/* ─── START SCREEN (REFINED FRAMELESS) ─── */}
          {liveSub === 'title' && (
            <div
              key="live-title"
              className="soft-view-in relative z-10 flex flex-col items-center justify-center w-full h-full"
            >
              {/* Top-left active account chip (clickable -> IAS GUI) */}
              <button
                type="button"
                onClick={() => setLiveSub('ias')}
                className="absolute top-0 left-0 flex items-center gap-2 px-3 py-1 rounded-full bg-white/[0.06] hover:bg-white/[0.12] backdrop-blur-md border border-white/[0.11] text-[11px] font-medium text-[#efeaf8] transition-colors cursor-pointer"
              >
                <span className="w-1.5 h-1.5 rounded-full bg-[#c4b5fd] shadow-[0_0_8px_rgba(196,181,253,0.9)]" />
                {activeIasAccount.name}
              </button>

              <div className="flex flex-col items-center gap-4">
                <div className="relative flex items-center justify-center">
                  <div
                    aria-hidden="true"
                    className="pointer-events-none absolute w-28 h-28 rounded-full blur-2xl opacity-45"
                    style={{
                      background:
                        'radial-gradient(circle, rgba(196,181,253,0.65) 0%, rgba(168,117,245,0.22) 55%, transparent 75%)',
                    }}
                  />
                  <img
                    src={AMETYST_LOGO}
                    alt="Ametyst"
                    className="relative w-[62px] h-[62px] object-contain pixelated drop-shadow-[0_6px_24px_rgba(196,181,253,0.55)]"
                  />
                </div>

                <div className="text-center -mt-1.5">
                  <div
                    className="text-[42px] font-semibold tracking-[-0.032em] text-[#fbfaff] leading-none drop-shadow-[0_8px_28px_rgba(0,0,0,0.45)]"
                    style={{ fontFamily: 'var(--font-display)' }}
                  >
                    Ametyst
                  </div>
                  <div className="text-[10px] font-mono uppercase tracking-[0.4em] text-[#c4b5fd]/85 mt-1.5">
                    client
                  </div>
                </div>

                <div className="flex items-center gap-2.5 mt-1">
                  <button
                    type="button"
                    onClick={() => setLiveSub('pause')}
                    className="btn-amethyst h-10 w-[142px] rounded-full text-[13px] font-semibold flex items-center justify-center gap-2 cursor-pointer"
                  >
                    <Play className="w-3.5 h-3.5 fill-current" />
                    Graj
                  </button>
                  <button
                    type="button"
                    className="h-10 w-[142px] rounded-full bg-white/[0.08] hover:bg-white/[0.14] backdrop-blur-md border border-white/[0.14] text-[#f4effa] text-[13px] font-medium flex items-center justify-center gap-2 transition-colors cursor-pointer"
                  >
                    <Globe className="w-3.5 h-3.5 text-[#d8b4fe]" />
                    Serwery
                  </button>
                </div>

                {/* Unified minimal glass dock bar */}
                <div className="mt-1 inline-flex items-center gap-1 p-1 rounded-full bg-[#0e0917]/58 backdrop-blur-md border border-white/[0.1] shadow-[0_10px_26px_rgba(0,0,0,0.28)]">
                  <button
                    type="button"
                    title="Menu Ametyst (Szafa, Zorza, Animacja zabójstwa)"
                    onClick={() => setLiveSub('ametyst')}
                    className="nav-morph h-8 px-2.5 rounded-full bg-[#c4b5fd]/[0.16] hover:bg-[#c4b5fd]/[0.28] flex items-center gap-1.5 text-[11px] font-semibold text-[#f3eaff] transition-colors cursor-pointer"
                  >
                    <Sparkles className="w-3.5 h-3.5 text-[#6ee7b7]" />
                    Ametyst
                  </button>
                  <span aria-hidden="true" className="w-px h-3.5 bg-white/[0.1]" />
                  <button
                    type="button"
                    title="In-Game Account Switcher"
                    onClick={() => setLiveSub('ias')}
                    className="h-8 px-2.5 rounded-full hover:bg-white/[0.09] flex items-center gap-1.5 text-[11px] font-medium text-[#e4ddf2] hover:text-white transition-colors cursor-pointer"
                  >
                    <Users className="w-3.5 h-3.5 text-[#c4b5fd]" />
                    Konta
                  </button>
                  <span aria-hidden="true" className="w-px h-3.5 bg-white/[0.1]" />
                  <button
                    type="button"
                    title="Mod Menu"
                    onClick={() => setLiveSub('modmenu')}
                    className="h-8 px-2.5 rounded-full hover:bg-white/[0.09] flex items-center gap-1.5 text-[11px] font-medium text-[#e4ddf2] hover:text-white transition-colors cursor-pointer"
                  >
                    <LayoutGrid className="w-3.5 h-3.5 text-[#d8b4fe]" />
                    Mody
                  </button>
                  <span aria-hidden="true" className="w-px h-3.5 bg-white/[0.1]" />
                  <button
                    type="button"
                    title="Ustawienia"
                    onClick={() => setLiveSub('modules')}
                    className="w-8 h-8 rounded-full hover:bg-white/[0.09] flex items-center justify-center text-[#ddd6ee] hover:text-white transition-colors cursor-pointer"
                  >
                    <Settings className="w-3.5 h-3.5" />
                  </button>
                  <button
                    type="button"
                    title="Język"
                    className="w-8 h-8 rounded-full hover:bg-white/[0.09] flex items-center justify-center text-[#ddd6ee] hover:text-white transition-colors cursor-pointer"
                  >
                    <Languages className="w-3.5 h-3.5" />
                  </button>
                  <button
                    type="button"
                    title="Wyjdź"
                    className="w-8 h-8 rounded-full bg-rose-400/[0.1] hover:bg-rose-400/[0.22] flex items-center justify-center text-rose-200/85 hover:text-rose-100 transition-colors cursor-pointer"
                  >
                    <Power className="w-3.5 h-3.5" />
                  </button>
                </div>
              </div>

              <div className="pointer-events-none absolute bottom-0 left-0 text-[10px] font-mono text-white/40">
                Ametyst 1.2
              </div>
              <div className="pointer-events-none absolute bottom-0 right-0 text-[10px] font-mono text-[#c4b5fd]/65">
                FPS Boost {fpsBoostEnabled ? 'ON' : 'OFF'}
              </div>
            </div>
          )}

          {/* ─── ULTRA-COMPACT 4-BUTTON ESC SCREEN (AMETYST <-> KLASYCZNE) ─── */}
          {liveSub === 'pause' && (
            <div
              key={classicEscGui ? 'live-pause-classic' : 'live-pause-ametyst'}
              className="soft-view-in relative z-10 flex flex-col items-center justify-center w-full h-full"
            >
              {!classicEscGui ? (
                <div className="flex flex-col items-center gap-2 w-[198px]">
                  <button
                    type="button"
                    onClick={() => setLiveSub('title')}
                    className="btn-amethyst w-full h-9 rounded-full text-[12px] font-semibold flex items-center justify-center gap-2 cursor-pointer"
                  >
                    <Play className="w-3 h-3 fill-current" />
                    Wróć do gry
                  </button>
                  <button
                    type="button"
                    onClick={() => setLiveSub('ametyst')}
                    className="nav-morph w-full h-9 rounded-full bg-[#c4b5fd]/[0.16] hover:bg-[#c4b5fd]/[0.28] backdrop-blur-md border border-[#c4b5fd]/40 text-[#f8f5ff] text-[12px] font-semibold flex items-center justify-center gap-1.5 transition-all cursor-pointer"
                  >
                    <Sparkles className="w-3 h-3 text-[#6ee7b7]" />
                    Ametyst
                  </button>
                  <button
                    type="button"
                    onClick={() => setLiveSub('modules')}
                    className="w-full h-9 rounded-full bg-[#130d1f]/68 hover:bg-[#1f1632]/82 backdrop-blur-md border border-white/[0.13] hover:border-[#c4b5fd]/45 text-[#f4effa] text-[12px] font-medium transition-all cursor-pointer"
                  >
                    Ustawienia
                  </button>
                  <button
                    type="button"
                    onClick={() => setLiveSub('modmenu')}
                    className="w-full h-9 rounded-full bg-[#130d1f]/68 hover:bg-[#1f1632]/82 backdrop-blur-md border border-white/[0.13] hover:border-[#c4b5fd]/45 text-[#f4effa] text-[12px] font-medium transition-all cursor-pointer"
                  >
                    Mod Menu
                  </button>
                  <button
                    type="button"
                    onClick={() => setLiveSub('title')}
                    className="w-full h-9 rounded-full bg-rose-400/[0.12] hover:bg-rose-400/[0.22] backdrop-blur-md border border-rose-300/[0.22] hover:border-rose-200/[0.35] text-rose-100/90 text-[12px] font-medium transition-all cursor-pointer"
                  >
                    Wyjdź
                  </button>
                </div>
              ) : (
                /* Classic Minecraft ESC look */
                <div className="flex flex-col items-center gap-2 w-[212px]">
                  <div className="text-[12px] font-mono text-white/90 drop-shadow-[0_1px_0_#000] mb-1">
                    Menu gry
                  </div>
                  <button
                    type="button"
                    onClick={() => setLiveSub('title')}
                    className="w-full h-8 bg-[#6f6f6f] hover:bg-[#7f8bb0] border-2 border-t-[#b5b5b5] border-l-[#b5b5b5] border-b-[#3b3b3b] border-r-[#3b3b3b] text-white text-[11px] font-mono drop-shadow-[0_1px_0_#222] cursor-pointer"
                  >
                    Wróć do gry
                  </button>
                  <button
                    type="button"
                    onClick={() => setLiveSub('modules')}
                    className="w-full h-8 bg-[#6f6f6f] hover:bg-[#7f8bb0] border-2 border-t-[#b5b5b5] border-l-[#b5b5b5] border-b-[#3b3b3b] border-r-[#3b3b3b] text-white text-[11px] font-mono drop-shadow-[0_1px_0_#222] cursor-pointer"
                  >
                    Ustawienia...
                  </button>
                  <button
                    type="button"
                    onClick={() => setLiveSub('modmenu')}
                    className="w-full h-8 bg-[#6f6f6f] hover:bg-[#7f8bb0] border-2 border-t-[#b5b5b5] border-l-[#b5b5b5] border-b-[#3b3b3b] border-r-[#3b3b3b] text-white text-[11px] font-mono drop-shadow-[0_1px_0_#222] cursor-pointer"
                  >
                    Mod Menu
                  </button>
                  <button
                    type="button"
                    onClick={() => setLiveSub('title')}
                    className="w-full h-8 bg-[#7d5a5e] hover:bg-[#8f666b] border-2 border-t-[#b8979b] border-l-[#b8979b] border-b-[#3d2a2d] border-r-[#3d2a2d] text-white text-[11px] font-mono drop-shadow-[0_1px_0_#222] cursor-pointer"
                  >
                    Wyjdź
                  </button>
                </div>
              )}

              {/* Small bottom-right GUI toggle button — live-synced with Settings */}
              <button
                type="button"
                onClick={handleToggleClassicEsc}
                className={`absolute bottom-0 right-0 px-2.5 py-1 rounded-full text-[10px] font-medium flex items-center gap-1.5 transition-all cursor-pointer ${
                  classicEscGui
                    ? 'bg-[#6f6f6f]/90 hover:bg-[#828282] border border-white/30 text-white'
                    : 'bg-[#0e0918]/72 hover:bg-[#1e1530]/90 backdrop-blur-md border border-white/[0.12] hover:border-[#c4b5fd]/50 text-[#dfd7f0]'
                }`}
              >
                <RefreshCw className="w-2.5 h-2.5" />
                {classicEscGui ? 'GUI Ametyst' : 'Klasyczne GUI'}
              </button>
            </div>
          )}

          {/* ─── AMETYST HUB (AURORA-STYLE 5+4 GRID + WARDROBE) ─── */}
          {liveSub === 'ametyst' && (
            <div
              key="live-ametyst"
              className="soft-view-in relative z-10 w-full h-[calc(100%-36px)] mt-7 rounded-2xl overflow-hidden bg-[#07050c]/60 backdrop-blur-md border border-white/[0.1]"
            >
              <AmetystHubTab
                account={account}
                cosmetics={cosmetics}
                settings={settings}
                profiles={profiles}
                selectedProfile={selectedProfile}
                onChangeCosmetics={onChangeCosmetics}
                onChangeSettings={onChangeSettings}
                onSelectProfile={onSelectProfile}
                onOpenLogin={onOpenLogin}
                onLog={onLog}
                embedded
                onBack={() => setLiveSub('pause')}
                backLabel="ESC"
              />
            </div>
          )}

          {/* ─── DEDICATED MOD MENU GUI ─── */}
          {liveSub === 'modmenu' && (
            <div
              key="live-modmenu"
              className="soft-view-in relative z-10 w-full max-w-[650px] h-[calc(100%-56px)] mt-6 flex flex-col gap-3 rounded-2xl bg-[#0e0917]/74 backdrop-blur-xl border border-white/[0.11] p-4 shadow-[0_20px_50px_rgba(0,0,0,0.45)]"
            >
              {/* Header */}
              <div className="flex items-center justify-between gap-3 shrink-0">
                <div className="flex items-center gap-2.5">
                  <button
                    type="button"
                    onClick={() => setLiveSub('pause')}
                    className="flex items-center gap-1 px-2.5 py-1 rounded-full bg-white/[0.06] hover:bg-white/[0.12] border border-white/[0.1] text-[11px] text-[#e9d5ff] cursor-pointer"
                  >
                    <ArrowLeft className="w-3 h-3" />
                    ESC
                  </button>
                  <div
                    className="text-sm font-semibold text-[#f7f5fa]"
                    style={{ fontFamily: 'var(--font-display)' }}
                  >
                    Mod Menu
                  </div>
                  <span className="text-[10px] font-mono text-[#a89cc0]">
                    {filteredFactoryMods.length} modów
                  </span>
                </div>

                <div className="flex items-center gap-2">
                  <div className="relative">
                    <Search className="w-3 h-3 text-[#827699] absolute left-2.5 top-1/2 -translate-y-1/2 pointer-events-none" />
                    <input
                      type="text"
                      value={modQuery}
                      onChange={(e) => setModQuery(e.target.value)}
                      placeholder="Szukaj..."
                      className="w-32 sm:w-40 pl-7 pr-2.5 py-1 rounded-full bg-white/[0.05] border border-white/[0.1] text-[11px] text-white placeholder:text-[#786b91] focus:outline-none focus:border-[#c4b5fd]/55"
                    />
                  </div>
                  <div className="hidden sm:flex items-center gap-0.5 p-0.5 rounded-full bg-white/[0.04] border border-white/[0.08] text-[10px]">
                    {(
                      [
                        { id: 'all', label: 'Wszystkie' },
                        { id: 'core', label: 'Fabryczne' },
                        { id: 'fps', label: 'FPS' },
                      ] as const
                    ).map((f) => (
                      <button
                        key={f.id}
                        type="button"
                        onClick={() => setModFilter(f.id)}
                        className={`px-2 py-0.5 rounded-full cursor-pointer transition-colors ${
                          modFilter === f.id ? 'bg-[#a875f5]/30 text-white' : 'text-[#9c90b5] hover:text-white'
                        }`}
                      >
                        {f.label}
                      </button>
                    ))}
                  </div>
                </div>
              </div>

              {/* Split list + detail card */}
              <div className="flex-1 min-h-0 grid grid-cols-1 sm:grid-cols-[1.2fr_1fr] gap-3 overflow-hidden">
                <div className="overflow-y-auto pr-1 space-y-1.5 overscroll-contain">
                  {filteredFactoryMods.map((mod) => {
                    const active = selectedMod?.id === mod.id;
                    const modOn = enabledModIds[mod.id] ?? true;
                    return (
                      <div
                        key={mod.id}
                        onClick={() => setSelectedModId(mod.id)}
                        role="button"
                        tabIndex={0}
                        onKeyDown={(e) => e.key === 'Enter' && setSelectedModId(mod.id)}
                        className={`px-3 py-2 rounded-xl border flex items-center justify-between gap-2 transition-all cursor-pointer ${
                          active
                            ? 'bg-[#a875f5]/[0.16] border-[#c4b5fd]/45 text-white'
                            : 'bg-white/[0.025] border-white/[0.06] text-[#dfd7f0] hover:bg-white/[0.05]'
                        }`}
                      >
                        <div className="min-w-0">
                          <div className="text-[12px] font-medium truncate">{mod.name}</div>
                          <div className="text-[10px] font-mono text-[#8e82a6]">
                            v{mod.version} · {mod.author}
                          </div>
                        </div>
                        <button
                          type="button"
                          aria-label={`Przełącz ${mod.name}`}
                          onClick={(e) => {
                            e.stopPropagation();
                            setEnabledModIds((prev) => ({ ...prev, [mod.id]: !modOn }));
                          }}
                          className={`w-7 h-4 rounded-full relative transition-colors shrink-0 cursor-pointer ${
                            modOn
                              ? 'bg-[#a875f5] shadow-[0_0_8px_rgba(168,117,245,0.55)]'
                              : 'bg-white/[0.12]'
                          }`}
                        >
                          <span
                            className={`absolute top-0.5 w-3 h-3 rounded-full bg-white transition-all duration-200 ${
                              modOn ? 'left-3.5' : 'left-0.5'
                            }`}
                          />
                        </button>
                      </div>
                    );
                  })}
                </div>

                {selectedMod && (
                  <div className="hidden sm:flex flex-col justify-between rounded-xl bg-white/[0.03] border border-white/[0.07] p-4">
                    <div className="space-y-2.5">
                      <div>
                        <div className="text-sm font-semibold text-white">{selectedMod.name}</div>
                        <div className="text-[10px] font-mono text-[#c4b5fd] mt-0.5">
                          v{selectedMod.version} · {selectedMod.author}
                        </div>
                      </div>
                      <p className="text-[11px] text-[#bdb1d4] leading-relaxed">
                        {selectedMod.description}
                      </p>
                    </div>

                    <div className="flex flex-col gap-2 pt-3 border-t border-white/[0.07]">
                      {selectedMod.id === 'ias' && (
                        <button
                          type="button"
                          onClick={() => setLiveSub('ias')}
                          className="btn-amethyst h-8 rounded-lg text-[11px] font-semibold flex items-center justify-center gap-1.5 cursor-pointer"
                        >
                          <Users className="w-3 h-3" />
                          Otwórz GUI kont (IAS)
                        </button>
                      )}
                      {selectedMod.id === 'ametyst' && (
                        <button
                          type="button"
                          onClick={() => setLiveSub('modules')}
                          className="btn-amethyst h-8 rounded-lg text-[11px] font-semibold flex items-center justify-center gap-1.5 cursor-pointer"
                        >
                          <LayoutGrid className="w-3 h-3" />
                          Konfiguruj moduły HUD
                        </button>
                      )}
                      <div className="flex items-center justify-between text-[10px] font-mono text-[#8e82a6]">
                        <span>Status</span>
                        <span className={enabledModIds[selectedMod.id] ? 'text-[#d8b4fe]' : 'text-[#6c6082]'}>
                          {enabledModIds[selectedMod.id] ? 'AKTYWNY' : 'WYŁĄCZONY'}
                        </span>
                      </div>
                    </div>
                  </div>
                )}
              </div>
            </div>
          )}

          {/* ─── DEDICATED IN-GAME ACCOUNT SWITCHER (IAS) GUI ─── */}
          {liveSub === 'ias' && (
            <div
              key="live-ias"
              className="soft-view-in relative z-10 w-full max-w-[420px] mt-6 rounded-2xl bg-[#0e0917]/78 backdrop-blur-xl border border-white/[0.12] p-5 flex flex-col gap-4 shadow-[0_20px_50px_rgba(0,0,0,0.48)]"
            >
              <div className="flex items-center justify-between gap-2">
                <div className="flex items-center gap-2.5">
                  <button
                    type="button"
                    onClick={() => setLiveSub('pause')}
                    className="flex items-center gap-1 px-2.5 py-1 rounded-full bg-white/[0.06] hover:bg-white/[0.12] border border-white/[0.1] text-[11px] text-[#e9d5ff] cursor-pointer"
                  >
                    <ArrowLeft className="w-3 h-3" />
                    ESC
                  </button>
                  <div
                    className="text-sm font-semibold text-[#f7f5fa]"
                    style={{ fontFamily: 'var(--font-display)' }}
                  >
                    Konta (IAS)
                  </div>
                </div>
                <span className="text-[10px] font-mono text-[#c4b5fd]">
                  Aktywne: {activeIasAccount.name}
                </span>
              </div>

              <div className="space-y-1.5 max-h-[180px] overflow-y-auto pr-0.5">
                {iasAccounts.map((acc) => {
                  const isActive = acc.id === activeIasAccount.id;
                  return (
                    <button
                      key={acc.id}
                      type="button"
                      onClick={() => setActiveIasId(acc.id)}
                      className={`w-full px-3 py-2.5 rounded-xl border flex items-center justify-between gap-3 transition-all cursor-pointer text-left ${
                        isActive
                          ? 'bg-[#a875f5]/[0.18] border-[#c4b5fd]/50 text-white'
                          : 'bg-white/[0.03] border-white/[0.07] text-[#dcd3ec] hover:bg-white/[0.06]'
                      }`}
                    >
                      <div className="flex items-center gap-2.5 min-w-0">
                        <span
                          className={`w-7 h-7 rounded-lg flex items-center justify-center text-[11px] font-bold shrink-0 ${
                            isActive ? 'bg-[#c4b5fd] text-[#140d22]' : 'bg-white/[0.08] text-[#dfd7f0]'
                          }`}
                        >
                          {acc.name.slice(0, 1).toUpperCase()}
                        </span>
                        <div className="min-w-0">
                          <div className="text-xs font-medium truncate">{acc.name}</div>
                          <div className="text-[10px] font-mono text-[#8e82a6]">{acc.kind}</div>
                        </div>
                      </div>
                      {isActive && <Check className="w-3.5 h-3.5 text-[#d8b4fe] shrink-0" />}
                    </button>
                  );
                })}
              </div>

              <form onSubmit={handleAddIasAccount} className="flex items-center gap-2 pt-2 border-t border-white/[0.07]">
                <input
                  type="text"
                  value={newIasName}
                  onChange={(e) => setNewIasName(e.target.value)}
                  placeholder="Dodaj nick (podgląd GUI)..."
                  maxLength={16}
                  className="flex-1 h-9 px-3 rounded-xl bg-white/[0.04] border border-white/[0.1] text-xs text-white placeholder:text-[#786b91] focus:outline-none focus:border-[#c4b5fd]/55"
                />
                <button
                  type="submit"
                  className="btn-amethyst h-9 px-3.5 rounded-xl text-xs font-semibold flex items-center gap-1 cursor-pointer shrink-0"
                >
                  <Plus className="w-3.5 h-3.5" />
                  Dodaj
                </button>
              </form>
            </div>
          )}

          {/* ─── 12 HUD MODULES (RIGHT SHIFT) ─── */}
          {liveSub === 'modules' && (
            <div
              key="live-modules"
              className="soft-view-in relative z-10 w-full max-w-[560px] mt-4 flex flex-col items-center gap-4"
            >
              <div className="flex items-center gap-3">
                <button
                  type="button"
                  onClick={() => setLiveSub('pause')}
                  className="flex items-center gap-1 px-2.5 py-1 rounded-full bg-white/[0.06] hover:bg-white/[0.12] backdrop-blur-md border border-white/[0.1] text-[11px] text-[#e9d5ff] transition-colors cursor-pointer"
                >
                  <ArrowLeft className="w-3 h-3" />
                  ESC
                </button>
                <div
                  className="text-base font-semibold tracking-tight text-[#f8f5ff]"
                  style={{ fontFamily: 'var(--font-display)' }}
                >
                  Moduły HUD
                </div>
              </div>

              <div className="w-full grid grid-cols-3 sm:grid-cols-4 gap-2.5">
                {MODULE_META.map((m) => {
                  const on = modules[m.key];
                  const Icon = m.icon;
                  return (
                    <button
                      key={m.key}
                      type="button"
                      onClick={() => toggleModule(m.key)}
                      className={`group flex flex-col justify-between gap-3 p-3 rounded-xl backdrop-blur-md border text-left transition-all duration-200 cursor-pointer ${
                        on
                          ? 'bg-[#1a1129]/72 border-[#c4b5fd]/45 text-white shadow-[0_8px_22px_rgba(12,6,24,0.45),inset_0_1px_0_rgba(255,255,255,0.1)]'
                          : 'bg-[#0b0714]/55 border-white/[0.08] text-[#8d82a3] hover:border-white/[0.16]'
                      }`}
                    >
                      <div className="w-full flex items-center justify-between gap-2">
                        <Icon
                          className={`w-4 h-4 transition-colors ${
                            on ? 'text-[#d8b4fe]' : 'text-[#6c6082]'
                          }`}
                        />
                        <span
                          className={`w-7 h-4 rounded-full relative transition-colors shrink-0 ${
                            on
                              ? 'bg-[#a875f5] shadow-[0_0_10px_rgba(168,117,245,0.65)]'
                              : 'bg-white/[0.12]'
                          }`}
                        >
                          <span
                            className={`absolute top-0.5 w-3 h-3 rounded-full bg-white transition-all duration-200 ${
                              on ? 'left-3.5' : 'left-0.5'
                            }`}
                          />
                        </span>
                      </div>
                      <span className="text-[12px] font-medium tracking-tight leading-none">
                        {m.label}
                      </span>
                    </button>
                  );
                })}
              </div>
            </div>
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
            className={`group relative rounded-xl overflow-hidden border aspect-[16/9] transition-all duration-200 cursor-pointer text-left ${
              view === img.id
                ? 'border-[#c59bf0]/75 ring-1 ring-[#c59bf0]/35'
                : 'border-[#d8b4fe]/[0.1] opacity-80 hover:opacity-100 hover:border-[#d8b4fe]/30'
            }`}
          >
            <img src={img.src} alt={img.label} className="w-full h-full object-cover" />
            <div className="absolute inset-x-0 bottom-0 bg-gradient-to-t from-[#09070e]/92 via-[#09070e]/45 to-transparent px-3 py-2">
              <div className="text-xs font-semibold text-[#f8f5ff] leading-tight">{img.label}</div>
              <div className="text-[10px] text-[#d8b4fe]/90">{img.subtitle}</div>
            </div>
          </button>
        ))}
      </div>

      {/* Factory Built-in Mods Strip (click to preview dedicated GUIs) */}
      <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5">
        <button
          type="button"
          onClick={() => openLiveSub('ias')}
          className="obsidian-sub rounded-xl px-4 py-3 flex items-center justify-between gap-3 text-left hover:border-[#c4b5fd]/40 transition-colors cursor-pointer"
        >
          <div className="flex items-center gap-3 min-w-0">
            <Users className="w-4 h-4 text-[#c4b5fd] shrink-0" />
            <div className="min-w-0">
              <div className="text-xs font-semibold text-[#f3effa] truncate">
                In-Game Account Switcher
              </div>
              <div className="text-[11px] text-[#9c90b5] truncate">
                Wbudowany fabrycznie · osobne GUI kont
              </div>
            </div>
          </div>
          <span className="text-[11px] font-medium text-[#d8b4fe] shrink-0">Otwórz →</span>
        </button>

        <button
          type="button"
          onClick={() => openLiveSub('modmenu')}
          className="obsidian-sub rounded-xl px-4 py-3 flex items-center justify-between gap-3 text-left hover:border-[#c4b5fd]/40 transition-colors cursor-pointer"
        >
          <div className="flex items-center gap-3 min-w-0">
            <LayoutGrid className="w-4 h-4 text-[#c4b5fd] shrink-0" />
            <div className="min-w-0">
              <div className="text-xs font-semibold text-[#f3effa] truncate">
                Mod Menu
              </div>
              <div className="text-[11px] text-[#9c90b5] truncate">
                Wbudowany fabrycznie · osobne GUI modów
              </div>
            </div>
          </div>
          <span className="text-[11px] font-medium text-[#d8b4fe] shrink-0">Otwórz →</span>
        </button>
      </div>

      {/* Live-Synced Settings Controls & Download Row */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-2.5">
        <label className="flex items-center justify-between gap-3 obsidian-sub rounded-xl px-4 py-3 cursor-pointer">
          <div>
            <div className="text-xs font-semibold text-[#f3effa]">Klasyczne menu ESC</div>
            <div className="text-[11px] text-[#9c90b5]">Synchronizuje się na żywo z prawym dolnym rogiem ESC</div>
          </div>
          <input
            type="checkbox"
            checked={classicEscGui}
            onChange={(e) => onToggleClassicEscGui(e.target.checked)}
            className="w-4 h-4 accent-[#b68aff] cursor-pointer shrink-0"
          />
        </label>

        <label className="flex items-center justify-between gap-3 obsidian-sub rounded-xl px-4 py-3 cursor-pointer">
          <div>
            <div className="text-xs font-semibold text-[#f3effa]">Optymalizacja FPS Boost (G1GC)</div>
            <div className="text-[11px] text-[#9c90b5]">Sodium, Lithium, FerriteCore, EntityCulling + flagi JVM</div>
          </div>
          <input
            type="checkbox"
            checked={fpsBoostEnabled}
            onChange={(e) => onToggleFpsBoost(e.target.checked)}
            className="w-4 h-4 accent-[#b68aff] cursor-pointer shrink-0"
          />
        </label>

        <label className="flex items-center justify-between gap-3 obsidian-sub rounded-xl px-4 py-3 cursor-pointer">
          <div>
            <div className="text-xs font-semibold text-[#f3effa]">Menu główne Ametyst</div>
            <div className="text-[11px] text-[#9c90b5]">Bezramkowy ekran startowy w grze</div>
          </div>
          <input
            type="checkbox"
            checked={modules.customTitleScreen}
            onChange={() => toggleModule('customTitleScreen')}
            className="w-4 h-4 accent-[#b68aff] cursor-pointer shrink-0"
          />
        </label>

        <label className="flex items-center justify-between gap-3 obsidian-sub rounded-xl px-4 py-3 cursor-pointer">
          <div>
            <div className="text-xs font-semibold text-[#f3effa]">Auto-sync z aplikacją desktop</div>
            <div className="text-[11px] text-[#9c90b5]">Ładuje zbudowany <span className="font-mono">.jar</span></div>
          </div>
          <input
            type="checkbox"
            checked={enabled}
            onChange={(e) => onToggle(e.target.checked)}
            className="w-4 h-4 accent-[#b68aff] cursor-pointer shrink-0"
          />
        </label>
      </div>

      {/* Download Bar */}
      <div className="flex flex-wrap sm:flex-nowrap items-center justify-between gap-3 rounded-xl bg-[#a875f5]/[0.07] border border-[#c59bf0]/22 px-4 py-3">
        <div className="flex items-start gap-2 text-[11px] text-[#ede5fa]/90 leading-snug">
          <ShieldCheck className="w-4 h-4 text-[#c59bf0] shrink-0 mt-0.5" />
          <span>
            EQ i kontenery 100% domyślne. Paczka ma <span className="font-mono text-[#d8b4fe]">BUILD.bat</span> do zbudowania <span className="font-mono text-[#d8b4fe]">.jar</span>.
          </span>
        </div>
        <button
          type="button"
          onClick={handleDownloadMod}
          className="btn-amethyst flex items-center justify-center gap-2 px-4 py-2.5 rounded-xl text-xs font-semibold cursor-pointer whitespace-nowrap shrink-0"
        >
          {downloadedKb !== null ? (
            <Check className="w-3.5 h-3.5" />
          ) : (
            <Download className="w-3.5 h-3.5" />
          )}
          {downloadedKb !== null ? `Pobrano (${downloadedKb} KB)` : 'Pobierz mod Fabric (.zip)'}
        </button>
      </div>

      {/* Fullscreen Lightbox Modal */}
      {lightboxIdx !== null &&
        createPortal(
          <div
            role="dialog"
            aria-modal="true"
            aria-label="Powiększony podgląd klienta"
            onClick={() => setLightboxIdx(null)}
            className="fixed inset-0 z-[130] bg-[#05030a]/88 backdrop-blur-md flex items-center justify-center p-4 md:p-8"
          >
            <div
              onClick={(e) => e.stopPropagation()}
              className="relative w-full max-w-6xl rounded-2xl overflow-hidden border border-[#c59bf0]/35 bg-[#09070e] shadow-2xl"
            >
              <button
                type="button"
                aria-label="Zamknij podgląd"
                onClick={() => setLightboxIdx(null)}
                className="absolute top-3 right-3 z-10 w-9 h-9 rounded-lg bg-[#0c0814]/80 border border-[#d8b4fe]/15 hover:border-[#c59bf0]/60 flex items-center justify-center text-white cursor-pointer"
              >
                <X className="w-4 h-4" />
              </button>

              <button
                type="button"
                aria-label="Poprzednie zdjęcie"
                onClick={() =>
                  setLightboxIdx((lightboxIdx - 1 + PREVIEW_IMAGES.length) % PREVIEW_IMAGES.length)
                }
                className="absolute left-3 top-1/2 -translate-y-1/2 z-10 w-10 h-10 rounded-lg bg-[#0c0814]/80 border border-[#d8b4fe]/15 hover:border-[#c59bf0]/60 flex items-center justify-center text-white cursor-pointer"
              >
                <ChevronLeft className="w-5 h-5" />
              </button>

              <button
                type="button"
                aria-label="Następne zdjęcie"
                onClick={() => setLightboxIdx((lightboxIdx + 1) % PREVIEW_IMAGES.length)}
                className="absolute right-3 top-1/2 -translate-y-1/2 z-10 w-10 h-10 rounded-lg bg-[#0c0814]/80 border border-[#d8b4fe]/15 hover:border-[#c59bf0]/60 flex items-center justify-center text-white cursor-pointer"
              >
                <ChevronRight className="w-5 h-5" />
              </button>

              <img
                src={PREVIEW_IMAGES[lightboxIdx].src}
                alt={PREVIEW_IMAGES[lightboxIdx].caption}
                className="w-full h-auto max-h-[82vh] object-contain bg-[#09070e]"
              />

              <div className="px-5 py-3 border-t border-[#d8b4fe]/[0.09] flex items-center justify-between gap-3 text-xs text-[#d1c5e6]">
                <span>
                  <strong className="text-white">{PREVIEW_IMAGES[lightboxIdx].label}:</strong>{' '}
                  {PREVIEW_IMAGES[lightboxIdx].caption}
                </span>
                <span className="font-mono text-[#7d7196] shrink-0">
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
