# 🎵 VibeHub — Smart Cafe Audio & Digital Jukebox Ecosystem

> **Tugas Besar Kolaboratif Pemrograman Mobile**  
> **Institusi:** Universitas Ma'soem — Fakultas Komputer — Program Studi Teknik Informatika  
> **Dosen Pengampu:** Muhammad Prakarsa A.S., M.Kom.  
> **Tahun Akademik:** 2026/2027  

---

## 👥 Tim Pengembang (Kolaborasi 2 Orang)

| No | Nama Mahasiswa | NIM | Peran Utama | Tanggung Jawab Modul |
|:---:|:---|:---:|:---|:---|
| 1 | **Hasbi As Shiddiq** | *(Isi NIM)* | **Project Lead & Client Engineer** | Modul Pengunjung Kafe (VibeQueue): UI/UX Client, Sesi Nomor Meja, Pencarian & Filter Katalog Lagu, Form Request Lagu, Live Upvote Queue, dan Tiket Digital via WhatsApp Intent. |
| 2 | *(Nama Partner)* | *(Isi NIM)* | **Audio & Host Backend Engineer** | Modul Barista / Sound System (MusicHub): UI/UX Host Player, Foreground Audio Service, Manajemen Katalog Cloudinary, Realtime Queue Listener, dan Auto-Play Engine. |

---

## 📖 Ringkasan Proyek

**VibeHub** adalah ekosistem aplikasi mobile Android kolaboratif 2-arah yang mentransformasikan cara pengunjung berinteraksi dengan tata suara (*sound system*) di sebuah kafe. 

Alih-alih merequest lagu secara manual/konvensional kepada barista, **VibeHub** menyediakan 2 mode peran dalam 1 ekosistem terpadu:
1. **Mode Pengunjung (Client):** Pengunjung memilih lagu favorit dari katalog kafe, memasukkan nomor meja, mengirim request, serta memberikan dukungan *upvote* pada lagu yang sedang antre.
2. **Mode Barista / Host Player:** Sound system kafe menerima request antrean secara seketika (*realtime*), memutar lagu secara streaming di latar belakang (*Foreground Service*), dan otomatis beralih ke lagu berikutnya.

Kedua perangkat terhubung secara *realtime* menggunakan **Firebase Realtime Database** dan media audio di-hosting melalui **Cloudinary CDN**.

---

## 🏛️ Arsitektur & Diagram Kolaborasi

```
+-----------------------------------+                +---------------------------------------+
|   MODE PENGUNJUNG (VibeQueue)     |                |      MODE BARISTA / HOST (MusicHub)   |
|   - Pilih No. Meja (01 - 20)      |                |      - Dashboard Kontrol Barista      |
|   - Cari & Request Lagu           |                |      - Background Audio Service       |
|   - Upvote Prioritas Antrean      |                |      - Streaming Player dari CDN      |
+-----------------+-----------------+                +-------------------+-------------------+
                  |                                                      ^
                  | Push Request & Upvote                                | Listen & Auto-Play
                  v                                                      |
      +--------------------------------------------------------------------------+
      |                       Firebase Realtime Database                         |
      |          • Node /lagu            : Katalog Master Musik & CDN Audio      |
      |          • Node /antrean_kafe    : Antrean Live, Skor Vote & Status      |
      +--------------------------------------------------------------------------+
```

---

## 📑 Dokumen Perencanaan & Manajemen Proyek (MPTI / SKPL)

Dokumen formal berbasis kaidah **Manajemen Proyek Teknologi Informasi (MPTI)** dan **Spesifikasi Kebutuhan Perangkat Lunak (SKPL / SRS)** tersedia secara lengkap pada direktori `docs/`:

- 📄 **[DOKUMEN_PERENCANAAN_MPTI_VIBEHUB.docx](docs/DOKUMEN_PERENCANAAN_MPTI_VIBEHUB.docx)** *(Format Resmi Microsoft Word siap cetak)*
- 📝 **[DOKUMEN_PERENCANAAN_MPTI_VIBEHUB.md](docs/DOKUMEN_PERENCANAAN_MPTI_VIBEHUB.md)** *(Format Markdown lengkap dengan tabel & alur sequence)*

Dokumen ini mencakup:
1. **Project Charter & Scope Statement** (In-Scope vs Out-of-Scope)
2. **Kebutuhan Fungsional (FR) & Non-Fungsional (NFR)**
3. **Kontrak Skema Data JSON Firebase** (`/lagu` dan `/antrean_kafe`)
4. **Work Breakdown Structure (WBS)** Level 1 s/d Level 3 & **RACI Matrix**
5. **Manajemen Risiko (Risk Management)** & Strategi Mitigasi
6. **Matriks Pengujian Kolaborasi 2 Perangkat (UAT Multi-Device Test Cases)** untuk demo di depan dosen.

---

## 🛠️ Tech Stack & Spesifikasi Sistem

- **Platform:** Android OS (Min SDK: 24 / Android 7.0, Target SDK: 35/37 / Android 15)
- **Bahasa Pemrograman:** Java Native (Android SDK)
- **Arsitektur:** Activity-Service-Adapter Model dengan Clean Architecture
- **Cloud Backend:** Firebase Realtime Database (Region: Asia-Southeast1)
- **Media CDN:** Cloudinary (Audio MP3/M4A Streaming & Cover Artwork)
- **Database Lokal:** SQLite Helper (Resiliensi Cache Offline Pengunjung)
- **UI Framework:** Android Material Components (Material 3)

---

## 🚀 Panduan Menjalankan Proyek

1. **Clone Repositori:**
   ```bash
   git clone https://github.com/asshiddiqhasbi/vibe-hub.git
   ```
2. **Buka di Android Studio:**
   - Jalankan Android Studio $\rightarrow$ Pilih **Open** $\rightarrow$ Arahkan ke folder hasil clone.
   - Tunggu proses *Gradle Sync* selesai hingga status `BUILD SUCCESSFUL`.
3. **Konfigurasi Firebase:**
   - Masukkan berkas `google-services.json` ke dalam folder `app/`.
4. **Run Aplikasi:**
   - Hubungkan perangkat fisik (HP) atau jalankan Emulator Android.
   - Pilih menu **Run 'app'** (`Shift + F10`).

---

## 📜 Lisensi & Pengesahan

Proyek ini dikembangkan untuk memenuhi penilaian tugas mata kuliah **Pemrograman Mobile** di bawah bimbingan **Muhammad Prakarsa A.S., M.Kom.** pada Program Studi Teknik Informatika, Universitas Ma'soem.
