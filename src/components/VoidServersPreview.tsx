import { useEffect, useState } from 'react';

export interface PreviewServerEntry {
  id: string;
  name: string;
  address: string;
  motd: string;
  players: string;
  pingMs: number;
  version: string;
}

const LS_SERVERS = 'ametyst_servers_v1';

const DEFAULT_SERVERS: PreviewServerEntry[] = [
  {
    id: 'srv-1',
    name: 'Ametyst PvP',
    address: 'play.ametyst.gg',
    motd: 'Practice · BedWars · Crystal PvP · Sezon 4',
    players: '482/1000',
    pingMs: 14,
    version: '1.21.4',
  },
  {
    id: 'srv-2',
    name: 'Hypixel Network',
    address: 'mc.hypixel.net',
    motd: 'SkyBlock · BedWars · Duels · SkyWars',
    players: '38412/200000',
    pingMs: 42,
    version: '1.8–1.21',
  },
  {
    id: 'srv-3',
    name: 'CraftMC',
    address: 'craftmc.pl',
    motd: 'Survival + Działki · BoxPvP · Nowa edycja',
    players: '1294/3000',
    pingMs: 19,
    version: '1.20–1.21',
  },
  {
    id: 'srv-4',
    name: 'CubeCraft Games',
    address: 'play.cubecraft.net',
    motd: 'EggWars · SkyWars · Lucky Islands',
    players: '2815/10000',
    pingMs: 31,
    version: '1.20.4+',
  },
];

function readServers(): PreviewServerEntry[] {
  try {
    const raw = window.localStorage.getItem(LS_SERVERS);
    if (!raw) return DEFAULT_SERVERS;
    const parsed = JSON.parse(raw);
    if (Array.isArray(parsed) && parsed.length > 0) return parsed as PreviewServerEntry[];
  } catch {
    /* ignore */
  }
  return DEFAULT_SERVERS;
}

interface VoidServersPreviewProps {
  guiOpacity: number;
  onChangeGuiOpacity: (next: number) => void;
  onBack: () => void;
  onLog: (level: 'INFO' | 'WARN', source: string, message: string) => void;
}

type ModalMode = 'none' | 'add' | 'edit' | 'direct';

/** Classic Minecraft Multiplayer ping bars (subtle & authentic) */
function PingBars({ pingMs }: { pingMs: number }) {
  const filled = pingMs < 30 ? 5 : pingMs < 60 ? 4 : pingMs < 120 ? 3 : 2;
  return (
    <div className="flex items-end gap-[2px] h-3" title={`${pingMs} ms`}>
      {[4, 6, 8, 10, 12].map((h, i) => (
        <span
          key={h}
          style={{ height: `${h}px` }}
          className={`w-[2px] rounded-[1px] ${i < filled ? 'bg-[#7ee081]' : 'bg-white/25'}`}
        />
      ))}
    </div>
  );
}

// Calm, muted dusty-violet palette (zero neon glow) — only shape (rounded) & color change
const MUTED_BORDER = 'rgba(122, 92, 166, 0.85)';
const MUTED_BORDER_ACTIVE = 'rgba(154, 126, 198, 0.96)';
const MUTED_CENTER = 'rgba(46, 36, 66, 0.62)';
const MUTED_CENTER_ACTIVE = 'rgba(66, 51, 94, 0.74)';
const MUTED_LIST_BG = 'rgba(20, 15, 30, 0.62)';
const MUTED_BTN_BG = 'rgba(52, 40, 74, 0.78)';
const MUTED_BTN_BG_HOVER = 'rgba(72, 55, 102, 0.88)';
const MUTED_INPUT_BG = 'rgba(36, 28, 52, 0.82)';

export function VoidServersPreview({
  guiOpacity,
  onBack,
  onLog,
}: VoidServersPreviewProps) {
  const [servers, setServers] = useState<PreviewServerEntry[]>(() => readServers());
  const [selectedId, setSelectedId] = useState<string>(() => readServers()[0]?.id ?? '');
  const [hoveredIdx, setHoveredIdx] = useState<number | null>(null);
  const [statusNotice, setStatusNotice] = useState<string | null>(null);

  const [modalMode, setModalMode] = useState<ModalMode>('none');
  const [draftName, setDraftName] = useState('');
  const [draftAddress, setDraftAddress] = useState('');
  const [draftError, setDraftError] = useState<string | null>(null);

  useEffect(() => {
    try {
      window.localStorage.setItem(LS_SERVERS, JSON.stringify(servers));
    } catch {
      /* ignore */
    }
  }, [servers]);

  useEffect(() => {
    if (!statusNotice) return;
    const t = window.setTimeout(() => setStatusNotice(null), 2600);
    return () => window.clearTimeout(t);
  }, [statusNotice]);

  const selectedServer = servers.find((s) => s.id === selectedId) ?? servers[0] ?? null;

  const alphaFactor = Math.max(0.35, Math.min(1, guiOpacity + 0.12));

  const rowStyle = (active: boolean): React.CSSProperties => ({
    backgroundColor: active ? MUTED_CENTER_ACTIVE : MUTED_CENTER,
    borderColor: active ? MUTED_BORDER_ACTIVE : MUTED_BORDER,
    opacity: 0.55 + alphaFactor * 0.45,
  });

  const btnStyle: React.CSSProperties = {
    backgroundColor: MUTED_BTN_BG,
    borderColor: MUTED_BORDER,
  };

  const handleRefresh = () => {
    setServers((prev) =>
      prev.map((s) => ({
        ...s,
        pingMs: Math.max(10, Math.min(85, s.pingMs + Math.round((Math.random() - 0.5) * 8))),
      })),
    );
    setStatusNotice('Odświeżono.');
    onLog('INFO', 'Ametyst', 'Odświeżono listę serwerów.');
  };

  const handleConnect = (srv?: PreviewServerEntry | null) => {
    const target = srv ?? selectedServer;
    if (!target) return;
    setStatusNotice(`Łączenie z ${target.address}...`);
    onLog('INFO', 'Ametyst', `Podgląd połączenia: ${target.address}`);
  };

  const handleDelete = () => {
    if (!selectedServer) return;
    setServers((prev) => {
      const next = prev.filter((s) => s.id !== selectedServer.id);
      setSelectedId(next[0]?.id ?? '');
      return next;
    });
  };

  const openModal = (mode: ModalMode) => {
    setDraftError(null);
    if (mode === 'edit' && selectedServer) {
      setDraftName(selectedServer.name);
      setDraftAddress(selectedServer.address);
    } else {
      setDraftName('');
      setDraftAddress('');
    }
    setModalMode(mode);
  };

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    const addr = draftAddress.trim();
    if (addr.length < 3 || /\s/.test(addr)) {
      setDraftError('Podaj poprawny adres serwera.');
      return;
    }
    if (modalMode === 'direct') {
      setModalMode('none');
      setStatusNotice(`Łączenie z ${addr}...`);
      return;
    }
    const name = draftName.trim() || addr;
    if (modalMode === 'add') {
      const item: PreviewServerEntry = {
        id: `srv-${Date.now()}`,
        name,
        address: addr,
        motd: 'Serwer Minecraft',
        players: '0/20',
        pingMs: 24,
        version: '1.21.4',
      };
      setServers((prev) => [...prev, item]);
      setSelectedId(item.id);
    } else if (modalMode === 'edit' && selectedServer) {
      setServers((prev) =>
        prev.map((s) => (s.id === selectedServer.id ? { ...s, name, address: addr } : s)),
      );
    }
    setModalMode('none');
  };

  return (
    <div
      key="live-servers"
      className="soft-view-in absolute inset-0 z-10 flex flex-col pt-12 pb-3 px-0 overflow-hidden bg-[#120d1c]/65"
    >
      {/* Classic Minecraft centered title */}
      <div className="text-center text-[14px] font-semibold text-white drop-shadow-[0_1px_1px_rgba(0,0,0,0.85)] pb-2.5 shrink-0">
        Graj w trybie wieloosobowym
      </div>

      {/* Classic full-width dark recessed server list band */}
      <div
        style={{ backgroundColor: MUTED_LIST_BG, borderColor: 'rgba(122, 92, 166, 0.45)' }}
        className="flex-1 min-h-0 border-y px-4 sm:px-10 py-2.5 overflow-y-auto"
      >
        <div
          className="max-w-xl mx-auto flex flex-col gap-1.5 px-2.5"
          onMouseLeave={() => setHoveredIdx(null)}
        >
          {servers.length === 0 ? (
            <div className="text-center text-xs text-white/80 py-10">
              Brak zapisanych serwerów
            </div>
          ) : (
            servers.map((srv, idx) => {
              const active = selectedServer?.id === srv.id;
              const dist = hoveredIdx === null ? 99 : Math.abs(idx - hoveredIdx);
              const isHover = dist === 0;
              const isNeighbor = dist === 1;
              return (
                <button
                  key={srv.id}
                  type="button"
                  onClick={() => setSelectedId(srv.id)}
                  onDoubleClick={() => handleConnect(srv)}
                  onMouseEnter={() => setHoveredIdx(idx)}
                  style={{
                    ...rowStyle(active || isHover),
                    borderColor: active || isHover ? MUTED_BORDER_ACTIVE : MUTED_BORDER,
                    marginLeft: isHover ? '-10px' : isNeighbor ? '-4px' : '0px',
                    marginRight: isHover ? '-10px' : isNeighbor ? '-4px' : '0px',
                    paddingTop: isHover ? '13px' : isNeighbor ? '10px' : '8px',
                    paddingBottom: isHover ? '13px' : isNeighbor ? '10px' : '8px',
                    paddingLeft: isHover ? '15px' : isNeighbor ? '13px' : '12px',
                    paddingRight: isHover ? '15px' : isNeighbor ? '13px' : '12px',
                  }}
                  className="w-auto rounded-xl border flex items-center gap-3 text-left transition-all duration-200 ease-[cubic-bezier(0.22,1,0.36,1)] cursor-pointer will-change-[margin,padding]"
                >
                  {/* Classic square server icon slot (rounded, gently magnifies on hover) */}
                  <div
                    style={{
                      backgroundColor: 'rgba(34, 26, 50, 0.85)',
                      borderColor: active || isHover ? MUTED_BORDER_ACTIVE : MUTED_BORDER,
                      width: isHover ? '42px' : isNeighbor ? '38px' : '36px',
                      height: isHover ? '42px' : isNeighbor ? '38px' : '36px',
                    }}
                    className="rounded-lg border flex items-center justify-center text-white text-sm font-bold shrink-0 transition-all duration-200 ease-[cubic-bezier(0.22,1,0.36,1)]"
                  >
                    {srv.name.slice(0, 1).toUpperCase()}
                  </div>

                  {/* Classic 2-line server entry */}
                  <div className="flex-1 min-w-0">
                    <div className="flex items-center justify-between gap-2">
                      <span
                        className={`font-semibold text-white truncate drop-shadow-[0_1px_1px_rgba(0,0,0,0.8)] transition-all duration-200 ${
                          isHover ? 'text-[13px]' : 'text-[12px]'
                        }`}
                      >
                        {srv.name}
                      </span>
                      <div className="flex items-center gap-2 shrink-0">
                        <span className="text-[11px] font-mono text-white/95">
                          {srv.players}
                        </span>
                        <PingBars pingMs={srv.pingMs} />
                      </div>
                    </div>
                    <div className="text-[10.5px] text-white/85 truncate mt-0.5">
                      {srv.motd}
                    </div>
                  </div>
                </button>
              );
            })
          )}
        </div>
      </div>

      {/* Classic Minecraft 2-row bottom button layout (only shape = rounded & muted purple color + white text) */}
      <div className="pt-3 pb-1 px-4 shrink-0">
        {statusNotice && (
          <div className="text-center text-[10.5px] text-white mb-1.5 drop-shadow-[0_1px_1px_rgba(0,0,0,0.9)]">
            {statusNotice}
          </div>
        )}
        <div className="max-w-xl mx-auto space-y-1.5">
          {/* Row 1: 3 wide buttons */}
          <div className="grid grid-cols-3 gap-2">
            <button
              type="button"
              disabled={!selectedServer}
              onClick={() => handleConnect(selectedServer)}
              style={btnStyle}
              onMouseEnter={(e) => { e.currentTarget.style.backgroundColor = MUTED_BTN_BG_HOVER; }}
              onMouseLeave={(e) => { e.currentTarget.style.backgroundColor = MUTED_BTN_BG; }}
              className="h-8 rounded-xl border text-[11px] font-medium text-white drop-shadow-[0_1px_1px_rgba(0,0,0,0.75)] transition-colors disabled:opacity-45 cursor-pointer"
            >
              Dołącz do serwera
            </button>
            <button
              type="button"
              onClick={() => openModal('direct')}
              style={btnStyle}
              onMouseEnter={(e) => { e.currentTarget.style.backgroundColor = MUTED_BTN_BG_HOVER; }}
              onMouseLeave={(e) => { e.currentTarget.style.backgroundColor = MUTED_BTN_BG; }}
              className="h-8 rounded-xl border text-[11px] font-medium text-white drop-shadow-[0_1px_1px_rgba(0,0,0,0.75)] transition-colors cursor-pointer"
            >
              Bezpośrednie połączenie
            </button>
            <button
              type="button"
              onClick={() => openModal('add')}
              style={btnStyle}
              onMouseEnter={(e) => { e.currentTarget.style.backgroundColor = MUTED_BTN_BG_HOVER; }}
              onMouseLeave={(e) => { e.currentTarget.style.backgroundColor = MUTED_BTN_BG; }}
              className="h-8 rounded-xl border text-[11px] font-medium text-white drop-shadow-[0_1px_1px_rgba(0,0,0,0.75)] transition-colors cursor-pointer"
            >
              Dodaj serwer
            </button>
          </div>

          {/* Row 2: 4 classic buttons */}
          <div className="grid grid-cols-4 gap-2">
            <button
              type="button"
              disabled={!selectedServer}
              onClick={() => openModal('edit')}
              style={btnStyle}
              onMouseEnter={(e) => { e.currentTarget.style.backgroundColor = MUTED_BTN_BG_HOVER; }}
              onMouseLeave={(e) => { e.currentTarget.style.backgroundColor = MUTED_BTN_BG; }}
              className="h-8 rounded-xl border text-[11px] font-medium text-white drop-shadow-[0_1px_1px_rgba(0,0,0,0.75)] transition-colors disabled:opacity-45 cursor-pointer"
            >
              Edytuj
            </button>
            <button
              type="button"
              disabled={!selectedServer}
              onClick={handleDelete}
              style={btnStyle}
              onMouseEnter={(e) => { e.currentTarget.style.backgroundColor = MUTED_BTN_BG_HOVER; }}
              onMouseLeave={(e) => { e.currentTarget.style.backgroundColor = MUTED_BTN_BG; }}
              className="h-8 rounded-xl border text-[11px] font-medium text-white drop-shadow-[0_1px_1px_rgba(0,0,0,0.75)] transition-colors disabled:opacity-45 cursor-pointer"
            >
              Usuń
            </button>
            <button
              type="button"
              onClick={handleRefresh}
              style={btnStyle}
              onMouseEnter={(e) => { e.currentTarget.style.backgroundColor = MUTED_BTN_BG_HOVER; }}
              onMouseLeave={(e) => { e.currentTarget.style.backgroundColor = MUTED_BTN_BG; }}
              className="h-8 rounded-xl border text-[11px] font-medium text-white drop-shadow-[0_1px_1px_rgba(0,0,0,0.75)] transition-colors cursor-pointer"
            >
              Odśwież
            </button>
            <button
              type="button"
              onClick={onBack}
              style={btnStyle}
              onMouseEnter={(e) => { e.currentTarget.style.backgroundColor = MUTED_BTN_BG_HOVER; }}
              onMouseLeave={(e) => { e.currentTarget.style.backgroundColor = MUTED_BTN_BG; }}
              className="h-8 rounded-xl border text-[11px] font-medium text-white drop-shadow-[0_1px_1px_rgba(0,0,0,0.75)] transition-colors cursor-pointer"
            >
              Anuluj
            </button>
          </div>
        </div>
      </div>

      {/* Classic Minecraft Add / Edit / Direct Connect dialog (only rounded & muted purple) */}
      {modalMode !== 'none' && (
        <div
          onClick={() => setModalMode('none')}
          className="absolute inset-0 z-30 bg-[#0d0914]/72 flex items-center justify-center p-4"
        >
          <form
            onClick={(e) => e.stopPropagation()}
            onSubmit={handleSubmit}
            style={{
              backgroundColor: 'rgba(34, 26, 50, 0.94)',
              borderColor: MUTED_BORDER,
            }}
            className="w-full max-w-xs rounded-2xl border p-4 space-y-3"
          >
            <div className="text-center text-xs font-semibold text-white">
              {modalMode === 'add'
                ? 'Dodaj serwer'
                : modalMode === 'edit'
                  ? 'Edytuj serwer'
                  : 'Bezpośrednie połączenie'}
            </div>

            {modalMode !== 'direct' && (
              <label className="block space-y-1">
                <span className="text-[10.5px] text-white">Nazwa serwera</span>
                <input
                  type="text"
                  value={draftName}
                  onChange={(e) => {
                    setDraftName(e.target.value);
                    setDraftError(null);
                  }}
                  style={{ backgroundColor: MUTED_INPUT_BG, borderColor: MUTED_BORDER }}
                  className="w-full h-8 px-3 rounded-xl border text-xs text-white focus:outline-none focus:border-[#9a7ec6]"
                />
              </label>
            )}

            <label className="block space-y-1">
              <span className="text-[10.5px] text-white">Adres serwera</span>
              <input
                type="text"
                autoFocus
                value={draftAddress}
                onChange={(e) => {
                  setDraftAddress(e.target.value);
                  setDraftError(null);
                }}
                style={{ backgroundColor: MUTED_INPUT_BG, borderColor: MUTED_BORDER }}
                className="w-full h-8 px-3 rounded-xl border text-xs text-white focus:outline-none focus:border-[#9a7ec6]"
              />
            </label>

            {draftError && (
              <div className="text-[10.5px] text-white text-center">{draftError}</div>
            )}

            <div className="space-y-1.5 pt-1">
              <button
                type="submit"
                style={btnStyle}
                className="w-full h-8 rounded-xl border text-[11px] font-medium text-white cursor-pointer hover:brightness-115"
              >
                {modalMode === 'direct' ? 'Dołącz do serwera' : 'Gotowe'}
              </button>
              <button
                type="button"
                onClick={() => setModalMode('none')}
                style={btnStyle}
                className="w-full h-8 rounded-xl border text-[11px] font-medium text-white cursor-pointer hover:brightness-115"
              >
                Anuluj
              </button>
            </div>
          </form>
        </div>
      )}
    </div>
  );
}
