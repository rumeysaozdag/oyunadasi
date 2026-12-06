import { useEffect, useState } from 'react';
import {
  CheckCircle2,
  Eye,
  MapPin,
  MessageSquareText,
  Send,
  ShieldAlert,
  ShieldCheck,
  Sparkles,
  Vote,
} from 'lucide-react';
import type { GameSessionView, RoomPlayer } from '../../types/game';
import { AvatarBadge } from '../AvatarBadge';

export interface GameComponentProps {
  session: GameSessionView;
  players: RoomPlayer[];
  currentUserId: number;
  hostUserId: number;
  onAction: (actionType: string, payload?: Record<string, unknown>) => void;
}

const DEFAULT_LOCATIONS = [
  'PLAJ',
  'DENİZ FENERİ',
  'KORSAN GEMİSİ',
  'PALMİYE ORMANI',
  'VOLKAN',
  'LİMAN',
  'SU ALTI MAĞARASI',
  'ADA PAZARI',
];

export function SecretTraitorGame({
  session,
  players,
  currentUserId,
  hostUserId,
  onAction,
}: GameComponentProps) {
  const step = (session.state.step as string) ?? 'CLUES';
  const serverRole = session.state.myRole as 'TRAITOR' | 'VILLAGER' | null | undefined;
  const serverSecretLocation = session.state.secretLocation as string | null | undefined;
  const locations = (session.state.locations as string[]) ?? DEFAULT_LOCATIONS;
  const clues = (session.state.clues as Record<string, string>) ?? {};
  const clueSubmittedUserIds = (session.state.clueSubmittedUserIds as number[]) ?? [];
  const votedUserIds = (session.state.votedUserIds as number[]) ?? [];
  const serverMyVote = session.state.myVote as number | null | undefined;

  const traitorUserId =
    typeof session.state.traitorUserId === 'number' ? session.state.traitorUserId : null;
  const eliminatedUserId =
    typeof session.state.eliminatedUserId === 'number' ? session.state.eliminatedUserId : null;
  const traitorCaught =
    typeof session.state.traitorCaught === 'boolean' ? session.state.traitorCaught : null;
  const voteCounts = (session.state.voteCounts as Record<string, number> | null | undefined) ?? null;

  const matchKey = session.matchId ?? 0;
  const [privateCache, setPrivateCache] = useState<{
    matchKey: number;
    role: 'TRAITOR' | 'VILLAGER' | null;
    location: string | null;
    myVote: number | null;
  }>({ matchKey, role: null, location: null, myVote: null });

  const [clueInput, setClueInput] = useState('');

  useEffect(() => {
    setPrivateCache((prev) => {
      const base =
        prev.matchKey === matchKey
          ? prev
          : { matchKey, role: null, location: null, myVote: null };

      const nextRole = serverRole ?? base.role;
      const nextLocation =
        typeof serverSecretLocation === 'string' && serverSecretLocation.length > 0
          ? serverSecretLocation
          : base.location;
      const nextVote = typeof serverMyVote === 'number' ? serverMyVote : base.myVote;

      if (
        prev.matchKey === matchKey &&
        prev.role === nextRole &&
        prev.location === nextLocation &&
        prev.myVote === nextVote
      ) {
        return prev;
      }

      return {
        matchKey,
        role: nextRole,
        location: nextLocation,
        myVote: nextVote,
      };
    });
  }, [matchKey, serverRole, serverSecretLocation, serverMyVote]);

  useEffect(() => {
    setClueInput('');
  }, [matchKey]);

  const effectiveRole =
    serverRole ?? (privateCache.matchKey === matchKey ? privateCache.role : null);
  const effectiveLocation =
    (typeof serverSecretLocation === 'string' && serverSecretLocation.length > 0
      ? serverSecretLocation
      : null) ?? (privateCache.matchKey === matchKey ? privateCache.location : null);
  const effectiveMyVote =
    typeof serverMyVote === 'number'
      ? serverMyVote
      : privateCache.matchKey === matchKey
        ? privateCache.myVote
        : null;

  const isFinished = session.phase === 'FINISHED' || step === 'REVEAL';
  const hasSubmittedClue =
    Boolean(clues[String(currentUserId)]) || clueSubmittedUserIds.includes(currentUserId);
  const hasVoted = effectiveMyVote !== null || votedUserIds.includes(currentUserId);

  const traitorPlayer = players.find((p) => p.userId === traitorUserId) ?? null;
  const eliminatedPlayer = players.find((p) => p.userId === eliminatedUserId) ?? null;
  const isTraitor = effectiveRole === 'TRAITOR';

  const handleSubmitClue = (e: React.FormEvent) => {
    e.preventDefault();
    const trimmed = clueInput.trim();
    if (!trimmed || hasSubmittedClue || step !== 'CLUES' || isFinished) return;
    onAction('SUBMIT_CLUE', { clue: trimmed });
    setClueInput('');
  };

  const handleCastVote = (targetUserId: number) => {
    if (hasVoted || step !== 'VOTING' || isFinished || targetUserId === currentUserId) return;
    setPrivateCache((prev) => ({
      matchKey,
      role: prev.matchKey === matchKey ? prev.role : effectiveRole,
      location: prev.matchKey === matchKey ? prev.location : effectiveLocation,
      myVote: targetUserId,
    }));
    onAction('CAST_VOTE', { targetUserId });
  };

  return (
    <div className="space-y-5">
      {/* Aşama Göstergesi */}
      <div className="flex flex-wrap items-center justify-between gap-2 text-xs">
        <div className="flex flex-wrap items-center gap-1.5">
          {[
            { id: 'CLUES', label: '1. İpucu' },
            { id: 'VOTING', label: '2. Oylama' },
            { id: 'REVEAL', label: '3. İfşa' },
          ].map((phaseItem) => {
            const active = (isFinished ? 'REVEAL' : step) === phaseItem.id;
            return (
              <span
                key={phaseItem.id}
                className={`px-3 py-1 rounded-full font-bold transition ${
                  active
                    ? 'bg-[#9B7BFF] text-white'
                    : 'bg-[#F4EEFF] text-[#2D2A4F]/65'
                }`}
              >
                {phaseItem.label}
              </span>
            );
          })}
        </div>

        <span className="text-[#2D2A4F]/70 font-semibold">
          {step === 'CLUES' && !isFinished
            ? `İpuçları: ${clueSubmittedUserIds.length} / ${players.length}`
            : step === 'VOTING' && !isFinished
              ? `Oylar: ${votedUserIds.length} / ${players.length}`
              : 'Sonuç Açıklandı'}
        </span>
      </div>

      {/* Gizli Rol Kartı */}
      <div
        className={`rounded-3xl p-5 border-2 transition ${
          isTraitor
            ? 'bg-gradient-to-br from-[#FFB8C8]/65 via-[#FFF0F3] to-[#FFD97A]/45 border-rose-400'
            : 'bg-gradient-to-br from-[#A7F3D0]/55 via-[#F4EEFF] to-white border-[#9B7BFF]/35'
        }`}
      >
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
          <div className="flex items-center gap-3">
            <div
              className={`w-12 h-12 rounded-2xl flex items-center justify-center shrink-0 ${
                isTraitor ? 'bg-[#FFB8C8] text-[#2D2A4F]' : 'bg-[#A7F3D0] text-[#2D2A4F]'
              }`}
            >
              {isTraitor ? (
                <ShieldAlert className="w-6 h-6" />
              ) : (
                <ShieldCheck className="w-6 h-6" />
              )}
            </div>
            <div>
              <span className="text-[11px] font-bold uppercase tracking-wider text-[#2D2A4F]/65">
                Gizli Rolün
              </span>
              <h3 className="text-lg font-extrabold text-[#2D2A4F]">
                {isTraitor
                  ? 'Gizli Hainsin! 🕵️'
                  : effectiveRole === 'VILLAGER'
                    ? 'Ada Köylüsüsün 🌴'
                    : 'Rolün Yükleniyor...'}
              </h3>
            </div>
          </div>

          {!isTraitor && effectiveLocation && (
            <div className="inline-flex items-center gap-2 px-4 py-2 rounded-2xl bg-[#FFD97A] text-[#2D2A4F] shadow-xs">
              <MapPin className="w-4 h-4 shrink-0" />
              <div>
                <span className="block text-[10px] font-bold uppercase opacity-70">
                  Gizli Mekan
                </span>
                <span className="text-sm font-extrabold">{effectiveLocation}</span>
              </div>
            </div>
          )}
        </div>

        <p className="mt-3 text-xs sm:text-sm text-[#2D2A4F]/85 font-medium">
          {isTraitor
            ? 'Gizli Hainsin! Mekanı çaktırmadan tahmin et, inandırıcı bir ipucu ver ve oylamada kendini ele verme.'
            : 'Mekanı doğrudan söylemeden kısa bir ipucu yaz. İpuçlarını okuyup gizli haini bul!'}
        </p>
      </div>

      {/* Dramatik İfşa Banner'ı (Oyun Bittiğinde) */}
      {isFinished && (
        <div
          className={`rounded-3xl p-5 border-2 space-y-3 ${
            traitorCaught
              ? 'bg-gradient-to-r from-[#A7F3D0]/80 via-[#F4EEFF] to-[#FFD97A]/55 border-emerald-500'
              : 'bg-gradient-to-r from-[#FFB8C8]/80 via-[#FFE4EC] to-[#FFD97A]/55 border-rose-400'
          }`}
        >
          <div className="flex items-center gap-3">
            <div className="w-11 h-11 rounded-2xl bg-white/85 flex items-center justify-center shrink-0">
              {traitorCaught ? (
                <Sparkles className="w-6 h-6 text-emerald-600" />
              ) : (
                <Eye className="w-6 h-6 text-rose-600" />
              )}
            </div>
            <div>
              <h4 className="text-lg font-extrabold text-[#2D2A4F]">
                {traitorCaught ? 'Hain Yakalandı! 🎉' : 'Hain Kaçtı! 🕵️'}
              </h4>
              <p className="text-xs text-[#2D2A4F]/80">
                {traitorCaught
                  ? 'Ada sakinleri doğru şüpheliyi buldu ve adayı kurtardı!'
                  : eliminatedPlayer
                    ? `Masum oyuncu ${eliminatedPlayer.username} elendi, gizli hain +150 puanla kazandı!`
                    : 'Oylar berabere kaldı, kimse elenemedi ve gizli hain +150 puanla kaçtı!'}
              </p>
            </div>
          </div>

          <div className="flex flex-wrap gap-2 text-xs font-bold">
            <span className="px-3 py-1.5 rounded-xl bg-white/85 text-[#2D2A4F]">
              Gizli Hain: {traitorPlayer?.username ?? 'Bilinmiyor'}
            </span>
            {serverSecretLocation && (
              <span className="px-3 py-1.5 rounded-xl bg-[#FFD97A] text-[#2D2A4F]">
                Gizli Mekan: {serverSecretLocation}
              </span>
            )}
            {eliminatedPlayer && (
              <span className="px-3 py-1.5 rounded-xl bg-[#F4EEFF] text-[#2D2A4F]">
                Elenen: {eliminatedPlayer.username}
              </span>
            )}
          </div>
        </div>
      )}

      {/* Aşama 1: İpucu Gönderme Formu */}
      {!isFinished && step === 'CLUES' && (
        <form
          onSubmit={handleSubmitClue}
          className="rounded-2xl bg-[#F4EEFF]/80 border border-[#9B7BFF]/20 p-4 space-y-3"
        >
          <div className="flex items-center gap-2 text-xs font-bold text-[#2D2A4F]">
            <MessageSquareText className="w-4 h-4 text-[#9B7BFF]" />
            <span>Kısa İpucunu Gönder</span>
          </div>

          {hasSubmittedClue ? (
            <div className="flex items-center gap-2 text-xs font-semibold text-emerald-700 bg-[#A7F3D0]/50 px-3.5 py-2.5 rounded-xl">
              <CheckCircle2 className="w-4 h-4 shrink-0" />
              <span>İpucun gönderildi! Diğer oyuncuların ipuçları bekleniyor...</span>
            </div>
          ) : (
            <div className="flex flex-col sm:flex-row gap-2">
              <input
                type="text"
                maxLength={80}
                value={clueInput}
                onChange={(e) => setClueInput(e.target.value)}
                placeholder={
                  isTraitor
                    ? 'Mekanı biliyormuş gibi genel bir ipucu yaz...'
                    : 'Mekanı fazla belli etmeyen kısa bir ipucu yaz...'
                }
                className="flex-1 rounded-xl bg-white px-3.5 py-2.5 text-sm text-[#2D2A4F] border border-[#9B7BFF]/20 focus:outline-none focus:ring-2 focus:ring-[#9B7BFF]"
              />
              <button
                type="submit"
                disabled={!clueInput.trim()}
                className="inline-flex items-center justify-center gap-1.5 px-5 py-2.5 rounded-xl bg-[#9B7BFF] text-white text-xs font-bold hover:brightness-105 transition disabled:opacity-50"
              >
                <Send className="w-3.5 h-3.5" />
                Gönder
              </button>
            </div>
          )}
        </form>
      )}

      {/* İpucu Panosu */}
      <div className="space-y-2.5">
        <h4 className="text-xs font-bold uppercase tracking-wider text-[#2D2A4F]/70 flex items-center gap-1.5">
          <MessageSquareText className="w-3.5 h-3.5 text-[#9B7BFF]" />
          İpucu Panosu
        </h4>
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5">
          {players.map((player) => {
            const clueText = clues[String(player.userId)];
            const isPlayerTraitor = isFinished && traitorUserId === player.userId;
            const playerVotes = voteCounts ? (voteCounts[String(player.userId)] ?? 0) : null;

            return (
              <div
                key={player.userId}
                className={`p-3.5 rounded-2xl border transition space-y-2 ${
                  isPlayerTraitor
                    ? 'bg-[#FFB8C8]/45 border-rose-400'
                    : 'bg-white border-[#9B7BFF]/15'
                }`}
              >
                <div className="flex items-center justify-between gap-2">
                  <div className="flex items-center gap-2 min-w-0">
                    <AvatarBadge avatarId={player.avatarId} size="sm" />
                    <span className="text-xs font-bold text-[#2D2A4F] truncate">
                      {player.username}
                      {player.userId === currentUserId ? ' (Sen)' : ''}
                      {player.userId === hostUserId ? ' ★' : ''}
                    </span>
                  </div>
                  {isPlayerTraitor && (
                    <span className="px-2 py-0.5 rounded-full bg-rose-500 text-white text-[10px] font-bold shrink-0">
                      HAİN
                    </span>
                  )}
                  {isFinished && playerVotes !== null && (
                    <span className="px-2 py-0.5 rounded-full bg-[#F4EEFF] text-[#2D2A4F] text-[10px] font-bold shrink-0">
                      {playerVotes} oy
                    </span>
                  )}
                </div>

                <div className="rounded-xl bg-[#F4EEFF]/70 px-3 py-2 text-xs text-[#2D2A4F]">
                  {clueText ? (
                    <span className="font-medium">“{clueText}”</span>
                  ) : (
                    <span className="italic text-[#2D2A4F]/50">İpucu yazıyor...</span>
                  )}
                </div>
              </div>
            );
          })}
        </div>
      </div>

      {/* Aşama 2: Oylama Kartları */}
      {!isFinished && step === 'VOTING' && (
        <div className="rounded-2xl bg-[#FFF7DF]/80 border border-[#FFD97A] p-4 space-y-3">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <div className="flex items-center gap-2 text-xs font-bold text-[#2D2A4F]">
              <Vote className="w-4 h-4 text-[#9B7BFF]" />
              <span>Hain Olduğunu Düşündüğün Oyuncuyu Oyla</span>
            </div>
            {hasVoted && (
              <span className="text-[11px] font-bold text-emerald-700">
                Oyun kaydedildi, diğerleri bekleniyor...
              </span>
            )}
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5">
            {players.map((player) => {
              const isSelf = player.userId === currentUserId;
              const isSelectedTarget = effectiveMyVote === player.userId;
              const playerHasVoted = votedUserIds.includes(player.userId);

              return (
                <button
                  key={player.userId}
                  type="button"
                  disabled={isSelf || hasVoted}
                  onClick={() => handleCastVote(player.userId)}
                  className={`flex items-center justify-between gap-3 p-3.5 rounded-2xl border-2 text-left transition ${
                    isSelectedTarget
                      ? 'bg-[#9B7BFF] text-white border-[#9B7BFF]'
                      : isSelf
                        ? 'bg-white/60 border-[#9B7BFF]/10 text-[#2D2A4F]/50 cursor-not-allowed'
                        : 'bg-white border-[#9B7BFF]/20 hover:border-[#9B7BFF] hover:bg-[#F4EEFF] text-[#2D2A4F]'
                  } disabled:cursor-default`}
                >
                  <div className="flex items-center gap-2.5 min-w-0">
                    <AvatarBadge avatarId={player.avatarId} size="sm" />
                    <div className="min-w-0">
                      <div className="text-xs font-bold truncate">
                        {player.username}
                        {isSelf ? ' (Sen)' : ''}
                      </div>
                      <div
                        className={`text-[11px] ${
                          isSelectedTarget ? 'text-white/85' : 'text-[#2D2A4F]/60'
                        }`}
                      >
                        {isSelf
                          ? 'Kendine oy veremezsin'
                          : isSelectedTarget
                            ? 'Şüpheli olarak seçtin'
                            : playerHasVoted
                              ? 'Oyunu kullandı'
                              : 'Oylamak için tıkla'}
                      </div>
                    </div>
                  </div>
                  {isSelectedTarget && <CheckCircle2 className="w-4 h-4 shrink-0" />}
                </button>
              );
            })}
          </div>
        </div>
      )}

      {/* Olası Ada Mekanları Referansı */}
      <div className="rounded-2xl bg-[#F4EEFF]/60 border border-[#9B7BFF]/15 p-4 space-y-2">
        <div className="text-[11px] font-bold uppercase tracking-wider text-[#2D2A4F]/65 flex items-center gap-1.5">
          <MapPin className="w-3.5 h-3.5 text-[#9B7BFF]" />
          Olası Ada Mekanları
        </div>
        <div className="flex flex-wrap gap-1.5">
          {locations.map((loc) => {
            const isHighlighted =
              (isFinished && serverSecretLocation === loc) ||
              (!isTraitor && effectiveLocation === loc);
            return (
              <span
                key={loc}
                className={`px-2.5 py-1 rounded-xl text-[11px] font-bold ${
                  isHighlighted
                    ? 'bg-[#FFD97A] text-[#2D2A4F] ring-1 ring-[#9B7BFF]/40'
                    : 'bg-white text-[#2D2A4F]/75 border border-[#9B7BFF]/15'
                }`}
              >
                {loc}
              </span>
            );
          })}
        </div>
      </div>
    </div>
  );
}
