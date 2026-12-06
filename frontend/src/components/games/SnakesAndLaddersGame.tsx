import { Dices, Trophy } from 'lucide-react';
import type { GameSessionView, RoomPlayer } from '../../types/game';
import { useAppStore } from '../../store/useAppStore';

export interface GameComponentProps {
  session: GameSessionView;
  players: RoomPlayer[];
  currentUserId: number;
  hostUserId: number;
  onAction: (actionType: string, payload?: Record<string, unknown>) => void;
}

const DEFAULT_LADDERS: Record<string, number> = {
  '4': 16,
  '11': 26,
  '20': 34,
  '29': 42,
};

const DEFAULT_SNAKES: Record<string, number> = {
  '18': 7,
  '31': 19,
  '40': 24,
  '47': 33,
};

const TOKEN_COLORS = [
  { ring: 'border-[#5B3CC4]', bg: 'bg-[#9B7BFF]', soft: 'bg-[#F4EEFF]', label: 'Lila' },
  { ring: 'border-[#C43B66]', bg: 'bg-[#FF7AA2]', soft: 'bg-[#FFF0F4]', label: 'Pembe' },
  { ring: 'border-[#C98E0C]', bg: 'bg-[#FFD97A]', soft: 'bg-[#FFF9E6]', label: 'Sarı' },
  { ring: 'border-[#1A9465]', bg: 'bg-[#34C68D]', soft: 'bg-[#EAFFF5]', label: 'Mint' },
];

const DICE_PIPS: Record<number, number[]> = {
  1: [4],
  2: [2, 6],
  3: [2, 4, 6],
  4: [0, 2, 6, 8],
  5: [0, 2, 4, 6, 8],
  6: [0, 2, 3, 5, 6, 8],
};

function DiceVisual({ roll }: { roll: number | null }) {
  if (roll === null || roll < 1 || roll > 6) {
    return (
      <div className="w-12 h-12 rounded-2xl bg-white border-2 border-dashed border-[#9B7BFF]/45 flex items-center justify-center text-[#9B7BFF] shrink-0">
        <Dices className="w-6 h-6" />
      </div>
    );
  }
  const pips = DICE_PIPS[roll] ?? [];
  return (
    <div
      className="w-12 h-12 rounded-2xl bg-white border-2 border-[#9B7BFF] shadow-sm p-1.5 grid grid-cols-3 grid-rows-3 gap-0.5 shrink-0"
      aria-label={`Zar: ${roll}`}
    >
      {Array.from({ length: 9 }, (_, i) => (
        <div key={i} className="flex items-center justify-center">
          {pips.includes(i) && (
            <span className="w-2 h-2 rounded-full bg-[#2D2A4F]" />
          )}
        </div>
      ))}
    </div>
  );
}

// 50'den 1'e 5 satır x 10 sütun zig-zag (boustrophedon) sıralama
function buildBoardSquares(): number[] {
  const squares: number[] = [];
  for (let rowFromTop = 0; rowFromTop < 5; rowFromTop++) {
    const rowFromBottom = 4 - rowFromTop;
    const start = rowFromBottom * 10 + 1;
    const rowNums = Array.from({ length: 10 }, (_, idx) => start + idx);
    if (rowFromBottom % 2 === 1) {
      rowNums.reverse();
    }
    squares.push(...rowNums);
  }
  return squares;
}

const BOARD_SQUARES = buildBoardSquares();

export function SnakesAndLaddersGame({
  session,
  players,
  currentUserId,
  onAction,
}: GameComponentProps) {
  const avatars = useAppStore((s) => s.avatars);

  const positions =
    (session.state.positions as Record<string, number> | undefined) ?? {};
  const ladders =
    (session.state.ladders as Record<string, number> | undefined) ?? DEFAULT_LADDERS;
  const snakes =
    (session.state.snakes as Record<string, number> | undefined) ?? DEFAULT_SNAKES;
  const lastRoll =
    typeof session.state.lastRoll === 'number' ? session.state.lastRoll : null;
  const lastEvent =
    typeof session.state.lastEvent === 'string'
      ? session.state.lastEvent
      : 'Zar atarak 50. kareye ilk ulaşan ol!';
  const lastEventType =
    typeof session.state.lastEventType === 'string'
      ? session.state.lastEventType
      : 'START';

  const isMyTurn = session.phase === 'ACTIVE' && session.turnUserId === currentUserId;
  const turnPlayer = players.find((p) => p.userId === session.turnUserId);

  const getAvatarEmoji = (avatarId: string) => {
    const found = avatars.find((a) => a.id === avatarId);
    return found?.emoji ?? '🐢';
  };

  const handleRollDice = () => {
    if (!isMyTurn) return;
    onAction('ROLL_DICE');
  };

  const bannerClasses =
    lastEventType === 'LADDER'
      ? 'bg-[#EAFFF5] border-[#34C68D] text-[#14533C]'
      : lastEventType === 'SNAKE'
        ? 'bg-[#FFF0F4] border-[#FFB8C8] text-[#9E2A52]'
        : lastEventType === 'WIN'
          ? 'bg-[#FFF8DF] border-[#FFD97A] text-[#2D2A4F]'
          : 'bg-[#F4EEFF] border-[#9B7BFF]/35 text-[#2D2A4F]';

  const playersAtStart = session.playerOrder.filter(
    (uid) => (positions[String(uid)] ?? 0) === 0
  );

  return (
    <div className="space-y-5 text-[#2D2A4F]">
      {/* Üst Oyuncu Konumları + Zar At Kontrolü */}
      <div className="flex flex-col md:flex-row md:items-center justify-between gap-3">
        <div className="flex flex-wrap items-center gap-2">
          {session.playerOrder.map((uid, idx) => {
            const player = players.find((p) => p.userId === uid);
            const pos = positions[String(uid)] ?? 0;
            const palette = TOKEN_COLORS[idx % TOKEN_COLORS.length];
            const isTurn = session.phase === 'ACTIVE' && session.turnUserId === uid;

            return (
              <div
                key={uid}
                className={`inline-flex items-center gap-2 px-3 py-1.5 rounded-xl border text-xs font-semibold transition ${
                  palette.soft
                } ${isTurn ? `${palette.ring} border-2 shadow-xs` : 'border-transparent'}`}
              >
                <span
                  className={`w-6 h-6 rounded-full ${palette.bg} border ${palette.ring} flex items-center justify-center text-xs`}
                >
                  {getAvatarEmoji(player?.avatarId ?? '')}
                </span>
                <span className="truncate max-w-[95px]">
                  {player?.username ?? `Oyuncu ${idx + 1}`}
                </span>
                {uid === currentUserId && (
                  <span className="text-[10px] px-1.5 py-0.5 rounded-md bg-white text-[#9B7BFF] font-bold">
                    Sen
                  </span>
                )}
                <span className="text-[11px] font-extrabold text-[#2D2A4F]/80">
                  Kare {pos}
                </span>
              </div>
            );
          })}
        </div>

        {/* Zar ve Büyük Zar At Butonu */}
        <div className="flex items-center gap-3 self-start md:self-auto">
          <DiceVisual roll={lastRoll} />
          <button
            type="button"
            disabled={!isMyTurn}
            onClick={handleRollDice}
            className={`px-5 py-3 rounded-2xl text-sm font-extrabold inline-flex items-center gap-2 shadow-md transition ${
              isMyTurn
                ? 'bg-gradient-to-r from-[#9B7BFF] to-[#7D5BE8] text-white hover:brightness-105 cursor-pointer'
                : 'bg-[#F4EEFF] text-[#2D2A4F]/40 cursor-not-allowed shadow-none'
            }`}
          >
            <Dices className="w-5 h-5" />
            {isMyTurn
              ? 'Zar At'
              : session.phase === 'FINISHED'
                ? 'Oyun Bitti'
                : `Sıra: ${turnPlayer?.username ?? 'Rakip'}`}
          </button>
        </div>
      </div>

      {/* Son Zar & Olay Bannerı */}
      <div
        className={`rounded-2xl px-4 py-3 border text-xs sm:text-sm font-semibold flex items-center justify-between gap-3 ${bannerClasses}`}
      >
        <span>{lastEvent}</span>
        {lastRoll !== null && (
          <span className="px-2.5 py-1 rounded-xl bg-white/80 text-[#2D2A4F] text-xs font-extrabold shrink-0">
            Zar: {lastRoll}
          </span>
        )}
      </div>

      {/* 10x5 Oyun Tahtası (50'den 1'e) */}
      <div className="overflow-x-auto pb-1">
        <div className="min-w-[560px] p-2.5 sm:p-3.5 rounded-3xl bg-gradient-to-b from-[#F4EEFF] via-white to-[#EAFFF5] border-2 border-[#9B7BFF]/30 shadow-md">
          <div className="grid grid-cols-10 gap-1 sm:gap-1.5">
            {BOARD_SQUARES.map((squareNum) => {
              const ladderTarget = ladders[String(squareNum)];
              const snakeTarget = snakes[String(squareNum)];
              const isFinish = squareNum === 50;
              const isLadder = typeof ladderTarget === 'number';
              const isSnake = typeof snakeTarget === 'number';

              const occupants = session.playerOrder.filter(
                (uid) => (positions[String(uid)] ?? 0) === squareNum
              );

              let cellBg =
                squareNum % 2 === 0
                  ? 'bg-[#FAF7FF] border-[#9B7BFF]/15'
                  : 'bg-white border-[#9B7BFF]/15';
              if (isFinish) {
                cellBg =
                  'bg-gradient-to-br from-[#FFF3C4] via-[#FFD97A] to-[#F4B942] border-[#D99B00]';
              } else if (isLadder) {
                cellBg = 'bg-[#E6FFF4] border-[#6EE7B7]';
              } else if (isSnake) {
                cellBg = 'bg-[#FFF0F4] border-[#FFB8C8]';
              }

              return (
                <div
                  key={squareNum}
                  className={`relative min-h-[58px] sm:min-h-[68px] rounded-xl border p-1 flex flex-col justify-between transition ${cellBg}`}
                >
                  {/* Kare Numarası ve Merdiven / Yılan Rozeti */}
                  <div className="flex items-start justify-between gap-0.5">
                    <span
                      className={`text-[10px] sm:text-[11px] font-extrabold leading-none ${
                        isFinish ? 'text-[#2D2A4F]' : 'text-[#2D2A4F]/65'
                      }`}
                    >
                      {squareNum}
                    </span>

                    {isFinish && <Trophy className="w-3.5 h-3.5 text-[#2D2A4F]" />}
                    {isLadder && (
                      <span
                        title={`Merdiven: ${squareNum} -> ${ladderTarget}`}
                        className="text-[9px] font-extrabold px-1 py-0.5 rounded-md bg-[#A7F3D0] text-[#14533C] leading-none"
                      >
                        🪜{ladderTarget}
                      </span>
                    )}
                    {isSnake && (
                      <span
                        title={`Yılan: ${squareNum} -> ${snakeTarget}`}
                        className="text-[9px] font-extrabold px-1 py-0.5 rounded-md bg-[#FFB8C8] text-[#8E2249] leading-none"
                      >
                        🐍{snakeTarget}
                      </span>
                    )}
                  </div>

                  {/* Karedeki Oyuncu Avatar Taşları */}
                  {occupants.length > 0 && (
                    <div className="flex flex-wrap items-center justify-center gap-0.5 mt-auto pt-1">
                      {occupants.map((uid) => {
                        const orderIdx = session.playerOrder.indexOf(uid);
                        const pal = TOKEN_COLORS[Math.max(0, orderIdx) % TOKEN_COLORS.length];
                        const player = players.find((p) => p.userId === uid);
                        const isMe = uid === currentUserId;

                        return (
                          <span
                            key={uid}
                            title={`${player?.username ?? 'Oyuncu'} (Kare ${squareNum})`}
                            className={`w-6 h-6 sm:w-7 sm:h-7 rounded-full border-2 ${pal.bg} ${pal.ring} flex items-center justify-center text-xs shadow-sm ${
                              isMe ? 'ring-2 ring-[#2D2A4F] scale-105' : ''
                            }`}
                          >
                            {getAvatarEmoji(player?.avatarId ?? '')}
                          </span>
                        );
                      })}
                    </div>
                  )}
                </div>
              );
            })}
          </div>
        </div>
      </div>

      {/* Başlangıç Alanı (Kare 0) ve Merdiven / Yılan Rehberi */}
      <div className="flex flex-wrap items-center justify-between gap-3 text-xs">
        <div className="flex items-center gap-2 px-3 py-2 rounded-2xl bg-[#F4EEFF]/70 border border-[#9B7BFF]/20">
          <span className="font-bold text-[#2D2A4F]/75">Başlangıç (0):</span>
          {playersAtStart.length === 0 ? (
            <span className="text-[#2D2A4F]/50">Herkes parkurda!</span>
          ) : (
            <div className="flex items-center gap-1.5">
              {playersAtStart.map((uid) => {
                const orderIdx = session.playerOrder.indexOf(uid);
                const pal = TOKEN_COLORS[Math.max(0, orderIdx) % TOKEN_COLORS.length];
                const player = players.find((p) => p.userId === uid);
                return (
                  <span
                    key={uid}
                    title={player?.username ?? 'Oyuncu'}
                    className={`w-6 h-6 rounded-full border-2 ${pal.bg} ${pal.ring} flex items-center justify-center text-xs`}
                  >
                    {getAvatarEmoji(player?.avatarId ?? '')}
                  </span>
                );
              })}
            </div>
          )}
        </div>

        <div className="flex flex-wrap items-center gap-2 text-[11px] font-semibold">
          <span className="px-2.5 py-1 rounded-xl bg-[#E6FFF4] border border-[#6EE7B7] text-[#14533C]">
            🪜 Merdiven (+15 puan): 4→16, 11→26, 20→34, 29→42
          </span>
          <span className="px-2.5 py-1 rounded-xl bg-[#FFF0F4] border border-[#FFB8C8] text-[#8E2249]">
            🐍 Yılan: 18→7, 31→19, 40→24, 47→33
          </span>
        </div>
      </div>
    </div>
  );
}
