# ATLAS — Outline Slide (9 slide)

> Versi yang bisa langsung dipresentasikan: `presentasi/slides.html`

---

## Slide 1 — Judul
**ATLAS**
Lacak lari seperti Strava. Rebut zona seperti Pokemon GO. Dituntun AI.
- Android • Java • XML Layout (Material Components) • Google Maps • Gemini

## Slide 2 — Dua ide, satu aplikasi
- **Ide 1 (game lokasi):** misi harian, zona rebutan, level, XP, koin, streak.
- **Ide 2 (Strava):** rekam rute, jarak, pace, kalori, tetap jalan di background.
- **Penggabungan:** data olahraga (jarak/langkah/kalori) menggerakkan progres misi sekaligus posisi pemain di peta.

## Slide 3 — Fitur per layar
- Beranda, Peta, Misi, Coach (AI), Sensor, Riwayat.

## Slide 4 — Lima sensor
- GPS (FusedLocationProvider), Step Counter, Akselerometer, Sensor Cahaya, Rotation Vector (kompas).
- Foreground Service menjaga perekaman saat aplikasi di background.

## Slide 5 — Arsitektur
- MVVM + LiveData, Room (4 tabel), Repository, satu Activity + 6 Fragment.
- `TrackingManager` menyatukan service dan UI.
- API key aman lewat `secrets.properties` → BuildConfig.

## Slide 6 — AI Coach (Gemini)
- REST `generateContent` via OkHttp.
- Konteks pemain otomatis + riwayat percakapan.
- Fallback offline bila key/jaringan tidak tersedia.

## Slide 7 — Alur pengguna
- Mulai sesi → service merekam → zona direbut → sesi disimpan → level naik → tanya Coach.

## Slide 8 — Menjalankan project
- Isi `secrets.properties`, aktifkan Maps SDK, buka di Android Studio, Run.

## Slide 9 — Penutup
- Cakupan materi: Java, XML Layout, Fragment, ViewModel, LiveData, ExecutorService, Room, Repository, REST, Maps, Location, Sensor, Service, Notification, Permission, BuildConfig, AI.
