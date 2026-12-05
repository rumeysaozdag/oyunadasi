import { useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import {
  Check,
  CheckCircle2,
  Copy,
  Crown,
  KeyRound,
  LogOut,
  MessageCircle,
  Play,
  PlusCircle,
  RefreshCw,
  Send,
  Users,
  Wifi,
  WifiOff,
} from 'lucide-react';
import { AuthGateCard } from '../components/AuthGateCard';
import { AvatarBadge } from '../components/AvatarBadge';
import { GameArena } from '../components/games/GameArena';
import { fetchSocialOverview, inviteFriendToRoom } from '../services/api';
import { useAppStore } from '../store/useAppStore';
import type { FriendItem } from '../types/game';

const QUICK_EMOJIS = ['👋', '🎉', '🔥', '⚡'];

export function RoomPage() {
  const [searchParams, setSearchParams] = useSearchParams();
  const {
    games,
    user,
    token,
    currentRoom,
    gameSession,
    wsStatus,
    lobbyMessages,
    errorMessage,
    clearError,
    createRoom,
    joinRoom,
    refreshRoom,
    toggleReady,
    leaveRoom,
    startRoom,
    loadGameSession,
    sendGameAction,
    sendGameActionLive,
    rematchGame,
    connectRoomSocket,
    disconnectRoomSocket,
    sendLobbyChat,
  } = useAppStore();

  const initialGame = searchParams.get('game') ?? games[0]?.code ?? 'XOX_ARENA';
  const inviteCode = searchParams.get('code') ?? '';

  const [selectedGame, setSelectedGame] = useState(initialGame);
  const [roomCodeInput, setRoomCodeInput] = useState(inviteCode.toUpperCase());
  const [chatInput, setChatInput] = useState('');
  const [copied, setCopied] = useState(false);
  const [busy, setBusy] = useState(false);
  const [friends, setFriends] = useState<FriendItem[]>([]);
  const [invitedFriendId, setInvitedFriendId] = useState<number | null>(null);

  useEffect(() => {
    if (!token || !currentRoom) return;
    void fetchSocialOverview(token)
      .then((res) => setFriends(res.friends))
      .catch(() => {});
  }, [token, currentRoom]);

  // Davet linkindeki ?code= parametresi varsa giriş yaptıktan sonra otomatik katıl
  useEffect(() => {
    if (user && inviteCode && !currentRoom) {
      void joinRoom(inviteCode);
    }
  }, [user, inviteCode, currentRoom, joinRoom]);

  // Aktif odaya girildiğinde gerçek zamanlı STOMP WebSocket bağlantısını kur
  const activeRoomCode = currentRoom?.roomCode ?? null;
  const activeRoomStatus = currentRoom?.status ?? null;
  useEffect(() => {
    if (!user || !activeRoomCode) {
      disconnectRoomSocket();
      return;
    }
    connectRoomSocket(activeRoomCode);
    if (activeRoomStatus === 'IN_GAME' || activeRoomStatus === 'FINISHED') {
      void loadGameSession(activeRoomCode);
    }
    return () => {
      disconnectRoomSocket();
    };
  }, [user, activeRoomCode, activeRoomStatus, connectRoomSocket, disconnectRoomSocket, loadGameSession]);

  if (!user) {
    return (
      <div className="space-y-4">
        <AuthGateCard
          title="Oyun Odasına Katıl"
          subtitle={
            inviteCode
              ? `${inviteCode.toUpperCase()} kodlu odaya katılmak için önce misafir adı seç veya giriş yap.`
              : 'Oda kurmak veya arkadaşının odasına katılmak için hızlıca oturum aç.'
          }
        />
      </div>
    );
  }

  const handleCreate = async () => {
    clearError();
    setBusy(true);
    const created = await createRoom(selectedGame);
    if (created) {
      setSearchParams({ code: created.roomCode });
    }
    setBusy(false);
  };

  const handleJoin = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!roomCodeInput.trim()) return;
    clearError();
    setBusy(true);
    const joined = await joinRoom(roomCodeInput);
    if (joined) {
      setSearchParams({ code: joined.roomCode });
    }
    setBusy(false);
  };

  const handleLeave = async () => {
    setBusy(true);
    await leaveRoom();
    setSearchParams({});
    setBusy(false);
  };

  const handleCopyInvite = async () => {
    if (!currentRoom) return;
    const url = `${window.location.origin}${currentRoom.invitePath}`;
    try {
      await navigator.clipboard.writeText(url);
      setCopied(true);
      window.setTimeout(() => setCopied(false), 2000);
    } catch {
      // Kopyalama izin verilmezse sessiz geç
    }
  };

  const handleSendChat = (e: React.FormEvent) => {
    e.preventDefault();
    if (!chatInput.trim()) return;
    sendLobbyChat(chatInput);
    setChatInput('');
  };

  const handleInviteFriend = async (friendUserId: number) => {
    if (!token || !currentRoom) return;
    try {
      await inviteFriendToRoom(token, friendUserId, currentRoom.roomCode);
      setInvitedFriendId(friendUserId);
      window.setTimeout(() => setInvitedFriendId(null), 2000);
    } catch {
      // Hata durumunda sessiz geç
    }
  };

  if (currentRoom) {
    const me = currentRoom.players.find((p) => p.userId === user.id);
    const isHost = currentRoom.hostUserId === user.id;
    const othersReady = currentRoom.players
      .filter((p) => !p.host)
      .every((p) => p.ready);
    const canStart =
      isHost &&
      currentRoom.status === 'WAITING' &&
      currentRoom.players.length >= currentRoom.minPlayers &&
      othersReady;

    return (
      <div className="max-w-4xl mx-auto space-y-6">
        {errorMessage && (
          <div className="rounded-2xl bg-[#FFB8C8]/45 border border-[#FFB8C8] px-4 py-3 text-xs font-semibold">
            {errorMessage}
          </div>
        )}

        {/* Oda Üst Bilgi Kartı */}
        <div className="island-card p-6 flex flex-col sm:flex-row sm:items-center justify-between gap-4">
          <div className="space-y-1.5">
            <div className="flex flex-wrap items-center gap-2">
              <span className="px-2.5 py-1 rounded-full bg-[#FFD97A] text-xs font-bold">
                {currentRoom.category}
              </span>
              <span className="px-2.5 py-1 rounded-full bg-[#A7F3D0] text-xs font-bold">
                {currentRoom.status === 'WAITING' ? 'Bekleniyor' : 'Oyun Başladı'}
              </span>
              <span
                className={`inline-flex items-center gap-1 px-2.5 py-1 rounded-full text-[11px] font-semibold ${
                  wsStatus === 'connected'
                    ? 'bg-[#A7F3D0]/80 text-[#2D2A4F]'
                    : 'bg-[#FFD97A]/80 text-[#2D2A4F]'
                }`}
              >
                {wsStatus === 'connected' ? (
                  <Wifi className="w-3 h-3 text-emerald-700" />
                ) : (
                  <WifiOff className="w-3 h-3 text-amber-700" />
                )}
                {wsStatus === 'connected'
                  ? 'Canlı Bağlı'
                  : wsStatus === 'reconnecting'
                    ? 'Yeniden Bağlanıyor...'
                    : 'Bağlanıyor...'}
              </span>
            </div>
            <h1 className="text-2xl font-bold">{currentRoom.gameName}</h1>
            <p className="text-xs text-[#2D2A4F]/70 flex items-center gap-1.5">
              <Users className="w-3.5 h-3.5 text-[#9B7BFF]" />
              {currentRoom.players.length} / {currentRoom.maxPlayers} Oyuncu (En az {currentRoom.minPlayers})
            </p>
          </div>

          <div className="flex flex-col items-start sm:items-end gap-2">
            <div className="px-4 py-2 rounded-2xl bg-[#F4EEFF] border border-[#9B7BFF]/30 text-center">
              <span className="block text-[10px] font-semibold uppercase tracking-wider text-[#2D2A4F]/60">
                Oda Kodu
              </span>
              <span className="text-xl font-bold tracking-[0.2em] text-[#9B7BFF]">
                {currentRoom.roomCode}
              </span>
            </div>
            <div className="flex items-center gap-2">
              <button
                type="button"
                onClick={handleCopyInvite}
                className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl bg-[#F4EEFF] hover:bg-[#E7DCFF] text-xs font-semibold transition"
              >
                {copied ? <Check className="w-3.5 h-3.5 text-emerald-600" /> : <Copy className="w-3.5 h-3.5 text-[#9B7BFF]" />}
                {copied ? 'Bağlantı Kopyalandı!' : 'Davet Bağlantısı'}
              </button>
              <button
                type="button"
                onClick={() => void refreshRoom(currentRoom.roomCode)}
                className="p-1.5 rounded-xl bg-[#F4EEFF] hover:bg-[#E7DCFF] transition"
                title="Odayı Yenile"
              >
                <RefreshCw className="w-3.5 h-3.5 text-[#9B7BFF]" />
              </button>
            </div>
          </div>
        </div>

        {currentRoom.status !== 'WAITING' && gameSession ? (
          <GameArena
            room={currentRoom}
            session={gameSession}
            currentUserId={user.id}
            onAction={(actionType, payload) => void sendGameAction(actionType, payload)}
            onLiveAction={sendGameActionLive}
            onRematch={() => void rematchGame()}
            onLeave={() => void handleLeave()}
          />
        ) : (
        <div className="grid grid-cols-1 lg:grid-cols-3 gap-4">
          {/* Oyuncu Listesi */}
          <div className="lg:col-span-2 island-card p-6 space-y-4">
            <h2 className="text-base font-bold">Odadaki Oyuncular</h2>
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
              {currentRoom.players.map((player) => (
                <div
                  key={player.userId}
                  className="flex items-center justify-between gap-3 p-3.5 rounded-2xl bg-[#F4EEFF]/70 border border-[#9B7BFF]/10"
                >
                  <div className="flex items-center gap-3 min-w-0">
                    <AvatarBadge avatarId={player.avatarId} size="md" />
                    <div className="min-w-0">
                      <div className="flex items-center gap-1.5">
                        <span className="font-semibold text-sm truncate">{player.username}</span>
                        {player.host && (
                          <span title="Oda Sahibi">
                            <Crown className="w-4 h-4 text-amber-500 shrink-0" />
                          </span>
                        )}
                      </div>
                      <span className="text-[11px] text-[#2D2A4F]/65 flex items-center gap-1.5">
                        <span
                          className={`w-2 h-2 rounded-full ${
                            player.connected ? 'bg-emerald-500' : 'bg-amber-500'
                          }`}
                        />
                        {player.connected ? 'Çevrimiçi' : 'Bağlantı koptu'}
                      </span>
                    </div>
                  </div>

                  <span
                    className={`px-2.5 py-1 rounded-full text-[11px] font-semibold shrink-0 ${
                      player.ready
                        ? 'bg-[#A7F3D0] text-[#2D2A4F]'
                        : 'bg-[#FFD97A]/70 text-[#2D2A4F]'
                    }`}
                  >
                    {player.host ? 'Oda Sahibi' : player.ready ? 'Hazır' : 'Bekliyor'}
                  </span>
                </div>
              ))}
            </div>

            {currentRoom.status === 'IN_GAME' && (
              <div className="rounded-2xl bg-[#A7F3D0]/50 border border-[#A7F3D0] p-4 text-xs font-medium">
                Maç başlatıldı (Maç ID: #{currentRoom.matchId}). Oyun ekranları Aşama 4 ile bu canlı STOMP odasına bağlanacaktır.
              </div>
            )}

            {/* Alt Aksiyonlar */}
            <div className="flex flex-wrap items-center justify-between gap-3 pt-2">
              <button
                type="button"
                onClick={handleLeave}
                disabled={busy}
                className="inline-flex items-center gap-1.5 px-4 py-2.5 rounded-xl bg-[#FFB8C8]/60 hover:bg-[#FFB8C8] text-[#2D2A4F] text-xs font-semibold transition"
              >
                <LogOut className="w-4 h-4" />
                Odadan Ayrıl
              </button>

              <div className="flex flex-wrap items-center gap-2.5">
                {!isHost && me && currentRoom.status === 'WAITING' && (
                  <button
                    type="button"
                    onClick={() => void toggleReady(!me.ready)}
                    className={`inline-flex items-center gap-1.5 px-5 py-2.5 rounded-xl text-xs font-semibold transition ${
                      me.ready
                        ? 'bg-[#FFD97A] text-[#2D2A4F]'
                        : 'bg-[#A7F3D0] text-[#2D2A4F]'
                    }`}
                  >
                    <CheckCircle2 className="w-4 h-4" />
                    {me.ready ? 'Hazır Değilim' : 'Hazırım'}
                  </button>
                )}

                {isHost && currentRoom.status === 'WAITING' && (
                  <button
                    type="button"
                    disabled={!canStart}
                    onClick={() => void startRoom()}
                    className="inline-flex items-center gap-1.5 px-5 py-2.5 rounded-xl bg-[#9B7BFF] text-white text-xs font-semibold hover:brightness-105 transition disabled:opacity-50 disabled:cursor-not-allowed"
                  >
                    <Play className="w-4 h-4" />
                    Oyunu Başlat
                  </button>
                )}
              </div>
            </div>
          </div>

          {/* Canlı Lobi Sohbeti & Olay Akışı */}
          <div className="island-card p-5 flex flex-col justify-between gap-3 min-h-[300px]">
            <div className="space-y-3">
              <h2 className="text-sm font-bold flex items-center gap-2">
                <MessageCircle className="w-4 h-4 text-[#9B7BFF]" />
                Lobi Akışı
              </h2>
              <div className="space-y-2 max-h-56 overflow-y-auto pr-1 text-xs">
                {lobbyMessages.length === 0 ? (
                  <p className="text-[#2D2A4F]/55">
                    Oda olayları ve arkadaşlarınla hızlı mesajlar burada canlı görünür.
                  </p>
                ) : (
                  lobbyMessages.map((msg) => (
                    <div
                      key={msg.id}
                      className={`rounded-xl px-3 py-2 ${
                        msg.type === 'SYSTEM'
                          ? 'bg-[#F4EEFF] text-[#2D2A4F]/75 italic'
                          : 'bg-white border border-[#9B7BFF]/15'
                      }`}
                    >
                      {msg.type === 'CHAT' && msg.username && (
                        <span className="font-semibold text-[#9B7BFF] mr-1.5">
                          {msg.username}:
                        </span>
                      )}
                      <span>{msg.text}</span>
                    </div>
                  ))
                )}
              </div>
            </div>

            <div className="space-y-2">
              <div className="flex items-center gap-1.5">
                {QUICK_EMOJIS.map((emoji) => (
                  <button
                    key={emoji}
                    type="button"
                    disabled={wsStatus !== 'connected'}
                    onClick={() => sendLobbyChat(emoji)}
                    className="px-2.5 py-1 rounded-lg bg-[#F4EEFF] hover:bg-[#E7DCFF] text-sm transition disabled:opacity-50"
                  >
                    {emoji}
                  </button>
                ))}
              </div>
              <form onSubmit={handleSendChat} className="flex gap-1.5">
                <input
                  type="text"
                  maxLength={240}
                  value={chatInput}
                  onChange={(e) => setChatInput(e.target.value)}
                  placeholder="Mesaj yaz..."
                  className="flex-1 rounded-xl bg-[#F4EEFF] px-3 py-2 text-xs focus:outline-none focus:ring-2 focus:ring-[#9B7BFF]"
                />
                <button
                  type="submit"
                  disabled={wsStatus !== 'connected'}
                  className="p-2 rounded-xl bg-[#9B7BFF] text-white hover:brightness-105 transition disabled:opacity-50"
                  title="Gönder"
                >
                  <Send className="w-3.5 h-3.5" />
                </button>
              </form>
            </div>

            {friends.length > 0 && (
              <div className="pt-3 border-t border-[#9B7BFF]/15 space-y-2">
                <h3 className="text-xs font-bold text-[#2D2A4F]/75">Arkadaşını Davet Et</h3>
                <div className="space-y-1.5 max-h-28 overflow-y-auto">
                  {friends.map((friend) => (
                    <div
                      key={friend.userId}
                      className="flex items-center justify-between gap-2 px-2.5 py-1.5 rounded-xl bg-[#F4EEFF]/70 text-xs"
                    >
                      <span className="font-semibold truncate">{friend.username}</span>
                      <button
                        type="button"
                        onClick={() => void handleInviteFriend(friend.userId)}
                        className="px-2.5 py-1 rounded-lg bg-[#9B7BFF] text-white text-[11px] font-semibold shrink-0"
                      >
                        {invitedFriendId === friend.userId ? 'Davet Edildi' : 'Davet Et'}
                      </button>
                    </div>
                  ))}
                </div>
              </div>
            )}
          </div>
        </div>
        )}
      </div>
    );
  }

  return (
    <div className="max-w-3xl mx-auto space-y-6">
      <div>
        <h1 className="text-2xl font-bold">Oyun Odası Lobisi</h1>
        <p className="text-sm text-[#2D2A4F]/70">
          Yeni bir ada odası oluştur veya arkadaşından aldığın 6 haneli kodu gir.
        </p>
      </div>

      {errorMessage && (
        <div className="rounded-2xl bg-[#FFB8C8]/45 border border-[#FFB8C8] px-4 py-3 text-xs font-semibold">
          {errorMessage}
        </div>
      )}

      <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
        <div className="island-card p-6 space-y-4">
          <h2 className="text-lg font-bold flex items-center gap-2">
            <PlusCircle className="w-5 h-5 text-[#9B7BFF]" />
            Yeni Oda Oluştur
          </h2>

          <label className="block space-y-1 text-xs font-semibold">
            <span>Oyun Seçimi</span>
            <select
              value={selectedGame}
              onChange={(e) => setSelectedGame(e.target.value)}
              className="w-full rounded-xl bg-[#F4EEFF] px-3.5 py-2.5 text-sm font-normal focus:outline-none focus:ring-2 focus:ring-[#9B7BFF]"
            >
              {games.map((g) => (
                <option key={g.code} value={g.code}>
                  {g.name} ({g.minPlayers}-{g.maxPlayers} Kişi)
                </option>
              ))}
            </select>
          </label>

          <button
            type="button"
            disabled={busy}
            onClick={handleCreate}
            className="w-full py-3 rounded-xl bg-[#9B7BFF] text-white text-sm font-semibold hover:brightness-105 transition disabled:opacity-60"
          >
            {busy ? 'Oda Kuruluyor...' : 'Oda Oluştur'}
          </button>
        </div>

        <form onSubmit={handleJoin} className="island-card p-6 space-y-4">
          <h2 className="text-lg font-bold flex items-center gap-2">
            <KeyRound className="w-5 h-5 text-[#9B7BFF]" />
            Oda Koduyla Katıl
          </h2>

          <label className="block space-y-1 text-xs font-semibold">
            <span>6 Haneli Oda Kodu</span>
            <input
              type="text"
              required
              maxLength={12}
              value={roomCodeInput}
              onChange={(e) => setRoomCodeInput(e.target.value.toUpperCase())}
              placeholder="Örn: K7M4XP"
              className="w-full rounded-xl bg-[#F4EEFF] px-3.5 py-2.5 text-sm uppercase tracking-widest focus:outline-none focus:ring-2 focus:ring-[#9B7BFF]"
            />
          </label>

          <button
            type="submit"
            disabled={busy}
            className="w-full py-3 rounded-xl bg-[#FFD97A] text-[#2D2A4F] text-sm font-semibold hover:brightness-105 transition disabled:opacity-60"
          >
            {busy ? 'Katılınıyor...' : 'Odaya Katıl'}
          </button>
        </form>
      </div>
    </div>
  );
}
