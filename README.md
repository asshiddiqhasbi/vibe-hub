# VibeHub: Smart Cafe Audio dan Digital Jukebox Ecosystem

Tugas Besar Kolaboratif Pemrograman Mobile  
Institusi: Universitas Ma'soem, Fakultas Komputer, Program Studi Teknik Informatika  
Dosen Pengampu: Muhammad Prakarsa A.S., M.Kom.  
Tahun Akademik: 2026/2027  

---

## Tim Pengembang (Kolaborasi 2 Orang)

| No | Nama Mahasiswa | NIM | Peran Utama | Tanggung Jawab Modul |
|:---:|:---|:---:|:---|:---|
| 1 | **Hasbi As Shiddiq** | *(Isi NIM)* | **Client Lead** | Modul Pengunjung Kafe (VibeQueue): UI/UX Client, Sesi Nomor Meja, Pencarian dan Filter Katalog Lagu, Form Request Lagu, Live Upvote Queue, dan Tiket Digital via WhatsApp Intent. |
| 2 | **Cecep Ridky Mulyana** | *(Isi NIM)* | **Host Lead** | Modul Barista / Sound System (MusicHub): UI/UX Host Player, Foreground Audio Service, Manajemen Katalog Cloudinary, Realtime Queue Listener, dan Auto-Play Engine. |

---

## Ringkasan Proyek

VibeHub adalah ekosistem aplikasi mobile Android kolaboratif dua arah yang mentransformasikan cara pengunjung berinteraksi dengan tata suara (sound system) di sebuah kafe.

Alih-alih merequest lagu secara manual kepada barista, VibeHub menyediakan 2 mode peran dalam 1 instalasi aplikasi:
1. **Mode Pengunjung (Klien):** Pengunjung memilih lagu favorit dari katalog kafe, memasukkan nomor meja, mengirim request, serta memberikan dukungan upvote pada lagu yang sedang antre.
2. **Mode Barista (Host Player):** Sound system kafe menerima request antrean secara seketika (realtime), memutar lagu secara streaming di latar belakang via Foreground Service, dan otomatis beralih ke lagu berikutnya.

Kedua perangkat terhubung secara realtime menggunakan Firebase Realtime Database dan media audio di-hosting melalui Cloudinary CDN.

---

## Berkas Dokumentasi Resmi MPTI dan Rekayasa Perangkat Lunak

Dokumentasi lengkap proyek ini disusun secara terstruktur berdasarkan standar MPTI pada folder `docs/`:

1. **Dokumen 01: Project Management Plan (PMP) dan SKPL / SRS**
   - Format Word: [01_PROJECT_MANAGEMENT_PLAN_DAN_SKPL_VIBEHUB.docx](docs/01_PROJECT_MANAGEMENT_PLAN_DAN_SKPL_VIBEHUB.docx)
   - Format Markdown: [01_PROJECT_MANAGEMENT_PLAN_DAN_SKPL_VIBEHUB.md](docs/01_PROJECT_MANAGEMENT_PLAN_DAN_SKPL_VIBEHUB.md)
   - Isi: Project Charter, Scope, FR (FR-01 sampai FR-12), NFR, WBS Level 1-4, Matriks RACI, Zero Budget Resource Plan, dan Manajemen Risiko.

2. **Dokumen 02: Desain Sistem dan Panduan Antarmuka (SDD & UI/UX Styleguide)**
   - Format Word: [02_SYSTEM_DESIGN_DAN_UIUX_GUIDELINE.docx](docs/02_SYSTEM_DESIGN_DAN_UIUX_GUIDELINE.docx)
   - Format Markdown: [02_SYSTEM_DESIGN_DAN_UIUX_GUIDELINE.md](docs/02_SYSTEM_DESIGN_DAN_UIUX_GUIDELINE.md)
   - Isi: Topologi Sistem 2 HP, Kamus Data SQLite Lokal, Skema JSON Firebase RTDB, Standar Tipografi Plus Jakarta Sans, dan Design Tokens.

3. **Dokumen 03: Rencana Pengujian dan Skenario UAT (Software Test Plan)**
   - Format Word: [03_SOFTWARE_TEST_PLAN_DAN_SKENARIO_UAT.docx](docs/03_SOFTWARE_TEST_PLAN_DAN_SKENARIO_UAT.docx)
   - Format Markdown: [03_SOFTWARE_TEST_PLAN_DAN_SKENARIO_UAT.md](docs/03_SOFTWARE_TEST_PLAN_DAN_SKENARIO_UAT.md)
   - Isi: Kasus Uji Positif, Negatif, Ketahanan Jaringan, serta Lembar Berita Acara Uji Terima Dosen Pengampu.

4. **Dokumen 04: Outline Slide Presentasi Proposal**
   - Format Markdown: [04_OUTLINE_PRESENTASI_PROPOSAL_KOLABORASI.md](docs/04_OUTLINE_PRESENTASI_PROPOSAL_KOLABORASI.md)
   - Isi: Rangkaian 8 slide materi presentasi proposal di depan kelas.

5. **Dokumen 05: Proposal Proyek Pengembangan Aplikasi Mobile**
   - Format Word: [05_PROPOSAL_PROYEK_VIBEHUB.docx](docs/05_PROPOSAL_PROYEK_VIBEHUB.docx)
   - Format Markdown: [05_PROPOSAL_PROYEK_VIBEHUB.md](docs/05_PROPOSAL_PROYEK_VIBEHUB.md)
   - Isi: Bab I Pendahuluan, Bab II Tinjauan Teknologi, Bab III Gambaran Umum Sistem, Bab IV Metodologi & Jadwal, Bab V Penutup & Lembar Pengesahan.

---

## Tech Stack dan Spesifikasi Sistem

- Platform: Android OS (Min SDK: 24 / Android 7.0, Target SDK: 35/37 / Android 15)
- Bahasa Pemrograman: Java Native (Android SDK)
- Tipografi: Plus Jakarta Sans (Bold, SemiBold, Regular)
- Cloud Database: Firebase Realtime Database (Region: Asia-Southeast1)
- Media CDN: Cloudinary (Audio MP3 Streaming dan Artwork)
- Database Lokal: SQLite Helper (Cache Offline Klien)
- UI Framework: Material Design 3

---

## Panduan Menjalankan Proyek

1. **Clone Repositori:**
   ```bash
   git clone https://github.com/asshiddiqhasbi/vibe-hub.git
   ```
2. **Buka di Android Studio:**
   - Jalankan Android Studio -> Buka folder hasil clone.
   - Tunggu proses Gradle Sync selesai.
3. **Run Aplikasi:**
   - Hubungkan perangkat fisik HP atau jalankan Emulator Android.
   - Pilih menu Run 'app' (`Shift + F10`).
