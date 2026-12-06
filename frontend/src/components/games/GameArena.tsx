import { LogOut, RotateCcw, Trophy } from 'lucide-react';
import type { GameSessionView, RoomDto } from '../../types/game';
import { AvatarBadge } from '../AvatarBadge';
import { BattleshipGame } from './BattleshipGame';
import { CardWarGame } from './CardWarGame';
import { ConnectFourGame } from './ConnectFourGame';
import { DescribeItGame } from './DescribeItGame';
import { DrawAndGuessGame } from './DrawAndGuessGame';
import { EmojiGuessGame } from './EmojiGuessGame';
import { GuessSongGame } from './GuessSongGame';
import { HotPotatoGame } from './HotPotatoGame';
import { LudoGame } from './LudoGame';
import { MemoryDuelGame } from './MemoryDuelGame';
import { QuizArenaGame } from './QuizArenaGame';
import { ReflexDuelGame } from './ReflexDuelGame';
import { RpsBlitzGame } from './RpsBlitzGame';
import { SecretTraitorGame } from './SecretTraitorGame';
import { SnakesAndLaddersGame } from './SnakesAndLaddersGame';
import { TruthOrDareGame } from './TruthOrDareGame';
import { WordChainGame } from './WordChainGame';
import { WordleDuelGame } from './WordleDuelGame';
import { XoxArenaGame } from './XoxArenaGame';

interface GameArenaProps {
  room: RoomDto;
  session: GameSessionView;
  currentUserId: number;
  onAction: (actionType: string, payload?: Record<string, unknown>) => void;
  onLiveAction: (actionType: string, payload?: Record<string, unknown>) => void;
  onRematch: () => void;
  onLeave: () => void;
}

export function GameArena({
  room,
  session,
  currentUserId,
  onAction,
  onLiveAction,
  onRematch,
  onLeave,
}: GameArenaProps) {
  const isHost = room.hostUserId === currentUserId;
  const winnerPlayer = room.players.find((p) => p.userId === session.winnerUserId);

  return (
    <div className="space-y-5">
      {/* Skor Tablosu ve Tur Bilgisi */}
      <div className="island-card p-5 space-y-4">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <div>
            <h2 className="text-lg font-bold">{room.gameName}</h2>
            <p className="text-xs text-[#2D2A4F]/70">
              Tur {session.round} / {session.maxRounds}
            </p>
          </div>
          <span
            className={`px-3 py-1 rounded-full text-xs font-bold ${
              session.phase === 'FINISHED'
                ? 'bg-[#FFD97A] text-[#2D2A4F]'
                : 'bg-[#A7F3D0] text-[#2D2A4F]'
            }`}
          >
            {session.phase === 'FINISHED' ? 'Maç Tamamlandı' : 'Canlı Oyun'}
          </span>
        </div>

        <div className="grid grid-cols-2 sm:grid-cols-4 gap-2.5">
          {room.players.map((player) => {
            const score = session.scores[String(player.userId)] ?? 0;
            const isTurn = session.turnUserId === player.userId;
            return (
              <div
                key={player.userId}
                className={`flex items-center justify-between gap-2 p-3 rounded-2xl border transition ${
                  isTurn
                    ? 'bg-[#F4EEFF] border-[#9B7BFF] shadow-xs'
                    : 'bg-white/80 border-[#9B7BFF]/15'
                }`}
              >
                <div className="flex items-center gap-2 min-w-0">
                  <AvatarBadge avatarId={player.avatarId} size="sm" />
                  <span className="text-xs font-semibold truncate">{player.username}</span>
                </div>
                <span className="text-sm font-bold text-[#9B7BFF] shrink-0">{score}</span>
              </div>
            );
          })}
        </div>
      </div>

      {/* Oyun Bitiş Kutlaması */}
      {session.phase === 'FINISHED' && (
        <div className="island-card p-6 bg-gradient-to-r from-[#FFF7DF] via-[#F4EEFF] to-[#E6FFF4] flex flex-col sm:flex-row items-center justify-between gap-4">
          <div className="flex items-center gap-3">
            <div className="w-12 h-12 rounded-2xl bg-[#FFD97A] flex items-center justify-center shrink-0">
              <Trophy className="w-6 h-6 text-[#2D2A4F]" />
            </div>
            <div>
              <h3 className="text-lg font-bold">
                {session.draw
                  ? 'Berabere Bitti!'
                  : `Kazanan: ${winnerPlayer?.username ?? 'Şampiyon'}!`}
              </h3>
              <p className="text-xs text-[#2D2A4F]/75">
                Skorlar profil istatistiklerine işlendi.
              </p>
            </div>
          </div>

          <div className="flex flex-wrap items-center gap-2.5">
            {isHost && (
              <button
                type="button"
                onClick={onRematch}
                className="inline-flex items-center gap-1.5 px-4 py-2.5 rounded-xl bg-[#9B7BFF] text-white text-xs font-semibold hover:brightness-105 transition"
              >
                <RotateCcw className="w-4 h-4" />
                Tekrar Oyna
              </button>
            )}
            <button
              type="button"
              onClick={onLeave}
              className="inline-flex items-center gap-1.5 px-4 py-2.5 rounded-xl bg-[#FFB8C8]/70 text-[#2D2A4F] text-xs font-semibold hover:bg-[#FFB8C8] transition"
            >
              <LogOut className="w-4 h-4" />
              Odadan Ayrıl
            </button>
          </div>
        </div>
      )}

      {/* Aktif Oyun Motoru Arayüzü */}
      <div className="island-card p-6">
        {session.gameCode === 'XOX_ARENA' && (
          <XoxArenaGame
            session={session}
            players={room.players}
            currentUserId={currentUserId}
            onAction={onAction}
          />
        )}
        {session.gameCode === 'QUIZ_ARENA' && (
          <QuizArenaGame
            session={session}
            players={room.players}
            currentUserId={currentUserId}
            hostUserId={room.hostUserId}
            onAction={onAction}
          />
        )}
        {session.gameCode === 'DRAW_AND_GUESS' && (
          <DrawAndGuessGame
            session={session}
            players={room.players}
            currentUserId={currentUserId}
            onAction={onAction}
            onLiveAction={onLiveAction}
          />
        )}
        {session.gameCode === 'MEMORY_DUEL' && (
          <MemoryDuelGame
            session={session}
            players={room.players}
            currentUserId={currentUserId}
            onAction={onAction}
          />
        )}
        {session.gameCode === 'CONNECT_FOUR' && (
          <ConnectFourGame
            session={session}
            players={room.players}
            currentUserId={currentUserId}
            onAction={onAction}
          />
        )}
        {session.gameCode === 'LUDO' && (
          <LudoGame
            session={session}
            players={room.players}
            currentUserId={currentUserId}
            hostUserId={room.hostUserId}
            onAction={onAction}
          />
        )}
        {session.gameCode === 'CARD_WAR' && (
          <CardWarGame
            session={session}
            players={room.players}
            currentUserId={currentUserId}
            hostUserId={room.hostUserId}
            onAction={onAction}
          />
        )}
        {session.gameCode === 'SNAKES_LADDERS' && (
          <SnakesAndLaddersGame
            session={session}
            players={room.players}
            currentUserId={currentUserId}
            hostUserId={room.hostUserId}
            onAction={onAction}
          />
        )}
        {session.gameCode === 'DESCRIBE_IT' && (
          <DescribeItGame
            session={session}
            players={room.players}
            currentUserId={currentUserId}
            hostUserId={room.hostUserId}
            onAction={onAction}
          />
        )}
        {session.gameCode === 'WORD_CHAIN' && (
          <WordChainGame
            session={session}
            players={room.players}
            currentUserId={currentUserId}
            hostUserId={room.hostUserId}
            onAction={onAction}
          />
        )}
        {session.gameCode === 'TRUTH_OR_DARE' && (
          <TruthOrDareGame
            session={session}
            players={room.players}
            currentUserId={currentUserId}
            hostUserId={room.hostUserId}
            onAction={onAction}
          />
        )}
        {session.gameCode === 'REFLEX_DUEL' && (
          <ReflexDuelGame
            session={session}
            players={room.players}
            currentUserId={currentUserId}
            hostUserId={room.hostUserId}
            onAction={onAction}
          />
        )}
        {session.gameCode === 'GUESS_SONG' && (
          <GuessSongGame
            session={session}
            players={room.players}
            currentUserId={currentUserId}
            hostUserId={room.hostUserId}
            onAction={onAction}
          />
        )}
        {session.gameCode === 'SECRET_TRAITOR' && (
          <SecretTraitorGame
            session={session}
            players={room.players}
            currentUserId={currentUserId}
            hostUserId={room.hostUserId}
            onAction={onAction}
          />
        )}
        {session.gameCode === 'BATTLESHIP' && (
          <BattleshipGame
            session={session}
            players={room.players}
            currentUserId={currentUserId}
            hostUserId={room.hostUserId}
            onAction={onAction}
          />
        )}
        {session.gameCode === 'WORDLE_DUEL' && (
          <WordleDuelGame
            session={session}
            players={room.players}
            currentUserId={currentUserId}
            hostUserId={room.hostUserId}
            onAction={onAction}
          />
        )}
        {session.gameCode === 'EMOJI_GUESS' && (
          <EmojiGuessGame
            session={session}
            players={room.players}
            currentUserId={currentUserId}
            hostUserId={room.hostUserId}
            onAction={onAction}
          />
        )}
        {session.gameCode === 'RPS_BLITZ' && (
          <RpsBlitzGame
            session={session}
            players={room.players}
            currentUserId={currentUserId}
            hostUserId={room.hostUserId}
            onAction={onAction}
          />
        )}
        {session.gameCode === 'HOT_POTATO' && (
          <HotPotatoGame
            session={session}
            players={room.players}
            currentUserId={currentUserId}
            hostUserId={room.hostUserId}
            onAction={onAction}
          />
        )}
      </div>
    </div>
  );
}
