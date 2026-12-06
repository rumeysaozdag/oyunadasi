import { type FormEvent, useState } from 'react';
import { CheckCircle2, Flag, Send, Sparkles } from 'lucide-react';
import type { GameSessionView, RoomPlayer } from '../../types/game';

export interface GameComponentProps {
  session: GameSessionView;
  players: RoomPlayer[];
  currentUserId: number;
  hostUserId: number;
  onAction: (actionType: string, payload?: Record<string, unknown>) => void;
}

type LetterStatus = 'CORRECT' | 'PRESENT' | 'ABSENT';

interface GuessEntry {
  word: string;
  statuses: LetterStatus[];
}

interface PlayerProgress {
  attempts: number;
  solved: boolean;
  done: boolean;
}

const TURKISH_SPECIAL_KEYS = ['Ç', 'Ğ', 'İ', 'Ö', 'Ş', 'Ü'];

function toTurkishUpper(value: string): string {
  return value.toLocaleUpperCase('tr-TR');
}

export function WordleDuelGame({
  session,
  players,
  currentUserId,
  hostUserId,
  onAction,
}: GameComponentProps) {
  const wordLength =
    typeof session.state.wordLength === 'number' ? session.state.wordLength : 5;
  const maxAttempts =
    typeof session.state.maxAttempts === 'number' ? session.state.maxAttempts : 6;
  const myGuesses =
    (session.state.myGuesses as GuessEntry[] | undefined) ?? [];
  const playerProgress =
    (session.state.playerProgress as Record<string, PlayerProgress> | undefined) ?? {};
  const secretWord =
    (session.state.secretWord as string | null | undefined) ?? null;

  const [inputWord, setInputWord] = useState('');
  const [errorMessage, setErrorMessage] = useState<string | null>(null);

  const isActive = session.phase === 'ACTIVE';
  const isHost = currentUserId === hostUserId;
  const myProgress = playerProgress[String(currentUserId)] ?? {
    attempts: myGuesses.length,
    solved: false,
    done: myGuesses.length >= maxAttempts,
  };

  const anySolved = Object.values(playerProgress).some((p) => p.solved);
  const canGuess = isActive && !myProgress.done;
  const canFinishEarly = isActive && anySolved && (isHost || myProgress.solved);
  const remainingAttempts = Math.max(0, maxAttempts - myGuesses.length);

  const handleInputChange = (raw: string) => {
    const cleaned = toTurkishUpper(raw).replace(/[^A-ZÇĞİÖŞÜ]/g, '').slice(0, wordLength);
    setInputWord(cleaned);
    if (errorMessage) {
      setErrorMessage(null);
    }
  };

  const handleAppendSpecial = (letter: string) => {
    if (!canGuess || inputWord.length >= wordLength) return;
    setInputWord((prev) => `${prev}${letter}`.slice(0, wordLength));
    if (errorMessage) {
      setErrorMessage(null);
    }
  };

  const handleSubmit = (e: FormEvent) => {
    e.preventDefault();
    if (!canGuess) return;

    const normalized = toTurkishUpper(inputWord.trim());
    if (normalized.length !== wordLength) {
      setErrorMessage(`Lütfen tam olarak ${wordLength} harfli bir kelime girin.`);
      return;
    }

    onAction('SUBMIT_GUESS', { word: normalized });
    setInputWord('');
    setErrorMessage(null);
  };

  const handleFinishRound = () => {
    if (!canFinishEarly) return;
    onAction('FINISH_ROUND');
  };

  return (
    <div className="space-y-5 text-[#2D2A4F]">
      {/* Üst Bilgi ve Canlı Oyuncu İlerleme Kartları */}
      <div className="space-y-3">
        <div className="flex flex-wrap items-center justify-between gap-2 text-xs">
          <span className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl bg-[#F4EEFF] font-semibold">
            <Sparkles className="w-3.5 h-3.5 text-[#9B7BFF]" />
            {wordLength} harfli gizli kelimeyi eş zamanlı olarak bul!
          </span>
          <span
            className={`px-3 py-1.5 rounded-xl font-bold ${
              myProgress.solved
                ? 'bg-[#A7F3D0] text-[#2D2A4F]'
                : remainingAttempts > 0
                  ? 'bg-[#FFD97A]/75 text-[#2D2A4F]'
                  : 'bg-[#FFB8C8]/75 text-[#2D2A4F]'
            }`}
          >
            {myProgress.solved
              ? `Çözdün! (${myProgress.attempts}/${maxAttempts})`
              : `Kalan Hak: ${remainingAttempts}/${maxAttempts}`}
          </span>
        </div>

        {/* Canlı Rakip İlerleme Etiketleri */}
        <div className="flex flex-wrap items-center gap-2">
          {players.map((player) => {
            const prog = playerProgress[String(player.userId)] ?? {
              attempts: 0,
              solved: false,
              done: false,
            };
            const isMe = player.userId === currentUserId;

            let pillStyle = 'bg-[#F4EEFF] border-[#9B7BFF]/25 text-[#2D2A4F]';
            let statusLabel = `${prog.attempts}/${maxAttempts} deneme`;

            if (prog.solved) {
              pillStyle = 'bg-[#A7F3D0]/85 border-[#34D399]/60 text-[#2D2A4F]';
              statusLabel = `Çözdü! (${prog.attempts}/${maxAttempts})`;
            } else if (prog.done) {
              pillStyle = 'bg-[#FFB8C8]/60 border-[#E65584]/40 text-[#2D2A4F]';
              statusLabel = `${prog.attempts}/${maxAttempts} bitti`;
            }

            return (
              <div
                key={player.userId}
                className={`inline-flex items-center gap-2 px-3 py-1.5 rounded-xl border text-xs font-semibold ${pillStyle}`}
              >
                <span>{player.username}</span>
                {isMe && (
                  <span className="text-[10px] px-1.5 py-0.5 rounded-md bg-white/85 text-[#9B7BFF] font-bold">
                    Sen
                  </span>
                )}
                <span className="text-[11px] opacity-85">· {statusLabel}</span>
              </div>
            );
          })}
        </div>
      </div>

      {/* 6x5 Wordle Harf Izgarası */}
      <div className="max-w-xs w-full mx-auto space-y-2 select-none">
        {Array.from({ length: maxAttempts }, (_, rowIndex) => {
          const submitted = myGuesses[rowIndex];
          const isCurrentInputRow =
            !submitted && rowIndex === myGuesses.length && canGuess;

          return (
            <div key={rowIndex} className="grid grid-cols-5 gap-2">
              {Array.from({ length: wordLength }, (_, colIndex) => {
                let char = '';
                let tileClasses =
                  'bg-white/85 border-[#9B7BFF]/20 text-[#2D2A4F]';

                if (submitted) {
                  char = submitted.word[colIndex] ?? '';
                  const status = submitted.statuses[colIndex];
                  if (status === 'CORRECT') {
                    tileClasses =
                      'bg-[#6EE7B7] border-[#34D399] text-[#2D2A4F] shadow-xs';
                  } else if (status === 'PRESENT') {
                    tileClasses =
                      'bg-[#FFD97A] border-[#EAB308] text-[#2D2A4F] shadow-xs';
                  } else {
                    tileClasses =
                      'bg-[#E5E7EB] border-[#CBD5E1] text-[#2D2A4F]/75';
                  }
                } else if (isCurrentInputRow) {
                  char = inputWord[colIndex] ?? '';
                  tileClasses = char
                    ? 'bg-[#F4EEFF] border-[#9B7BFF] text-[#2D2A4F] scale-[1.03] shadow-xs'
                    : 'bg-[#F4EEFF]/60 border-[#9B7BFF]/45 text-[#2D2A4F]';
                }

                return (
                  <div
                    key={colIndex}
                    className={`aspect-square rounded-2xl border-2 flex items-center justify-center text-xl sm:text-2xl font-extrabold tracking-wide transition-all duration-150 ${tileClasses}`}
                  >
                    {char}
                  </div>
                );
              })}
            </div>
          );
        })}
      </div>

      {/* Tahmin Giriş Alanı */}
      {canGuess && (
        <form onSubmit={handleSubmit} className="max-w-sm w-full mx-auto space-y-2.5">
          <div className="flex items-center gap-2">
            <input
              type="text"
              value={inputWord}
              onChange={(e) => handleInputChange(e.target.value)}
              maxLength={wordLength}
              placeholder={`${wordLength} harfli tahminini yaz...`}
              aria-label="5 harfli kelime tahmini"
              autoComplete="off"
              className="flex-1 px-4 py-2.5 rounded-2xl bg-[#F4EEFF]/80 border-2 border-[#9B7BFF]/35 focus:border-[#9B7BFF] focus:outline-none text-sm font-bold tracking-[0.2em] uppercase text-[#2D2A4F] placeholder:tracking-normal placeholder:font-normal placeholder:text-[#2D2A4F]/45"
            />
            <button
              type="submit"
              disabled={inputWord.length !== wordLength}
              className="inline-flex items-center gap-1.5 px-4 py-2.5 rounded-2xl bg-[#9B7BFF] text-white text-xs font-bold shadow-sm hover:brightness-105 disabled:opacity-45 disabled:cursor-not-allowed transition cursor-pointer shrink-0"
            >
              <Send className="w-3.5 h-3.5" />
              Tahmin Et
            </button>
          </div>

          {/* Türkçe Özel Harf Kısayolları */}
          <div className="flex items-center justify-center gap-1.5">
            {TURKISH_SPECIAL_KEYS.map((letter) => (
              <button
                key={letter}
                type="button"
                onClick={() => handleAppendSpecial(letter)}
                disabled={inputWord.length >= wordLength}
                className="w-8 h-8 rounded-xl bg-[#F4EEFF] hover:bg-[#E6D9FF] border border-[#9B7BFF]/30 text-xs font-bold text-[#2D2A4F] disabled:opacity-40 transition cursor-pointer"
              >
                {letter}
              </button>
            ))}
          </div>

          {errorMessage && (
            <p className="text-center text-xs font-semibold text-[#D9487B]">
              {errorMessage}
            </p>
          )}
        </form>
      )}

      {/* Gizli Kelime Açıklama Kartı (Bittiğinde veya Oyuncu Tamamladığında) */}
      {secretWord && (
        <div className="max-w-sm w-full mx-auto rounded-2xl p-4 bg-gradient-to-r from-[#F4EEFF] via-[#FFF7DF] to-[#E6FFF4] border border-[#9B7BFF]/30 text-center space-y-1.5">
          <div className="inline-flex items-center gap-1.5 text-xs font-bold text-[#2D2A4F]">
            <CheckCircle2 className="w-4 h-4 text-[#10B981]" />
            Gizli Kelime
          </div>
          <p className="text-2xl font-black tracking-[0.25em] text-[#2D2A4F]">
            {secretWord}
          </p>
          {isActive && myProgress.done && (
            <p className="text-[11px] text-[#2D2A4F]/70">
              {myProgress.solved
                ? 'Harika! Diğer oyuncuların tamamlaması bekleniyor.'
                : 'Tahmin hakların bitti. Diğer oyuncular bekleniyor.'}
            </p>
          )}
        </div>
      )}

      {/* Erken Tur Bitirme Butonu */}
      {canFinishEarly && (
        <div className="flex justify-center">
          <button
            type="button"
            onClick={handleFinishRound}
            className="inline-flex items-center gap-2 px-4 py-2.5 rounded-2xl bg-[#FFB8C8] hover:brightness-98 text-[#2D2A4F] text-xs font-bold shadow-xs transition cursor-pointer"
          >
            <Flag className="w-4 h-4" />
            Turu Bitir ve Skorları Açıkla
          </button>
        </div>
      )}

      {/* Renk İpucu Açıklaması */}
      <div className="flex flex-wrap items-center justify-center gap-3 text-[11px] text-[#2D2A4F]/75 pt-1">
        <span className="inline-flex items-center gap-1.5">
          <span className="w-3.5 h-3.5 rounded-md bg-[#6EE7B7] border border-[#34D399]" />
          Doğru yer
        </span>
        <span className="inline-flex items-center gap-1.5">
          <span className="w-3.5 h-3.5 rounded-md bg-[#FFD97A] border border-[#EAB308]" />
          Kelimede var, yanlış yer
        </span>
        <span className="inline-flex items-center gap-1.5">
          <span className="w-3.5 h-3.5 rounded-md bg-[#E5E7EB] border border-[#CBD5E1]" />
          Kelimede yok
        </span>
      </div>
    </div>
  );
}
