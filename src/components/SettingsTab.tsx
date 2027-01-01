import { useState } from 'react';
import { RotateCcw, Save, Check } from 'lucide-react';
import { VoidGuiPreviewCard } from './VoidGuiPreviewCard';
import {
  DEFAULT_SETTINGS,
  JUMP_CIRCLE_PRESETS,
  KILL_ANIMATION_PRESETS,
  TARGET_GLOW_PRESETS,
  type CosmeticState,
  type GameProfile,
  type LauncherSettings,
  type LoaderType,
  type MinecraftAccount,
} from '../types/launcher';

interface SettingsTabProps {
  settings: LauncherSettings;
  onChange: (next: LauncherSettings) => void;
  onLog: (level: 'INFO' | 'WARN', source: string, message: string) => void;
  account: MinecraftAccount | null;
  cosmetics: CosmeticState;
  profiles: GameProfile[];
  selectedProfile: GameProfile;
  onChangeCosmetics: (next: CosmeticState) => void;
  onSelectProfile: (profile: GameProfile) => void;
  onOpenLogin: () => void;
}

type SettingsSection = 'general' | 'appearance' | 'jvm' | 'client';

const SECTIONS: Array<{ id: SettingsSection; label: string }> = [
  { id: 'general', label: 'Ogólne' },
  { id: 'appearance', label: 'Wygląd i animacje' },
  { id: 'jvm', label: 'JVM i katalog' },
  { id: 'client', label: 'Mod kliencki' },
];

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
  { id: 'low', label: 'Minimalne' },
  { id: 'balanced', label: 'Standard' },
  { id: 'ultra', label: 'Pełne' },
];

export function SettingsTab({
  settings,
  onChange,
  onLog,
  account,
  cosmetics,
  profiles,
  selectedProfile,
  onChangeCosmetics,
  onSelectProfile,
  onOpenLogin,
}: SettingsTabProps) {
  const [section, setSection] = useState<SettingsSection>('general');
  const [savedNotice, setSavedNotice] = useState(false);

  const update = <K extends keyof LauncherSettings>(key: K, value: LauncherSettings[K]) => {
    onChange({ ...settings, [key]: value });
  };

  const handleSave = () => {
    setSavedNotice(true);
    onLog(
      'INFO',
      'Settings',
      `Zapisano ustawienia (RAM: ${settings.ramGb} GB, Loader: ${settings.defaultLoader}, FPS Boost: ${settings.enableFpsBoost ? 'ON' : 'OFF'}, Tło: ${settings.blackHoleIntensity}).`,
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
    <div className="w-full h-full flex flex-col md:flex-row overflow-y-auto md:overflow-hidden">
      {/* Left Section Navigation Column (Frosted Glass) */}
      <aside className="md:w-60 shrink-0 border-b md:border-b-0 md:border-r border-white/[0.08] glass-drawer px-5 py-6 flex flex-col justify-between gap-6">
        <div className="space-y-5">
          <h1
            className="text-xl font-semibold text-[#f7f5fa] px-2"
            style={{ fontFamily: 'var(--font-display)' }}
          >
            Ustawienia
          </h1>
          <nav aria-label="Sekcje ustawień" className="flex md:flex-col gap-1 overflow-x-auto">
            {SECTIONS.map((s) => {
              const active = section === s.id;
              return (
                <button
                  key={s.id}
                  type="button"
                  onClick={() => setSection(s.id)}
                  className={`relative px-3 py-2 rounded-lg text-left text-[13px] font-medium transition-colors cursor-pointer whitespace-nowrap ${
                    active
                      ? 'text-[#f7f5fa] bg-white/[0.04]'
                      : 'text-[#8e859f] hover:text-[#dfd8ec] hover:bg-white/[0.02]'
                  }`}
                >
                  {active && (
                    <span
                      aria-hidden="true"
                      className="hidden md:block absolute left-0 top-2 bottom-2 w-[2px] rounded-full bg-[#c4b5fd] shadow-[0_0_8px_rgba(196,181,253,0.85)]"
                    />
                  )}
                  {s.label}
                </button>
              );
            })}
          </nav>
        </div>

        <div className="hidden md:flex flex-col gap-2 pt-4 border-t border-white/[0.06]">
          <button
            type="button"
            onClick={handleSave}
            className="btn-amethyst w-full h-9 rounded-lg text-xs font-semibold flex items-center justify-center gap-1.5 cursor-pointer"
          >
            {savedNotice ? <Check className="w-3.5 h-3.5" /> : <Save className="w-3.5 h-3.5" />}
            {savedNotice ? 'Zapisano' : 'Zapisz zmiany'}
          </button>
          <button
            type="button"
            onClick={handleReset}
            className="w-full h-9 rounded-lg border border-white/[0.1] hover:bg-white/[0.05] text-[#b4abc6] hover:text-white text-xs font-medium flex items-center justify-center gap-1.5 transition-colors cursor-pointer"
          >
            <RotateCcw className="w-3.5 h-3.5" />
            Przywróć domyślne
          </button>
        </div>
      </aside>

      {/* Right Frosted Hairline Setting Rows */}
      <section className="flex-1 md:overflow-y-auto px-6 md:px-12 py-8 bg-[#090710]/46 backdrop-blur-xl">
        <div key={section} className={`soft-view-in ${section === 'client' ? 'max-w-5xl' : 'max-w-2xl'}`}>
          {section === 'general' && (
            <div className="divide-y divide-white/[0.06]">
              <div className="pb-5">
                <h2 className="text-lg font-semibold text-[#f7f5fa]" style={{ fontFamily: 'var(--font-display)' }}>
                  Ogólne
                </h2>
                <p className="text-xs text-[#786f88] mt-1">
                  Podstawowe parametry pamięci, obrazu i domyślnego loadera.
                </p>
              </div>

              <div className="py-5 flex flex-col sm:flex-row sm:items-center justify-between gap-4">
                <div>
                  <div className="text-sm font-medium text-[#f7f5fa]">Alokacja RAM</div>
                  <div className="text-xs text-[#786f88] mt-0.5">Zalecane: 4 GB dla płynnego audio.</div>
                </div>
                <div className="flex items-center gap-4 sm:w-64 shrink-0">
                  <input
                    id="ram-slider"
                    type="range"
                    min={2}
                    max={16}
                    step={1}
                    value={settings.ramGb}
                    onChange={(e) => update('ramGb', Number(e.target.value))}
                    className="cosmic-slider flex-1"
                  />
                  <span className="font-mono text-sm text-[#c4b5fd] w-12 text-right tabular-nums">
                    {settings.ramGb} GB
                  </span>
                </div>
              </div>

              <div className="py-5 flex flex-col sm:flex-row sm:items-center justify-between gap-4">
                <div>
                  <div className="text-sm font-medium text-[#f7f5fa]">Rozdzielczość okna</div>
                  <div className="text-xs text-[#786f88] mt-0.5">Domyślny rozmiar okna gry.</div>
                </div>
                <div className="flex flex-wrap gap-4">
                  {RESOLUTIONS.map((r) => (
                    <button
                      key={r.id}
                      type="button"
                      onClick={() => update('resolution', r.id)}
                      className={`pb-0.5 text-xs border-b transition-colors cursor-pointer whitespace-nowrap ${
                        settings.resolution === r.id
                          ? 'text-[#f7f5fa] border-[#c4b5fd] font-medium'
                          : 'border-transparent text-[#8e859f] hover:text-white'
                      }`}
                    >
                      {r.label}
                    </button>
                  ))}
                </div>
              </div>

              <div className="py-5 flex flex-col sm:flex-row sm:items-center justify-between gap-4">
                <div>
                  <div className="text-sm font-medium text-[#f7f5fa]">Domyślny loader</div>
                  <div className="text-xs text-[#786f88] mt-0.5">Używany przy tworzeniu nowych profili.</div>
                </div>
                <div className="flex flex-wrap gap-4">
                  {LOADERS.map((l) => (
                    <button
                      key={l.id}
                      type="button"
                      onClick={() => update('defaultLoader', l.id)}
                      className={`pb-0.5 text-xs border-b transition-colors cursor-pointer whitespace-nowrap ${
                        settings.defaultLoader === l.id
                          ? 'text-[#f7f5fa] border-[#c4b5fd] font-medium'
                          : 'border-transparent text-[#8e859f] hover:text-white'
                      }`}
                    >
                      {l.label}
                    </button>
                  ))}
                </div>
              </div>

              <label className="py-5 flex items-center justify-between gap-6 cursor-pointer">
                <div>
                  <div className="text-sm font-medium text-[#f7f5fa] flex items-center gap-2">
                    FPS Boost &amp; szybki start
                    <span className="font-mono text-[10px] text-[#c4b5fd]">
                      {settings.enableFpsBoost ? 'ON' : 'OFF'}
                    </span>
                  </div>
                  <div className="text-xs text-[#786f88] mt-0.5 max-w-md">
                    14 modów FPS (Sodium, Extra, Reese&apos;s, Lithium, FerriteCore, ModernFix, EntityCulling, MoreCulling, BadOptimizations, ImmediatelyFast, Krypton, Dynamic FPS, Cloth Config) + fabryczne Mod Menu i In-Game Account Switcher + flagi G1GC.
                  </div>
                </div>
                <input
                  type="checkbox"
                  checked={settings.enableFpsBoost}
                  onChange={(e) => update('enableFpsBoost', e.target.checked)}
                  className="w-4 h-4 accent-[#c4b5fd] cursor-pointer shrink-0"
                />
              </label>

              <label className="py-5 flex items-center justify-between gap-6 cursor-pointer">
                <div>
                  <div className="text-sm font-medium text-[#f7f5fa] flex items-center gap-2">
                    Auto-aktualizacja modów
                    <span className="font-mono text-[10px] text-[#c4b5fd]">
                      {settings.autoUpdateMods !== false ? 'ON' : 'OFF'}
                    </span>
                  </div>
                  <div className="text-xs text-[#786f88] mt-0.5 max-w-md">
                    Automatycznie sprawdza Modrinth (SHA-1) co 15 min i przed uruchomieniem gry, pobierając najnowsze stabilne wersje modów.
                  </div>
                </div>
                <input
                  type="checkbox"
                  checked={settings.autoUpdateMods !== false}
                  onChange={(e) => update('autoUpdateMods', e.target.checked)}
                  className="w-4 h-4 accent-[#c4b5fd] cursor-pointer shrink-0"
                />
              </label>

              <label className="py-5 flex items-center justify-between gap-6 cursor-pointer">
                <div>
                  <div className="text-sm font-medium text-[#f7f5fa] flex items-center gap-2">
                    Styl menu ESC
                    <span className="font-mono text-[10px] text-[#c4b5fd]">
                      {settings.classicEscGui ? 'KLASYCZNE' : 'AMETYST'}
                    </span>
                  </div>
                  <div className="text-xs text-[#786f88] mt-0.5">
                    Przełączaj między kompaktowym ESC Ametyst (5 przycisków, z menu Ametyst) a klasycznym Minecrafta.
                  </div>
                </div>
                <input
                  type="checkbox"
                  checked={settings.classicEscGui}
                  onChange={(e) => update('classicEscGui', e.target.checked)}
                  className="w-4 h-4 accent-[#c4b5fd] cursor-pointer shrink-0"
                />
              </label>

              <label className="py-5 flex items-center justify-between gap-6 cursor-pointer">
                <div>
                  <div className="text-sm font-medium text-[#f7f5fa]">Auto-przejście do logów</div>
                  <div className="text-xs text-[#786f88] mt-0.5">Otwórz konsolę od razu po kliknięciu Graj.</div>
                </div>
                <input
                  type="checkbox"
                  checked={settings.autoSwitchLogs}
                  onChange={(e) => update('autoSwitchLogs', e.target.checked)}
                  className="w-4 h-4 accent-[#c4b5fd] cursor-pointer shrink-0"
                />
              </label>
            </div>
          )}

          {section === 'appearance' && (
            <div className="divide-y divide-white/[0.06]">
              <div className="pb-5">
                <h2 className="text-lg font-semibold text-[#f7f5fa]" style={{ fontFamily: 'var(--font-display)' }}>
                  Wygląd i animacje
                </h2>
                <p className="text-xs text-[#786f88] mt-1">
                  Kontrola oświetlenia tła oraz animacji interfejsu Ametyst.
                </p>
              </div>

              <div className="py-5 flex flex-col sm:flex-row sm:items-center justify-between gap-4">
                <div>
                  <div className="text-sm font-medium text-[#f7f5fa]">Poświata tła</div>
                  <div className="text-xs text-[#786f88] mt-0.5">Natężenie ametystowego światła za panelem.</div>
                </div>
                <div className="flex gap-4">
                  {INTENSITIES.map((item) => (
                    <button
                      key={item.id}
                      type="button"
                      onClick={() => update('blackHoleIntensity', item.id)}
                      className={`pb-0.5 text-xs border-b transition-colors cursor-pointer whitespace-nowrap ${
                        settings.blackHoleIntensity === item.id
                          ? 'text-[#f7f5fa] border-[#c4b5fd] font-medium'
                          : 'border-transparent text-[#8e859f] hover:text-white'
                      }`}
                    >
                      {item.label}
                    </button>
                  ))}
                </div>
              </div>

              <label className="py-5 flex items-center justify-between gap-6 cursor-pointer">
                <div>
                  <div className="text-sm font-medium text-[#f7f5fa]">Niebo zorzy (fioletowo-zielone)</div>
                  <div className="text-xs text-[#786f88] mt-0.5">Delikatna zorza polarna nad launcherem i w menu gry.</div>
                </div>
                <input
                  type="checkbox"
                  checked={settings.auroraSky}
                  onChange={(e) => update('auroraSky', e.target.checked)}
                  className="w-4 h-4 accent-[#6ee7b7] cursor-pointer shrink-0"
                />
              </label>

              <div className="py-5 flex flex-col gap-3">
                <div>
                  <div className="text-sm font-medium text-[#f7f5fa]">Animacja zabójstwa</div>
                  <div className="text-xs text-[#786f88] mt-0.5">Efekt wyświetlany po eliminacji celu (również w menu Ametyst).</div>
                </div>
                <div className="flex flex-wrap gap-4">
                  {KILL_ANIMATION_PRESETS.map((preset) => (
                    <button
                      key={preset.id}
                      type="button"
                      onClick={() => update('killAnimation', preset.id)}
                      className={`pb-0.5 text-xs border-b transition-colors cursor-pointer whitespace-nowrap ${
                        settings.killAnimation === preset.id
                          ? 'text-[#f7f5fa] border-[#6ee7b7] font-medium'
                          : 'border-transparent text-[#8e859f] hover:text-white'
                      }`}
                    >
                      {preset.label}
                    </button>
                  ))}
                </div>
              </div>

              <label className="py-5 flex items-center justify-between gap-6 cursor-pointer">
                <div>
                  <div className="text-sm font-medium text-[#f7f5fa]">Kółka po skoku (Jump Circles)</div>
                  <div className="text-xs text-[#786f88] mt-0.5">Rozszerzający się pierścień na ziemi po każdym skoku (edycja: Ametyst → PvP).</div>
                </div>
                <input
                  type="checkbox"
                  checked={settings.jumpCirclesEnabled}
                  onChange={(e) => update('jumpCirclesEnabled', e.target.checked)}
                  className="w-4 h-4 accent-[#c4b5fd] cursor-pointer shrink-0"
                />
              </label>

              {settings.jumpCirclesEnabled && (
                <div className="py-4 flex flex-wrap gap-4">
                  {JUMP_CIRCLE_PRESETS.map((jc) => (
                    <button
                      key={jc.id}
                      type="button"
                      onClick={() => update('jumpCircleStyle', jc.id)}
                      className={`pb-0.5 text-xs border-b transition-colors cursor-pointer whitespace-nowrap ${
                        settings.jumpCircleStyle === jc.id
                          ? 'text-[#f7f5fa] border-[#c4b5fd] font-medium'
                          : 'border-transparent text-[#8e859f] hover:text-white'
                      }`}
                    >
                      {jc.label}
                    </button>
                  ))}
                </div>
              )}

              <div className="py-5 flex flex-col gap-3">
                <div>
                  <div className="text-sm font-medium text-[#f7f5fa]">Efekt wokół trafionego gracza (Target Glow)</div>
                  <div className="text-xs text-[#786f88] mt-0.5">Ptaki, karty, wiatr, pył, płomienie i więcej (pełny podgląd: Ametyst → Wizualne).</div>
                </div>
                <div className="flex flex-wrap gap-4">
                  {TARGET_GLOW_PRESETS.map((tg) => (
                    <button
                      key={tg.id}
                      type="button"
                      onClick={() => update('targetGlowEffect', tg.id)}
                      className={`pb-0.5 text-xs border-b transition-colors cursor-pointer whitespace-nowrap ${
                        settings.targetGlowEffect === tg.id
                          ? 'text-[#f7f5fa] border-[#6ee7b7] font-medium'
                          : 'border-transparent text-[#8e859f] hover:text-white'
                      }`}
                    >
                      {tg.label}
                    </button>
                  ))}
                </div>
              </div>

              <label className="py-5 flex items-center justify-between gap-6 cursor-pointer">
                <div>
                  <div className="text-sm font-medium text-[#f7f5fa]">Animacje okien (macOS Genie)</div>
                  <div className="text-xs text-[#786f88] mt-0.5">Efekt zasysania i wysuwania przy wchodzeniu do każdego GUI oraz na starcie.</div>
                </div>
                <input
                  type="checkbox"
                  checked={settings.enable3DTransitions}
                  onChange={(e) => update('enable3DTransitions', e.target.checked)}
                  className="w-4 h-4 accent-[#c4b5fd] cursor-pointer shrink-0"
                />
              </label>
            </div>
          )}

          {section === 'jvm' && (
            <div className="divide-y divide-white/[0.06]">
              <div className="pb-5">
                <h2 className="text-lg font-semibold text-[#f7f5fa]" style={{ fontFamily: 'var(--font-display)' }}>
                  JVM i katalog
                </h2>
                <p className="text-xs text-[#786f88] mt-1">
                  Argumenty maszyny wirtualnej Java i ścieżka zapisu instancji.
                </p>
              </div>

              <div className="py-5 space-y-2">
                <label htmlFor="jvm-args" className="block text-sm font-medium text-[#f7f5fa]">
                  Argumenty JVM
                </label>
                <input
                  id="jvm-args"
                  type="text"
                  value={settings.jvmArgs}
                  onChange={(e) => update('jvmArgs', e.target.value)}
                  className="w-full px-0 py-2 bg-transparent border-0 border-b border-white/[0.12] text-xs text-[#f7f5fa] font-mono focus:outline-none focus:border-[#c4b5fd] transition-colors"
                />
              </div>

              <div className="py-5 space-y-2">
                <label htmlFor="game-dir" className="block text-sm font-medium text-[#f7f5fa]">
                  Katalog instancji
                </label>
                <input
                  id="game-dir"
                  type="text"
                  value={settings.gameDir}
                  onChange={(e) => update('gameDir', e.target.value)}
                  className="w-full px-0 py-2 bg-transparent border-0 border-b border-white/[0.12] text-xs text-[#f7f5fa] font-mono focus:outline-none focus:border-[#c4b5fd] transition-colors"
                />
              </div>
            </div>
          )}

          {section === 'client' && (
            <VoidGuiPreviewCard
              enabled={settings.enableVoidGui}
              classicEscGui={settings.classicEscGui}
              fpsBoostEnabled={settings.enableFpsBoost}
              onToggle={(next) => update('enableVoidGui', next)}
              onToggleClassicEscGui={(next) => update('classicEscGui', next)}
              onToggleFpsBoost={(next) => update('enableFpsBoost', next)}
              onLog={onLog}
              account={account}
              cosmetics={cosmetics}
              settings={settings}
              profiles={profiles}
              selectedProfile={selectedProfile}
              onChangeCosmetics={onChangeCosmetics}
              onChangeSettings={onChange}
              onSelectProfile={onSelectProfile}
              onOpenLogin={onOpenLogin}
            />
          )}

          {/* Mobile save/reset footer */}
          <div className="flex md:hidden items-center gap-2 pt-8">
            <button
              type="button"
              onClick={handleSave}
              className="btn-amethyst flex-1 h-10 rounded-lg text-xs font-semibold flex items-center justify-center gap-1.5"
            >
              {savedNotice ? <Check className="w-3.5 h-3.5" /> : <Save className="w-3.5 h-3.5" />}
              {savedNotice ? 'Zapisano' : 'Zapisz'}
            </button>
            <button
              type="button"
              onClick={handleReset}
              className="h-10 px-4 rounded-lg border border-white/[0.1] text-[#9c94ab] text-xs font-medium"
            >
              Domyślne
            </button>
          </div>
        </div>
      </section>
    </div>
  );
}
