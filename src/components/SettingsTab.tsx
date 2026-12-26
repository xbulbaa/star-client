import { useState } from 'react';
import { RotateCcw, Save, Check } from 'lucide-react';
import { FloatingCard3D } from './FloatingCard3D';
import { VoidGuiPreviewCard } from './VoidGuiPreviewCard';
import {
  DEFAULT_SETTINGS,
  type LauncherSettings,
  type LoaderType,
} from '../types/launcher';

interface SettingsTabProps {
  settings: LauncherSettings;
  onChange: (next: LauncherSettings) => void;
  onLog: (level: 'INFO', source: string, message: string) => void;
}

const RESOLUTIONS: Array<{ id: LauncherSettings['resolution']; label: string }> = [
  { id: '1280x720', label: '1280×720' },
  { id: '1920x1080', label: '1920×1080' },
  { id: '2560x1440', label: '2560×1440' },
  { id: 'fullscreen', label: 'Pełny ekran' },
];

const LOADERS: Array<{ id: LoaderType; label: string }> = [
  { id: 'fabric', label: 'Fabric' },
  { id: 'neoforge', label: 'NeoForge' },
  { id: 'forge', label: 'Forge' },
  { id: 'quilt', label: 'Quilt' },
  { id: 'vanilla', label: 'Vanilla' },
];

const INTENSITIES: Array<{ id: LauncherSettings['blackHoleIntensity']; label: string }> = [
  { id: 'low', label: 'Oszczędny' },
  { id: 'balanced', label: 'Zrównoważony' },
  { id: 'ultra', label: 'Pełny' },
];

export function SettingsTab({ settings, onChange, onLog }: SettingsTabProps) {
  const [savedNotice, setSavedNotice] = useState(false);

  const update = <K extends keyof LauncherSettings>(key: K, value: LauncherSettings[K]) => {
    onChange({ ...settings, [key]: value });
  };

  const handleSave = () => {
    setSavedNotice(true);
    onLog(
      'INFO',
      'Settings',
      `Zapisano ustawienia (RAM: ${settings.ramGb} GB, Loader: ${settings.defaultLoader}, FPS Boost: ${settings.enableFpsBoost ? 'ON' : 'OFF'}, Czarna dziura: ${settings.blackHoleIntensity}).`,
    );
    window.setTimeout(() => setSavedNotice(false), 2000);
  };

  const handleReset = () => {
    onChange(DEFAULT_SETTINGS);
    onLog('INFO', 'Settings', 'Przywrócono domyślne ustawienia launchera.');
    setSavedNotice(true);
    window.setTimeout(() => setSavedNotice(false), 2000);
  };

  return (
    <div className="w-full h-full flex justify-center px-5 md:px-10 py-4 overflow-y-auto">
      <div className="w-full max-w-[1160px] my-auto preserve-3d">
        <FloatingCard3D
          enable3D={settings.enable3DTransitions}
          floatVariant="a"
          maxTilt={2.0}
          className="p-6 md:p-8"
        >
          {/* Header */}
          <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 pb-5 border-b border-white/10">
            <div>
              <h1
                className="text-2xl font-bold text-white tracking-tight"
                style={{ fontFamily: 'var(--font-display)' }}
              >
                Ustawienia
              </h1>
              <p className="text-xs text-slate-400 mt-0.5">
                Parametry środowiska JVM, instancji oraz efektów 3D czarnej dziury
              </p>
            </div>
            <div className="flex items-center gap-2 shrink-0">
              <button
                type="button"
                onClick={handleReset}
                className="flex items-center gap-1.5 px-3.5 py-2 rounded-xl bg-white/[0.05] hover:bg-white/[0.1] border border-white/10 text-xs font-medium text-slate-300 transition-colors cursor-pointer whitespace-nowrap"
              >
                <RotateCcw className="w-3.5 h-3.5" />
                Domyślne
              </button>
              <button
                type="button"
                onClick={handleSave}
                className="flex items-center gap-1.5 px-4 py-2 rounded-xl bg-sky-400 hover:bg-sky-300 text-[#030712] text-xs font-semibold transition-colors cursor-pointer whitespace-nowrap"
              >
                {savedNotice ? <Check className="w-3.5 h-3.5" /> : <Save className="w-3.5 h-3.5" />}
                {savedNotice ? 'Zapisano' : 'Zapisz'}
              </button>
            </div>
          </div>

          <div className="grid grid-cols-1 md:grid-cols-2 gap-6 pt-6">
            {/* Left Column: Performance & Game */}
            <div className="space-y-5">
              <div>
                <div className="flex items-center justify-between mb-2">
                  <label htmlFor="ram-slider" className="text-sm font-medium text-white">
                    Alokacja pamięci RAM
                  </label>
                  <span className="text-sm font-mono tabular-nums text-sky-200">
                    {settings.ramGb} GB
                  </span>
                </div>
                <input
                  id="ram-slider"
                  type="range"
                  min={2}
                  max={16}
                  step={1}
                  value={settings.ramGb}
                  onChange={(e) => update('ramGb', Number(e.target.value))}
                  className="cosmic-slider"
                />
                <div className="flex justify-between text-[11px] text-slate-500 mt-1 tabular-nums">
                  <span>2 GB</span>
                  <span className="text-sky-300/80">Zalecane: 4 GB (płynne audio)</span>
                  <span>16 GB</span>
                </div>
              </div>

              <div>
                <span className="block text-sm font-medium text-white mb-2">Rozdzielczość okna</span>
                <div className="grid grid-cols-2 sm:grid-cols-4 gap-1.5">
                  {RESOLUTIONS.map((r) => (
                    <button
                      key={r.id}
                      type="button"
                      onClick={() => update('resolution', r.id)}
                      className={`px-2.5 py-2 rounded-xl text-xs font-medium border transition-colors cursor-pointer whitespace-nowrap ${
                        settings.resolution === r.id
                          ? 'bg-sky-400/18 border-sky-300/50 text-sky-100'
                          : 'bg-white/[0.03] border-white/10 text-slate-400 hover:text-white'
                      }`}
                    >
                      {r.label}
                    </button>
                  ))}
                </div>
              </div>

              <div>
                <span className="block text-sm font-medium text-white mb-2">Domyślny loader modów</span>
                <div className="flex flex-wrap gap-1.5">
                  {LOADERS.map((l) => (
                    <button
                      key={l.id}
                      type="button"
                      onClick={() => update('defaultLoader', l.id)}
                      className={`px-3 py-1.5 rounded-xl text-xs font-medium border transition-colors cursor-pointer whitespace-nowrap ${
                        settings.defaultLoader === l.id
                          ? 'bg-sky-400/18 border-sky-300/50 text-sky-100'
                          : 'bg-white/[0.03] border-white/10 text-slate-400 hover:text-white'
                      }`}
                    >
                      {l.label}
                    </button>
                  ))}
                </div>
              </div>
            </div>

            {/* Right Column: Visuals & Paths */}
            <div className="space-y-5">
              <div>
                <span className="block text-sm font-medium text-white mb-2">
                  Intensywność czarnej dziury
                </span>
                <div className="grid grid-cols-3 gap-1.5">
                  {INTENSITIES.map((item) => (
                    <button
                      key={item.id}
                      type="button"
                      onClick={() => update('blackHoleIntensity', item.id)}
                      className={`px-3 py-2 rounded-xl text-xs font-medium border transition-colors cursor-pointer whitespace-nowrap ${
                        settings.blackHoleIntensity === item.id
                          ? 'bg-sky-400/18 border-sky-300/50 text-sky-100'
                          : 'bg-white/[0.03] border-white/10 text-slate-400 hover:text-white'
                      }`}
                    >
                      {item.label}
                    </button>
                  ))}
                </div>
              </div>

              <div className="space-y-2.5">
                <label className="flex items-center justify-between gap-3 obsidian-sub rounded-xl px-4 py-3 cursor-pointer border border-sky-300/20">
                  <div>
                    <div className="text-sm font-medium text-white flex items-center gap-2">
                      <span>FPS Boost &amp; szybki start</span>
                      <span
                        className={`text-[10px] font-mono px-1.5 py-0.5 rounded-md ${
                          settings.enableFpsBoost
                            ? 'bg-sky-400/20 text-sky-200'
                            : 'bg-white/10 text-slate-400'
                        }`}
                      >
                        {settings.enableFpsBoost ? 'ON' : 'OFF'}
                      </span>
                    </div>
                    <div className="text-xs text-slate-400">
                      14 modów FPS (Sodium, Extra, Reese&apos;s, Lithium, FerriteCore, ModernFix, C2ME, EntityCulling, MoreCulling, BadOptimizations, ImmediatelyFast, Krypton, Dynamic FPS, Cloth Config) + auto Mod Menu + fix audio
                    </div>
                  </div>
                  <input
                    type="checkbox"
                    checked={settings.enableFpsBoost}
                    onChange={(e) => update('enableFpsBoost', e.target.checked)}
                    className="w-4 h-4 accent-sky-400 cursor-pointer shrink-0"
                  />
                </label>

                <label className="flex items-center justify-between gap-3 obsidian-sub rounded-xl px-4 py-3 cursor-pointer">
                  <div>
                    <div className="text-sm font-medium text-white">Animacje 3D zakładek</div>
                    <div className="text-xs text-slate-400">
                      Pływające panele i przestrzenne przejścia
                    </div>
                  </div>
                  <input
                    type="checkbox"
                    checked={settings.enable3DTransitions}
                    onChange={(e) => update('enable3DTransitions', e.target.checked)}
                    className="w-4 h-4 accent-sky-400 cursor-pointer shrink-0"
                  />
                </label>

                <label className="flex items-center justify-between gap-3 obsidian-sub rounded-xl px-4 py-3 cursor-pointer">
                  <div>
                    <div className="text-sm font-medium text-white">Auto-przejście do logów</div>
                    <div className="text-xs text-slate-400">
                      Otwórz konsolę po kliknięciu Graj
                    </div>
                  </div>
                  <input
                    type="checkbox"
                    checked={settings.autoSwitchLogs}
                    onChange={(e) => update('autoSwitchLogs', e.target.checked)}
                    className="w-4 h-4 accent-sky-400 cursor-pointer shrink-0"
                  />
                </label>
              </div>
            </div>
          </div>

          {/* Bottom Full-Width Inputs */}
          <div className="grid grid-cols-1 md:grid-cols-2 gap-4 pt-6 mt-6 border-t border-white/10">
            <div>
              <label htmlFor="jvm-args" className="block text-xs font-medium text-slate-300 mb-1.5">
                Argumenty JVM
              </label>
              <input
                id="jvm-args"
                type="text"
                value={settings.jvmArgs}
                onChange={(e) => update('jvmArgs', e.target.value)}
                className="w-full px-3 py-2 rounded-xl bg-black/45 border border-white/12 text-xs text-slate-100 font-mono focus:outline-none focus:border-sky-300/65"
              />
            </div>

            <div>
              <label htmlFor="game-dir" className="block text-xs font-medium text-slate-300 mb-1.5">
                Katalog instancji
              </label>
              <input
                id="game-dir"
                type="text"
                value={settings.gameDir}
                onChange={(e) => update('gameDir', e.target.value)}
                className="w-full px-3 py-2 rounded-xl bg-black/45 border border-white/12 text-xs text-slate-100 font-mono focus:outline-none focus:border-sky-300/65"
              />
            </div>
          </div>

          <VoidGuiPreviewCard
            enabled={settings.enableVoidGui}
            onToggle={(next) => update('enableVoidGui', next)}
            onLog={onLog}
          />
        </FloatingCard3D>
      </div>
    </div>
  );
}
