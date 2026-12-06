import { NavLink, Outlet } from 'react-router-dom';
import { Gamepad2, Home, LogOut, Trophy, User, Users } from 'lucide-react';
import { IslandLogo } from './IslandLogo';
import { AvatarBadge } from './AvatarBadge';
import { NotificationToast } from './NotificationToast';
import { useAppStore } from '../store/useAppStore';

const navItems = [
  { to: '/', label: 'Ana Sayfa', icon: Home },
  { to: '/oyunlar', label: 'Oyunlar', icon: Gamepad2 },
  { to: '/oda', label: 'Oyun Odası', icon: Users },
  { to: '/liderlik', label: 'Liderlik', icon: Trophy },
  { to: '/profil', label: 'Profil', icon: User },
];

export function Layout() {
  const { health, user, logout } = useAppStore();
  const isBackendUp = health?.status === 'UP';

  return (
    <div className="min-h-screen flex flex-col bg-gradient-to-b from-[#F4EEFF] via-[#F9F5FF] to-[#FFF6F9] text-[#2D2A4F]">
      <header className="sticky top-0 z-30 backdrop-blur-md bg-white/80 border-b border-[#9B7BFF]/15">
        <div className="max-w-6xl mx-auto px-4 h-16 flex items-center justify-between gap-4">
          <NavLink to="/" className="focus:outline-none">
            <IslandLogo />
          </NavLink>

          <nav className="hidden md:flex items-center gap-1.5">
            {navItems.map((item) => {
              const Icon = item.icon;
              return (
                <NavLink
                  key={item.to}
                  to={item.to}
                  end={item.to === '/'}
                  className={({ isActive }) =>
                    `inline-flex items-center gap-1.5 px-3.5 py-2 rounded-xl text-sm font-medium transition-all ${
                      isActive
                        ? 'bg-[#9B7BFF] text-white shadow-sm'
                        : 'text-[#2D2A4F]/80 hover:bg-[#F4EEFF] hover:text-[#2D2A4F]'
                    }`
                  }
                >
                  <Icon className="w-4 h-4" />
                  {item.label}
                </NavLink>
              );
            })}
          </nav>

          <div className="flex items-center gap-2.5">
            {user ? (
              <div className="flex items-center gap-2">
                <NavLink
                  to="/profil"
                  className="inline-flex items-center gap-2 pr-3 pl-1.5 py-1 rounded-2xl bg-[#F4EEFF] hover:bg-[#EAE0FF] transition"
                >
                  <AvatarBadge avatarId={user.avatarId} size="sm" />
                  <span className="text-xs font-semibold max-w-[110px] truncate">
                    {user.username}
                  </span>
                </NavLink>
                <button
                  type="button"
                  onClick={logout}
                  title="Çıkış Yap"
                  className="p-2 rounded-xl text-[#2D2A4F]/70 hover:bg-[#FFB8C8]/40 hover:text-[#2D2A4F] transition"
                >
                  <LogOut className="w-4 h-4" />
                </button>
              </div>
            ) : (
              <NavLink
                to="/profil"
                className="px-3.5 py-1.5 rounded-xl bg-[#9B7BFF] text-white text-xs font-semibold hover:brightness-105 transition"
              >
                Giriş Yap
              </NavLink>
            )}

            <span
              className={`hidden sm:inline-flex items-center gap-1.5 px-3 py-1 rounded-full text-xs font-semibold ${
                isBackendUp
                  ? 'bg-[#A7F3D0]/70 text-[#2D2A4F]'
                  : 'bg-[#FFD97A]/70 text-[#2D2A4F]'
              }`}
              title="Backend API bağlantı durumu"
            >
              <span
                className={`w-2 h-2 rounded-full ${
                  isBackendUp ? 'bg-emerald-600' : 'bg-amber-600'
                }`}
              />
              {isBackendUp ? 'Sunucu Bağlı' : 'Çevrimdışı'}
            </span>
          </div>
        </div>
      </header>

      <NotificationToast />

      <main className="flex-1 max-w-6xl w-full mx-auto px-4 py-6 pb-24 md:pb-10">
        <Outlet />
      </main>

      {/* Mobil öncelikli alt navigasyon */}
      <nav className="md:hidden fixed bottom-0 inset-x-0 z-30 bg-white/95 backdrop-blur-md border-t border-[#9B7BFF]/15 px-2 py-1.5 flex justify-around">
        {navItems.map((item) => {
          const Icon = item.icon;
          return (
            <NavLink
              key={item.to}
              to={item.to}
              end={item.to === '/'}
              className={({ isActive }) =>
                `flex flex-col items-center gap-0.5 px-2.5 py-1.5 rounded-xl text-[11px] font-medium ${
                  isActive ? 'text-[#9B7BFF] bg-[#F4EEFF]' : 'text-[#2D2A4F]/70'
                }`
              }
            >
              <Icon className="w-4 h-4" />
              <span>{item.label}</span>
            </NavLink>
          );
        })}
      </nav>
    </div>
  );
}
