# OUTLINE PRESENTASI PROPOSAL PROYEK KOLABORASI

## VIBEHUB: SISTEM AUDIO DAN JUKEBOX KAFE TERINTEGRASI

- **Mata Kuliah:** Pemrograman Mobile
- **Dosen Pengampu:** Muhammad Prakarsa A.S., M.Kom.
- **Institusi:** Universitas Ma'soem, Fakultas Komputer, Program Studi Teknik Informatika
- **Presenter:** Hasbi As Shiddiq & Cecep Ridky Mulyana
- **Durasi Presentasi:** 10 sampai 15 Menit

---

### SLIDE 1: JUDUL DAN IDENTITAS TIM
- **Judul:** VibeHub: Rancang Bangun Ekosistem Audio dan Jukebox Digital Kafe Berbasis Android
- **Anggota Tim:**
  - Hasbi As Shiddiq (NIM: ....................) - Client Lead & Jukebox Interface
  - Cecep Ridky Mulyana (NIM: ....................) - Host Lead & Audio Engine
- **Dosen Pengampu:** Muhammad Prakarsa A.S., M.Kom.
- **Program Studi:** Teknik Informatika, Universitas Ma'soem

---

### SLIDE 2: MASALAH PADA PENGELOLAAN MUSIK KAFE
- **Kondisi Saat Ini:**
  - Pengunjung memesan lagu secara manual ke kasir atau lewat chat WhatsApp pribadi barista.
  - Barista sering lupa atau tidak sempat memutar lagu yang diminta saat kafe sedang ramai.
  - Pengunjung tidak tahu urutan antrean lagunya atau kapan lagunya akan diputar.
  - Playlist kafe sepenuhnya ditentukan oleh barista yang bertugas.
- **Dampak:** Pengalaman pengunjung kafe berkurang dan pelayanan terkesan tidak transparan.

---

### SLIDE 3: SOLUSI YANG DITAWARKAN (VIBEHUB)
- **Konsep Satu Aplikasi Dua Peran:**
  - Cukup satu APK yang di-install pada kedua perangkat.
  - Pengguna memilih peran pada layar awal: Mode Pengunjung atau Mode Barista.
- **Fitur Utama Mode Pengunjung (VibeQueue Client):**
  - Pilih nomor meja tanpa registrasi akun yang rumit.
  - Cari lagu dari katalog kafe berdasarkan genre (Pop, Indie, Akustik, R&B).
  - Ajukan request lagu disertai pesan atau catatan khusus.
  - Pantau live queue dan berikan upvote untuk menaikkan posisi antrean.
- **Fitur Utama Mode Barista (MusicHub Host):**
  - Pemutar audio streaming di latar belakang via Android Foreground Service.
  - Mendengarkan antrean masuk secara langsung melalui Firebase Realtime Database.
  - Fitur auto-play antrean berikutnya saat lagu aktif selesai.

---

### SLIDE 4: ARSITEKTUR DAN ALUR KOLABORASI
- **Diagram Alur Data:**
  - Ponsel Pengunjung -> Kirim Request Meja -> Firebase Realtime Database (`/antrean_kafe`).
  - Firebase Realtime Database -> Pemicu Event Realtime -> Ponsel Barista.
  - Ponsel Barista -> Ambil File Audio MP3 dari Cloudinary CDN -> Speaker Kafe.
  - Ponsel Barista -> Update Status Lagu Menjadi PLAYING -> Tampil di Ponsel Pengunjung.
- **Keunggulan:**
  - Latensi sangat cepat (< 1.5 detik antarperangkat).
  - Dilengkapi SQLite lokal agar pengunjung tetap bisa melihat katalog saat internet terganggu.

---

### SLIDE 5: DESAIN ANTARMUKA DAN IDENTITAS VISUAL
- **Standar Tipografi:** Font Plus Jakarta Sans (Bold, SemiBold, Regular).
- **Tema Visual:** Dark Mode OLED (`#0D0D12`) dengan kontras tinggi dan efisiensi baterai.
- **Pembeda Peran:**
  - Warna Hijau Spotify (`#1DB954`) dan Biru Cyan (`#06B6D4`) untuk Mode Pengunjung.
  - Warna Ungu Cyber (`#8B5CF6`) untuk Mode Barista dan Kontrol Audio.
- **Tampilan Utama:** Role Selector interaktif yang telah diuji berjalan pada emulator Android.

---

### SLIDE 6: PEMBAGIAN TUGAS (RACI) DAN JADWAL PROYEK
- **Hasbi As Shiddiq:**
  - Perancangan UI/UX Client (Plus Jakarta Sans).
  - Modul pemilihan meja, penjelajahan katalog, form request, dan upvote.
  - Integrasi SQLite lokal dan tiket digital WhatsApp.
- **Cecep Ridky Mulyana:**
  - Modul Foreground Audio Service dan Media Player.
  - Pengelolaan katalog audio dan aset cover di Cloudinary CDN.
  - Modul sinkronisasi antrean masuk dan auto-play.
- **Jadwal Kerja:**
  - Minggu 1: Dokumen Perencanaan MPTI dan Baseline UI (Selesai).
  - Minggu 2: Integrasi Komunikasi Cloud Firebase.
  - Minggu 3: Uji Coba Terpadu Kolaborasi 2 HP dan Perbaikan Bug.
  - Minggu 4: Finalisasi Laporan dan Demonstrasi Ujian.

---

### SLIDE 7: RENCANA DEMONSTRASI UAT DI DEPAN DOSEN
- **Skenario Demo:**
  1. Penguji memegang HP Pengunjung, memilih Meja 05, dan me-request lagu.
  2. Dalam waktu singkat (< 1.5 detik), lagu tersebut langsung muncul di layar HP Barista.
  3. HP Pengunjung melakukan upvote, dan urutan lagu di HP Barista langsung naik.
  4. Lagu diputar pada HP Barista dan status di HP Pengunjung seketika berubah menjadi PLAYING.
  5. Lagu selesai diputar, dan HP Barista otomatis melanjutkan ke lagu antrean berikutnya.

---

### SLIDE 8: KESIMPULAN DAN SESI TANYA JAWAB
- VibeHub membuktikan bahwa kolaborasi dua perangkat mobile dapat diwujudkan secara efisien dan praktis tanpa memerlukan server rumit.
- Dokumentasi perencanaan (PMP, SKPL, SDD, STP) telah lengkap dan tersimpan pada repositori GitHub.
- Terima kasih kepada dosen pengampu Muhammad Prakarsa A.S., M.Kom. atas bimbingan yang diberikan.
