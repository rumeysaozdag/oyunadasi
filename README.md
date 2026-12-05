# OyunAdası 🏝️🎮

> **Bir ada, sınırsız oyun, birlikte eğlence!**

OyunAdası, kullanıcıların herhangi bir uygulama indirmesine gerek kalmadan web tarayıcıları üzerinden arkadaşlarıyla gerçek zamanlı, çok oyunculu mini oyunlar oynayabileceği sosyal bir web oyun platformudur.

**Depo:** [github.com/rumeysaozdag/oyunadasi](https://github.com/rumeysaozdag/oyunadasi)

---

## İçindekiler

- [Öne Çıkan Özellikler](#öne-çıkan-özellikler)
- [Platformdaki Oyunlar](#platformdaki-oyunlar)
- [Teknoloji Yığını](#teknoloji-yığını)
- [Tasarım ve Renk Paleti](#tasarım-ve-renk-paleti)
- [Sistem Mimarisi ve Klasör Yapısı](#sistem-mimarisi-ve-klasör-yapısı)
- [Temel API ve WebSocket Uç Noktaları](#temel-api-ve-websocket-uç-noktaları)
- [Kurulum ve Çalıştırma](#kurulum-ve-çalıştırma)
- [Kalıcı Sunucuya Yayınlama (Railway.app)](#kalıcı-sunucuya-yayınlama-railwayapp)
- [Testler ve CI](#testler-ve-ci)

---

## Öne Çıkan Özellikler

- **Üyelik ve Misafir Oturumu:** E-posta/şifre ile kayıt & giriş (`BCrypt` + `JWT`) veya tek tıkla misafir kullanıcı olarak oyuna katılma.
- **Profil ve Ada Avatarları:** Kullanıcı adı ve 6 tropikal ada temalı avatar seçeneği, oynanan oyun / galibiyet / toplam puan istatistikleri.
- **Oyun Odası & Davet Bağlantısı:** `SecureRandom` ile üretilen 6 haneli oda kodu, tek tıkla kopyalanabilir davet bağlantısı (`/oda?code=...` ve `/join/:code`), kapasite doluluk kontrolü, hazır durumu ve oda sahibi devri.
- **Gerçek Zamanlı STOMP WebSocket İletişimi:** JWT doğrulamalı STOMP bağlantısı, anlık lobi olayları, canlı emoji/sohbet akışı, bağlantı kopması (`PLAYER_DISCONNECTED`) ve otomatik yeniden bağlanma (`PLAYER_RECONNECTED`).
- **Sunucu Taraflı Oyun Doğrulama:** Tüm hamleler, sıralar, gizli kelimeler ve skorlar backend'de doğrulanır; maç sonrası rövanş (`rematch`) desteklenir.
- **Rekabet ve Sosyal Sistem:** Haftalık ve genel liderlik tablosu, otomatik açılan başarı rozetleri, maç geçmişi, arkadaş ekleme/istek yönetimi ve arkadaşa doğrudan oda daveti.

---

## Platformdaki Oyunlar

### İlk Sürüm (Oynanabilir)

| Oyun | Kod | Oyuncu | Açıklama |
|---|---|---|---|
| **XOX Arena** | `XOX_ARENA` | 2 Kişi | Sıra tabanlı 3×3 strateji düellosu, kazanan çizgi kontrolü ve hızlı rövanş. |
| **Bilgi Arenası** | `QUIZ_ARENA` | 2-4 Kişi | Genel kültür ve farklı kategorilerde 15 saniyelik gerçek zamanlı bilgi yarışı. |
| **Çiz ve Tahmin Et** | `DRAW_AND_GUESS` | 2-4 Kişi | Yalnızca çizen oyuncuya gösterilen kelimeyle canlı HTML5 kanvas çizimi ve hız bazlı tahmin. |
| **Hafıza Düellosu** | `MEMORY_DUEL` | 2-4 Kişi | Sunucu korumalı kart gizliliği, sıra tabanlı eşleştirme, hamle ve skor takibi. |

### İlerleyen Sürümlerde Eklenecek Oyunlar

Ludo (Kızma Birader) • Kart Savaşı • Dörtle Kazan • Yılanlar ve Merdivenler • Anlat Bakalım • Refleks Savaşı • Kelime Zinciri • Doğruluk mu Cesaret mi? • Şarkıyı Bil • Gizli Hain

---

## Teknoloji Yığını

| Katman | Teknolojiler |
|---|---|
| **Frontend** | React 19, TypeScript, Vite 6, Tailwind CSS v4, React Router 7, Zustand, `@stomp/stompjs`, `sockjs-client`, `lucide-react` |
| **Backend** | Java 17+, Spring Boot 3.3.5, Spring Security (JWT / `jjwt`), Spring Data JPA / Hibernate, Spring WebSocket + STOMP |
| **Veritabanı & Önbellek** | PostgreSQL 16, Flyway Migration, Redis 7 *(yerel/geliştirme modunda H2 + bellek içi fallback)* |
| **Altyapı & CI/CD** | Docker, Docker Compose, Nginx, Railway.app, GitHub Actions |

---

## Tasarım ve Renk Paleti

Ana yazı tipi olarak **Poppins** (`Regular`, `Medium`, `SemiBold`, `Bold`) kullanılır; mobil öncelikli (Mobile-First) yuvarlatılmış pastel kart tasarımı benimsenmiştir.

| Renk | HEX | Kullanım |
|---|---|---|
| Koyu Mor | `#2D2A4F` | Başlıklar ve ana metinler |
| Lila | `#9B7BFF` | Ana marka rengi ve birincil aksiyonlar |
| Pastel Pembe | `#FFB8C8` | Oyun kartları ve uyarı vurguları |
| Pastel Sarı | `#FFD97A` | İkincil butonlar ve vurgu alanları |
| Mint Yeşili | `#A7F3D0` | Pozitif durumlar ve kazanan göstergeleri |
| Açık Lila | `#F4EEFF` | Sayfa arka planı |

---

## Sistem Mimarisi ve Klasör Yapısı

```text
oyunadasi/
├── Dockerfile                    # Railway.app için tek servisli full-stack multi-stage build
├── railway.json                  # Railway build & healthcheck yapılandırması
├── docker-compose.yml            # PostgreSQL 16 + Redis 7 geliştirme servisleri
├── docker-compose.prod.yml       # PostgreSQL + Redis + Backend + Frontend (Nginx) üretimi
├── .github/workflows/ci.yml      # Otomatik Maven test + Frontend build CI hattı
├── backend/
│   ├── Dockerfile
│   ├── pom.xml
│   └── src/
│       ├── main/java/com/oyunadasi/
│       │   ├── config/           # Security, WebSocket, Redis, LocalSeedConfig
│       │   ├── controller/       # Auth, User, Room, GameCatalog, GameSession, Leaderboard, Friend, SpaForward
│       │   ├── dto/              # Request/Response ve RoomEvent modelleri
│       │   ├── entity/           # User, GameType, GameMatch, MatchParticipant, Achievement, UserAchievement, QuizQuestion, Friendship
│       │   ├── game/             # Modüler GameEngine arayüzü ve 4 oyun motoru
│       │   ├── repository/       # Spring Data JPA repository'leri
│       │   ├── room/             # HybridRoomStore (Redis + bellek içi fallback)
│       │   ├── security/         # JwtService, JwtAuthenticationFilter, AuthenticatedUser
│       │   ├── service/          # İş mantığı ve istatistik/rozet servisleri
│       │   └── websocket/        # STOMP JWT kanal denetimi ve bağlantı takipçisi
│       └── main/resources/
│           ├── application.yml
│           ├── application-local.yml
│           └── db/migration/     # V1, V2, V3 Flyway PostgreSQL migration dosyaları
└── frontend/
    ├── Dockerfile
    ├── nginx.conf                # SPA yönlendirme + /api ve /ws proxy
    ├── vite.config.ts
    └── src/
        ├── components/           # IslandLogo, Layout, AuthGateCard, AvatarBadge ve games/
        ├── pages/                # HomePage, GamesPage, RoomPage, LeaderboardPage, ProfilePage
        ├── services/             # REST API istemcisi ve STOMP roomSocket istemcisi
        ├── store/                # Zustand global durum yönetimi
        └── types/                # TypeScript arayüzleri
```

---

## Temel API ve WebSocket Uç Noktaları

- **Sağlık & Katalog:** `GET /api/health`, `GET /api/games`, `GET /api/leaderboard?period=weekly|overall`
- **Kimlik & Profil:** `POST /api/auth/register`, `POST /api/auth/login`, `POST /api/auth/guest`, `GET/PUT /api/users/me`, `GET /api/users/me/achievements`, `GET /api/users/me/history`
- **Oda Yönetimi:** `POST /api/rooms`, `GET /api/rooms/{code}`, `POST /api/rooms/{code}/join`, `POST /api/rooms/{code}/ready`, `POST /api/rooms/{code}/leave`, `POST /api/rooms/{code}/start`
- **Oyun Oturumu:** `GET /api/games/sessions/{code}`, `POST /api/games/sessions/{code}/action`, `POST /api/games/sessions/{code}/rematch`
- **Arkadaşlar:** `GET /api/friends`, `POST /api/friends/request`, `POST /api/friends/{id}/accept`, `POST /api/friends/{id}/reject`, `DELETE /api/friends/{id}`, `POST /api/friends/{friendUserId}/invite`
- **WebSocket (STOMP):**
  - Bağlantı: `/ws` (SockJS) ve `/ws-native` (`Authorization: Bearer <token>`)
  - Abonelikler: `/topic/rooms/{code}`, `/user/queue/game/{code}`, `/user/queue/notifications`
  - Mesajlar: `/app/rooms/{code}/sync`, `/app/rooms/{code}/ready`, `/app/rooms/{code}/chat`, `/app/games/{code}/action`

---

## Kurulum ve Çalıştırma

### Seçenek 1 — Docker Olmadan Hızlı Yerel Başlangıç (`local` Profili)

Önkoşullar: **Java 17+**, **Maven 3.9+**, **Node.js 20+**

```bash
# 1. Backend (H2 bellek içi veritabanı ile otomatik başlar)
cd backend
mvn spring-boot:run "-Dspring-boot.run.profiles=local"

# 2. Yeni bir terminalde Frontend
cd frontend
npm install
npm run dev
```

Tarayıcıdan açın: **http://localhost:5173**

### Seçenek 2 — PostgreSQL + Redis + Uygulama (Docker Compose)

```bash
cp .env.example .env
docker compose -f docker-compose.prod.yml up --build -d
```

- **Uygulama:** `http://localhost:3000`
- **Backend Sağlık Kontrolü:** `http://localhost:8080/api/health`

*(Yalnızca PostgreSQL ve Redis'i konteynerde çalıştırmak için `docker compose up -d` komutunu kullanabilirsiniz.)*

---

## Kalıcı Sunucuya Yayınlama (Railway.app)

1. [github.com/rumeysaozdag/oyunadasi](https://github.com/rumeysaozdag/oyunadasi) deposunu [Railway.app](https://railway.app) üzerinden **New Project → Deploy from GitHub repo** ile bağlayın. (Kök dizindeki `Dockerfile` ve `railway.json` otomatik algılanır.)
2. Proje içine **+ New → Database → Add PostgreSQL** ekleyin.
3. Uygulama servisinin **Variables** sekmesine aşağıdaki değişkenleri ekleyin:
   - `PGHOST=${{Postgres.PGHOST}}`
   - `PGPORT=${{Postgres.PGPORT}}`
   - `PGDATABASE=${{Postgres.PGDATABASE}}`
   - `PGUSER=${{Postgres.PGUSER}}`
   - `PGPASSWORD=${{Postgres.PGPASSWORD}}`
   - `JWT_SECRET=<en-az-32-karakterli-gizli-anahtar>`
4. **Settings → Networking → Generate Domain** ile kalıcı `https://....up.railway.app` adresinizi oluşturun.

---

## Testler ve CI

```bash
# Backend entegrasyon ve birim testleri
mvn -f backend/pom.xml test

# Frontend TypeScript tip denetimi ve production derlemesi
cd frontend && npm run build
```
