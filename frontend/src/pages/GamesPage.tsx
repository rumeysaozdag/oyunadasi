import { useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import { Filter, Users } from 'lucide-react';
import { useAppStore } from '../store/useAppStore';

export function GamesPage() {
  const { games, gamesFromApi } = useAppStore();
  const [selectedCategory, setSelectedCategory] = useState<string>('Tümü');
  const [playerFilter, setPlayerFilter] = useState<string>('Tümü');

  const categories = useMemo(
    () => ['Tümü', ...Array.from(new Set(games.map((g) => g.category)))],
    [games]
  );

  const filteredGames = useMemo(() => {
    return games.filter((game) => {
      const catMatch = selectedCategory === 'Tümü' || game.category === selectedCategory;
      const playerMatch =
        playerFilter === 'Tümü' ||
        (playerFilter === '2' && game.maxPlayers === 2) ||
        (playerFilter === '2-4' && game.maxPlayers >= 4);
      return catMatch && playerMatch;
    });
  }, [games, selectedCategory, playerFilter]);

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold">Oyunlar Kataloğu</h1>
          <p className="text-sm text-[#2D2A4F]/70">
            Modüler mini oyun arşivi ({gamesFromApi ? 'PostgreSQL API üzerinden yüklendi' : 'yerel önizleme verisi'})
          </p>
        </div>
      </div>

      {/* Filtreler */}
      <div className="island-card p-4 flex flex-wrap items-center gap-4">
        <div className="flex items-center gap-2 flex-wrap">
          <Filter className="w-4 h-4 text-[#9B7BFF]" />
          {categories.map((cat) => (
            <button
              key={cat}
              type="button"
              onClick={() => setSelectedCategory(cat)}
              className={`px-3 py-1.5 rounded-xl text-xs font-semibold transition ${
                selectedCategory === cat
                  ? 'bg-[#9B7BFF] text-white'
                  : 'bg-[#F4EEFF] text-[#2D2A4F] hover:bg-[#E7DCFF]'
              }`}
            >
              {cat}
            </button>
          ))}
        </div>

        <div className="flex items-center gap-2 ml-auto">
          <Users className="w-4 h-4 text-[#9B7BFF]" />
          <select
            value={playerFilter}
            onChange={(e) => setPlayerFilter(e.target.value)}
            className="rounded-xl bg-[#F4EEFF] px-3 py-1.5 text-xs font-semibold text-[#2D2A4F] focus:outline-none"
          >
            <option value="Tümü">Tüm Oyuncu Sayıları</option>
            <option value="2">2 Kişilik</option>
            <option value="2-4">2-4 Kişilik</option>
          </select>
        </div>
      </div>

      {/* Oyun Kartları */}
      <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
        {filteredGames.map((game) => (
          <article key={game.code} className="island-card p-6 flex flex-col justify-between gap-4">
            <div className="space-y-2">
              <div className="flex items-center justify-between">
                <span
                  className="px-3 py-1 rounded-full text-xs font-semibold"
                  style={{ backgroundColor: game.themeColor }}
                >
                  {game.category}
                </span>
                <span className="text-xs font-medium text-[#2D2A4F]/70">
                  {game.minPlayers}-{game.maxPlayers} Oyuncu
                </span>
              </div>
              <h2 className="text-xl font-bold">{game.name}</h2>
              <p className="text-sm text-[#2D2A4F]/75 leading-relaxed">{game.description}</p>
            </div>

            <div className="flex items-center justify-between pt-2">
              <code className="text-[11px] px-2.5 py-1 rounded-lg bg-[#F4EEFF] text-[#2D2A4F]/70">
                {game.code}
              </code>
              <Link
                to={`/oda?game=${game.code}`}
                className="px-4 py-2 rounded-xl bg-[#9B7BFF] text-white text-xs font-semibold hover:brightness-105 transition"
              >
                Oda Oluştur
              </Link>
            </div>
          </article>
        ))}
      </div>
    </div>
  );
}
