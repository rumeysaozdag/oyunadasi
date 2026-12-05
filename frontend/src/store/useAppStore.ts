import { create } from 'zustand';
import type {
  AvatarOption,
  GameSessionView,
  GameType,
  HealthResponse,
  LobbyMessage,
  RoomDto,
  RoomEvent,
  UserProfile,
  WsConnectionStatus,
} from '../types/game';
import {
  createGameRoom,
  FALLBACK_AVATARS,
  FALLBACK_GAMES,
  fetchAvatars,
  fetchGameRoom,
  fetchGames,
  fetchGameSession,
  fetchHealth,
  fetchMyProfile,
  guestLoginAccount,
  joinGameRoom,
  leaveGameRoom,
  loginAccount,
  registerAccount,
  rematchGameRoom,
  setGameRoomReady,
  startGameRoom,
  submitGameAction,
  updateMyProfile,
} from '../services/api';
import { roomSocket } from '../services/roomSocket';

const TOKEN_KEY = 'oyunadasi_token';

function readStoredToken(): string | null {
  try {
    return localStorage.getItem(TOKEN_KEY);
  } catch {
    return null;
  }
}

function saveStoredToken(token: string | null) {
  try {
    if (token) {
      localStorage.setItem(TOKEN_KEY, token);
    } else {
      localStorage.removeItem(TOKEN_KEY);
    }
  } catch {
    // Storage devre dışıysa sessizce yoksay
  }
}

interface AppState {
  games: GameType[];
  gamesFromApi: boolean;
  avatars: AvatarOption[];
  health: HealthResponse | null;
  loading: boolean;
  token: string | null;
  user: UserProfile | null;
  currentRoom: RoomDto | null;
  gameSession: GameSessionView | null;
  wsStatus: WsConnectionStatus;
  lobbyMessages: LobbyMessage[];
  errorMessage: string | null;
  clearError: () => void;
  bootstrap: () => Promise<void>;
  register: (payload: {
    email: string;
    username: string;
    password: string;
    avatarId: string;
  }) => Promise<boolean>;
  login: (payload: { email: string; password: string }) => Promise<boolean>;
  loginAsGuest: (payload: { username: string; avatarId: string }) => Promise<boolean>;
  logout: () => void;
  updateProfile: (payload: { username: string; avatarId: string }) => Promise<boolean>;
  createRoom: (gameCode: string) => Promise<RoomDto | null>;
  joinRoom: (code: string) => Promise<RoomDto | null>;
  refreshRoom: (code: string) => Promise<void>;
  toggleReady: (ready: boolean) => Promise<void>;
  leaveRoom: () => Promise<void>;
  startRoom: () => Promise<void>;
  loadGameSession: (roomCode: string) => Promise<void>;
  sendGameAction: (actionType: string, payload?: Record<string, unknown>) => Promise<void>;
  sendGameActionLive: (actionType: string, payload?: Record<string, unknown>) => void;
  rematchGame: () => Promise<void>;
  connectRoomSocket: (roomCode: string) => void;
  disconnectRoomSocket: () => void;
  sendLobbyChat: (text: string) => void;
  handleRoomEvent: (event: RoomEvent) => void;
}

export const useAppStore = create<AppState>((set, get) => ({
  games: FALLBACK_GAMES,
  gamesFromApi: false,
  avatars: FALLBACK_AVATARS,
  health: null,
  loading: false,
  token: readStoredToken(),
  user: null,
  currentRoom: null,
  gameSession: null,
  wsStatus: 'disconnected',
  lobbyMessages: [],
  errorMessage: null,

  clearError: () => set({ errorMessage: null }),

  bootstrap: async () => {
    set({ loading: true });
    const storedToken = readStoredToken();
    const [health, gamesResult, avatars] = await Promise.all([
      fetchHealth(),
      fetchGames(),
      fetchAvatars(),
    ]);

    let user: UserProfile | null = null;
    let validToken: string | null = storedToken;
    if (storedToken) {
      try {
        user = await fetchMyProfile(storedToken);
      } catch {
        validToken = null;
        saveStoredToken(null);
      }
    }

    set({
      health,
      games: gamesResult.games,
      gamesFromApi: gamesResult.fromApi,
      avatars,
      token: validToken,
      user,
      loading: false,
    });
  },

  register: async (payload) => {
    set({ errorMessage: null });
    try {
      const res = await registerAccount(payload);
      saveStoredToken(res.token);
      set({ token: res.token, user: res.user });
      return true;
    } catch (err) {
      set({ errorMessage: err instanceof Error ? err.message : 'Kayıt başarısız.' });
      return false;
    }
  },

  login: async (payload) => {
    set({ errorMessage: null });
    try {
      const res = await loginAccount(payload);
      saveStoredToken(res.token);
      set({ token: res.token, user: res.user });
      return true;
    } catch (err) {
      set({ errorMessage: err instanceof Error ? err.message : 'Giriş başarısız.' });
      return false;
    }
  },

  loginAsGuest: async (payload) => {
    set({ errorMessage: null });
    try {
      const res = await guestLoginAccount(payload);
      saveStoredToken(res.token);
      set({ token: res.token, user: res.user });
      return true;
    } catch (err) {
      set({ errorMessage: err instanceof Error ? err.message : 'Misafir girişi başarısız.' });
      return false;
    }
  },

  logout: () => {
    roomSocket.disconnect();
    saveStoredToken(null);
    set({
      token: null,
      user: null,
      currentRoom: null,
      gameSession: null,
      wsStatus: 'disconnected',
      lobbyMessages: [],
      errorMessage: null,
    });
  },

  updateProfile: async (payload) => {
    const token = get().token;
    if (!token) return false;
    set({ errorMessage: null });
    try {
      const updated = await updateMyProfile(token, payload);
      set({ user: updated });
      return true;
    } catch (err) {
      set({ errorMessage: err instanceof Error ? err.message : 'Profil güncellenemedi.' });
      return false;
    }
  },

  createRoom: async (gameCode) => {
    const token = get().token;
    if (!token) return null;
    set({ errorMessage: null });
    try {
      const room = await createGameRoom(token, gameCode);
      set({ currentRoom: room, gameSession: null, lobbyMessages: [] });
      return room;
    } catch (err) {
      set({ errorMessage: err instanceof Error ? err.message : 'Oda oluşturulamadı.' });
      return null;
    }
  },

  joinRoom: async (code) => {
    const token = get().token;
    if (!token) return null;
    set({ errorMessage: null });
    try {
      const room = await joinGameRoom(token, code.trim().toUpperCase());
      set({ currentRoom: room, gameSession: null, lobbyMessages: [] });
      if (room.status === 'IN_GAME' || room.status === 'FINISHED') {
        void get().loadGameSession(room.roomCode);
      }
      return room;
    } catch (err) {
      set({ errorMessage: err instanceof Error ? err.message : 'Odaya katılınamadı.' });
      return null;
    }
  },

  refreshRoom: async (code) => {
    const token = get().token;
    if (!token) return;
    try {
      const room = await fetchGameRoom(token, code);
      set({ currentRoom: room });
      if (room.status === 'IN_GAME' || room.status === 'FINISHED') {
        await get().loadGameSession(room.roomCode);
      }
    } catch {
      roomSocket.disconnect();
      set({ currentRoom: null, gameSession: null, wsStatus: 'disconnected' });
    }
  },

  toggleReady: async (ready) => {
    const { token, currentRoom } = get();
    if (!token || !currentRoom) return;
    set({ errorMessage: null });
    try {
      const room = await setGameRoomReady(token, currentRoom.roomCode, ready);
      set({ currentRoom: room });
    } catch (err) {
      set({ errorMessage: err instanceof Error ? err.message : 'Hazır durumu güncellenemedi.' });
    }
  },

  leaveRoom: async () => {
    const { token, currentRoom } = get();
    if (!token || !currentRoom) return;
    set({ errorMessage: null });
    try {
      await leaveGameRoom(token, currentRoom.roomCode);
      roomSocket.disconnect();
      set({
        currentRoom: null,
        gameSession: null,
        wsStatus: 'disconnected',
        lobbyMessages: [],
      });
    } catch (err) {
      set({ errorMessage: err instanceof Error ? err.message : 'Odadan çıkılamadı.' });
    }
  },

  startRoom: async () => {
    const { token, currentRoom } = get();
    if (!token || !currentRoom) return;
    set({ errorMessage: null });
    try {
      const room = await startGameRoom(token, currentRoom.roomCode);
      set({ currentRoom: room });
      await get().loadGameSession(room.roomCode);
    } catch (err) {
      set({ errorMessage: err instanceof Error ? err.message : 'Oyun başlatılamadı.' });
    }
  },

  loadGameSession: async (roomCode) => {
    const token = get().token;
    if (!token) return;
    try {
      const view = await fetchGameSession(token, roomCode);
      set({ gameSession: view });
    } catch {
      // Oturum henüz başlamamış olabilir
    }
  },

  sendGameAction: async (actionType, payload = {}) => {
    const { token, currentRoom } = get();
    if (!token || !currentRoom) return;
    set({ errorMessage: null });
    try {
      const view = await submitGameAction(token, currentRoom.roomCode, actionType, payload);
      set({ gameSession: view });
    } catch (err) {
      set({ errorMessage: err instanceof Error ? err.message : 'Hamle gerçekleştirilemedi.' });
    }
  },

  sendGameActionLive: (actionType, payload = {}) => {
    roomSocket.sendGameAction(actionType, payload);
  },

  rematchGame: async () => {
    const { token, currentRoom } = get();
    if (!token || !currentRoom) return;
    set({ errorMessage: null });
    try {
      const room = await rematchGameRoom(token, currentRoom.roomCode);
      set({ currentRoom: room });
      await get().loadGameSession(room.roomCode);
    } catch (err) {
      set({ errorMessage: err instanceof Error ? err.message : 'Rövanş başlatılamadı.' });
    }
  },

  connectRoomSocket: (roomCode) => {
    const token = get().token;
    if (!token) return;
    roomSocket.connect({
      token,
      roomCode,
      onStatusChange: (wsStatus) => set({ wsStatus }),
      onEvent: (event) => get().handleRoomEvent(event),
      onPrivateGameView: (view) => set({ gameSession: view }),
    });
  },

  disconnectRoomSocket: () => {
    roomSocket.disconnect();
    set({ wsStatus: 'disconnected' });
  },

  sendLobbyChat: (text) => {
    roomSocket.sendChat(text);
  },

  handleRoomEvent: (event) => {
    const isGameStateEvent =
      event.type === 'GAME_STATE_UPDATED' || event.type === 'GAME_FINISHED';
    const isStartOrRematch =
      event.type === 'GAME_STARTED' || event.type === 'GAME_REMATCH';

    set((state) => {
      const nextRoom = event.room ?? state.currentRoom;
      const incomingView = isGameStateEvent
        ? (event.payload as unknown as GameSessionView | null)
        : null;

      // Çizen oyuncunun özel kelimesini veya kendi şıkkını genel yayında kaybetme
      let nextGameSession = state.gameSession;
      if (incomingView) {
        const mergedState = { ...incomingView.state };
        if (
          state.gameSession?.round === incomingView.round &&
          state.gameSession?.state?.secretWord &&
          !mergedState.secretWord
        ) {
          mergedState.secretWord = state.gameSession.state.secretWord;
        }
        if (
          state.gameSession?.round === incomingView.round &&
          state.gameSession?.state?.myAnswer !== undefined &&
          mergedState.myAnswer === undefined
        ) {
          mergedState.myAnswer = state.gameSession.state.myAnswer;
        }
        nextGameSession = { ...incomingView, state: mergedState };
      }

      if (event.type === 'GAME_FINISHED' && nextRoom) {
        nextRoom.status = 'FINISHED';
      }

      if (!event.message) {
        return {
          currentRoom: nextRoom,
          gameSession: nextGameSession,
        };
      }

      const isChat = event.type === 'LOBBY_CHAT';
      const entry: LobbyMessage = {
        id: `${event.timestamp}-${Math.random().toString(36).slice(2, 7)}`,
        type: isChat ? 'CHAT' : 'SYSTEM',
        username: event.actorUsername,
        avatarId: typeof event.payload?.avatarId === 'string' ? event.payload.avatarId : undefined,
        text: isChat && typeof event.payload?.text === 'string' ? event.payload.text : event.message,
        timestamp: event.timestamp,
      };
      return {
        currentRoom: nextRoom,
        gameSession: nextGameSession,
        lobbyMessages: [...state.lobbyMessages, entry].slice(-30),
      };
    });

    if (isStartOrRematch) {
      void get().loadGameSession(event.roomCode);
    }
    if (event.type === 'GAME_FINISHED') {
      const token = get().token;
      if (token) {
        void fetchMyProfile(token)
          .then((user) => set({ user }))
          .catch(() => {});
      }
    }
  },
}));
