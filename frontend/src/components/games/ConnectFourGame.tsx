import { useState } from 'react';
import { ChevronDown } from 'lucide-react';
import type { GameSessionView, RoomPlayer } from '../../types/game';

interface GameComponentProps {
  session: GameSessionView;
  players: RoomPlayer[];
  currentUserId: number;
  onAction: (actionType: string, payload?: Record<string, unknown>) => void;
}

interface LastMove {
  row: number;
  col: number;
  index: number;
}

export function ConnectFourGame({
  session,
  players,
  currentUserId,
  onAction,
}: GameComponentProps) {
  const rows = typeof session.state.rows === 'number' ? session.state.rows : 6;
  const cols = typeof session.state.cols === 'number' ? session.state.cols : 7;
  const rawBoard = session.state.board as number[] | undefined;
  const board =
    Array.isArray(rawBoard) && rawBoard.length === rows * cols
      ? rawBoard
      : Array<number>(rows * cols).fill(0);
  const playerNumbers =
    (session.state.playerNumbers as Record<string, number> | undefined) ?? {};
  const winningCells =
    (session.state.winningCells as number[] | undefined) ?? [];
  const lastMove = (session.state.lastMove as LastMove | null | undefined) ?? null;

  const [hoveredCol, setHoveredCol] = useState<number | null>(null);

  const isMyTurn = session.phase === 'ACTIVE' && session.turnUserId === currentUserId;
  const myNumber = playerNumbers[String(currentUserId)] ?? 1;
  const turnPlayer = players.find((p) => p.userId === session.turnUserId);

  const player1 = players.find((p) => playerNumbers[String(p.userId)] === 1);
  const player2 = players.find((p) => playerNumbers[String(p.userId)] === 2);

  const isColumnFull = (col: number) => board[col] !== 0;

  const handleDrop = (col: number) => {
    if (!isMyTurn || isColumnFull(col)) return;
    onAction('DROP_DISC', { column: col });
  };

  return (
    <div className="space-y-5">
      {/* Oyuncu Renkleri ve Sıra Göstergesi */}
      <div className="flex flex-wrap items-center justify-between gap-2 text-xs">
        <div className="flex flex-wrap items-center gap-2">
          <span className="inline-flex items-center gap-2 px-3 py-1.5 rounded-xl bg-[#F4EEFF] font-semibold">
            <span className="w-3.5 h-3.5 rounded-full bg-[#FFD97A] border border-[#D99B00]/50 shadow-xs" />
            <span>{player1?.username ?? 'Oyuncu 1'}</span>
            {myNumber === 1 && (
              <span className="text-[10px] px-1.5 py-0.5 rounded-md bg-white text-[#9B7BFF] font-bold">
                Sen
              </span>
            )}
          </span>
          <span className="inline-flex items-center gap-2 px-3 py-1.5 rounded-xl bg-[#FFF0F4] font-semibold">
            <span className="w-3.5 h-3.5 rounded-full bg-[#FF7AA2] border border-[#D9487B]/50 shadow-xs" />
            <span>{player2?.username ?? 'Oyuncu 2'}</span>
            {myNumber === 2 && (
              <span className="text-[10px] px-1.5 py-0.5 rounded-md bg-white text-[#D9487B] font-bold">
                Sen
              </span>
            )}
          </span>
        </div>

        {session.phase === 'ACTIVE' && (
          <span
            className={`px-3 py-1.5 rounded-xl font-semibold ${
              isMyTurn ? 'bg-[#A7F3D0] text-[#2D2A4F]' : 'bg-[#FFD97A]/70 text-[#2D2A4F]'
            }`}
          >
            {isMyTurn
              ? 'Disk bırakma sırası sende!'
              : `Sıra: ${turnPlayer?.username ?? 'Rakip'}`}
          </span>
        )}
      </div>

      {/* Tahta ve Sütun Seçiciler */}
      <div className="max-w-md w-full mx-auto space-y-2 select-none">
        {/* Üst Sütun Bırakma Butonları */}
        <div className="grid grid-cols-7 gap-1.5 sm:gap-2 px-2.5 sm:px-4">
          {Array.from({ length: cols }, (_, col) => {
            const full = isColumnFull(col);
            const canDrop = isMyTurn && !full;
            const isHovered = hoveredCol === col && canDrop;

            return (
              <button
                key={col}
                type="button"
                disabled={!canDrop}
                onClick={() => handleDrop(col)}
                onMouseEnter={() => setHoveredCol(col)}
                onMouseLeave={() => setHoveredCol((prev) => (prev === col ? null : prev))}
                aria-label={`${col + 1}. sütuna disk bırak`}
                className={`h-8 sm:h-9 rounded-xl flex items-center justify-center transition-all ${
                  canDrop
                    ? isHovered
                      ? myNumber === 1
                        ? 'bg-[#FFD97A] text-[#2D2A4F] shadow-sm -translate-y-0.5 cursor-pointer'
                        : 'bg-[#FF7AA2] text-white shadow-sm -translate-y-0.5 cursor-pointer'
                      : 'bg-[#EAE0FF] text-[#5B4BB7] hover:bg-[#DDD0FF] cursor-pointer'
                    : 'bg-[#F4EEFF]/60 text-[#2D2A4F]/25 cursor-not-allowed'
                }`}
              >
                <ChevronDown className="w-4 h-4 sm:w-5 sm:h-5" />
              </button>
            );
          })}
        </div>

        {/* Derin Lila-Mavi Oyun Çerçevesi */}
        <div
          className="rounded-3xl p-2.5 sm:p-4 bg-gradient-to-b from-[#5549A8] via-[#463C91] to-[#372E78] border-2 border-[#9B7BFF]/45 shadow-lg"
          onMouseLeave={() => setHoveredCol(null)}
        >
          <div className="grid grid-cols-7 gap-1.5 sm:gap-2.5">
            {board.map((cell, idx) => {
              const col = idx % cols;
              const full = isColumnFull(col);
              const canDrop = isMyTurn && !full;
              const isWinCell = winningCells.includes(idx);
              const isLastMove = lastMove?.index === idx && cell !== 0;
              const isColHighlighted = hoveredCol === col && canDrop && cell === 0;

              let discClasses =
                'bg-[#F4EEFF] border-[#2D2A4F]/15 shadow-inner';
              if (cell === 1) {
                discClasses =
                  'bg-gradient-to-br from-[#FFE69A] via-[#FFD97A] to-[#F4B942] border-[#E5A31A] shadow-md';
              } else if (cell === 2) {
                discClasses =
                  'bg-gradient-to-br from-[#FFB0C8] via-[#FF7AA2] to-[#E65584] border-[#CC3D6B] shadow-md';
              } else if (isColHighlighted) {
                discClasses =
                  myNumber === 1
                    ? 'bg-[#FFF3CC] border-[#FFD97A]/80 shadow-inner'
                    : 'bg-[#FFE0EA] border-[#FF7AA2]/80 shadow-inner';
              }

              return (
                <button
                  key={idx}
                  type="button"
                  disabled={!canDrop}
                  onClick={() => handleDrop(col)}
                  onMouseEnter={() => setHoveredCol(col)}
                  aria-label={`Satır ${Math.floor(idx / cols) + 1}, Sütun ${col + 1}`}
                  className={`relative aspect-square rounded-full border-2 transition-all duration-150 flex items-center justify-center ${discClasses} ${
                    canDrop ? 'cursor-pointer' : 'cursor-default'
                  } ${
                    isWinCell
                      ? 'ring-4 ring-[#A7F3D0] ring-offset-2 ring-offset-[#463C91] scale-105 z-10'
                      : isLastMove
                        ? 'ring-3 ring-white/80 animate-pulse'
                        : ''
                  }`}
                >
                  {isWinCell && (
                    <span className="w-2.5 h-2.5 sm:w-3 sm:h-3 rounded-full bg-white/90 shadow-xs" />
                  )}
                  {!isWinCell && isLastMove && (
                    <span className="w-2 h-2 rounded-full bg-white/80" />
                  )}
                </button>
              );
            })}
          </div>
        </div>

        <p className="text-center text-[11px] text-[#2D2A4F]/60 pt-1">
          Sıra sendeyken bir sütuna dokun; diskin yerçekimiyle en alttaki boş göze düşer.
        </p>
      </div>
    </div>
  );
}
