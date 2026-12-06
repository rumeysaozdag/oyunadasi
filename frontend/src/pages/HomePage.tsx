import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { ArrowRight, PlusCircle, Sparkles, Trophy, Users } from 'lucide-react';
import { AvatarBadge } from '../components/AvatarBadge';
import { fetchLeaderboard } from '../services/api';
import { useAppStore } from '../store/useAppStore';
import type { LeaderboardEntry } from '../types/game';

export function HomePage() {
  const { games, health } = useAppStore();
  const [topPlayers, setTopPlayers] = useState<LeaderboardEntry[]>([]);

  useEffect(() => {
    let active = true;
    async function loadPreview() {
      try {
        const weekly = await fetchLeaderboard('weekly', 5);
        if (!active) return;
        if (weekly.length > 0) {
          setTopPlayers(weekly);
          return;
        }
        const overall = await fetchLeaderboard('overall', 5);
        if (active) {
          setTopPlayers(overall);
        }
      } catch {
        // Önizleme isteği başarısız olursa boş kalır
      }
    }
    void loadPreview();
    return () => {
      active = false;
    };
  }, []);

  return (
    <div className="space-y-8">
      {/* Hero alanı */}
      <section className="relative overflow-hidden rounded-3xl bg-gradient-to-br from-[#9B7BFF] via-[#B49AFF] to-[#FFB8C8] p-6 sm:p-10 text-white shadow-lg">
        <div className="max-w-2xl space-y-4">
          <span className="inline-flex items-center gap-1.5 px-3 py-1 rounded-full bg-white/20 backdrop-blur-sm text-xs font-semibold">
            <Sparkles className="w-3.5 h-3.5 text-[#FFD97A]" />
            Bir ada, sınırsız oyun, birlikte eğlence!
          </span>
          <h1 className="text-3xl sm:text-4xl font-bold leading-tight">
            Arkadaşlarını Topla, Tarayıcıdan Anında Oyna
          </h1>
          <p className="text-sm sm:text-base text-white/90 leading-relaxed">
            Uygulama indirmeden 2-4 kişilik özel odalar kur, davet bağlantısını paylaş ve
            gerçek zamanlı mini oyunlarda yarış.
          </p>
          <div className="flex flex-wrap gap-3 pt-2">
            <Link
              to="/oda"
              className="inline-flex items-center gap-2 px-5 py-3 rounded-2xl bg-[#FFD97A] text-[#2D2A4F] font-semibold text-sm shadow-sm hover:brightness-105 transition"
            >
              <PlusCircle className="w-4 h-4" />
              Oda Oluştur
            </Link>
            <Link
              to="/oda?mode=join"
              className="inline-flex items-center gap-2 px-5 py-3 rounded-2xl bg-white/20 hover:bg-white/30 text-white font-semibold text-sm backdrop-blur-sm transition"
            >
              <Users className="w-4 h-4" />
              Odaya Katıl
            </Link>
          </div>
        </div>
      </section>

      {/* Popüler İlk Sürüm Oyunları */}
      <section className="space-y-4">
        <div className="flex items-center justify-between">
          <div>
            <h2 className="text-xl font-bold text-[#2D2A4F]">Popüler Oyunlar</h2>
            <p className="text-sm text-[#2D2A4F]/70">
              Hemen oynayabileceğin {games.length} canlı ada oyunu
            </p>
          </div>
          <Link
            to="/oyunlar"
            className="inline-flex items-center gap-1 text-sm font-semibold text-[#9B7BFF] hover:underline"
          >
            Tümünü Gör
            <ArrowRight className="w-4 h-4" />
          </Link>
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
          {games.map((game) => (
            <article
              key={game.code}
              className="island-card p-5 flex flex-col justify-between gap-4 hover:-translate-y-0.5 transition-transform"
            >
              <div className="space-y-2.5">
                <div className="flex items-center justify-between">
                  <span
                    className="px-2.5 py-1 rounded-full text-xs font-semibold text-[#2D2A4F]"
                    style={{ backgroundColor: game.themeColor }}
                  >
                    {game.category}
                  </span>
                  <span className="text-xs font-medium text-[#2D2A4F]/65">
                    {game.minPlayers === game.maxPlayers
                      ? `${game.minPlayers} Kişi`
                      : `${game.minPlayers}-${game.maxPlayers} Kişi`}
                  </span>
                </div>
                <h3 className="text-lg font-bold text-[#2D2A4F]">{game.name}</h3>
                <p className="text-xs leading-relaxed text-[#2D2A4F]/75">{game.description}</p>
              </div>

              <Link
                to={`/oda?game=${game.code}`}
                className="inline-flex items-center justify-center gap-1.5 w-full py-2.5 rounded-xl bg-[#F4EEFF] hover:bg-[#9B7BFF] hover:text-white text-[#2D2A4F] text-xs font-semibold transition-colors"
              >
                Oda Kur
                <ArrowRight className="w-3.5 h-3.5" />
              </Link>
            </article>
          ))}
        </div>
      </section>

      {/* Kısa Liderlik Özeti & Platform Durumu */}
      <section className="grid grid-cols-1 md:grid-cols-2 gap-4">
        <div className="island-card p-5 space-y-3">
          <div className="flex items-center justify-between">
            <h2 className="text-base font-bold flex items-center gap-2">
              <Trophy className="w-4 h-4 text-[#9B7BFF]" />
              Haftalık Liderlik Önizlemesi
            </h2>
            <Link to="/liderlik" className="text-xs font-semibold text-[#9B7BFF] hover:underline">
              Tam Liste
            </Link>
          </div>
          {topPlayers.length === 0 ? (
            <p className="text-xs text-[#2D2A4F]/70">
              Henüz tamamlanan maç bulunmuyor. İlk oyunu tamamlayarak sıralamada yerini al!
            </p>
          ) : (
            <div className="space-y-2">
              {topPlayers.map((entry) => (
                <div
                  key={entry.userId}
                  className="flex items-center justify-between gap-2 px-3 py-2 rounded-xl bg-[#F4EEFF]/70 text-xs"
                >
                  <div className="flex items-center gap-2 min-w-0">
                    <span className="font-bold text-[#9B7BFF] w-5">#{entry.rank}</span>
                    <AvatarBadge avatarId={entry.avatarId} size="sm" />
                    <span className="font-semibold truncate">{entry.username}</span>
                  </div>
                  <span className="font-bold text-[#2D2A4F] shrink-0">
                    {entry.totalScore} puan
                  </span>
                </div>
              ))}
            </div>
          )}
        </div>

        <div className="island-card p-5 space-y-2">
          <h2 className="text-base font-bold">Platform Durumu</h2>
          <div className="grid grid-cols-3 gap-2 text-xs">
            <div className="rounded-xl bg-[#F4EEFF] p-3">
              <span className="block text-[#2D2A4F]/60">API</span>
              <strong className="font-semibold">{health?.status ?? 'BEKLENİYOR'}</strong>
            </div>
            <div className="rounded-xl bg-[#F4EEFF] p-3">
              <span className="block text-[#2D2A4F]/60">Veritabanı</span>
              <strong className="font-semibold">{health?.database ?? 'BEKLENİYOR'}</strong>
            </div>
            <div className="rounded-xl bg-[#F4EEFF] p-3">
              <span className="block text-[#2D2A4F]/60">Redis</span>
              <strong className="font-semibold">{health?.redis ?? 'BEKLENİYOR'}</strong>
            </div>
          </div>
        </div>
      </section>
    </div>
  );
}
