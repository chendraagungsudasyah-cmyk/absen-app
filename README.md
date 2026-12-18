# Karyawan — Aplikasi Android

Aplikasi Android (Kotlin + Jetpack Compose + Material 3) untuk operasional karyawan dan supervisor yang terintegrasi dengan backend Google Apps Script (GAS).

## Fitur Utama
- **Autentikasi & Sesi**: Login dengan NIP/Email dan PIN/Password serta penyimpanan sesi persisten (`DataStore`) dengan splash loading agar layar login tidak berkedip.
- **Absensi Harian**: Pilihan site & shift, foto selfie (`TakePicture` + koreksi rotasi EXIF + kompresi JPEG), verifikasi koordinat GPS (`FusedLocationProviderClient` + deteksi mock location), Check-in/Check-out, dan riwayat absensi bulanan.
- **Cuti & Koreksi Absen**: Pengajuan cuti tahunan, sakit, izin, atau koreksi absen dengan `DatePickerDialog`, lampiran gambar melalui Android Photo Picker (`PickVisualMedia`), dan riwayat status persetujuan.
- **Patroli Lapangan**: Pemilihan site & titik patroli (`listCheckpoints`), tingkat urgensi (`NORMAL`, `PERLU_TINDAKAN`, `DARURAT`), catatan temuan, foto bukti, dan lokasi opsional.
- **Slip Gaji**: Rincian gaji pokok, tunjangan, insentif shift, potongan, dan total bersih berformat Rupiah.
- **Approval Center** *(khusus role `SUPERVISOR` / `ADMIN`)*: Review dan keputusan Approve/Reject untuk absensi, pengajuan cuti/izin, serta daftar temuan patroli penting/darurat.

## Konfigurasi Secrets
Atur variabel berikut di panel **Secrets** AI Studio (atau file `.env` lokal yang tidak di-commit, merujuk `.env.example`):
- `API_BASE_URL` — URL deployment Web App Google Apps Script (diakhiri `/`)
- `API_KEY` — Kunci API yang cocok dengan Script Property `API_KEY` pada GAS