import { useEffect, useState } from 'react';
import { ArrowRight, CheckCircle2, Flame, Lock, Sparkles, Users } from 'lucide-react';
import type { GameSessionView, RoomPlayer } from '../../types/game';

export interface GameComponentProps {
  session: GameSessionView;
  players: RoomPlayer[];
  currentUserId: number;
  hostUserId: number;
  onAction: (actionType: string, payload?: Record<string, unknown>) => void;
}

type RpsMove = 'ROCK' | 'PAPER' | 'SCISSORS';

interface RevealedMoveEntry {
  move: RpsMove;
  doubleDown: boolean;
  delta: number;
}

const MOVE_OPTIONS: Array<{ id: RpsMove; emoji: string; label: string; beats: string }> = [
  { id: 'ROCK', emoji: '🪨', label: 'Taş', beats: 'Makası yener' },
  { id: 'PAPER', emoji: '📄', label: 'Kağıt', beats: 'Taşı yener' },
  { id: 'SCISSORS', emoji: '✂️', label: 'Makas', beats: 'Kağıdı yener' },
];

function getMoveMeta(move: string | null | undefined) {
  return MOVE_OPTIONS.find((m) => m.id === move) ?? null;
}

export function RpsBlitzGame({
  session,
  players,
  currentUserId,
  hostUserId,
  onAction,
}: GameComponentProps) {
  const submittedUserIds = (session.state.submittedUserIds as number[]) ?? [];
  const myMove = (session.state.myMove as RpsMove | null | undefined) ?? null;
  const myDoubleDown = Boolean(session.state.myDoubleDown);
  const revealedMoves =
    (session.state.revealedMoves as Record<string, RevealedMoveEntry> | null | undefined) ?? null;

  const [selectedMove, setSelectedMove] = useState<RpsMove | null>(null);
  const [doubleDown, setDoubleDown] = useState(false);

  useEffect(() => {
    setSelectedMove(null);
    setDoubleDown(false);
  }, [session.round]);

  const isActive = session.phase === 'ACTIVE';
  const hasLockedIn = myMove !== null;
  const hostPlayer = players.find((p) => p.userId === hostUserId);

  const handleLockIn = () => {
    if (!selectedMove || hasLockedIn || !isActive) return;
    onAction('CHOOSE_MOVE', { move: selectedMove, doubleDown });
  };

  return (
    <div className="space-y-5 text-[#2D2A4F]">
      {/* Üst Durum Çubuğu */}
      <div className="flex flex-wrap items-center justify-between gap-2 rounded-2xl bg-[#F4EEFF] px-4 py-3 text-xs">
        <div className="flex items-center gap-2">
          <span className="inline-flex items-center gap-1.5 px-3 py-1 rounded-full bg-[#FFD97A] font-bold">
            <Flame className="w-3.5 h-3.5 text-[#2D2A4F]" />
            Tur {session.round} / {session.maxRounds}
          </span>
          <span className="inline-flex items-center gap-1.5 px-3 py-1 rounded-full bg-white font-semibold">
            <Users className="w-3.5 h-3.5 text-[#9B7BFF]" />
            Hazır: {submittedUserIds.length} / {players.length}
          </span>
        </div>

        <span className="text-[#2D2A4F]/65 font-semibold">
          {isActive
            ? hasLockedIn
              ? 'Hamlen kilitlendi'
              : 'Hamleni seç ve kilitle'
            : `Tur sonucu açıldı${hostPlayer ? ` • Oda: ${hostPlayer.username}` : ''}`}
        </span>
      </div>

      {/* Aktif Seçim Alanı */}
      {isActive && (
        <div className="space-y-4">
          {!hasLockedIn ? (
            <>
              <div className="grid grid-cols-3 gap-3">
                {MOVE_OPTIONS.map((option) => {
                  const isPicked = selectedMove === option.id;
                  return (
                    <button
                      key={option.id}
                      type="button"
                      onClick={() => setSelectedMove(option.id)}
                      className={`group flex flex-col items-center justify-center gap-2 rounded-3xl border-2 p-5 transition ${
                        isPicked
                          ? 'bg-[#9B7BFF] text-white border-[#9B7BFF] scale-[1.02] shadow-md'
                          : 'bg-white border-[#9B7BFF]/20 hover:border-[#9B7BFF] hover:bg-[#F4EEFF]/70'
                      }`}
                    >
                      <span className="text-4xl sm:text-5xl select-none">{option.emoji}</span>
                      <span className="text-sm sm:text-base font-extrabold">{option.label}</span>
                      <span
                        className={`text-[11px] font-medium ${
                          isPicked ? 'text-white/85' : 'text-[#2D2A4F]/60'
                        }`}
                      >
                        {option.beats}
                      </span>
                    </button>
                  );
                })}
              </div>

              {/* 2x Blöf Riski Anahtarı */}
              <div
                className={`rounded-2xl border-2 p-4 flex flex-wrap items-center justify-between gap-3 transition ${
                  doubleDown
                    ? 'bg-[#FFD97A]/45 border-[#FFD97A]'
                    : 'bg-[#F4EEFF]/65 border-[#9B7BFF]/15'
                }`}
              >
                <div className="space-y-0.5">
                  <div className="flex items-center gap-1.5 text-sm font-extrabold">
                    <span>2x Blöf Riski 🔥</span>
                    {doubleDown && (
                      <span className="px-2 py-0.5 rounded-full bg-[#FFB8C8] text-[10px] font-black uppercase">
                        AKTİF
                      </span>
                    )}
                  </div>
                  <p className="text-xs text-[#2D2A4F]/75">
                    En az 1 rakibi yenersen galibiyet başına <strong>+80 puan</strong>; hiç kazanamazsan{' '}
                    <strong>-20 puan</strong> ceza!
                  </p>
                </div>

                <button
                  type="button"
                  role="switch"
                  aria-checked={doubleDown}
                  onClick={() => setDoubleDown((prev) => !prev)}
                  className={`relative inline-flex h-8 w-14 shrink-0 items-center rounded-full transition ${
                    doubleDown ? 'bg-[#9B7BFF]' : 'bg-[#2D2A4F]/20'
                  }`}
                >
                  <span
                    className={`inline-block h-6 w-6 transform rounded-full bg-white shadow transition ${
                      doubleDown ? 'translate-x-7' : 'translate-x-1'
                    }`}
                  />
                </button>
              </div>

              {/* Hamleyi Kilitle Butonu */}
              <button
                type="button"
                disabled={!selectedMove}
                onClick={handleLockIn}
                className="w-full inline-flex items-center justify-center gap-2 py-3.5 px-5 rounded-2xl bg-[#9B7BFF] text-white text-sm font-extrabold hover:brightness-105 disabled:opacity-45 transition shadow-xs"
              >
                <Lock className="w-4 h-4" />
                {doubleDown ? '2x Blöf ile Hamleyi Kilitle 🔥' : 'Hamleyi Kilitle'}
              </button>
            </>
          ) : (
            <div className="rounded-3xl bg-gradient-to-br from-[#F4EEFF] via-white to-[#A7F3D0]/30 border-2 border-[#9B7BFF]/20 p-6 text-center space-y-3">
              <div className="text-5xl">{getMoveMeta(myMove)?.emoji ?? '🔒'}</div>
              <div className="space-y-1">
                <p className="text-base font-extrabold">
                  Seçimin Kilitlendi: {getMoveMeta(myMove)?.label ?? myMove}
                  {myDoubleDown ? ' • 2x Blöf 🔥' : ''}
                </p>
                <p className="text-xs text-[#2D2A4F]/70">
                  Diğer oyuncular hamlelerini kilitlediğinde kartlar aynı anda açılacak!
                </p>
              </div>

              <div className="flex flex-wrap justify-center gap-2 pt-2">
                {players.map((p) => {
                  const ready = submittedUserIds.includes(p.userId);
                  return (
                    <span
                      key={p.userId}
                      className={`inline-flex items-center gap-1.5 px-3 py-1 rounded-full text-xs font-bold ${
                        ready
                          ? 'bg-[#A7F3D0] text-[#2D2A4F]'
                          : 'bg-[#F4EEFF] text-[#2D2A4F]/65'
                      }`}
                    >
                      {ready && <CheckCircle2 className="w-3.5 h-3.5 text-emerald-700" />}
                      {p.username}
                      {p.userId === currentUserId ? ' (Sen)' : ''}
                    </span>
                  );
                })}
              </div>
            </div>
          )}
        </div>
      )}

      {/* Tur Sonucu Karşılaştırma Kartları */}
      {!isActive && revealedMoves && (
        <div className="space-y-4">
          <div className="flex items-center gap-1.5 text-xs font-bold uppercase tracking-wider text-[#2D2A4F]/70">
            <Sparkles className="w-4 h-4 text-[#9B7BFF]" />
            <span>Tur Hamleleri Açıldı</span>
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            {players.map((player) => {
              const entry = revealedMoves[String(player.userId)];
              const meta = getMoveMeta(entry?.move);
              const delta = entry?.delta ?? 0;
              const isMe = player.userId === currentUserId;

              const deltaBadge =
                delta > 0
                  ? 'bg-[#A7F3D0] text-emerald-900'
                  : delta < 0
                    ? 'bg-[#FFB8C8] text-rose-900'
                    : 'bg-[#F4EEFF] text-[#2D2A4F]/75';

              return (
                <div
                  key={player.userId}
                  className={`rounded-2xl border-2 p-4 flex items-center justify-between gap-3 ${
                    isMe
                      ? 'bg-[#F4EEFF]/70 border-[#9B7BFF]/45'
                      : 'bg-white border-[#9B7BFF]/15'
                  }`}
                >
                  <div className="flex items-center gap-3 min-w-0">
                    <div className="w-12 h-12 rounded-2xl bg-[#F4EEFF] flex items-center justify-center text-3xl shrink-0">
                      {meta?.emoji ?? '❓'}
                    </div>
                    <div className="min-w-0">
                      <div className="flex items-center gap-1.5 flex-wrap">
                        <span className="font-extrabold text-sm truncate">
                          {player.username}
                          {isMe ? ' (Sen)' : ''}
                        </span>
                        {entry?.doubleDown && (
                          <span className="px-2 py-0.5 rounded-full bg-[#FFD97A] text-[10px] font-black">
                            2x BLÖF 🔥
                          </span>
                        )}
                      </div>
                      <p className="text-xs text-[#2D2A4F]/70 font-semibold">
                        {meta?.label ?? 'Seçim yok'}
                      </p>
                    </div>
                  </div>

                  <span className={`px-3 py-1.5 rounded-xl text-xs font-black shrink-0 ${deltaBadge}`}>
                    {delta > 0 ? `+${delta}` : delta} puan
                  </span>
                </div>
              );
            })}
          </div>

          {session.phase === 'ROUND_END' && (
            <div className="flex justify-end">
              <button
                type="button"
                onClick={() => onAction('NEXT_ROUND', {})}
                className="inline-flex items-center gap-1.5 px-5 py-2.5 rounded-xl bg-[#9B7BFF] text-white text-xs font-extrabold hover:brightness-105 transition shadow-xs"
              >
                {session.round >= session.maxRounds ? 'Sonuçları Gör' : 'Sonraki Tur'}
                <ArrowRight className="w-4 h-4" />
              </button>
            </div>
          )}
        </div>
      )}

      {/* Puanlama İpucu */}
      <p className="text-[11px] text-center text-[#2D2A4F]/60">
        Normal puan: Galibiyet +40 / Mağlubiyet -10 • 2x Blöf: Galibiyet +80 / Kazanamazsan -20
      </p>
    </div>
  );
}
