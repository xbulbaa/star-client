import { useEffect, useMemo, useRef, useState } from 'react';
import { Copy, Check, Trash2, Search, ArrowDownToLine } from 'lucide-react';
import { FloatingCard3D } from './FloatingCard3D';
import type { LauncherLog, LauncherSettings, LogLevel } from '../types/launcher';

interface LogsTabProps {
  logs: LauncherLog[];
  settings: LauncherSettings;
  onClear: () => void;
}

const FILTERS: Array<{ id: 'ALL' | LogLevel; label: string }> = [
  { id: 'ALL', label: 'Wszystkie' },
  { id: 'INFO', label: 'INFO' },
  { id: 'GAME', label: 'GAME' },
  { id: 'MODS', label: 'MODS' },
  { id: 'WARN', label: 'WARN' },
  { id: 'ERROR', label: 'ERROR' },
];

const LEVEL_COLORS: Record<LogLevel, string> = {
  INFO: 'text-sky-300',
  GAME: 'text-sky-200',
  MODS: 'text-emerald-300',
  WARN: 'text-orange-300',
  ERROR: 'text-red-400',
};

export function LogsTab({ logs, settings, onClear }: LogsTabProps) {
  const [filter, setFilter] = useState<'ALL' | LogLevel>('ALL');
  const [search, setSearch] = useState('');
  const [autoScroll, setAutoScroll] = useState(true);
  const [copied, setCopied] = useState(false);
  const bottomRef = useRef<HTMLDivElement>(null);

  const filteredLogs = useMemo(() => {
    const q = search.trim().toLowerCase();
    return logs.filter((entry) => {
      if (filter !== 'ALL' && entry.level !== filter) return false;
      if (!q) return true;
      return (
        entry.message.toLowerCase().includes(q) ||
        entry.source.toLowerCase().includes(q) ||
        entry.level.toLowerCase().includes(q)
      );
    });
  }, [filter, logs, search]);

  useEffect(() => {
    if (autoScroll) {
      bottomRef.current?.scrollIntoView({ behavior: 'smooth' });
    }
  }, [filteredLogs.length, autoScroll]);

  const handleCopy = async () => {
    const text = filteredLogs
      .map((l) => `[${l.timestamp}] [${l.level}/${l.source}]: ${l.message}`)
      .join('\n');
    try {
      await navigator.clipboard.writeText(text);
      setCopied(true);
      window.setTimeout(() => setCopied(false), 1800);
    } catch {
      // ignore clipboard errors
    }
  };

  return (
    <div className="w-full h-full min-h-0 flex items-stretch justify-center px-5 md:px-10 pb-5 pt-2 overflow-hidden">
      <div className="w-full max-w-[1160px] h-full min-h-0 preserve-3d">
        <FloatingCard3D
          enable3D={settings.enable3DTransitions}
          floatVariant="none"
          maxTilt={0.8}
          wrapperClassName="w-full h-full min-h-0"
          className="w-full h-full min-h-0 flex flex-col overflow-hidden p-5 md:p-6"
        >
          {/* Header */}
          <div className="flex flex-col md:flex-row md:items-center justify-between gap-3 pb-4 border-b border-white/10 shrink-0">
            <div>
              <h1
                className="text-2xl font-bold text-white tracking-tight"
                style={{ fontFamily: 'var(--font-display)' }}
              >
                Logi konsoli
              </h1>
              <p className="text-xs text-slate-400 mt-0.5 tabular-nums">
                {filteredLogs.length} z {logs.length} wpisów
              </p>
            </div>

            <div className="flex flex-wrap items-center gap-2">
              <button
                type="button"
                onClick={() => setAutoScroll((prev) => !prev)}
                className={`flex items-center gap-1.5 px-3 py-1.5 rounded-lg text-xs font-medium border transition-colors cursor-pointer whitespace-nowrap ${
                  autoScroll
                    ? 'bg-sky-400/18 border-sky-300/40 text-sky-100'
                    : 'bg-white/[0.04] border-white/10 text-slate-400 hover:text-white'
                }`}
              >
                <ArrowDownToLine className="w-3.5 h-3.5" />
                Auto-scroll
              </button>
              <button
                type="button"
                onClick={handleCopy}
                className="flex items-center gap-1.5 px-3 py-1.5 rounded-lg bg-white/[0.06] hover:bg-white/[0.12] border border-white/10 text-xs font-medium text-slate-200 transition-colors cursor-pointer whitespace-nowrap"
              >
                {copied ? <Check className="w-3.5 h-3.5 text-emerald-300" /> : <Copy className="w-3.5 h-3.5" />}
                {copied ? 'Skopiowano' : 'Kopiuj'}
              </button>
              <button
                type="button"
                onClick={onClear}
                className="flex items-center gap-1.5 px-3 py-1.5 rounded-lg bg-white/[0.04] hover:bg-red-500/18 border border-white/10 hover:border-red-500/35 text-xs font-medium text-slate-300 hover:text-red-200 transition-colors cursor-pointer whitespace-nowrap"
              >
                <Trash2 className="w-3.5 h-3.5" />
                Wyczyść
              </button>
            </div>
          </div>

          {/* Filter & Search Bar */}
          <div className="flex flex-wrap items-center gap-2.5 py-3 border-b border-white/[0.07] shrink-0">
            <div className="flex items-center gap-1 p-1 rounded-xl bg-white/[0.04] border border-white/[0.08] overflow-x-auto">
              {FILTERS.map((f) => (
                <button
                  key={f.id}
                  type="button"
                  onClick={() => setFilter(f.id)}
                  className={`px-2.5 py-1 rounded-lg text-xs font-medium transition-colors cursor-pointer whitespace-nowrap ${
                    filter === f.id
                      ? 'bg-sky-400/20 text-sky-100'
                      : 'text-slate-400 hover:text-white'
                  }`}
                >
                  {f.label}
                </button>
              ))}
            </div>

            <div className="relative flex-1 min-w-[180px]">
              <Search className="w-3.5 h-3.5 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2 pointer-events-none" />
              <input
                type="text"
                value={search}
                onChange={(e) => setSearch(e.target.value)}
                placeholder="Filtruj treść logów..."
                className="w-full pl-8 pr-3 py-1.5 rounded-xl bg-black/45 border border-white/12 text-xs text-white placeholder:text-slate-500 focus:outline-none focus:border-sky-300/65"
              />
            </div>
          </div>

          {/* Monospace Console Stream */}
          <div
            className="flex-1 overflow-y-auto mt-3 rounded-xl bg-[#05060b]/85 border border-white/[0.07] p-4 space-y-1.5 text-xs leading-relaxed"
            style={{ fontFamily: 'var(--font-mono)' }}
          >
            {filteredLogs.length === 0 ? (
              <div className="h-full flex items-center justify-center text-slate-500">
                Brak logów pasujących do wybranego filtra.
              </div>
            ) : (
              filteredLogs.map((log) => (
                <div key={log.id} className="flex items-start gap-2.5 break-words">
                  <span className="text-slate-500 tabular-nums shrink-0">{log.timestamp}</span>
                  <span className={`font-semibold shrink-0 w-12 ${LEVEL_COLORS[log.level]}`}>
                    {log.level}
                  </span>
                  <span className="text-slate-400 shrink-0">[{log.source}]</span>
                  <span className="text-slate-200 min-w-0 flex-1">{log.message}</span>
                </div>
              ))
            )}
            <div ref={bottomRef} />
          </div>
        </FloatingCard3D>
      </div>
    </div>
  );
}
