import { useEffect, useMemo, useRef, useState } from 'react';
import { Copy, Check, Trash2, Search, ArrowDownToLine } from 'lucide-react';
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
  INFO: 'text-[#c4b5fd]',
  GAME: 'text-[#f5d0fe]',
  MODS: 'text-emerald-300',
  WARN: 'text-amber-300',
  ERROR: 'text-rose-400',
};

export function LogsTab({ logs, onClear }: LogsTabProps) {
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
    <div className="w-full h-full flex flex-col overflow-hidden bg-[#08060e]/52 backdrop-blur-md">
      {/* Top Frosted Hairline Toolbar */}
      <div className="px-6 md:px-10 pt-6 border-b border-white/[0.08] shrink-0 bg-[#0a0712]/66 backdrop-blur-xl">
        <div className="max-w-[1280px] mx-auto space-y-4">
          <div className="flex flex-wrap items-center justify-between gap-3">
            <div className="flex items-baseline gap-3">
              <h1
                className="text-2xl font-semibold text-[#f7f5fa] tracking-tight"
                style={{ fontFamily: 'var(--font-display)' }}
              >
                Logi
              </h1>
              <span className="text-xs font-mono text-[#786f88] tabular-nums">
                {filteredLogs.length} / {logs.length}
              </span>
            </div>

            <div className="flex flex-wrap items-center gap-4">
              <div className="relative w-44 sm:w-56">
                <Search className="w-3.5 h-3.5 text-[#7d7196] absolute left-0 top-1/2 -translate-y-1/2 pointer-events-none" />
                <input
                  type="text"
                  value={search}
                  onChange={(e) => setSearch(e.target.value)}
                  placeholder="Filtruj..."
                  className="w-full pl-5 pr-2 py-1.5 bg-transparent border-0 border-b border-white/[0.12] text-xs text-[#f7f5fa] placeholder:text-[#6f6387] focus:outline-none focus:border-[#c4b5fd] transition-colors"
                />
              </div>

              <button
                type="button"
                onClick={() => setAutoScroll((prev) => !prev)}
                className={`flex items-center gap-1.5 px-2.5 py-1.5 rounded-full text-xs font-medium transition-colors cursor-pointer whitespace-nowrap ${
                  autoScroll
                    ? 'bg-[#c4b5fd]/14 text-[#ede9f8]'
                    : 'text-[#8e859f] hover:text-white'
                }`}
              >
                <ArrowDownToLine className="w-3.5 h-3.5" />
                Auto
              </button>
              <button
                type="button"
                onClick={handleCopy}
                className="flex items-center gap-1.5 px-2.5 py-1.5 rounded-full hover:bg-white/[0.06] text-xs text-[#d5cee3] transition-colors cursor-pointer whitespace-nowrap"
              >
                {copied ? <Check className="w-3.5 h-3.5 text-emerald-300" /> : <Copy className="w-3.5 h-3.5" />}
                {copied ? 'Skopiowano' : 'Kopiuj'}
              </button>
              <button
                type="button"
                onClick={onClear}
                className="flex items-center gap-1.5 px-2.5 py-1.5 rounded-full hover:bg-rose-400/[0.14] text-xs text-[#8e859f] hover:text-rose-200 transition-colors cursor-pointer whitespace-nowrap"
              >
                <Trash2 className="w-3.5 h-3.5" />
                Wyczyść
              </button>
            </div>
          </div>

          <div className="flex items-center gap-5 overflow-x-auto">
            {FILTERS.map((f) => {
              const active = filter === f.id;
              return (
                <button
                  key={f.id}
                  type="button"
                  onClick={() => setFilter(f.id)}
                  className={`relative pb-2.5 text-xs font-mono font-medium transition-colors cursor-pointer whitespace-nowrap ${
                    active ? 'text-[#f7f5fa]' : 'text-[#786f88] hover:text-[#dfd8ec]'
                  }`}
                >
                  {f.label}
                  {active && (
                    <span
                      aria-hidden="true"
                      className="absolute inset-x-0 bottom-0 h-[2px] bg-[#d8cbff] shadow-[0_0_12px_rgba(196,181,253,0.85)] rounded-t-full"
                    />
                  )}
                </button>
              );
            })}
          </div>
        </div>
      </div>

      {/* Edge-to-Edge Monospace Stream */}
      <div
        className="flex-1 overflow-y-auto px-6 md:px-10 py-5 text-xs leading-relaxed"
        style={{ fontFamily: 'var(--font-mono)' }}
      >
        <div className="max-w-[1280px] mx-auto space-y-1.5">
          {filteredLogs.length === 0 ? (
            <div className="py-20 text-center text-[#6a617a]">
              Brak logów pasujących do wybranego filtra.
            </div>
          ) : (
            filteredLogs.map((log) => (
              <div key={log.id} className="flex items-start gap-3 break-words">
                <span className="text-[#5f5670] tabular-nums shrink-0">{log.timestamp}</span>
                <span className={`font-semibold shrink-0 w-12 ${LEVEL_COLORS[log.level]}`}>
                  {log.level}
                </span>
                <span className="text-[#8e859f] shrink-0">[{log.source}]</span>
                <span className="text-[#e4deef] min-w-0 flex-1">{log.message}</span>
              </div>
            ))
          )}
          <div ref={bottomRef} />
        </div>
      </div>
    </div>
  );
}
