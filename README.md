# Smart Panel

Panel samping untuk Android (mirip Transsion Smart Panel): futuristik, minimalis, dan anti-kill.

## Fitur
- Onboarding izin otomatis saat pertama dibuka (tampil di atas aplikasi, notifikasi, abaikan optimasi baterai).
- Menu utama: tombol power besar dengan cincin berputar, statistik, latar animasi, 8 tema warna: 3 monochrome (Mono, Graphite, Smoke, default Mono) + Neon, Aurora, Sunset, Sakura, Ice.
- Garis tepi layar berdenyut; geser ke dalam untuk membuka panel. Garis hilang saat panel terbuka dan ikut pindah mengikuti posisi panel.
- Panel kaca gelap dengan 3 tab:
  - **Apps**: daftar bergaya roda (atas/bawah memudar). Tombol + memilih aplikasi (ada pencarian). Tap = buka, tekan lama = menu (Freeform, Freeform potret, Layar penuh, Keluar, Hapus).
  - **Klip**: seret teks/file ke panel; tap menyalin/membuka; geser kiri/kanan menghapus; "Hapus semua"; tombol + menempel isi clipboard.
  - **Tools**: senter, volume +/-, bisu, Wi-Fi, Bluetooth, layar, setelan, tempel clipboard.
- Garis `---` di atas panel: seret untuk memindah panel.
- Pengaturan: sisi layar, lebar/tinggi/transparansi garis (5-120), lebar/tinggi panel (5-120; lebar 1 satuan = 3 dp, tinggi 1 satuan = 5 dp), 1-3 aplikasi per baris, urutan manual/sering dipakai, freeform (default mati), getar, tutup panel otomatis, reset posisi.
- Anti-kill: foreground service, START_STICKY, restart otomatis via alarm, auto start saat boot, watchdog JobScheduler tiap 15 menit.

## Build lewat GitHub (tanpa Android Studio)
1. Buat token GitHub (Settings → Developer settings → Tokens, scope `repo`).
2. Di Termux:
   ```bash
   pkg install nodejs unzip
   unzip SmartPanel.zip && cd SmartPanel
   export GITHUB_TOKEN=ghp_xxxxx
   node upload.js usernameKamu/smartpanel main
   ```
   Repo dibuat otomatis (private) bila belum ada.
3. Buka `https://github.com/usernameKamu/smartpanel/actions`, tunggu build hijau.
4. Unduh artifact **SmartPanel-debug** (isinya `app-debug.apk`), install.

Build ulang kapan saja: jalankan `node upload.js ...` lagi, atau Actions → Run workflow.

## Catatan penting (batasan Android)
- **Freeform** butuh Opsi Pengembang: aktifkan *Aktifkan jendela freeform* dan *Paksa aktivitas dapat diubah ukurannya*, lalu reboot. Jika ROM tidak mendukung, aplikasi tetap terbuka layar penuh.
- **Keluar (tutup app)** memakai `killBackgroundProcesses`; hanya efektif untuk app yang sudah di latar belakang.
- **Drag & drop** dari aplikasi lain hanya bekerja jika aplikasi sumber mengirim drag global (teks terseleksi di banyak app, file dari file manager tertentu). File disimpan sebagai tautan, jadi bisa gagal dibuka bila izin sumber sudah hilang.
- Di Infinix/Transsion: aktifkan juga *Autostart* dan kunci aplikasi di Recent (ikon gembok) supaya tidak dibersihkan oleh pembersih memori.
- Build ini bertipe debug (ditandatangani otomatis, bisa langsung diinstal).
