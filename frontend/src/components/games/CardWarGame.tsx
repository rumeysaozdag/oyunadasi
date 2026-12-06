import { Hand, Layers, Plus, SkipForward, Sparkles } from 'lucide-react';
import type { GameSessionView, RoomPlayer } from '../../types/game';
import { AvatarBadge } from '../AvatarBadge';

export interface GameComponentProps {
  session: GameSessionView;
  players: RoomPlayer[];
  currentUserId: number;
  hostUserId: number;
  onAction: (actionType: string, payload?: Record<string, unknown>) => void;
}

interface WarCard {
  color: string;
  value: string;
}

interface CardStyle {
  label: string;
  gradient: string;
  border: string;
  text: string;
  badgeBg: string;
}

const CARD_STYLES: Record<string, CardStyle> = {
  LILA: {
    label: 'Lila',
    gradient: 'from-[#B59BFF] via-[#9B7BFF] to-[#7B57E8]',
    border: 'border-[#6541D6]',
    text: 'text-white',
    badgeBg: 'bg-white/25 text-white',
  },
  PEMBE: {
    label: 'Pembe',
    gradient: 'from-[#FFB8C8] via-[#FF85A8] to-[#E65584]',
    border: 'border-[#CC3B6A]',
    text: 'text-white',
    badgeBg: 'bg-white/25 text-white',
  },
  SARI: {
    label: 'Sarı',
    gradient: 'from-[#FFE8A3] via-[#FFD97A] to-[#F0B429]',
    border: 'border-[#D4940F]',
    text: 'text-[#2D2A4F]',
    badgeBg: 'bg-white/60 text-[#2D2A4F]',
  },
  MINT: {
    label: 'Mint',
    gradient: 'from-[#C3FCE0] via-[#A7F3D0] to-[#34C68D]',
    border: 'border-[#1C9968]',
    text: 'text-[#2D2A4F]',
    badgeBg: 'bg-white/60 text-[#2D2A4F]',
  },
};

function getCardStyle(color: string): CardStyle {
  return CARD_STYLES[color] ?? CARD_STYLES.LILA;
}

function renderCardCenter(value: string) {
  if (value === 'PAS') {
    return (
      <div className="flex flex-col items-center gap-0.5">
        <SkipForward className="w-6 h-6" />
        <span className="text-xs font-extrabold tracking-wide">PAS</span>
      </div>
    );
  }
  if (value === '+2') {
    return (
      <div className="flex flex-col items-center gap-0.5">
        <Plus className="w-5 h-5" />
        <span className="text-xl font-black leading-none">+2</span>
      </div>
    );
  }
  return <span className="text-2xl sm:text-3xl font-black leading-none">{value}</span>;
}

export function CardWarGame({
  session,
  players,
  currentUserId,
  onAction,
}: GameComponentProps) {
  const myHand = Array.isArray(session.state.myHand)
    ? (session.state.myHand as WarCard[])
    : [];
  const handCounts =
    (session.state.handCounts as Record<string, number> | undefined) ?? {};
  const topCard = (session.state.topCard as WarCard | null | undefined) ?? null;
  const lastActionText =
    typeof session.state.lastActionText === 'string'
      ? session.state.lastActionText
      : 'Kartını oyna veya desteden kart çek.';
  const deckCount =
    typeof session.state.deckCount === 'number' ? session.state.deckCount : 0;

  const isMyTurn = session.phase === 'ACTIVE' && session.turnUserId === currentUserId;
  const turnPlayer = players.find((p) => p.userId === session.turnUserId);
  const opponents = players.filter((p) => p.userId !== currentUserId);

  const isCardPlayable = (card: WarCard) => {
    if (!isMyTurn || !topCard) return false;
    return card.color === topCard.color || card.value === topCard.value;
  };

  const hasAnyPlayable = myHand.some((card) => isCardPlayable(card));

  const handlePlayCard = (cardIndex: number) => {
    const card = myHand[cardIndex];
    if (!card || !isCardPlayable(card)) return;
    onAction('PLAY_CARD', { cardIndex });
  };

  const handleDrawCard = () => {
    if (!isMyTurn) return;
    onAction('DRAW_CARD');
  };

  const topStyle = topCard ? getCardStyle(topCard.color) : CARD_STYLES.LILA;

  return (
    <div className="space-y-6 text-[#2D2A4F]">
      {/* Üst Bilgi: Sıra ve Rakiplerin Kart Sayıları */}
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div className="flex flex-wrap items-center gap-2.5">
          {opponents.map((opp) => {
            const count = handCounts[String(opp.userId)] ?? 0;
            const isOppTurn = session.phase === 'ACTIVE' && session.turnUserId === opp.userId;

            return (
              <div
                key={opp.userId}
                className={`flex items-center gap-2.5 px-3 py-2 rounded-2xl border transition ${
                  isOppTurn
                    ? 'bg-[#F4EEFF] border-[#9B7BFF] ring-2 ring-[#9B7BFF]/30'
                    : 'bg-white border-[#9B7BFF]/15'
                }`}
              >
                <AvatarBadge avatarId={opp.avatarId} size="sm" />
                <div className="min-w-0">
                  <p className="text-xs font-bold truncate max-w-[100px]">{opp.username}</p>
                  <div className="flex items-center gap-1.5 text-[11px] text-[#2D2A4F]/70">
                    <Layers className="w-3 h-3 text-[#9B7BFF]" />
                    <span className="font-semibold">{count} kart</span>
                    {count === 1 && (
                      <span className="px-1.5 py-0.5 rounded-md bg-[#FFB8C8] text-[#2D2A4F] text-[9px] font-extrabold">
                        SON KART!
                      </span>
                    )}
                  </div>
                </div>
              </div>
            );
          })}
        </div>

        {session.phase === 'ACTIVE' && (
          <span
            className={`px-3.5 py-1.5 rounded-xl text-xs font-bold ${
              isMyTurn ? 'bg-[#A7F3D0] text-[#2D2A4F]' : 'bg-[#FFD97A]/75 text-[#2D2A4F]'
            }`}
          >
            {isMyTurn
              ? 'Kart oynama sırası sende!'
              : `Sıra: ${turnPlayer?.username ?? 'Rakip'}`}
          </span>
        )}
      </div>

      {/* Orta Masa: Çekme Destesi + Ortadaki Kart */}
      <div className="rounded-3xl p-6 bg-gradient-to-br from-[#F4EEFF] via-[#FFF8FB] to-[#EBFFF6] border-2 border-[#9B7BFF]/25 flex flex-col items-center gap-5">
        <div className="flex flex-wrap items-center justify-center gap-6 sm:gap-10">
          {/* Deste (Kart Çek) */}
          <div className="flex flex-col items-center gap-2">
            <button
              type="button"
              disabled={!isMyTurn}
              onClick={handleDrawCard}
              className={`relative w-24 h-36 sm:w-28 sm:h-40 rounded-2xl border-2 border-[#2D2A4F]/30 bg-gradient-to-br from-[#4D4294] via-[#3A3175] to-[#2D2A4F] text-white shadow-lg flex flex-col items-center justify-center gap-2 transition ${
                isMyTurn
                  ? 'hover:-translate-y-1 hover:shadow-xl cursor-pointer ring-2 ring-[#9B7BFF]/60'
                  : 'opacity-75 cursor-not-allowed'
              }`}
            >
              <Sparkles className="w-6 h-6 text-[#FFD97A]" />
              <span className="text-xs font-extrabold tracking-wide">KART ÇEK</span>
              <span className="text-[10px] px-2 py-0.5 rounded-full bg-white/15 font-semibold">
                {deckCount} kart
              </span>
            </button>
            <span className="text-[11px] font-semibold text-[#2D2A4F]/70">Deste</span>
          </div>

          {/* Ortadaki Atılan Kart */}
          <div className="flex flex-col items-center gap-2">
            {topCard ? (
              <div
                className={`relative w-24 h-36 sm:w-28 sm:h-40 rounded-2xl border-2 ${topStyle.border} bg-gradient-to-br ${topStyle.gradient} ${topStyle.text} shadow-lg p-2.5 flex flex-col justify-between select-none`}
              >
                <div className="flex items-center justify-between">
                  <span className="text-xs font-extrabold">{topCard.value}</span>
                  <span
                    className={`text-[9px] font-bold px-1.5 py-0.5 rounded-md ${topStyle.badgeBg}`}
                  >
                    {topStyle.label}
                  </span>
                </div>

                <div className="flex items-center justify-center">
                  <div className="w-14 h-14 rounded-2xl bg-white/25 flex items-center justify-center backdrop-blur-xs">
                    {renderCardCenter(topCard.value)}
                  </div>
                </div>

                <div className="flex items-center justify-end">
                  <span className="text-xs font-extrabold">{topCard.value}</span>
                </div>
              </div>
            ) : (
              <div className="w-24 h-36 sm:w-28 sm:h-40 rounded-2xl border-2 border-dashed border-[#9B7BFF]/40 flex items-center justify-center text-xs text-[#2D2A4F]/40">
                Kart Yok
              </div>
            )}
            <span className="text-[11px] font-semibold text-[#2D2A4F]/70">Ortadaki Kart</span>
          </div>
        </div>

        {/* Son Hamle Bannerı */}
        <div className="w-full max-w-lg text-center px-4 py-2.5 rounded-2xl bg-white/85 border border-[#9B7BFF]/20 text-xs sm:text-sm font-semibold text-[#2D2A4F]">
          {lastActionText}
        </div>
      </div>

      {/* Senin Elin */}
      <div className="space-y-3">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <div className="flex items-center gap-2">
            <Hand className="w-4 h-4 text-[#9B7BFF]" />
            <h4 className="text-sm font-bold">
              Senin Elin ({myHand.length} kart)
            </h4>
          </div>

          {isMyTurn && !hasAnyPlayable && (
            <button
              type="button"
              onClick={handleDrawCard}
              className="px-3 py-1.5 rounded-xl bg-[#FFD97A] text-[#2D2A4F] text-xs font-bold hover:brightness-95 transition cursor-pointer"
            >
              Eşleşen kart yok — Desteden Çek
            </button>
          )}
        </div>

        {myHand.length === 0 ? (
          <div className="rounded-2xl p-6 text-center bg-[#F4EEFF]/60 border border-dashed border-[#9B7BFF]/30 text-xs font-semibold text-[#2D2A4F]/65">
            Elinde kart kalmadı!
          </div>
        ) : (
          <div className="flex flex-wrap items-end justify-center gap-2.5 sm:gap-3 pt-2 pb-1">
            {myHand.map((card, idx) => {
              const style = getCardStyle(card.color);
              const playable = isCardPlayable(card);

              return (
                <button
                  key={`${card.color}-${card.value}-${idx}`}
                  type="button"
                  disabled={!playable}
                  onClick={() => handlePlayCard(idx)}
                  aria-label={`${style.label} ${card.value} kartını oyna`}
                  className={`relative w-20 h-30 sm:w-24 sm:h-34 rounded-2xl border-2 ${style.border} bg-gradient-to-br ${style.gradient} ${style.text} p-2 flex flex-col justify-between transition-all duration-150 select-none ${
                    playable
                      ? '-translate-y-2 hover:-translate-y-4 ring-3 ring-[#A7F3D0] shadow-lg cursor-pointer'
                      : isMyTurn
                        ? 'opacity-45 scale-95 cursor-not-allowed'
                        : 'opacity-85 cursor-default shadow-sm'
                  }`}
                >
                  <div className="flex items-center justify-between w-full">
                    <span className="text-xs font-extrabold">{card.value}</span>
                    <span
                      className={`text-[9px] font-bold px-1.5 py-0.5 rounded-md ${style.badgeBg}`}
                    >
                      {style.label}
                    </span>
                  </div>

                  <div className="flex items-center justify-center my-auto">
                    {renderCardCenter(card.value)}
                  </div>

                  <div className="flex items-center justify-between w-full">
                    <span className="text-[9px] font-bold opacity-80">
                      {playable ? 'Oyna' : ''}
                    </span>
                    <span className="text-xs font-extrabold">{card.value}</span>
                  </div>
                </button>
              );
            })}
          </div>
        )}
      </div>

      <p className="text-center text-[11px] text-[#2D2A4F]/60">
        Ortadaki kartla aynı renk veya aynı değerdeki kartı oyna (+15 puan). PAS sıradaki oyuncuyu atlar, +2 rakibe 2 kart çektirir. Elini ilk bitiren +140 puanla kazanır!
      </p>
    </div>
  );
}
