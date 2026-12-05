import { useEffect, useState } from 'react';
import { ArrowRight, CheckCircle2, Clock } from 'lucide-react';
import type { GameSessionView, RoomPlayer } from '../../types/game';

interface GameComponentProps {
  session: GameSessionView;
  players: RoomPlayer[];
  currentUserId: number;
  hostUserId: number;
  onAction: (actionType: string, payload?: Record<string, unknown>) => void;
}

const OPTION_LABELS = ['A', 'B', 'C', 'D'];

export function QuizArenaGame({
  session,
  players,
  currentUserId,
  hostUserId,
  onAction,
}: GameComponentProps) {
  const category = (session.state.category as string) ?? 'Genel Kültür';
  const questionText = (session.state.questionText as string) ?? '';
  const options = (session.state.options as string[]) ?? [];
  const answeredUserIds = (session.state.answeredUserIds as number[]) ?? [];
  const myAnswer = session.state.myAnswer as number | null | undefined;
  const correctOptionIndex = session.state.correctOptionIndex as number | null | undefined;

  const [remainingSec, setRemainingSec] = useState(session.roundDurationSeconds || 15);

  useEffect(() => {
    const updateTimer = () => {
      const elapsed = Math.floor((Date.now() - session.roundStartedAtEpochMs) / 1000);
      setRemainingSec(Math.max(0, (session.roundDurationSeconds || 15) - elapsed));
    };
    updateTimer();
    const id = window.setInterval(updateTimer, 500);
    return () => window.clearInterval(id);
  }, [session.roundStartedAtEpochMs, session.roundDurationSeconds]);

  const hasAnswered = myAnswer !== null && myAnswer !== undefined;
  const isHost = currentUserId === hostUserId;
  const canAdvance =
    session.phase === 'ROUND_END' || (session.phase === 'ACTIVE' && remainingSec === 0 && isHost);

  return (
    <div className="space-y-5">
      <div className="flex flex-wrap items-center justify-between gap-2 text-xs">
        <span className="px-3 py-1 rounded-full bg-[#FFD97A] font-bold">{category}</span>
        <span className="inline-flex items-center gap-1.5 px-3 py-1 rounded-full bg-[#F4EEFF] font-semibold">
          <Clock className="w-3.5 h-3.5 text-[#9B7BFF]" />
          {session.phase === 'ACTIVE' ? `${remainingSec} sn` : 'Tur Tamamlandı'}
        </span>
      </div>

      {/* Süre çubuğu */}
      {session.phase === 'ACTIVE' && (
        <div className="h-2 rounded-full bg-[#F4EEFF] overflow-hidden">
          <div
            className="h-full bg-[#9B7BFF] transition-all duration-500"
            style={{
              width: `${Math.min(
                100,
                (remainingSec / Math.max(1, session.roundDurationSeconds || 15)) * 100
              )}%`,
            }}
          />
        </div>
      )}

      <div className="rounded-2xl bg-[#F4EEFF]/80 p-5 border border-[#9B7BFF]/15">
        <h3 className="text-base sm:text-lg font-bold text-[#2D2A4F]">{questionText}</h3>
      </div>

      <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
        {options.map((opt, idx) => {
          const isSelected = myAnswer === idx;
          const isCorrect = correctOptionIndex === idx;
          const showResult = correctOptionIndex !== null && correctOptionIndex !== undefined;

          let btnStyle = 'bg-white border-[#9B7BFF]/20 hover:border-[#9B7BFF] hover:bg-[#F4EEFF]';
          if (showResult && isCorrect) {
            btnStyle = 'bg-[#A7F3D0] border-emerald-500 font-bold';
          } else if (showResult && isSelected && !isCorrect) {
            btnStyle = 'bg-[#FFB8C8] border-rose-400';
          } else if (isSelected) {
            btnStyle = 'bg-[#9B7BFF] text-white border-[#9B7BFF]';
          }

          return (
            <button
              key={idx}
              type="button"
              disabled={hasAnswered || session.phase !== 'ACTIVE'}
              onClick={() => onAction('SUBMIT_ANSWER', { optionIndex: idx })}
              className={`flex items-center gap-3 p-4 rounded-2xl border-2 text-left text-sm font-medium transition ${btnStyle} disabled:cursor-default`}
            >
              <span className="w-7 h-7 rounded-xl bg-[#F4EEFF] text-[#2D2A4F] font-bold text-xs flex items-center justify-center shrink-0">
                {OPTION_LABELS[idx] ?? idx + 1}
              </span>
              <span className="flex-1">{opt}</span>
              {showResult && isCorrect && <CheckCircle2 className="w-4 h-4 text-emerald-700 shrink-0" />}
            </button>
          );
        })}
      </div>

      <div className="flex flex-wrap items-center justify-between gap-3 text-xs">
        <span className="text-[#2D2A4F]/70">
          Yanıtlayanlar: {answeredUserIds.length} / {players.length}
        </span>

        {canAdvance && (
          <button
            type="button"
            onClick={() => onAction('NEXT_ROUND', {})}
            className="inline-flex items-center gap-1.5 px-4 py-2 rounded-xl bg-[#9B7BFF] text-white font-semibold hover:brightness-105 transition"
          >
            {session.round >= session.maxRounds ? 'Sonuçları Gör' : 'Sonraki Soru'}
            <ArrowRight className="w-4 h-4" />
          </button>
        )}
      </div>
    </div>
  );
}
