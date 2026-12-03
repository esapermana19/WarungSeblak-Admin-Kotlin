# PRD & Implementation Plan — Project 2: Aplikasi Android Admin (Kotlin Native v1.1)
**Tech Stack:** Kotlin Native, Android SDK (Min SDK 24 / Target SDK 35), Jetpack Compose (Material 3 Flat Theme), OkHttp, Coroutines, Gson, Coil, Firebase Messaging (`firebase-messaging-ktx`)  
**Acuan Kontrak:** Wajib membaca dan mematuhi `SHARED_API_CONTRACT.md`.

---

## 1. Tujuan Project 2

Membangun **Aplikasi Android Admin/Kasir** berbahasa **Kotlin Native** bagi pemilik Warung Seblak untuk:
1. Menerima **notifikasi instan (Push Notification)** saat ada pesanan baru masuk dari Web Pelanggan.
2. Mengelola daftar menu, harga, foto, dan status ketersediaan (`tersedia` / `habis`).
3. Melihat riwayat transaksi, memproses status pesanan, serta mencatat pesanan offline (`Kasir`).
4. Melihat laporan penjualan (omzet, jumlah transaksi, menu terlaris, dan rekap harian).

---

## 2. Pedoman Tampilan Visual (Sederhana, Fungsional, Tanpa AI Slop)

1. **Matikan `dynamicColor`** di `Theme.kt` agar warna brand warung konsisten.
2. **Palet Warna Ketat:**
   * Background: `#F8F9FA`, Surface: `#FFFFFF`, Border: `#E5E7EB` (`1.dp`), Aksen Primer: `#AB0E0E`, Teks Utama: `#1F2937`, Teks Sekunder: `#6B7280`.
   * Status Badge pastel lembut: `Menunggu` (`#FEF3C7`/`#92400E`), `Diproses` (`#DBEAFE`/`#1E40AF`), `Selesai` (`#DCFCE7`/`#166534`), `Dibatalkan` (`#F3F4F6`/`#4B5563`).
3. **Permukaan Datar:** `elevation = 0.dp` + border `1.dp`. Tanpa drop-shadow tebal, tanpa gradasi, tanpa kartu bertumpuk.
4. **Tanpa Emoji:** Gunakan `Icons.Outlined.*` seperlunya. Dilarang menaruh emoji di teks, judul, tombol, atau notifikasi.

---

## 3. Struktur Folder Project 2 (`warung-seblak-android`)

```text
warung-seblak-android/
├── docs/
│   ├── SHARED_API_CONTRACT.md
│   └── ANDROID_PROJECT_PRD_PLAN.md
├── app/
│   ├── google-services.json             # File konfigurasi Firebase (dari Firebase Console)
│   ├── build.gradle.kts
│   └── src/main/
│       ├── AndroidManifest.xml          # Permissions: INTERNET, POST_NOTIFICATIONS
│       └── java/com/warungseblak/admin/
│           ├── MainActivity.kt          # Handle notification intent (deep-link ke trx_id) & runtime permission notif Android 13+
│           ├── WarungApp.kt             # AppContainer + buat NotificationChannel ("orders_channel")
│           ├── fcm/
│           │   └── OrderMessagingService.kt # FirebaseMessagingService menerima data payload & tampilkan notifikasi
│           ├── data/
│           │   ├── local/PrefsManager.kt
│           │   ├── model/...            # ApiResponse, MenuItem, Transaction, ReportData, StoreSettings
│           │   └── remote/AppsScriptClient.kt
│           ├── util/
│           │   ├── Formatters.kt
│           │   └── ImageCompressor.kt
│           └── ui/
│               ├── theme/Theme.kt
│               ├── components/...
│               ├── screens/
│               │   ├── SetupPinScreen.kt
│               │   ├── MainScaffold.kt
│               │   ├── OrdersScreen.kt
│               │   ├── ManualOrderScreen.kt
│               │   ├── MenuScreen.kt
│               │   ├── MenuFormScreen.kt
│               │   ├── ReportScreen.kt
│               │   └── SettingsScreen.kt
│               └── viewmodel/...
```

---

## 4. Spesifikasi Teknis Penting (Kotlin + FCM + Apps Script)

### 4.1. Firebase Cloud Messaging (`OrderMessagingService.kt`)
1. **Subscribe Topic:**
   * Saat PIN login berhasil di `SetupPinScreen` (dan saat `MainActivity` dibuka dalam keadaan sudah login), panggil:
     `Firebase.messaging.subscribeToTopic("warung_orders")`
   * Saat logout di `SettingsScreen`, panggil:
     `Firebase.messaging.unsubscribeFromTopic("warung_orders")`
2. **Menerima Pesan (`onMessageReceived`):**
   * Karena `Code.gs` mengirim **data-only message** (`type: "NEW_ORDER"`, `trx_id`, `customer_name`, `order_type`, `total`, `items_summary`), `onMessageReceived(remoteMessage)` **selalu dipanggil** baik saat app terbuka maupun tertutup.
   * Buat Notification Channel di `WarungApp.kt`:
     * ID: `"orders_channel"`, Name: `"Pesanan Masuk"`, Importance: `NotificationManager.IMPORTANCE_HIGH`, dengan suara notifikasi default.
   * Tampilkan Notifikasi lokal menggunakan `NotificationCompat.Builder`:
     * Title: `"Pesanan Baru - ${customerName}"`
     * Text: `"${orderType} • ${formatRupiah(total)} • ${itemsSummary}"`
     * `PendingIntent` menuju `MainActivity` dengan extra `"trx_id"` agar saat notifikasi diketuk, aplikasi langsung membuka Tab Pesanan & memicu refresh otomatis.
   * Jika aplikasi sedang terbuka di foreground, emit event ke `OrdersViewModel` (via `SharedFlow` sederhana di `WarungApp` / singleton event bus) agar daftar pesanan langsung auto-refresh tanpa perlu tarik layar.
3. **Izin Notifikasi Android 13+ (API 33+):**
   * Di `MainActivity.kt` / `MainScaffold.kt`, cek & minta `Manifest.permission.POST_NOTIFICATIONS` menggunakan `rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission())`.

### 4.2. Networking dengan OkHttp (`AppsScriptClient.kt`)
* `followRedirects(true)`, `followSslRedirects(true)`, `connectTimeout(15s)`, `readTimeout(20s)`.
* Gunakan `MediaType` `"text/plain; charset=utf-8"` untuk `POST`.

### 4.3. Kompresi Gambar (`ImageCompressor.kt`)
* Gunakan Photo Picker (`PickVisualMedia`) + `BitmapFactory` + `ExifInterface` → resize max `600px` → JPEG quality `75` → Base64 `NO_WRAP`.

---

## 5. Rencana Eksekusi Bertahap (Project 2)

* **Step 1: Setup Project Android Studio & Firebase**
  * Buat project Kotlin Jetpack Compose baru (`package: com.warungseblak.admin`, `minSdk = 24`, `targetSdk = 35`).
  * Tambahkan `google-services.json`, plugin `com.google.gms.google-services`, serta dependencies (`okhttp`, `gson`, `coil-compose`, `firebase-messaging-ktx`, `exifinterface`, `material-icons-extended`).
* **Step 2: Theme, Model & `AppsScriptClient`**
  * Implementasi `Theme.kt` flat `#AB0E0E`, model data sesuai `SHARED_API_CONTRACT.md`, `AppsScriptClient.kt`, dan `ImageCompressor.kt`.
* **Step 3: FCM Notification Service & Auth**
  * Implementasi `WarungApp.kt` (NotificationChannel), `OrderMessagingService.kt`, `PrefsManager.kt`, dan `SetupPinScreen.kt` (subscribe topic `warung_orders` saat login).
* **Step 4: Layar Utama (4 Tab)**
  * Tab Pesanan (`OrdersScreen` + `OrderDetailSheet` + `ManualOrderScreen` + auto-refresh saat FCM masuk).
  * Tab Menu (`MenuScreen` + quick switch stok + `MenuFormScreen` upload gambar).
  * Tab Laporan (`ReportScreen` + filter periode + KPI + Top Menu + Rekap Harian).
  * Tab Pengaturan (`SettingsScreen` + ubah API URL, WA, PIN, Logout/Unsubscribe).
* **Step 5: Verifikasi End-to-End & Build APK**
  * Uji order dari Web → pastikan muncul di Google Sheets → pastikan notifikasi berbunyi instan di Android → ubah status jadi `Selesai` → cek status di Web berubah & omzet di Tab Laporan bertambah.
