import { useState } from 'react';
import { X, Loader2, LogIn, LogOut, User, CheckCircle2, AlertCircle } from 'lucide-react';
import type { MinecraftAccount } from '../types/launcher';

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
      className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/72"
      role="dialog"
      aria-modal="true"
      aria-labelledby="ms-login-title"
      onClick={() => {
        if (!loading) onClose();
      }}
    >
      <div
        className="obsidian-panel w-full max-w-md rounded-2xl p-6 relative"
        onClick={(e) => e.stopPropagation()}
      >
        <button
          type="button"
          onClick={onClose}
          disabled={loading}
          className="absolute top-4 right-4 p-2 rounded-lg text-slate-400 hover:text-white hover:bg-white/10 disabled:opacity-40 transition-colors cursor-pointer"
          aria-label="Zamknij okno logowania"
        >
          <X className="w-4 h-4" />
        </button>

        {/* Microsoft 4-square brand icon */}
        <div className="flex items-center gap-3 mb-5">
          <div className="grid grid-cols-2 gap-0.5 w-6 h-6 shrink-0" aria-hidden="true">
            <span className="bg-[#f25022] rounded-[1px]" />
            <span className="bg-[#7fba00] rounded-[1px]" />
            <span className="bg-[#00a4ef] rounded-[1px]" />
            <span className="bg-[#ffb900] rounded-[1px]" />
          </div>
          <div>
            <h2
              id="ms-login-title"
              className="text-lg font-semibold text-white tracking-tight"
              style={{ fontFamily: 'var(--font-display)' }}
            >
              Konto Microsoft
            </h2>
            <p className="text-xs text-slate-400">
              {isDesktop
                ? 'Bezpieczne logowanie Xbox Live / Microsoft OAuth'
                : 'Weryfikacja oficjalnego profilu Mojang (skin, peleryna, uruchomienie)'}
            </p>
          </div>
        </div>

        {/* Active account summary & logout */}
        {currentAccount && (
          <div className="mb-4 p-3 rounded-xl bg-sky-400/[0.08] border border-sky-300/25 flex items-center gap-3">
            {headAvatarUrl ? (
              <img
                src={headAvatarUrl}
                alt={currentAccount.name}
                className="w-10 h-10 rounded-lg pixelated bg-slate-950 border border-white/10 shrink-0"
              />
            ) : (
              <div className="w-10 h-10 rounded-lg bg-sky-400/20 border border-sky-300/30 shrink-0" />
            )}
            <div className="min-w-0 flex-1">
              <div className="flex items-center gap-1.5 text-xs text-sky-300">
                <CheckCircle2 className="w-3.5 h-3.5 shrink-0" />
                <span>Zalogowano</span>
              </div>
              <div className="text-sm font-semibold text-white truncate">{currentAccount.name}</div>
            </div>
            <button
              type="button"
              onClick={() => {
                onLogout();
                onClose();
              }}
              className="flex items-center gap-1.5 px-3 py-1.5 rounded-lg bg-white/[0.06] hover:bg-red-500/20 border border-white/10 hover:border-red-400/40 text-xs text-slate-200 hover:text-red-200 transition-colors cursor-pointer whitespace-nowrap"
            >
              <LogOut className="w-3.5 h-3.5" />
              Wyloguj
            </button>
          </div>
        )}

        {/* Native Electron OAuth button */}
        {isDesktop && (
          <div className="mb-4 pb-4 border-b border-white/10 space-y-2.5">
            <button
              type="button"
              disabled={loading}
              onClick={handleDesktopOAuth}
              className="w-full flex items-center justify-center gap-2 py-2.5 px-4 rounded-xl bg-sky-400 hover:bg-sky-300 disabled:opacity-60 text-[#030712] font-semibold text-sm transition-colors cursor-pointer whitespace-nowrap"
            >
              {loading ? <Loader2 className="w-4 h-4 animate-spin" /> : <LogIn className="w-4 h-4" />}
              {currentAccount ? 'Zmień konto Microsoft' : 'Zaloguj się kontem Microsoft'}
            </button>
            <p className="text-[11px] text-slate-400 text-center">
              Sesja jest zapisywana bezpiecznie w systemie — nie musisz wpisywać hasła przy każdym uruchomieniu.
            </p>
          </div>
        )}

        {!isDesktop && (
          <form
            onSubmit={(e) => {
              e.preventDefault();
              submitLogin(username);
            }}
            className="space-y-4"
          >
            <div>
              <label htmlFor="mc-nick" className="block text-xs font-medium text-slate-300 mb-1.5">
                Nazwa użytkownika Minecraft / Xbox
              </label>
              <div className="relative">
                <User className="w-4 h-4 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2 pointer-events-none" />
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
                  className="w-full pl-9 pr-3 py-2.5 rounded-xl bg-black/45 border border-white/15 text-sm text-white placeholder:text-slate-500 focus:outline-none focus:border-sky-300/70 disabled:opacity-60 transition-colors"
                />
              </div>
            </div>

            {statusText && (
              <div className="flex items-center gap-2 text-xs text-sky-200 bg-sky-500/10 border border-sky-400/25 rounded-xl px-3 py-2.5">
                <Loader2 className="w-3.5 h-3.5 animate-spin shrink-0" />
                <span>{statusText}</span>
              </div>
            )}

            {error && (
              <div className="flex items-start gap-2 text-xs text-red-100 bg-red-950/50 border border-red-500/35 rounded-xl px-3 py-2.5">
                <AlertCircle className="w-3.5 h-3.5 text-red-300 shrink-0 mt-0.5" />
                <span>{error}</span>
              </div>
            )}

            <button
              type="submit"
              disabled={loading || username.trim().length === 0}
              className="w-full flex items-center justify-center gap-2 py-2.5 px-4 rounded-xl bg-sky-400 hover:bg-sky-300 disabled:opacity-55 text-[#030712] font-semibold text-sm transition-colors cursor-pointer whitespace-nowrap"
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
          <div className="mt-3 space-y-2">
            {statusText && (
              <div className="flex items-center gap-2 text-xs text-sky-200 bg-sky-500/10 border border-sky-400/25 rounded-xl px-3 py-2.5">
                <Loader2 className="w-3.5 h-3.5 animate-spin shrink-0" />
                <span>{statusText}</span>
              </div>
            )}
            {error && (
              <div className="flex items-start gap-2 text-xs text-red-100 bg-red-950/50 border border-red-500/35 rounded-xl px-3 py-2.5">
                <AlertCircle className="w-3.5 h-3.5 text-red-300 shrink-0 mt-0.5" />
                <span>{error}</span>
              </div>
            )}
          </div>
        )}

        {!isDesktop && (
          <div className="mt-5 pt-4 border-t border-white/10">
            <p className="text-xs text-slate-400 mb-2.5">Przykładowe prawdziwe profile Mojang:</p>
            <div className="flex flex-wrap gap-2">
              {QUICK_NICKS.map((nick) => (
                <button
                  key={nick}
                  type="button"
                  disabled={loading}
                  onClick={() => {
                    setUsername(nick);
                    submitLogin(nick);
                  }}
                  className="px-3 py-1.5 text-xs font-medium text-slate-200 bg-white/5 hover:bg-sky-400/15 hover:text-sky-100 border border-white/10 hover:border-sky-300/35 rounded-lg disabled:opacity-50 transition-colors cursor-pointer whitespace-nowrap"
                >
                  {nick}
                </button>
              ))}
            </div>
          </div>
        )}

        <div className="mt-4 pt-3 border-t border-white/8 text-[11px] text-slate-500 leading-relaxed">
          {isDesktop
            ? 'Autoryzacja przebiega bezpośrednio przez serwery Microsoft i Mojang.'
            : 'W przeglądarce weryfikujemy prawdziwy profil Mojang po nicku. Pełne logowanie hasłem/2FA działa w aplikacji desktopowej .exe.'}
        </div>
      </div>
    </div>
  );
}
