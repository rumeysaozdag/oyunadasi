import { useCallback, useEffect, useState } from 'react';
import { Crown, Medal, RefreshCw, Trophy } from 'lucide-react';
import { AvatarBadge } from '../components/AvatarBadge';
import { fetchLeaderboard } from '../services/api';
import type { LeaderboardEntry } from '../types/game';

export function LeaderboardPage() {
  const [period, setPeriod] = useState<'weekly' | 'overall'>('weekly');
  const [entries, setEntries] = useState<LeaderboardEntry[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const loadData = useCallback(async (selectedPeriod: 'weekly' | 'overall') => {
    setLoading(true);
    setError(null);
    try {
      const data = await fetchLeaderboard(selectedPeriod, 20);
      setEntries(data);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Liderlik tablosu yüklenemedi.');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void loadData(period);
  }, [period, loadData]);

  const podium = entries.slice(0, 3);

  return (
    <div className="max-w-4xl mx-auto space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold flex items-center gap-2">
            <Trophy className="w-6 h-6 text-[#9B7BFF]" />
            Liderlik Tablosu
          </h1>
          <p className="text-sm text-[#2D2A4F]/70">
            Ada şampiyonları haftalık ve genel sıralamada yarışıyor
          </p>
        </div>

        <div className="flex items-center gap-2">
          <div className="inline-flex p-1 rounded-2xl bg-white/90 border border-[#9B7BFF]/15">
            <button
              type="button"
              onClick={() => setPeriod('weekly')}
              className={`px-3.5 py-1.5 rounded-xl text-xs font-semibold transition ${
                period === 'weekly'
                  ? 'bg-[#9B7BFF] text-white'
                  : 'text-[#2D2A4F]/75 hover:bg-[#F4EEFF]'
              }`}
            >
              Haftalık
            </button>
            <button
              type="button"
              onClick={() => setPeriod('overall')}
              className={`px-3.5 py-1.5 rounded-xl text-xs font-semibold transition ${
                period === 'overall'
                  ? 'bg-[#9B7BFF] text-white'
                  : 'text-[#2D2A4F]/75 hover:bg-[#F4EEFF]'
              }`}
            >
              Genel
            </button>
          </div>

          <button
            type="button"
            onClick={() => void loadData(period)}
            className="p-2 rounded-xl bg-white border border-[#9B7BFF]/15 hover:bg-[#F4EEFF] transition"
            title="Sıralamayı Yenile"
          >
            <RefreshCw className={`w-4 h-4 text-[#9B7BFF] ${loading ? 'animate-spin' : ''}`} />
          </button>
        </div>
      </div>

      {error && (
        <div className="rounded-2xl bg-[#FFB8C8]/45 border border-[#FFB8C8] px-4 py-3 text-xs font-semibold">
          {error}
        </div>
      )}

      {!loading && entries.length === 0 ? (
        <div className="island-card p-6 text-sm text-[#2D2A4F]/75">
          {period === 'weekly'
            ? 'Bu hafta henüz tamamlanmış maç yok. İlk maçı oynayarak haftalık liderliğe adını yazdır!'
            : 'Henüz tamamlanmış çok oyunculu maç bulunmuyor. İlk maçlar oynandığında en yüksek skorlar burada görünecek.'}
        </div>
      ) : (
        <>
          {/* İlk 3 Oyuncu Podyumu */}
          {podium.length > 0 && (
            <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
              {podium.map((player) => {
                const bg =
                  player.rank === 1
                    ? 'from-[#FFF3C4] to-[#FFFFFF] border-[#FFD97A]'
                    : player.rank === 2
                      ? 'from-[#EAE0FF] to-[#FFFFFF] border-[#9B7BFF]/35'
                      : 'from-[#FFE4EC] to-[#FFFFFF] border-[#FFB8C8]';
                return (
                  <div
                    key={player.userId}
                    className={`rounded-3xl bg-gradient-to-b ${bg} border-2 p-5 flex items-center gap-3.5 shadow-sm`}
                  >
                    <div className="relative">
                      <AvatarBadge avatarId={player.avatarId} size="lg" />
                      <span className="absolute -top-2 -right-2 w-7 h-7 rounded-full bg-[#2D2A4F] text-white text-xs font-bold flex items-center justify-center shadow-xs">
                        #{player.rank}
                      </span>
                    </div>
                    <div className="min-w-0">
                      <div className="flex items-center gap-1.5">
                        {player.rank === 1 ? (
                          <Crown className="w-4 h-4 text-amber-500 shrink-0" />
                        ) : (
                          <Medal className="w-4 h-4 text-[#9B7BFF] shrink-0" />
                        )}
                        <h2 className="font-bold text-sm truncate">{player.username}</h2>
                      </div>
                      <p className="text-lg font-bold text-[#9B7BFF]">{player.totalScore} puan</p>
                      <p className="text-[11px] text-[#2D2A4F]/65">
                        {player.gamesWon}/{player.gamesPlayed} galibiyet (%{player.winRate})
                      </p>
                    </div>
                  </div>
                );
              })}
            </div>
          )}

          {/* Tam Sıralama Tablosu */}
          <div className="island-card overflow-hidden">
            <div className="overflow-x-auto">
              <table className="w-full text-left text-xs sm:text-sm">
                <thead className="bg-[#F4EEFF] text-[#2D2A4F]/75 text-xs uppercase">
                  <tr>
                    <th className="py-3 px-4">Sıra</th>
                    <th className="py-3 px-4">Oyuncu</th>
                    <th className="py-3 px-4 text-center">Maç</th>
                    <th className="py-3 px-4 text-center">Galibiyet</th>
                    <th className="py-3 px-4 text-center">Oran</th>
                    <th className="py-3 px-4 text-right">Toplam Puan</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-[#9B7BFF]/10">
                  {entries.map((row) => (
                    <tr key={row.userId} className="hover:bg-[#F4EEFF]/45 transition-colors">
                      <td className="py-3 px-4 font-bold text-[#9B7BFF]">#{row.rank}</td>
                      <td className="py-3 px-4">
                        <div className="flex items-center gap-2.5">
                          <AvatarBadge avatarId={row.avatarId} size="sm" />
                          <span className="font-semibold">{row.username}</span>
                        </div>
                      </td>
                      <td className="py-3 px-4 text-center">{row.gamesPlayed}</td>
                      <td className="py-3 px-4 text-center">{row.gamesWon}</td>
                      <td className="py-3 px-4 text-center">%{row.winRate}</td>
                      <td className="py-3 px-4 text-right font-bold">{row.totalScore}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>
        </>
      )}
    </div>
  );
}
