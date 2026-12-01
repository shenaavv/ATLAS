# ATLAS

**AI Tracking, Location & Adventure System**

Aplikasi Android yang **menggabungkan dua ide** dalam satu alur:

1. **Game lokasi ala Pokémon GO / GTA** — zona rebutan di dunia nyata, misi harian, level, XP, koin, streak.
2. **Pelacakan olahraga ala Strava** — rekam rute GPS, jarak, pace, durasi, langkah, kalori, riwayat sesi.

Ditambah **AI Coach berbasis Google Gemini** yang tahu statistik pemain dan bisa memberi saran, solusi, serta rekomendasi latihan.

> **Seluruh project ada di satu folder.** Clone repository ini, lalu buka folder `ATLAS` hasil clone-nya di Android Studio.

---

## 1. Cara import ke Android Studio

1. Buka **Android Studio → File → Open**.
2. Pilih folder **`ATLAS`** hasil clone (isinya `settings.gradle.kts`, `app/`, `gradle/`).
3. Tunggu *Gradle Sync*. Gradle wrapper 8.9 sudah disertakan.
4. Siapkan API key (bagian 2 di bawah), lalu **Run**.

Kebutuhan: Android Studio Ladybug+, **JDK 17**, perangkat/emulator Android 8.0+ (minSdk 26).
Sensor langkah, akselerometer, dan kompas hanya ada di perangkat fisik.

---

## 2. Mengisi API key

Edit file `secrets.properties`:

```properties
MAPS_API_KEY=ISI_KEY_MAPS_KAMU
GEMINI_API_KEY=ISI_KEY_GEMINI_KAMU
GEMINI_MODEL=gemini-2.0-flash
```

File ini **sudah masuk `.gitignore`** sehingga tidak ikut ter-commit. Contoh format ada di `secrets.properties.example`.

Selanjutnya:
- **Google Cloud Console** → aktifkan *Maps SDK for Android* → batasi key ke package `com.atlas.app` + SHA-1 debug keystore.
- **Gemini API key**: <https://aistudio.google.com/apikey>

`app/build.gradle.kts` membaca `secrets.properties` (fallback ke environment variable dengan nama yang sama), lalu meneruskannya menjadi `BuildConfig.MAPS_API_KEY`, `BuildConfig.GEMINI_API_KEY`, dan manifest placeholder `MAPS_API_KEY`.

### Build lewat terminal (opsional)

```bash
chmod +x gradlew
./gradlew :app:assembleDebug
```

---

## 3. Fitur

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

## 4. AI Coach (Gemini)

- Panggilan REST langsung ke `generativelanguage.googleapis.com` lewat **OkHttp** — tanpa SDK tambahan.
- System instruction otomatis diisi konteks pemain: level, XP, streak, 5 aktivitas terakhir, misi aktif, jumlah zona dikuasai.
- Riwayat percakapan (maks 20 giliran) dijaga agar jawaban tetap nyambung.
- **Fallback offline**: kalau API key kosong atau jaringan gagal, saran tetap diberikan dari aturan sederhana.

---

## 5. Arsitektur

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

## 6. Build lewat GitHub Actions (opsional)

Workflow `.github/workflows/build.yml` akan:
1. build `app-debug.apk`, dan
2. membuat `atlas-source.zip`.

Keduanya muncul sebagai **artifact** di tab *Actions*. Tambahkan repository secret `MAPS_API_KEY` dan `GEMINI_API_KEY` (Settings → Secrets and variables → Actions) supaya build memakai key milikmu.

---

## 7. Presentasi

Slide ada di [`presentasi/slides.html`](presentasi/slides.html) — buka di browser, navigasi pakai tombol panah, dan bisa dicetak jadi PDF (satu slide = satu halaman).
Outline teks: [`presentasi/slide-outline.md`](presentasi/slide-outline.md).

---

## 8. Catatan

- `secrets.properties` berisi placeholder; isi dengan key milikmu sebelum build.
- API key yang sudah pernah terekspos sebaiknya dirotasi di Cloud Console / AI Studio.
- Aplikasi meminta izin lokasi, activity recognition, dan notifikasi saat pertama dibuka.
- Ingin mengganti nama lagi? Ubah `rootProject.name` di `settings.gradle.kts`, `namespace`/`applicationId` di `app/build.gradle.kts`, dan `app_name` di `res/values/strings.xml`.


---

## 9. Membuat file ZIP

Zip adalah file biner, jadi harus dibuat di komputer (bukan dari HP). Tiga cara, pilih yang paling gampang:

1. **Klik dua kali `buat-zip.bat`** (Windows) atau jalankan `bash buat-zip.sh` (macOS/Linux).
   Hasilnya `ATLAS.zip` di folder *induk* (satu level di atas folder `ATLAS`).
2. **Manual:** klik kanan folder `ATLAS` → *Compress* / *Send to → Compressed (zipped) folder*.
3. **Otomatis lewat GitHub Actions:** workflow `.github/workflows/build.yml` pada repository ini
   akan menghasilkan `atlas-source.zip` **dan** `app-debug.apk` di tab *Actions*.
