# SYSTEM DESIGN DOCUMENT (SDD) DAN PANDUAN ANTARMUKA PENGGUNA (UI/UX)

## ARSITEKTUR PERANGKAT LUNAK DAN STANDAR VISUAL VIBEHUB

- **Mata Kuliah:** Pemrograman Mobile
- **Dosen Pengampu:** Muhammad Prakarsa A.S., M.Kom.
- **Institusi:** Universitas Ma'soem, Fakultas Komputer, Program Studi Teknik Informatika
- **Pengembang:** Hasbi As Shiddiq & Cecep Ridky Mulyana
- **Versi Dokumen:** 2.0
- **Tanggal:** 30 November 2026

---

## BAB I: ARSITEKTUR SISTEM DAN TOPOLOGI KOLABORASI

### 1.1 Topologi Dua Perangkat (Host dan Klien)
VibeHub mengimplementasikan arsitektur Client-Server terdistribusi secara peer-like menggunakan Firebase Realtime Database sebagai perantara pertukaran data (Message Broker):
- **Perangkat Klien (Mode Pengunjung):** Berjalan pada ponsel pengunjung kafe. Mengakses katalog lagu, menyimpan sesi nomor meja, mengirimkan request ke cloud, dan memantau status pemutaran secara realtime.
- **Perangkat Host (Mode Barista):** Berjalan pada ponsel barista yang terhubung ke sound system kafe via Bluetooth atau kabel audio aux. Mengambil antrean dari cloud, menyiarkan streaming audio dari Cloudinary, dan mengirimkan update status antrean ke cloud.
- **Jaringan Awan (Cloud Broker):** Menyediakan sinkronisasi data waktu nyata dengan latensi rendah (< 1 detik) melalui protokol WebSocket terenkripsi SSL.

### 1.2 Alur Komunikasi Antara Pengunjung dan Barista
1. Pengunjung membuka katalog di ponselnya, memilih lagu, mengisikan nomor meja, lalu menekan tombol Kirim Request.
2. Ponsel pengunjung membuat objek JSON request berstatus PENDING dan melakukan push ke node Firebase `/antrean_kafe`.
3. Firebase secara otomatis memicu listener `onChildAdded` pada ponsel barista.
4. Ponsel barista menampilkan lagu tersebut ke dalam antrean putar kafe.
5. Saat giliran tiba, ponsel barista memutar file audio dari Cloudinary dan mengubah status lagu menjadi PLAYING.
6. Ponsel pengunjung menerima pembaruan status tersebut seketika dan menampilkan kartu Now Playing pada layar.

---

## BAB II: PERANCANGAN BASIS DATA DAN KAMUS DATA

### 2.1 Skema Basis Data Lokal SQLite (Klien)
Penyimpanan lokal pada ponsel pengunjung menggunakan SQLite untuk menjamin ketersediaan data saat koneksi internet terganggu:

#### a. Tabel `tbl_session_meja` (Sesi Aktif Pengunjung)
| Nama Kolom | Tipe Data | Constraint | Keterangan |
|:---:|:---:|:---:|:---|
| session_id | INTEGER | PK, Auto | Identifikator sesi lokal. |
| nama_pengunjung | TEXT | NOT NULL | Nama pengunjung yang dimasukkan. |
| nomor_meja | TEXT | NOT NULL | Nomor meja kafe (misal Meja 05). |
| created_at | DATETIME | DEFAULT Now | Waktu pertama kali sesi dibuat. |

#### b. Tabel `tbl_cached_songs` (Salinan Offline Katalog Lagu)
| Nama Kolom | Tipe Data | Constraint | Keterangan |
|:---:|:---:|:---:|:---|
| song_id | TEXT | PK | ID unik lagu dari cloud. |
| judul | TEXT | NOT NULL | Judul lagu. |
| artis | TEXT | NOT NULL | Nama artis atau penyanyi. |
| genre | TEXT | NULL | Kategori genre (Pop, Indie, Akustik, R&B). |
| durasi | TEXT | NULL | Format menit dan detik (contoh 03:45). |
| cover_url | TEXT | NULL | URL tautan gambar album di Cloudinary. |
| audio_url | TEXT | NOT NULL | URL file stream audio MP3 di Cloudinary. |

### 2.2 Skema Kontrak Data Firebase Realtime Database
Struktur data cloud disepakati secara ketat agar kedua aplikasi kompatibel tanpa kesalahan deserialisasi:

```json
// Path: /lagu/{song_id}
{
  "id": "song_101",
  "judul": "Sialan",
  "artis": "Adrian Khalif x Juicy Luicy",
  "genre": "Indo Pop",
  "durasi": "03:45",
  "coverUrl": "https://res.cloudinary.com/ouo0hwmp/image/upload/covers/sialan.jpg",
  "audioUrl": "https://res.cloudinary.com/ouo0hwmp/video/upload/audio/sialan.mp3"
}

// Path: /antrean_kafe/{queue_id}
{
  "queueId": "-OgZ123ABCxyz",
  "songId": "song_101",
  "judul": "Sialan",
  "artis": "Adrian Khalif x Juicy Luicy",
  "pemesanNama": "Hasbi As Shiddiq",
  "noMeja": "Meja 05",
  "catatan": "Selamat ulang tahun untuk teman di Meja 05!",
  "upvotes": 4,
  "status": "PLAYING",
  "timestamp": 1732964400000
}
```

---

## BAB III: PANDUAN DESAIN DAN STANDAR ANTARMUKA (UI/UX)

### 3.1 Standar Tipografi Plus Jakarta Sans
Aplikasi menggunakan rumpun huruf Plus Jakarta Sans untuk memberikan keterbacaan yang tinggi:
- **Plus Jakarta Sans Bold:** Digunakan pada nama aplikasi, judul header halaman, dan kartu lagu utama (ukuran 18sp sampai 24sp).
- **Plus Jakarta Sans SemiBold:** Digunakan pada sub-judul, nama artis di katalog, tombol aksi, dan label status (ukuran 13sp sampai 15sp).
- **Plus Jakarta Sans Regular:** Digunakan pada teks deskripsi, catatan pengunjung, dan informasi bantuan (ukuran 11sp sampai 12.5sp).

### 3.2 Palet Warna Baku (Design Tokens)
| Token Warna | Kode Hex | Penggunaan Komponen |
|:---:|:---:|:---|
| Latar Belakang | `#0D0D12` | Warna latar belakang dasar layar (OLED Dark Mode). |
| Permukaan Kartu | `#17171F` | Warna dasar kontainer kartu dan panel navigasi. |
| Garis Tepi Kartu | `#2A2A38` | Garis tepi tipis 1.2dp untuk memisahkan bidang pandang. |
| Aksen Hijau | `#1DB954` | Warna aksi utama, tombol Masuk Pengunjung, dan status Online. |
| Aksen Ungu | `#8B5CF6` | Warna aksen khusus untuk Mode Barista dan kontrol audio. |
| Aksen Biru Cyan | `#06B6D4` | Warna identitas Digital Jukebox dan ikon request antrean. |
| Teks Utama | `#FFFFFF` | Warna teks judul dengan kontras maksimal pada tema gelap. |
| Teks Sekunder | `#A0A0B2` | Warna teks penjelas, nama artis, dan durasi waktu. |

### 3.3 Komponen Antarmuka Terstandar
- **Kelengkungan Sudut (Corner Radius):** 22dp untuk kartu utama, 14dp sampai 16dp untuk tombol dan kotak input.
- **Elevasi:** 0dp dengan stroke 1dp sampai 1.2dp untuk menghasilkan tampilan datar modern yang rapi tanpa bayangan berlebihan.
- **Umpan Balik Sentuhan:** Menggunakan ripple transparan (`#22FFFFFF`) untuk memberikan respon visual saat tombol disentuh pengguna.

---

## LEMBAR PENGESAHAN DOKUMEN PERENCANAAN

Dokumen ini disusun sebagai acuan teknis perancangan antarmuka dan sistem basis data aplikasi VibeHub.

- **Pengembang 1 (Client Lead):** Hasbi As Shiddiq
- **Pengembang 2 (Host Lead):** Cecep Ridky Mulyana
- **Menyetujui, Dosen Pengampu:** Muhammad Prakarsa A.S., M.Kom.
