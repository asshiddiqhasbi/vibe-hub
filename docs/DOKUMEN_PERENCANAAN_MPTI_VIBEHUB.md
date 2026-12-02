# DOKUMEN PERENCANAAN PROYEK TEKNOLOGI INFORMASI (MPTI) & SPESIFIKASI KEBUTUHAN PERANGKAT LUNAK (SKPL / SRS)

---

## EKOSISTEM AUDIO KAFE KOLABORATIF
### *"VibeQueue (Client Jukebox) x MusicHub (Host Music Player)"*

- **Mata Kuliah:** Pemrograman Mobile
- **Dosen Pengampu:** Muhammad Prakarsa A.S., M.Kom.
- **Institusi:** Universitas Ma'soem — Fakultas Komputer — Program Studi Teknik Informatika
- **Tahun Akademik:** 2026/2027
- **Versi Dokumen:** 1.0 (Final Planning Baseline)
- **Tanggal Penyusunan:** 30 November 2026

---

### TIM PENGEMBANG & PEMBAGIAN PERAN (RACI MATRIX)

| No | Nama Mahasiswa | NIM | Peran Utama | Tanggung Jawab Proyek |
|:---|:---|:---|:---|:---|
| 1 | **Hasbi As Shiddiq** | *(Isi NIM Hasbi)* | **Project Lead & Client Engineer** | Pengembangan aplikasi **VibeQueue** (`com.example.vibequeue`): UI/UX Client, Sistem Pemilihan & Request Lagu Meja, Live Upvote Queue, Validasi Meja, SQLite & Sinkronisasi Firebase. |
| 2 | *(Nama Teman / Partner)* | *(Isi NIM Partner)* | **Audio & Host Backend Engineer** | Pengembangan aplikasi **MusicHub** (`com.example.musichub`): UI/UX Host, Audio Streaming Service, Manajemen Katalog Cloudinary, Integrasi Firebase Realtime Database Host. |

---

## DAFTAR ISI

1. **BAB I: PROJECT CHARTER & RUANG LINGKUP (SCOPE MANAGEMENT)**
   - 1.1 Latar Belakang & Identifikasi Masalah
   - 1.2 Tujuan & Sasaran Proyek
   - 1.3 Ruang Lingkup Proyek (*Scope Statement*)
   - 1.4 Batasan & Asumsi Proyek (*Assumptions & Constraints*)
   - 1.5 Deliverables Utama Proyek
2. **BAB II: SPESIFIKASI KEBUTUHAN SISTEM (SRS / SKPL)**
   - 2.1 Deskripsi Umum Sistem
   - 2.2 Kebutuhan Fungsional (*Functional Requirements - FR*)
     - 2.2.1 Modul VibeQueue (Client - Pengunjung Kafe)
     - 2.2.2 Modul MusicHub (Host - Barista / Sound System Kafe)
   - 2.3 Kebutuhan Non-Fungsional (*Non-Functional Requirements - NFR*)
   - 2.4 Karakteristik Pengguna (*User Persona*)
3. **BAB III: ARSITEKTUR SISTEM & KONTRAK DATA KOLABORASI**
   - 3.1 Diagram Arsitektur Ekosistem Kolaborasi
   - 3.2 Diagram Alur Data (*Data Flow & Interaction Diagram*)
   - 3.3 Skema & Kontrak Data Firebase Realtime Database
   - 3.4 State Machine & Siklus Hidup Antrean (*Queue Lifecycle*)
4. **BAB IV: WORK BREAKDOWN STRUCTURE (WBS) & JADWAL PROYEK**
   - 4.1 Work Breakdown Structure (Level 1 s/d Level 3)
   - 4.2 Matriks Tanggung Jawab (RACI Matrix)
   - 4.3 Jadwal Pelaksanaan & Milestone (*Gantt Chart & Sprint Plan*)
5. **BAB V: MANAJEMEN RISIKO (RISK MANAGEMENT PLAN)**
   - 5.1 Identifikasi & Penilaian Risiko
   - 5.2 Rencana Mitigasi Risiko
6. **BAB VI: RENCANA PENGUJIAN KOLABORASI (TEST CASE / UAT)**
   - 6.1 Matriks Skenario Uji 2 Perangkat (*Multi-Device Live Demo*)
   - 6.2 Kriteria Keberhasilan Demo di Depan Dosen

---

## BAB I: PROJECT CHARTER & RUANG LINGKUP (SCOPE MANAGEMENT)

### 1.1 Latar Belakang & Identifikasi Masalah
Dalam atmosfer industri *food and beverages* (F&B) modern, khususnya kafe dan *coffee shop*, musik merupakan elemen krusial pembentuk *ambience* dan kenyamanan pengunjung. Namun, sistem pemutaran musik di kafe saat ini menghadapi beberapa kelemahan mendasar:
1. **Request Lagu Manual yang Tidak Efisien:** Pengunjung yang ingin me-request lagu favoritnya harus memanggil barista, menulis di secarik kertas, atau mengirim pesan WhatsApp ke nomor kafe yang kerap terabaikan saat jam sibuk (*rush hour*).
2. **Ketidakpastian Antrean (*Queue Uncertainty*):** Pengunjung tidak mengetahui apakah lagunya diterima, berada di urutan antrean ke berapa, atau bahkan ditolak oleh pengelola kafe.
3. **Monopoli Selera Musik:** Playlist kafe seringkali hanya ditentukan secara sepihak oleh selera barista yang sedang bertugas, tanpa melibatkan preferensi audiens pengunjung yang ada di ruangan.
4. **Belum Adanya Interkoneksi Mobile 2 Arah:** Sebagian besar tugas kuliah pemrograman mobile hanya berfokus pada aplikasi *single-standalone* (1 HP saja), belum mendemonstrasikan kekuatan ekosistem mobile interkoneksi (*client-host collaboration*) secara nyata.

### 1.2 Tujuan & Sasaran Proyek
Tujuan utama dari proyek ini adalah:
1. Merancang dan mengimplementasikan ekosistem aplikasi mobile kolaboratif 2-arah berbasis Android yang menghubungkan **Pengunjung Kafe (Client)** dengan **Sound System Kafe (Host)**.
2. Mengembangkan aplikasi **VibeQueue** sebagai *digital jukebox* bagi pengunjung untuk mencari lagu, mengirimkan request berdasarkan nomor meja, memantau posisi antrean secara live, dan memberikan *upvote* pada lagu yang disukai.
3. Memadukan dengan aplikasi **MusicHub** sebagai aplikasi pemutar musik *host* yang menangani pemutaran audio di latar belakang (*Foreground Audio Service*), memproses antrean masuk dari cloud, serta memutar lagu secara otomatis.
4. Memenuhi standar akademis mata kuliah **Pemrograman Mobile** dan kaidah **Manajemen Proyek Teknologi Informasi (MPTI)** di bawah bimbingan dosen pengampu Muhammad Prakarsa A.S., M.Kom.

### 1.3 Ruang Lingkup Proyek (*Scope Statement*)
#### A. In-Scope (Termasuk dalam Pekerjaan):
- **VibeQueue (Client App):**
  - Pemilihan nomor meja dan identitas pengunjung tanpa registrasi rumit.
  - Pencarian katalog lagu dan filter kategori (Pop, Indie, Akustik, R&B, dll).
  - Form pengajuan request lagu dengan pesan/dedikasi khusus.
  - Tampilan *Live Cafe Queue* dengan indikator status (*Now Playing*, *Up Next*, *In Queue*).
  - Fitur interaktif *Upvote* lagu untuk menaikkan prioritas antrean.
  - Kartu tiket digital request dan fitur berbagi struk ke WhatsApp (*Implicit Intent*).
- **MusicHub (Host App):**
  - Katalog lagu online dengan penyimpanan audio & artwork di Cloudinary.
  - Pemutaran audio streaming menggunakan Android `MediaPlayer` / `Service` dengan *notification controls*.
  - Sinkronisasi antrean kafe masuk secara realtime melalui Firebase Realtime Database.
  - Kontrol antrean oleh barista (Putar Sekarang, Lewati, Hapus Antrean).
- **Backend & Integrasi:**
  - Firebase Realtime Database sebagai perantara pertukaran data waktu nyata (*Realtime Message Broker*) antar 2 aplikasi.
  - Kontrak skema data JSON yang seragam antara VibeQueue dan MusicHub.

#### B. Out-of-Scope (Tidak Termasuk dalam Proyek):
- Sistem pembayaran/monetisasi request berbayar (fokus pada fungsionalitas kolaborasi).
- Fitur chat pribadi langsung antar pengunjung kafe.
- Hak cipta komersial *royalty licensing* audio (skala simulasi akademik perkuliahan).

### 1.4 Batasan & Asumsi Proyek (*Assumptions & Constraints*)
1. **Platform OS:** Android 8.0 (Oreo, API 26) ke atas hingga Android 15 (Vanilla Ice Cream, API 35/37).
2. **Bahasa Pemrograman:** Java Native (Android SDK) dengan arsitektur Activity, Service, Adapter, dan Model.
3. **Konektivitas:** Kedua perangkat (HP Client dan HP Host) terhubung ke jaringan internet (WiFi kafe atau data seluler) untuk mengakses Firebase Realtime Database & Cloudinary.
4. **Dependensi Cloud:** Menggunakan Firebase Realtime Database (Region Asia-Southeast1) dan Cloudinary untuk hosting file media tanpa biaya server mandiri.

### 1.5 Deliverables Utama Proyek
1. Berkas APK VibeQueue (`vibequeue-client-debug.apk`).
2. Berkas APK MusicHub (`musichub-host-debug.apk`).
3. Repositori Source Code terstruktur di Android Studio.
4. Dokumen Perencanaan MPTI & SKPL/SRS lengkap.
5. Panduan Pengujian & Skenario Demo Kolaborasi 2 Perangkat.

---

## BAB II: SPESIFIKASI KEBUTUHAN SISTEM (SRS / SKPL)

### 2.1 Deskripsi Umum Sistem
Ekosistem ini terdiri dari dua aplikasi mobile independen yang saling berkomunikasi melalui *Cloud Database Broker* (Firebase Realtime Database):
- **VibeQueue** berperan sebagai *Front-facing Customer Terminal*.
- **MusicHub** berperan sebagai *Central Audio Controller / Barista Dashboard*.

```
+---------------------------+                +-------------------------------+
|  VibeQueue (Client App)   |                |    MusicHub (Host App)        |
|  - Pengunjung di Meja 04  |                |    - Barista / Cafe Speaker   |
|  - Request Lagu           |                |    - Foreground Audio Service |
|  - Upvote Antrean         |                |    - Audio Streaming Player   |
+-------------+-------------+                +---------------+---------------+
              |                                              ^
              | Push Request / Upvote                        | Listen & Play
              v                                              |
      +--------------------------------------------------------------+
      |               Firebase Realtime Database                     |
      |   Node: /lagu (Katalog) & /antrean_kafe (Live Queue)         |
      +--------------------------------------------------------------+
```

---

### 2.2 Kebutuhan Fungsional (*Functional Requirements - FR*)

#### 2.2.1 Modul VibeQueue (Aplikasi Client - Pengunjung)

| Kode Kebutuhan | Nama Kebutuhan | Deskripsi Fungsional | Prioritas |
|:---|:---|:---|:---:|
| **FR-VQ-01** | Pengaturan Sesi Meja | Pengguna dapat memasukkan nama pengunjung dan memilih nomor meja (Meja 01 s/d Meja 20) yang disimpan pada `SharedPreferences`. | High |
| **FR-VQ-02** | Penjelajahan Katalog Lagu | Pengguna dapat melihat daftar lagu yang tersedia di kafe, memfilter berdasarkan genre musik, serta melakukan pencarian berdasarkan judul atau nama artis. | High |
| **FR-VQ-03** | Pengajuan Request Lagu | Pengguna dapat memilih lagu dari katalog dan mengirimkan permohonan pemutaran lagu beserta pesan/catatan khusus ke antrean kafe. | Critical |
| **FR-VQ-04** | Pemantauan Live Queue | Pengguna dapat melihat daftar antrean lagu secara live yang diurutkan berdasarkan status (*Now Playing*, *Up Next*) dan skor *upvote*. | Critical |
| **FR-VQ-05** | Upvote / Vote Antrean | Pengguna dapat memberikan dukungan (*upvote*) pada lagu di antrean untuk meningkatkan prioritas pemutaran. Sistem membatasi 1 vote per request per sesi. | Medium |
| **FR-VQ-06** | Riwayat & Struk Digital | Pengguna dapat melihat riwayat request pribadi mereka, status apakah lagu sudah diputar, serta membagikan bukti tiket request ke WhatsApp via *Implicit Intent*. | Medium |
| **FR-VQ-07** | Pembatalan Request Mandiri | Pengguna dapat membatalkan atau mengubah catatan pada request lagu miliknya selama lagu tersebut masih berstatus *PENDING*. | Low |

#### 2.2.2 Modul MusicHub (Aplikasi Host - Barista / Pengelola Kafe)

| Kode Kebutuhan | Nama Kebutuhan | Deskripsi Fungsional | Prioritas |
|:---|:---|:---|:---:|
| **FR-MH-01** | Manajemen Katalog Lagu | Host mengelola daftar lagu (judul, artis, durasi, URL audio Cloudinary, URL artwork) yang tersinkronisasi di node `/lagu`. | High |
| **FR-MH-02** | Realtime Queue Listener | Aplikasi mendengarkan (*listen*) penambahan atau perubahan antrean lagu pada node `/antrean_kafe` secara seketika (*event-driven*). | Critical |
| **FR-MH-03** | Background Audio Streaming | Host memutar lagu secara streaming menggunakan `MusicService` (Foreground Service dengan notifikasi sistem) agar musik tidak terhenti saat layar mati. | Critical |
| **FR-MH-04** | Otomatisasi Antrean (*Auto-Play*) | Saat lagu yang sedang diputar selesai (*OnCompletionListener*), sistem secara otomatis menandai status lagu tersebut menjadi *COMPLETED* dan memutar lagu urutan berikutnya yang berstatus *PENDING*. | Critical |
| **FR-MH-05** | Kontrol Playback Manual | Barista memiliki kontrol untuk Play, Pause, Next Track (Skip), atau menghapus lagu dari antrean apabila lagu tidak sesuai kebijakan kafe. | High |
| **FR-MH-06** | Sinkronisasi Status Pemutaran | Host memperbarui status pemutaran di cloud (`status: "PLAYING"`, `current_position`) sehingga seluruh HP pengunjung dapat melihat lagu yang sedang berkumandang di kafe. | High |

---

### 2.3 Kebutuhan Non-Fungsional (*Non-Functional Requirements - NFR*)

| Kategori | Parameter | Spesifikasi & Standar yang Diterapkan |
|:---|:---|:---|
| **Performa & Latensi** | *Sync Latency* | Waktu pembaruan data antara submit request di Client sampai tampil di Host maksimal **$\le$ 1.5 detik** pada koneksi internet standar (4G / WiFi). |
| **Stabilitas** | *Memory Leak Prevention* | Pemutar audio pada MusicHub menggunakan *Foreground Service* dengan pelepasan *resources* (`MediaPlayer.release()`) secara teratur untuk mencegah *crash Out-of-Memory*. |
| **Keandalan** | *Offline Resilience* | VibeQueue memiliki *cache* database lokal (SQLite) sehingga antrean dan katalog tetap dapat dibaca oleh pengguna saat koneksi internet sempat terputus. |
| **Antarmuka (UI/UX)** | *Responsiveness* | UI dirancang dengan prinsip Android Material 3, tipografi bersih (Roboto/Sans-Serif), kontras warna modern (*Dark Tone* untuk estetika kafe malam), dan *touch feedback* interaktif. |
| **Kompatibilitas** | *OS Coverage* | Mendukung Android API level 26 (Android 8.0 Oreo) hingga API level 35 (Android 15) dengan arsitektur Gradle yang kompatibel. |

---

## BAB III: ARSITEKTUR SISTEM & KONTRAK DATA KOLABORASI

### 3.1 Diagram Arsitektur Ekosistem

```
                  +-----------------------------------+
                  |         ARSITEKTUR CLOUD          |
                  |                                   |
                  |  1. Firebase Realtime Database    |
                  |     - Node: /lagu                 |
                  |     - Node: /antrean_kafe         |
                  |  2. Cloudinary CDN                |
                  |     - Hosting Berkas MP3 Audio    |
                  |     - Hosting Berkas Cover Seni   |
                  +-----------------+-----------------+
                                    ^
                 JSON Sync (Read/Write)
                                    v
     +------------------------------+------------------------------+
     |                                                             |
+----+-----------------------+                      +--------------+-------------+
|    APLIKASI KLIEN          |                      |    APLIKASI HOST           |
|    "VibeQueue"             |                      |    "MusicHub"              |
|  - Model: Song & Queue     |                      |  - Service: MusicService   |
|  - Local DB: SQLite Helper |                      |  - Engine: MediaPlayer    |
|  - UI: BottomNav (3 Tab)   |                      |  - UI: Vinyl Spin & Queue  |
|  - Role: Customer / Meja   |                      |  - Role: Sound System Kafe |
+----------------------------+                      +----------------------------+
```

---

### 3.2 Diagram Alur Data (*Collaboration Flowchart*)

```mermaid
sequenceDiagram
    autonumber
    actor Pengunjung as Pengunjung (VibeQueue)
    participant ClientDB as VibeQueue SQLite & UI
    participant Firebase as Firebase Realtime DB
    participant HostApp as MusicHub (Host Barista)
    participant SoundSystem as Cafe Speaker (Audio Service)

    Pengunjung->>ClientDB: Buka Katalog & Pilih Lagu
    Pengunjung->>ClientDB: Input No. Meja (Meja 05) & Catatan
    ClientDB->>Firebase: Push data ke `/antrean_kafe` (Status: PENDING)
    Firebase-->>HostApp: Event onChildAdded / onDataChange
    HostApp->>HostApp: Tambahkan lagu ke antrean pemutaran
    Note over HostApp,SoundSystem: Lagu sebelumnya selesai diputar
    HostApp->>Firebase: Update status antrean menjadi "PLAYING"
    HostApp->>SoundSystem: Stream audio MP3 dari Cloudinary
    Firebase-->>ClientDB: Event onDataChange (Status Update)
    ClientDB->>Pengunjung: Tampilan Now Playing berubah: "Sedang Diputar!"
```

---

### 3.3 Skema & Kontrak Data Firebase Realtime Database

Agar kedua aplikasi dapat berkomunikasi tanpa konflik tipe data, disepakati kontrak skema JSON terstandar sebagai berikut:

#### 1. Node Katalog Lagu: `/lagu/{song_id}`
Node ini dikelola oleh MusicHub sebagai katalog master lagu yang tersedia di kafe.
```json
{
  "id": "song_001",
  "judul": "Sialan",
  "artis": "Adrian Khalif x Juicy Luicy",
  "genre": "Indo Pop",
  "durasi": "03:45",
  "cover_url": "https://res.cloudinary.com/ouo0hwmp/image/upload/v1/covers/sialan.jpg",
  "audio_url": "https://res.cloudinary.com/ouo0hwmp/video/upload/v1/audio/sialan.mp3",
  "is_active": true
}
```

#### 2. Node Antrean Kafe: `/antrean_kafe/{queue_id}`
Node ini digunakan bersama: VibeQueue melakukan *write* permohonan & upvote, MusicHub melakukan *read* dan *update status pemutaran*.
```json
{
  "queue_id": "-OgN_7x89KLaBCdeF",
  "song_id": "song_001",
  "judul": "Sialan",
  "artis": "Adrian Khalif x Juicy Luicy",
  "cover_url": "https://res.cloudinary.com/ouo0hwmp/image/upload/v1/covers/sialan.jpg",
  "audio_url": "https://res.cloudinary.com/ouo0hwmp/video/upload/v1/audio/sialan.mp3",
  "pemesan_nama": "Hasbi As Shiddiq",
  "no_meja": "Meja 05",
  "catatan_request": "Selamat ulang tahun untuk teman kami di Meja 05!",
  "upvote_count": 4,
  "status": "PLAYING",
  "created_at": 1732964400000,
  "updated_at": 1732964520000
}
```

#### 3. Nilai Definisi Status Antrean (*Status Enum*):
- `PENDING`: Permohonan baru masuk, menunggu giliran putar.
- `PLAYING`: Lagu sedang aktif diputar melalui *sound system* kafe.
- `COMPLETED`: Lagu telah selesai diputar secara penuh.
- `SKIPPED`: Lagu dilewati atau dibatalkan oleh barista.

---

## BAB IV: WORK BREAKDOWN STRUCTURE (WBS) & JADWAL PROYEK

### 4.1 Work Breakdown Structure (Level 1 s/d Level 3)

```
1.0 PROYEK KOLABORASI AUDIO KAFE (VIBEQUEUE X MUSICHUB)
  ├── 1.1 Inisiasi & Analisis Kebutuhan
  │     ├── 1.1.1 Identifikasi Problem Statement & Solusi Kafe
  │     ├── 1.1.2 Penyusunan Dokumen MPTI & SKPL/SRS
  │     └── 1.1.3 Kesepakatan Kontrak Skema JSON Firebase
  ├── 1.2 Desain UI/UX & Prototipe (Figma)
  │     ├── 1.2.1 Desain UI VibeQueue (Katalog, Antrean, Tiket Struk)
  │     └── 1.2.2 Desain UI MusicHub (Player Screen, Vinyl Disc, Queue Barista)
  ├── 1.3 Pengembangan Aplikasi Client (VibeQueue)
  │     ├── 1.3.1 Setup SQLite DatabaseHelper & Seed Data Lokal
  │     ├── 1.3.2 Implementasi 3-Tab Bottom Navigation & RecyclerView
  │     ├── 1.3.3 Implementasi Form Request & Validasi Sesi Meja
  │     ├── 1.3.4 Implementasi Detail Request & Implicit Intent WhatsApp
  │     └── 1.3.5 Integrasi Firebase Realtime DB Client (Push Request & Upvote)
  ├── 1.4 Pengembangan Aplikasi Host (MusicHub)
  │     ├── 1.4.1 Setup Android Foreground Audio Service & MediaPlayer
  │     ├── 1.4.2 Integrasi Cloudinary Storage (Audio & Album Art)
  │     ├── 1.4.3 Implementasi Firebase Realtime Listener pada Antrean
  │     └── 1.4.4 Logika Auto-Play Next Queue saat Lagu Selesai
  ├── 1.5 Pengujian Terpadu & Skenario Kolaborasi
  │     ├── 1.5.1 Pengujian Unit & Antarmuka pada Tiap Perangkat
  │     ├── 1.5.2 Pengujian Integrasi 2 HP (Client -> Cloud -> Host)
  │     └── 1.5.3 Simulasi Latensi & Penanganan Jaringan Lemah
  └── 1.6 Penyelesaian & Dokumentasi Akhir
        ├── 1.6.1 Pembuatan Build Release APK (Client & Host)
        ├── 1.6.2 Penyusunan Laporan Proyek & Slide Presentasi
        └── 1.6.3 Rekaman Video Demonstrasi Sistem Kolaboratif
```

---

### 4.2 Matriks Tanggung Jawab Tim (RACI Matrix)
- **R (Responsible):** Pelaksana tugas utama yang mengerjakan kode/dokumen.
- **A (Accountable):** Penanggung jawab penuh atas kualitas hasil pekerjaan.
- **C (Consulted):** Pihak yang diajak berdiskusi/sinkronisasi teknis.
- **I (Informed):** Pihak yang menerima laporan perkembangan.

| Kode WBS | Aktivitas Pekerjaan | Hasbi As Shiddiq | Cecep Ridky Mulyana (MusicHub) | Dosen Pengampu |
|:---|:---|:---:|:---:|:---:|
| **1.1** | Inisiasi & Analisis Dokumen MPTI | **A / R** | **C / R** | **I** |
| **1.2** | Perancangan UI/UX & Mockup Figma | **A / R** | **C** | **I** |
| **1.3** | Coding VibeQueue Client App (Java/Android) | **A / R** | **I** | **I** |
| **1.4** | Coding MusicHub Host App (Audio Service) | **I** | **A / R** | **I** |
| **1.5** | Integrasi Cloud Firebase & Testing 2 HP | **A / R** | **A / R** | **I** |
| **1.6** | Finalisasi Laporan & Presentasi Ujian | **A / R** | **R** | **A (Evaluator)** |

---

### 4.3 Jadwal Pelaksanaan & Milestone Proyek

```mermaid
gantt
    title Jadwal Pelaksanaan Proyek Kolaborasi VibeQueue x MusicHub
    dateFormat  YYYY-MM-DD
    section Fase 1: Perencanaan
    Penyusunan Dokumen MPTI & SRS       :done,    p1, 2026-11-28, 2026-12-01
    Kesepakatan Skema Data Firebase    :done,    p2, 2026-11-30, 2026-12-02
    section Fase 2: Pembangunan Mandiri
    Pembangunan VibeQueue Client Core   :active,  p3, 2026-11-30, 2026-12-06
    Penyempurnaan MusicHub Host Service:active,  p4, 2026-11-30, 2026-12-06
    section Fase 3: Integrasi & Cloud
    Koneksi VibeQueue ke Firebase RTDB :         p5, 2026-12-07, 2026-12-10
    Sinkronisasi Realtime 2 Perangkat  :         p6, 2026-12-11, 2026-12-14
    section Fase 4: Pengujian & Presentasi
    Uji Coba Kolaborasi 2 HP (UAT)     :         p7, 2026-12-15, 2026-12-18
    Finalisasi Dokumen & Presentasi Dosen:       p8, 2026-12-19, 2026-12-22
```

---

## BAB V: MANAJEMEN RISIKO (RISK MANAGEMENT PLAN)

| ID Risiko | Deskripsi Risiko | Tingkat Kemungkinan (*Probability*) | Tingkat Dampak (*Impact*) | Strategi Mitigasi & Kontinjensi |
|:---|:---|:---:|:---:|:---|
| **RSK-01** | Koneksi internet di kafe/ruang kelas lambat atau tidak stabil saat presentasi. | Sedang (*Medium*) | Tinggi (*High*) | 1. VibeQueue dilengkapi basis data SQLite lokal untuk menyimpan antrean offline.<br>2. Menyiapkan opsi Tethering Hotspot pribadi yang stabil untuk demo 2 HP. |
| **RSK-02** | Konflik data ketika dua pengunjung meng-upvote lagu pada detik yang sama (*Race Condition*). | Rendah (*Low*) | Sedang (*Medium*) | Menggunakan fitur *Firebase Database Transaction* (`runTransaction()`) untuk penambahan counter vote secara atomik. |
| **RSK-03** | Audio playback pada MusicHub terhenti (*killed by OS*) saat HP Host beralih ke aplikasi lain. | Sedang (*Medium*) | Kritis (*Critical*) | Menerapkan Android `Foreground Service` lengkap dengan `NotificationCompat` dan *WakeLock* audio agar pemutaran lagu tetap berjalan di latar belakang. |
| **RSK-04** | Perbedaan struktur dependencies Gradle atau versi Java SDK antara kedua laptop pengembang. | Rendah (*Low*) | Sedang (*Medium*) | Standardisasi Java 17 dan target SDK 35/37 pada kedua proyek menggunakan Gradle Version Catalog yang konsisten. |

---

## BAB VI: RENCANA PENGUJIAN KOLABORASI (TEST CASE / UAT)

Pengujian kolaborasi dilakukan secara *end-to-end* dengan mendemokan **2 unit ponsel Android secara simultan** di hadapan dosen:
- **Perangkat A (HP Pengunjung):** Menjalankan *VibeQueue*
- **Perangkat B (HP Barista/Speaker):** Menjalankan *MusicHub*

| No Skenario | Langkah Pengujian | Tindakan di HP A (VibeQueue) | Tindakan di HP B (MusicHub) | Hasil yang Diharapkan (Expected Result) | Status |
|:---:|:---|:---|:---|:---|:---:|
| **TC-01** | **Permintaan Lagu Baru (*New Request*)** | Pengunjung memilih lagu *"Sialan"* dari katalog, menginput No. Meja 05, lalu menekan **Kirim Request**. | HP Barista diletakkan di meja dalam posisi memutar playlist kafe biasa. | Dalam $\le 1.5$ detik, lagu *"Sialan"* otomatis muncul di daftar antrean MusicHub dengan label *Meja 05*. | Siap Uji |
| **TC-02** | **Interaksi Upvote Prioritas** | Pengunjung menekan tombol icon hati/upvote pada lagu yang sedang antre. | Barista memantau daftar urutan antrean di layar Host. | Skor upvote bertambah secara live, dan urutan lagu naik mendekati posisi putar teratas. | Siap Uji |
| **TC-03** | **Otomatisasi Putar (*Auto-Play Transition*)** | Pengunjung melihat layar *Now Playing* di VibeQueue. | Lagu yang sedang berjalan di MusicHub selesai diputar durasinya (atau barista menekan tombol *Skip/Next*). | 1. MusicHub langsung memutar lagu berikutnya di antrean.<br>2. Layar VibeQueue seketika berubah menampilkan judul lagu baru yang sedang aktif. | Siap Uji |
| **TC-04** | **Penyelesaian Antrean (*Status Completed*)** | Pengunjung membuka tab riwayat (*History Meja*). | MusicHub menandai lagu telah selesai diputar (*Completed*). | Status request di HP pengunjung berubah dari warna Kuning (Antre) menjadi Hijau (Selesai Diputar). | Siap Uji |
| **TC-05** | **Berbagi Tiket Request (*Implicit Intent*)** | Pengunjung membuka halaman detail struk request, lalu menekan tombol **Bagikan via WhatsApp**. | - | Android membuka aplikasi WhatsApp dengan draf pesan otomatis berisi nomor meja, judul lagu, dan ucapan terima kasih ke kafe. | Siap Uji |

---

## KESIMPULAN PERENCANAAN

Dokumen MPTI ini menetapkan fondasi terstruktur untuk pengembangan ekosistem **VibeQueue x MusicHub**. Dengan memisahkan tanggung jawab antara *Customer-facing Jukebox* dan *Host-facing Audio Streamer* yang dihubungkan secara elegan lewat *Cloud Realtime Broker*, proyek ini mendemonstrasikan keunggulan praktis dalam rekayasa perangkat lunak mobile tingkat lanjut yang siap dipresentasikan di hadapan dosen pengampu.

---
*Disahkan untuk baseline pengembangan proyek:*
- **Project Lead (VibeQueue):** Hasbi As Shiddiq
- **Host Audio Engineer (MusicHub):** Cecep Ridky Mulyana
- **Mengetahui, Dosen Pengampu:** Muhammad Prakarsa A.S., M.Kom.
