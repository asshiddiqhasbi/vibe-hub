# Flow Map Sistem VibeHub

Dokumen ini berisi gabungan **Flow Map Utama** dan **Flow Map Fitur Inti** pada aplikasi Android **VibeHub** (Mode Pengunjung dan Mode Barista) yang terhubung secara *realtime* melalui **Firebase Realtime Database**.

---

## 1. Flow Map Utama (Navigasi Keseluruhan Aplikasi)

```mermaid
flowchart TD
    Start(["Buka Aplikasi"]) --> Splash["SplashActivity (1.4s)"]
    Splash --> Main["MainActivity (Pilih Mode)"]
    Main -->|"Info Aplikasi"| About["AboutActivity"]
    Main -->|"Toggle Tema"| Theme["ThemeHelper (Light / Dark)"]

    %% Cabang Pengunjung
    Main -->|"Mode Pengunjung"| CheckIn["VisitorCheckInActivity"]
    CheckIn -->|"Check-In Berhasil"| Pengunjung["PengunjungActivity (4 Tab)"]
    Pengunjung -->|"Sesi Habis / Ganti Meja"| CheckIn

    %% Cabang Barista
    Main -->|"Mode Barista (Belum Login)"| Login["BaristaLoginActivity"]
    Main -->|"Mode Barista (Sudah Login)"| Barista["BaristaActivity (3 Tab)"]
    Login -->|"PIN Valid"| Barista

    %% Sub-halaman Pengunjung
    Pengunjung -->|"Request / Edit Lagu"| FormReq["FormRequestActivity"]
    Pengunjung -->|"Detail & Share Tiket"| DetailReq["DetailRequestActivity"]

    %% Sub-halaman Barista
    Barista -->|"Tambah Lagu Katalog"| AddSong["AddSongActivity"]

    %% Sinkronisasi Cloud
    FB[("Firebase Realtime Database")]
    Pengunjung <-->|"antrean_kafe, lagu, menu_kafe, pesanan_kafe, playback_state"| FB
    Barista <-->|"antrean_kafe, lagu, menu_kafe, pesanan_kafe, config_kafe"| FB
    FormReq <-->|"antrean_kafe"| FB
    Login <-->|"config_kafe/barista_pin"| FB
```

---

## 2. Flow Map Check-In QR Meja & Request Lagu (Mode Pengunjung)

```mermaid
flowchart TD
    CheckIn["VisitorCheckInActivity"] --> Method{"Metode Check-In"}
    Method -->|"Scan Kamera"| CamQR["ScanContract (Kamera ZXing)"]
    Method -->|"Upload Gambar"| GalQR["GetContent + Decode ZXing"]
    Method -->|"Manual"| ChipQR["Chip / Input Meja (Meja 01-12)"]

    CamQR --> SaveSession["Simpan Sesi Meja & Timestamp"]
    GalQR --> SaveSession
    ChipQR --> SaveSession

    SaveSession --> Pengunjung["PengunjungActivity"]
    Pengunjung --> TabChoice{"Pilih Tab"}
    TabChoice -->|"Tab Lagu (Katalog)"| Catalog["Filter Genre / Cari Lagu (Lokal & YouTube)"]
    TabChoice -->|"Tab Antrean"| QueueView["Now Playing & Daftar Antrean"]

    Catalog -->|"Pilih Lagu"| FormReq["FormRequestActivity"]
    QueueView -->|"Tekan FAB Request"| FormReq

    FormReq --> FillForm["Isi Nama, Catatan & Opsional Priority Token"]
    FillForm --> SubmitFB[("Simpan ke Firebase: antrean_kafe")]
    SubmitFB -->|"Realtime Listener"| QueueView

    QueueView --> Action{"Aksi Antrean"}
    Action -->|"Upvote"| Upvote["Tambah Vote (Transaksi Firebase)"]
    Action -->|"Klik Item"| Detail["DetailRequestActivity (Status & Share Tiket)"]
    Action -->|"Tab Meja Saya"| Manage["Edit / Batalkan Request Aktif"]
    Manage -->|"Edit"| FormReq
```

---

## 3. Flow Map Pemutar Musik, Antrean Host & Pengaturan PIN (Mode Barista)

```mermaid
flowchart TD
    Login["BaristaLoginActivity"] -->|"Cek config_kafe/barista_pin"| Verify{"PIN Valid?"}
    Verify -->|"Tidak"| ErrPin["Tampilkan Pesan Error"]
    Verify -->|"Ya"| Barista["BaristaActivity"]

    Barista --> HeaderAct{"Aksi Header"}
    HeaderAct -->|"Tombol PIN"| ChangePin["Dialog Ganti PIN -> Update config_kafe/barista_pin"]
    HeaderAct -->|"Keluar"| Logout["Hentikan Playback & Hapus Sesi Login"]

    Barista -->|"Tab Pemutar"| PlayerTab["Kontrol Host Player"]
    PlayerTab --> ToggleReq["Switch Terima / Tutup Request (is_accepting_requests)"]
    PlayerTab --> QueueCtrl{"Aksi Antrean"}
    QueueCtrl -->|"Play Now / Skip"| UpdateQueue[("Update Status di antrean_kafe")]
    QueueCtrl -->|"Putar Lagu"| Engine{"Sumber Audio"}

    Engine -->|"MP3 / Cloudinary"| AudioSvc["BaristaAudioService (Foreground Service)"]
    Engine -->|"YouTube"| YTPlayer["YouTubePlayerController (WebView IFrame)"]

    AudioSvc -->|"Selesai / Next"| NextTrack["Lanjut Antrean Berikutnya / Auto-Play Katalog"]
    YTPlayer -->|"Selesai / Next"| NextTrack
    AudioSvc -.->|"Sync Progress"| SyncState[("config_kafe/playback_state")]
    YTPlayer -.->|"Sync Progress"| SyncState

    Barista -->|"Tab Katalog"| CatTab["Cari, Putar Langsung, Hapus / Tambah Lagu"]
    CatTab -->|"Tambah Lagu"| AddSong["AddSongActivity -> Node lagu"]
```

---

## 4. Flow Map Pemesanan Menu Kafe & Notifikasi Barista

```mermaid
flowchart TD
    PMenu["PengunjungActivity: Tab Menu Kafe"] --> FilterMenu["Cari / Filter Kategori (Coffee, Non-Coffee, Snack, Main Course)"]
    FilterMenu --> Cart["Tambah Item ke Keranjang"]
    Cart --> Checkout["Dialog Checkout Pesanan"]
    Checkout --> SubmitOrder[("Simpan ke Firebase: pesanan_kafe (Status: WAITING)")]

    SubmitOrder -->|"Realtime Listener"| BOrders["BaristaActivity: onOrdersUpdated()"]
    BOrders --> CheckNew{"Ada Pesanan WAITING Baru?"}
    CheckNew -->|"Ya"| AlertBarista["Tampilkan Badge Angka + Bunyikan Suara Alert + Toast"]
    CheckNew -->|"Tidak"| UpdateBadge["Perbarui Jumlah Badge (Hapus jika 0)"]

    AlertBarista --> ProcessOrder["Barista Proses Pesanan (WAITING -> PREPARING -> READY -> DONE)"]
    UpdateBadge --> ProcessOrder
    ProcessOrder --> UpdateFB[("Update Status di pesanan_kafe")]
    UpdateFB -->|"Realtime Sync"| PMyOrders["PengunjungActivity: Tab Meja Saya (Status Pesanan Terkini)"]
```

---

## Ringkasan Node Firebase Realtime Database

| Node Firebase | Digunakan Oleh | Fungsi |
|:---|:---|:---|
| `antrean_kafe` | Pengunjung & Barista | Menyimpan daftar request lagu, jumlah *upvote*, prioritas, dan status (`queued`, `playing`, `finished`). |
| `lagu` | Pengunjung & Barista | Katalog lagu kafe (judul, artis, genre, durasi, URL audio/YouTube, artwork). |
| `menu_kafe` | Pengunjung & Barista | Daftar menu makanan & minuman kafe beserta ketersediaan stok. |
| `pesanan_kafe` | Pengunjung & Barista | Pesanan menu dari meja pengunjung dan progres status (`WAITING`, `PREPARING`, `READY`, `DONE`). |
| `config_kafe` | Pengunjung & Barista | Konfigurasi `is_accepting_requests`, `playback_state` (*sync Now Playing*), dan `barista_pin`. |
