import { useCallback, useEffect, useRef, useState } from 'react';
import {
  LogIn,
  Play,
  Layers,
  Shirt,
  Terminal,
  Settings as SettingsIcon,
} from 'lucide-react';
import { AmethystBackdrop } from './components/AmethystBackdrop';
import { PlayTab } from './components/PlayTab';
import { ModsTab } from './components/ModsTab';
import { CosmeticsTab } from './components/CosmeticsTab';
import { LogsTab } from './components/LogsTab';
import { SettingsTab } from './components/SettingsTab';
import { MicrosoftLoginModal } from './components/MicrosoftLoginModal';
import { StartupSplash } from './components/StartupSplash';

const AMETYST_LOGO = '/assets/aistudio/ametyst_logo.png';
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
      const exitTimer = window.setTimeout(() => setBootPhase('assembling'), 480);
      return () => window.clearTimeout(exitTimer);
    }
    if (bootPhase === 'assembling') {
      const doneTimer = window.setTimeout(() => setBootPhase('done'), 900);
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
      source: 'Ametyst',
      message: 'Launcher uruchomiony.',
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
  const [modUpdateChecking, setModUpdateChecking] = useState(false);
  const [lastModUpdateCheck, setLastModUpdateCheck] = useState<number | null>(null);
  const [lastModUpdateSummary, setLastModUpdateSummary] = useState<string | null>(null);
  const launchTimersRef = useRef<number[]>([]);
  const mainRef = useRef<HTMLElement>(null);

  useEffect(() => {
    if (mainRef.current) mainRef.current.scrollTop = 0;
  }, [activeTab]);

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
    const offModsUpdated =
      typeof bridge.onModsUpdated === 'function'
        ? bridge.onModsUpdated((data) => {
            if (!data || !Array.isArray(data.updated) || data.updated.length === 0) return;
            const targetPid = data.profileId;
            setModsByProfile((prev) => {
              const keys = targetPid ? [targetPid] : Object.keys(prev);
              let changed = false;
              const next = { ...prev };
              for (const pid of keys) {
                const list = prev[pid];
                if (!Array.isArray(list)) continue;
                const patched = list.map((m) => {
                  const hit = data.updated.find(
                    (u) =>
                      (u.projectId && u.projectId === m.project_id) ||
                      (m.filename && u.oldFilename.toLowerCase() === m.filename.toLowerCase()),
                  );
                  if (!hit) return m;
                  changed = true;
                  return {
                    ...m,
                    filename: hit.newFilename,
                    downloadUrl: hit.downloadUrl || m.downloadUrl,
                    versionLabel: hit.versionNumber
                      ? `${hit.versionNumber}${hit.gameVersion ? ` (${hit.gameVersion})` : ''}`
                      : m.versionLabel,
                  };
                });
                next[pid] = patched;
              }
              return changed ? next : prev;
            });
            setLastModUpdateCheck(data.checkedAt || Date.now());
            setLastModUpdateSummary(`Zaktualizowano ${data.updated.length} mod.`);
          })
        : () => {};
    return () => {
      cancelled = true;
      offProgress();
      offLog();
      offModsUpdated();
    };
  }, [addLog]);

  const checkModUpdatesNow = useCallback(
    async (silent = false) => {
      if (modUpdateChecking) return;
      if (selectedProfile.loader === 'vanilla') {
        if (!silent) {
          setLastModUpdateSummary('Profil Vanilla nie używa modów.');
        }
        return;
      }

      setModUpdateChecking(true);
      try {
        const bridge = window.singularityDesktop;
        if (bridge?.isDesktop && typeof bridge.checkModUpdates === 'function') {
          const res = await bridge.checkModUpdates({
            gameDir: settings.gameDir,
            version: selectedProfile.version,
            loader: selectedProfile.loader,
            profileId: selectedProfile.id,
            mods: activeProfileMods.map((m) => ({
              project_id: m.project_id,
              filename: m.filename,
            })),
          });
          setLastModUpdateCheck(res.checkedAt || Date.now());
          if (res.offline) {
            if (!silent) {
              setLastModUpdateSummary('Brak połączenia z Modrinth.');
              addLog('WARN', 'AutoUpdate', 'Nie udało się sprawdzić aktualizacji modów (offline).');
            }
          } else if (res.skippedRunning && res.pendingUpdates.length > 0) {
            const msg = `${res.pendingUpdates.length} aktualizacji czeka na restart gry.`;
            setLastModUpdateSummary(msg);
            addLog('MODS', 'AutoUpdate', msg);
          } else if (res.updated.length > 0) {
            const msg = `Zaktualizowano ${res.updated.length} ${res.updated.length === 1 ? 'mod' : 'mody'}.`;
            setLastModUpdateSummary(msg);
          } else {
            const msg =
              res.checked > 0
                ? `Wszystkie mody (${res.checked}) są aktualne.`
                : 'Brak plików .jar do sprawdzenia.';
            setLastModUpdateSummary(msg);
            if (!silent && res.checked > 0) {
              addLog('INFO', 'AutoUpdate', msg);
            }
          }
          return;
        }

        // Web preview fallback: query Modrinth API proxy to keep tracked versions up to date
        const modsToCheck = activeProfileMods.filter((m) => m.enabled && m.project_type === 'mod');
        if (modsToCheck.length === 0) {
          setLastModUpdateCheck(Date.now());
          if (!silent) setLastModUpdateSummary('Brak zainstalowanych modów do sprawdzenia.');
          return;
        }
        let updatedCount = 0;
        const patches = new Map<string, Partial<InstalledMod>>();
        await Promise.allSettled(
          modsToCheck.map(async (mod) => {
            const params = new URLSearchParams();
            if (selectedProfile.loader) params.set('loader', selectedProfile.loader);
            if (selectedProfile.version) params.set('version', selectedProfile.version);
            const r = await fetch(
              `/api/modrinth/project/${encodeURIComponent(mod.project_id)}/version?${params.toString()}`,
            );
            if (!r.ok) return;
            const list = (await r.json()) as Array<{
              version_number?: string;
              version_type?: string;
              game_versions?: string[];
              files?: Array<{ url?: string; filename?: string; primary?: boolean }>;
            }>;
            if (!Array.isArray(list) || list.length === 0) return;
            const latest = list.find((v) => v.version_type === 'release') || list.find((v) => v.version_type !== 'alpha') || list[0];
            const primary = latest?.files?.find((f) => f.primary) || latest?.files?.[0];
            if (!latest?.version_number || !primary?.filename) return;
            const nextLabel = `${latest.version_number}${selectedProfile.version ? ` (${selectedProfile.version})` : ''}`;
            const differs =
              (mod.filename && mod.filename !== primary.filename) ||
              (!mod.filename && mod.versionLabel !== nextLabel);
            if (differs) {
              updatedCount++;
              patches.set(mod.project_id, {
                versionLabel: nextLabel,
                filename: primary.filename,
                downloadUrl: primary.url,
              });
            }
          }),
        );
        if (patches.size > 0) {
          const pid = selectedProfile.id;
          setModsByProfile((prev) => {
            const list = prev[pid] || [];
            return {
              ...prev,
              [pid]: list.map((m) => (patches.has(m.project_id) ? { ...m, ...patches.get(m.project_id) } : m)),
            };
          });
          addLog('MODS', 'AutoUpdate', `Zaktualizowano ${updatedCount} ${updatedCount === 1 ? 'mod' : 'mody'} z Modrinth.`);
        }
        setLastModUpdateCheck(Date.now());
        setLastModUpdateSummary(
          updatedCount > 0
            ? `Zaktualizowano ${updatedCount} ${updatedCount === 1 ? 'mod' : 'mody'}.`
            : `Wszystkie mody (${modsToCheck.length}) są aktualne.`,
        );
      } finally {
        setModUpdateChecking(false);
      }
    },
    [
      activeProfileMods,
      addLog,
      modUpdateChecking,
      selectedProfile.id,
      selectedProfile.loader,
      selectedProfile.version,
      settings.gameDir,
    ],
  );

  // Automatic live mod update check on startup, profile change, and every 15 minutes
  useEffect(() => {
    if (!desktopStateHydrated || settings.autoUpdateMods === false) return;
    if (selectedProfile.loader === 'vanilla') return;
    const initTimer = window.setTimeout(() => {
      void checkModUpdatesNow(true);
    }, 3500);
    const interval = window.setInterval(() => {
      void checkModUpdatesNow(true);
    }, 15 * 60 * 1000);
    return () => {
      window.clearTimeout(initTimer);
      window.clearInterval(interval);
    };
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [desktopStateHydrated, settings.autoUpdateMods, selectedProfile.id, selectedProfile.version, selectedProfile.loader]);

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
          autoUpdateMods: settings.autoUpdateMods !== false,
          classicEscGui: settings.classicEscGui,
          auroraSky: settings.auroraSky,
          auroraStyle: settings.auroraStyle,
          auroraIntensity: settings.auroraIntensity,
          auroraHeight: settings.auroraHeight,
          auroraSpeed: settings.auroraSpeed,
          killAnimation: settings.killAnimation,
          genieAnimations: settings.enable3DTransitions,
          jumpCirclesEnabled: settings.jumpCirclesEnabled,
          jumpCircleStyle: settings.jumpCircleStyle,
          jumpCircleSize: settings.jumpCircleSize,
          jumpCircleDuration: settings.jumpCircleDuration,
          targetGlowEffect: settings.targetGlowEffect,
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

  const getTabPlaneClass = (tabId: TabId): string => {
    return tabId === activeTab ? 'view-plane view-plane-active' : 'view-plane view-plane-hidden';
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
    <div
      className={`relative w-screen h-screen overflow-clip flex flex-col bg-[#0b0910] ${bootRootClass} ${
        !settings.enable3DTransitions ? 'no-genie' : ''
      }`}
    >
      {(bootPhase === 'loading' || bootPhase === 'exiting') && (
        <StartupSplash
          phase={bootPhase}
          reducedMotion={!settings.enable3DTransitions}
          onReady={handleSplashReady}
        />
      )}

      {/* Minimalist Architectural Ambient Backdrop */}
      <AmethystBackdrop
        activeTab={activeTab}
        intensity={settings.blackHoleIntensity}
        isLaunching={isLaunching || bootPhase === 'exiting' || bootPhase === 'assembling'}
        auroraSky={settings.auroraSky}
        auroraStyle={settings.auroraStyle}
        auroraIntensity={settings.auroraIntensity}
      />

      {/* Full-Width Frosted Glass Top Navigation Bar */}
      <header className="boot-topbar glass-bar relative z-30 shrink-0 h-16 px-5 md:px-8 flex items-center justify-between gap-4">
        {/* Left: Bare Transparent Logo + Wordmark */}
        <button
          type="button"
          onClick={() => setActiveTab('play')}
          className="group flex items-center gap-2.5 text-[#f7f5fa] hover:text-white transition-colors whitespace-nowrap shrink-0 cursor-pointer"
        >
          <img
            src={AMETYST_LOGO}
            alt="Ametyst"
            referrerPolicy="no-referrer"
            className="w-7 h-7 object-contain pixelated drop-shadow-[0_0_12px_rgba(196,181,253,0.45)] group-hover:drop-shadow-[0_0_18px_rgba(216,180,254,0.7)] transition-all"
          />
          <span className="flex flex-col items-start leading-none">
            <span
              className="text-[17px] font-semibold tracking-tight text-[#f7f5fa]"
              style={{ fontFamily: 'var(--font-display)' }}
            >
              Ametyst
            </span>
            <span className="text-[9px] font-mono uppercase tracking-[0.26em] text-[#c4b5fd]/80 mt-0.5">
              client
            </span>
          </span>
        </button>

        {/* Center: Flat Underlined Horizontal Tabs (Desktop) */}
        <nav aria-label="Nawigacja główna" className="hidden md:flex items-center h-full gap-1">
          {NAV_ITEMS.map((item) => {
            const isActive = activeTab === item.id;
            return (
              <button
                key={item.id}
                type="button"
                onClick={() => setActiveTab(item.id)}
                className={`nav-morph relative h-full px-4 flex items-center text-[13px] font-medium cursor-pointer whitespace-nowrap shrink-0 focus:outline-none focus-visible:text-white ${
                  isActive
                    ? 'text-[#f7f5fa] font-semibold'
                    : 'text-[#8e859f] hover:text-[#f5f0ff]'
                }`}
              >
                {item.label}
                <span
                  aria-hidden="true"
                  className={`absolute inset-x-3 bottom-0 h-[2px] rounded-t-full bg-[#d8cbff] shadow-[0_0_14px_rgba(196,181,253,0.85)] transition-all duration-200 ${
                    isActive ? 'opacity-100 scale-x-100' : 'opacity-0 scale-x-50'
                  }`}
                />
              </button>
            );
          })}
        </nav>

        {/* Right: Compact Account Switcher */}
        <div className="flex items-center gap-2 shrink-0">
          {account ? (
            <button
              type="button"
              onClick={() => setLoginModalOpen(true)}
              className="flex items-center gap-2.5 pl-1.5 pr-3 py-1 rounded-full bg-white/[0.03] hover:bg-white/[0.08] border border-white/[0.08] hover:border-[#c4b5fd]/40 transition-all cursor-pointer whitespace-nowrap"
            >
              {headAvatarUrl ? (
                <img
                  src={headAvatarUrl}
                  alt={account.name}
                  className="w-6 h-6 rounded-md pixelated bg-[#151021] ring-1 ring-white/10"
                />
              ) : (
                <div className="w-6 h-6 rounded-md bg-[#a78bfa]/25 shrink-0" />
              )}
              <span className="text-[13px] font-medium text-[#f7f5fa] max-w-[120px] truncate">
                {account.name}
              </span>
            </button>
          ) : (
            <button
              type="button"
              onClick={() => setLoginModalOpen(true)}
              className="btn-amethyst flex items-center gap-1.5 px-3.5 py-1.5 rounded-lg text-xs font-semibold cursor-pointer whitespace-nowrap"
            >
              <LogIn className="w-3.5 h-3.5" />
              Zaloguj
            </button>
          )}
        </div>
      </header>

      {/* Main Full-Bleed Open Stage */}
      <main ref={mainRef} className="relative z-10 flex-1 min-h-0 overflow-clip">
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
              onToggleAutoUpdateMods={(next) =>
                setSettings((prev) => ({ ...prev, autoUpdateMods: next }))
              }
              onCheckUpdates={() => void checkModUpdatesNow(false)}
              isCheckingUpdates={modUpdateChecking}
              lastUpdateCheck={lastModUpdateCheck}
              lastUpdateSummary={lastModUpdateSummary}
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
              account={account}
              cosmetics={cosmetics}
              profiles={allProfiles}
              selectedProfile={selectedProfile}
              onChangeCosmetics={setCosmetics}
              onSelectProfile={(p) => {
                setSelectedProfileId(p.id);
                setLaunchError(null);
                addLog('INFO', 'Profile', `Wybrano instancję „${p.name}” (${p.version} ${p.loader}).`);
              }}
              onOpenLogin={() => setLoginModalOpen(true)}
            />
          </section>
      </main>

      {/* Compact Mobile Bottom Navigation */}
      <nav
        aria-label="Nawigacja mobilna"
        className="boot-mobile-bottom md:hidden relative z-20 shrink-0 h-14 px-1 flex items-center justify-around bg-[#0a0712]/78 border-t border-white/[0.08] backdrop-blur-xl"
      >
        {NAV_ITEMS.map((item) => {
          const Icon = item.icon;
          const isActive = activeTab === item.id;
          return (
            <button
              key={item.id}
              type="button"
              onClick={() => setActiveTab(item.id)}
              className={`nav-morph flex flex-col items-center justify-center gap-0.5 px-2 py-1 rounded-lg text-[10px] font-medium cursor-pointer ${
                isActive ? 'text-[#c4b5fd] font-semibold' : 'text-[#8e859f]'
              }`}
            >
              <Icon className="w-4 h-4" />
              <span>{item.label}</span>
            </button>
          );
        })}
      </nav>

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
