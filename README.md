# TodoOffline

Aplikasi daftar tugas (to-do list) **100% offline** untuk Android. Data hanya tersimpan di perangkat Anda — tanpa akun, tanpa internet.

## Fitur

- **Daftar tugas** — tambah, edit, centang selesai, hapus (swipe + undo)
- **Tingkat kesulitan** — Rendah / Sedang / Sulit
- **Tanggal & pengingat** — pilih tanggal, jam pengingat via alarm, pengulangan harian/mingguan
- **Kalender** — lihat tugas per tanggal, jadwal mendatang, penanda tugas terlambat
- **Arsip** — tugas yang sudah selesai otomatis terarsip
- **Streak** — hitung hari berturut-turut semua tugas selesai
- **Mode gelap** — tema terang & gelap
- **Backup** — ekspor/impor data sebagai file JSON

## Tech Stack

- Kotlin + Jetpack Compose (Material 3)
- Room (database lokal)
- AlarmManager + BroadcastReceiver untuk pengingat
- Min SDK 24, Target SDK 37

## Build

```bash
./gradlew assembleDebug
```

APK hasil build ada di `app/build/outputs/apk/debug/`.

## Izin

Agar pengingat selalu berbunyi tepat waktu, aplikasi membutuhkan:

| Izin | Fungsi |
|------|--------|
| Notifikasi | Menampilkan pengingat tugas |
| Penghemat baterai | Agar alarm tidak dibatasi sistem |
| Alarm presisi | Pengingat tepat pada jam yang diatur |

Semua izin dapat diatur ulang dari tab **Pengaturan** di dalam aplikasi.
