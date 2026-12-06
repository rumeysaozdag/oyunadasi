import { useEffect, useRef, useState } from 'react';
import { AlertTriangle, ArrowRight, CheckCircle2, Clock, Sparkles, Zap } from 'lucide-react';
import type { GameSessionView, RoomPlayer } from '../../types/game';
import { AvatarBadge } from '../AvatarBadge';

export interface GameComponentProps {
  session: GameSessionView;
  players: RoomPlayer[];
  currentUserId: number;
  hostUserId: number;
  onAction: (actionType: string, payload?: Record<string, unknown>) => void;
}

interface TapRecord {
  userId?: number;
  reactionMs?: number;
  foul?: boolean;
  points?: number;
  rank?: number | null;
}

export function ReflexDuelGame({
  session,
  players,
  currentUserId,
  hostUserId,
  onAction,
}: GameComponentProps) {
  const goAtEpochMs =
    typeof session.state.goAtEpochMs === 'number'
      ? session.state.goAtEpochMs
      : session.roundStartedAtEpochMs + 3000;
  const serverNowEpochMs =
    typeof session.state.serverNowEpochMs === 'number'
      ? session.state.serverNowEpochMs
      : null;
  const taps = (session.state.taps as Record<string, TapRecord> | undefined) ?? {};
  const roundWinnerUserId =
    typeof session.state.roundWinnerUserId === 'number'
      ? session.state.roundWinnerUserId
      : null;

  const clockOffsetRef = useRef<number>(0);
  const [nowMs, setNowMs] = useState<number>(() => Date.now());

  useEffect(() => {
    if (serverNowEpochMs !== null) {
      clockOffsetRef.current = serverNowEpochMs - Date.now();
    }
    setNowMs(Date.now() + clockOffsetRef.current);
  }, [serverNowEpochMs, session.round, session.matchId]);

  useEffect(() => {
    const tick = () => {
      setNowMs(Date.now() + clockOffsetRef.current);
    };
    tick();
    const id = window.setInterval(tick, 50);
    return () => window.clearInterval(id);
  }, [goAtEpochMs, session.round]);

  const myTap = taps[String(currentUserId)] ?? null;
  const hasTapped = myTap !== null;
  const isGoSignal = nowMs >= goAtEpochMs;
  const roundTimeoutMs = (session.roundDurationSeconds || 10) * 1000;
  const roundElapsedMs = Math.max(0, nowMs - session.roundStartedAtEpochMs);
  const isTimedOut = roundElapsedMs >= roundTimeoutMs;
  const remainingTimeoutSec = Math.max(0, Math.ceil((roundTimeoutMs - roundElapsedMs) / 1000));

  const isHost = currentUserId === hostUserId;
  const canAdvance =
    session.phase === 'ROUND_END' ||
    (session.phase === 'ACTIVE' && isTimedOut && isHost);

  const tappedCount = Object.keys(taps).length;
  const liveElapsedAfterGo = isGoSignal ? Math.max(0, Math.round(nowMs - goAtEpochMs)) : 0;

  let padClasses =
    'bg-gradient-to-br from-[#FFB8C8] via-[#FFD97A] to-[#FFE8A3] border-[#FFD97A] text-[#2D2A4F] shadow-md';
  let padTitle = 'Hazır Ol... Bekle!';
  let padSubtitle = 'Yeşil sinyal yanmadan basarsan -20 puan erken basma cezası alırsın.';

  if (session.phase === 'FINISHED') {
    padClasses = 'bg-[#F4EEFF] border-[#9B7BFF]/30 text-[#2D2A4F]';
    padTitle = 'Refleks Savaşı Tamamlandı!';
    padSubtitle = 'Tüm turlar oynandı, en hızlı refleksler skor tablosunda.';
  } else if (session.phase === 'ROUND_END') {
    padClasses = 'bg-[#F4EEFF] border-[#9B7BFF]/30 text-[#2D2A4F]';
    padTitle = 'Tur Tamamlandı!';
    padSubtitle = 'Oyuncuların tepki sürelerini incele ve sonraki tura geç.';
  } else if (hasTapped) {
    if (myTap.foul) {
      padClasses = 'bg-[#FFB8C8]/75 border-rose-400 text-[#2D2A4F]';
      padTitle = 'Erken Bastın! (-20 Puan)';
      padSubtitle = 'Sinyal yanmadan bastığın için bu turda ceza aldın. Diğer oyuncular bekleniyor...';
    } else {
      padClasses = 'bg-[#A7F3D0]/70 border-emerald-500 text-[#2D2A4F]';
      padTitle = `${myTap.reactionMs ?? 0} ms — Harika Tepki!`;
      padSubtitle = `+${myTap.points ?? 0} puan kazandın${myTap.rank ? ` (${myTap.rank}. sıra)` : ''}. Diğer oyuncular bekleniyor...`;
    }
  } else if (isGoSignal) {
    padClasses =
      'bg-gradient-to-br from-[#A7F3D0] to-[#6EE7B7] border-emerald-500 text-[#2D2A4F] shadow-lg scale-[1.01] ring-4 ring-[#A7F3D0]/70';
    padTitle = 'ŞİMDİ BAS! ⚡';
    padSubtitle = `Süre işliyor: ${liveElapsedAfterGo} ms`;
  }

  return (
    <div className="space-y-5">
      {/* Üst Bilgi Barı */}
      <div className="flex flex-wrap items-center justify-between gap-2 text-xs">
        <span className="inline-flex items-center gap-1.5 px-3 py-1 rounded-full bg-[#FFD97A] font-bold text-[#2D2A4F]">
          <Zap className="w-3.5 h-3.5" />
          Refleks Savaşı • Tur {session.round} / {session.maxRounds}
        </span>
        <span className="inline-flex items-center gap-1.5 px-3 py-1 rounded-full bg-[#F4EEFF] font-semibold text-[#2D2A4F]">
          <Clock className="w-3.5 h-3.5 text-[#9B7BFF]" />
          {session.phase === 'ACTIVE'
            ? isTimedOut
              ? 'Tur süresi doldu'
              : `Zaman aşımı: ${remainingTimeoutSec} sn`
            : 'Tur Tamamlandı'}
        </span>
      </div>

      {/* Büyük Refleks Pad'i */}
      <button
        type="button"
        disabled={hasTapped || session.phase !== 'ACTIVE'}
        onClick={() => onAction('TAP', {})}
        className={`w-full min-h-[190px] sm:min-h-[220px] rounded-3xl border-2 p-6 flex flex-col items-center justify-center text-center gap-2.5 transition-all duration-150 select-none ${padClasses} ${
          !hasTapped && session.phase === 'ACTIVE'
            ? 'cursor-pointer active:scale-[0.98]'
            : 'cursor-default'
        }`}
      >
        <div
          className={`w-14 h-14 rounded-2xl flex items-center justify-center ${
            isGoSignal && !hasTapped && session.phase === 'ACTIVE'
              ? 'bg-white/90 text-emerald-600 animate-bounce'
              : myTap?.foul
                ? 'bg-white/80 text-rose-600'
                : 'bg-white/75 text-[#9B7BFF]'
          }`}
        >
          {myTap?.foul ? (
            <AlertTriangle className="w-7 h-7" />
          ) : isGoSignal && !hasTapped && session.phase === 'ACTIVE' ? (
            <Zap className="w-7 h-7" />
          ) : (
            <Sparkles className="w-7 h-7" />
          )}
        </div>
        <div className="text-2xl sm:text-3xl font-extrabold tracking-tight">{padTitle}</div>
        <p className="text-xs sm:text-sm max-w-md opacity-85 font-medium">{padSubtitle}</p>
      </button>

      {/* Oyuncu Tepki Süreleri */}
      <div className="space-y-2.5">
        <div className="flex items-center justify-between text-xs font-semibold text-[#2D2A4F]/75">
          <span>Bu Turun Tepki Süreleri</span>
          <span>
            Tepki verenler: {tappedCount} / {players.length}
          </span>
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5">
          {players.map((player) => {
            const tap = taps[String(player.userId)];
            const isRoundWinner = roundWinnerUserId === player.userId;
            const isMe = player.userId === currentUserId;

            let cardStyle = 'bg-white border-[#9B7BFF]/15';
            if (tap?.foul) {
              cardStyle = 'bg-[#FFB8C8]/35 border-rose-300';
            } else if (isRoundWinner) {
              cardStyle = 'bg-[#A7F3D0]/55 border-emerald-400';
            } else if (tap) {
              cardStyle = 'bg-[#F4EEFF]/80 border-[#9B7BFF]/30';
            }

            return (
              <div
                key={player.userId}
                className={`flex items-center justify-between gap-3 p-3.5 rounded-2xl border transition ${cardStyle}`}
              >
                <div className="flex items-center gap-2.5 min-w-0">
                  <AvatarBadge avatarId={player.avatarId} size="sm" />
                  <div className="min-w-0">
                    <div className="text-xs font-bold text-[#2D2A4F] truncate">
                      {player.username}
                      {isMe ? ' (Sen)' : ''}
                    </div>
                    <div className="text-[11px] text-[#2D2A4F]/65">
                      {tap
                        ? tap.foul
                          ? 'Erken Bastı!'
                          : `${tap.rank ? `${tap.rank}. sıra • ` : ''}+${tap.points ?? 0} puan`
                        : 'Bekleniyor...'}
                    </div>
                  </div>
                </div>

                <div className="shrink-0">
                  {tap ? (
                    tap.foul ? (
                      <span className="inline-flex items-center gap-1 px-2.5 py-1 rounded-full bg-[#FFB8C8] text-[#2D2A4F] text-xs font-bold">
                        <AlertTriangle className="w-3.5 h-3.5" />
                        Erken Bastı!
                      </span>
                    ) : (
                      <span className="inline-flex items-center gap-1 px-2.5 py-1 rounded-full bg-[#A7F3D0] text-[#2D2A4F] text-xs font-bold">
                        <CheckCircle2 className="w-3.5 h-3.5 text-emerald-700" />
                        {tap.reactionMs ?? 0} ms
                      </span>
                    )
                  ) : (
                    <span className="px-2.5 py-1 rounded-full bg-[#F4EEFF] text-[#2D2A4F]/60 text-[11px] font-semibold">
                      Hazır
                    </span>
                  )}
                </div>
              </div>
            );
          })}
        </div>
      </div>

      {/* Alt Kontrol */}
      <div className="flex flex-wrap items-center justify-between gap-3 text-xs">
        <span className="text-[#2D2A4F]/65">
          1. +100 • 2. +60 • 3-4. +30 • Erken Basma: -20 puan
        </span>

        {canAdvance && (
          <button
            type="button"
            onClick={() => onAction('NEXT_ROUND', {})}
            className="inline-flex items-center gap-1.5 px-4 py-2 rounded-xl bg-[#9B7BFF] text-white font-semibold hover:brightness-105 transition"
          >
            {session.round >= session.maxRounds ? 'Sonuçları Gör' : 'Sonraki Tur'}
            <ArrowRight className="w-4 h-4" />
          </button>
        )}
      </div>
    </div>
  );
}
