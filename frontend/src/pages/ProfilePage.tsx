import { useCallback, useEffect, useState } from 'react';
import {
  Award,
  Check,
  History,
  Lock,
  Save,
  Trash2,
  Trophy,
  UserCheck,
  UserPlus,
  Users,
  X,
} from 'lucide-react';
import { AuthGateCard } from '../components/AuthGateCard';
import { AvatarBadge } from '../components/AvatarBadge';
import {
  acceptFriendRequest,
  fetchMyAchievements,
  fetchMyMatchHistory,
  fetchSocialOverview,
  rejectFriendRequest,
  removeFriend,
  sendFriendRequest,
} from '../services/api';
import { useAppStore } from '../store/useAppStore';
import type { AchievementItem, MatchHistoryItem, SocialOverview } from '../types/game';

export function ProfilePage() {
  const { user, token, avatars, errorMessage, clearError, updateProfile } = useAppStore();

  const [username, setUsername] = useState(user?.username ?? '');
  const [avatarId, setAvatarId] = useState(user?.avatarId ?? 'palm-turtle');
  const [savedToast, setSavedToast] = useState(false);
  const [busy, setBusy] = useState(false);

  const [achievements, setAchievements] = useState<AchievementItem[]>([]);
  const [history, setHistory] = useState<MatchHistoryItem[]>([]);
  const [social, setSocial] = useState<SocialOverview>({
    friends: [],
    incomingRequests: [],
    outgoingRequests: [],
  });
  const [friendInput, setFriendInput] = useState('');
  const [socialMessage, setSocialMessage] = useState<string | null>(null);
  const [socialError, setSocialError] = useState<string | null>(null);

  useEffect(() => {
    if (user) {
      setUsername(user.username);
      setAvatarId(user.avatarId);
    }
  }, [user]);

  const loadSocialAndStats = useCallback(async () => {
    if (!token) return;
    try {
      const [achData, histData, socialData] = await Promise.all([
        fetchMyAchievements(token),
        fetchMyMatchHistory(token, 15),
        fetchSocialOverview(token),
      ]);
      setAchievements(achData);
      setHistory(histData);
      setSocial(socialData);
    } catch {
      // İlk yükleme hatalarını sessizce geç
    }
  }, [token]);

  useEffect(() => {
    if (user && token) {
      void loadSocialAndStats();
    }
  }, [user, token, loadSocialAndStats]);

  if (!user) {
    return (
      <AuthGateCard
        title="Profilin ve Oturumun"
        subtitle="İstatistiklerini takip etmek, avatarını özelleştirmek ve odalara katılmak için giriş yap veya misafir olarak başla."
      />
    );
  }

  const handleSave = async (e: React.FormEvent) => {
    e.preventDefault();
    clearError();
    setBusy(true);
    const ok = await updateProfile({ username, avatarId });
    setBusy(false);
    if (ok) {
      setSavedToast(true);
      window.setTimeout(() => setSavedToast(false), 2000);
    }
  };

  const handleSendFriendRequest = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!token || !friendInput.trim()) return;
    setSocialError(null);
    setSocialMessage(null);
    try {
      await sendFriendRequest(token, friendInput.trim());
      setFriendInput('');
      setSocialMessage('Arkadaşlık isteği gönderildi!');
      await loadSocialAndStats();
    } catch (err) {
      setSocialError(err instanceof Error ? err.message : 'İstek gönderilemedi.');
    }
  };

  const handleRespond = async (id: number, accept: boolean) => {
    if (!token) return;
    setSocialError(null);
    try {
      if (accept) {
        await acceptFriendRequest(token, id);
      } else {
        await rejectFriendRequest(token, id);
      }
      await loadSocialAndStats();
    } catch (err) {
      setSocialError(err instanceof Error ? err.message : 'İşlem başarısız.');
    }
  };

  const handleRemoveFriend = async (id: number) => {
    if (!token) return;
    setSocialError(null);
    try {
      await removeFriend(token, id);
      await loadSocialAndStats();
    } catch (err) {
      setSocialError(err instanceof Error ? err.message : 'Arkadaş çıkarılamadı.');
    }
  };

  return (
    <div className="max-w-4xl mx-auto space-y-6">
      <div className="island-card p-6 flex items-center gap-4">
        <AvatarBadge avatarId={user.avatarId} size="lg" />
        <div>
          <div className="flex items-center gap-2">
            <h1 className="text-xl font-bold">{user.username}</h1>
            <span className="px-2.5 py-0.5 rounded-full text-[11px] font-semibold bg-[#F4EEFF] text-[#9B7BFF]">
              {user.guest ? 'Misafir' : 'Üye'}
            </span>
          </div>
          <p className="text-xs text-[#2D2A4F]/70">
            {user.email ?? 'Misafir hesabı — dilediğinde e-posta ile kalıcı üyelik açabilirsin.'}
          </p>
        </div>
      </div>

      <div className="grid grid-cols-3 gap-4">
        <div className="island-card p-4 text-center">
          <span className="block text-2xl font-bold text-[#9B7BFF]">{user.gamesPlayed}</span>
          <span className="text-xs text-[#2D2A4F]/70">Oynanan Oyun</span>
        </div>
        <div className="island-card p-4 text-center">
          <span className="block text-2xl font-bold text-emerald-600">{user.gamesWon}</span>
          <span className="text-xs text-[#2D2A4F]/70">Galibiyet</span>
        </div>
        <div className="island-card p-4 text-center">
          <span className="block text-2xl font-bold text-[#2D2A4F]">{user.totalScore}</span>
          <span className="text-xs text-[#2D2A4F]/70">Toplam Puan</span>
        </div>
      </div>

      <form onSubmit={handleSave} className="island-card p-6 space-y-4">
        <h2 className="text-base font-bold">Profili Düzenle</h2>

        {errorMessage && (
          <div className="rounded-xl bg-[#FFB8C8]/45 border border-[#FFB8C8] px-4 py-2.5 text-xs font-medium">
            {errorMessage}
          </div>
        )}

        <label className="block space-y-1 text-xs font-semibold">
          <span>Kullanıcı Adı</span>
          <input
            type="text"
            required
            minLength={3}
            maxLength={30}
            value={username}
            onChange={(e) => setUsername(e.target.value)}
            className="w-full rounded-xl bg-[#F4EEFF] px-3.5 py-2.5 text-sm font-normal focus:outline-none focus:ring-2 focus:ring-[#9B7BFF]"
          />
        </label>

        <div className="space-y-2">
          <span className="block text-xs font-semibold">Avatarını Seç</span>
          <div className="grid grid-cols-3 sm:grid-cols-6 gap-2.5">
            {avatars.map((avatar) => (
              <button
                key={avatar.id}
                type="button"
                onClick={() => setAvatarId(avatar.id)}
                className={`p-2 rounded-2xl flex flex-col items-center gap-1 transition ${
                  avatarId === avatar.id
                    ? 'ring-2 ring-[#9B7BFF] bg-[#F4EEFF]'
                    : 'hover:bg-[#F4EEFF]/60'
                }`}
              >
                <AvatarBadge avatarId={avatar.id} size="md" />
                <span className="text-[10px] font-medium text-[#2D2A4F]/75 truncate max-w-full">
                  {avatar.label.split(' ')[0]}
                </span>
              </button>
            ))}
          </div>
        </div>

        <button
          type="submit"
          disabled={busy}
          className="inline-flex items-center gap-2 px-5 py-2.5 rounded-xl bg-[#9B7BFF] text-white text-xs font-semibold hover:brightness-105 transition disabled:opacity-60"
        >
          {savedToast ? <Check className="w-4 h-4" /> : <Save className="w-4 h-4" />}
          {savedToast ? 'Kaydedildi!' : busy ? 'Kaydediliyor...' : 'Değişiklikleri Kaydet'}
        </button>
      </form>

      {/* Başarı Rozetleri */}
      <div className="island-card p-6 space-y-4">
        <h2 className="text-base font-bold flex items-center gap-2">
          <Award className="w-5 h-5 text-[#9B7BFF]" />
          Başarı Rozetleri
        </h2>
        {achievements.length === 0 ? (
          <p className="text-xs text-[#2D2A4F]/70">Henüz rozet bilgisi bulunamadı.</p>
        ) : (
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            {achievements.map((ach) => (
              <div
                key={ach.code}
                className={`p-4 rounded-2xl border flex items-start justify-between gap-3 ${
                  ach.unlocked
                    ? 'bg-[#A7F3D0]/35 border-emerald-400/50'
                    : 'bg-[#F4EEFF]/60 border-[#9B7BFF]/15 opacity-75'
                }`}
              >
                <div className="space-y-1">
                  <div className="flex items-center gap-2">
                    {ach.unlocked ? (
                      <Trophy className="w-4 h-4 text-amber-500 shrink-0" />
                    ) : (
                      <Lock className="w-4 h-4 text-[#2D2A4F]/50 shrink-0" />
                    )}
                    <h3 className="text-sm font-bold">{ach.name}</h3>
                  </div>
                  <p className="text-xs text-[#2D2A4F]/75">{ach.description}</p>
                </div>
                <span className="px-2.5 py-1 rounded-full bg-[#FFD97A] text-[11px] font-bold shrink-0">
                  +{ach.pointsReward}
                </span>
              </div>
            ))}
          </div>
        )}
      </div>

      {/* Arkadaşlar & İstekler */}
      <div className="island-card p-6 space-y-4">
        <h2 className="text-base font-bold flex items-center gap-2">
          <Users className="w-5 h-5 text-[#9B7BFF]" />
          Arkadaşlar
        </h2>

        <form onSubmit={handleSendFriendRequest} className="flex gap-2">
          <input
            type="text"
            value={friendInput}
            onChange={(e) => setFriendInput(e.target.value)}
            placeholder="Kullanıcı adı ile arkadaş ekle..."
            className="flex-1 rounded-xl bg-[#F4EEFF] px-3.5 py-2.5 text-xs focus:outline-none focus:ring-2 focus:ring-[#9B7BFF]"
          />
          <button
            type="submit"
            className="inline-flex items-center gap-1.5 px-4 py-2.5 rounded-xl bg-[#9B7BFF] text-white text-xs font-semibold hover:brightness-105 transition"
          >
            <UserPlus className="w-4 h-4" />
            İstek Gönder
          </button>
        </form>

        {socialError && (
          <div className="rounded-xl bg-[#FFB8C8]/45 border border-[#FFB8C8] px-3.5 py-2 text-xs font-medium">
            {socialError}
          </div>
        )}
        {socialMessage && (
          <div className="rounded-xl bg-[#A7F3D0]/55 border border-emerald-400/50 px-3.5 py-2 text-xs font-medium">
            {socialMessage}
          </div>
        )}

        {social.incomingRequests.length > 0 && (
          <div className="space-y-2">
            <h3 className="text-xs font-bold uppercase tracking-wider text-[#2D2A4F]/65">
              Gelen İstekler
            </h3>
            {social.incomingRequests.map((req) => (
              <div
                key={req.friendshipId}
                className="flex items-center justify-between gap-3 p-3 rounded-2xl bg-[#FFF6DA]"
              >
                <div className="flex items-center gap-2.5">
                  <AvatarBadge avatarId={req.avatarId} size="sm" />
                  <span className="text-xs font-semibold">{req.username}</span>
                </div>
                <div className="flex items-center gap-1.5">
                  <button
                    type="button"
                    onClick={() => void handleRespond(req.friendshipId, true)}
                    className="inline-flex items-center gap-1 px-3 py-1.5 rounded-xl bg-[#A7F3D0] text-xs font-semibold"
                  >
                    <UserCheck className="w-3.5 h-3.5" />
                    Kabul Et
                  </button>
                  <button
                    type="button"
                    onClick={() => void handleRespond(req.friendshipId, false)}
                    className="p-1.5 rounded-xl bg-[#FFB8C8]/70 text-xs"
                    title="Reddet"
                  >
                    <X className="w-3.5 h-3.5" />
                  </button>
                </div>
              </div>
            ))}
          </div>
        )}

        <div className="space-y-2">
          <h3 className="text-xs font-bold uppercase tracking-wider text-[#2D2A4F]/65">
            Arkadaş Listen ({social.friends.length})
          </h3>
          {social.friends.length === 0 ? (
            <p className="text-xs text-[#2D2A4F]/65">
              Henüz ekli arkadaşın yok. Kullanıcı adıyla istek göndererek hemen arkadaş ekle!
            </p>
          ) : (
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5">
              {social.friends.map((friend) => (
                <div
                  key={friend.friendshipId}
                  className="flex items-center justify-between gap-2 p-3 rounded-2xl bg-[#F4EEFF]/75"
                >
                  <div className="flex items-center gap-2.5 min-w-0">
                    <AvatarBadge avatarId={friend.avatarId} size="sm" />
                    <div className="min-w-0">
                      <span className="block text-xs font-semibold truncate">{friend.username}</span>
                      <span className="block text-[11px] text-[#2D2A4F]/65">
                        {friend.totalScore} puan • {friend.gamesWon} zafer
                      </span>
                    </div>
                  </div>
                  <button
                    type="button"
                    onClick={() => void handleRemoveFriend(friend.friendshipId)}
                    className="p-1.5 rounded-xl text-[#2D2A4F]/60 hover:bg-[#FFB8C8]/60 transition"
                    title="Arkadaşlıktan Çıkar"
                  >
                    <Trash2 className="w-3.5 h-3.5" />
                  </button>
                </div>
              ))}
            </div>
          )}
        </div>
      </div>

      {/* Oyun Geçmişi */}
      <div className="island-card p-6 space-y-4">
        <h2 className="text-base font-bold flex items-center gap-2">
          <History className="w-5 h-5 text-[#9B7BFF]" />
          Son Oyun Geçmişi
        </h2>
        {history.length === 0 ? (
          <p className="text-xs text-[#2D2A4F]/65">
            Henüz tamamlanmış maçın yok. Bir odaya katılıp ilk oyununu oyna!
          </p>
        ) : (
          <div className="space-y-2">
            {history.map((item) => (
              <div
                key={item.matchId}
                className="flex items-center justify-between gap-3 p-3.5 rounded-2xl bg-[#F4EEFF]/70 text-xs"
              >
                <div>
                  <span className="font-bold text-sm">{item.gameName}</span>
                  <span className="block text-[#2D2A4F]/65">
                    Oda #{item.roomCode} • {item.placement ? `${item.placement}. sıra` : 'Tamamlandı'}
                  </span>
                </div>
                <div className="flex items-center gap-2">
                  {item.winner && (
                    <span className="px-2.5 py-1 rounded-full bg-[#A7F3D0] font-bold">Kazandı</span>
                  )}
                  <span className="px-3 py-1 rounded-xl bg-white font-bold text-[#9B7BFF]">
                    {item.score} puan
                  </span>
                </div>
              </div>
            ))}
          </div>
        )}
      </div>
    </div>
  );
}
