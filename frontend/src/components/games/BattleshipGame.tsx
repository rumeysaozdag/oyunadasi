import { Anchor, Crosshair, Flame, Shield } from 'lucide-react';
import type { GameSessionView, RoomPlayer } from '../../types/game';

export interface GameComponentProps {
  session: GameSessionView;
  players: RoomPlayer[];
  currentUserId: number;
  hostUserId: number;
  onAction: (actionType: string, payload?: Record<string, unknown>) => void;
}

interface LastShot {
  shooterId: number;
  index: number;
  hit: boolean;
}

const COL_LABELS = ['A', 'B', 'C', 'D', 'E', 'F'];

function formatCoord(index: number, boardSize: number): string {
  const row = Math.floor(index / boardSize);
  const col = index % boardSize;
  const colLetter = COL_LABELS[col] ?? String(col + 1);
  return `${colLetter}${row + 1}`;
}

export function BattleshipGame({
  session,
  players,
  currentUserId,
  onAction,
}: GameComponentProps) {
  const boardSize =
    typeof session.state.boardSize === 'number' ? session.state.boardSize : 6;
  const totalCells = boardSize * boardSize;

  const myShipsRaw = session.state.myShips as number[] | undefined;
  const myShips = new Set<number>(Array.isArray(myShipsRaw) ? myShipsRaw : []);

  const enemyShots =
    (session.state.enemyShots as Record<string, string> | undefined) ?? {};
  const incomingShots =
    (session.state.incomingShots as Record<string, string> | undefined) ?? {};
  const remainingShipCells =
    (session.state.remainingShipCells as Record<string, number> | undefined) ?? {};
  const lastShot =
    (session.state.lastShot as LastShot | null | undefined) ?? null;
  const allShips =
    (session.state.allShips as Record<string, number[]> | null | undefined) ?? null;

  const myPlayer = players.find((p) => p.userId === currentUserId);
  const opponent = players.find((p) => p.userId !== currentUserId);
  const turnPlayer = players.find((p) => p.userId === session.turnUserId);

  const isActive = session.phase === 'ACTIVE';
  const isMyTurn = isActive && session.turnUserId === currentUserId;

  const myRemaining = remainingShipCells[String(currentUserId)] ?? myShips.size;
  const opponentRemaining = opponent
    ? (remainingShipCells[String(opponent.userId)] ?? 7)
    : 0;

  const revealedOpponentShips = new Set<number>(
    session.phase === 'FINISHED' && opponent && allShips
      ? (allShips[String(opponent.userId)] ?? [])
      : []
  );

  const lastShooter = lastShot
    ? players.find((p) => p.userId === lastShot.shooterId)
    : null;

  const handleFire = (index: number) => {
    if (!isMyTurn) return;
    if (enemyShots[String(index)]) return;
    onAction('FIRE', { index });
  };

  return (
    <div className="space-y-5 text-[#2D2A4F]">
      {/* Sıra Göstergesi ve Son Atış Bilgisi */}
      <div className="flex flex-wrap items-center justify-between gap-2.5 text-xs">
        <div className="flex flex-wrap items-center gap-2">
          {isActive ? (
            <span
              className={`inline-flex items-center gap-1.5 px-3.5 py-1.5 rounded-xl font-bold shadow-xs ${
                isMyTurn
                  ? 'bg-[#A7F3D0] text-[#2D2A4F]'
                  : 'bg-[#FFD97A]/80 text-[#2D2A4F]'
              }`}
            >
              <Crosshair className="w-3.5 h-3.5" />
              {isMyTurn
                ? 'Ateş sırası sende! Rakip denizinden bir kare seç.'
                : `Sıra: ${turnPlayer?.username ?? 'Rakip'}`}
            </span>
          ) : (
            <span className="inline-flex items-center gap-1.5 px-3.5 py-1.5 rounded-xl bg-[#F4EEFF] font-bold">
              <Anchor className="w-3.5 h-3.5 text-[#9B7BFF]" />
              Deniz savaşı sona erdi! Tüm filolar açığa çıktı.
            </span>
          )}
        </div>

        {lastShot && (
          <span
            className={`inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl font-semibold ${
              lastShot.hit
                ? 'bg-[#FFB8C8]/70 text-[#2D2A4F]'
                : 'bg-[#F4EEFF] text-[#2D2A4F]/80'
            }`}
          >
            <Flame className="w-3.5 h-3.5 text-[#9B7BFF]" />
            Son atış: {lastShooter?.username ?? 'Oyuncu'} →{' '}
            <span className="font-bold">{formatCoord(lastShot.index, boardSize)}</span>{' '}
            {lastShot.hit ? '💥 İsabet!' : '🌊 Iska'}
          </span>
        )}
      </div>

      {/* İki Deniz Tahtası: Rakip Denizi ve Kendi Filon */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-5 select-none">
        {/* Rakip Denizi (Saldırı Tahtası) */}
        <div className="rounded-3xl p-4 sm:p-5 bg-gradient-to-b from-[#49429B] via-[#3B3582] to-[#2D2A4F] border-2 border-[#9B7BFF]/45 shadow-lg space-y-3.5 text-white">
          <div className="flex items-center justify-between gap-2">
            <div className="flex items-center gap-2 min-w-0">
              <div className="w-8 h-8 rounded-xl bg-[#FFB8C8]/25 border border-[#FFB8C8]/50 flex items-center justify-center shrink-0">
                <Crosshair className="w-4 h-4 text-[#FFB8C8]" />
              </div>
              <div className="min-w-0">
                <h3 className="text-sm font-bold truncate">Rakip Denizi</h3>
                <p className="text-[11px] text-white/75 truncate">
                  {opponent?.username ?? 'Rakip Filosu'}
                </p>
              </div>
            </div>
            <span className="px-2.5 py-1 rounded-xl bg-white/15 text-[11px] font-bold text-[#FFD97A] shrink-0">
              Kalan: {opponentRemaining}/7 ⛵
            </span>
          </div>

          {/* Sütun Harfleri */}
          <div className="grid grid-cols-[20px_1fr] gap-1.5 items-center">
            <div />
            <div className="grid grid-cols-6 gap-1.5 text-center text-[10px] font-bold text-white/70">
              {COL_LABELS.slice(0, boardSize).map((label) => (
                <span key={label}>{label}</span>
              ))}
            </div>

            {/* Satır Numaraları + 6x6 Izgara */}
            <div className="grid grid-rows-6 gap-1.5 text-[10px] font-bold text-white/70 text-center">
              {Array.from({ length: boardSize }, (_, row) => (
                <span key={row} className="flex items-center justify-center">
                  {row + 1}
                </span>
              ))}
            </div>

            <div className="grid grid-cols-6 gap-1.5">
              {Array.from({ length: totalCells }, (_, idx) => {
                const shot = enemyShots[String(idx)];
                const isHit = shot === 'HIT';
                const isMiss = shot === 'MISS';
                const isRevealedShip = !isHit && revealedOpponentShips.has(idx);
                const canFire = isMyTurn && !shot;
                const isLastTarget =
                  lastShot !== null &&
                  lastShot.shooterId === currentUserId &&
                  lastShot.index === idx;

                let cellStyle =
                  'bg-white/12 border-white/20 text-white/80';
                if (isHit) {
                  cellStyle =
                    'bg-[#FFB8C8] border-[#FF7AA2] text-[#2D2A4F] shadow-sm';
                } else if (isMiss) {
                  cellStyle =
                    'bg-[#9B7BFF]/25 border-white/15 text-white/75';
                } else if (isRevealedShip) {
                  cellStyle =
                    'bg-[#FFD97A]/90 border-[#F4B942] text-[#2D2A4F]';
                } else if (canFire) {
                  cellStyle =
                    'bg-[#F4EEFF]/18 border-[#A7F3D0]/35 hover:bg-[#FFD97A]/85 hover:border-[#FFD97A] hover:scale-[1.04] cursor-pointer';
                }

                return (
                  <button
                    key={idx}
                    type="button"
                    disabled={!canFire}
                    onClick={() => handleFire(idx)}
                    aria-label={`Rakip denizi ${formatCoord(idx, boardSize)}`}
                    className={`aspect-square rounded-xl border-2 flex items-center justify-center text-base sm:text-lg transition-all duration-150 ${cellStyle} ${
                      !canFire ? 'cursor-default' : ''
                    } ${isLastTarget ? 'ring-2 ring-[#FFD97A] ring-offset-2 ring-offset-[#3B3582]' : ''}`}
                  >
                    {isHit ? '💥' : isMiss ? '🌊' : isRevealedShip ? '⛵' : ''}
                  </button>
                );
              })}
            </div>
          </div>

          <p className="text-[11px] text-white/70 text-center">
            İsabetli atış +25 puan ve ekstra ateş sırası kazandırır!
          </p>
        </div>

        {/* Kendi Filon (Savunma Tahtası) */}
        <div className="rounded-3xl p-4 sm:p-5 bg-[#F4EEFF] border-2 border-[#9B7BFF]/30 shadow-sm space-y-3.5">
          <div className="flex items-center justify-between gap-2">
            <div className="flex items-center gap-2 min-w-0">
              <div className="w-8 h-8 rounded-xl bg-[#A7F3D0] border border-[#34D399]/50 flex items-center justify-center shrink-0">
                <Shield className="w-4 h-4 text-[#2D2A4F]" />
              </div>
              <div className="min-w-0">
                <h3 className="text-sm font-bold truncate">Kendi Filon</h3>
                <p className="text-[11px] text-[#2D2A4F]/65 truncate">
                  {myPlayer?.username ?? 'Senin Filon'}
                </p>
              </div>
            </div>
            <span className="px-2.5 py-1 rounded-xl bg-white text-[11px] font-bold text-[#2D2A4F] border border-[#9B7BFF]/20 shrink-0">
              Kalan: {myRemaining}/7 ⛵
            </span>
          </div>

          {/* Sütun Harfleri */}
          <div className="grid grid-cols-[20px_1fr] gap-1.5 items-center">
            <div />
            <div className="grid grid-cols-6 gap-1.5 text-center text-[10px] font-bold text-[#2D2A4F]/60">
              {COL_LABELS.slice(0, boardSize).map((label) => (
                <span key={label}>{label}</span>
              ))}
            </div>

            {/* Satır Numaraları + 6x6 Izgara */}
            <div className="grid grid-rows-6 gap-1.5 text-[10px] font-bold text-[#2D2A4F]/60 text-center">
              {Array.from({ length: boardSize }, (_, row) => (
                <span key={row} className="flex items-center justify-center">
                  {row + 1}
                </span>
              ))}
            </div>

            <div className="grid grid-cols-6 gap-1.5">
              {Array.from({ length: totalCells }, (_, idx) => {
                const hasShip = myShips.has(idx);
                const incoming = incomingShots[String(idx)];
                const isHit = incoming === 'HIT';
                const isMiss = incoming === 'MISS';
                const isLastIncoming =
                  lastShot !== null &&
                  lastShot.shooterId !== currentUserId &&
                  lastShot.index === idx;

                let cellStyle = 'bg-white/90 border-[#9B7BFF]/15';
                if (isHit) {
                  cellStyle = 'bg-[#FFB8C8] border-[#E65584] shadow-xs';
                } else if (hasShip) {
                  cellStyle = 'bg-[#A7F3D0] border-[#34D399]/70 shadow-xs';
                } else if (isMiss) {
                  cellStyle = 'bg-[#E5DBFF]/60 border-[#9B7BFF]/25';
                }

                return (
                  <div
                    key={idx}
                    aria-label={`Kendi filon ${formatCoord(idx, boardSize)}`}
                    className={`aspect-square rounded-xl border-2 flex items-center justify-center text-base sm:text-lg transition-all ${cellStyle} ${
                      isLastIncoming ? 'ring-2 ring-[#9B7BFF] ring-offset-2 ring-offset-[#F4EEFF]' : ''
                    }`}
                  >
                    {isHit ? '💥' : isMiss ? '🌊' : hasShip ? '⛵' : ''}
                  </div>
                );
              })}
            </div>
          </div>

          <p className="text-[11px] text-[#2D2A4F]/65 text-center">
            Filonda 3 gemi bulunur (3, 2 ve 2 kare). İlk tüm rakip gemilerini batıran kazanır!
          </p>
        </div>
      </div>

      {/* Gösterge Açıklaması */}
      <div className="flex flex-wrap items-center justify-center gap-3 text-[11px] text-[#2D2A4F]/75">
        <span className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-lg bg-[#A7F3D0]/50 font-medium">
          ⛵ Gemi
        </span>
        <span className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-lg bg-[#FFB8C8]/50 font-medium">
          💥 İsabet (+25 puan)
        </span>
        <span className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-lg bg-[#F4EEFF] font-medium">
          🌊 Iska
        </span>
      </div>
    </div>
  );
}
