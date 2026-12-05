# OyunAdası 🏝️🎮

> **Bir ada, sınırsız oyun, birlikte eğlence!**

OyunAdası, arkadaş gruplarının tarayıcı üzerinden kurulum gerektirmeden birlikte oynayabileceği çok oyunculu mini oyun platformudur.

## Teknoloji Yığını

- **Frontend:** React, TypeScript, Vite, Tailwind CSS, React Router, Zustand, STOMP Client
- **Backend:** Java 17+, Spring Boot 3, Spring Security (JWT), Spring Data JPA, Spring WebSocket (STOMP)
- **Veritabanı & Önbellek:** PostgreSQL 16, Redis 7, Flyway Migration
- **Altyapı:** Docker Compose, Railway.app, GitHub Actions

## Kalıcı Sunucuya Yayınlama (Railway.app)

1. Bu depoyu kendi **GitHub** hesabınıza yükleyin (`git push`).
2. [Railway.app](https://railway.app) üzerinde **New Project → Deploy from GitHub repo** seçin (kök dizindeki `Dockerfile` ve `railway.json` otomatik algılanır).
3. Aynı projede **+ New → Database → Add PostgreSQL** ekleyin.
4. Uygulama servisinin **Variables** sekmesine PostgreSQL referans değişkenlerini ve JWT sırrını ekleyin:
   - `PGHOST=${{Postgres.PGHOST}}`
   - `PGPORT=${{Postgres.PGPORT}}`
   - `PGDATABASE=${{Postgres.PGDATABASE}}`
   - `PGUSER=${{Postgres.PGUSER}}`
   - `PGPASSWORD=${{Postgres.PGPASSWORD}}`
   - `JWT_SECRET=<en-az-32-karakterli-gizli-anahtar>`
   *(İsteğe bağlı: Çoklu sunucu ölçeklemesi için **Add Redis** ekleyip `REDISHOST` / `REDISPORT` veya `SPRING_DATA_REDIS_URL` tanımlayabilirsiniz; eklenmezse uygulama otomatik bellek içi oda deposuna düşer.)*
5. Uygulama servisinin **Settings → Networking → Generate Domain** butonuna basın. Oluşan `https://....up.railway.app` kalıcı adresini arkadaşlarınızla paylaşın!

## Geliştirme Modu (Docker Olmadan Hızlı Başlangıç)

```bash
# Backend (H2 bellek içi veritabanı ile local profil)
cd backend
mvn spring-boot:run "-Dspring-boot.run.profiles=local"

# Frontend
cd frontend
npm install
npm run dev
```

Tarayıcıda açın: `http://localhost:5173`

## Docker ile Tam Kurulum (PostgreSQL + Redis + Backend + Frontend)

```bash
cp .env.example .env
docker compose -f docker-compose.prod.yml up --build -d
```

- **Frontend:** `http://localhost:3000`
- **Backend Sağlık Kontrolü:** `GET http://localhost:8080/api/health`

## Proje Yapısı

- `Dockerfile` & `railway.json` — Railway.app için tek servisli full-stack Docker yayını
- `backend/` — Spring Boot REST + WebSocket (STOMP) sunucusu, oyun motorları, sosyal servisler ve Flyway şeması
- `frontend/` — React + TypeScript + Tailwind CSS istemcisi ve Nginx proxy yapılandırması
- `docker-compose.yml` — PostgreSQL ve Redis geliştirme servisleri
- `docker-compose.prod.yml` — Tüm yığın için production Docker Compose yapılandırması
- `.github/workflows/ci.yml` — Otomatik test ve build hattı
