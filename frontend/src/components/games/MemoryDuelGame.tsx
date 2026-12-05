import type { GameSessionView, RoomPlayer } from '../../types/game';

interface GameComponentProps {
  session: GameSessionView;
  players: RoomPlayer[];
  currentUserId: number;
  onAction: (actionType: string, payload?: Record<string, unknown>) => void;
}

export function MemoryDuelGame({ session, players, currentUserId, onAction }: GameComponentProps) {
  const cards = (session.state.cards as Array<string | null>) ?? [];
  const matched = (session.state.matched as boolean[]) ?? [];
  const openedIndices = (session.state.openedIndices as number[]) ?? [];
  const mismatchPair = (session.state.mismatchPair as number[]) ?? [];
  const moves = (session.state.moves as number) ?? 0;

  const isMyTurn = session.phase === 'ACTIVE' && session.turnUserId === currentUserId;
  const turnPlayer = players.find((p) => p.userId === session.turnUserId);

  return (
    <div className="space-y-5">
      <div className="flex flex-wrap items-center justify-between gap-2 text-xs">
        <span className="px-3 py-1.5 rounded-xl bg-[#F4EEFF] font-semibold">
          Toplam Hamle: <strong>{moves}</strong>
        </span>
        {session.phase === 'ACTIVE' && (
          <span
            className={`px-3 py-1.5 rounded-xl font-semibold ${
              isMyTurn ? 'bg-[#A7F3D0] text-[#2D2A4F]' : 'bg-[#FFD97A]/70 text-[#2D2A4F]'
            }`}
          >
            {isMyTurn ? 'Kart açma sırası sende!' : `Sıra: ${turnPlayer?.username ?? 'Oyuncu'}`}
          </span>
        )}
      </div>

      <div className="grid grid-cols-3 sm:grid-cols-4 gap-3 max-w-md mx-auto">
        {cards.map((icon, idx) => {
          const isMatched = Boolean(matched[idx]);
          const isOpened = openedIndices.includes(idx);
          const isMismatch = mismatchPair.includes(idx);
          const isRevealed = icon !== null;
          const disabled = !isMyTurn || isMatched || isOpened;

          return (
            <button
              key={idx}
              type="button"
              disabled={disabled}
              onClick={() => onAction('FLIP_CARD', { index: idx })}
              className={`aspect-square rounded-2xl text-3xl flex items-center justify-center transition-all border-2 ${
                isMatched
                  ? 'bg-[#A7F3D0]/80 border-emerald-500'
                  : isMismatch
                    ? 'bg-[#FFB8C8]/80 border-rose-400'
                    : isRevealed
                      ? 'bg-[#FFD97A]/70 border-[#FFD97A]'
                      : isMyTurn
                        ? 'bg-gradient-to-br from-[#9B7BFF] to-[#B79EFF] text-white border-[#9B7BFF] hover:scale-105 cursor-pointer'
                        : 'bg-[#E2D6FF] text-[#9B7BFF] border-[#9B7BFF]/20 cursor-not-allowed'
              }`}
            >
              {isRevealed ? icon : '🏝️'}
            </button>
          );
        })}
      </div>
    </div>
  );
}
