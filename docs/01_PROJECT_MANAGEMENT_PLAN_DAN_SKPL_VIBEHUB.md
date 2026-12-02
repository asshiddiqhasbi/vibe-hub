# PROJECT MANAGEMENT PLAN (PMP) DAN SPESIFIKASI KEBUTUHAN PERANGKAT LUNAK (SKPL)

## PROYEK VIBEHUB: SISTEM AUDIO DAN JUKEBOX KAFE KOLABORATIF

- **Mata Kuliah:** Pemrograman Mobile
- **Dosen Pengampu:** Muhammad Prakarsa A.S., M.Kom.
- **Institusi:** Universitas Ma'soem, Fakultas Komputer, Program Studi Teknik Informatika
- **Tim Pengembang:**
  1. Hasbi As Shiddiq (Client Jukebox Lead)
  2. Cecep Ridky Mulyana (Host Streaming Lead)
- **Versi Dokumen:** 2.0
- **Tanggal:** 30 November 2026

---

## BAB I: PENDAHULUAN DAN RUANG LINGKUP (PROJECT CHARTER)

### 1.1 Latar Belakang Masalah
Pengelolaan musik pada tempat usaha kafe dan kedai kopi saat ini masih mengandalkan cara manual. Pengunjung yang ingin meminta lagu tertentu harus mendatangi meja barista secara langsung atau mengirimkan pesan singkat. Cara ini menimbulkan beberapa masalah operasional:
1. **Antrean Tidak Efisien:** Permintaan lagu dari pengunjung sering terlewat saat barista sedang sibuk meracik pesanan minuman.
2. **Status Antrean Tidak Jelas:** Pengunjung tidak mengetahui apakah lagunya disetujui, berada di urutan ke berapa, atau sudah terlewat.
3. **Monopoli Pemilihan Lagu:** Daftar putar lagu hanya dikontrol oleh barista, sehingga selera pengunjung yang sedang berada di ruangan tidak terakomodasi secara adil.
4. **Minimnya Contoh Kolaborasi Dua Perangkat:** Sebagian besar tugas mata kuliah hanya berupa aplikasi tunggal pada satu ponsel. Proyek ini menyatukan dua peran perangkat berbeda (pengunjung dan host) yang saling berkomunikasi lewat jaringan awan.

### 1.2 Tujuan dan Sasaran
1. Mengembangkan aplikasi VibeHub yang menggabungkan modul pengunjung (VibeQueue) dan modul barista (MusicHub) dalam satu instalasi APK.
2. Memungkinkan pengunjung memilih lagu dari katalog kafe, menentukan nomor meja, dan memantau status pemutaran secara langsung.
3. Memungkinkan sound system kafe memutar audio di latar belakang menggunakan Android Foreground Service dan memutar lagu antrean berikutnya secara otomatis.
4. Menyusun dokumentasi perencanaan proyek yang terstruktur rapi sesuai standar akademis perkuliahan.

### 1.3 Ruang Lingkup Proyek
Batasan pekerjaan proyek ditetapkan sebagai berikut:
- **Lingkup Modul Pengunjung:** Pemilihan nomor meja (Meja 01 sampai Meja 20), penjelajahan katalog musik berdasarkan genre, pengajuan request lagu dengan catatan khusus, pemberian upvote pada antrean, riwayat request meja, dan pembuatan draf pesan WhatsApp via Implicit Intent.
- **Lingkup Modul Barista:** Penyiapan Foreground Audio Service agar pemutaran lagu tetap berjalan saat layar mati, integrasi Firebase Realtime Database untuk mendengarkan antrean masuk, kontrol manual pemutaran (Play, Pause, Skip), dan otomatisasi ganti lagu.
- **Di Luar Lingkup Proyek:** Fitur transaksi pembayaran lagu VIP, transfer saldo digital, dan fitur ruang obrolan antarpengunjung.

---

## BAB II: SPESIFIKASI KEBUTUHAN PERANGKAT LUNAK (SKPL)

### 2.1 Karakteristik Pengguna
| Aktor | Peran Utama | Aktivitas pada Sistem |
|:---|:---|:---|
| Pengunjung | Pelanggan di meja kafe | Memilih meja, mencari lagu di katalog, mengirim request, dan memberi upvote. |
| Barista / Host | Operator sound system | Menjalankan pemutar audio kafe, memoderasi antrean, dan memantau koneksi cloud. |
| Sistem Cloud | Broker data realtime | Menerima request, menghitung upvote secara atomik, dan menyalurkan status audio. |

### 2.2 Kebutuhan Fungsional (Functional Requirements)
| Kode | Nama Fitur | Deskripsi Kerja Fitur | Prioritas |
|:---|:---|:---|:---:|
| FR-01 | Pilihan Peran | Pengguna dapat memilih Mode Pengunjung atau Mode Barista dari halaman awal. | Tinggi |
| FR-02 | Sesi Meja | Pengunjung dapat menyimpan identitas nama dan nomor meja ke penyimpanan lokal. | Tinggi |
| FR-03 | Katalog Lagu | Pengunjung dapat mencari lagu berdasarkan judul, artis, dan filter genre. | Tinggi |
| FR-04 | Submit Request | Pengunjung dapat mengirim request lagu dan catatan ke Firebase node /antrean_kafe. | Kritis |
| FR-05 | Live Queue | Pengunjung dan barista dapat melihat daftar antrean aktif yang diperbarui secara langsung. | Kritis |
| FR-06 | Upvote Prioritas | Pengunjung dapat mendukung antrean lagu agar urutan pemutarannya naik. | Sedang |
| FR-07 | Struk Digital | Pengunjung dapat melihat tiket digital request dan membagikannya ke WhatsApp. | Sedang |
| FR-08 | Audio Streaming | Host dapat melakukan streaming audio MP3 dari Cloudinary CDN melalui Foreground Service. | Kritis |
| FR-09 | Notifikasi Kontrol | Host dapat mengontrol pemutaran musik dari notification bar ponsel. | Tinggi |
| FR-10 | Auto-Play Next | Sistem host otomatis memutar antrean berikutnya saat lagu aktif selesai. | Kritis |
| FR-11 | Moderasi Barista | Barista dapat melewati atau menghapus antrean lagu yang tidak layak diputar. | Sedang |
| FR-12 | Offline Cache | Pengunjung tetap dapat melihat katalog dan riwayat lokal saat koneksi internet terputus. | Sedang |

### 2.3 Kebutuhan Non-Fungsional (NFR)
1. **Latensi Sinkronisasi:** Perubahan data request dan upvote harus terdistribusi antara kedua perangkat dalam waktu maksimal 1.5 detik pada koneksi internet normal.
2. **Konsumsi Sumber Daya:** Layanan pemutar audio di host menggunakan WakeLock hemat daya dan melepas pemakaian memori saat lagu berhenti.
3. **Resiliensi Jaringan:** Aplikasi tidak boleh keluar paksa (force close) saat jaringan internet hilang secara mendadak.
4. **Kompatibilitas Versi:** Aplikasi dapat berjalan pada Android versi 8.0 (API 26) hingga Android versi 15 (API 35/37).

---

## BAB III: WORK BREAKDOWN STRUCTURE (WBS) DAN MANAJEMEN WAKTU

### 3.1 Struktur Rincian Kerja (WBS)
| Kode WBS | Tahapan Kerja | Keluaran / Deliverables |
|:---|:---|:---|
| 1.0 | Inisiasi dan Perencanaan | Dokumen PMP, SKPL, Kontrak Data JSON, dan Repositori Git. |
| 2.0 | Perancangan Sistem & UI | Dokumen SDD, Kamus Data, dan Styleguide Plus Jakarta Sans. |
| 3.0 | Pengembangan Modul Klien | Katalog, Form Request, Riwayat Meja, dan Cache SQLite. |
| 4.0 | Pengembangan Modul Host | MusicService, Notifikasi Sistem, dan Queue Listener Firebase. |
| 5.0 | Integrasi & Uji Coba | Skenario UAT 2 HP, Penanganan Error Jaringan, dan Bug Fixing. |
| 6.0 | Finalisasi & Presentasi | Build APK Final, Berita Acara Uji, dan Laporan Akhir. |

### 3.2 Matriks Pembagian Peran (RACI Matrix)
| WBS | Uraian Pekerjaan | Hasbi (Client) | Cecep Ridky Mulyana (Host) |
|:---:|:---|:---:|:---:|
| 1.0 | Perencanaan dan Dokumen MPTI | Penanggung Jawab (A/R) | Pendukung (C/R) |
| 2.0 | Desain Antarmuka dan Styleguide | Penanggung Jawab (A/R) | Konsultasi (C) |
| 3.0 | Implementasi Modul Pengunjung | Penanggung Jawab (A/R) | Informasi (I) |
| 4.0 | Implementasi Modul Barista & Audio | Informasi (I) | Penanggung Jawab (A/R) |
| 5.0 | Integrasi Firebase dan Uji 2 HP | Bersama (A/R) | Bersama (A/R) |
| 6.0 | Penyusunan Berkas Ujian Akhir | Penanggung Jawab (A/R) | Pendukung (R) |

### 3.3 Estimasi Biaya dan Sumber Daya
Pengembangan proyek ini memanfaatkan infrastruktur tanpa biaya langganan berbayar (Zero Budget Model):
- **Database Realtime:** Firebase Spark Tier (Batas kuota 100 koneksi simultan, 1 GB penyimpanan, 10 GB/bulan transfer data, mencukupi untuk simulasi kafe).
- **Penyimpanan Media:** Cloudinary Free Tier (Kuota 25 GB penyimpanan dan bandwidth media, mencukupi untuk katalog 100 file audio dan cover lagu).
- **Perangkat Keras Uji:** 2 unit ponsel pintar Android fisik dan 1 unit laptop pengembang dengan Android Studio.

---

## BAB IV: MANAJEMEN RISIKO DAN MITIGASI

| ID | Deskripsi Risiko | Tingkat | Strategi Mitigasi Terencana |
|:---:|:---|:---:|:---|
| RSK-01 | Koneksi internet di ruangan presentasi lambat atau terputus. | Tinggi | Menyediakan hotspot seluler cadangan dan sistem cache lokal SQLite. |
| RSK-02 | Proses upvote bersamaan menimbulkan selisih hitung. | Sedang | Menggunakan Firebase runTransaction() untuk penambahan nilai atomik. |
| RSK-03 | Layanan audio host dimatikan paksa oleh manajemen baterai OS. | Kritis | Menggunakan Foreground Service dengan notifikasi aktif berstatus Ongoing. |
| RSK-04 | Perbedaan versi Gradle pada komputer kedua pengembang. | Sedang | Mengunci versi Gradle wrapper pada versi 9.4.1 dan Target SDK 35/37. |

---

## LEMBAR PENGESAHAN DOKUMEN PERENCANAAN

Dokumen ini disusun sebagai acuan kerja resmi dalam perancangan dan implementasi proyek kolaborasi mata kuliah Pemrograman Mobile.

- **Pengembang 1 (Client Lead):** Hasbi As Shiddiq
- **Pengembang 2 (Host Lead):** Cecep Ridky Mulyana
- **Menyetujui, Dosen Pengampu:** Muhammad Prakarsa A.S., M.Kom.
