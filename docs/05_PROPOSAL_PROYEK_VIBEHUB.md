# PROPOSAL PROYEK PENGEMBANGAN APLIKASI MOBILE

## RANCANG BANGUN VIBEHUB: EKOSISTEM AUDIO KAFE DAN DIGITAL JUKEBOX KOLABORATIF BERBASIS ANDROID

- **Mata Kuliah:** Pemrograman Mobile
- **Dosen Pengampu:** Muhammad Prakarsa A.S., M.Kom.
- **Institusi:** Program Studi Teknik Informatika, Fakultas Komputer, Universitas Ma'soem
- **Tahun:** 2026

| No | Nama Mahasiswa | NIM | Peran dalam Tim |
|:---:|:---|:---:|:---|
| 1 | Hasbi As Shiddiq | *(Isi NIM)* | Client Jukebox Lead |
| 2 | Cecep Ridky Mulyana | *(Isi NIM)* | Host Audio Streaming Lead |

---

## BAB I: PENDAHULUAN

### 1.1 Latar Belakang
Musik latar merupakan bagian penting dari suasana kedai kopi atau kafe modern. Pemilihan lagu yang tepat dapat meningkatkan kenyamanan pengunjung selama beraktivitas, baik untuk bersantai maupun bekerja. Namun, pada praktiknya, pengelolaan permintaan lagu di banyak kafe masih dilakukan secara manual. Pengunjung harus berjalan ke meja kasir atau mengirim pesan singkat kepada barista agar lagu favoritnya diputar.

Proses manual tersebut sering menimbulkan kendala saat kafe berada pada jam ramai. Barista yang sibuk meracik minuman kerap lupa memutar lagu yang diminta. Di sisi lain, pengunjung tidak memiliki informasi mengenai urutan antrean lagu atau status permintaannya. Kondisi ini membuat interaksi antara pengunjung dan pengelola kafe kurang efisien.

Untuk menjawab permasalahan tersebut, dibutuhkan sebuah aplikasi mobile kolaboratif yang menghubungkan perangkat pengunjung dengan perangkat pemutar audio di meja barista secara langsung. Proyek VibeHub dirancang untuk menggabungkan konsep permintaan lagu (VibeQueue) dan pemutar musik streaming (MusicHub) ke dalam satu aplikasi terpadu berbasis Android.

### 1.2 Rumusan Masalah
1. Bagaimana merancang antarmuka pemesanan lagu berbasis nomor meja agar pengunjung dapat mengirim permintaan lagu tanpa mengganggu pekerjaan barista?
2. Bagaimana membangun sistem antrean lagu secara langsung (realtime) dengan fitur upvote agar urutan pemutaran lebih adil?
3. Bagaimana mengintegrasikan perangkat pengunjung dan perangkat pemutar audio kafe dalam satu ekosistem aplikasi menggunakan layanan awan?

### 1.3 Batasan Masalah
1. Aplikasi dikembangkan khusus untuk platform Android (minimal Android 7.0 / API 24) menggunakan bahasa pemrograman Java.
2. Aplikasi menggunakan satu file APK dengan dua pilihan peran di layar awal, yaitu Mode Pengunjung dan Mode Barista.
3. Pertukaran data antrean menggunakan Firebase Realtime Database, sedangkan penyimpanan berkas audio menggunakan Cloudinary.
4. Proyek ini tidak mencakup fitur transaksi pembayaran berbayar untuk request lagu.

### 1.4 Tujuan Proyek
1. Menghasilkan aplikasi mobile VibeHub yang dapat dijalankan pada dua perangkat berbeda secara bersamaan.
2. Menyediakan fitur katalog lagu, filter genre, pengajuan request meja, upvote antrean, dan berbagi tiket ke WhatsApp bagi pengunjung.
3. Menyediakan fitur pemutar audio streaming di latar belakang (Foreground Service) dan pemutaran lagu otomatis bagi barista.

### 1.5 Manfaat Proyek
- **Bagi Pengunjung Kafe:** Memudahkan pengajuan lagu favorit langsung dari meja dan memberikan kejelasan status antrean lagu.
- **Bagi Barista / Kafe:** Mengurangi beban kerja manual dalam mencatat permintaan lagu dan menjaga suasana kafe tetap sesuai selera pelanggan.
- **Bagi Mahasiswa:** Melatih kemampuan kolaborasi tim dalam mengintegrasikan dua modul aplikasi mobile berbasis cloud.

---

## BAB II: TINJAUAN TEKNOLOGI

### 2.1 Konsep Aplikasi Kolaboratif Client-Host
Aplikasi kolaboratif membutuhkan arsitektur di mana satu perangkat bertindak sebagai pengirim aksi (Client) dan perangkat lain bertindak sebagai pelaksana utama (Host). Pada VibeHub, ponsel pengunjung berperan sebagai Client yang mengirim data request, sedangkan ponsel barista yang terhubung ke speaker kafe berperan sebagai Host pemutar musik.

### 2.2 Teknologi yang Digunakan
| Komponen Teknologi | Fungsi dalam Proyek VibeHub |
|:---|:---|
| Android SDK (Java) | Pengembangan aplikasi native dengan Activity, RecyclerView, Adapter, dan Foreground Service. |
| Material Design 3 | Standar komponen antarmuka modern dengan tema gelap (OLED Dark Mode) dan font Plus Jakarta Sans. |
| Firebase Realtime DB | Basis data cloud untuk sinkronisasi antrean lagu dan jumlah upvote secara langsung antarperangkat. |
| Cloudinary CDN | Penyimpanan berkas audio MP3 dan gambar sampul album untuk keperluan streaming. |
| SQLite Database | Penyimpanan lokal pada perangkat pengunjung untuk menyimpan sesi meja, riwayat, dan cache lagu offline. |

---

## BAB III: GAMBARAN UMUM SISTEM

### 3.1 Konsep Satu Aplikasi Dua Peran
Untuk memudahkan instalasi dan demonstrasi pada dua perangkat, VibeHub menerapkan pola pemilihan peran pada layar pembuka (Role Selector). Pengguna dapat langsung memilih peran sesuai kebutuhannya:
1. **Mode Pengunjung (VibeQueue Client):** Menampilkan tiga menu utama, yaitu Antrean Live (beserta status Now Playing), Katalog Lagu (pencarian dan filter genre), serta Meja Saya (pengaturan sesi meja dan riwayat request).
2. **Mode Barista (MusicHub Host):** Menampilkan kontrol pemutar musik kafe, daftar antrean masuk dari meja pengunjung, layanan audio latar belakang (MusicService), serta pemutaran otomatis ke lagu berikutnya.

### 3.2 Alur Kerja Kolaborasi
1. Pengunjung memilih Mode Pengunjung, mengisi nama dan nomor meja, lalu memilih lagu dari katalog.
2. Data request dikirim ke node `/antrean_kafe` di Firebase dengan status awal `QUEUED`.
3. Perangkat barista menerima data antrean baru secara seketika melalui listener Firebase.
4. Pengunjung lain di kafe dapat menekan tombol upvote untuk menaikkan peringkat antrean lagu yang disukai.
5. Ketika lagu diputar di speaker kafe, status berubah menjadi `PLAYING` sehingga seluruh ponsel pengunjung menampilkan judul lagu yang sedang berkumandang.

---

## BAB IV: METODOLOGI DAN JADWAL PELAKSANAAN

### 4.1 Metode Pengembangan
Proyek ini dikerjakan menggunakan pendekatan Iterative Prototyping yang dibagi menjadi empat fase: Analisis Kebutuhan dan Perencanaan (MPTI), Pembangunan Modul Klien dan Host secara paralel, Integrasi Cloud Firebase, serta Pengujian Dua Perangkat (User Acceptance Testing).

### 4.2 Pembagian Tugas Tim
| Anggota Tim | Tanggung Jawab Utama |
|:---|:---|
| Hasbi As Shiddiq | Menyusun dokumen perencanaan MPTI, merancang antarmuka OLED Dark Mode, mengembangkan Mode Pengunjung (katalog, form request, upvote, tiket WhatsApp), dan SQLite lokal. |
| Cecep Ridky Mulyana | Mengembangkan Mode Barista, mengonfigurasi Foreground Audio Service, mengelola katalog audio Cloudinary, dan menangani listener antrean Firebase pada sisi Host. |

### 4.3 Jadwal Pelaksanaan Proyek
| Waktu | Kegiatan Utama | Target Luaran |
|:---:|:---|:---|
| Minggu 1 | Inisiasi proyek, penyusunan dokumen MPTI, SKPL, dan proposal. | Dokumen Perencanaan & Repo GitHub |
| Minggu 2 | Pembangunan UI Mode Pengunjung dan Mode Barista secara terpisah. | Tampilan & Database Lokal Selesai |
| Minggu 3 | Integrasi Firebase Realtime Database dan streaming audio Cloudinary. | Sinkronisasi 2 Perangkat Berjalan |
| Minggu 4 | Uji coba skenario UAT di kelas, perbaikan bug, dan penyusunan laporan akhir. | APK Final & Presentasi Proyek |

### 4.4 Rencana Anggaran Biaya
Proyek ini tidak memerlukan biaya sewa server karena menggunakan paket gratis (Free Tier) dari Firebase Spark Plan dan Cloudinary, serta memanfaatkan perangkat lunak sumber terbuka Android Studio dan GitHub.

---

## BAB V: PENUTUP
Proposal ini disusun sebagai acuan resmi pengembangan proyek kolaborasi aplikasi VibeHub pada mata kuliah Pemrograman Mobile. Dengan adanya pembagian tugas yang jelas serta arsitektur kolaborasi dua perangkat yang terukur, aplikasi ini diharapkan dapat selesai tepat waktu dan memberikan solusi nyata bagi permasalahan pemesanan musik di kafe.

---

## LEMBAR PENGESAHAN PROPOSAL PROYEK
- **Ketua Tim (Client Lead):** Hasbi As Shiddiq
- **Anggota Tim (Host Lead):** Cecep Ridky Mulyana
- **Menyetujui, Dosen Pengampu:** Muhammad Prakarsa A.S., M.Kom.
