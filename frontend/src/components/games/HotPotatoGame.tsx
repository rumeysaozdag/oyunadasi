import { useEffect, useRef, useState } from 'react';
import { Flame, Send, ShieldAlert, Sparkles } from 'lucide-react';
import type { GameSessionView, RoomPlayer } from '../../types/game';

export interface GameComponentProps {
  session: GameSessionView;
  players: RoomPlayer[];
  currentUserId: number;
  hostUserId: number;
  onAction: (actionType: string, payload?: Record<string, unknown>) => void;
}

type FuseLevel = 'CALM' | 'WARNING' | 'CRITICAL';

const MAX_LIVES = 3;

export function HotPotatoGame({
  session,
  players,
  currentUserId,
  hostUserId,
  onAction,
}: GameComponentProps) {
  const syllable = (session.state.syllable as string) ?? 'AR';
  const livesMap = (session.state.lives as Record<string, number>) ?? {};
  const usedWords = (session.state.usedWords as string[]) ?? [];
  const holderUserId =
    (session.state.holderUserId as number | null | undefined) ?? session.turnUserId;
  const lastEvent = (session.state.lastEvent as string | null | undefined) ?? null;
  const fuseLevel = ((session.state.fuseLevel as FuseLevel) ?? 'CALM') as FuseLevel;

  const isActive = session.phase === 'ACTIVE';
  const isHolder = isActive && holderUserId === currentUserId;
  const holderPlayer = players.find((p) => p.userId === holderUserId);
  const hostPlayer = players.find((p) => p.userId === hostUserId);

  const [wordInput, setWordInput] = useState('');
  const inputRef = useRef<HTMLInputElement | null>(null);
  const onActionRef = useRef(onAction);

  useEffect(() => {
    onActionRef.current = onAction;
  }, [onAction]);

  // Aktifken her 2 saniyede bir sunucudan bomba fitilini kontrol et
  useEffect(() => {
    if (!isActive) return;
    const id = window.setInterval(() => {
      onActionRef.current('CHECK_EXPLODE', {});
    }, 2000);
    return () => window.clearInterval(id);
  }, [isActive, session.roomCode, session.round]);

  // Bomba kullanıcıya geçtiğinde input alanına odaklan
  useEffect(() => {
    if (isHolder) {
      inputRef.current?.focus();
    }
  }, [isHolder, syllable]);

  const handlePassBomb = (e: React.FormEvent) => {
    e.preventDefault();
    const trimmed = wordInput.trim();
    if (!trimmed || !isHolder || !isActive) return;
    onAction('PASS_BOMB', { word: trimmed });
    setWordInput('');
  };

  const fuseStyles: Record<
    FuseLevel,
    { card: string; badge: string; badgeText: string; bombAnim: string }
  > = {
    CALM: {
      card: 'from-[#F4EEFF] via-white to-[#FFF7DF] border-[#9B7BFF]/30',
      badge: 'bg-[#A7F3D0] text-[#2D2A4F]',
      badgeText: 'Fitil Yanıyor',
      bombAnim: 'animate-pulse',
    },
    WARNING: {
      card: 'from-[#FFF7DF] via-white to-[#FFD97A]/45 border-[#FFD97A]',
      badge: 'bg-[#FFD97A] text-[#2D2A4F]',
      badgeText: 'Acele Et! Fitil Kısaldı',
      bombAnim: 'animate-bounce',
    },
    CRITICAL: {
      card: 'from-[#FFB8C8]/55 via-white to-[#FFB8C8]/40 border-rose-400',
      badge: 'bg-[#FFB8C8] text-rose-900 animate-pulse',
      badgeText: 'PATLAMAK ÜZERE!',
      bombAnim: 'animate-bounce',
    },
  };

  const currentFuse = fuseStyles[fuseLevel] ?? fuseStyles.CALM;

  return (
    <div className="space-y-5 text-[#2D2A4F]">
      {/* Üst Durum Çubuğu */}
      <div className="flex flex-wrap items-center justify-between gap-2 rounded-2xl bg-[#F4EEFF] px-4 py-3 text-xs">
        <div className="flex items-center gap-2">
          <span className={`inline-flex items-center gap-1.5 px-3 py-1 rounded-full font-bold ${currentFuse.badge}`}>
            <Flame className="w-3.5 h-3.5" />
            {isActive ? currentFuse.badgeText : 'Oyun Tamamlandı'}
          </span>
          <span className="px-3 py-1 rounded-full bg-white font-semibold">
            Bomba Turu: {session.round} / {session.maxRounds}
          </span>
        </div>

        {hostPlayer && (
          <span className="text-[#2D2A4F]/60 font-semibold hidden sm:inline">
            Oda: {hostPlayer.username}
          </span>
        )}
      </div>

      {/* Ana Bomba & Hece Kartı */}
      <div
        className={`rounded-3xl bg-gradient-to-br ${currentFuse.card} border-2 p-6 text-center space-y-4 transition-colors`}
      >
        <div className="flex flex-col sm:flex-row items-center justify-center gap-6">
          {/* Animasyonlu Bomba */}
          <div className="flex flex-col items-center gap-2">
            <div
              className={`w-24 h-24 rounded-full flex items-center justify-center text-6xl shadow-sm ${
                fuseLevel === 'CRITICAL'
                  ? 'bg-[#FFB8C8]/75'
                  : fuseLevel === 'WARNING'
                    ? 'bg-[#FFD97A]/75'
                    : 'bg-[#F4EEFF]'
              } ${isActive ? currentFuse.bombAnim : ''}`}
              aria-label="Bomba"
            >
              💣
            </div>
            <div className="text-xs font-extrabold">
              {!isActive ? (
                <span>Oyun Bitti</span>
              ) : isHolder ? (
                <span className="inline-flex items-center gap-1 px-3 py-1 rounded-full bg-[#FFB8C8] text-[#2D2A4F]">
                  <ShieldAlert className="w-3.5 h-3.5" />
                  Bomba SENDE! Hemen pasla!
                </span>
              ) : (
                <span className="px-3 py-1 rounded-full bg-white/90 text-[#2D2A4F]/85">
                  Bomba: {holderPlayer?.username ?? 'Oyuncu'}
                </span>
              )}
            </div>
          </div>

          {/* Gerekli 2 Harfli Hece Rozeti */}
          <div className="rounded-3xl bg-[#9B7BFF] text-white px-7 py-5 shadow-sm flex flex-col items-center gap-1.5 min-w-[170px]">
            <span className="text-[11px] font-bold uppercase tracking-wider text-white/85">
              İçermesi Gereken Hece
            </span>
            <div className="px-5 py-2 rounded-2xl bg-white text-[#2D2A4F] text-3xl sm:text-4xl font-black tracking-widest">
              {syllable}
            </div>
            <span className="text-[11px] text-white/85 font-medium">
              En az 3 harfli Türkçe kelime (+25 puan)
            </span>
          </div>
        </div>

        {lastEvent && (
          <p className="inline-flex items-center justify-center gap-1.5 text-xs font-semibold text-[#2D2A4F]/80 bg-white/80 px-4 py-1.5 rounded-full">
            <Sparkles className="w-3.5 h-3.5 text-[#9B7BFF] shrink-0" />
            <span>{lastEvent}</span>
          </p>
        )}
      </div>

      {/* Kelime Yazıp Bombayı Paslama Formu */}
      {isActive && (
        <div className="rounded-2xl bg-[#F4EEFF]/75 p-4">
          {isHolder ? (
            <form onSubmit={handlePassBomb} className="flex flex-col sm:flex-row gap-2.5">
              <input
                ref={inputRef}
                type="text"
                value={wordInput}
                onChange={(e) => setWordInput(e.target.value)}
                maxLength={30}
                placeholder={`İçinde '${syllable}' geçen bir kelime yaz ve bombayı pasla...`}
                className="flex-1 rounded-xl bg-white border-2 border-[#9B7BFF]/40 px-4 py-2.5 text-sm font-semibold focus:outline-none focus:ring-2 focus:ring-[#9B7BFF]"
              />
              <button
                type="submit"
                disabled={wordInput.trim().length < 3}
                className="inline-flex items-center justify-center gap-1.5 px-6 py-2.5 rounded-xl bg-[#9B7BFF] text-white text-xs font-extrabold hover:brightness-105 disabled:opacity-45 transition"
              >
                <Send className="w-4 h-4" />
                Bombayı Pasla
              </button>
            </form>
          ) : (
            <p className="text-center text-xs font-semibold text-[#2D2A4F]/75 py-1.5">
              {holderPlayer?.username ?? 'Diğer oyuncu'} içinde &lsquo;{syllable}&rsquo; geçen bir
              kelime yazmaya çalışıyor...
            </p>
          )}
        </div>
      )}

      {/* Oyuncu Canları */}
      <div className="grid grid-cols-2 sm:grid-cols-4 gap-2.5">
        {players.map((player) => {
          const lives = livesMap[String(player.userId)] ?? MAX_LIVES;
          const eliminated = lives <= 0;
          const holding = isActive && holderUserId === player.userId;
          const isMe = player.userId === currentUserId;

          return (
            <div
              key={player.userId}
              className={`rounded-2xl border-2 p-3 text-center transition ${
                eliminated
                  ? 'bg-slate-100/70 border-slate-200 opacity-60'
                  : holding
                    ? 'bg-[#FFB8C8]/35 border-rose-400 shadow-xs'
                    : isMe
                      ? 'bg-[#F4EEFF]/60 border-[#9B7BFF]/35'
                      : 'bg-white border-[#9B7BFF]/15'
              }`}
            >
              <div className="text-xs font-extrabold truncate">
                {holding ? '💣 ' : ''}
                {player.username}
                {isMe ? ' (Sen)' : ''}
              </div>
              <div className="mt-1.5 text-sm tracking-wide" aria-label={`${lives} can`}>
                {eliminated ? (
                  <span className="inline-block px-2 py-0.5 rounded-full bg-slate-200 text-[10px] font-bold text-[#2D2A4F]/70">
                    Elendi
                  </span>
                ) : (
                  <>
                    {'❤️'.repeat(Math.max(0, Math.min(MAX_LIVES, lives)))}
                    {'🤍'.repeat(Math.max(0, MAX_LIVES - lives))}
                  </>
                )}
              </div>
            </div>
          );
        })}
      </div>

      {/* Kullanılan Kelimeler */}
      <div className="space-y-2">
        <div className="text-xs font-bold uppercase tracking-wider text-[#2D2A4F]/65">
          Kullanılan Kelimeler ({usedWords.length})
        </div>
        {usedWords.length === 0 ? (
          <p className="text-xs text-[#2D2A4F]/55 rounded-2xl bg-[#F4EEFF]/45 px-4 py-3">
            Henüz kelime yazılmadı. İlk pası atan +25 puan kazanır!
          </p>
        ) : (
          <div className="flex flex-wrap gap-2 rounded-2xl bg-[#F4EEFF]/50 p-3.5">
            {usedWords.slice(-16).map((word, idx) => (
              <span
                key={`${word}-${idx}`}
                className="px-3 py-1 rounded-full bg-white border border-[#9B7BFF]/20 text-xs font-bold text-[#2D2A4F]"
              >
                {word}
              </span>
            ))}
          </div>
        )}
      </div>
    </div>
  );
}
