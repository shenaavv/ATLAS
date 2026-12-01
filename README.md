# ATLAS

**AI Tracking, Location & Adventure System**

Aplikasi Android yang **menggabungkan dua ide** dalam satu alur:

1. **Game lokasi ala Pokémon GO / GTA** — zona rebutan di dunia nyata, misi harian, level, XP, koin, streak.
2. **Pelacakan olahraga ala Strava** — rekam rute GPS, jarak, pace, durasi, langkah, kalori, riwayat sesi.

Ditambah **AI Coach berbasis Google Gemini** yang tahu statistik pemain dan bisa memberi saran, solusi, serta rekomendasi latihan.

---

## 1. Fitur

| Layar | Isi |
|-------|-----|
| **Beranda** | Level, XP, koin, streak, total jarak/langkah, kartu rekomendasi AI, ringkasan misi |
| **Peta** | Google Maps, posisi live, polyline rute, 6 zona rebutan (radius + hadiah), panel mulai/akhiri sesi |
| **Misi** | Misi harian otomatis (jarak, langkah, jumlah sesi, kalori, zona) + klaim hadiah |
| **Coach** | Chatbot AI Gemini dengan konteks statistik pemain |
| **Sensor** | Pembacaan live 5 sensor |
| **Riwayat** | Semua sesi tersimpan: jarak, pace, durasi, kalori, langkah, XP |

### Sensor yang diimplementasikan (5)

| # | Sensor | Dipakai untuk |
|---|--------|---------------|
| 1 | **GPS** (`FusedLocationProviderClient`) | Jarak, rute, kecepatan, posisi di peta, deteksi masuk zona |
| 2 | **Step Counter** (`TYPE_STEP_COUNTER`) | Jumlah langkah per sesi |
| 3 | **Akselerometer** (`TYPE_ACCELEROMETER`) | Magnitudo gerak & deteksi guncangan |
| 4 | **Sensor Cahaya** (`TYPE_LIGHT`) | Intensitas lux + saran keselamatan |
| 5 | **Rotation Vector** (`TYPE_ROTATION_VECTOR`) | Kompas / azimuth perangkat |

Sesi tetap terekam saat aplikasi di background berkat **Foreground Service** bertipe `location` + notifikasi progres.

---

## 2. AI Coach (Gemini)

- Panggilan REST langsung ke `generativelanguage.googleapis.com` lewat **OkHttp** — tanpa SDK tambahan.
- System instruction otomatis diisi konteks pemain: level, XP, streak, 5 aktivitas terakhir, misi aktif, jumlah zona dikuasai.
- Riwayat percakapan (maks 20 giliran) dijaga agar jawaban tetap nyambung.
- **Fallback offline**: kalau API key kosong atau jaringan gagal, saran tetap diberikan dari aturan sederhana.

---

## 3. Arsitektur

```
com.atlas.app
├── MainActivity.java            # satu Activity + BottomNavigationView (6 tab)
├── AtlasApp.java                # Application + container (DB, repository, coach, sensors)
├── data/                        # Room: entity, DAO, database, GameRepository (aturan game)
├── sensors/                     # SensorHub (SensorManager) + LocationTracker (GPS)
├── tracking/                    # TrackingState, TrackingManager, TrackingService, Notifications
├── ai/                          # GeminiClient (REST OkHttp) + AiCoach (konteks & fallback)
├── ui/
│   ├── GameViewModel.java       # state pemain, misi, zona, lokasi, rekomendasi AI
│   ├── CoachViewModel.java      # daftar pesan chat
│   ├── HomeFragment.java        # Beranda
│   ├── MapFragment.java         # Peta + kontrol sesi (SupportMapFragment)
│   ├── MissionsFragment.java    # Misi
│   ├── CoachFragment.java       # Chat AI
│   ├── SensorsFragment.java     # Dashboard 5 sensor
│   ├── HistoryFragment.java     # Riwayat
│   └── adapter/                 # MissionAdapter, HistoryAdapter, ChatAdapter
└── util/                        # Geo (haversine), Fmt (format angka/waktu)
```

- **Java + XML layout**: Material Components (`MaterialCardView`, `MaterialButton`, `BottomNavigationView`), RecyclerView, View system. Tanpa Kotlin, tanpa Jetpack Compose.
- **MVVM**: `GameViewModel`/`CoachViewModel` (AndroidViewModel) mengekspos `LiveData`; Fragment mengamati lewat `observe(getViewLifecycleOwner(), ...)`.
- **Room**: tabel `profile`, `activities`, `missions`, `capture_zones` (database `atlas.db`), memakai `annotationProcessor` Room compiler karena Java.
- **Repository**: satu sumber aturan XP, level, streak, misi, dan penangkapan zona; semua tulis dijalankan di satu thread background (`ExecutorService`).
- **Service ↔ UI**: `TrackingManager` (singleton dengan `MutableLiveData`) menyatukan foreground service dan layar peta.
- **AI**: `GeminiClient` memakai OkHttp `enqueue` + `org.json`, hasil dikirim balik lewat callback ke main thread.

### Rumus game
- Level = `1 + XP / 500`
- XP sesi = `20 + 2 × (jarak/100 m)`
- Koin sesi = `10 + (jarak/100 m)`
- Kalori ≈ `km × 72` (lari), `× 48` (jalan), `× 32` (sepeda) + faktor durasi
- Zona direbut bila pemain berada dalam radius 55 m

---
