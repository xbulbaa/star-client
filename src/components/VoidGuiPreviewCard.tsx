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
  Clock,
  Search,
  Sparkles,
  Users,
  Plus,
  RefreshCw,
  Folder,
  List,
  Shirt,
  Trash2,
  EyeOff,
  RotateCcw,
  GripHorizontal,
} from 'lucide-react';
import voidClientTitlePreview from '../assets/images/ametyst_mc_title_preview_v2_1798660905272.jpg';
import voidClientEscPreview from '../assets/images/ametyst_mc_esc_preview_v3_1798661621884.jpg';
import voidClientHudPreview from '../assets/images/ametyst_mc_hud_preview_v2_1798660477532.jpg';
import mineShadersBg from '../assets/images/minecraft_amethyst_mine_shaders_1798660109571.jpg';
import { AmetystHubTab } from './AmetystHubTab';
import { VoidServersPreview } from './VoidServersPreview';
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
type LiveSubView = 'title' | 'servers' | 'pause' | 'ametyst' | 'modules' | 'modmenu' | 'ias';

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

const LS_HUD_MODULES = 'ametyst_hud_modules_v2';
const LS_EXTRA_MODULES = 'ametyst_extra_modules_v2';
const LS_HUD_LAYOUT = 'ametyst_hud_layout_v2';
const LS_IAS_ACCOUNTS = 'ametyst_ias_accounts_v1';

const DEFAULT_EXTRA_MODULE_STATE: Record<string, boolean> = {
  cooldowns: true,
  target_hud: true,
  playtime: true,
  scoreboard: true,
  armor_pct: true,
};

interface ExtraChipMeta {
  id: string;
  label: string;
  sample: string;
  source: 'base' | 'extra';
  baseKey?: keyof Omit<VoidHudModuleConfig, 'customTitleScreen'>;
}

const EXTRA_CHIP_DEFS: ExtraChipMeta[] = [
  { id: 'keystrokes', label: 'Keys', sample: 'WASD', source: 'base', baseKey: 'showKeystrokes' },
  { id: 'ping', label: 'Ping', sample: '24 ms', source: 'base', baseKey: 'showPing' },
  { id: 'clock', label: 'Clock', sample: '21:37', source: 'base', baseKey: 'showClock' },
  { id: 'cps', label: 'CPS', sample: '12 | 9', source: 'base', baseKey: 'showCps' },
  { id: 'sprint', label: 'Sprint', sample: 'ON', source: 'base', baseKey: 'showSprint' },
  { id: 'biome', label: 'Biome', sample: 'Geode', source: 'base', baseKey: 'showBiome' },
  { id: 'zoom', label: 'Zoom', sample: '3× [C]', source: 'base', baseKey: 'showZoom' },
  { id: 'direction', label: 'Compass', sample: 'N · 0°', source: 'extra' },
  { id: 'bps', label: 'BPS', sample: '5.6 b/s', source: 'extra' },
  { id: 'combo', label: 'Combo', sample: '4', source: 'extra' },
  { id: 'reach', label: 'Reach', sample: '2.94m', source: 'extra' },
  { id: 'memory', label: 'RAM', sample: '42%', source: 'extra' },
  { id: 'min_fps', label: 'Min FPS', sample: '118', source: 'extra' },
  { id: 'saturation', label: 'Sat', sample: '14.0', source: 'extra' },
  { id: 'nether_coords', label: 'Nether', sample: '2 -60 -4', source: 'extra' },
  { id: 'day_counter', label: 'Day', sample: '12', source: 'extra' },
  { id: 'entities', label: 'Entities', sample: '34/180', source: 'extra' },
  { id: 'server_ip', label: 'Server', sample: 'ametyst.gg', source: 'extra' },
  { id: 'held_item', label: 'Item', sample: 'Sword', source: 'extra' },
  { id: 'tnt_timer', label: 'TNT', sample: '3.4s', source: 'extra' },
  { id: 'stopwatch', label: 'Timer', sample: '01:24', source: 'extra' },
  { id: 'pack_display', label: 'Pack', sample: 'PvP 16x', source: 'extra' },
  { id: 'ping_graph', label: 'Graph', sample: '▂▃▅▂', source: 'extra' },
];

const DEFAULT_HUD_POSITIONS: Record<string, { x: number; y: number }> = {
  fps: { x: 2.5, y: 15.5 },
  xyz: { x: 2.5, y: 24.5 },
  cooldowns: { x: 77, y: 16.5 },
  potions: { x: 2.5, y: 35.5 },
  target: { x: 40.5, y: 21.5 },
  scoreboard: { x: 77.5, y: 42 },
  played: { x: 3.5, y: 84 },
  hotbar: { x: 31, y: 74 },
};

function readStoredJson<T>(key: string, fallback: T): T {
  try {
    const raw = window.localStorage.getItem(key);
    if (!raw) return fallback;
    return JSON.parse(raw) as T;
  } catch {
    return fallback;
  }
}

function getExtraDefaultPos(idx: number): { x: number; y: number } {
  const slots = [
    { x: 2.5, y: 63 },
    { x: 21, y: 63 },
    { x: 64, y: 67 },
    { x: 81, y: 67 },
    { x: 2.5, y: 72 },
    { x: 21, y: 72 },
    { x: 64, y: 76 },
    { x: 81, y: 76 },
  ];
  return slots[idx % slots.length];
}

function panelBg(hexRgb: string, opacity: number, minAlpha = 0): string {
  const a = Math.max(minAlpha, Math.min(1, opacity));
  return `rgba(${hexRgb}, ${a.toFixed(2)})`;
}

function hudSurfaceStyle(
  hexRgb: string,
  opacity: number,
  selected: boolean,
  borderRgb = '255, 255, 255',
  borderFactor = 0.16,
): React.CSSProperties {
  const a = Math.max(0, Math.min(1, opacity));
  const blur = a > 0.03 ? Math.round(a * 12) : 0;
  return {
    backgroundColor: `rgba(${hexRgb}, ${a.toFixed(2)})`,
    backdropFilter: blur > 0 ? `blur(${blur}px)` : 'none',
    WebkitBackdropFilter: blur > 0 ? `blur(${blur}px)` : 'none',
    borderColor: selected ? '#c4b5fd' : `rgba(${borderRgb}, ${(a * borderFactor).toFixed(2)})`,
    boxShadow: a > 0.08 ? `0 8px 22px rgba(0, 0, 0, ${(a * 0.36).toFixed(2)})` : 'none',
  };
}

function sliderPctStyle(value: number, min: number, max: number): React.CSSProperties {
  const pct = Math.max(0, Math.min(100, ((value - min) / Math.max(1, max - min)) * 100));
  return { '--pct': `${pct}%` } as React.CSSProperties;
}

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
  const [ametystInitialSection, setAmetystInitialSection] = useState<'home' | 'pvp' | 'hud' | 'visuals' | 'wardrobe'>('hud');
  const [modules, setModules] = useState<VoidHudModuleConfig>(() => {
    const stored = readStoredJson<Partial<VoidHudModuleConfig>>(LS_HUD_MODULES, {});
    return { ...DEFAULT_VOID_HUD_MODULES, ...stored };
  });
  const [extraModules, setExtraModules] = useState<Record<string, boolean>>(() => {
    const stored = readStoredJson<Record<string, boolean>>(LS_EXTRA_MODULES, {});
    return { ...DEFAULT_EXTRA_MODULE_STATE, ...stored };
  });
  const [downloadedKb, setDownloadedKb] = useState<number | null>(null);
  const [lightboxIdx, setLightboxIdx] = useState<number | null>(null);

  // Draggable Right-Shift HUD widget positions, opacities & scales (persisted in localStorage)
  const storedLayout = useMemo(
    () =>
      readStoredJson<{
        positions?: Record<string, { x: number; y: number }>;
        opacities?: Record<string, number>;
        scales?: Record<string, number>;
        guiOpacity?: number;
        inspectorPos?: { x: number; y: number } | null;
      }>(LS_HUD_LAYOUT, {}),
    [],
  );
  const [hudPositions, setHudPositions] = useState<Record<string, { x: number; y: number }>>(() => ({
    ...DEFAULT_HUD_POSITIONS,
    ...(storedLayout.positions ?? {}),
  }));
  const [hudOpacities, setHudOpacities] = useState<Record<string, number>>(() => storedLayout.opacities ?? {});
  const [hudScales, setHudScales] = useState<Record<string, number>>(() => storedLayout.scales ?? {});
  const [inspectorPos, setInspectorPos] = useState<{ x: number; y: number } | null>(() => {
    const p = storedLayout.inspectorPos;
    return p && typeof p.x === 'number' && typeof p.y === 'number' ? p : null;
  });
  const [guiOpacity, setGuiOpacity] = useState<number>(() =>
    typeof storedLayout.guiOpacity === 'number'
      ? Math.max(0.15, Math.min(1, storedLayout.guiOpacity))
      : 0.78,
  );
  const [selectedHudId, setSelectedHudId] = useState<string | null>(null);
  const [previewTargetHp, setPreviewTargetHp] = useState<number>(20.0);
  const [targetHitFlash, setTargetHitFlash] = useState<boolean>(false);
  const [draggingHud, setDraggingHud] = useState<{
    id: string;
    startX: number;
    startY: number;
    origX: number;
    origY: number;
    stageW: number;
    stageH: number;
    maxX?: number;
    maxY?: number;
  } | null>(null);

  // Dedicated Mod Menu interactive state
  const [modQuery, setModQuery] = useState('');
  const [modFilter, setModFilter] = useState<'all' | 'core' | 'fps'>('all');
  const [selectedModId, setSelectedModId] = useState<string>('ias');
  const [enabledModIds, setEnabledModIds] = useState<Record<string, boolean>>(() =>
    Object.fromEntries(FACTORY_MODS.map((m) => [m.id, true])),
  );

  // Dedicated In-Game Account Switcher interactive state (persisted in localStorage)
  const storedIas = useMemo(
    () =>
      readStoredJson<{
        accounts?: Array<{ id: string; name: string; kind: 'Microsoft' | 'Offline' }>;
        activeId?: string;
      }>(LS_IAS_ACCOUNTS, {}),
    [],
  );
  const [iasAccounts, setIasAccounts] = useState<Array<{ id: string; name: string; kind: 'Microsoft' | 'Offline' }>>(() => {
    if (Array.isArray(storedIas.accounts) && storedIas.accounts.length > 0) {
      return storedIas.accounts;
    }
    return [
      { id: 'acc-1', name: account?.name || 'Gracz', kind: account ? 'Microsoft' : 'Offline' },
      { id: 'acc-2', name: 'AltPvP', kind: 'Offline' },
    ];
  });
  const [activeIasId, setActiveIasId] = useState<string>(() => storedIas.activeId || 'acc-1');
  const [newIasName, setNewIasName] = useState('');
  const [iasError, setIasError] = useState<string | null>(null);

  useEffect(() => {
    try {
      window.localStorage.setItem(LS_HUD_MODULES, JSON.stringify(modules));
    } catch {
      /* ignore quota errors */
    }
  }, [modules]);

  useEffect(() => {
    try {
      window.localStorage.setItem(LS_EXTRA_MODULES, JSON.stringify(extraModules));
    } catch {
      /* ignore quota errors */
    }
  }, [extraModules]);

  useEffect(() => {
    try {
      window.localStorage.setItem(
        LS_HUD_LAYOUT,
        JSON.stringify({
          positions: hudPositions,
          opacities: hudOpacities,
          scales: hudScales,
          guiOpacity,
          inspectorPos,
        }),
      );
    } catch {
      /* ignore quota errors */
    }
  }, [hudPositions, hudOpacities, hudScales, guiOpacity, inspectorPos]);

  useEffect(() => {
    try {
      window.localStorage.setItem(
        LS_IAS_ACCOUNTS,
        JSON.stringify({ accounts: iasAccounts, activeId: activeIasId }),
      );
    } catch {
      /* ignore quota errors */
    }
  }, [iasAccounts, activeIasId]);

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

  const toggleExtraModule = (id: string) => {
    setExtraModules((prev) => ({ ...prev, [id]: !prev[id] }));
  };

  const hideHudWidget = (id: string) => {
    if (id === 'fps') {
      toggleModule('showFps');
    } else if (id === 'xyz') {
      toggleModule('showCoords');
    } else if (id === 'potions') {
      toggleModule('showPotions');
    } else if (id === 'cooldowns') {
      setExtraModules((prev) => ({ ...prev, cooldowns: false }));
    } else if (id === 'target') {
      setExtraModules((prev) => ({ ...prev, target_hud: false }));
    } else if (id === 'scoreboard') {
      setExtraModules((prev) => ({ ...prev, scoreboard: false }));
    } else if (id === 'played') {
      setExtraModules((prev) => ({ ...prev, playtime: false }));
    } else if (id === 'hotbar') {
      setExtraModules((prev) => ({ ...prev, armor_pct: false }));
      setModules((prev) => ({ ...prev, showArmor: false }));
    } else {
      const def = EXTRA_CHIP_DEFS.find((c) => c.id === id);
      if (def?.source === 'base' && def.baseKey) {
        setModules((prev) => ({ ...prev, [def.baseKey!]: false }));
      } else {
        setExtraModules((prev) => ({ ...prev, [id]: false }));
      }
    }
    setSelectedHudId(null);
  };

  const getWidgetPos = (id: string, fallbackIdx = 0) =>
    hudPositions[id] ?? DEFAULT_HUD_POSITIONS[id] ?? getExtraDefaultPos(fallbackIdx);

  const getWidgetOpacity = (id: string) =>
    typeof hudOpacities[id] === 'number' ? hudOpacities[id] : 0.78;

  const getWidgetScale = (id: string) =>
    typeof hudScales[id] === 'number' ? hudScales[id] : 1;

  const openLiveSub = (sub: LiveSubView) => {
    setView('live');
    setLiveSub(sub);
  };

  const openAmetystSection = (sec: 'home' | 'pvp' | 'hud' | 'visuals' | 'wardrobe') => {
    setAmetystInitialSection(sec);
    setView('live');
    setLiveSub('ametyst');
  };

  const startHudDrag = (id: string, e: React.PointerEvent<HTMLDivElement>) => {
    e.preventDefault();
    e.stopPropagation();
    setSelectedHudId(id);
    const stage = (e.currentTarget.closest('[data-hud-stage="true"]') as HTMLElement | null);
    if (!stage) return;
    const rect = stage.getBoundingClientRect();
    const pos = getWidgetPos(id);
    (e.currentTarget as HTMLElement).setPointerCapture(e.pointerId);
    setDraggingHud({
      id,
      startX: e.clientX,
      startY: e.clientY,
      origX: pos.x,
      origY: pos.y,
      stageW: Math.max(1, rect.width),
      stageH: Math.max(1, rect.height),
    });
  };

  const startInspectorDrag = (e: React.PointerEvent<HTMLDivElement>) => {
    if (e.button !== 0) return;
    e.preventDefault();
    e.stopPropagation();
    const panel = e.currentTarget.closest('[data-hud-inspector="true"]') as HTMLElement | null;
    const stage = e.currentTarget.closest('[data-hud-stage="true"]') as HTMLElement | null;
    if (!panel || !stage) return;
    const stageRect = stage.getBoundingClientRect();
    const panelRect = panel.getBoundingClientRect();
    const stageW = Math.max(1, stageRect.width);
    const stageH = Math.max(1, stageRect.height);
    const curXPct = ((panelRect.left - stageRect.left) / stageW) * 100;
    const curYPct = ((panelRect.top - stageRect.top) / stageH) * 100;
    const maxX = Math.max(1, 99 - (panelRect.width / stageW) * 100);
    const maxY = Math.max(10, 99 - (panelRect.height / stageH) * 100);
    (e.currentTarget as HTMLElement).setPointerCapture(e.pointerId);
    setDraggingHud({
      id: '__inspector__',
      startX: e.clientX,
      startY: e.clientY,
      origX: curXPct,
      origY: curYPct,
      stageW,
      stageH,
      maxX,
      maxY,
    });
  };

  const moveHudDrag = (e: React.PointerEvent<HTMLDivElement>) => {
    if (!draggingHud) return;
    const dxPct = ((e.clientX - draggingHud.startX) / draggingHud.stageW) * 100;
    const dyPct = ((e.clientY - draggingHud.startY) / draggingHud.stageH) * 100;
    if (draggingHud.id === '__inspector__') {
      const nx = Math.max(1, Math.min(draggingHud.maxX ?? 68, draggingHud.origX + dxPct));
      const ny = Math.max(10, Math.min(draggingHud.maxY ?? 86, draggingHud.origY + dyPct));
      setInspectorPos({ x: nx, y: ny });
      return;
    }
    const nx = Math.max(1, Math.min(86, draggingHud.origX + dxPct));
    const ny = Math.max(11, Math.min(90, draggingHud.origY + dyPct));
    setHudPositions((prev) => ({ ...prev, [draggingHud.id]: { x: nx, y: ny } }));
  };

  const endHudDrag = () => {
    setDraggingHud(null);
  };

  const resetAllHudLayout = () => {
    setHudPositions(DEFAULT_HUD_POSITIONS);
    setHudOpacities({});
    setHudScales({});
    setInspectorPos(null);
    setGuiOpacity(0.78);
    setSelectedHudId(null);
    onLog('INFO', 'Ametyst', 'Przywrócono domyślny układ, skalę i przezroczystość HUD.');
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
    const clean = newIasName.trim();
    if (!/^[a-zA-Z0-9_]{3,16}$/.test(clean)) {
      setIasError('Nick musi mieć 3–16 znaków (litery, cyfry lub _).');
      return;
    }
    if (iasAccounts.some((a) => a.name.toLowerCase() === clean.toLowerCase())) {
      setIasError('Takie konto jest już na liście.');
      return;
    }
    const id = `acc-${Date.now()}`;
    setIasAccounts((prev) => [...prev, { id, name: clean, kind: 'Offline' }]);
    setActiveIasId(id);
    setNewIasName('');
    setIasError(null);
    onLog('INFO', 'IAS', `Dodano konto non-premium „${clean}” i ustawiono jako aktywne.`);
  };

  const handleDeleteIasAccount = (id: string) => {
    setIasAccounts((prev) => {
      if (prev.length <= 1) return prev;
      const next = prev.filter((a) => a.id !== id);
      if (activeIasId === id && next[0]) {
        setActiveIasId(next[0].id);
      }
      return next;
    });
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
          <div
            style={hudSurfaceStyle('9, 6, 15', guiOpacity, false, '255, 255, 255', 0.14)}
            className="absolute top-3.5 left-1/2 -translate-x-1/2 z-20 inline-flex rounded-full border p-0.5 max-w-[calc(100%-170px)] overflow-x-auto"
          >
            {(
              [
                { id: 'title', label: 'Start' },
                { id: 'servers', label: 'Serwery' },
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

          {/* Top-right Ametyst wordmark — hidden on Right-Shift HUD editor to avoid overlapping Cooldowns */}
          {!(classicEscGui && liveSub === 'pause') && liveSub !== 'modules' && (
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
                    onClick={() => setLiveSub('servers')}
                    className="h-10 w-[142px] rounded-full bg-[#33274a]/65 hover:bg-[#433362]/75 backdrop-blur-md border border-[#7a5ca6]/85 text-white text-[13px] font-medium flex items-center justify-center gap-2 transition-colors cursor-pointer"
                  >
                    <Globe className="w-3.5 h-3.5 text-white" />
                    Serwery
                  </button>
                </div>

                {/* Unified minimal glass dock bar */}
                <div
                  style={hudSurfaceStyle('14, 9, 23', guiOpacity, false, '255, 255, 255', 0.15)}
                  className="mt-1 inline-flex items-center gap-1 p-1 rounded-full border"
                >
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
                    style={hudSurfaceStyle('19, 13, 31', guiOpacity, false, '255, 255, 255', 0.18)}
                    className="w-full h-9 rounded-full hover:brightness-125 border text-[#f4effa] text-[12px] font-medium transition-all cursor-pointer"
                  >
                    Ustawienia
                  </button>
                  <button
                    type="button"
                    onClick={() => setLiveSub('modmenu')}
                    style={hudSurfaceStyle('19, 13, 31', guiOpacity, false, '255, 255, 255', 0.18)}
                    className="w-full h-9 rounded-full hover:brightness-125 border text-[#f4effa] text-[12px] font-medium transition-all cursor-pointer"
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

          {/* ─── AMETYST HUB (LUNAR MODS + AURORA 5+4 GRID + WARDROBE) ─── */}
          {liveSub === 'ametyst' && (
            <div
              key={`live-ametyst-${ametystInitialSection}`}
              style={{ backgroundColor: panelBg('7, 5, 12', guiOpacity) }}
              className="soft-view-in relative z-10 w-full h-[calc(100%-36px)] mt-7 rounded-2xl overflow-hidden backdrop-blur-md border border-white/[0.1]"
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
                initialSection={ametystInitialSection}
                onBack={() => setLiveSub('modules')}
                backLabel="Prawy Shift"
                hudModulesOverride={modules}
                onToggleHudModule={(k) => toggleModule(k)}
                extraModulesOverride={extraModules}
                onToggleExtraModule={toggleExtraModule}
                onOpenHudEditor={() => setLiveSub('modules')}
                guiOpacity={guiOpacity}
                onChangeGuiOpacity={setGuiOpacity}
              />
            </div>
          )}

          {/* ─── DEDICATED MOD MENU GUI ─── */}
          {liveSub === 'modmenu' && (
            <div
              key="live-modmenu"
              style={{ backgroundColor: panelBg('14, 9, 23', guiOpacity) }}
              className="soft-view-in relative z-10 w-full max-w-[650px] h-[calc(100%-56px)] mt-6 flex flex-col gap-3 rounded-2xl backdrop-blur-xl border border-white/[0.11] p-4 shadow-[0_20px_50px_rgba(0,0,0,0.45)]"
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
              <div className="flex items-center justify-between gap-3 pt-2 border-t border-white/[0.08] shrink-0 text-[10px] text-[#d8cfe8]">
                <span>Przezroczystość tła GUI</span>
                <label className="flex items-center gap-2.5 font-mono text-[#d8b4fe]">
                  <input
                    type="range"
                    min={0}
                    max={100}
                    step={5}
                    value={Math.round(guiOpacity * 100)}
                    style={sliderPctStyle(Math.round(guiOpacity * 100), 0, 100)}
                    onChange={(e) => setGuiOpacity(Number(e.target.value) / 100)}
                    className="ametyst-slider w-28"
                  />
                  <span className="w-8 text-right">{Math.round(guiOpacity * 100)}%</span>
                </label>
              </div>
            </div>
          )}

          {/* ─── DEDICATED IN-GAME ACCOUNT SWITCHER (IAS) GUI — NON-PREMIUM SUPPORT ─── */}
          {liveSub === 'ias' && (
            <div
              key="live-ias"
              style={{ backgroundColor: panelBg('14, 9, 23', guiOpacity) }}
              className="soft-view-in relative z-10 w-full max-w-[440px] mt-6 rounded-2xl backdrop-blur-xl border border-white/[0.12] p-5 flex flex-col gap-3.5 shadow-[0_20px_50px_rgba(0,0,0,0.48)]"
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
                <span className="text-[10px] font-mono text-[#c4b5fd] truncate max-w-[150px]">
                  Aktywne: {activeIasAccount.name}
                </span>
              </div>

              <div className="space-y-1.5 max-h-[168px] overflow-y-auto pr-0.5">
                {iasAccounts.map((acc) => {
                  const isActive = acc.id === activeIasAccount.id;
                  return (
                    <div
                      key={acc.id}
                      className={`w-full px-3 py-2 rounded-xl border flex items-center justify-between gap-2 transition-all ${
                        isActive
                          ? 'bg-[#a875f5]/[0.18] border-[#c4b5fd]/50 text-white'
                          : 'bg-white/[0.03] border-white/[0.07] text-[#dcd3ec] hover:bg-white/[0.06]'
                      }`}
                    >
                      <button
                        type="button"
                        onClick={() => setActiveIasId(acc.id)}
                        className="flex-1 flex items-center gap-2.5 min-w-0 text-left cursor-pointer"
                      >
                        <span
                          className={`w-7 h-7 rounded-lg flex items-center justify-center text-[11px] font-bold shrink-0 ${
                            isActive ? 'bg-[#c4b5fd] text-[#140d22]' : 'bg-white/[0.08] text-[#dfd7f0]'
                          }`}
                        >
                          {acc.name.slice(0, 1).toUpperCase()}
                        </span>
                        <div className="min-w-0">
                          <div className="text-xs font-medium truncate">{acc.name}</div>
                          <div className="text-[10px] font-mono text-[#9c90b5]">
                            {acc.kind === 'Offline' ? 'Non-premium (offline)' : 'Microsoft'}
                          </div>
                        </div>
                      </button>
                      <div className="flex items-center gap-1.5 shrink-0">
                        {isActive && <Check className="w-3.5 h-3.5 text-[#d8b4fe]" />}
                        {acc.kind === 'Offline' && iasAccounts.length > 1 && (
                          <button
                            type="button"
                            title="Usuń konto non-premium"
                            onClick={() => handleDeleteIasAccount(acc.id)}
                            className="w-6 h-6 rounded-lg hover:bg-rose-400/20 flex items-center justify-center text-[#9c90b5] hover:text-rose-200 cursor-pointer"
                          >
                            <Trash2 className="w-3 h-3" />
                          </button>
                        )}
                      </div>
                    </div>
                  );
                })}
              </div>

              <div className="pt-2.5 border-t border-white/[0.07] space-y-2">
                <div className="flex items-center justify-between text-[10px]">
                  <span className="font-semibold text-[#e9d5ff]">Dodaj konto Minecraft non-premium (offline)</span>
                  <span className="font-mono text-[#8e82a6]">3–16 znaków</span>
                </div>
                <form onSubmit={handleAddIasAccount} className="flex items-center gap-2">
                  <input
                    type="text"
                    value={newIasName}
                    onChange={(e) => {
                      setNewIasName(e.target.value);
                      if (iasError) setIasError(null);
                    }}
                    placeholder="Wpisz nick non-premium..."
                    maxLength={16}
                    className="flex-1 h-9 px-3 rounded-xl bg-white/[0.05] border border-white/[0.11] text-xs text-white placeholder:text-[#786b91] focus:outline-none focus:border-[#c4b5fd]/55"
                  />
                  <button
                    type="submit"
                    className="btn-amethyst h-9 px-3.5 rounded-xl text-xs font-semibold flex items-center gap-1 cursor-pointer shrink-0"
                  >
                    <Plus className="w-3.5 h-3.5" />
                    Dodaj
                  </button>
                </form>
                {iasError && (
                  <div className="text-[10px] text-rose-300">{iasError}</div>
                )}
              </div>
              <div className="flex items-center justify-between gap-3 pt-2 border-t border-white/[0.07] text-[10px] text-[#d8cfe8]">
                <span>Przezroczystość tła GUI</span>
                <label className="flex items-center gap-2.5 font-mono text-[#d8b4fe]">
                  <input
                    type="range"
                    min={0}
                    max={100}
                    step={5}
                    value={Math.round(guiOpacity * 100)}
                    style={sliderPctStyle(Math.round(guiOpacity * 100), 0, 100)}
                    onChange={(e) => setGuiOpacity(Number(e.target.value) / 100)}
                    className="ametyst-slider w-28"
                  />
                  <span className="w-8 text-right">{Math.round(guiOpacity * 100)}%</span>
                </label>
              </div>
            </div>
          )}

          {/* ─── CUSTOM MULTIPLAYER / SERVERS GUI ─── */}
          {liveSub === 'servers' && (
            <VoidServersPreview
              guiOpacity={guiOpacity}
              onChangeGuiOpacity={setGuiOpacity}
              onBack={() => setLiveSub('title')}
              onLog={onLog}
            />
          )}

          {/* ─── RIGHT-SHIFT DRAGGABLE & EDITABLE HUD EDITOR ─── */}
          {liveSub === 'modules' && (
            <div
              key="live-modules"
              data-hud-stage="true"
              onClick={() => setSelectedHudId(null)}
              onPointerMove={moveHudDrag}
              onPointerUp={endHudDrag}
              onPointerCancel={endHudDrag}
              className="soft-view-in absolute inset-0 z-10 overflow-hidden select-none"
            >
              {/* Soft ground horizon tint */}
              <div
                aria-hidden="true"
                className="pointer-events-none absolute inset-x-0 bottom-0 h-[30%]"
                style={{
                  background:
                    'linear-gradient(180deg, rgba(44,68,26,0.22) 0%, rgba(28,46,18,0.62) 45%, rgba(16,28,12,0.82) 100%)',
                }}
              />

              {/* Top-center arrange hint pill */}
              <div
                style={hudSurfaceStyle('9, 6, 15', guiOpacity, false, '255, 255, 255', 0.14)}
                className="pointer-events-none absolute top-[46px] left-1/2 -translate-x-1/2 px-3 py-0.5 rounded-full border text-[10px] font-medium text-[#e9e4f5] whitespace-nowrap z-20"
              >
                Przeciągnij element · kliknij, aby zmienić przezroczystość i rozmiar
              </div>

              {/* Draggable: FPS / Ping (separate from XYZ) */}
              {modules.showFps && (
                <div
                  onPointerDown={(e) => startHudDrag('fps', e)}
                  onClick={(e) => e.stopPropagation()}
                  style={{
                    left: `${getWidgetPos('fps').x}%`,
                    top: `${getWidgetPos('fps').y}%`,
                    transform: `scale(${getWidgetScale('fps')})`,
                    transformOrigin: 'top left',
                    ...hudSurfaceStyle('11, 9, 18', getWidgetOpacity('fps'), selectedHudId === 'fps' || draggingHud?.id === 'fps'),
                  }}
                  className={`absolute z-20 px-2.5 py-1 rounded-full border text-[10px] font-mono text-white/95 whitespace-nowrap cursor-grab active:cursor-grabbing ${
                    selectedHudId === 'fps' || draggingHud?.id === 'fps' ? 'ring-1 ring-[#c4b5fd]/60' : ''
                  }`}
                >
                  <span className="text-[#c4b5fd] font-semibold">Ametyst</span>
                  <span className="text-white/40 mx-1">/</span>0 ms
                  <span className="text-white/40 mx-1">/</span>149 FPS
                </div>
              )}

              {/* Draggable: XYZ Coords (separate from FPS) */}
              {modules.showCoords && (
                <div
                  onPointerDown={(e) => startHudDrag('xyz', e)}
                  onClick={(e) => e.stopPropagation()}
                  style={{
                    left: `${getWidgetPos('xyz').x}%`,
                    top: `${getWidgetPos('xyz').y}%`,
                    transform: `scale(${getWidgetScale('xyz')})`,
                    transformOrigin: 'top left',
                    ...hudSurfaceStyle('11, 9, 18', getWidgetOpacity('xyz'), selectedHudId === 'xyz' || draggingHud?.id === 'xyz'),
                  }}
                  className={`absolute z-20 px-2.5 py-0.5 rounded-full border text-[9px] font-mono text-white/90 whitespace-nowrap cursor-grab active:cursor-grabbing ${
                    selectedHudId === 'xyz' || draggingHud?.id === 'xyz' ? 'ring-1 ring-[#c4b5fd]/60' : ''
                  }`}
                >
                  X <span className="text-white">15</span> Y <span className="text-white">-60</span> Z <span className="text-white">-30</span> <span className="text-[#6ee7b7]">N</span>
                </div>
              )}

              {/* Draggable: Cooldowns */}
              {(extraModules.cooldowns ?? true) && (
                <div
                  onPointerDown={(e) => startHudDrag('cooldowns', e)}
                  onClick={(e) => e.stopPropagation()}
                  style={{
                    left: `${getWidgetPos('cooldowns').x}%`,
                    top: `${getWidgetPos('cooldowns').y}%`,
                    transform: `scale(${getWidgetScale('cooldowns')})`,
                    transformOrigin: 'top left',
                    ...hudSurfaceStyle('11, 9, 18', getWidgetOpacity('cooldowns'), selectedHudId === 'cooldowns' || draggingHud?.id === 'cooldowns'),
                  }}
                  className={`absolute z-20 w-[132px] p-2 rounded-xl border text-[9px] text-white cursor-grab active:cursor-grabbing ${
                    selectedHudId === 'cooldowns' || draggingHud?.id === 'cooldowns' ? 'ring-1 ring-[#c4b5fd]/60' : ''
                  }`}
                >
                  <div className="font-semibold text-[#e9d5ff] mb-1.5 flex items-center gap-1">
                    <Clock className="w-2.5 h-2.5 text-[#a78bfa]" />
                    Cooldowns
                  </div>
                  <div className="flex items-center justify-between gap-2 mb-1">
                    <span className="text-white/85 truncate">Ender Pearl</span>
                    <span className="px-1.5 py-0.5 rounded-full bg-[#7c3aed]/65 font-mono text-[8px]">14.2s</span>
                  </div>
                  <div className="flex items-center justify-between gap-2">
                    <span className="text-white/85 truncate">Wind Charge</span>
                    <span className="px-1.5 py-0.5 rounded-full bg-[#6366f1]/65 font-mono text-[8px]">0.5s</span>
                  </div>
                </div>
              )}

              {/* Draggable: Potions */}
              {modules.showPotions && (
                <div
                  onPointerDown={(e) => startHudDrag('potions', e)}
                  onClick={(e) => e.stopPropagation()}
                  style={{
                    left: `${getWidgetPos('potions').x}%`,
                    top: `${getWidgetPos('potions').y}%`,
                    transform: `scale(${getWidgetScale('potions')})`,
                    transformOrigin: 'top left',
                    ...hudSurfaceStyle('11, 9, 18', getWidgetOpacity('potions'), selectedHudId === 'potions' || draggingHud?.id === 'potions'),
                  }}
                  className={`absolute z-20 w-[134px] p-2 rounded-xl border text-[9px] text-white cursor-grab active:cursor-grabbing ${
                    selectedHudId === 'potions' || draggingHud?.id === 'potions' ? 'ring-1 ring-[#c4b5fd]/60' : ''
                  }`}
                >
                  <div className="font-semibold text-[#e9d5ff] mb-1.5 flex items-center gap-1">
                    <Sparkles className="w-2.5 h-2.5 text-[#6ee7b7]" />
                    Potions
                  </div>
                  <div className="flex items-center justify-between mb-1">
                    <span className="text-white/85">Strength II</span>
                    <span className="px-1.5 rounded-full bg-white/10 font-mono text-[8px]">∞</span>
                  </div>
                  <div className="flex items-center justify-between mb-1">
                    <span className="text-white/85">Fire Res I</span>
                    <span className="px-1.5 rounded-full bg-white/10 font-mono text-[8px]">1:06</span>
                  </div>
                  <div className="flex items-center justify-between">
                    <span className="text-white/85">Speed II</span>
                    <span className="px-1.5 rounded-full bg-white/10 font-mono text-[8px]">3:12</span>
                  </div>
                </div>
              )}

              {/* Draggable: Target HUD (appears after hitting a player, shows live HP) */}
              {(extraModules.target_hud ?? true) && (() => {
                const hpRatio = Math.max(0, Math.min(1, previewTargetHp / 20));
                const hpColor = hpRatio < 0.25 ? '#fb7185' : hpRatio < 0.5 ? '#fbbf24' : '#6ee7b7';
                const barLeft = hpRatio < 0.25 ? '#f43f5e' : hpRatio < 0.5 ? '#f59e0b' : '#a78bfa';
                const simulateHit = (e: React.MouseEvent) => {
                  e.stopPropagation();
                  const dmg = 3.5;
                  setTargetHitFlash(true);
                  setPreviewTargetHp((prev) => (prev - dmg <= 0.5 ? 20.0 : Number((prev - dmg).toFixed(1))));
                  window.setTimeout(() => setTargetHitFlash(false), 180);
                };
                return (
                  <div
                    onPointerDown={(e) => startHudDrag('target', e)}
                    onClick={(e) => e.stopPropagation()}
                    style={{
                      left: `${getWidgetPos('target').x}%`,
                      top: `${getWidgetPos('target').y}%`,
                      transform: `scale(${getWidgetScale('target')})`,
                      transformOrigin: 'top left',
                      ...hudSurfaceStyle(
                        targetHitFlash ? '90, 22, 38' : '11, 9, 18',
                        getWidgetOpacity('target'),
                        selectedHudId === 'target' || draggingHud?.id === 'target',
                        targetHitFlash ? '251, 113, 133' : '196, 181, 253',
                        targetHitFlash ? 0.8 : 0.35,
                      ),
                    }}
                    className={`group absolute z-20 w-[144px] px-2.5 py-1.5 rounded-xl border flex items-center gap-2 cursor-grab active:cursor-grabbing transition-colors ${
                      selectedHudId === 'target' || draggingHud?.id === 'target' ? 'ring-1 ring-[#6ee7b7]/60' : ''
                    }`}
                  >
                    <div className="w-6 h-6 rounded bg-[#7c5032] border border-white/20 shrink-0 flex items-center justify-center text-[10px] font-bold text-white">
                      {activeIasAccount.name.slice(0, 1).toUpperCase()}
                    </div>
                    <div className="flex-1 min-w-0">
                      <div className="flex items-center justify-between text-[9px] text-white font-semibold">
                        <span className="truncate">{activeIasAccount.name}</span>
                        <span className="font-mono ml-1" style={{ color: hpColor }}>
                          {previewTargetHp.toFixed(1)}
                        </span>
                      </div>
                      <div className="h-1.5 mt-1 rounded-full bg-white/15 overflow-hidden">
                        <div
                          className="h-full transition-all duration-200"
                          style={{
                            width: `${hpRatio * 100}%`,
                            background: `linear-gradient(90deg, ${barLeft}, ${hpColor})`,
                          }}
                        />
                      </div>
                    </div>
                    <button
                      type="button"
                      title="Symuluj uderzenie (HP)"
                      onClick={simulateHit}
                      className="opacity-0 group-hover:opacity-100 focus:opacity-100 transition-opacity absolute -top-2.5 -right-2 px-1.5 py-0.5 rounded-full bg-[#7c3aed] hover:bg-[#8b5cf6] border border-[#e9d5ff]/50 text-[8px] font-semibold text-white cursor-pointer shadow"
                    >
                      Hit
                    </button>
                  </div>
                );
              })()}

              {/* Draggable: Scoreboard */}
              {(extraModules.scoreboard ?? true) && (
                <div
                  onPointerDown={(e) => startHudDrag('scoreboard', e)}
                  onClick={(e) => e.stopPropagation()}
                  style={{
                    left: `${getWidgetPos('scoreboard').x}%`,
                    top: `${getWidgetPos('scoreboard').y}%`,
                    transform: `scale(${getWidgetScale('scoreboard')})`,
                    transformOrigin: 'top left',
                    ...hudSurfaceStyle('11, 9, 18', getWidgetOpacity('scoreboard'), selectedHudId === 'scoreboard' || draggingHud?.id === 'scoreboard'),
                  }}
                  className={`absolute z-20 w-[130px] p-2 rounded-lg border text-[9px] font-mono text-white cursor-grab active:cursor-grabbing ${
                    selectedHudId === 'scoreboard' || draggingHud?.id === 'scoreboard' ? 'ring-1 ring-[#c4b5fd]/60' : ''
                  }`}
                >
                  <div className="text-center font-semibold text-[#e9d5ff] mb-0.5">AmetystClient</div>
                  <div className="text-white/80 truncate">Gracz: {activeIasAccount.name}</div>
                  <div className="text-white/80">Coins: <span className="text-[#6ee7b7]">1,250</span></div>
                  <div className="text-[#c4b5fd] text-center mt-0.5">play.ametyst.gg</div>
                </div>
              )}

              {/* Draggable: Played pill */}
              {(extraModules.playtime ?? true) && (
                <div
                  onPointerDown={(e) => startHudDrag('played', e)}
                  onClick={(e) => e.stopPropagation()}
                  style={{
                    left: `${getWidgetPos('played').x}%`,
                    top: `${getWidgetPos('played').y}%`,
                    transform: `scale(${getWidgetScale('played')})`,
                    transformOrigin: 'top left',
                    ...hudSurfaceStyle('11, 9, 18', getWidgetOpacity('played'), selectedHudId === 'played' || draggingHud?.id === 'played'),
                  }}
                  className={`absolute z-20 px-2.5 py-1 rounded-full border text-[9px] font-mono text-white/90 cursor-grab active:cursor-grabbing whitespace-nowrap ${
                    selectedHudId === 'played' || draggingHud?.id === 'played' ? 'ring-1 ring-[#c4b5fd]/60' : ''
                  }`}
                >
                  Played <span className="font-semibold text-white">8:45</span>
                </div>
              )}

              {/* Draggable: Armor % / Hotbar */}
              {((extraModules.armor_pct ?? true) || modules.showArmor) && (
                <div
                  onPointerDown={(e) => startHudDrag('hotbar', e)}
                  onClick={(e) => e.stopPropagation()}
                  style={{
                    left: `${getWidgetPos('hotbar').x}%`,
                    top: `${getWidgetPos('hotbar').y}%`,
                    transform: `scale(${getWidgetScale('hotbar')})`,
                    transformOrigin: 'top left',
                  }}
                  className={`absolute z-20 flex flex-col items-center gap-1 cursor-grab active:cursor-grabbing rounded-lg ${
                    selectedHudId === 'hotbar' || draggingHud?.id === 'hotbar' ? 'ring-1 ring-[#c4b5fd]' : ''
                  }`}
                >
                  <div
                    style={hudSurfaceStyle('11, 9, 18', getWidgetOpacity('hotbar'), false)}
                    className="text-[9px] font-mono text-[#86efac] px-2 py-0.5 rounded-full border"
                  >
                    ⚔ 100% · Armor 100%
                  </div>
                  <div
                    style={hudSurfaceStyle('0, 0, 0', getWidgetOpacity('hotbar'), false, '255, 255, 255', 0.22)}
                    className="flex gap-0.5 p-0.5 rounded border"
                  >
                    {Array.from({ length: 9 }).map((_, idx) => (
                      <span
                        key={idx}
                        className={`w-5 h-5 rounded-[2px] border ${
                          idx === 0
                            ? 'bg-[#a855f7]/35 border-white/80'
                            : 'bg-white/[0.06] border-white/[0.12]'
                        }`}
                      />
                    ))}
                  </div>
                </div>
              )}

              {/* Draggable: Extra Lunar module chips toggled on from the Ametyst Mods screen */}
              {EXTRA_CHIP_DEFS.filter((def) =>
                def.source === 'base' && def.baseKey ? modules[def.baseKey] : Boolean(extraModules[def.id]),
              ).map((def, idx) => (
                <div
                  key={def.id}
                  onPointerDown={(e) => startHudDrag(def.id, e)}
                  onClick={(e) => e.stopPropagation()}
                  style={{
                    left: `${getWidgetPos(def.id, idx).x}%`,
                    top: `${getWidgetPos(def.id, idx).y}%`,
                    transform: `scale(${getWidgetScale(def.id)})`,
                    transformOrigin: 'top left',
                    ...hudSurfaceStyle('11, 9, 18', getWidgetOpacity(def.id), selectedHudId === def.id || draggingHud?.id === def.id),
                  }}
                  className={`absolute z-20 px-2 py-0.5 rounded-lg border text-[9px] font-mono text-white/95 whitespace-nowrap cursor-grab active:cursor-grabbing ${
                    selectedHudId === def.id || draggingHud?.id === def.id ? 'ring-1 ring-[#c4b5fd]/60' : ''
                  }`}
                >
                  <span className="text-[#c4b5fd] mr-1">{def.label}:</span>
                  <span>{def.sample}</span>
                </div>
              ))}

              {/* ── CENTERPIECE: Clean Ametyst Logo (no blurry background blob) + "ametyst" Pill + 4 Icon Squares ── */}
              <div
                onClick={(e) => e.stopPropagation()}
                className="absolute left-1/2 top-[48%] -translate-x-1/2 -translate-y-1/2 z-30 flex flex-col items-center gap-2.5"
              >
                <img
                  src={AMETYST_LOGO}
                  alt="Ametyst"
                  className="w-11 h-11 object-contain pixelated"
                />

                {/* Main dark pill button labeled "ametyst" -> opens Lunar Mods GUI directly */}
                <button
                  type="button"
                  onClick={() => openAmetystSection('hud')}
                  style={hudSurfaceStyle('19, 17, 28', guiOpacity, false, '255, 255, 255', 0.22)}
                  className="nav-morph h-9 px-9 rounded-full hover:brightness-125 border text-[13px] font-semibold tracking-wide text-white cursor-pointer transition-all"
                >
                  ametyst
                </button>

                {/* 4 small rounded-square icon buttons */}
                <div className="flex items-center gap-2 mt-0.5">
                  <button
                    type="button"
                    title="Resetuj układ, skalę i przezroczystość"
                    onClick={resetAllHudLayout}
                    style={hudSurfaceStyle('19, 17, 28', guiOpacity, false, '255, 255, 255', 0.18)}
                    className="w-8 h-8 rounded-[10px] hover:brightness-125 border flex items-center justify-center text-[#e9e4f5] hover:text-white transition-all cursor-pointer"
                  >
                    <Folder className="w-3.5 h-3.5" />
                  </button>
                  <button
                    type="button"
                    title="Mod Menu"
                    onClick={() => setLiveSub('modmenu')}
                    style={hudSurfaceStyle('19, 17, 28', guiOpacity, false, '255, 255, 255', 0.18)}
                    className="w-8 h-8 rounded-[10px] hover:brightness-125 border flex items-center justify-center text-[#e9e4f5] hover:text-white transition-all cursor-pointer"
                  >
                    <List className="w-3.5 h-3.5" />
                  </button>
                  <button
                    type="button"
                    title="Szafa (skiny, peleryny, skrzydła, aury)"
                    onClick={() => openAmetystSection('wardrobe')}
                    style={hudSurfaceStyle('19, 17, 28', guiOpacity, false, '255, 255, 255', 0.18)}
                    className="w-8 h-8 rounded-[10px] hover:brightness-125 border flex items-center justify-center text-[#e9e4f5] hover:text-white transition-all cursor-pointer"
                  >
                    <Shirt className="w-3.5 h-3.5" />
                  </button>
                  <button
                    type="button"
                    title="Ametyst — hub, PvP i wizualne"
                    onClick={() => openAmetystSection('home')}
                    style={hudSurfaceStyle('19, 17, 28', guiOpacity, false, '255, 255, 255', 0.18)}
                    className="w-8 h-8 rounded-[10px] hover:brightness-125 border flex items-center justify-center text-[#e9e4f5] hover:text-white transition-all cursor-pointer"
                  >
                    <Settings className="w-3.5 h-3.5" />
                  </button>
                </div>
              </div>

              {/* ── Draggable Intuitive Purple HUD Editor Bar ── */}
              {selectedHudId ? (
                <div
                  data-hud-inspector="true"
                  onClick={(e) => e.stopPropagation()}
                  style={inspectorPos ? { left: `${inspectorPos.x}%`, top: `${inspectorPos.y}%` } : undefined}
                  className={`absolute z-40 rounded-2xl bg-[#0e0919]/92 backdrop-blur-xl border border-[#a855f7]/45 shadow-[0_14px_38px_rgba(0,0,0,0.65),0_0_24px_rgba(139,92,246,0.18)] px-4 py-2.5 max-w-[calc(100%-24px)] ${
                    inspectorPos ? '' : 'bottom-2.5 left-1/2 -translate-x-1/2'
                  } ${draggingHud?.id === '__inspector__' ? 'ring-2 ring-[#c084fc]/60' : ''}`}
                >
                  <div className="flex items-center justify-between gap-4 mb-2">
                    <div
                      onPointerDown={startInspectorDrag}
                      title="Przeciągnij, aby przesunąć panel"
                      className="flex items-center gap-1.5 flex-1 min-w-0 cursor-grab active:cursor-grabbing select-none py-0.5 pr-2 text-[#c4b5fd] hover:text-white transition-colors"
                    >
                      <GripHorizontal className="w-3.5 h-3.5 shrink-0 opacity-80" />
                      <span className="text-[11px] font-semibold text-[#f3e8ff] tracking-wide whitespace-nowrap">
                        Wygląd elementu
                      </span>
                    </div>
                    <div className="flex items-center gap-1.5 shrink-0">
                      <button
                        type="button"
                        title="Ustaw taką samą przezroczystość dla wszystkich elementów HUD"
                        onClick={() => {
                          const target = getWidgetOpacity(selectedHudId);
                          const allIds = [
                            'fps',
                            'xyz',
                            'cooldowns',
                            'potions',
                            'target',
                            'scoreboard',
                            'played',
                            'hotbar',
                            ...EXTRA_CHIP_DEFS.map((c) => c.id),
                          ];
                          setHudOpacities(Object.fromEntries(allIds.map((id) => [id, target])));
                          onLog('INFO', 'Ametyst', `Ustawiono przezroczystość tła HUD na ${Math.round(target * 100)}%.`);
                        }}
                        className="px-2 py-0.5 rounded-lg bg-[#8b5cf6]/25 hover:bg-[#8b5cf6]/40 border border-[#c4b5fd]/35 text-[10px] font-medium text-[#ede9fe] cursor-pointer whitespace-nowrap"
                      >
                        Na wszystkie
                      </button>
                      <button
                        type="button"
                        onClick={() => hideHudWidget(selectedHudId)}
                        className="flex items-center gap-1 px-2 py-0.5 rounded-lg bg-white/[0.06] hover:bg-rose-400/25 border border-white/[0.1] text-[10px] text-[#e9d5ff] hover:text-rose-100 cursor-pointer whitespace-nowrap"
                      >
                        <EyeOff className="w-3 h-3" />
                        Ukryj
                      </button>
                      <button
                        type="button"
                        title="Resetuj pozycję, rozmiar i tło"
                        onClick={() => {
                          setHudPositions((prev) => {
                            const next = { ...prev };
                            delete next[selectedHudId];
                            return next;
                          });
                          setHudOpacities((prev) => {
                            const next = { ...prev };
                            delete next[selectedHudId];
                            return next;
                          });
                          setHudScales((prev) => {
                            const next = { ...prev };
                            delete next[selectedHudId];
                            return next;
                          });
                        }}
                        className="w-6 h-6 rounded-lg bg-white/[0.06] hover:bg-white/[0.14] flex items-center justify-center text-[#d8b4fe] cursor-pointer"
                      >
                        <RotateCcw className="w-3 h-3" />
                      </button>
                      <button
                        type="button"
                        aria-label="Zamknij edytor elementu"
                        onClick={() => setSelectedHudId(null)}
                        className="w-6 h-6 rounded-lg bg-white/[0.06] hover:bg-white/[0.14] flex items-center justify-center text-white cursor-pointer"
                      >
                        <X className="w-3 h-3" />
                      </button>
                    </div>
                  </div>

                  <div className="flex flex-wrap sm:flex-nowrap items-center gap-4">
                    <label className="flex items-center gap-2 text-[10px] text-[#e9d5ff] whitespace-nowrap">
                      <span>Przezroczystość</span>
                      <input
                        type="range"
                        min={0}
                        max={100}
                        step={5}
                        value={Math.round(getWidgetOpacity(selectedHudId) * 100)}
                        style={sliderPctStyle(Math.round(getWidgetOpacity(selectedHudId) * 100), 0, 100)}
                        onChange={(e) =>
                          setHudOpacities((prev) => ({
                            ...prev,
                            [selectedHudId]: Number(e.target.value) / 100,
                          }))
                        }
                        className="ametyst-slider w-24"
                      />
                      <span className="font-mono text-[#c4b5fd] w-8 text-right">
                        {Math.round(getWidgetOpacity(selectedHudId) * 100)}%
                      </span>
                    </label>

                    <label className="flex items-center gap-2 text-[10px] text-[#e9d5ff] whitespace-nowrap">
                      <span>Rozmiar</span>
                      <input
                        type="range"
                        min={60}
                        max={160}
                        step={10}
                        value={Math.round(getWidgetScale(selectedHudId) * 100)}
                        style={sliderPctStyle(Math.round(getWidgetScale(selectedHudId) * 100), 60, 160)}
                        onChange={(e) =>
                          setHudScales((prev) => ({
                            ...prev,
                            [selectedHudId]: Number(e.target.value) / 100,
                          }))
                        }
                        className="ametyst-slider w-20"
                      />
                      <span className="font-mono text-[#c4b5fd] w-8 text-right">
                        {getWidgetScale(selectedHudId).toFixed(1)}×
                      </span>
                    </label>
                  </div>
                </div>
              ) : (
                <div
                  onClick={(e) => e.stopPropagation()}
                  className="absolute bottom-2.5 right-3 z-30 flex items-center gap-2.5 px-3 py-1.5 rounded-full bg-[#0e0919]/88 backdrop-blur-lg border border-[#a855f7]/35 shadow-[0_8px_24px_rgba(0,0,0,0.45)]"
                >
                  <span className="text-[10px] font-medium text-[#e9d5ff] whitespace-nowrap">
                    Przezroczystość GUI
                  </span>
                  <input
                    type="range"
                    min={0}
                    max={100}
                    step={5}
                    value={Math.round(guiOpacity * 100)}
                    style={sliderPctStyle(Math.round(guiOpacity * 100), 0, 100)}
                    onChange={(e) => setGuiOpacity(Number(e.target.value) / 100)}
                    className="ametyst-slider w-24"
                  />
                  <span className="text-[10px] font-mono text-[#c4b5fd] w-8 text-right">
                    {Math.round(guiOpacity * 100)}%
                  </span>
                </div>
              )}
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
