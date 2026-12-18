# ConcertX

**Modern Concert Ticketing Android Application (Kotlin)** — Final Project for **COSC6103: Mobile Technology Solution**.

![Kotlin](https://img.shields.io/badge/Kotlin-Android-7F52FF?style=flat-square&logo=kotlin&logoColor=white)
![Android SDK](https://img.shields.io/badge/API-37-3DDC84?style=flat-square&logo=android&logoColor=white)
![SQLite](https://img.shields.io/badge/Database-SQLite%20(3%20Tables)-003B57?style=flat-square&logo=sqlite&logoColor=white)
![Volley](https://img.shields.io/badge/Network-Volley-0052CC?style=flat-square)
![Google Maps](https://img.shields.io/badge/Maps-Google%20Play%20Services-4285F4?style=flat-square&logo=googlemaps&logoColor=white)
![Theme](https://img.shields.io/badge/Theme-Light%20%26%20Dark%20Mode-152033?style=flat-square)

ConcertX adalah aplikasi mobile Android berbasis Kotlin untuk pencarian konser, pemesanan tiket, verifikasi OTP via SMS, integrasi lokasi venue dengan Google Maps, serta pengelolaan transaksi e-ticket dan refund secara lokal menggunakan SQLite.

---

## Core Features (Ketentuan AoL)

1. **Authentication & Security**
   - **Register (`RegisterActivity`)**: Validasi seluruh field wajib diisi, username unik di SQLite, password minimal 5 karakter, format email valid, serta nomor telepon digit 10–13 karakter.
   - **Login (`LoginActivity`)**: Validasi kredensial terhadap tabel `Users` di SQLite dengan umpan balik `Toast`.
   - **OTP Verification (`OtpActivity`, `OtpManager`, `SmsSender`)**: Generate OTP 6 digit acak, pengiriman via Android `SmsManager` (`SEND_SMS` runtime permission), masa berlaku 3 menit, serta fitur *Resend Code* (cooldown 30 detik, maksimal 3 kali per login).
   - **Session Management (`SessionManager`)**: Menyimpan sesi pengguna aktif (`USER_ID`) di `SharedPreferences` dan mendukung Edit Profile (`EditProfileActivity`) serta Logout dengan dialog konfirmasi di `ProfileFragment`.

2. **Concert Discovery**
   - **Volley JSON Fetch (`ConcertRepository`)**: Mengambil daftar konser dari endpoint JSON resmi dan menyimpannya ke tabel `Concerts` di SQLite.
   - **Home Screen (`HomeFragment`)**: Menampilkan daftar konser dengan `RecyclerView`, filter kota (*All*, *Jakarta*, *Jogjakarta*, *Surabaya*), featured banner, serta ikon pencarian menuju halaman Search.
   - **Real-Time Search (`SearchActivity`)**: Pencarian *real-time* dari database SQLite lokal berdasarkan `title`, `artist`, atau `city` (*case-insensitive*, *partial match*) dengan *empty-state* `"No concerts found"`.

3. **Venue Location & Concert Detail (`ConcertDetailActivity`)**
   - Menampilkan detail konser lengkap, pilihan zona stage, validasi jumlah tiket (tombol **Buy Ticket** *disabled* hingga quantity valid), dan stok konser.
   - **Google Maps SDK (`SupportMapFragment`)**: Menampilkan pin marker sesuai koordinat `Latitude` & `Longitude` dari database dengan judul nama venue (*Indonesia Arena*, *Jogja Expo Center*, *Grand City Convex*).

4. **Full CRUD Ticket Transactions**
   - **Create**: Alur pembelian tiket `ConcertDetailActivity` → `CheckoutActivity` → `PaymentActivity` → `PaymentSuccessActivity` yang menjalankan `DatabaseHelper.purchaseTicket()` secara atomik (*insert* ke `Transaction` dan *decrement* `Stock` di `Concerts`).
   - **Read**: Menampilkan daftar transaksi khusus pengguna yang sedang login (`Active Tickets`) serta detail boarding pass dan Barcode/QR Code pada `ETicketActivity`.
   - **Update**: Mengubah jumlah tiket transaksi pada `TransactionFragment` melalui *Bottom Sheet*.
   - **Delete**: Membatalkan pesanan tiket dan memperbarui tampilan daftar transaksi.

---

## Enhanced Business Logic & UX Value-Add

Untuk menghadirkan pengalaman e-commerce yang realistis **tanpa melanggar aturan ketat 3 tabel SQLite**, proyek ini menambahkan alur lanjutan berikut:

- **Ticket Upgrade Flow (`newQty > oldQty`)**: Penambahan jumlah tiket pada *Bottom Sheet* (`dialog_update_quantity.xml`) tidak langsung mengubah SQLite, melainkan menghitung selisih biaya dan mengarahkan pengguna ke `PaymentActivity` (`isUpdateMode = true`) untuk membayar kekurangannya terlebih dahulu sebelum `Quantity` diperbarui.
- **Partial Refund Flow (`newQty < oldQty`)**: Pengurangan jumlah tiket menghitung pengembalian dana dengan potongan **biaya admin 10% (90% net refund)** secara *real-time*, dilanjutkan konfirmasi rincian refund (`dialog_cancel_refund.xml`) dan pengisian rekening/e-wallet tujuan (`dialog_refund_destination.xml`).
- **Dedicated Full Cancellation Flow (`TicketCancellationActivity`)**: Pembatalan penuh dipisahkan ke halaman khusus dengan ringkasan *90% Refundable Policy*, pilihan alasan pembatalan, form rekening/e-wallet tujuan dengan validasi inline, dialog konfirmasi akhir, dan halaman status konfirmasi `RefundStatusActivity`.
- **Local Refund History Tracking (`RefundHistoryManager`)**: Catatan pengajuan refund disimpan lokal dalam format JSON (`org.json.JSONArray` / `JSONObject`) di `SharedPreferences` per `userId` dan ditampilkan pada tab **Active Tickets | Refund History** di `TransactionFragment` — tetap mempertahankan tepat **3 tabel SQLite**.
- **Modern UI/UX**:
  - **Neumorphic Glass Auth**: Tampilan Login dan Register modern dengan floating orbs, gradient, dan toggle tema langsung.
  - **Full-Frame Concert Posters**: Kartu konser di Home (`item_concert.xml`) memadukan layer belakang `centerCrop` translucent dan layer depan `fitCenter` agar poster tampil utuh tanpa terpotong dan bebas *letterbox*; halaman `ETicketActivity` juga menggunakan `fitCenter` + `adjustViewBounds` untuk poster penuh serta toggle Barcode 1D ↔ QR Code (`ZXing`).
  - **Global Light & Dark Mode (`ThemeManager`)**: Token warna semantik di `res/values/colors.xml` dan `res/values-night/colors.xml` menjaga kontras tetap tajam di seluruh halaman.
  - **Multi-Language Greeting Animation**: Sapaan header di `HomeFragment` berganti otomatis setiap 2.5 detik dalam 9 bahasa (*Hello!*, *Halo!*, *こんにちは!*, *안녕하세요!*, *你好!*, *¡Hola!*, *Bonjour!*, *Ciao!*, *Hallo!*).

---

## Database Architecture (Strict 3-Table SQLite Schema)

Database lokal dikelola oleh `DatabaseHelper` (`ConcertX.db`, versi `1`) dengan *foreign key constraints* aktif (`setForeignKeyConstraintsEnabled(true)`). Hanya terdapat **3 tabel wajib**:

| Tabel | Kolom | Keterangan |
|---|---|---|
| `Users` | `UserID` (`INTEGER PRIMARY KEY AUTOINCREMENT`), `Email`, `Username`, `PhoneNumber`, `Password` | Data akun pengguna terdaftar |
| `Concerts` | `ConcertID` (`INTEGER PRIMARY KEY`), `Title`, `Artist`, `Venue`, `City`, `Latitude`, `Longitude`, `Date`, `Price`, `Image`, `Description`, `Stock` | Data konser dari JSON Volley & stok tiket |
| `"Transaction"` | `TransactionID` (`INTEGER PRIMARY KEY AUTOINCREMENT`), `UserId` (`FK → Users.UserID`), `ConcertId` (`FK → Concerts.ConcertID`), `Quantity` | Transaksi pembelian tiket aktif |

> Data preferensi tema (`ThemeManager`), sesi pengguna (`SessionManager`), OTP sementara (`OtpManager`), dan riwayat refund (`RefundHistoryManager`) disimpan di `SharedPreferences` sehingga skema SQLite tetap bersih 3 tabel.

---

## Tech Stack & Libraries

| Komponen | Detail / Versi |
|---|---|
| **Bahasa** | Kotlin (`JavaVersion.VERSION_11`) |
| **Android Gradle Plugin / Gradle** | AGP `9.2.1` / Gradle `9.6.0` |
| **SDK** | `compileSdk = 37`, `minSdk = 37`, `targetSdk = 37` |
| **View Binding** | Aktif (`buildFeatures { viewBinding = true }`) |
| **Database** | Android SQLite (`SQLiteOpenHelper`) |
| **Networking** | Volley (`com.android.volley:volley:1.2.1`) |
| **Maps** | Google Play Services Maps (`com.google.android.gms:play-services-maps:19.0.0`) |
| **SMS** | Android `SmsManager` API (`android.permission.SEND_SMS`) |
| **Barcode / QR** | ZXing Core (`com.google.zxing:core:3.5.3`) |
| **UI & Media** | Material Components (`1.14.0`), ConstraintLayout (`2.2.2`), RecyclerView (`1.3.2`), Glide (`4.16.0`), Palette (`1.0.0`) |

---

## Project Structure

```text
app/src/main/
├── AndroidManifest.xml
├── java/com/example/concertx/
│   ├── ConcertXApp.kt                  # Application class (inisialisasi ThemeManager)
│   ├── LoginActivity.kt                # Login, validasi Toast, & kirim OTP SMS
│   ├── RegisterActivity.kt             # Registrasi akun baru ke SQLite
│   ├── OtpActivity.kt                  # Verifikasi OTP 6 digit & Resend Code
│   ├── MainActivity.kt                 # Host BottomNavigationView (3 section)
│   ├── SearchActivity.kt               # Pencarian real-time dari SQLite
│   ├── ConcertDetailActivity.kt        # Detail konser, stage zone, input qty, & Google Maps
│   ├── CheckoutActivity.kt             # Ringkasan checkout & pilihan metode bayar
│   ├── PaymentActivity.kt              # Pembayaran baru & Additional Payment (upgrade qty)
│   ├── PaymentSuccessActivity.kt       # Konfirmasi pembayaran berhasil
│   ├── ETicketActivity.kt              # Boarding pass, poster utuh, Barcode/QR, & download
│   ├── TicketCancellationActivity.kt   # Pembatalan penuh (potongan 10%, 90% refund)
│   ├── RefundStatusActivity.kt         # Status timeline pengajuan refund
│   ├── EditProfileActivity.kt          # Ubah email & nomor telepon pengguna
│   ├── adapter/
│   │   ├── ConcertAdapter.kt
│   │   ├── TransactionAdapter.kt
│   │   └── RefundHistoryAdapter.kt
│   ├── auth/
│   │   ├── OtpManager.kt
│   │   ├── SessionManager.kt
│   │   └── SmsSender.kt
│   ├── database/
│   │   ├── DatabaseHelper.kt
│   │   └── ConcertRepository.kt
│   ├── fragment/
│   │   ├── HomeFragment.kt
│   │   ├── TransactionFragment.kt
│   │   └── ProfileFragment.kt
│   ├── model/
│   │   ├── Concert.kt
│   │   ├── TransactionItem.kt
│   │   └── User.kt
│   ├── ui/
│   │   └── AuthUi.kt
│   └── utils/
│       ├── RefundHistoryManager.kt
│       └── ThemeManager.kt
└── res/
    ├── values/colors.xml               # Light mode semantic color tokens
    ├── values-night/colors.xml         # Dark mode semantic color tokens
    ├── menu/menu_bottom_nav.xml        # 3 menu Bottom Navigation
    └── layout/                         # 26 file XML (Activity, Fragment, Item, Dialog)
```

---

## How to Run

### 1. Prasyarat
- **Android Studio** terbaru dengan dukungan **Android SDK API 37**.
- **Android Emulator** atau perangkat fisik Android (API 37) dengan akses internet untuk mengambil JSON konser dari Volley dan memuat tile Google Maps.

### 2. Konfigurasi API Key & Permissions
- **Google Maps API Key**: Buka `app/build.gradle.kts` baris `manifestPlaceholders["MAPS_API_KEY"]` dan ganti `"YOUR_GOOGLE_MAPS_API_KEY"` dengan API Key Google Maps SDK for Android yang valid.
- **SMS Permission**: Saat login pertama kali, izinkan permintaan permission **`SEND_SMS`** agar OTP 6 digit dapat dikirim melalui `SmsManager` (pada emulator, SMS dapat dipantau melalui panel SMS/Messages emulator).

### 3. Build & Run
1. Buka folder proyek di Android Studio lalu tunggu **Gradle Sync** selesai.
2. Jalankan aplikasi ke Emulator/Device (**Run 'app'**) atau via terminal:
   ```powershell
   .\gradlew.bat assembleDebug
   ```

### 4. Inspeksi Database SQLite
1. Jalankan aplikasi di Emulator/Device.
2. Buka tab **View → Tool Windows → App Inspection** di Android Studio.
3. Pilih proses `com.example.concertx` lalu buka tab **Database Inspector** untuk memverifikasi isi dan relasi 3 tabel (`Users`, `Concerts`, dan `Transaction`) secara *real-time*.
