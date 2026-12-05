import type { GameSessionView, RoomPlayer } from '../../types/game';

interface GameComponentProps {
  session: GameSessionView;
  players: RoomPlayer[];
  currentUserId: number;
  onAction: (actionType: string, payload?: Record<string, unknown>) => void;
}

export function XoxArenaGame({ session, players, currentUserId, onAction }: GameComponentProps) {
  const board = (session.state.board as string[] | undefined) ?? Array(9).fill('');
  const symbols = (session.state.symbols as Record<string, string> | undefined) ?? {};
  const winningLine = (session.state.winningLine as number[] | undefined) ?? [];

  const isMyTurn = session.phase === 'ACTIVE' && session.turnUserId === currentUserId;
  const mySymbol = symbols[String(currentUserId)] ?? 'X';
  const turnPlayer = players.find((p) => p.userId === session.turnUserId);

  return (
    <div className="space-y-5">
      <div className="flex flex-wrap items-center justify-between gap-2 text-xs">
        <span className="px-3 py-1.5 rounded-xl bg-[#F4EEFF] font-semibold">
          Senin Sembolün: <strong className="text-[#9B7BFF]">{mySymbol}</strong>
        </span>
        {session.phase === 'ACTIVE' && (
          <span
            className={`px-3 py-1.5 rounded-xl font-semibold ${
              isMyTurn ? 'bg-[#A7F3D0] text-[#2D2A4F]' : 'bg-[#FFD97A]/70 text-[#2D2A4F]'
            }`}
          >
            {isMyTurn ? 'Hamle sırası sende!' : `Sıra: ${turnPlayer?.username ?? 'Rakip'}`}
          </span>
        )}
      </div>

      <div className="grid grid-cols-3 gap-3 max-w-xs mx-auto">
        {board.map((cell, idx) => {
          const isWinCell = winningLine.includes(idx);
          const disabled = !isMyTurn || cell !== '';
          return (
            <button
              key={idx}
              type="button"
              disabled={disabled}
              onClick={() => onAction('PLACE_MARK', { index: idx })}
              className={`aspect-square rounded-2xl text-4xl font-bold flex items-center justify-center transition-all shadow-xs border-2 ${
                isWinCell
                  ? 'bg-[#A7F3D0] border-emerald-500 scale-105'
                  : cell === 'X'
                    ? 'bg-[#EAE0FF] border-[#9B7BFF]/40 text-[#9B7BFF]'
                    : cell === 'O'
                      ? 'bg-[#FFE4EB] border-[#FFB8C8] text-[#D9487B]'
                      : isMyTurn
                        ? 'bg-white border-[#9B7BFF]/20 hover:border-[#9B7BFF] hover:bg-[#F4EEFF] cursor-pointer'
                        : 'bg-white/70 border-[#9B7BFF]/10 cursor-not-allowed'
              }`}
            >
              {cell}
            </button>
          );
        })}
      </div>
    </div>
  );
}
