# SOFTWARE TEST PLAN (STP) DAN SKENARIO USER ACCEPTANCE TESTING (UAT)

## PANDUAN PENGUJIAN DAN DEMO KOLABORASI DUA PERANGKAT VIBEHUB

- **Mata Kuliah:** Pemrograman Mobile
- **Dosen Pengampu:** Muhammad Prakarsa A.S., M.Kom.
- **Institusi:** Universitas Ma'soem, Fakultas Komputer, Program Studi Teknik Informatika
- **Penguji / Pengembang:** Hasbi As Shiddiq & Cecep Ridky Mulyana
- **Versi Dokumen:** 2.0
- **Tanggal:** 30 November 2026

---

## BAB I: RENCANA PENGUJIAN PERANGKAT LUNAK

### 1.1 Tujuan Pengujian
Pengujian ini bertujuan memverifikasi bahwa:
1. Seluruh fungsi pada Mode Pengunjung dan Mode Barista berjalan sesuai dengan dokumen kebutuhan fungsional (FR-01 sampai FR-12).
2. Sinkronisasi data antara kedua perangkat ponsel berjalan tanpa hambatan melalui Firebase Realtime Database.
3. Layanan pemutaran audio di latar belakang (Foreground Service) tetap stabil saat layar ponsel dimatikan.
4. Aplikasi mampu menangani kondisi kegagalan koneksi internet secara aman tanpa terjadi force close.

### 1.2 Lingkungan Pengujian (Test Environment)
| Parameter Lingkungan | Spesifikasi Uji |
|:---|:---|
| Perangkat A (Pengunjung) | Ponsel Android Fisik / Emulator (Android 14/15, Layar 1080x2400). |
| Perangkat B (Barista) | Ponsel Android Fisik (Android 12/13/14, Terhubung ke Speaker Audio). |
| Koneksi Jaringan | WiFi Kafe / Tethering Seluler 4G LTE dengan latensi rata-rata 30-70 ms. |
| Layanan Cloud | Firebase Realtime Database (Region Asia-Southeast1) dan Cloudinary CDN. |

---

## BAB II: MATRIKS KASUS UJI FUNGSIONAL (TEST CASES)

### 2.1 Kasus Uji Positif (Alur Operasional Normal)
| ID Uji | Aksi di HP Pengunjung | Aksi di HP Barista | Hasil yang Diharapkan |
|:---:|:---|:---|:---|
| TC-POS-01 | Pilih Mode Pengunjung di layar awal. | - | Masuk ke dashboard jukebox dan form pemilihan nomor meja. |
| TC-POS-02 | Pilih Meja 05, lalu cari lagu di katalog. | - | Daftar lagu tersaring sesuai kata kunci dan filter genre. |
| TC-POS-03 | Kirim request lagu Sialan untuk Meja 05. | Buka antrean kafe. | Lagu muncul di antrean host dalam waktu <= 1.5 detik. |
| TC-POS-04 | Tekan tombol upvote pada antrean lagu. | Memantau skor antrean. | Nilai vote bertambah 1 dan posisi antrean otomatis naik. |
| TC-POS-05 | Buka layar Now Playing. | Tekan tombol Play lagu antrean. | Lagu terputar lewat speaker dan status di klien jadi PLAYING. |
| TC-POS-06 | Memantau layar klien. | Lagu selesai berputar penuh. | Status berubah jadi COMPLETED dan lagu berikutnya terputar otomatis. |
| TC-POS-07 | Tekan tombol Bagikan Struk Request. | - | Android membuka aplikasi WhatsApp dengan draf pesan otomatis. |

### 2.2 Kasus Uji Negatif dan Validasi Input
| ID Uji | Kondisi Masukan Salah | Reaksi Sistem | Status Validasi |
|:---:|:---|:---|:---:|
| TC-NEG-01 | Kirim request tanpa memilih nomor meja. | Muncul pesan peringatan: Harap pilih nomor meja terlebih dahulu. | Berhasil Ditangani |
| TC-NEG-02 | Mengirimkan catatan request melebihi 150 karakter. | Form memotong teks otomatis pada batas 150 karakter. | Berhasil Ditangani |
| TC-NEG-03 | Mencoba upvote dua kali pada sesi meja yang sama. | Tombol dinonaktifkan dengan pesan: Anda sudah mendukung lagu ini. | Berhasil Ditangani |
| TC-NEG-04 | Mencoba membatalkan lagu yang statusnya sudah PLAYING. | Aksi ditolak dengan pesan: Lagu sedang diputar, tidak dapat dibatalkan. | Berhasil Ditangani |

### 2.3 Kasus Uji Ketahanan Jaringan dan Sistem
| ID Uji | Skenario Uji Ekstrem | Perilaku Sistem | Kriteria Kelulusan |
|:---:|:---|:---|:---|
| TC-EDG-01 | Koneksi internet mati saat membuka katalog lagu. | Aplikasi membaca salinan katalog lokal dari SQLite. | Katalog tetap tampil tanpa force close. |
| TC-EDG-02 | Layar ponsel barista dimatikan saat lagu sedang diputar. | Foreground Service mempertahankan pemutaran audio. | Musik tetap berbunyi tanpa jeda atau distorsi. |
| TC-EDG-03 | Dua ponsel klien menekan upvote pada detik yang sama. | Firebase Transaction menjalankan perhitungan berurutan. | Skor akhir bertambah tepat 2 tanpa selisih hitung. |

---

## BAB III: BERITA ACARA PENGUJIAN DAN PENILAIAN DOSEN

Lembar ini digunakan oleh dosen pengampu untuk memverifikasi demonstrasi langsung ekosistem VibeHub menggunakan 2 unit ponsel di hadapan penguji.

| No | Kriteria Penilaian Demonstrasi | Hasil Verifikasi | Catatan Evaluasi Dosen |
|:---:|:---|:---:|:---|
| 1 | Kemampuan memilih Mode Pengunjung dan Mode Barista. | [  ] Lulus   [  ] Tidak | |
| 2 | Pengiriman request lagu dari HP 1 ke antrean HP 2. | [  ] Lulus   [  ] Tidak | |
| 3 | Pembaruan skor upvote secara realtime di kedua HP. | [  ] Lulus   [  ] Tidak | |
| 4 | Pemutaran audio streaming di latar belakang pada HP 2. | [  ] Lulus   [  ] Tidak | |
| 5 | Transisi pemutaran lagu berikutnya secara otomatis. | [  ] Lulus   [  ] Tidak | |
| 6 | Penyusunan dokumen perencanaan dan kerapian kode. | [  ] Lulus   [  ] Tidak | |

---

## LEMBAR PENGESAHAN DOKUMEN PERENCANAAN

Dokumen ini disusun sebagai panduan pengujian resmi untuk demonstrasi proyek kolaborasi mata kuliah Pemrograman Mobile.

- **Pengembang 1 (Client Lead):** Hasbi As Shiddiq
- **Pengembang 2 (Host Lead):** Cecep Ridky Mulyana
- **Menyetujui, Dosen Pengampu:** Muhammad Prakarsa A.S., M.Kom.
