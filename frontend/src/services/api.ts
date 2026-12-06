import type {
  AchievementItem,
  AuthResponse,
  AvatarOption,
  FriendRequestItem,
  GameSessionView,
  GameType,
  HealthResponse,
  LeaderboardEntry,
  LeaveRoomResponse,
  MatchHistoryItem,
  RoomDto,
  RoomInviteResponse,
  SocialOverview,
  UserProfile,
} from '../types/game';

const API_BASE = import.meta.env.VITE_API_BASE_URL ?? '/api';

export const FALLBACK_AVATARS: AvatarOption[] = [
  { id: 'palm-turtle', label: 'Palmiye Kaplumbağası', emoji: '🐢', bgColor: '#A7F3D0' },
  { id: 'coral-fox', label: 'Mercan Tilki', emoji: '🦊', bgColor: '#FFB8C8' },
  { id: 'sunny-duck', label: 'Güneş Ördeği', emoji: '🐤', bgColor: '#FFD97A' },
  { id: 'lilac-cat', label: 'Lila Kedi', emoji: '🐱', bgColor: '#E2D6FF' },
  { id: 'mango-crab', label: 'Mango Yengeci', emoji: '🦀', bgColor: '#FFC9B9' },
  { id: 'star-whale', label: 'Yıldız Balinası', emoji: '🐳', bgColor: '#BAE6FD' },
];

export const FALLBACK_GAMES: GameType[] = [
  {
    id: 1,
    code: 'XOX_ARENA',
    name: 'XOX Arena',
    description:
      'İki kişilik klasik strateji düellosu. Sıra tabanlı hamleler, anlık kazanan kontrolü ve hızlı rövanş!',
    category: 'Strateji',
    minPlayers: 2,
    maxPlayers: 2,
    themeColor: '#9B7BFF',
  },
  {
    id: 2,
    code: 'QUIZ_ARENA',
    name: 'Bilgi Arenası',
    description:
      'Genel kültür ve eğlenceli kategorilerde süre sınırlı gerçek zamanlı bilgi yarışı.',
    category: 'Bilgi',
    minPlayers: 2,
    maxPlayers: 4,
    themeColor: '#FFD97A',
  },
  {
    id: 3,
    code: 'DRAW_AND_GUESS',
    name: 'Çiz ve Tahmin Et',
    description:
      'Rastgele seçilen kelimeyi çizerek anlat, arkadaşların hızla tahmin edip puan toplasın!',
    category: 'Yaratıcılık',
    minPlayers: 2,
    maxPlayers: 4,
    themeColor: '#FFB8C8',
  },
  {
    id: 4,
    code: 'MEMORY_DUEL',
    name: 'Hafıza Düellosu',
    description:
      'Kartları eşleştir, en az hamleyle en yüksek skoru topla ve hafızanı kanıtla.',
    category: 'Hafıza',
    minPlayers: 2,
    maxPlayers: 4,
    themeColor: '#A7F3D0',
  },
  {
    id: 5,
    code: 'CONNECT_FOUR',
    name: 'Dörtle Kazan',
    description:
      'Disklerini sırayla bırak; yatay, dikey veya çapraz 4 diski ilk hizalayan strateji ustası kazanır!',
    category: 'Strateji',
    minPlayers: 2,
    maxPlayers: 2,
    themeColor: '#93C5FD',
  },
  {
    id: 6,
    code: 'LUDO',
    name: 'Ludo (Kızma Birader)',
    description:
      'Zarı at, iki piyonunu 28 karelik ada parkurundan güvenle eve ulaştır ve rakiplerini başa gönder!',
    category: 'Masa Oyunu',
    minPlayers: 2,
    maxPlayers: 4,
    themeColor: '#FFD97A',
  },
  {
    id: 7,
    code: 'CARD_WAR',
    name: 'Kart Savaşı',
    description:
      'Renk veya sayı eşleştir, PAS ve +2 aksiyon kartlarıyla elindeki kartları ilk sen bitir!',
    category: 'Kart',
    minPlayers: 2,
    maxPlayers: 4,
    themeColor: '#FFB8C8',
  },
  {
    id: 8,
    code: 'SNAKES_LADDERS',
    name: 'Yılanlar ve Merdivenler',
    description:
      'Merdivenlerden hızla tırman, yılanlardan kaç ve 50. kareye ilk ulaşan şampiyon ol!',
    category: 'Masa Oyunu',
    minPlayers: 2,
    maxPlayers: 4,
    themeColor: '#A7F3D0',
  },
  {
    id: 9,
    code: 'DESCRIBE_IT',
    name: 'Anlat Bakalım',
    description:
      'Yasaklı kelimeleri kullanmadan ipucu ver, arkadaşların gizli kelimeyi hızla tahmin etsin!',
    category: 'Kelime',
    minPlayers: 2,
    maxPlayers: 4,
    themeColor: '#E2D6FF',
  },
  {
    id: 10,
    code: 'REFLEX_DUEL',
    name: 'Refleks Savaşı',
    description:
      'Yeşil ışık yanar yanmaz en hızlı sen bas, erken basma cezasına yakalanmadan 5 turu kazan!',
    category: 'Hız',
    minPlayers: 2,
    maxPlayers: 4,
    themeColor: '#C4B5FD',
  },
  {
    id: 11,
    code: 'WORD_CHAIN',
    name: 'Kelime Zinciri',
    description:
      'Son harften yeni Türkçe kelime türet, zinciri koparmadan en yüksek puanı topla!',
    category: 'Kelime',
    minPlayers: 2,
    maxPlayers: 4,
    themeColor: '#99F6E4',
  },
  {
    id: 12,
    code: 'TRUTH_OR_DARE',
    name: 'Doğruluk mu Cesaret mi?',
    description:
      'Doğruluk sorusunu yanıtla veya eğlenceli cesaret görevini tamamla, arkadaşlarından bonus oy topla!',
    category: 'Parti',
    minPlayers: 2,
    maxPlayers: 4,
    themeColor: '#FBCFE8',
  },
  {
    id: 13,
    code: 'GUESS_SONG',
    name: 'Şarkıyı Bil',
    description:
      'Şarkı ipucu ve melodiden parçayı tanı, süre dolmadan doğru şıkkı seçip puanları kap!',
    category: 'Müzik',
    minPlayers: 2,
    maxPlayers: 4,
    themeColor: '#BAE6FD',
  },
  {
    id: 14,
    code: 'SECRET_TRAITOR',
    name: 'Gizli Hain',
    description:
      'Aralarındaki gizli haini tek ipucuyla bul veya hain olarak gizli mekanı belli etmeden kaç!',
    category: 'Sosyal Çıkarım',
    minPlayers: 3,
    maxPlayers: 4,
    themeColor: '#FCA5A5',
  },
  {
    id: 15,
    code: 'BATTLESHIP',
    name: 'Amiral Battı: Ada Filosu',
    description:
      '6x6 ada denizinde korsan gemilerini koru, rakip filoyu isabetli atışlarla ilk sen batır!',
    category: 'Strateji',
    minPlayers: 2,
    maxPlayers: 2,
    themeColor: '#7DD3FC',
  },
  {
    id: 16,
    code: 'WORDLE_DUEL',
    name: 'Wordle Düellosu',
    description:
      'Aynı 5 harfli gizli Türkçe kelimeyi yeşil ve sarı ipuçlarıyla rakiplerinden önce çöz!',
    category: 'Kelime',
    minPlayers: 2,
    maxPlayers: 4,
    themeColor: '#86EFAC',
  },
  {
    id: 17,
    code: 'EMOJI_GUESS',
    name: 'Emoji Bilmecesi',
    description:
      'Emoji dizilerinden ünlü film, dizi ve masalları süre dolmadan herkesten önce tahmin et!',
    category: 'Eğlence',
    minPlayers: 2,
    maxPlayers: 4,
    themeColor: '#FDE047',
  },
  {
    id: 18,
    code: 'RPS_BLITZ',
    name: 'Blöf Taş-Kağıt-Makas',
    description:
      '5 turluk gizli Taş-Kağıt-Makas kapışmasında 2x blöf riskiyle puanını katla!',
    category: 'Blöf & Hız',
    minPlayers: 2,
    maxPlayers: 4,
    themeColor: '#F9A8D4',
  },
  {
    id: 19,
    code: 'HOT_POTATO',
    name: 'Bomba Patlamadan',
    description:
      'Verilen 2 harfli heceyi içeren kelimeyi hızla yazıp bombayı pasla; elinde patlayan can kaybeder!',
    category: 'Parti & Hız',
    minPlayers: 2,
    maxPlayers: 4,
    themeColor: '#FCA5A5',
  },
];

async function apiRequest<T>(
  path: string,
  options: RequestInit = {},
  token?: string | null
): Promise<T> {
  const headers = new Headers(options.headers);
  if (!headers.has('Content-Type') && options.body) {
    headers.set('Content-Type', 'application/json');
  }
  if (token) {
    headers.set('Authorization', `Bearer ${token}`);
  }

  const res = await fetch(`${API_BASE}${path}`, {
    ...options,
    headers,
  });

  if (!res.ok) {
    let errorMessage = `İstek başarısız (${res.status})`;
    try {
      const payload = (await res.json()) as { message?: string };
      if (payload?.message) {
        errorMessage = payload.message;
      }
    } catch {
      // JSON gövdesi yoksa varsayılan mesajı koru
    }
    throw new Error(errorMessage);
  }

  return (await res.json()) as T;
}

export async function fetchHealth(): Promise<HealthResponse | null> {
  try {
    return await apiRequest<HealthResponse>('/health');
  } catch {
    return null;
  }
}

export async function fetchGames(): Promise<{ games: GameType[]; fromApi: boolean }> {
  try {
    const data = await apiRequest<GameType[]>('/games');
    return { games: data.length > 0 ? data : FALLBACK_GAMES, fromApi: true };
  } catch {
    return { games: FALLBACK_GAMES, fromApi: false };
  }
}

export async function fetchAvatars(): Promise<AvatarOption[]> {
  try {
    const data = await apiRequest<AvatarOption[]>('/users/avatars');
    return data.length > 0 ? data : FALLBACK_AVATARS;
  } catch {
    return FALLBACK_AVATARS;
  }
}

export function registerAccount(payload: {
  email: string;
  username: string;
  password: string;
  avatarId: string;
}): Promise<AuthResponse> {
  return apiRequest<AuthResponse>('/auth/register', {
    method: 'POST',
    body: JSON.stringify(payload),
  });
}

export function loginAccount(payload: {
  email: string;
  password: string;
}): Promise<AuthResponse> {
  return apiRequest<AuthResponse>('/auth/login', {
    method: 'POST',
    body: JSON.stringify(payload),
  });
}

export function guestLoginAccount(payload: {
  username: string;
  avatarId: string;
}): Promise<AuthResponse> {
  return apiRequest<AuthResponse>('/auth/guest', {
    method: 'POST',
    body: JSON.stringify(payload),
  });
}

export function fetchMyProfile(token: string): Promise<UserProfile> {
  return apiRequest<UserProfile>('/users/me', {}, token);
}

export function updateMyProfile(
  token: string,
  payload: { username: string; avatarId: string }
): Promise<UserProfile> {
  return apiRequest<UserProfile>(
    '/users/me',
    {
      method: 'PUT',
      body: JSON.stringify(payload),
    },
    token
  );
}

export function createGameRoom(token: string, gameCode: string): Promise<RoomDto> {
  return apiRequest<RoomDto>(
    '/rooms',
    {
      method: 'POST',
      body: JSON.stringify({ gameCode }),
    },
    token
  );
}

export function fetchGameRoom(token: string, code: string): Promise<RoomDto> {
  return apiRequest<RoomDto>(`/rooms/${encodeURIComponent(code)}`, {}, token);
}

export function joinGameRoom(token: string, code: string): Promise<RoomDto> {
  return apiRequest<RoomDto>(
    `/rooms/${encodeURIComponent(code)}/join`,
    { method: 'POST' },
    token
  );
}

export function setGameRoomReady(
  token: string,
  code: string,
  ready: boolean
): Promise<RoomDto> {
  return apiRequest<RoomDto>(
    `/rooms/${encodeURIComponent(code)}/ready`,
    {
      method: 'POST',
      body: JSON.stringify({ ready }),
    },
    token
  );
}

export function leaveGameRoom(token: string, code: string): Promise<LeaveRoomResponse> {
  return apiRequest<LeaveRoomResponse>(
    `/rooms/${encodeURIComponent(code)}/leave`,
    { method: 'POST' },
    token
  );
}

export function startGameRoom(token: string, code: string): Promise<RoomDto> {
  return apiRequest<RoomDto>(
    `/rooms/${encodeURIComponent(code)}/start`,
    { method: 'POST' },
    token
  );
}

export function fetchGameSession(token: string, roomCode: string): Promise<GameSessionView> {
  return apiRequest<GameSessionView>(
    `/games/sessions/${encodeURIComponent(roomCode)}`,
    {},
    token
  );
}

export function submitGameAction(
  token: string,
  roomCode: string,
  actionType: string,
  payload: Record<string, unknown> = {}
): Promise<GameSessionView> {
  return apiRequest<GameSessionView>(
    `/games/sessions/${encodeURIComponent(roomCode)}/action`,
    {
      method: 'POST',
      body: JSON.stringify({ actionType, payload }),
    },
    token
  );
}

export function rematchGameRoom(token: string, roomCode: string): Promise<RoomDto> {
  return apiRequest<RoomDto>(
    `/games/sessions/${encodeURIComponent(roomCode)}/rematch`,
    { method: 'POST' },
    token
  );
}

export function fetchLeaderboard(
  period: 'overall' | 'weekly' = 'overall',
  limit = 20
): Promise<LeaderboardEntry[]> {
  return apiRequest<LeaderboardEntry[]>(
    `/leaderboard?period=${encodeURIComponent(period)}&limit=${limit}`
  );
}

export function fetchMyAchievements(token: string): Promise<AchievementItem[]> {
  return apiRequest<AchievementItem[]>('/users/me/achievements', {}, token);
}

export function fetchMyMatchHistory(token: string, limit = 20): Promise<MatchHistoryItem[]> {
  return apiRequest<MatchHistoryItem[]>(`/users/me/history?limit=${limit}`, {}, token);
}

export function fetchSocialOverview(token: string): Promise<SocialOverview> {
  return apiRequest<SocialOverview>('/friends', {}, token);
}

export function sendFriendRequest(token: string, username: string): Promise<FriendRequestItem> {
  return apiRequest<FriendRequestItem>(
    '/friends/request',
    {
      method: 'POST',
      body: JSON.stringify({ username }),
    },
    token
  );
}

export async function acceptFriendRequest(token: string, id: number): Promise<void> {
  const res = await fetch(`${API_BASE}/friends/${id}/accept`, {
    method: 'POST',
    headers: { Authorization: `Bearer ${token}` },
  });
  if (!res.ok) {
    throw new Error('İstek kabul edilemedi.');
  }
}

export async function rejectFriendRequest(token: string, id: number): Promise<void> {
  const res = await fetch(`${API_BASE}/friends/${id}/reject`, {
    method: 'POST',
    headers: { Authorization: `Bearer ${token}` },
  });
  if (!res.ok) {
    throw new Error('İstek reddedilemedi.');
  }
}

export async function removeFriend(token: string, id: number): Promise<void> {
  const res = await fetch(`${API_BASE}/friends/${id}`, {
    method: 'DELETE',
    headers: { Authorization: `Bearer ${token}` },
  });
  if (!res.ok) {
    throw new Error('Arkadaş silinemedi.');
  }
}

export function inviteFriendToRoom(
  token: string,
  friendUserId: number,
  roomCode: string
): Promise<RoomInviteResponse> {
  return apiRequest<RoomInviteResponse>(
    `/friends/${friendUserId}/invite`,
    {
      method: 'POST',
      body: JSON.stringify({ roomCode }),
    },
    token
  );
}
