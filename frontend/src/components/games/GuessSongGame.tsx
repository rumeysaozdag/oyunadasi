import { useEffect, useRef, useState } from 'react';
import { ArrowRight, CheckCircle2, Clock, Disc3, Music, Volume2 } from 'lucide-react';
import type { GameSessionView, RoomPlayer } from '../../types/game';

export interface GameComponentProps {
  session: GameSessionView;
  players: RoomPlayer[];
  currentUserId: number;
  hostUserId: number;
  onAction: (actionType: string, payload?: Record<string, unknown>) => void;
}

const OPTION_LABELS = ['A', 'B', 'C', 'D'];

export function GuessSongGame({
  session,
  players,
  currentUserId,
  hostUserId,
  onAction,
}: GameComponentProps) {
  const artistHint = (session.state.artistHint as string) ?? 'Gizemli Sanatçı';
  const era = (session.state.era as string) ?? 'Türkçe Müzik';
  const clueText = (session.state.clueText as string) ?? '';
  const options = (session.state.options as string[]) ?? [];
  const melodyNotes = (session.state.melodyNotes as number[]) ?? [262, 294, 330, 392];
  const answeredUserIds = (session.state.answeredUserIds as number[]) ?? [];
  const serverMyAnswer = session.state.myAnswer as number | null | undefined;
  const correctOptionIndex = session.state.correctOptionIndex as number | null | undefined;

  const roundKey = `${session.matchId ?? 0}-${session.round}`;
  const [cachedAnswer, setCachedAnswer] = useState<{ key: string; option: number } | null>(null);
  const [remainingSec, setRemainingSec] = useState(session.roundDurationSeconds || 15);
  const [isPlayingMelody, setIsPlayingMelody] = useState(false);

  const audioCtxRef = useRef<AudioContext | null>(null);
  const playTimerRef = useRef<number | null>(null);

  useEffect(() => {
    if (typeof serverMyAnswer === 'number') {
      setCachedAnswer({ key: roundKey, option: serverMyAnswer });
    }
  }, [serverMyAnswer, roundKey]);

  useEffect(() => {
    const updateTimer = () => {
      const elapsed = Math.floor((Date.now() - session.roundStartedAtEpochMs) / 1000);
      setRemainingSec(Math.max(0, (session.roundDurationSeconds || 15) - elapsed));
    };
    updateTimer();
    const id = window.setInterval(updateTimer, 500);
    return () => window.clearInterval(id);
  }, [session.roundStartedAtEpochMs, session.roundDurationSeconds]);

  useEffect(() => {
    return () => {
      if (playTimerRef.current !== null) {
        window.clearTimeout(playTimerRef.current);
      }
      if (audioCtxRef.current && audioCtxRef.current.state !== 'closed') {
        void audioCtxRef.current.close().catch(() => {});
      }
    };
  }, []);

  const myAnswer =
    typeof serverMyAnswer === 'number'
      ? serverMyAnswer
      : cachedAnswer && cachedAnswer.key === roundKey
        ? cachedAnswer.option
        : null;

  const hasAnswered = myAnswer !== null || answeredUserIds.includes(currentUserId);
  const isHost = currentUserId === hostUserId;
  const canAdvance =
    session.phase === 'ROUND_END' ||
    (session.phase === 'ACTIVE' && remainingSec === 0 && isHost);

  const handlePlayMelody = () => {
    if (melodyNotes.length === 0) return;
    try {
      const AudioContextCtor =
        window.AudioContext ||
        (window as unknown as { webkitAudioContext?: typeof AudioContext }).webkitAudioContext;
      if (!AudioContextCtor) return;

      if (!audioCtxRef.current || audioCtxRef.current.state === 'closed') {
        audioCtxRef.current = new AudioContextCtor();
      }
      const ctx = audioCtxRef.current;
      if (ctx.state === 'suspended') {
        void ctx.resume();
      }

      const startAt = ctx.currentTime + 0.03;
      const noteStep = 0.24;

      melodyNotes.forEach((freq, idx) => {
        const osc = ctx.createOscillator();
        const gain = ctx.createGain();
        osc.type = 'triangle';
        osc.frequency.setValueAtTime(freq, startAt + idx * noteStep);

        gain.gain.setValueAtTime(0.001, startAt + idx * noteStep);
        gain.gain.exponentialRampToValueAtTime(0.18, startAt + idx * noteStep + 0.03);
        gain.gain.exponentialRampToValueAtTime(0.001, startAt + (idx + 1) * noteStep - 0.02);

        osc.connect(gain);
        gain.connect(ctx.destination);
        osc.start(startAt + idx * noteStep);
        osc.stop(startAt + (idx + 1) * noteStep);
      });

      setIsPlayingMelody(true);
      if (playTimerRef.current !== null) {
        window.clearTimeout(playTimerRef.current);
      }
      playTimerRef.current = window.setTimeout(() => {
        setIsPlayingMelody(false);
      }, Math.ceil(melodyNotes.length * noteStep * 1000) + 120);
    } catch {
      setIsPlayingMelody(false);
    }
  };

  const handleSelectOption = (idx: number) => {
    if (hasAnswered || session.phase !== 'ACTIVE') return;
    setCachedAnswer({ key: roundKey, option: idx });
    onAction('SUBMIT_ANSWER', { optionIndex: idx });
  };

  return (
    <div className="space-y-5">
      {/* Üst Rozetler ve Süre */}
      <div className="flex flex-wrap items-center justify-between gap-2 text-xs">
        <div className="flex flex-wrap items-center gap-2">
          <span className="inline-flex items-center gap-1.5 px-3 py-1 rounded-full bg-[#FFB8C8] font-bold text-[#2D2A4F]">
            <Music className="w-3.5 h-3.5" />
            {artistHint}
          </span>
          {era && (
            <span className="px-3 py-1 rounded-full bg-[#FFD97A] font-bold text-[#2D2A4F]">
              {era}
            </span>
          )}
        </div>

        <span className="inline-flex items-center gap-1.5 px-3 py-1 rounded-full bg-[#F4EEFF] font-semibold text-[#2D2A4F]">
          <Clock className="w-3.5 h-3.5 text-[#9B7BFF]" />
          {session.phase === 'ACTIVE' ? `${remainingSec} sn` : 'Tur Tamamlandı'}
        </span>
      </div>

      {/* Süre Çubuğu */}
      {session.phase === 'ACTIVE' && (
        <div className="h-2 rounded-full bg-[#F4EEFF] overflow-hidden">
          <div
            className="h-full bg-gradient-to-r from-[#9B7BFF] to-[#FFB8C8] transition-all duration-500"
            style={{
              width: `${Math.min(
                100,
                (remainingSec / Math.max(1, session.roundDurationSeconds || 15)) * 100
              )}%`,
            }}
          />
        </div>
      )}

      {/* Müzik İpucu Kartı + Synth Melodi */}
      <div className="rounded-3xl bg-gradient-to-br from-[#F4EEFF] via-white to-[#FFF7DF] p-5 border border-[#9B7BFF]/20 space-y-4">
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
          <div className="flex items-center gap-3">
            <div
              className={`w-12 h-12 rounded-2xl bg-[#9B7BFF] text-white flex items-center justify-center shrink-0 shadow-sm ${
                isPlayingMelody ? 'animate-spin' : ''
              }`}
            >
              <Disc3 className="w-6 h-6" />
            </div>
            <div>
              <div className="text-[11px] font-bold uppercase tracking-wider text-[#9B7BFF]">
                Şarkı İpucu • Tur {session.round} / {session.maxRounds}
              </div>
              <div className="flex items-end gap-1 h-4 mt-1" aria-hidden="true">
                {[0, 1, 2, 3, 4].map((bar) => (
                  <span
                    key={bar}
                    className={`w-1.5 rounded-full bg-[#9B7BFF] transition-all duration-200 ${
                      isPlayingMelody ? 'animate-pulse' : 'opacity-45'
                    }`}
                    style={{
                      height: isPlayingMelody
                        ? `${45 + ((bar * 23) % 55)}%`
                        : `${30 + ((bar * 17) % 45)}%`,
                    }}
                  />
                ))}
              </div>
            </div>
          </div>

          <button
            type="button"
            onClick={handlePlayMelody}
            className={`inline-flex items-center justify-center gap-2 px-4 py-2.5 rounded-2xl text-xs font-bold transition shadow-xs ${
              isPlayingMelody
                ? 'bg-[#A7F3D0] text-[#2D2A4F]'
                : 'bg-[#FFD97A] hover:brightness-105 text-[#2D2A4F]'
            }`}
          >
            <Volume2 className="w-4 h-4" />
            {isPlayingMelody ? 'Melodi Çalıyor... 🎶' : 'Melodiyi Çal 🎵'}
          </button>
        </div>

        <h3 className="text-base sm:text-lg font-bold text-[#2D2A4F] leading-snug">{clueText}</h3>
      </div>

      {/* 4 Pastel Şık */}
      <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
        {options.map((opt, idx) => {
          const isSelected = myAnswer === idx;
          const isCorrect = correctOptionIndex === idx;
          const showResult = correctOptionIndex !== null && correctOptionIndex !== undefined;

          let btnStyle =
            'bg-white border-[#9B7BFF]/20 hover:border-[#9B7BFF] hover:bg-[#F4EEFF] text-[#2D2A4F]';
          if (showResult && isCorrect) {
            btnStyle = 'bg-[#A7F3D0] border-emerald-500 text-[#2D2A4F] font-bold';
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
              onClick={() => handleSelectOption(idx)}
              className={`flex items-center gap-3 p-4 rounded-2xl border-2 text-left text-sm font-medium transition ${btnStyle} disabled:cursor-default`}
            >
              <span className="w-7 h-7 rounded-xl bg-[#F4EEFF] text-[#2D2A4F] font-bold text-xs flex items-center justify-center shrink-0">
                {OPTION_LABELS[idx] ?? idx + 1}
              </span>
              <span className="flex-1">{opt}</span>
              {showResult && isCorrect && (
                <CheckCircle2 className="w-4 h-4 text-emerald-700 shrink-0" />
              )}
            </button>
          );
        })}
      </div>

      {/* Alt Bilgi ve Sonraki Şarkı */}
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
            {session.round >= session.maxRounds ? 'Sonuçları Gör' : 'Sonraki Şarkı'}
            <ArrowRight className="w-4 h-4" />
          </button>
        )}
      </div>
    </div>
  );
}
