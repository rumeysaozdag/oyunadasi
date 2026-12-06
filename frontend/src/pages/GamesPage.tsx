import { useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import { BookOpen, ChevronDown, ChevronUp, Filter, Sparkles, Users } from 'lucide-react';
import { useAppStore } from '../store/useAppStore';

interface GameRuleSet {
  steps: string[];
  tip: string;
}

const GAME_RULES: Record<string, GameRuleSet> = {
  XOX_ARENA: {
    steps: [
      'İki oyuncu sırayla 3x3 tahtadaki boş karelere kendi sembolünü (X veya O) yerleştirir.',
      'Yatay, dikey veya çapraz olarak 3 sembolü ilk hizalayan oyuncu maçı kazanır.',
      'Tüm kareler dolduğunda kazanan yoksa maç berabere biter ve anında rövanş başlatılabilir.',
    ],
    tip: 'Merkez kareyi kapmak ve aynı anda iki tehdit oluşturmak kazanma şansını ciddi ölçüde artırır.',
  },
  QUIZ_ARENA: {
    steps: [
      'Her turda tüm oyunculara aynı çoktan seçmeli soru gelir ve geri sayım başlar.',
      'Doğru şıkkı ne kadar hızlı işaretlersen o kadar yüksek puan kazanırsın.',
      'Tüm sorular tamamlandığında toplam puanda zirvede olan oyuncu arenanın şampiyonu olur.',
    ],
    tip: 'Soruyu dikkatli oku ama süreyi kaçırma; hız bonusu liderlik tablosunda fark yaratır.',
  },
  DRAW_AND_GUESS: {
    steps: [
      'Her turda bir oyuncu çizer seçilir ve gizli kelimeyi tuvale çizerek anlatmaya çalışır.',
      'Diğer oyuncular çizimi canlı izlerken sohbet alanından doğru kelimeyi tahmin eder.',
      'Kelimeyi ilk bilen yüksek puan alırken, çizer de doğru tahmin edildikçe bonus puan kazanır.',
    ],
    tip: 'Harf veya sayı yazmadan önce belirgin ana hatları çizmek arkadaşlarının tahminini hızlandırır.',
  },
  MEMORY_DUEL: {
    steps: [
      'Oyuncular sırayla kapalı kartlardan ikisini açarak aynı simgeleri eşleştirmeye çalışır.',
      'Doğru eşleşme yapan oyuncu puan kazanır ve sırasını koruyarak bir hamle daha yapar.',
      'Tüm çiftler açıldığında en yüksek puana sahip oyuncu hafıza düellosunu kazanır.',
    ],
    tip: 'Rakiplerinin açıp kapattığı kartların konumlarını aklında tutmak en büyük avantajdır.',
  },
  CONNECT_FOUR: {
    steps: [
      'İki oyuncu 6 satır x 7 sütunluk tahtada sırayla bir sütun seçip diskini bırakır.',
      'Bırakılan disk yerçekimiyle seçilen sütundaki en alttaki boş göze yerleşir.',
      'Yatay, dikey veya çapraz olarak 4 diskini ilk hizalayan oyuncu +120 puanla kazanır; tahta tamamen dolarsa maç berabere (+45 puan) biter.',
    ],
    tip: 'Orta sütunu kontrol etmek hem kendi dörtlünü kurmanı hem rakibin çapraz hamlelerini kesmeni kolaylaştırır.',
  },
};

interface UpcomingGame {
  name: string;
  emoji: string;
  category: string;
  players: string;
  description: string;
  badgeBg: string;
}

const UPCOMING_GAMES: UpcomingGame[] = [
  {
    name: 'Ludo',
    emoji: '🎲',
    category: 'Klasik Masa',
    players: '2-4 Oyuncu',
    description: 'Zarı at, piyonlarını güvenle eve ulaştır ve rakiplerini başlangıca gönder!',
    badgeBg: '#FFD97A',
  },
  {
    name: 'Kart Savaşı',
    emoji: '🃏',
    category: 'Kart & Strateji',
    players: '2-4 Oyuncu',
    description: 'Renk ve sayı eşleştir, özel aksiyon kartlarıyla elini ilk bitiren sen ol.',
    badgeBg: '#FFB8C8',
  },
  {
    name: 'Yılanlar ve Merdivenler',
    emoji: '🪜',
    category: 'Şans & Masa',
    players: '2-4 Oyuncu',
    description: 'Merdivenlerden hızla tırman, yılanlardan kaç ve 100. kareye ilk ulaş!',
    badgeBg: '#A7F3D0',
  },
  {
    name: 'Anlat Bakalım',
    emoji: '🗣️',
    category: 'Parti',
    players: '2-6 Oyuncu',
    description: 'Yasaklı kelimelere takılmadan takımına en çok kavramı süre dolmadan anlat.',
    badgeBg: '#E2D6FF',
  },
  {
    name: 'Refleks Savaşı',
    emoji: '⚡',
    category: 'Hız & Refleks',
    players: '2-4 Oyuncu',
    description: 'Sinyal yandığı anda en hızlı tepkiyi ver, milisaniyelerle düelloyu kazan!',
    badgeBg: '#FFD97A',
  },
  {
    name: 'Kelime Zinciri',
    emoji: '🔤',
    category: 'Kelime',
    players: '2-6 Oyuncu',
    description: 'Önceki kelimenin son harfiyle yeni kelime türet, süre dolmadan zinciri sürdür.',
    badgeBg: '#BAE6FD',
  },
  {
    name: 'Doğruluk mu Cesaret mi?',
    emoji: '🎭',
    category: 'Sosyal Parti',
    players: '2-8 Oyuncu',
    description: 'Eğlenceli ada kartlarıyla arkadaş grubuna neşeli sorular ve meydan okumalar.',
    badgeBg: '#FFB8C8',
  },
  {
    name: 'Şarkıyı Bil',
    emoji: '🎵',
    category: 'Müzik',
    players: '2-6 Oyuncu',
    description: 'Kısa melodi ipuçlarından şarkıyı ve sanatçıyı herkesten önce tahmin et!',
    badgeBg: '#E2D6FF',
  },
  {
    name: 'Gizli Hain',
    emoji: '🕵️',
    category: 'Sosyal Çıkarım',
    players: '4-8 Oyuncu',
    description: 'Adadaki görevleri tamamla, tartışma turlarında ipuçlarını topla ve haini bul!',
    badgeBg: '#A7F3D0',
  },
];

export function GamesPage() {
  const { games, gamesFromApi } = useAppStore();
  const [selectedCategory, setSelectedCategory] = useState<string>('Tümü');
  const [playerFilter, setPlayerFilter] = useState<string>('Tümü');
  const [expandedRules, setExpandedRules] = useState<Record<string, boolean>>({});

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

  const toggleRules = (code: string) => {
    setExpandedRules((prev) => ({ ...prev, [code]: !prev[code] }));
  };

  return (
    <div className="space-y-8">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold">Oyunlar Kataloğu</h1>
          <p className="text-sm text-[#2D2A4F]/70">
            Modüler mini oyun arşivi (
            {gamesFromApi ? 'Canlı sunucu kataloğu' : 'yerel önizleme verisi'})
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

      {/* Oynanabilir Oyun Kartları */}
      <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
        {filteredGames.map((game) => {
          const rules = GAME_RULES[game.code];
          const isOpen = Boolean(expandedRules[game.code]);

          return (
            <article key={game.code} className="island-card p-6 flex flex-col justify-between gap-4">
              <div className="space-y-3">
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

                {rules && (
                  <div className="pt-1">
                    <button
                      type="button"
                      onClick={() => toggleRules(game.code)}
                      aria-expanded={isOpen}
                      className="inline-flex items-center gap-1.5 text-xs font-semibold text-[#7C5CE6] hover:text-[#5B3FD1] transition cursor-pointer"
                    >
                      <BookOpen className="w-3.5 h-3.5" />
                      <span>Nasıl Oynanır?</span>
                      {isOpen ? (
                        <ChevronUp className="w-3.5 h-3.5" />
                      ) : (
                        <ChevronDown className="w-3.5 h-3.5" />
                      )}
                    </button>

                    {isOpen && (
                      <div className="mt-2.5 rounded-2xl bg-[#F4EEFF]/80 border border-[#9B7BFF]/20 p-3.5 space-y-2 text-xs text-[#2D2A4F]/85">
                        <ul className="space-y-1.5 list-disc pl-4">
                          {rules.steps.map((step, index) => (
                            <li key={index} className="leading-relaxed">
                              {step}
                            </li>
                          ))}
                        </ul>
                        <p className="pt-1.5 border-t border-[#9B7BFF]/15 text-[11px] font-medium text-[#5B4BB7]">
                          İpucu: {rules.tip}
                        </p>
                      </div>
                    )}
                  </div>
                )}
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
          );
        })}
      </div>

      {/* Yakında Adaya Gelecek Oyunlar */}
      <section className="space-y-4 pt-2">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <div className="flex items-center gap-2">
            <div className="w-9 h-9 rounded-2xl bg-[#FFD97A]/70 flex items-center justify-center">
              <Sparkles className="w-5 h-5 text-[#2D2A4F]" />
            </div>
            <div>
              <h2 className="text-xl font-bold">Yakında Adaya Gelecek Oyunlar</h2>
              <p className="text-xs text-[#2D2A4F]/70">
                Yol haritamızdaki yeni çok oyunculu mini oyunlar çok yakında OyunAdası&apos;nda!
              </p>
            </div>
          </div>
          <span className="px-3 py-1 rounded-full bg-[#E9DFFF] text-[#5B4BB7] text-xs font-bold">
            {UPCOMING_GAMES.length} Yeni Oyun Planlandı
          </span>
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-4">
          {UPCOMING_GAMES.map((upcoming) => (
            <article
              key={upcoming.name}
              className="island-card p-5 flex flex-col justify-between gap-3 bg-white/75 border-dashed border-[#9B7BFF]/25"
            >
              <div className="space-y-2">
                <div className="flex items-center justify-between gap-2">
                  <span className="text-2xl leading-none" aria-hidden="true">
                    {upcoming.emoji}
                  </span>
                  <span
                    className="px-2.5 py-1 rounded-full text-[11px] font-bold text-[#2D2A4F]"
                    style={{ backgroundColor: upcoming.badgeBg }}
                  >
                    Yakında
                  </span>
                </div>
                <h3 className="text-base font-bold text-[#2D2A4F]">{upcoming.name}</h3>
                <p className="text-xs text-[#2D2A4F]/70 leading-relaxed">
                  {upcoming.description}
                </p>
              </div>

              <div className="flex items-center justify-between pt-2 border-t border-[#9B7BFF]/10 text-[11px] font-medium text-[#2D2A4F]/65">
                <span>{upcoming.category}</span>
                <span>{upcoming.players}</span>
              </div>
            </article>
          ))}
        </div>
      </section>
    </div>
  );
}
