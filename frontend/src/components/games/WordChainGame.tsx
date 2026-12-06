import { useState } from 'react';
import { ArrowRight, Link2, Send, SkipForward, Sparkles } from 'lucide-react';
import type { GameSessionView, RoomPlayer } from '../../types/game';

export interface GameComponentProps {
  session: GameSessionView;
  players: RoomPlayer[];
  currentUserId: number;
  hostUserId: number;
  onAction: (actionType: string, payload?: Record<string, unknown>) => void;
}

interface ChainEntry {
  userId: number | null;
  word: string;
}

export function WordChainGame({
  session,
  players,
  currentUserId,
  hostUserId,
  onAction,
}: GameComponentProps) {
  const currentWord = (session.state.currentWord as string) ?? 'ADA';
  const requiredLetter =
    (session.state.requiredLetter as string) ??
    (currentWord.length > 0 ? currentWord[currentWord.length - 1] : 'A');
  const chain = (session.state.chain as ChainEntry[]) ?? [];
  const wordsAdded = (session.state.wordsAdded as number) ?? Math.max(0, chain.length - 1);
  const passStreak = (session.state.passStreak as number) ?? 0;
  const lastEvent = (session.state.lastEvent as string | null) ?? null;

  const isMyTurn = session.turnUserId === currentUserId;
  const isActive = session.phase === 'ACTIVE';
  const activePlayer = players.find((p) => p.userId === session.turnUserId);
  const hostPlayer = players.find((p) => p.userId === hostUserId);

  const [wordInput, setWordInput] = useState('');

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    const trimmed = wordInput.trim();
    if (!trimmed || !isMyTurn || !isActive) return;
    onAction('SUBMIT_WORD', { word: trimmed });
    setWordInput('');
  };

  const wordPrefix = currentWord.length > 1 ? currentWord.slice(0, -1) : '';
  const wordLastChar = currentWord.length > 0 ? currentWord.slice(-1) : requiredLetter;

  return (
    <div className="space-y-5 text-[#2D2A4F]">
      {/* Üst Durum Çubuğu */}
      <div className="flex flex-wrap items-center justify-between gap-2 rounded-2xl bg-[#F4EEFF] px-4 py-3 text-xs">
        <div className="flex items-center gap-2">
          <span
            className={`px-3 py-1 rounded-full font-bold ${
              isMyTurn && isActive ? 'bg-[#A7F3D0] text-[#2D2A4F]' : 'bg-white text-[#2D2A4F]/80'
            }`}
          >
            {!isActive
              ? 'Zincir Tamamlandı'
              : isMyTurn
                ? 'Sıra Sende!'
                : `Sıra: ${activePlayer?.username ?? 'Oyuncu'}`}
          </span>
          {passStreak > 0 && isActive && (
            <span className="px-2.5 py-1 rounded-full bg-[#FFB8C8]/70 font-semibold">
              Üst üste pas: {passStreak}/{players.length}
            </span>
          )}
        </div>

        <div className="flex items-center gap-2 text-[#2D2A4F]/75 font-semibold">
          <span>
            Zincir: {wordsAdded} / {session.maxRounds} kelime
          </span>
          {hostPlayer && (
            <span className="hidden sm:inline text-[#2D2A4F]/50">
              • Oda: {hostPlayer.username}
            </span>
          )}
        </div>
      </div>

      {/* Mevcut Kelime & Gerekli Başlangıç Harfi Kartı */}
      <div className="rounded-2xl bg-gradient-to-br from-[#F4EEFF] via-white to-[#FFF7DF] border-2 border-[#9B7BFF]/25 p-5 sm:p-6 flex flex-col sm:flex-row items-center justify-between gap-4">
        <div className="text-center sm:text-left space-y-1">
          <span className="block text-[11px] font-bold uppercase tracking-wider text-[#2D2A4F]/60">
            Son Kelime
          </span>
          <div className="text-2xl sm:text-3xl font-extrabold tracking-widest">
            <span>{wordPrefix}</span>
            <span className="inline-block px-1.5 py-0.5 rounded-lg bg-[#FFD97A] text-[#2D2A4F] ml-0.5">
              {wordLastChar}
            </span>
          </div>
          {lastEvent && (
            <p className="inline-flex items-center gap-1 text-xs text-[#2D2A4F]/70 pt-1">
              <Sparkles className="w-3.5 h-3.5 text-[#9B7BFF]" />
              {lastEvent}
            </p>
          )}
        </div>

        <div className="flex items-center gap-3 rounded-2xl bg-[#9B7BFF] text-white px-5 py-3.5 shadow-sm shrink-0">
          <div className="text-right">
            <span className="block text-[10px] uppercase tracking-wider opacity-85">
              Gerekli Harf
            </span>
            <span className="text-xs font-semibold">Bununla başla</span>
          </div>
          <div className="w-12 h-12 rounded-xl bg-white text-[#9B7BFF] flex items-center justify-center text-2xl font-black">
            {requiredLetter}
          </div>
        </div>
      </div>

      {/* Kelime Girişi & Pas Butonu */}
      {isActive && (
        <div className="rounded-2xl bg-[#F4EEFF]/65 p-4 space-y-2.5">
          {isMyTurn ? (
            <form onSubmit={handleSubmit} className="flex flex-col sm:flex-row gap-2.5">
              <input
                type="text"
                value={wordInput}
                onChange={(e) => setWordInput(e.target.value)}
                maxLength={30}
                placeholder={`'${requiredLetter}' harfi ile başlayan en az 3 harfli bir kelime yaz...`}
                className="flex-1 rounded-xl bg-white border-2 border-[#9B7BFF]/30 px-4 py-2.5 text-sm font-medium focus:outline-none focus:ring-2 focus:ring-[#9B7BFF]"
              />
              <div className="flex gap-2">
                <button
                  type="submit"
                  disabled={wordInput.trim().length < 3}
                  className="flex-1 sm:flex-none inline-flex items-center justify-center gap-1.5 px-5 py-2.5 rounded-xl bg-[#9B7BFF] text-white text-xs font-bold hover:brightness-105 disabled:opacity-50 transition"
                >
                  <Send className="w-4 h-4" />
                  Gönder
                </button>
                <button
                  type="button"
                  onClick={() => onAction('PASS_TURN', {})}
                  className="inline-flex items-center justify-center gap-1.5 px-4 py-2.5 rounded-xl bg-[#FFB8C8]/80 hover:bg-[#FFB8C8] text-[#2D2A4F] text-xs font-bold transition"
                >
                  <SkipForward className="w-4 h-4" />
                  Pas (-10)
                </button>
              </div>
            </form>
          ) : (
            <p className="text-center text-xs font-semibold text-[#2D2A4F]/70 py-1">
              {activePlayer?.username ?? 'Diğer oyuncu'} &lsquo;{requiredLetter}&rsquo; ile başlayan bir
              kelime düşünüyor...
            </p>
          )}
          <p className="text-[11px] text-[#2D2A4F]/60 text-center">
            Puanlama: 25 + (harf sayısı × 3). Daha uzun kelimeler daha fazla puan kazandırır!
          </p>
        </div>
      )}

      {/* Görsel Kelime Zinciri */}
      <div className="space-y-2.5">
        <div className="flex items-center gap-1.5 text-xs font-bold uppercase tracking-wider text-[#2D2A4F]/70">
          <Link2 className="w-4 h-4 text-[#9B7BFF]" />
          <span>Kelime Zinciri ({chain.length})</span>
        </div>

        <div className="flex flex-wrap items-center gap-2 rounded-2xl bg-[#F4EEFF]/50 p-4">
          {chain.map((item, idx) => {
            const player = item.userId != null ? players.find((p) => p.userId === item.userId) : null;
            const isSeed = item.userId === null;
            const isLatest = idx === chain.length - 1;

            return (
              <div key={`${item.word}-${idx}`} className="inline-flex items-center gap-2">
                <div
                  className={`px-3.5 py-2 rounded-2xl border transition ${
                    isSeed
                      ? 'bg-[#FFD97A]/70 border-[#FFD97A]'
                      : isLatest
                        ? 'bg-[#A7F3D0]/80 border-emerald-400 shadow-2xs'
                        : 'bg-white border-[#9B7BFF]/20'
                  }`}
                >
                  <div className="text-sm font-extrabold tracking-wide">{item.word}</div>
                  <div className="text-[10px] font-semibold text-[#2D2A4F]/65">
                    {isSeed ? 'Başlangıç' : player?.username ?? 'Oyuncu'}
                  </div>
                </div>
                {idx < chain.length - 1 && (
                  <ArrowRight className="w-4 h-4 text-[#9B7BFF]/70 shrink-0" />
                )}
              </div>
            );
          })}
        </div>
      </div>
    </div>
  );
}
