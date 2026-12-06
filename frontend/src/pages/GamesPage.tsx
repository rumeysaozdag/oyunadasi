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
  LUDO: {
    steps: [
      'Her oyuncunun başlangıç alanında 2 piyonu vardır; piyonunu 28 karelik ada parkuruna çıkarmak için 6 atmalısın.',
      'Zar attıktan sonra ilerletebileceğin piyonu seç; 6 attığında ekstra tur hakkı kazanırsın.',
      'Rakibinin piyonunun bulunduğu kareye inersen onu başlangıca gönderir (+30 bonus), iki piyonunu da eve ulaştıran ilk oyuncu şampiyon olur.',
    ],
    tip: 'İki piyonunu aynı anda parkura çıkarmak hem hamle esnekliği sağlar hem de yakalanma riskini dağıtır.',
  },
  CARD_WAR: {
    steps: [
      'Her oyuncu 5 pastel kartla başlar; sıran geldiğinde ortadaki kartla aynı renk veya aynı değerde bir kart oyna.',
      'PAS kartı bir sonraki oyuncunun sırasını atlatır, +2 kartı ise sonraki oyuncuya 2 kart çektirip turunu geçer.',
      'Oynayabileceğin kart yoksa desteden kart çek; elindeki tüm kartları ilk bitiren oyuncu oyunu kazanır.',
    ],
    tip: 'Aksiyon kartlarını (PAS ve +2) rakiplerinin elinde 1-2 kart kaldığı kritik anlara saklamak büyük fark yaratır.',
  },
  SNAKES_LADDERS: {
    steps: [
      'Oyuncular 0. kareden başlar ve sırayla zar atarak 50 karelik ada parkurunda ilerler.',
      'Merdiven başına denk gelirsen hızla yukarı tırmanıp +15 bonus puan kazanırsın; yılan başına inersen kuyruğuna geri kayarsın.',
      '50. kareye ilk ulaşan oyuncu yarışı +130 puanla kazanır.',
    ],
    tip: 'Merdivenlerin olduğu kareler seni bir anda öne geçirir; geride kalsan bile tek bir tırmanışla liderliği kapabilirsin.',
  },
  DESCRIBE_IT: {
    steps: [
      'Her turda bir oyuncu anlatıcı olur ve yalnızca kendisine görünen gizli kelimeyi ipuçlarıyla anlatır.',
      'Anlatıcı gizli kelimeyi ve karttaki yasaklı kelimeleri ipucunda kullanamaz; sunucu bunu anında kontrol eder.',
      'Diğer oyuncular kelimeyi tahmin eder; doğru bilen +110, anlatıcı +50 puan kazanır ve tur sonraki oyuncuya geçer.',
    ],
    tip: 'Yasaklı kelimelere yaklaşmadan çağrışım yapan kısa ve net ipuçları vermek tahmin hızını artırır.',
  },
  REFLEX_DUEL: {
    steps: [
      '5 turluk düelloda tüm oyuncular aynı anda bekler; kırmızı/sarı ekranda ışık yeşile dönene kadar sakın basma.',
      'Yeşil sinyal yanar yanmaz en hızlı basan oyuncu +100 puan kazanır; 2. olan +60, diğerleri +30 puan alır.',
      'Işık yeşile dönmeden basarsan erken basma cezası (-20 puan) alırsın; 5 tur sonunda en yüksek puanlı oyuncu kazanır.',
    ],
    tip: 'Gecikme süresi her turda rastgele değişir; ritmi tahmin etmeye çalışmak yerine renk değişimine odaklan.',
  },
  WORD_CHAIN: {
    steps: [
      'Oyun rastgele bir Türkçe ada kelimesiyle başlar; sırası gelen oyuncu önceki kelimenin son harfiyle başlayan yeni bir kelime yazar.',
      'Kelimeler en az 3 harfli olmalı ve daha önce zincirde kullanılmamış olmalıdır; kelime uzadıkça aldığın puan artar.',
      'Kelime bulamazsan pas geçebilirsin (-10 puan); 8 kelimelik zincir tamamlandığında en yüksek puanı toplayan kazanır.',
    ],
    tip: 'Daha uzun ve yaratıcı kelimeler yazmak harf başına ekstra puan kazandırarak liderliği getirir.',
  },
  TRUTH_OR_DARE: {
    steps: [
      'Sırası gelen oyuncu Doğruluk mu yoksa Cesaret mi seçeceğine karar verir ve ekrana gelen görevi yanıtlar (+40 puan).',
      'İstersen görevi pas geçip sırayı devredebilirsin; yanıtını tamamladığında diğer oyuncular oylama aşamasına geçer.',
      'Arkadaşlarından gelen her "Harika!" oyu +15 bonus puan kazandırır; tüm turlar bittiğinde en yüksek puanlı oyuncu kazanır.',
    ],
    tip: 'Yaratıcı ve esprili yanıtlar arkadaşlarından tam oy alarak bonus puanları toplamanı sağlar.',
  },
  GUESS_SONG: {
    steps: [
      '5 tur boyunca her şarkı için sanatçı/dönem ipucu ve kısa melodi çalma seçeneği sunulur.',
      '15 saniyelik süre dolmadan 4 şıktan doğru şarkıyı seç; ne kadar hızlı doğru bilirsen o kadar çok hız bonusu kazanırsın.',
      'Tur sonunda doğru yanıt açıklanır ve 5 tur tamamlandığında zirvedeki müzik ustası kazanır.',
    ],
    tip: 'Melodi çal butonunu dinleyip sanatçı ipucuyla birleştirmek şıklar arasında hızla karar vermeni sağlar.',
  },
  SECRET_TRAITOR: {
    steps: [
      'Oyun başında rastgele bir oyuncu Gizli Hain seçilir; diğer oyuncular gizli ada mekanını görürken hain mekanı bilmez.',
      'İpucu turunda herkes tek bir kısa ipucu yazar: ada sakinleri mekanı açık etmeden birbirini tanımalı, hain ise fark edilmemelidir.',
      'Oylama turunda herkes şüphelendiği kişiye oy verir; hain yakalanırsa ada sakinleri, kaçarsa hain +150 puanla kazanır.',
    ],
    tip: 'Ada sakiniysen ipucun çok açık olursa hain mekanı tahmin edebilir; çok kapalı olursa sen şüphe çekebilirsin.',
  },
  BATTLESHIP: {
    steps: [
      '6x6 ada denizinde her oyuncunun 3 gemisi (toplam 7 hücre) rastgele ve gizli şekilde yerleştirilir.',
      'Sıran geldiğinde Rakip Denizi ızgarasından bir hücreye ateş et; isabet ettirirsen +25 puan alır ve bir atış hakkı daha kazanırsın.',
      'Iskaladığında sıra rakibe geçer; rakibin tüm 7 gemi hücresini ilk batıran oyuncu +140 zafer bonusuyla kazanır.',
    ],
    tip: 'Bir gemiye isabet ettirdiğinde geminin devamını bulmak için hemen yatay veya dikey komşu karelere ateş et.',
  },
  WORDLE_DUEL: {
    steps: [
      'Tüm oyuncular aynı 5 harfli gizli Türkçe kelimeyi en fazla 6 denemede eş zamanlı olarak bulmaya çalışır.',
      'Her tahminde doğru yerdeki harfler yeşil, kelimede olup yeri yanlış harfler sarı, kelimede olmayan harfler gri görünür.',
      'Kelimeyi ilk çözen en yüksek hız ve az deneme bonusunu alır; herkes tamamladığında en yüksek puanlı oyuncu kazanır.',
    ],
    tip: 'İlk iki tahminde sık kullanılan sesli ve sessiz harfleri taramak gizli kelimeyi hızla daraltır.',
  },
  EMOJI_GUESS: {
    steps: [
      '5 tur boyunca ekrana gelen emoji dizisinden ünlü film, dizi veya masalı 15 saniye içinde tahmin et.',
      '4 şıktan doğru olanı ne kadar erken seçersen o kadar fazla hız bonusu puanı kazanırsın.',
      'Tüm oyuncular yanıtladığında doğru cevap açıklanır ve 5 tur sonunda en yüksek puanı toplayan şampiyon olur.',
    ],
    tip: 'Emojileri tek tek değil bir hikâye sırası gibi okuyarak doğru şıkkı saniyeler içinde yakalayabilirsin.',
  },
  RPS_BLITZ: {
    steps: [
      '5 turluk gizli kapışmada tüm oyuncular aynı anda Taş, Kağıt veya Makas seçimini kilitler.',
      'İstersen seçiminden önce "2x Blöf Riski" anahtarını açabilirsin: en az bir rakibi yenersen galibiyet puanın ikiye katlanır, kazanamazsan -20 blöf cezası alırsın.',
      'Herkes seçimini kilitlediğinde hamleler açılır, puanlar hesaplanır ve 5 tur sonunda zirvedeki oyuncu kazanır.',
    ],
    tip: 'Rakiplerinin önceki tur eğilimlerini takip edip emin olduğun turlarda 2x blöf riskini açmak büyük fark yaratır.',
  },
  HOT_POTATO: {
    steps: [
      'Her oyuncu 3 canla başlar; bomba elindeyken ekrandaki 2 harfli heceyi içeren, daha önce kullanılmamış en az 3 harfli bir Türkçe kelime yazıp pasla.',
      'Her geçerli pas +25 puan kazandırır ve bombayı sıradaki oyuncuya gönderir; ancak fitilin ne zaman patlayacağı gizlidir!',
      'Bomba elinde patlayan oyuncu 1 can kaybeder; son ayakta kalan veya turlar sonunda en yüksek puana ulaşan oyuncu kazanır.',
    ],
    tip: 'Sıra sana gelmeden önce ekrandaki heceye bakıp aklında birkaç kelime hazırlamak panik anında can kurtarır.',
  },
};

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

      {/* Tüm Ada Oyunları Yayında Kutlama Bandı */}
      <section className="island-card p-6 bg-gradient-to-r from-[#FFF7DF] via-[#F4EEFF] to-[#E6FFF4] flex flex-col sm:flex-row items-center justify-between gap-4">
        <div className="flex items-center gap-3.5">
          <div className="w-11 h-11 rounded-2xl bg-[#FFD97A] flex items-center justify-center shrink-0">
            <Sparkles className="w-5 h-5 text-[#2D2A4F]" />
          </div>
          <div>
            <h2 className="text-lg font-bold text-[#2D2A4F]">
              OyunAdası&apos;nda 19 Mini Oyunun Tamamı Canlı!
            </h2>
            <p className="text-xs text-[#2D2A4F]/75 leading-relaxed">
              Strateji, masa, kart, kelime, hız, eğlence, blöf, müzik, parti ve sosyal çıkarım kategorilerindeki tüm oyunlar hemen oynanabilir. Bir oyun seç, odanı aç ve arkadaşlarını davet et!
            </p>
          </div>
        </div>
        <span className="px-3.5 py-1.5 rounded-full bg-[#A7F3D0] text-[#2D2A4F] text-xs font-bold shrink-0">
          {games.length} Aktif Oyun
        </span>
      </section>
    </div>
  );
}
