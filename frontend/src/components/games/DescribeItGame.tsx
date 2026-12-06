import { useEffect, useState } from 'react';
import {
  Ban,
  Clock,
  Lightbulb,
  MessageSquareText,
  Send,
  SkipForward,
  Sparkles,
} from 'lucide-react';
import type { GameSessionView, RoomPlayer } from '../../types/game';

export interface GameComponentProps {
  session: GameSessionView;
  players: RoomPlayer[];
  currentUserId: number;
  hostUserId: number;
  onAction: (actionType: string, payload?: Record<string, unknown>) => void;
}

interface ClueEntry {
  userId: number;
  text: string;
}

interface GuessEntry {
  userId: number;
  text: string;
  correct: boolean;
}

export function DescribeItGame({
  session,
  players,
  currentUserId,
  hostUserId,
  onAction,
}: GameComponentProps) {
  const describerUserId = (session.state.describerUserId as number | null) ?? session.turnUserId;
  const secretWord = (session.state.secretWord as string | null) ?? null;
  const forbiddenWords = (session.state.forbiddenWords as string[]) ?? [];
  const wordLength = (session.state.wordLength as number) ?? 0;
  const clues = (session.state.clues as ClueEntry[]) ?? [];
  const recentGuesses = (session.state.recentGuesses as GuessEntry[]) ?? [];
  const lastEvent = (session.state.lastEvent as string | null) ?? null;

  const isDescriber = describerUserId === currentUserId;
  const isHost = currentUserId === hostUserId;
  const isActive = session.phase === 'ACTIVE';
  const describerPlayer = players.find((p) => p.userId === describerUserId);

  const [clueText, setClueText] = useState('');
  const [guessText, setGuessText] = useState('');
  const [remainingSec, setRemainingSec] = useState(session.roundDurationSeconds || 60);

  useEffect(() => {
    const updateTimer = () => {
      const elapsed = Math.floor((Date.now() - session.roundStartedAtEpochMs) / 1000);
      setRemainingSec(Math.max(0, (session.roundDurationSeconds || 60) - elapsed));
    };
    updateTimer();
    const id = window.setInterval(updateTimer, 500);
    return () => window.clearInterval(id);
  }, [session.roundStartedAtEpochMs, session.roundDurationSeconds]);

  const handleClueSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!clueText.trim() || !isDescriber || !isActive) return;
    onAction('SEND_CLUE', { clue: clueText.trim() });
    setClueText('');
  };

  const handleGuessSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!guessText.trim() || isDescriber || !isActive) return;
    onAction('GUESS_WORD', { guess: guessText.trim() });
    setGuessText('');
  };

  const canSkipRound = isActive && (isDescriber || (remainingSec === 0 && isHost));

  return (
    <div className="space-y-4 text-[#2D2A4F]">
      {/* Üst Bilgi Çubuğu */}
      <div className="flex flex-wrap items-center justify-between gap-2 rounded-2xl bg-[#F4EEFF] p-3.5">
        <div className="text-xs">
          <span className="text-[#2D2A4F]/70">Anlatan: </span>
          <strong>{isDescriber ? 'Sensin!' : describerPlayer?.username ?? 'Oyuncu'}</strong>
        </div>

        <div className="flex items-center gap-2">
          <span className="px-2.5 py-1 rounded-full bg-white text-xs font-semibold text-[#9B7BFF]">
            {wordLength} Harf
          </span>
          <span className="inline-flex items-center gap-1 px-2.5 py-1 rounded-full bg-[#FFD97A] text-xs font-bold">
            <Clock className="w-3.5 h-3.5" />
            {isActive ? `${remainingSec} sn` : 'Bitti'}
          </span>
        </div>

        {canSkipRound && (
          <button
            type="button"
            onClick={() => onAction('NEXT_ROUND', {})}
            className="inline-flex items-center gap-1 px-3 py-1.5 rounded-xl bg-[#FFD97A] hover:brightness-95 text-xs font-semibold transition"
          >
            <SkipForward className="w-3.5 h-3.5" />
            {remainingSec === 0 && !isDescriber ? 'Süre Doldu — Geç' : 'Turu Geç'}
          </button>
        )}
      </div>

      {/* Süre Çubuğu */}
      {isActive && (
        <div className="h-2 rounded-full bg-[#F4EEFF] overflow-hidden">
          <div
            className="h-full bg-[#9B7BFF] transition-all duration-500"
            style={{
              width: `${Math.min(
                100,
                (remainingSec / Math.max(1, session.roundDurationSeconds || 60)) * 100
              )}%`,
            }}
          />
        </div>
      )}

      {lastEvent && (
        <div className="flex items-center gap-2 rounded-2xl bg-[#A7F3D0]/50 border border-[#A7F3D0] px-4 py-2.5 text-xs font-semibold">
          <Sparkles className="w-4 h-4 text-emerald-700 shrink-0" />
          <span>{lastEvent}</span>
        </div>
      )}

      {/* Anlatan Kartı veya Tahminci Başlığı */}
      {secretWord ? (
        <div className="rounded-2xl bg-gradient-to-br from-[#F4EEFF] via-white to-[#FFF7DF] border-2 border-[#9B7BFF]/30 p-5 space-y-4">
          <div className="text-center space-y-1">
            <span className="inline-block text-[11px] font-bold uppercase tracking-wider text-[#9B7BFF]">
              {isDescriber ? 'Anlatacağın Hedef Kelime' : 'Son Turun Kelimesi'}
            </span>
            <h3 className="text-2xl sm:text-3xl font-extrabold tracking-widest text-[#2D2A4F]">
              {secretWord}
            </h3>
          </div>

          <div className="space-y-2">
            <div className="flex items-center justify-center gap-1.5 text-xs font-bold text-rose-700">
              <Ban className="w-3.5 h-3.5" />
              <span>Yasaklı Kelimeler (İpucunda Kullanma!)</span>
            </div>
            <div className="flex flex-wrap items-center justify-center gap-2">
              {forbiddenWords.map((fw) => (
                <span
                  key={fw}
                  className="px-3 py-1.5 rounded-xl bg-[#FFB8C8]/55 border border-rose-300 text-rose-900 text-xs font-bold tracking-wide"
                >
                  {fw}
                </span>
              ))}
            </div>
          </div>

          {isDescriber && isActive && (
            <form onSubmit={handleClueSubmit} className="flex gap-2 pt-1">
              <input
                type="text"
                value={clueText}
                onChange={(e) => setClueText(e.target.value)}
                maxLength={160}
                placeholder="Yasaklı kelimeleri kullanmadan ipucu yaz..."
                className="flex-1 rounded-xl bg-white border border-[#9B7BFF]/30 px-3.5 py-2.5 text-sm focus:outline-none focus:ring-2 focus:ring-[#9B7BFF]"
              />
              <button
                type="submit"
                disabled={!clueText.trim()}
                className="inline-flex items-center gap-1.5 px-4 py-2.5 rounded-xl bg-[#9B7BFF] text-white text-xs font-bold hover:brightness-105 disabled:opacity-50 transition"
              >
                <Send className="w-3.5 h-3.5" />
                İpucu Gönder
              </button>
            </form>
          )}
        </div>
      ) : (
        <div className="rounded-2xl bg-[#F4EEFF]/70 border border-[#9B7BFF]/20 p-5 text-center space-y-2">
          <span className="inline-flex items-center gap-1.5 text-xs font-bold text-[#9B7BFF]">
            <Lightbulb className="w-4 h-4" />
            Tahmin Sırası Sende!
          </span>
          <div className="flex flex-wrap items-center justify-center gap-1.5 pt-1">
            {Array.from({ length: Math.max(1, wordLength) }).map((_, idx) => (
              <span
                key={idx}
                className="w-7 h-8 rounded-lg bg-white border-2 border-[#9B7BFF]/30 inline-flex items-center justify-center font-bold text-sm text-[#9B7BFF]"
              >
                ?
              </span>
            ))}
          </div>
          <p className="text-xs text-[#2D2A4F]/70">
            {describerPlayer?.username ?? 'Anlatan oyuncu'} ipuçları verdikçe aşağıdan tahminini gönder!
          </p>
        </div>
      )}

      {/* İpuçları ve Tahminler Akışı */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-4">
        <div className="rounded-2xl bg-[#F4EEFF]/60 p-4 space-y-2.5">
          <div className="flex items-center gap-1.5 text-xs font-bold uppercase tracking-wider text-[#2D2A4F]/75">
            <Lightbulb className="w-4 h-4 text-[#9B7BFF]" />
            <span>Canlı İpuçları ({clues.length})</span>
          </div>
          <div className="space-y-2 max-h-56 overflow-y-auto pr-1">
            {clues.length === 0 ? (
              <p className="text-xs text-[#2D2A4F]/55 py-4 text-center">
                Henüz ipucu gönderilmedi...
              </p>
            ) : (
              clues.map((c, idx) => (
                <div
                  key={idx}
                  className="rounded-xl bg-white border border-[#9B7BFF]/15 px-3.5 py-2.5 text-sm shadow-2xs"
                >
                  <span className="text-[11px] font-bold text-[#9B7BFF] mr-1.5">
                    #{idx + 1}
                  </span>
                  <span>{c.text}</span>
                </div>
              ))
            )}
          </div>
        </div>

        <div className="rounded-2xl bg-[#F4EEFF]/60 p-4 flex flex-col justify-between gap-3">
          <div className="space-y-2.5">
            <div className="flex items-center gap-1.5 text-xs font-bold uppercase tracking-wider text-[#2D2A4F]/75">
              <MessageSquareText className="w-4 h-4 text-[#9B7BFF]" />
              <span>Tahmin Akışı</span>
            </div>
            <div className="space-y-1.5 max-h-48 overflow-y-auto pr-1 text-xs">
              {recentGuesses.length === 0 ? (
                <p className="text-[#2D2A4F]/55 py-4 text-center">
                  Tahminler burada görünecek...
                </p>
              ) : (
                recentGuesses.map((g, idx) => {
                  const player = players.find((p) => p.userId === g.userId);
                  return (
                    <div
                      key={idx}
                      className={`px-3 py-2 rounded-xl ${
                        g.correct ? 'bg-[#A7F3D0] font-bold' : 'bg-white'
                      }`}
                    >
                      <span className="text-[#9B7BFF] font-semibold mr-1.5">
                        {player?.username ?? 'Oyuncu'}:
                      </span>
                      <span>{g.text}</span>
                    </div>
                  );
                })
              )}
            </div>
          </div>

          {!isDescriber && isActive && (
            <form onSubmit={handleGuessSubmit} className="flex gap-2">
              <input
                type="text"
                value={guessText}
                onChange={(e) => setGuessText(e.target.value)}
                placeholder="Kelime tahminini yaz..."
                className="flex-1 rounded-xl bg-white border border-[#9B7BFF]/25 px-3 py-2 text-xs focus:outline-none focus:ring-2 focus:ring-[#9B7BFF]"
              />
              <button
                type="submit"
                disabled={!guessText.trim()}
                className="inline-flex items-center gap-1 px-3.5 py-2 rounded-xl bg-[#9B7BFF] text-white text-xs font-bold hover:brightness-105 disabled:opacity-50 transition"
              >
                <Send className="w-3.5 h-3.5" />
                Tahmin Et
              </button>
            </form>
          )}
        </div>
      </div>
    </div>
  );
}
