import { useCallback, useEffect, useRef, useState } from 'react';
import {
  LogIn,
  Play,
  Layers,
  Shirt,
  Terminal,
  Settings as SettingsIcon,
} from 'lucide-react';
import { BlackHoleCanvas } from './components/BlackHoleCanvas';
import { PlayTab } from './components/PlayTab';
import { ModsTab } from './components/ModsTab';
import { CosmeticsTab } from './components/CosmeticsTab';
import { LogsTab } from './components/LogsTab';
import { SettingsTab } from './components/SettingsTab';
import { MicrosoftLoginModal } from './components/MicrosoftLoginModal';
import { DockNav } from './components/DockNav';
import { StartupSplash } from './components/StartupSplash';
import singularityLogo from './assets/images/singularity_logo_1798233020105.jpg';
import { DEFAULT_COSMETICS } from './utils/cosmetics';
import { createFallbackSkinCanvas, extractHeadAvatarDataUrl } from './utils/skinTexture';
import {
  DEFAULT_SETTINGS,
  GAME_PROFILES,
  type CosmeticState,
  type GameProfile,
  type InstalledMod,
  type LauncherLog,
  type LauncherSettings,
  type LoaderType,
  type LogLevel,
  type MinecraftAccount,
  type TabId,
} from './types/launcher';

const STORAGE_KEYS = {
  account: 'singularity_account_v1',
  mods: 'singularity_mods_v1',
  modsByProfile: 'singularity_mods_by_profile_v1',
  settings: 'singularity_settings_v1',
  profile: 'singularity_profile_v1',
  customProfiles: 'singularity_custom_profiles_v1',
  profileOverrides: 'singularity_profile_overrides_v1',
  cosmetics: 'singularity_cosmetics_v1',
};

const TAB_ORDER: TabId[] = ['play', 'mods', 'cosmetics', 'logs', 'settings'];

const NAV_ITEMS: Array<{ id: TabId; label: string; icon: typeof Play }> = [
  { id: 'play', label: 'Graj', icon: Play },
  { id: 'mods', label: 'Mody', icon: Layers },
  { id: 'cosmetics', label: 'Kosmetyki', icon: Shirt },
  { id: 'logs', label: 'Logi', icon: Terminal },
  { id: 'settings', label: 'Ustawienia', icon: SettingsIcon },
];

function nowStamp(): string {
  const d = new Date();
  return [d.getHours(), d.getMinutes(), d.getSeconds()]
    .map((n) => String(n).padStart(2, '0'))
    .join(':');
}

function loadJson<T>(key: string, fallback: T): T {
  try {
    const raw = localStorage.getItem(key);
    if (!raw) return fallback;
    return JSON.parse(raw) as T;
  } catch {
    return fallback;
  }
}

export default function App() {
  const [activeTab, setActiveTab] = useState<TabId>('play');
  const [loginModalOpen, setLoginModalOpen] = useState(false);
  const [bootPhase, setBootPhase] = useState<'loading' | 'exiting' | 'assembling' | 'done'>(
    'loading',
  );

  useEffect(() => {
    if (bootPhase === 'exiting') {
      const exitTimer = window.setTimeout(() => setBootPhase('assembling'), 650);
      return () => window.clearTimeout(exitTimer);
    }
    if (bootPhase === 'assembling') {
      const doneTimer = window.setTimeout(() => setBootPhase('done'), 1150);
      return () => window.clearTimeout(doneTimer);
    }
  }, [bootPhase]);

  const handleSplashReady = useCallback(() => {
    setBootPhase((prev) => (prev === 'loading' ? 'exiting' : prev));
  }, []);

  const [account, setAccount] = useState<MinecraftAccount | null>(() =>
    loadJson<MinecraftAccount | null>(STORAGE_KEYS.account, null),
  );
  const [headAvatarUrl, setHeadAvatarUrl] = useState<string | null>(null);

  const [cosmetics, setCosmetics] = useState<CosmeticState>(() => ({
    ...DEFAULT_COSMETICS,
    ...loadJson<Partial<CosmeticState>>(STORAGE_KEYS.cosmetics, {}),
  }));

  const [modsByProfile, setModsByProfile] = useState<Record<string, InstalledMod[]>>(() => {
    try {
      const savedRaw = localStorage.getItem(STORAGE_KEYS.modsByProfile);
      if (savedRaw) {
        const parsed = JSON.parse(savedRaw) as Record<string, InstalledMod[]>;
        if (parsed && typeof parsed === 'object' && !Array.isArray(parsed)) {
          return parsed;
        }
      }
      // One-time migration: attach legacy global mods strictly to the active/main profile only
      const legacy = loadJson<InstalledMod[]>(STORAGE_KEYS.mods, []);
      if (Array.isArray(legacy) && legacy.length > 0) {
        const initialProfileId = loadJson<string>(STORAGE_KEYS.profile, GAME_PROFILES[0].id);
        return { [initialProfileId || GAME_PROFILES[0].id]: legacy };
      }
    } catch {
      // ignore
    }
    return {};
  });

  const [settings, setSettings] = useState<LauncherSettings>(() => ({
    ...DEFAULT_SETTINGS,
    ...loadJson<Partial<LauncherSettings>>(STORAGE_KEYS.settings, {}),
  }));

  const [customProfiles, setCustomProfiles] = useState<GameProfile[]>(() =>
    loadJson<GameProfile[]>(STORAGE_KEYS.customProfiles, []),
  );

  const [profileOverrides, setProfileOverrides] = useState<
    Record<string, Partial<GameProfile>>
  >(() => loadJson<Record<string, Partial<GameProfile>>>(STORAGE_KEYS.profileOverrides, {}));

  const allProfiles: GameProfile[] = [
    ...GAME_PROFILES.map((p) =>
      profileOverrides[p.id] ? { ...p, ...profileOverrides[p.id], id: p.id, name: p.name } : p,
    ),
    ...customProfiles.map((p) => ({ ...p, isCustom: true })),
  ];

  const [selectedProfileId, setSelectedProfileId] = useState<string>(() =>
    loadJson<string>(STORAGE_KEYS.profile, GAME_PROFILES[0].id),
  );

  const selectedProfile: GameProfile =
    allProfiles.find((p) => p.id === selectedProfileId) || allProfiles[0];

  const activeProfileMods: InstalledMod[] = modsByProfile[selectedProfile.id] || [];

  const [logs, setLogs] = useState<LauncherLog[]>(() => [
    {
      id: 'init-1',
      timestamp: nowStamp(),
      level: 'INFO',
      source: 'VOID CLIENT',
      message: 'Launcher uruchomiony. Scena czarnej dziury zainicjalizowana.',
    },
    {
      id: 'init-2',
      timestamp: nowStamp(),
      level: 'INFO',
      source: 'Modrinth',
      message: 'Połączono z proxy API Modrinth v2.',
    },
  ]);

  // Launch & desktop runtime state
  const isDesktop = typeof window !== 'undefined' && Boolean(window.singularityDesktop?.isDesktop);
  const [desktopStateHydrated, setDesktopStateHydrated] = useState(!isDesktop);
  const latestPersistedStateRef = useRef<Record<string, unknown> | null>(null);
  const [isLaunching, setIsLaunching] = useState(false);
  const [isRunning, setIsRunning] = useState(false);
  const [launchError, setLaunchError] = useState<string | null>(null);
  const [launchProgress, setLaunchProgress] = useState(0);
  const [launchStage, setLaunchStage] = useState('');
  const launchTimersRef = useRef<number[]>([]);

  const addLog = useCallback((level: LogLevel, source: string, message: string) => {
    setLogs((prev) => {
      const next: LauncherLog[] = [
        ...prev,
        {
          id: `${Date.now()}-${Math.random().toString(36).slice(2, 7)}`,
          timestamp: nowStamp(),
          level,
          source,
          message,
        },
      ];
      return next.length > 400 ? next.slice(next.length - 400) : next;
    });
  }, []);

  // Persist to localStorage
  useEffect(() => {
    try {
      if (account) localStorage.setItem(STORAGE_KEYS.account, JSON.stringify(account));
      else localStorage.removeItem(STORAGE_KEYS.account);
    } catch {
      // ignore
    }
  }, [account]);

  useEffect(() => {
    try {
      localStorage.setItem(STORAGE_KEYS.cosmetics, JSON.stringify(cosmetics));
    } catch {
      // ignore
    }
  }, [cosmetics]);

  useEffect(() => {
    try {
      localStorage.setItem(STORAGE_KEYS.modsByProfile, JSON.stringify(modsByProfile));
    } catch {
      // ignore
    }
  }, [modsByProfile]);

  useEffect(() => {
    try {
      localStorage.setItem(STORAGE_KEYS.settings, JSON.stringify(settings));
    } catch {
      // ignore
    }
  }, [settings]);

  useEffect(() => {
    try {
      localStorage.setItem(STORAGE_KEYS.customProfiles, JSON.stringify(customProfiles));
    } catch {
      // ignore
    }
  }, [customProfiles]);

  useEffect(() => {
    try {
      localStorage.setItem(STORAGE_KEYS.profile, JSON.stringify(selectedProfileId));
      localStorage.setItem(STORAGE_KEYS.profileOverrides, JSON.stringify(profileOverrides));
    } catch {
      // ignore
    }
  }, [selectedProfileId, profileOverrides]);

  // Persist launcher state atomically to disk on Electron desktop so mods/profiles/settings survive restarts even if the local port changes
  useEffect(() => {
    const bridge = window.singularityDesktop;
    if (!bridge?.isDesktop || !desktopStateHydrated) return;

    const payload: Record<string, unknown> = {
      modsByProfile,
      customProfiles,
      profileOverrides,
      selectedProfileId,
      settings,
      cosmetics,
    };
    latestPersistedStateRef.current = payload;

    const timer = window.setTimeout(() => {
      bridge.saveState(payload).catch(() => {
        // ignore transient write errors
      });
    }, 120);

    return () => {
      window.clearTimeout(timer);
    };
  }, [
    desktopStateHydrated,
    modsByProfile,
    customProfiles,
    profileOverrides,
    selectedProfileId,
    settings,
    cosmetics,
  ]);

  useEffect(() => {
    const bridge = window.singularityDesktop;
    if (!bridge?.isDesktop) return;
    const flushState = () => {
      if (latestPersistedStateRef.current) {
        bridge.saveState(latestPersistedStateRef.current).catch(() => {});
      }
    };
    window.addEventListener('beforeunload', flushState);
    return () => window.removeEventListener('beforeunload', flushState);
  }, []);

  // Extract 2D head avatar for the nav rail account button
  useEffect(() => {
    const srcUrl = cosmetics.customSkinDataUrl || account?.skinUrl || null;
    if (!account && !cosmetics.customSkinDataUrl) {
      setHeadAvatarUrl(null);
      return;
    }
    if (!srcUrl) {
      const canvas = createFallbackSkinCanvas('classic');
      setHeadAvatarUrl(extractHeadAvatarDataUrl(canvas));
      return;
    }
    let cancelled = false;
    const img = new Image();
    img.crossOrigin = 'anonymous';
    img.onload = () => {
      if (cancelled) return;
      try {
        setHeadAvatarUrl(extractHeadAvatarDataUrl(img));
      } catch {
        setHeadAvatarUrl(null);
      }
    };
    img.onerror = () => {
      if (cancelled) return;
      setHeadAvatarUrl(extractHeadAvatarDataUrl(createFallbackSkinCanvas('classic')));
    };
    img.src = srcUrl;
    return () => {
      cancelled = true;
    };
  }, [account, cosmetics.customSkinDataUrl]);

  const clearLaunchTimers = () => {
    launchTimersRef.current.forEach((id) => window.clearTimeout(id));
    launchTimersRef.current = [];
  };

  useEffect(() => () => clearLaunchTimers(), []);

  // Restore saved Microsoft session & subscribe to live JVM/download progress in Electron desktop mode
  useEffect(() => {
    const bridge = window.singularityDesktop;
    if (!bridge?.isDesktop) return;

    let cancelled = false;
    if (typeof bridge.loadState === 'function') {
      bridge
        .loadState()
        .then((saved) => {
          if (cancelled || !saved || typeof saved !== 'object') return;
          if (
            saved.modsByProfile &&
            typeof saved.modsByProfile === 'object' &&
            !Array.isArray(saved.modsByProfile)
          ) {
            setModsByProfile(saved.modsByProfile as Record<string, InstalledMod[]>);
          }
          if (Array.isArray(saved.customProfiles)) {
            setCustomProfiles(saved.customProfiles as GameProfile[]);
          }
          if (
            saved.profileOverrides &&
            typeof saved.profileOverrides === 'object' &&
            !Array.isArray(saved.profileOverrides)
          ) {
            setProfileOverrides(saved.profileOverrides as Record<string, Partial<GameProfile>>);
          }
          if (typeof saved.selectedProfileId === 'string' && saved.selectedProfileId.trim()) {
            setSelectedProfileId(saved.selectedProfileId);
          }
          if (saved.settings && typeof saved.settings === 'object' && !Array.isArray(saved.settings)) {
            setSettings({
              ...DEFAULT_SETTINGS,
              ...(saved.settings as Partial<LauncherSettings>),
            });
          }
          if (
            saved.cosmetics &&
            typeof saved.cosmetics === 'object' &&
            !Array.isArray(saved.cosmetics)
          ) {
            setCosmetics({
              ...DEFAULT_COSMETICS,
              ...(saved.cosmetics as Partial<CosmeticState>),
            });
          }
        })
        .catch(() => {
          // keep localStorage state if disk read fails
        })
        .finally(() => {
          if (!cancelled) setDesktopStateHydrated(true);
        });
    } else {
      setDesktopStateHydrated(true);
    }

    bridge
      .restoreSession()
      .then((restored) => {
        if (!cancelled && restored) {
          setAccount(restored);
          addLog('INFO', 'Auth', `Przywrócono zapisaną sesję Microsoft (${restored.name}).`);
        }
      })
      .catch(() => {
        // ignore silent restore failures
      });

    const offProgress = bridge.onProgress((data) => {
      if (data.closed) {
        setIsLaunching(false);
        setIsRunning(false);
        setLaunchProgress(0);
        setLaunchStage('');
        return;
      }
      if (typeof data.running === 'boolean') {
        setIsRunning(data.running);
      }
      setLaunchProgress(data.percent);
      setLaunchStage(data.stage);
    });
    const offLog = bridge.onLog((entry) => {
      addLog(entry.level, entry.source, entry.message);
    });
    return () => {
      cancelled = true;
      offProgress();
      offLog();
    };
  }, [addLog]);

  const handleStop = async () => {
    if (!window.singularityDesktop?.isDesktop) return;
    await window.singularityDesktop.stopMinecraft();
    setIsRunning(false);
    setIsLaunching(false);
    setLaunchProgress(0);
    setLaunchStage('');
  };

  const handleOpenModsFolder = async () => {
    if (!window.singularityDesktop?.isDesktop) return;
    try {
      const folder = await window.singularityDesktop.openModsFolder(
        settings.gameDir,
        selectedProfile.version,
        selectedProfile.loader,
        selectedProfile.id,
      );
      addLog('INFO', 'Files', `Otwarto folder modów: ${folder}`);
    } catch {
      addLog('WARN', 'Files', 'Nie udało się otworzyć folderu modów.');
    }
  };

  const handleLaunch = async () => {
    if (!account) {
      addLog('WARN', 'Auth', 'Zaloguj się na konto Microsoft, aby uruchomić prawdziwego Minecrafta.');
      setLoginModalOpen(true);
      return;
    }

    if (isLaunching || isRunning) return;

    const activeMods = activeProfileMods.filter((m) => m.enabled);
    const effectiveRamGb = selectedProfile.ramGb ?? settings.ramGb;
    setLaunchError(null);

    // Native desktop launch via Electron + minecraft-launcher-core
    if (window.singularityDesktop?.isDesktop) {
      clearLaunchTimers();
      setIsLaunching(true);
      setLaunchProgress(8);
      setLaunchStage('Przygotowanie środowiska uruchamiania...');
      if (settings.autoSwitchLogs) setActiveTab('logs');
      try {
        await window.singularityDesktop.launchMinecraft({
          version: selectedProfile.version,
          versionType: selectedProfile.versionType ?? 'release',
          loader: selectedProfile.loader,
          ramGb: effectiveRamGb,
          resolution: settings.resolution,
          jvmArgs: settings.jvmArgs,
          gameDir: settings.gameDir,
          expectedAccountId: account.id,
          expectedAccountName: account.name,
          profileId: selectedProfile.id,
          enableVoidGui: settings.enableVoidGui,
          enableFpsBoost: settings.enableFpsBoost,
          cosmetics: {
            capeId: cosmetics.capeId,
            customCapeDataUrl: cosmetics.customCapeDataUrl,
            headAccessory: cosmetics.headAccessory,
            wings: cosmetics.wings,
            aura: cosmetics.aura,
          },
          mods: activeMods.map((m) => ({
            project_id: m.project_id,
            slug: m.slug,
            title: m.title,
            filename: m.filename,
            downloadUrl: m.downloadUrl,
          })),
        });
        setLaunchProgress(100);
        setLaunchStage(`Minecraft ${selectedProfile.version} uruchomiony`);
        setIsRunning(true);
      } catch (err) {
        const msg = err instanceof Error ? err.message : 'Nie udało się uruchomić Minecrafta.';
        setLaunchError(msg);
        addLog('ERROR', 'Launcher', msg);
        setLaunchStage('Błąd uruchamiania');
      } finally {
        setIsLaunching(false);
      }
      return;
    }

    clearLaunchTimers();
    setIsLaunching(true);
    setLaunchProgress(20);
    setLaunchStage('Weryfikacja konta Microsoft...');
    addLog(
      'INFO',
      'Launch',
      `Przygotowuję uruchomienie „${selectedProfile.name}” (${selectedProfile.version} ${selectedProfile.loader}, ${effectiveRamGb} GB RAM) dla ${account.name}.`,
    );

    if (settings.autoSwitchLogs) {
      setActiveTab('logs');
    }

    const schedule = (ms: number, fn: () => void) => {
      const id = window.setTimeout(fn, ms);
      launchTimersRef.current.push(id);
    };

    schedule(300, () => {
      setLaunchProgress(58);
      setLaunchStage(`Przygotowanie modów (${activeMods.length}) i parametrów JVM...`);
      if (activeMods.length > 0) {
        addLog('MODS', 'Modrinth', `Wybrane mody (${activeMods.length}): ${activeMods.map((m) => m.title).join(', ')}.`);
      }
      addLog('INFO', 'JVM', `Parametry: -Xmx${effectiveRamGb}G ${settings.jvmArgs}`);
    });

    schedule(680, () => {
      setLaunchProgress(100);
      setLaunchStage(`Wysyłam sygnał do Minecraft Launcher (Java Edition · ${account.name})...`);
      setIsLaunching(false);
      addLog(
        'GAME',
        'Launcher',
        `Przekazano uruchomienie Minecraft: Java Edition (${selectedProfile.version}) dla konta ${account.name} przez protokół minecraft-launcher:// (bez Bedrock).`,
      );
      try {
        const link = document.createElement('a');
        link.href = 'minecraft-launcher://';
        link.style.display = 'none';
        document.body.appendChild(link);
        link.click();
        link.remove();
      } catch {
        // ignore protocol trigger errors in sandboxed browsers
      }
    });
  };

  const handlePatchActiveProfile = (patch: Partial<GameProfile>) => {
    const isCustom = Boolean(selectedProfile.isCustom || selectedProfile.id.startsWith('custom-'));
    if (isCustom) {
      setCustomProfiles((prev) =>
        prev.map((p) => (p.id === selectedProfile.id ? { ...p, ...patch } : p)),
      );
    } else {
      setProfileOverrides((prev) => ({
        ...prev,
        [selectedProfile.id]: {
          ...prev[selectedProfile.id],
          ...patch,
        },
      }));
    }
  };

  const handleUpdateProfile = (updated: GameProfile) => {
    const isCustom = Boolean(updated.isCustom || updated.id.startsWith('custom-'));
    if (isCustom) {
      setCustomProfiles((prev) => prev.map((p) => (p.id === updated.id ? { ...updated, isCustom: true } : p)));
    } else {
      setProfileOverrides((prev) => ({
        ...prev,
        [updated.id]: {
          version: updated.version,
          versionType: updated.versionType,
          loader: updated.loader,
          icon: updated.icon,
          accent: updated.accent,
          ramGb: updated.ramGb,
        },
      }));
    }
    setLaunchError(null);
    addLog(
      'INFO',
      'Profile',
      `Zapisano zmiany w profilu „${updated.name}” (${updated.version} ${updated.loader}${updated.ramGb ? `, ${updated.ramGb} GB RAM` : ''}).`,
    );
  };

  const handleDuplicateProfile = (source: GameProfile) => {
    const copy: GameProfile = {
      ...source,
      id: `custom-${Date.now()}-${Math.random().toString(36).slice(2, 6)}`,
      name: `${source.name.slice(0, 24)} (kopia)`,
      lastPlayed: 'Nowy',
      isCustom: true,
    };
    setCustomProfiles((prev) => [...prev, copy]);
    setModsByProfile((prev) => {
      const sourceMods = prev[source.id] || [];
      if (sourceMods.length === 0) return prev;
      return {
        ...prev,
        [copy.id]: sourceMods.map((m) => ({ ...m })),
      };
    });
    setSelectedProfileId(copy.id);
    setLaunchError(null);
    addLog('INFO', 'Profile', `Zduplikowano profil „${source.name}” jako „${copy.name}”.`);
  };

  const handleInstallMod = (mod: InstalledMod) => {
    const pid = selectedProfile.id;
    setModsByProfile((prev) => {
      const list = prev[pid] || [];
      if (list.some((m) => m.project_id === mod.project_id)) return prev;
      return { ...prev, [pid]: [mod, ...list] };
    });
    addLog(
      'MODS',
      'Modrinth',
      `Dodano „${mod.title}” (${mod.versionLabel}, ${mod.loader}) do profilu „${selectedProfile.name}”.`,
    );
  };

  const handleRemoveMod = (projectId: string) => {
    const pid = selectedProfile.id;
    const target = activeProfileMods.find((m) => m.project_id === projectId);
    setModsByProfile((prev) => {
      const list = prev[pid] || [];
      return { ...prev, [pid]: list.filter((m) => m.project_id !== projectId) };
    });
    if (target) {
      addLog('MODS', 'Modrinth', `Usunięto „${target.title}” z profilu „${selectedProfile.name}”.`);
    }
  };

  const handleToggleMod = (projectId: string) => {
    const pid = selectedProfile.id;
    const target = activeProfileMods.find((m) => m.project_id === projectId);
    if (!target) return;
    const next = !target.enabled;
    setModsByProfile((prev) => {
      const list = prev[pid] || [];
      return {
        ...prev,
        [pid]: list.map((m) => (m.project_id === projectId ? { ...m, enabled: next } : m)),
      };
    });
    addLog(
      'MODS',
      'Modrinth',
      `${next ? 'Włączono' : 'Wyłączono'} „${target.title}” w profilu „${selectedProfile.name}”.`,
    );
  };

  const handleLogout = async () => {
    if (account) {
      addLog('INFO', 'Auth', `Wylogowano z konta ${account.name}.`);
    }
    if (window.singularityDesktop?.isDesktop) {
      try {
        await window.singularityDesktop.logout();
      } catch {
        // ignore
      }
    }
    setLaunchError(null);
    setAccount(null);
  };

  const activeIdx = TAB_ORDER.indexOf(activeTab);

  const getTabPlaneClass = (tabId: TabId): string => {
    if (tabId === activeTab) return 'tab-plane tab-plane-active';
    const idx = TAB_ORDER.indexOf(tabId);
    return idx < activeIdx ? 'tab-plane tab-plane-left' : 'tab-plane tab-plane-right';
  };

  const bootRootClass =
    bootPhase === 'loading'
      ? 'launcher-awaiting'
      : bootPhase === 'exiting' || bootPhase === 'assembling'
        ? settings.enable3DTransitions
          ? 'launcher-assembling'
          : ''
        : '';

  return (
    <div className={`relative w-screen h-screen overflow-hidden flex bg-[#03050a] ${bootRootClass}`}>
      {(bootPhase === 'loading' || bootPhase === 'exiting') && (
        <StartupSplash
          phase={bootPhase}
          reducedMotion={!settings.enable3DTransitions}
          onReady={handleSplashReady}
        />
      )}
      {/* Live 3D Cold Quasar Black Hole Background */}
      <BlackHoleCanvas
        activeTab={activeTab}
        intensity={settings.blackHoleIntensity}
        isLaunching={isLaunching || bootPhase === 'exiting' || bootPhase === 'assembling'}
      />

      {/* Subtle vignette for legibility */}
      <div
        className="fixed inset-0 bg-[radial-gradient(circle_at_55%_50%,transparent_38%,rgba(3,5,10,0.62)_100%)] pointer-events-none z-10"
        aria-hidden="true"
      />

      {/* Desktop LEFT-Side Floating 3D Navigation Rail */}
      <aside
        aria-label="Główna nawigacja"
        className="boot-rail hidden md:flex relative z-30 shrink-0 w-[212px] h-full p-4 pr-0 items-center cosmic-stage"
      >
        <div
          className="obsidian-rail w-full h-[calc(100%-24px)] max-h-[700px] rounded-2xl p-3 flex flex-col justify-between transition-transform duration-500 ease-[cubic-bezier(0.16,1,0.3,1)]"
          style={
            settings.enable3DTransitions
              ? { transform: 'rotateY(6deg) translateZ(12px)' }
              : undefined
          }
        >
          <div className="space-y-4 pt-2">
            {/* Brand Logo & Wordmark inside top of left rail */}
            <button
              type="button"
              onClick={() => setActiveTab('play')}
              className="boot-brand w-full flex items-center gap-2.5 px-2 py-1 text-left text-white hover:text-sky-200 transition-colors whitespace-nowrap shrink-0 cursor-pointer group"
            >
              <img
                src={singularityLogo}
                alt="Logo VOID CLIENT"
                referrerPolicy="no-referrer"
                className="w-8 h-8 rounded-lg object-cover shrink-0 border border-sky-200/20 shadow-[0_0_16px_rgba(56,189,248,0.22)] group-hover:border-sky-300/45 transition-colors"
              />
              <span className="flex flex-col leading-none min-w-0">
                <span
                  className="text-[15px] font-bold tracking-[0.2em] text-white"
                  style={{ fontFamily: 'var(--font-display)' }}
                >
                  VOID
                </span>
                <span className="text-[9px] font-mono tracking-[0.34em] text-sky-300/90 mt-0.5">
                  CLIENT
                </span>
              </span>
            </button>

            <div className="boot-dock-wrap">
              <DockNav
                items={NAV_ITEMS}
                activeTab={activeTab}
                onSelect={setActiveTab}
              />
            </div>
          </div>

          {/* Account Trigger at bottom of left rail */}
          <div className="boot-account pt-3 border-t border-sky-200/10">
            {account ? (
              <button
                type="button"
                onClick={() => setLoginModalOpen(true)}
                className="w-full flex items-center gap-2.5 p-2 rounded-xl bg-white/[0.04] hover:bg-sky-400/12 border border-sky-200/12 hover:border-sky-300/35 transition-colors cursor-pointer"
              >
                {headAvatarUrl ? (
                  <img
                    src={headAvatarUrl}
                    alt={account.name}
                    className="w-8 h-8 rounded-lg pixelated bg-slate-900 shrink-0"
                  />
                ) : (
                  <div className="w-8 h-8 rounded-lg bg-sky-400/20 border border-sky-300/30 shrink-0" />
                )}
                <div className="min-w-0 text-left flex-1">
                  <div className="text-xs font-semibold text-white truncate">
                    {account.name}
                  </div>
                  <div className="text-[11px] text-slate-400 truncate">
                    Konto Microsoft
                  </div>
                </div>
              </button>
            ) : (
              <button
                type="button"
                onClick={() => setLoginModalOpen(true)}
                className="w-full flex items-center justify-center gap-2 px-3 py-2.5 rounded-xl bg-sky-400 hover:bg-sky-300 text-[#030712] text-xs font-semibold transition-colors cursor-pointer whitespace-nowrap shadow-[0_8px_24px_rgba(56,189,248,0.28)]"
              >
                <LogIn className="w-3.5 h-3.5" />
                Zaloguj
              </button>
            )}
          </div>
        </div>
      </aside>

      {/* Main Content Stage Column */}
      <div className="relative z-10 flex-1 min-w-0 h-full flex flex-col">
        {/* Compact mobile header */}
        <header className="boot-mobile-top md:hidden relative z-20 shrink-0 h-14 px-4 flex items-center justify-between">
          <button
            type="button"
            onClick={() => setActiveTab('play')}
            className="flex items-center gap-2 text-white whitespace-nowrap shrink-0 cursor-pointer"
          >
            <img
              src={singularityLogo}
              alt="Logo VOID CLIENT"
              referrerPolicy="no-referrer"
              className="w-7 h-7 rounded-lg object-cover shrink-0 border border-sky-200/20"
            />
            <span className="flex flex-col leading-none">
              <span
                className="text-sm font-bold tracking-[0.2em] text-white"
                style={{ fontFamily: 'var(--font-display)' }}
              >
                VOID
              </span>
              <span className="text-[8px] font-mono tracking-[0.32em] text-sky-300/90 mt-0.5">
                CLIENT
              </span>
            </span>
          </button>

          {account ? (
            <button
              type="button"
              onClick={() => setLoginModalOpen(true)}
              className="flex items-center gap-2 pl-1.5 pr-3 py-1 rounded-xl bg-white/[0.06] border border-sky-200/15 cursor-pointer"
            >
              {headAvatarUrl ? (
                <img
                  src={headAvatarUrl}
                  alt={account.name}
                  className="w-6 h-6 rounded-md pixelated bg-slate-900"
                />
              ) : (
                <div className="w-6 h-6 rounded-md bg-sky-400/25 border border-sky-300/30" />
              )}
              <span className="text-xs font-semibold text-white max-w-[96px] truncate">
                {account.name}
              </span>
            </button>
          ) : (
            <button
              type="button"
              onClick={() => setLoginModalOpen(true)}
              className="flex items-center gap-1.5 px-3 py-1.5 rounded-xl bg-sky-400 text-[#030712] text-xs font-semibold cursor-pointer"
            >
              <LogIn className="w-3.5 h-3.5" />
              Zaloguj
            </button>
          )}
        </header>

        {/* Main 3D Floating Cosmic Stage */}
        <main className="boot-stage-recoil relative z-10 flex-1 overflow-hidden cosmic-stage py-2 md:py-5">
          <section className={getTabPlaneClass('play')} aria-hidden={activeTab !== 'play'}>
            <PlayTab
              account={account}
              headAvatarUrl={headAvatarUrl}
              cosmetics={cosmetics}
              profiles={allProfiles}
              selectedProfile={selectedProfile}
              onSelectProfile={(p) => {
                setSelectedProfileId(p.id);
                setLaunchError(null);
                addLog('INFO', 'Profile', `Wybrano instancję „${p.name}” (${p.version} ${p.loader}).`);
              }}
              onCreateProfile={(profile) => {
                setCustomProfiles((prev) => [...prev, { ...profile, isCustom: true }]);
                setSelectedProfileId(profile.id);
                setLaunchError(null);
                addLog(
                  'INFO',
                  'Profile',
                  `Dodano nowy profil „${profile.name}” (${profile.version} ${profile.loader}).`,
                );
              }}
              onUpdateProfile={handleUpdateProfile}
              onDuplicateProfile={handleDuplicateProfile}
              onDeleteProfile={(profileId) => {
                const target = customProfiles.find((p) => p.id === profileId);
                setCustomProfiles((prev) => prev.filter((p) => p.id !== profileId));
                setModsByProfile((prev) => {
                  if (!(profileId in prev)) return prev;
                  const next = { ...prev };
                  delete next[profileId];
                  return next;
                });
                if (selectedProfileId === profileId) {
                  setSelectedProfileId(GAME_PROFILES[0].id);
                }
                if (target) {
                  addLog('WARN', 'Profile', `Usunięto profil „${target.name}”.`);
                }
              }}
              onChangeVersion={(version, versionType) => {
                handlePatchActiveProfile({ version, versionType });
                setLaunchError(null);
                addLog(
                  'INFO',
                  'Version',
                  `Ustawiono wersję Minecraft: Java Edition ${version} (${versionType === 'snapshot' ? 'snapshot' : 'wydanie'}) dla „${selectedProfile.name}”.`,
                );
              }}
              onChangeLoader={(loader) => {
                handlePatchActiveProfile({ loader });
                setLaunchError(null);
                addLog(
                  'INFO',
                  'Loader',
                  `Ustawiono loader: ${loader} (${selectedProfile.version}) dla „${selectedProfile.name}”.`,
                );
              }}
              installedMods={activeProfileMods}
              settings={settings}
              isDesktop={isDesktop}
              isLaunching={isLaunching}
              isRunning={isRunning}
              launchProgress={launchProgress}
              launchStage={launchStage}
              launchError={launchError}
              onLaunch={handleLaunch}
              onStop={handleStop}
              onOpenModsFolder={handleOpenModsFolder}
              onOpenLogin={() => setLoginModalOpen(true)}
              onLogout={handleLogout}
              onGoToMods={() => setActiveTab('mods')}
              onGoToLogs={() => setActiveTab('logs')}
            />
          </section>

          <section className={getTabPlaneClass('mods')} aria-hidden={activeTab !== 'mods'}>
            <ModsTab
              installedMods={activeProfileMods}
              settings={settings}
              profileId={selectedProfile.id}
              profileName={selectedProfile.name}
              profileLoader={selectedProfile.loader}
              defaultVersion={selectedProfile.version}
              onInstallMod={handleInstallMod}
              onRemoveMod={handleRemoveMod}
              onToggleMod={handleToggleMod}
              onLog={addLog}
            />
          </section>

          <section className={getTabPlaneClass('cosmetics')} aria-hidden={activeTab !== 'cosmetics'}>
            <CosmeticsTab
              account={account}
              cosmetics={cosmetics}
              settings={settings}
              onChangeCosmetics={setCosmetics}
              onOpenLogin={() => setLoginModalOpen(true)}
              onLog={addLog}
            />
          </section>

          <section className={getTabPlaneClass('logs')} aria-hidden={activeTab !== 'logs'}>
            <LogsTab
              logs={logs}
              settings={settings}
              onClear={() => setLogs([])}
            />
          </section>

          <section className={getTabPlaneClass('settings')} aria-hidden={activeTab !== 'settings'}>
            <SettingsTab
              settings={settings}
              onChange={setSettings}
              onLog={addLog}
            />
          </section>
        </main>

        {/* Compact Mobile Bottom Navigation */}
        <nav
          aria-label="Nawigacja mobilna"
          className="boot-mobile-bottom md:hidden relative z-20 shrink-0 h-14 px-1 flex items-center justify-around bg-[#040710]/95 border-t border-sky-200/12"
        >
          {NAV_ITEMS.map((item) => {
            const Icon = item.icon;
            const isActive = activeTab === item.id;
            return (
              <button
                key={item.id}
                type="button"
                onClick={() => setActiveTab(item.id)}
                className={`flex flex-col items-center justify-center gap-0.5 px-2 py-1 rounded-lg text-[10px] font-medium transition-colors cursor-pointer ${
                  isActive ? 'text-sky-300' : 'text-slate-400'
                }`}
              >
                <Icon className="w-4 h-4" />
                <span>{item.label}</span>
              </button>
            );
          })}
        </nav>
      </div>

      {/* Microsoft Account Login Modal */}
      <MicrosoftLoginModal
        isOpen={loginModalOpen}
        currentAccount={account}
        headAvatarUrl={headAvatarUrl}
        onClose={() => setLoginModalOpen(false)}
        onLoginSuccess={(acc) => {
          setAccount(acc);
          setLaunchError(null);
        }}
        onLogout={handleLogout}
        onLog={addLog}
      />
    </div>
  );
}
