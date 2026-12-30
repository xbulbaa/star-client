import { useEffect, useState } from 'react';
import {
  X,
  Loader2,
  LogIn,
  LogOut,
  User,
  CheckCircle2,
  AlertCircle,
  ShieldCheck,
} from 'lucide-react';
import type { MinecraftAccount } from '../types/launcher';

const AMETYST_LOGO = '/assets/aistudio/ametyst_logo.png';

interface MicrosoftLoginModalProps {
  isOpen: boolean;
  currentAccount: MinecraftAccount | null;
  headAvatarUrl: string | null;
  onClose: () => void;
  onLoginSuccess: (account: MinecraftAccount) => void;
  onLogout: () => void;
  onLog: (level: 'INFO' | 'WARN' | 'ERROR', source: string, message: string) => void;
}

const QUICK_NICKS = ['Notch', 'MumboJumbo', 'Grian', 'Dream'];
const VALID_NICK_RE = /^[a-zA-Z0-9_]{3,16}$/;

export function MicrosoftLoginModal({
  isOpen,
  currentAccount,
  headAvatarUrl,
  onClose,
  onLoginSuccess,
  onLogout,
  onLog,
}: MicrosoftLoginModalProps) {
  const [username, setUsername] = useState('');
  const [loading, setLoading] = useState(false);
  const [statusText, setStatusText] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  const isDesktop = typeof window !== 'undefined' && Boolean(window.singularityDesktop?.isDesktop);

  useEffect(() => {
    if (!isOpen) return;
    const onKey = (e: KeyboardEvent) => {
      if (e.key === 'Escape' && !loading) onClose();
    };
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, [isOpen, loading, onClose]);

  if (!isOpen) return null;

  const handleDesktopOAuth = async () => {
    if (!window.singularityDesktop) return;
    setLoading(true);
    setError(null);
    setStatusText('Oczekiwanie na logowanie w oknie Microsoft...');
    onLog('INFO', 'Auth', 'Otwieranie okna logowania Microsoft (OAuth)...');
    try {
      const account = await window.singularityDesktop.loginMicrosoft();
      onLog('INFO', 'Auth', `Zalogowano przez Microsoft jako ${account.name}.`);
      onLoginSuccess(account);
      setStatusText(null);
      onClose();
    } catch (err) {
      const msg =
        err instanceof Error
          ? err.message
          : 'Anulowano lub nie udało się zalogować przez Microsoft.';
      setError(msg);
      setStatusText(null);
      onLog('ERROR', 'Auth', msg);
    } finally {
      setLoading(false);
    }
  };

  const submitLogin = async (targetName: string) => {
    const clean = targetName.trim();
    if (!VALID_NICK_RE.test(clean)) {
      setError('Nick Minecraft musi mieć 3–16 znaków (litery, cyfry lub podkreślenie _).');
      return;
    }

    setLoading(true);
    setError(null);
    setStatusText(`Sprawdzanie konta Mojang dla „${clean}”...`);
    onLog('INFO', 'Auth', `Weryfikacja konta Mojang dla „${clean}”...`);

    try {
      const res = await fetch(`/api/minecraft/profile/${encodeURIComponent(clean)}`);
      const data = await res.json();

      if (!res.ok) {
        const msg =
          res.status === 404
            ? `Nie znaleziono konta Minecraft o nicku „${clean}”. Sprawdź pisownię.`
            : res.status === 429
              ? 'Zbyt wiele zapytań do serwerów Mojang. Spróbuj za chwilę.'
              : data?.error || 'Nie udało się pobrać profilu Minecraft.';
        setError(msg);
        setStatusText(null);
        onLog('ERROR', 'Auth', msg);
        setLoading(false);
        return;
      }

      const account: MinecraftAccount = {
        id: data.id,
        name: data.name,
        model: data.model === 'slim' ? 'slim' : 'classic',
        skinUrl: data.skinUrl || null,
        capeUrl: data.capeUrl || null,
        authMethod: 'microsoft',
        loggedInAt: Date.now(),
      };

      onLog(
        'INFO',
        'Auth',
        `Zweryfikowano profil ${account.name} (model: ${account.model === 'slim' ? 'Slim' : 'Classic'}).`,
      );
      onLoginSuccess(account);
      setLoading(false);
      setStatusText(null);
      setUsername('');
      onClose();
    } catch {
      const msg = 'Brak połączenia z serwerem autoryzacji Mojang.';
      setError(msg);
      setStatusText(null);
      onLog('ERROR', 'Auth', msg);
      setLoading(false);
    }
  };

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-[#05030a]/72 backdrop-blur-md"
      role="dialog"
      aria-modal="true"
      aria-labelledby="ms-login-title"
      onClick={() => {
        if (!loading) onClose();
      }}
    >
      <div
        className="soft-view-in obsidian-panel relative w-full max-w-[420px] rounded-2xl overflow-hidden"
        onClick={(e) => e.stopPropagation()}
      >
        {/* Top ambient amethyst light wash */}
        <div
          aria-hidden="true"
          className="pointer-events-none absolute inset-x-0 top-0 h-36"
          style={{
            background:
              'radial-gradient(75% 100% at 50% 0%, rgba(196, 181, 253, 0.18) 0%, rgba(139, 92, 246, 0.05) 55%, transparent 100%)',
          }}
        />

        {/* Top Header */}
        <div className="relative px-6 pt-6 pb-5 border-b border-white/[0.07]">
          <button
            type="button"
            onClick={onClose}
            disabled={loading}
            className="absolute top-4 right-4 w-8 h-8 inline-flex items-center justify-center rounded-full text-[#a39ab5] hover:text-white hover:bg-white/[0.08] disabled:opacity-40 transition-colors cursor-pointer"
            aria-label="Zamknij okno logowania"
          >
            <X className="w-4 h-4" />
          </button>

          {/* Dual Brand Lockup: Microsoft × Ametyst */}
          <div className="flex items-center gap-3 mb-4">
            <div className="w-9 h-9 rounded-xl bg-white/[0.05] border border-white/[0.1] flex items-center justify-center shrink-0">
              <div className="grid grid-cols-2 gap-[2px] w-4 h-4" aria-hidden="true">
                <span className="bg-[#f25022] rounded-[1px]" />
                <span className="bg-[#7fba00] rounded-[1px]" />
                <span className="bg-[#00a4ef] rounded-[1px]" />
                <span className="bg-[#ffb900] rounded-[1px]" />
              </div>
            </div>
            <span className="text-xs text-white/30 font-light" aria-hidden="true">×</span>
            <div className="w-9 h-9 rounded-xl bg-[#c4b5fd]/[0.1] border border-[#c4b5fd]/25 flex items-center justify-center shrink-0">
              <img
                src={AMETYST_LOGO}
                alt="Ametyst"
                className="w-5 h-5 object-contain pixelated drop-shadow-[0_0_8px_rgba(196,181,253,0.65)]"
              />
            </div>
          </div>

          <h2
            id="ms-login-title"
            className="text-xl font-semibold text-[#faf8ff] tracking-tight"
            style={{ fontFamily: 'var(--font-display)' }}
          >
            Konto Microsoft
          </h2>
          <p className="text-xs text-[#aba2be] mt-1 leading-relaxed">
            {isDesktop
              ? 'Bezpieczne logowanie Xbox Live / Microsoft OAuth.'
              : 'Zweryfikuj swój oficjalny profil Mojang, aby pobrać skin i pelerynę.'}
          </p>
        </div>

        <div className="relative px-6 py-5 space-y-5">
          {/* Active Connected Account Card */}
          {currentAccount && (
            <div className="p-3.5 rounded-xl bg-gradient-to-r from-[#c4b5fd]/[0.12] to-white/[0.03] border border-[#c4b5fd]/28 flex items-center gap-3.5">
              <div className="relative shrink-0">
                {headAvatarUrl ? (
                  <img
                    src={headAvatarUrl}
                    alt={currentAccount.name}
                    className="w-12 h-12 rounded-xl pixelated bg-[#0d0917] ring-1 ring-[#d8cbff]/40 shadow-[0_6px_20px_rgba(167,139,250,0.28)]"
                  />
                ) : (
                  <div className="w-12 h-12 rounded-xl bg-[#a78bfa]/25 ring-1 ring-[#d8cbff]/30" />
                )}
                <span
                  aria-hidden="true"
                  className="absolute -bottom-1 -right-1 w-4 h-4 rounded-full bg-[#130e1e] flex items-center justify-center"
                >
                  <CheckCircle2 className="w-3.5 h-3.5 text-[#d8cbff]" />
                </span>
              </div>

              <div className="min-w-0 flex-1">
                <div className="text-[15px] font-semibold text-[#faf8ff] truncate">
                  {currentAccount.name}
                </div>
                <div className="flex items-center gap-2 text-[11px] font-mono text-[#aba2be] mt-0.5 tabular-nums">
                  <span>{currentAccount.model === 'slim' ? 'Slim' : 'Classic'}</span>
                  <span className="text-white/20">·</span>
                  <span className="truncate">{currentAccount.id.slice(0, 8)}…</span>
                </div>
              </div>

              <button
                type="button"
                onClick={() => {
                  onLogout();
                  onClose();
                }}
                className="flex items-center gap-1.5 px-3 py-1.5 rounded-full bg-rose-400/[0.1] hover:bg-rose-400/[0.2] border border-rose-300/[0.2] text-xs font-medium text-rose-100/90 transition-all cursor-pointer whitespace-nowrap shrink-0"
              >
                <LogOut className="w-3.5 h-3.5" />
                Wyloguj
              </button>
            </div>
          )}

          {/* Native Electron OAuth Flow */}
          {isDesktop && (
            <div className="space-y-3">
              <button
                type="button"
                disabled={loading}
                onClick={handleDesktopOAuth}
                className="btn-amethyst w-full h-11 flex items-center justify-center gap-2.5 px-4 rounded-xl disabled:opacity-60 font-semibold text-sm cursor-pointer whitespace-nowrap"
                style={{ fontFamily: 'var(--font-display)' }}
              >
                {loading ? <Loader2 className="w-4 h-4 animate-spin" /> : <LogIn className="w-4 h-4" />}
                {currentAccount ? 'Zmień konto Microsoft' : 'Kontynuuj przez Microsoft'}
              </button>
              <p className="text-[11px] text-[#9c92b0] text-center leading-relaxed">
                Sesja jest szyfrowana i zapisywana lokalnie — nie musisz logować się ponownie przy starcie.
              </p>
            </div>
          )}

          {/* Browser Mojang Profile Verification Form */}
          {!isDesktop && (
            <form
              onSubmit={(e) => {
                e.preventDefault();
                submitLogin(username);
              }}
              className="space-y-4"
            >
              <div className="space-y-1.5">
                <label htmlFor="mc-nick" className="block text-xs font-medium text-[#e4ddf2]">
                  Nazwa użytkownika Minecraft / Xbox
                </label>
                <div className="relative group">
                  <User className="w-4 h-4 text-[#8d82a3] group-focus-within:text-[#d8cbff] transition-colors absolute left-0 top-1/2 -translate-y-1/2 pointer-events-none" />
                  <input
                    id="mc-nick"
                    type="text"
                    value={username}
                    onChange={(e) => {
                      setUsername(e.target.value);
                      if (error) setError(null);
                    }}
                    placeholder="np. TwójNickMC"
                    maxLength={16}
                    autoFocus
                    disabled={loading}
                    className="w-full h-10 pl-7 pr-2 bg-transparent border-0 border-b border-white/[0.14] text-sm text-[#faf8ff] placeholder:text-[#756b89] focus:outline-none focus:border-[#c4b5fd] disabled:opacity-60 transition-colors"
                  />
                </div>
              </div>

              {statusText && (
                <div className="flex items-center gap-2.5 text-xs text-[#efe8ff] bg-[#c4b5fd]/[0.1] border border-[#c4b5fd]/28 rounded-xl px-3.5 py-2.5">
                  <Loader2 className="w-3.5 h-3.5 animate-spin shrink-0 text-[#d8cbff]" />
                  <span>{statusText}</span>
                </div>
              )}

              {error && (
                <div className="flex items-start gap-2.5 text-xs text-red-100 bg-red-950/55 border border-red-400/35 rounded-xl px-3.5 py-2.5">
                  <AlertCircle className="w-3.5 h-3.5 text-red-300 shrink-0 mt-0.5" />
                  <span>{error}</span>
                </div>
              )}

              <button
                type="submit"
                disabled={loading || username.trim().length === 0}
                className="btn-amethyst w-full h-11 flex items-center justify-center gap-2 px-4 rounded-xl disabled:opacity-50 font-semibold text-sm cursor-pointer whitespace-nowrap"
                style={{ fontFamily: 'var(--font-display)' }}
              >
                {loading ? (
                  <>
                    <Loader2 className="w-4 h-4 animate-spin" />
                    Weryfikowanie...
                  </>
                ) : (
                  <>
                    <LogIn className="w-4 h-4" />
                    Zaloguj i załaduj profil
                  </>
                )}
              </button>
            </form>
          )}

          {isDesktop && (statusText || error) && (
            <div className="space-y-2">
              {statusText && (
                <div className="flex items-center gap-2.5 text-xs text-[#efe8ff] bg-[#c4b5fd]/[0.1] border border-[#c4b5fd]/28 rounded-xl px-3.5 py-2.5">
                  <Loader2 className="w-3.5 h-3.5 animate-spin shrink-0 text-[#d8cbff]" />
                  <span>{statusText}</span>
                </div>
              )}
              {error && (
                <div className="flex items-start gap-2.5 text-xs text-red-100 bg-red-950/55 border border-red-400/35 rounded-xl px-3.5 py-2.5">
                  <AlertCircle className="w-3.5 h-3.5 text-red-300 shrink-0 mt-0.5" />
                  <span>{error}</span>
                </div>
              )}
            </div>
          )}

          {!isDesktop && (
            <div className="pt-4 border-t border-white/[0.07]">
              <p className="text-[10px] font-mono uppercase tracking-[0.14em] text-[#857a99] mb-2">
                Szybki podgląd profilu
              </p>
              <div className="flex flex-wrap items-center gap-x-4 gap-y-1.5">
                {QUICK_NICKS.map((nick) => (
                  <button
                    key={nick}
                    type="button"
                    disabled={loading}
                    onClick={() => {
                      setUsername(nick);
                      submitLogin(nick);
                    }}
                    className="text-xs text-[#cfc6e0] hover:text-white border-b border-transparent hover:border-[#c4b5fd] pb-0.5 disabled:opacity-50 transition-colors cursor-pointer"
                  >
                    {nick}
                  </button>
                ))}
              </div>
            </div>
          )}
        </div>

        {/* Security Footer */}
        <div className="relative px-6 py-3.5 border-t border-white/[0.07] bg-white/[0.015] flex items-center gap-2 text-[11px] text-[#9086a4] leading-snug">
          <ShieldCheck className="w-3.5 h-3.5 text-[#c4b5fd] shrink-0" />
          <span>
            {isDesktop
              ? 'Autoryzacja przebiega bezpośrednio przez serwery Microsoft i Mojang.'
              : 'W przeglądarce weryfikujemy profil Mojang po nicku. Logowanie OAuth/2FA działa w wersji .exe.'}
          </span>
        </div>
      </div>
    </div>
  );
}
