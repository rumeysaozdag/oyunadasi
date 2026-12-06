export interface GameType {
  id: number;
  code: string;
  name: string;
  description: string;
  category: string;
  minPlayers: number;
  maxPlayers: number;
  themeColor: string;
}

export interface HealthResponse {
  service: string;
  status: string;
  database: string;
  redis: string;
  timestamp: string;
}

export interface AvatarOption {
  id: string;
  label: string;
  emoji: string;
  bgColor: string;
}

export interface UserProfile {
  id: number;
  email: string | null;
  username: string;
  avatarId: string;
  guest: boolean;
  totalScore: number;
  gamesPlayed: number;
  gamesWon: number;
}

export interface AuthResponse {
  token: string;
  user: UserProfile;
}

export interface RoomPlayer {
  userId: number;
  username: string;
  avatarId: string;
  guest: boolean;
  ready: boolean;
  connected: boolean;
  host: boolean;
}

export interface RoomDto {
  roomCode: string;
  gameCode: string;
  gameName: string;
  category: string;
  minPlayers: number;
  maxPlayers: number;
  hostUserId: number;
  status: 'WAITING' | 'IN_GAME' | 'FINISHED' | string;
  matchId: number | null;
  invitePath: string;
  players: RoomPlayer[];
  createdAt: string;
}

export interface LeaveRoomResponse {
  roomCode: string;
  closed: boolean;
  room: RoomDto | null;
}

export type WsConnectionStatus =
  | 'disconnected'
  | 'connecting'
  | 'connected'
  | 'reconnecting';

export interface RoomEvent {
  type:
    | 'PLAYER_JOINED'
    | 'PLAYER_READY_CHANGED'
    | 'PLAYER_LEFT'
    | 'PLAYER_DISCONNECTED'
    | 'PLAYER_RECONNECTED'
    | 'GAME_STARTED'
    | 'GAME_REMATCH'
    | 'GAME_STATE_UPDATED'
    | 'GAME_FINISHED'
    | 'LOBBY_CHAT'
    | string;
  roomCode: string;
  actorUserId: number | null;
  actorUsername: string | null;
  message: string;
  room: RoomDto | null;
  payload: Record<string, unknown> | null;
  timestamp: string;
}

export interface GameSessionView {
  roomCode: string;
  gameCode:
    | 'XOX_ARENA'
    | 'QUIZ_ARENA'
    | 'DRAW_AND_GUESS'
    | 'MEMORY_DUEL'
    | 'CONNECT_FOUR'
    | 'LUDO'
    | 'CARD_WAR'
    | 'SNAKES_LADDERS'
    | 'DESCRIBE_IT'
    | 'REFLEX_DUEL'
    | 'WORD_CHAIN'
    | 'TRUTH_OR_DARE'
    | 'GUESS_SONG'
    | 'SECRET_TRAITOR'
    | 'BATTLESHIP'
    | 'WORDLE_DUEL'
    | 'EMOJI_GUESS'
    | 'RPS_BLITZ'
    | 'HOT_POTATO'
    | string;
  matchId: number | null;
  phase: 'ACTIVE' | 'ROUND_END' | 'FINISHED' | string;
  round: number;
  maxRounds: number;
  turnUserId: number | null;
  winnerUserId: number | null;
  draw: boolean;
  roundStartedAtEpochMs: number;
  roundDurationSeconds: number;
  playerOrder: number[];
  scores: Record<string, number>;
  state: Record<string, unknown>;
}

export interface DrawStroke {
  x0: number;
  y0: number;
  x1: number;
  y1: number;
  color: string;
  width: number;
}

export interface LobbyMessage {
  id: string;
  type: 'SYSTEM' | 'CHAT';
  username: string | null;
  avatarId?: string;
  text: string;
  timestamp: string;
}

export interface LeaderboardEntry {
  rank: number;
  userId: number;
  username: string;
  avatarId: string;
  totalScore: number;
  gamesPlayed: number;
  gamesWon: number;
  winRate: number;
}

export interface AchievementItem {
  code: string;
  name: string;
  description: string;
  icon: string;
  pointsReward: number;
  unlocked: boolean;
  unlockedAt: string | null;
}

export interface MatchHistoryItem {
  matchId: number;
  roomCode: string;
  gameCode: string;
  gameName: string;
  score: number;
  placement: number | null;
  winner: boolean;
  playedAt: string;
}

export interface FriendItem {
  friendshipId: number;
  userId: number;
  username: string;
  avatarId: string;
  totalScore: number;
  gamesWon: number;
}

export interface FriendRequestItem {
  friendshipId: number;
  userId: number;
  username: string;
  avatarId: string;
  createdAt: string;
}

export interface SocialOverview {
  friends: FriendItem[];
  incomingRequests: FriendRequestItem[];
  outgoingRequests: FriendRequestItem[];
}

export interface RoomInviteResponse {
  roomCode: string;
  invitePath: string;
  invitedUserId: number;
  invitedUsername: string;
}

export interface RoomInviteNotification {
  type: 'ROOM_INVITE' | string;
  roomCode: string;
  gameName: string;
  invitePath: string;
  fromUserId: number;
  fromUsername: string;
  timestamp: string;
}
