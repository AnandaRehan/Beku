# Beku

Aplikasi Android untuk **membekukan / menonaktifkan aplikasi lain** tanpa root, menggunakan
[Shizuku](https://shizuku.rikka.app/) (ADB atau ROOT) atau Sui. Dibuat dengan Kotlin dan
Jetpack Compose (Material 3).

> Proyek ini dibuat dari template [Android-Compose-Template2](https://github.com/AnandaRehan/Android-Compose-Template2).

<img src="app/src/test/screenshots/com.ehan.beku.MainScreenScreenshotTest.mainScreen.png" width="320" alt="Tampilan utama Beku" />

## Fitur

- **Beranda dua ruangan** bergaya grid seperti Multi Run: **Ruangan Aktif** untuk aplikasi
  yang sedang aktif dan **Ruangan Beku** untuk aplikasi yang dibekukan. Ikon aplikasi
  berukuran ringkas (4 kolom per baris) dan berpindah ruangan otomatis mengikuti statusnya.
- **Pencarian di beranda** menyaring kedua ruangan berdasarkan nama aplikasi atau nama
  paket. Saat tidak ada hasil, tersedia tombol untuk menghapus pencarian.
- Sudut tile menampilkan **inisial aplikasi**, sedangkan aplikasi di **Ruangan Beku**
  ditampilkan dengan ikon hitam-putih agar mudah dibedakan dari aplikasi aktif.
- Setiap header ruangan bisa **dilipat / ditampilkan kembali** untuk menyembunyikan
  sementara daftar aplikasi di ruangan tersebut.
- Beranda hanya menampilkan aplikasi yang **kamu tambahkan sendiri** lewat tombol **+**
  di app bar (halaman pemilih dengan pencarian dan opsi aplikasi sistem). Tombol tambah
  selalu tersedia; ruangan yang kosong disembunyikan dan saat belum ada aplikasi muncul
  ajakan untuk menambah. Daftar aplikasi yang ditambahkan tersimpan permanen di perangkat.
- Ketuk aplikasi di beranda untuk membuka panel aksi: **Bekukan aplikasi** / **Aktifkan
  aplikasi**, **Buka**, **Info**, **Keluarkan** dari beranda, atau **Pilih**.
- **Bekukan** aplikasi: aplikasi dihentikan paksa (`am force-stop`) lalu dinonaktifkan
  (`pm disable-user`), sehingga berhenti berjalan dan ikonnya hilang dari launcher.
- **Aktifkan** kembali aplikasi yang dibekukan (`pm enable`).
- **Buka** dan **Keluarkan** tetap tersedia untuk aplikasi yang dibekukan: aplikasi
  diaktifkan dulu, lalu dibuka atau dikeluarkan dari beranda.
- **Beku lagi otomatis:** aplikasi yang dibuka dari Ruangan Beku dipantau sampai prosesnya
  berhenti atau kartunya dihapus dari *recent apps*, lalu dibekukan kembali. Selama memantau,
  muncul notifikasi senyap yang bisa dibatalkan kapan saja. Fitur ini bisa dimatikan lewat
  Pengaturan.
- **Auto-freeze aplikasi lama:** aplikasi di beranda yang tidak dibuka selama periode tertentu
  (default 30 hari; pilihan 7/14/30/60/90 hari) dibekukan otomatis sekali sehari lewat
  WorkManager saat Shizuku aktif. Memerlukan **Akses penggunaan** Android, dan bisa dijalankan
  manual lewat **Periksa sekarang** di Pengaturan. Aplikasi sistem, aplikasi yang masih
  berjalan, aplikasi yang sedang dibekukan, dan daftar **Jangan bekukan** selalu dilewati.
  Setelah auto-freeze, muncul notifikasi ringkasan dengan tombol **Batalkan** untuk
  mengaktifkan kembali batch terakhir.
- **Widget favorit 4x2:** widget beranda bergaya folder berisi maksimal 8 aplikasi favorit.
  Ketuk ikon untuk langsung mengaktifkan (jika beku), membuka aplikasi, dan memulai pemantauan
  auto-beku. Ikon aplikasi beku tampil hitam-putih, sedangkan yang aktif berwarna. Slot kosong
  atau header widget membuka Pengaturan.
- **Pengaturan:** layar pengaturan berisi status Shizuku/izin notifikasi/akses penggunaan,
  tombol pintas ke pengaturan sistem, sakelar auto-beku dan auto-freeze, pilihan periode,
  daftar pengecualian, favorit widget, ringkasan notifikasi, serta About Beku.
- **Info** membuka halaman informasi aplikasi di pengaturan sistem.
- Mode **Pilih** bersifat global: aplikasi dari Ruangan Aktif dan Ruangan Beku bisa dipilih
  bersamaan. Setiap ruangan punya tombol **Pilih semua** sendiri, dan bar aksi di bawah
  menyediakan **Bekukan**, **Aktifkan**, serta **Keluarkan** untuk semua aplikasi terpilih.
  Pembekuan massal meminta konfirmasi; pengeluaran massal mengaktifkan aplikasi beku dulu
  sebelum mengeluarkannya.
- **Pengaturan** dibuka lewat ikon roda gigi di app bar; halaman About dan panduan Shizuku
  juga pindah ke sana.
- Status koneksi Shizuku langsung di layar utama:
  - Shizuku belum terpasang → tombol untuk membuka halaman unduhan.
  - Shizuku belum berjalan → tombol untuk membuka aplikasi Shizuku.
  - Izin belum diberikan → tombol **Beri Izin**.
  - Sudah terhubung → kartu status disembunyikan agar beranda tetap bersih.
- Dialog konfirmasi sebelum membekukan (termasuk peringatan untuk aplikasi sistem),
  snackbar hasil operasi, tombol muat ulang, dan dialog info cara menyiapkan Shizuku.
- **Ringan:** saat mulai, ikon hanya didekode untuk aplikasi yang ada di beranda. Ikon
  aplikasi lain dimuat saat halaman tambah dibuka dan dilepas lagi saat ditutup.
- Tampilan Material 3 dengan tema terang/gelap + dynamic color.

## Cara kerja

Beku memakai [Shizuku API](https://github.com/RikkaApps/Shizuku-API) untuk mendapatkan akses
shell (ADB) atau root. Perintah yang dijalankan:

```sh
# Membekukan
am force-stop --user <userId> '<package>'
pm disable-user --user <userId> '<package>'

# Mengaktifkan kembali
pm enable --user <userId> '<package>'
```

Perintah dijalankan lewat proses `sh` milik layanan Shizuku, sehingga tidak membutuhkan
aplikasi pendamping di komputer setelah Shizuku aktif.

Aplikasi berikut sengaja **tidak ditampilkan** agar perangkat tidak rusak: `android`,
`com.android.systemui`, paket Shizuku sendiri (`moe.shizuku.privileged.api`), serta launcher
dan keyboard default yang sedang aktif.

## Menyiapkan Shizuku

1. Pasang [Shizuku](https://shizuku.rikka.app/download/) dari Play Store / GitHub.
   Pengguna root juga bisa memakai modul Magisk **Sui** (terdeteksi otomatis).
2. Jalankan layanan Shizuku:
   - **Android 11+ tanpa komputer:** aktifkan Opsi Pengembang → Wireless debugging, lalu
     mulai Shizuku dari aplikasinya.
   - **Lewat ADB (komputer):**
     ```bash
     adb shell sh /storage/emulated/0/Android/data/moe.shizuku.privileged.api/start.sh
     ```
3. Buka Beku, tekan **Beri Izin**, lalu izinkan akses Shizuku.
4. Tekan tombol **+** (Tambah aplikasi) di app bar, pilih aplikasi yang ingin dipantau di
   beranda, lalu tekan **Tambahkan ke beranda**.
5. Ketuk aplikasi di **Ruangan Aktif**, pilih **Bekukan aplikasi**, dan konfirmasi. Aplikasi
   pindah ke **Ruangan Beku**; ketuk lagi untuk mengaktifkannya kembali.

## Build

Prasyarat: JDK 21, Android SDK dengan platform **37**, dan Android Studio versi terbaru.

Buat `local.properties` (jangan di-commit):

```properties
sdk.dir=/absolute/path/to/Android/Sdk
```

```bash
./gradlew assembleDebug            # app/build/outputs/apk/debug/app-debug.apk
./gradlew installDebug             # pasang ke perangkat
./gradlew testDebugUnitTest        # unit test
./gradlew verifyRoborazziDebug     # unit test + verifikasi golden screenshot
./gradlew recordRoborazziDebug     # rekam ulang golden screenshot setelah UI berubah
./gradlew assembleRelease          # butuh signing release (lihat di bawah)
```

### Signing release

`assembleRelease` / `bundleRelease` membutuhkan empat nilai berikut (semua atau tidak sama sekali),
dibaca dari environment variable, `~/.gradle/gradle.properties`, atau `local.properties`:

```properties
RELEASE_STORE_FILE=/absolute/path/to/release.jks
RELEASE_STORE_PASSWORD=...
RELEASE_KEY_ALIAS=...
RELEASE_KEY_PASSWORD=...
```

Lihat `local.properties.example` untuk contohnya. Untuk CI release, siapkan secrets
`RELEASE_KEYSTORE_BASE64`, `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_ALIAS`, dan
`RELEASE_KEY_PASSWORD`.

## Struktur

```text
app/src/main/java/com/ehan/beku/
  BekuApp.kt                 # Application: registrasi listener Shizuku
  MainActivity.kt            # entry point + MainRoute
  data/
    AppItem.kt               # model + pembagian ruangan, filter pencarian & picker (pure, ada unit test)
    AppRepository.kt         # baca daftar aplikasi & status beku dari PackageManager
    ManagedAppsStore.kt      # simpan daftar paket yang ditambahkan ke beranda
    ShizukuController.kt     # state koneksi & izin Shizuku
    AppFreezer.kt            # eksekusi perintah beku/aktifkan lewat Shizuku
    RefreezeTracker.kt       # kapan aplikasi yang dibuka dibekukan lagi (pure, ada unit test)
    RefreezeService.kt       # foreground service pemantau auto-beku
    BekuSettings.kt          # simpan pengaturan (auto-beku, auto-freeze, widget, dll.)
    UsageAccess.kt           # cek & buka izin Akses penggunaan
    AutoFreezePolicy.kt      # aturan kelayakan auto-freeze (pure, ada unit test)
    AutoFreezeRunner.kt      # cari aplikasi lama tidak dipakai lalu bekukan via Shizuku
    AutoFreezeWorker.kt      # WorkManager harian + AutoFreezeScheduler
    AutoFreezeNotifier.kt    # notifikasi ringkasan + tombol Batalkan
    AutoFreezeUndoReceiver.kt # aktifkan kembali batch auto-freeze terakhir
  widget/
    FreezeWidgetProvider.kt  # widget favorit 4x2 (ikon beku hitam-putih)
    FreezerLaunchActivity.kt # trampoline ketuk ikon widget
  ui/main/
    MainScreen.kt            # beranda dua ruangan + layar Tambah Aplikasi (stateless) + preview
    SettingsScreen.kt        # layar Pengaturan
    MainComponents.kt        # tile aplikasi, kartu status, panel aksi, dialog, picker
    MainViewModel.kt         # state & aksi
  ui/theme/                  # Color, Type, Theme
app/src/test/                # unit test (RoomsTest, AutoFreezePolicy, dll.) + screenshot test
gradle/libs.versions.toml    # version catalog
.github/workflows/           # build-debug.yml, build-release.yml
```

## Catatan & batasan

- Hanya aplikasi dengan pengguna saat ini (`--user` milik proses Beku) yang dikelola.
- Aplikasi yang sedang dibekukan akan diaktifkan dulu sebelum dibuka atau dikeluarkan dari
  beranda. Jika aktivasi gagal, aplikasi tidak dibuka/dikeluarkan dan pesan error tampil.
- Auto-beku memakai foreground service untuk memantau lewat Shizuku (`pidof` dan
  `dumpsys activity recents`) tiap ±2 detik. Android tidak menyediakan callback saat aplikasi
  dihapus dari *recent apps*, jadi pemantauan ini diperlukan; notifikasinya bisa dibatalkan
  untuk menghentikan pemantauan. Jika Shizuku terputus di tengah pemantauan, aplikasi tidak
  bisa dibekukan otomatis dan tetap aktif.
- Aplikasi sistem/launcher OEM bisa saja tetap muncul atau menolak dinonaktifkan, tergantung
  kebijakan ROM. Contohnya MIUI menolak membekukan **Keamanan**
  (`com.miui.securitycenter`) dengan pesan `Cannot disable miui core packages`; Beku
  menampilkan ringkasan error yang ramah, bukan stack trace penuh.
- Pesan error dari `pm` ditampilkan di snackbar. Stack trace Java dipangkas agar tidak
  menutupi layar.
- Jangan membekukan aplikasi yang sedang kamu butuhkan (mis. keyboard, launcher pihak ketiga,
  atau aplikasi pembayaran yang berjalan di latar). Kamu selalu bisa mengaktifkannya kembali
  lewat Beku atau `pm enable` via ADB.
- Aplikasi ini didistribusikan di luar Play Store; `QUERY_ALL_PACKAGES` diperlukan untuk
  membaca seluruh daftar aplikasi terpasang. Auto-freeze opsional memakai izin **Akses
  penggunaan** (`PACKAGE_USAGE_STATS`) dan hanya berjalan jika izin itu diberikan; tanpa izin
  tersebut fitur lain tetap berfungsi.
- Auto-freeze berjalan sebagai pekerjaan periodik harian WorkManager. Android/ROM dapat
  menunda atau membatalkan eksekusi latar (mis. penghemat baterai agresif), jadi waktu
  eksekusi tidak dijamin tepat. Tombol **Periksa sekarang** dapat dipakai kapan saja.

## CI

- `.github/workflows/build-debug.yml` — jalan otomatis saat push ke `main`/`master` atau manual:
  test + verifikasi screenshot, lalu upload APK debug.
- `.github/workflows/build-release.yml` — manual (`workflow_dispatch`): build release bertanda
  tangan, verifikasi signature dengan `apksigner`, dan upload APK + `mapping.txt`.
