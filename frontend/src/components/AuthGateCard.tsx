import { useState } from 'react';
import { LogIn, Sparkles, UserPlus } from 'lucide-react';
import { useAppStore } from '../store/useAppStore';
import { AvatarBadge } from './AvatarBadge';

type AuthTab = 'guest' | 'login' | 'register';

interface AuthGateCardProps {
  title?: string;
  subtitle?: string;
}

export function AuthGateCard({
  title = 'Ada Oturumunu Aç',
  subtitle = 'Misafir olarak saniyeler içinde katılabilir veya hesabınla giriş yapabilirsin.',
}: AuthGateCardProps) {
  const { avatars, errorMessage, clearError, loginAsGuest, login, register } = useAppStore();
  const [tab, setTab] = useState<AuthTab>('guest');
  const [busy, setBusy] = useState(false);

  const [guestName, setGuestName] = useState('AdaGezgini');
  const [selectedAvatar, setSelectedAvatar] = useState(avatars[0]?.id ?? 'palm-turtle');
  const [email, setEmail] = useState('');
  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');

  const switchTab = (next: AuthTab) => {
    clearError();
    setTab(next);
  };

  const handleGuestSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setBusy(true);
    await loginAsGuest({ username: guestName, avatarId: selectedAvatar });
    setBusy(false);
  };

  const handleLoginSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setBusy(true);
    await login({ email, password });
    setBusy(false);
  };

  const handleRegisterSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setBusy(true);
    await register({ email, username, password, avatarId: selectedAvatar });
    setBusy(false);
  };

  return (
    <div className="island-card p-6 sm:p-8 max-w-xl mx-auto space-y-5">
      <div className="space-y-1">
        <h2 className="text-xl font-bold text-[#2D2A4F]">{title}</h2>
        <p className="text-xs sm:text-sm text-[#2D2A4F]/70">{subtitle}</p>
      </div>

      {/* Sekmeler */}
      <div className="grid grid-cols-3 gap-1.5 p-1 rounded-2xl bg-[#F4EEFF]">
        <button
          type="button"
          onClick={() => switchTab('guest')}
          className={`py-2 px-3 rounded-xl text-xs font-semibold flex items-center justify-center gap-1.5 transition ${
            tab === 'guest' ? 'bg-white text-[#9B7BFF] shadow-xs' : 'text-[#2D2A4F]/70'
          }`}
        >
          <Sparkles className="w-3.5 h-3.5" />
          Misafir
        </button>
        <button
          type="button"
          onClick={() => switchTab('login')}
          className={`py-2 px-3 rounded-xl text-xs font-semibold flex items-center justify-center gap-1.5 transition ${
            tab === 'login' ? 'bg-white text-[#9B7BFF] shadow-xs' : 'text-[#2D2A4F]/70'
          }`}
        >
          <LogIn className="w-3.5 h-3.5" />
          Giriş Yap
        </button>
        <button
          type="button"
          onClick={() => switchTab('register')}
          className={`py-2 px-3 rounded-xl text-xs font-semibold flex items-center justify-center gap-1.5 transition ${
            tab === 'register' ? 'bg-white text-[#9B7BFF] shadow-xs' : 'text-[#2D2A4F]/70'
          }`}
        >
          <UserPlus className="w-3.5 h-3.5" />
          Üye Ol
        </button>
      </div>

      {errorMessage && (
        <div className="rounded-xl bg-[#FFB8C8]/45 border border-[#FFB8C8] px-4 py-2.5 text-xs font-medium text-[#2D2A4F]">
          {errorMessage}
        </div>
      )}

      {(tab === 'guest' || tab === 'register') && (
        <div className="space-y-2">
          <span className="block text-xs font-semibold text-[#2D2A4F]">Avatar Seç</span>
          <div className="grid grid-cols-6 gap-2">
            {avatars.map((avatar) => (
              <button
                key={avatar.id}
                type="button"
                onClick={() => setSelectedAvatar(avatar.id)}
                className={`p-1.5 rounded-2xl flex items-center justify-center transition ${
                  selectedAvatar === avatar.id
                    ? 'ring-2 ring-[#9B7BFF] bg-[#F4EEFF] scale-105'
                    : 'hover:bg-[#F4EEFF]/60'
                }`}
                title={avatar.label}
              >
                <AvatarBadge avatarId={avatar.id} size="sm" />
              </button>
            ))}
          </div>
        </div>
      )}

      {tab === 'guest' && (
        <form onSubmit={handleGuestSubmit} className="space-y-4">
          <label className="block space-y-1 text-xs font-semibold">
            <span>Takma Adın</span>
            <input
              type="text"
              required
              minLength={3}
              maxLength={24}
              value={guestName}
              onChange={(e) => setGuestName(e.target.value)}
              placeholder="Örn: AdaKaptani"
              className="w-full rounded-xl bg-[#F4EEFF] px-3.5 py-2.5 text-sm font-normal focus:outline-none focus:ring-2 focus:ring-[#9B7BFF]"
            />
          </label>
          <button
            type="submit"
            disabled={busy}
            className="w-full py-3 rounded-xl bg-[#9B7BFF] text-white text-sm font-semibold hover:brightness-105 transition disabled:opacity-60"
          >
            {busy ? 'Hazırlanıyor...' : 'Misafir Olarak Devam Et'}
          </button>
        </form>
      )}

      {tab === 'login' && (
        <form onSubmit={handleLoginSubmit} className="space-y-4">
          <label className="block space-y-1 text-xs font-semibold">
            <span>E-posta</span>
            <input
              type="email"
              required
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              placeholder="ornek@oyunadasi.com"
              className="w-full rounded-xl bg-[#F4EEFF] px-3.5 py-2.5 text-sm font-normal focus:outline-none focus:ring-2 focus:ring-[#9B7BFF]"
            />
          </label>
          <label className="block space-y-1 text-xs font-semibold">
            <span>Şifre</span>
            <input
              type="password"
              required
              minLength={6}
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              className="w-full rounded-xl bg-[#F4EEFF] px-3.5 py-2.5 text-sm font-normal focus:outline-none focus:ring-2 focus:ring-[#9B7BFF]"
            />
          </label>
          <button
            type="submit"
            disabled={busy}
            className="w-full py-3 rounded-xl bg-[#9B7BFF] text-white text-sm font-semibold hover:brightness-105 transition disabled:opacity-60"
          >
            {busy ? 'Giriş Yapılıyor...' : 'Giriş Yap'}
          </button>
        </form>
      )}

      {tab === 'register' && (
        <form onSubmit={handleRegisterSubmit} className="space-y-4">
          <label className="block space-y-1 text-xs font-semibold">
            <span>Kullanıcı Adı</span>
            <input
              type="text"
              required
              minLength={3}
              maxLength={30}
              value={username}
              onChange={(e) => setUsername(e.target.value)}
              placeholder="AdaKaptani"
              className="w-full rounded-xl bg-[#F4EEFF] px-3.5 py-2.5 text-sm font-normal focus:outline-none focus:ring-2 focus:ring-[#9B7BFF]"
            />
          </label>
          <label className="block space-y-1 text-xs font-semibold">
            <span>E-posta</span>
            <input
              type="email"
              required
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              placeholder="ornek@oyunadasi.com"
              className="w-full rounded-xl bg-[#F4EEFF] px-3.5 py-2.5 text-sm font-normal focus:outline-none focus:ring-2 focus:ring-[#9B7BFF]"
            />
          </label>
          <label className="block space-y-1 text-xs font-semibold">
            <span>Şifre (en az 6 karakter)</span>
            <input
              type="password"
              required
              minLength={6}
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              className="w-full rounded-xl bg-[#F4EEFF] px-3.5 py-2.5 text-sm font-normal focus:outline-none focus:ring-2 focus:ring-[#9B7BFF]"
            />
          </label>
          <button
            type="submit"
            disabled={busy}
            className="w-full py-3 rounded-xl bg-[#FFD97A] text-[#2D2A4F] text-sm font-semibold hover:brightness-105 transition disabled:opacity-60"
          >
            {busy ? 'Hesap Oluşturuluyor...' : 'Üye Ol ve Katıl'}
          </button>
        </form>
      )}
    </div>
  );
}
