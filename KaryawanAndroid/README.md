# Aplikasi Karyawan — Android (kerangka)

Kerangka proyek Kotlin + Jetpack Compose (MVVM) yang berbicara ke backend GAS.

## Sebelum build
1. Buka `app/build.gradle.kts`, ganti:
   - `API_BASE_URL` dengan URL deployment GAS (diakhiri `/`).
   - `API_KEY` dengan nilai Script Property `API_KEY` di GAS.
2. Build dengan Android Studio (Ladybug atau lebih baru, JDK 17).

## Struktur
- `data/remote` — Retrofit ke satu endpoint POST GAS (`ApiService`).
- `data/repository` — satu fungsi per action GAS (`AppRepository`).
- `data/local` — penyimpanan sesi (`SessionStore`, DataStore).
- `data/model` — model respons; semua field nullable karena Gson.
- `viewmodel` — satu ViewModel per fitur, state lewat `UiState`.
- `ui` — layar Compose (Login, Absensi, Cuti, Patroli, Slip Gaji, Approval).
- `util` — kompresi foto (1080 px, JPEG 75%) dan lokasi (FusedLocation + deteksi mock).

## Yang sengaja belum lengkap (TODO)
- Belum dikompilasi. Lingkungan pembuatan tidak punya Android SDK.
- Kamera memakai `TakePicture` (intent kamera), bukan CameraX. Migrasi ke CameraX untuk kamera depan langsung.
- Pilihan tanggal masih berupa teks `yyyy-MM-dd`. Ganti dengan DatePicker.
- Nama site ditampilkan sebagai ID, karena role Karyawan belum punya action untuk daftar lokasi.
- Splash saat sesi dimuat belum ada, sehingga layar login bisa berkedip sesaat.
- Koreksi rotasi EXIF foto belum ada.
- Respons GAS yang dibalas dengan redirect perlu diuji di perangkat nyata.
- API key tersimpan di APK dan bisa diekstrak. Untuk produksi, pertimbangkan token perangkat atau pembatasan tambahan.
- Token sesi disimpan di DataStore biasa. Pertimbangkan Keystore atau EncryptedSharedPreferences.
