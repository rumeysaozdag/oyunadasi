import { Dices, Flag, Sparkles } from 'lucide-react';
import type { GameSessionView, RoomPlayer } from '../../types/game';

export interface GameComponentProps {
  session: GameSessionView;
  players: RoomPlayer[];
  currentUserId: number;
  hostUserId: number;
  onAction: (actionType: string, payload?: Record<string, unknown>) => void;
}

interface PlayerPalette {
  name: string;
  bg: string;
  softBg: string;
  border: string;
  text: string;
  tokenBg: string;
  ring: string;
  startTile: number;
}

const PLAYER_PALETTES: PlayerPalette[] = [
  {
    name: 'Lila',
    bg: 'bg-[#9B7BFF]',
    softBg: 'bg-[#F4EEFF]',
    border: 'border-[#9B7BFF]',
    text: 'text-[#5B4BB7]',
    tokenBg: 'bg-gradient-to-br from-[#B59BFF] to-[#7D5BE8] text-white border-[#5B3CC4]',
    ring: 'ring-[#9B7BFF]',
    startTile: 0,
  },
  {
    name: 'Pembe',
    bg: 'bg-[#FF7AA2]',
    softBg: 'bg-[#FFF0F4]',
    border: 'border-[#FFB8C8]',
    text: 'text-[#C83E6B]',
    tokenBg: 'bg-gradient-to-br from-[#FFB8C8] to-[#EB5E89] text-white border-[#C43B66]',
    ring: 'ring-[#FF7AA2]',
    startTile: 7,
  },
  {
    name: 'Sarı',
    bg: 'bg-[#FFD97A]',
    softBg: 'bg-[#FFF9E6]',
    border: 'border-[#FFD97A]',
    text: 'text-[#A87500]',
    tokenBg: 'bg-gradient-to-br from-[#FFE79E] to-[#EBB22E] text-[#2D2A4F] border-[#C98E0C]',
    ring: 'ring-[#F4B942]',
    startTile: 14,
  },
  {
    name: 'Mint',
    bg: 'bg-[#A7F3D0]',
    softBg: 'bg-[#EAFFF5]',
    border: 'border-[#6EE7B7]',
    text: 'text-[#167956]',
    tokenBg: 'bg-gradient-to-br from-[#A7F3D0] to-[#34C68D] text-[#2D2A4F] border-[#1A9465]',
    ring: 'ring-[#34D399]',
    startTile: 21,
  },
];

// 28 karelik ada parkuru (8x8 dış çerçeve, saat yönünde 0..27)
const TRACK_COORDS: Array<{ row: number; col: number }> = [
  // Üst kenar: 0..7
  { row: 0, col: 0 },
  { row: 0, col: 1 },
  { row: 0, col: 2 },
  { row: 0, col: 3 },
  { row: 0, col: 4 },
  { row: 0, col: 5 },
  { row: 0, col: 6 },
  { row: 0, col: 7 },
  // Sağ kenar: 8..13
  { row: 1, col: 7 },
  { row: 2, col: 7 },
  { row: 3, col: 7 },
  { row: 4, col: 7 },
  { row: 5, col: 7 },
  { row: 6, col: 7 },
  // Alt kenar: 14..21
  { row: 7, col: 7 },
  { row: 7, col: 6 },
  { row: 7, col: 5 },
  { row: 7, col: 4 },
  { row: 7, col: 3 },
  { row: 7, col: 2 },
  { row: 7, col: 1 },
  { row: 7, col: 0 },
  // Sol kenar: 22..27
  { row: 6, col: 0 },
  { row: 5, col: 0 },
  { row: 4, col: 0 },
  { row: 3, col: 0 },
  { row: 2, col: 0 },
  { row: 1, col: 0 },
];

const DICE_PIPS: Record<number, number[]> = {
  1: [4],
  2: [2, 6],
  3: [2, 4, 6],
  4: [0, 2, 6, 8],
  5: [0, 2, 4, 6, 8],
  6: [0, 2, 3, 5, 6, 8],
};

function DiceFace({ value }: { value: number | null }) {
  if (value === null || value < 1 || value > 6) {
    return (
      <div className="w-14 h-14 rounded-2xl bg-[#F4EEFF] border-2 border-dashed border-[#9B7BFF]/45 flex items-center justify-center text-[#9B7BFF]">
        <Dices className="w-7 h-7" />
      </div>
    );
  }
  const activePips = DICE_PIPS[value] ?? [];
  return (
    <div
      className="w-14 h-14 rounded-2xl bg-white border-2 border-[#9B7BFF] shadow-md p-2 grid grid-cols-3 grid-rows-3 gap-1"
      aria-label={`Zar: ${value}`}
    >
      {Array.from({ length: 9 }, (_, i) => (
        <div key={i} className="flex items-center justify-center">
          {activePips.includes(i) && (
            <span className="w-2.5 h-2.5 rounded-full bg-[#2D2A4F]" />
          )}
        </div>
      ))}
    </div>
  );
}

interface TokenMarker {
  userId: number;
  playerIdx: number;
  tokenIdx: number;
  username: string;
}

export function LudoGame({
  session,
  players,
  currentUserId,
  onAction,
}: GameComponentProps) {
  const rawTokens =
    (session.state.tokens as Record<string, number[]> | undefined) ?? {};
  const rawIndices =
    (session.state.playerIndices as Record<string, number> | undefined) ?? {};
  const trackLength =
    typeof session.state.trackLength === 'number' ? session.state.trackLength : 28;
  const pendingDice =
    typeof session.state.pendingDice === 'number' ? session.state.pendingDice : null;
  const lastRoll =
    typeof session.state.lastRoll === 'number' ? session.state.lastRoll : null;
  const movableTokens = Array.isArray(session.state.movableTokens)
    ? (session.state.movableTokens as number[])
    : [];
  const lastMessage =
    typeof session.state.lastMessage === 'string'
      ? session.state.lastMessage
      : 'Zar atmak için sıranı bekle.';
  const eventLog = Array.isArray(session.state.eventLog)
    ? (session.state.eventLog as string[])
    : [];

  const isMyTurn = session.phase === 'ACTIVE' && session.turnUserId === currentUserId;
  const turnPlayer = players.find((p) => p.userId === session.turnUserId);
  const myTokens = rawTokens[String(currentUserId)] ?? [-1, -1];

  const getPlayerIndex = (userId: number) => {
    const idx = rawIndices[String(userId)];
    if (typeof idx === 'number') return idx;
    const orderIdx = session.playerOrder.indexOf(userId);
    return orderIdx >= 0 ? orderIdx : 0;
  };

  // Global karelerdeki taşları grupla
  const tileOccupants = new Map<number, TokenMarker[]>();
  for (const userId of session.playerOrder) {
    const pIdx = getPlayerIndex(userId);
    const pTokens = rawTokens[String(userId)] ?? [-1, -1];
    const playerInfo = players.find((p) => p.userId === userId);
    pTokens.forEach((localPos, tokenIdx) => {
      if (localPos >= 0 && localPos < trackLength) {
        const globalTile = (pIdx * 7 + localPos) % trackLength;
        const list = tileOccupants.get(globalTile) ?? [];
        list.push({
          userId,
          playerIdx: pIdx,
          tokenIdx,
          username: playerInfo?.username ?? `Oyuncu ${pIdx + 1}`,
        });
        tileOccupants.set(globalTile, list);
      }
    });
  }

  const handleRoll = () => {
    if (!isMyTurn || pendingDice !== null) return;
    onAction('ROLL_DICE');
  };

  const handleMoveToken = (tokenIndex: number) => {
    if (!isMyTurn || pendingDice === null || !movableTokens.includes(tokenIndex)) return;
    onAction('MOVE_TOKEN', { tokenIndex });
  };

  const describeTokenState = (pos: number) => {
    if (pos === -1) return 'Üste (6 gerekli)';
    if (pos >= trackLength) return 'Hedefte! 🏁';
    return `${pos + 1}/${trackLength}. adım`;
  };

  const describeTokenPreview = (pos: number, roll: number) => {
    if (pos === -1) return 'Üsten çık -> Başlangıç';
    if (pos + roll === trackLength) return 'Hedefe ulaş (+50)';
    return `${pos + 1}. adım -> ${pos + roll + 1}. adım`;
  };

  return (
    <div className="space-y-5 text-[#2D2A4F]">
      {/* Oyuncu Renkleri & Sıra Durumu */}
      <div className="flex flex-wrap items-center justify-between gap-2 text-xs">
        <div className="flex flex-wrap items-center gap-2">
          {session.playerOrder.map((uid) => {
            const pIdx = getPlayerIndex(uid);
            const palette = PLAYER_PALETTES[pIdx % PLAYER_PALETTES.length];
            const player = players.find((p) => p.userId === uid);
            const pTokens = rawTokens[String(uid)] ?? [-1, -1];
            const finishedCount = pTokens.filter((t) => t >= trackLength).length;
            const isActiveTurn = session.turnUserId === uid && session.phase === 'ACTIVE';

            return (
              <div
                key={uid}
                className={`inline-flex items-center gap-2 px-3 py-1.5 rounded-xl border font-semibold transition ${
                  palette.softBg
                } ${isActiveTurn ? `${palette.border} ring-2 ${palette.ring}/40` : 'border-transparent'}`}
              >
                <span className={`w-3.5 h-3.5 rounded-full ${palette.bg} shadow-xs`} />
                <span className="truncate max-w-[100px]">
                  {player?.username ?? `Oyuncu ${pIdx + 1}`}
                </span>
                {uid === currentUserId && (
                  <span className="text-[10px] px-1.5 py-0.5 rounded-md bg-white text-[#9B7BFF] font-bold">
                    Sen
                  </span>
                )}
                <span className="text-[10px] px-1.5 py-0.5 rounded-md bg-white/80 text-[#2D2A4F]/75">
                  🏁 {finishedCount}/2
                </span>
              </div>
            );
          })}
        </div>

        {session.phase === 'ACTIVE' && (
          <span
            className={`px-3 py-1.5 rounded-xl font-bold ${
              isMyTurn ? 'bg-[#A7F3D0] text-[#2D2A4F]' : 'bg-[#FFD97A]/70 text-[#2D2A4F]'
            }`}
          >
            {isMyTurn
              ? pendingDice !== null
                ? `Zar ${pendingDice} — Taşını seç!`
                : 'Zar atma sırası sende!'
              : `Sıra: ${turnPlayer?.username ?? 'Rakip'}`}
          </span>
        )}
      </div>

      {/* Ana Alan: 28 Karelik Ada Tahtası + Kontrol Paneli */}
      <div className="grid grid-cols-1 lg:grid-cols-12 gap-5 items-start">
        {/* 8x8 Ada Parkuru */}
        <div className="lg:col-span-7">
          <div className="max-w-md w-full mx-auto p-2.5 sm:p-3.5 rounded-3xl bg-gradient-to-br from-[#F4EEFF] via-[#FFF9F2] to-[#E9FFF5] border-2 border-[#9B7BFF]/30 shadow-md">
            <div className="grid grid-cols-8 grid-rows-8 gap-1 sm:gap-1.5 aspect-square relative">
              {/* 28 Dış Kare */}
              {TRACK_COORDS.map((coord, globalIdx) => {
                const startOwnerIdx = PLAYER_PALETTES.findIndex(
                  (p) => p.startTile === globalIdx
                );
                const startPalette =
                  startOwnerIdx >= 0 && startOwnerIdx < session.playerOrder.length
                    ? PLAYER_PALETTES[startOwnerIdx]
                    : null;
                const occupants = tileOccupants.get(globalIdx) ?? [];

                return (
                  <div
                    key={globalIdx}
                    style={{
                      gridRowStart: coord.row + 1,
                      gridColumnStart: coord.col + 1,
                    }}
                    className={`relative rounded-xl border flex flex-col items-center justify-center p-0.5 transition ${
                      startPalette
                        ? `${startPalette.softBg} ${startPalette.border} border-2`
                        : 'bg-white/90 border-[#9B7BFF]/20'
                    }`}
                  >
                    <span className="absolute top-0.5 left-1 text-[8px] sm:text-[9px] font-bold text-[#2D2A4F]/40 leading-none">
                      {globalIdx + 1}
                    </span>
                    {startPalette && occupants.length === 0 && (
                      <span className={`text-[9px] font-bold ${startPalette.text}`}>★</span>
                    )}
                    {occupants.length > 0 && (
                      <div className="flex flex-wrap items-center justify-center gap-0.5 z-10">
                        {occupants.map((occ) => {
                          const pal = PLAYER_PALETTES[occ.playerIdx % PLAYER_PALETTES.length];
                          const canClick =
                            isMyTurn &&
                            occ.userId === currentUserId &&
                            pendingDice !== null &&
                            movableTokens.includes(occ.tokenIdx);

                          return (
                            <button
                              key={`${occ.userId}-${occ.tokenIdx}`}
                              type="button"
                              disabled={!canClick}
                              onClick={() => handleMoveToken(occ.tokenIdx)}
                              title={`${occ.username} — Taş ${occ.tokenIdx + 1}`}
                              className={`w-5 h-5 sm:w-6 sm:h-6 rounded-full border-2 text-[9px] sm:text-[10px] font-extrabold flex items-center justify-center shadow-sm transition ${
                                pal.tokenBg
                              } ${
                                canClick
                                  ? 'ring-2 ring-[#2D2A4F] animate-bounce cursor-pointer scale-110'
                                  : 'cursor-default'
                              }`}
                            >
                              {occ.tokenIdx + 1}
                            </button>
                          );
                        })}
                      </div>
                    )}
                  </div>
                );
              })}

              {/* Orta 6x6 Ada Merkezi */}
              <div
                style={{
                  gridRow: '2 / span 6',
                  gridColumn: '2 / span 6',
                }}
                className="rounded-2xl bg-white/85 border border-[#9B7BFF]/25 p-3 flex flex-col items-center justify-between text-center shadow-inner"
              >
                <div className="flex items-center gap-1.5 text-[11px] font-bold text-[#9B7BFF]">
                  <Sparkles className="w-3.5 h-3.5" />
                  <span>Ada Parkuru (28 Kare)</span>
                </div>

                {/* Zar Alanı */}
                <div className="flex flex-col items-center gap-2 my-1">
                  <DiceFace value={pendingDice ?? lastRoll} />
                  {session.phase === 'ACTIVE' && (
                    <button
                      type="button"
                      disabled={!isMyTurn || pendingDice !== null}
                      onClick={handleRoll}
                      className={`px-4 py-2 rounded-xl text-xs font-bold inline-flex items-center gap-1.5 transition shadow-sm ${
                        isMyTurn && pendingDice === null
                          ? 'bg-[#9B7BFF] text-white hover:brightness-105 cursor-pointer'
                          : 'bg-[#F4EEFF] text-[#2D2A4F]/40 cursor-not-allowed'
                      }`}
                    >
                      <Dices className="w-4 h-4" />
                      {pendingDice !== null ? `Zar: ${pendingDice}` : 'Zar At'}
                    </button>
                  )}
                </div>

                {/* Üs ve Hedef Özeti */}
                <div className="w-full grid grid-cols-2 gap-1.5 text-[10px]">
                  {session.playerOrder.map((uid) => {
                    const pIdx = getPlayerIndex(uid);
                    const pal = PLAYER_PALETTES[pIdx % PLAYER_PALETTES.length];
                    const pTokens = rawTokens[String(uid)] ?? [-1, -1];
                    const homeCount = pTokens.filter((t) => t === -1).length;
                    const doneCount = pTokens.filter((t) => t >= trackLength).length;
                    return (
                      <div
                        key={uid}
                        className={`rounded-lg px-2 py-1 ${pal.softBg} border ${pal.border}/40 flex items-center justify-between`}
                      >
                        <span className={`font-bold truncate ${pal.text}`}>{pal.name}</span>
                        <span className="text-[#2D2A4F]/75 shrink-0">
                          Üs:{homeCount} 🏁:{doneCount}
                        </span>
                      </div>
                    );
                  })}
                </div>
              </div>
            </div>
          </div>
        </div>

        {/* Sağ Panel: Taş Seçimi ve Durum Günlüğü */}
        <div className="lg:col-span-5 space-y-4">
          {/* Son Durum Mesajı */}
          <div className="rounded-2xl p-4 bg-[#F4EEFF] border border-[#9B7BFF]/30">
            <p className="text-[11px] font-bold uppercase tracking-wide text-[#9B7BFF] mb-1">
              Son Hamle
            </p>
            <p className="text-sm font-semibold text-[#2D2A4F]">{lastMessage}</p>
          </div>

          {/* Kendi Taşların / Hamle Butonları */}
          <div className="rounded-2xl p-4 bg-white border border-[#9B7BFF]/20 space-y-3">
            <div className="flex items-center justify-between">
              <h4 className="text-xs font-bold text-[#2D2A4F] flex items-center gap-1.5">
                <Flag className="w-4 h-4 text-[#9B7BFF]" />
                Senin Taşların
              </h4>
              {isMyTurn && pendingDice !== null && (
                <span className="text-[11px] font-bold px-2 py-0.5 rounded-full bg-[#A7F3D0] text-[#2D2A4F]">
                  Taş Seç (Zar: {pendingDice})
                </span>
              )}
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-1 gap-2.5">
              {[0, 1].map((tokenIdx) => {
                const pos = myTokens[tokenIdx] ?? -1;
                const canMove =
                  isMyTurn && pendingDice !== null && movableTokens.includes(tokenIdx);
                const myPalette =
                  PLAYER_PALETTES[getPlayerIndex(currentUserId) % PLAYER_PALETTES.length];

                return (
                  <button
                    key={tokenIdx}
                    type="button"
                    disabled={!canMove}
                    onClick={() => handleMoveToken(tokenIdx)}
                    className={`w-full text-left p-3 rounded-2xl border-2 transition flex items-center justify-between gap-3 ${
                      canMove
                        ? `${myPalette.softBg} ${myPalette.border} hover:brightness-98 shadow-sm cursor-pointer`
                        : 'bg-[#F9F7FF] border-[#9B7BFF]/15 opacity-80 cursor-default'
                    }`}
                  >
                    <div className="flex items-center gap-2.5 min-w-0">
                      <span
                        className={`w-8 h-8 rounded-full border-2 text-xs font-extrabold flex items-center justify-center shrink-0 ${myPalette.tokenBg}`}
                      >
                        {tokenIdx + 1}
                      </span>
                      <div className="min-w-0">
                        <p className="text-xs font-bold">Taş {tokenIdx + 1}</p>
                        <p className="text-[11px] text-[#2D2A4F]/70 truncate">
                          {canMove && pendingDice !== null
                            ? describeTokenPreview(pos, pendingDice)
                            : describeTokenState(pos)}
                        </p>
                      </div>
                    </div>
                    {canMove && (
                      <span className="px-2.5 py-1 rounded-xl bg-[#9B7BFF] text-white text-[11px] font-bold shrink-0">
                        Oynat
                      </span>
                    )}
                  </button>
                );
              })}
            </div>
          </div>

          {/* Oyun Günlüğü */}
          <div className="rounded-2xl p-4 bg-white/85 border border-[#9B7BFF]/15 space-y-2">
            <h4 className="text-xs font-bold text-[#2D2A4F]/75">Hamle Geçmişi</h4>
            <ul className="space-y-1.5 text-xs text-[#2D2A4F]/80">
              {eventLog.length === 0 ? (
                <li className="text-[#2D2A4F]/50">Henüz hamle yapılmadı.</li>
              ) : (
                eventLog.map((entry, idx) => (
                  <li
                    key={`${idx}-${entry}`}
                    className={`px-2.5 py-1.5 rounded-xl ${
                      idx === 0 ? 'bg-[#FFF9E6] font-semibold' : 'bg-[#F4EEFF]/50'
                    }`}
                  >
                    {entry}
                  </li>
                ))
              )}
            </ul>
          </div>
        </div>
      </div>

      <p className="text-center text-[11px] text-[#2D2A4F]/60">
        Üsten çıkmak için 6 at! Rakip taş kırmak +30 puan, taşı hedefe ulaştırmak +50 puan, iki taşı bitirmek +150 puan kazandırır.
      </p>
    </div>
  );
}
