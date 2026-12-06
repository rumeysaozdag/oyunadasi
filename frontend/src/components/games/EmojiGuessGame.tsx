import { useEffect, useState } from 'react';
import { ArrowRight, CheckCircle2, Clock, Sparkles } from 'lucide-react';
import type { GameSessionView, RoomPlayer } from '../../types/game';

export interface GameComponentProps {
  session: GameSessionView;
  players: RoomPlayer[];
  currentUserId: number;
  hostUserId: number;
  onAction: (actionType: string, payload?: Record<string, unknown>) => void;
}

const OPTION_LABELS = ['A', 'B', 'C', 'D'];

export function EmojiGuessGame({
  session,
  players,
  currentUserId,
  hostUserId,
  onAction,
}: GameComponentProps) {
  const category = (session.state.category as string) ?? 'Film & Dizi';
  const emojis = (session.state.emojis as string) ?? '🎬✨🍿';
  const options = (session.state.options as string[]) ?? [];
  const answeredUserIds = (session.state.answeredUserIds as number[]) ?? [];
  const myAnswer = session.state.myAnswer as number | null | undefined;
  const correctOptionIndex = session.state.correctOptionIndex as number | null | undefined;

  const roundDuration = session.roundDurationSeconds || 15;
  const [remainingSec, setRemainingSec] = useState(roundDuration);

  useEffect(() => {
    const updateTimer = () => {
      const elapsed = Math.floor((Date.now() - session.roundStartedAtEpochMs) / 1000);
      setRemainingSec(Math.max(0, roundDuration - elapsed));
    };
    updateTimer();
    const id = window.setInterval(updateTimer, 400);
    return () => window.clearInterval(id);
  }, [session.roundStartedAtEpochMs, roundDuration]);

  const hasAnswered = myAnswer !== null && myAnswer !== undefined;
  const isHost = currentUserId === hostUserId;
  const showResult = correctOptionIndex !== null && correctOptionIndex !== undefined;
  const canAdvance =
    session.phase === 'ROUND_END' || (session.phase === 'ACTIVE' && remainingSec === 0 && isHost);

  const progressPct = Math.min(100, (remainingSec / Math.max(1, roundDuration)) * 100);
  const timerUrgent = session.phase === 'ACTIVE' && remainingSec <= 4;

  return (
    <div className="space-y-5 text-[#2D2A4F]">
      {/* Üst Bilgi Çubuğu */}
      <div className="flex flex-wrap items-center justify-between gap-2 text-xs">
        <span className="inline-flex items-center gap-1.5 px-3 py-1 rounded-full bg-[#FFD97A] font-bold">
          <Sparkles className="w-3.5 h-3.5 text-[#2D2A4F]" />
          {category}
        </span>

        <span
          className={`inline-flex items-center gap-1.5 px-3 py-1 rounded-full font-bold transition ${
            timerUrgent ? 'bg-[#FFB8C8] text-[#2D2A4F] animate-pulse' : 'bg-[#F4EEFF] text-[#2D2A4F]'
          }`}
        >
          <Clock className="w-3.5 h-3.5 text-[#9B7BFF]" />
          {session.phase === 'ACTIVE' ? `${remainingSec} sn` : 'Tur Tamamlandı'}
        </span>
      </div>

      {/* 15 Saniyelik Geri Sayım Çubuğu */}
      {session.phase === 'ACTIVE' && (
        <div className="h-2.5 rounded-full bg-[#F4EEFF] overflow-hidden">
          <div
            className={`h-full transition-all duration-300 ${
              timerUrgent ? 'bg-[#FFB8C8]' : 'bg-[#9B7BFF]'
            }`}
            style={{ width: `${progressPct}%` }}
          />
        </div>
      )}

      {/* Dev Emoji Kartı */}
      <div className="rounded-3xl bg-gradient-to-br from-[#F4EEFF] via-white to-[#FFF7DF] border-2 border-[#9B7BFF]/20 px-6 py-8 text-center shadow-xs space-y-3">
        <p className="text-xs font-bold uppercase tracking-wider text-[#2D2A4F]/60">
          Bu emojiler hangisini anlatıyor?
        </p>
        <div
          className="text-5xl sm:text-7xl tracking-widest select-none py-2 leading-tight"
          aria-label="Emoji bilmecesi"
        >
          {emojis}
        </div>
        {hasAnswered && session.phase === 'ACTIVE' && (
          <p className="inline-flex items-center gap-1.5 px-3 py-1 rounded-full bg-[#A7F3D0]/60 text-xs font-semibold">
            Cevabın kaydedildi! Diğer oyuncular bekleniyor...
          </p>
        )}
      </div>

      {/* 4 Pastel Seçenek Butonu */}
      <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
        {options.map((opt, idx) => {
          const isSelected = myAnswer === idx;
          const isCorrect = correctOptionIndex === idx;

          let btnStyle =
            'bg-white border-[#9B7BFF]/20 hover:border-[#9B7BFF] hover:bg-[#F4EEFF] text-[#2D2A4F]';
          if (showResult && isCorrect) {
            btnStyle = 'bg-[#A7F3D0] border-emerald-500 font-bold text-[#2D2A4F]';
          } else if (showResult && isSelected && !isCorrect) {
            btnStyle = 'bg-[#FFB8C8] border-rose-400 text-[#2D2A4F]';
          } else if (isSelected) {
            btnStyle = 'bg-[#9B7BFF] text-white border-[#9B7BFF]';
          }

          return (
            <button
              key={idx}
              type="button"
              disabled={hasAnswered || session.phase !== 'ACTIVE'}
              onClick={() => onAction('SUBMIT_ANSWER', { optionIndex: idx })}
              className={`flex items-center gap-3 p-4 rounded-2xl border-2 text-left text-sm font-semibold transition ${btnStyle} disabled:cursor-default`}
            >
              <span
                className={`w-8 h-8 rounded-xl font-extrabold text-xs flex items-center justify-center shrink-0 ${
                  isSelected && !showResult
                    ? 'bg-white/25 text-white'
                    : 'bg-[#F4EEFF] text-[#2D2A4F]'
                }`}
              >
                {OPTION_LABELS[idx] ?? idx + 1}
              </span>
              <span className="flex-1">{opt}</span>
              {showResult && isCorrect && (
                <CheckCircle2 className="w-5 h-5 text-emerald-700 shrink-0" />
              )}
            </button>
          );
        })}
      </div>

      {/* Alt Bilgi ve Sonraki Tur Butonu */}
      <div className="flex flex-wrap items-center justify-between gap-3 pt-1 text-xs">
        <div className="flex items-center gap-2 text-[#2D2A4F]/75 font-medium">
          <span>
            Yanıtlayanlar: <strong>{answeredUserIds.length}</strong> / {players.length}
          </span>
          {session.phase === 'ACTIVE' && remainingSec === 0 && !isHost && (
            <span className="text-[#2D2A4F]/55">• Oda kurucusu yeni tura geçebilir</span>
          )}
        </div>

        {canAdvance && (
          <button
            type="button"
            onClick={() => onAction('NEXT_ROUND', {})}
            className="inline-flex items-center gap-1.5 px-4 py-2.5 rounded-xl bg-[#9B7BFF] text-white font-bold hover:brightness-105 transition shadow-xs"
          >
            {session.round >= session.maxRounds ? 'Sonuçları Gör' : 'Sonraki Bilmece'}
            <ArrowRight className="w-4 h-4" />
          </button>
        )}
      </div>
    </div>
  );
}
