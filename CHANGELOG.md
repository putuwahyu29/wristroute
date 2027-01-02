# Changelog WristRoute

## [1.0.3] - 2027-01-02

### Security, Standards & Hygiene
- Added `SECURITY.md`, `CONTRIBUTING.md`, `CODE_OF_CONDUCT.md`, `.github/dependabot.yml`, `.github/pull_request_template.md`, and issue templates.
- Added least-privilege `permissions: contents: read` to `.github/workflows/build-harmonyos-hap.yml`.
- Disabled Android cloud backup and device transfer on phone app (`allowBackup=false`, excluded all domains) matching Wear OS app.
- Bumped phone app version to `1.0.3` (`versionCode` 4).

## 1.0.2 — Setup Progress Indicator & Clearer Onboarding Flow
- Added a compact `X/3` progress badge and `LinearProgressIndicator` to `PermissionChecklistCard` covering notification listener access, notification permission, and unrestricted battery optimization.
- Surfaced `SmartwatchSetupGuideCard` right below the watch device selector while initial setup is incomplete so new users immediately see the steps (including disabling Google Maps Live Updates) without scrolling past preview and test controls.
- Automatically moves `SmartwatchSetupGuideCard` back to the bottom once all prerequisites are ready to keep daily navigation compact.

## 1.0.1 — Feedback Fixes, Universal Notification Styles & Auto-Update
- Fixed U-turn geometric and solid arrow matrices (removed emoji triangle `▼` and moved arrowhead to bottom leg).
- Setup checklist now detects disconnected notification listener master toggle (`listenerConnected`) with direct deep-link for unrestricted battery optimization.
- Added full setup tutorial to first navigation plus direct deep-link button to disable Google Maps Live Updates.
- Added 4 universal notification/arrow formats (`STANDARD_ARROW`, `ASCII_SIMPLE`, `MONO_DOT_GRID`, `TEXT_ONLY`) visible in Settings and live preview.
- Added **Share Notification Test Report** button in Settings for easier cross-brand troubleshooting.
- Added silent automatic update check on app launch (12-hour throttle) with direct APK download dialog and homepage link (`https://huawrist.biz.id`) in About.
- Bumped `:app` and `:wear` (plus `User-Agent` headers) to `1.0.1` (`versionCode = 2`).

## [Unreleased] — Public Open-Source Standardization
- Standardized repository name to `wristroute` and updated in-app update checker URLs.
- Switched license to **MIT** (`Agus Wahyu Dupayana (@putuwahyu29)`).
- Standardized CI/CD releases to strictly publish **verified signed release APKs only** (`wristroute-vX.Y.Z-universal-release.apk` and `wristroute-wear-vX.Y.Z-universal-release.apk`); debug APKs are no longer published to GitHub Releases.
- Added English primary `README.md` alongside Indonesian `README.id.md` and removed internal/non-public planning files.
- Reset version to `1.0.0` (`versionCode = 1`) for both `:app` and `:wear` (including network `User-Agent` headers) for a clean initial public release.

## 1.0.1 — Onboarding perangkat visual, dukungan seri Huawei lengkap & perbaikan Lint
- **Langkah awal pilih perangkat (onboarding) bergaya visual (seperti HuaFace):** pengguna baru memilih merek dan bentuk jam lengkap dengan ilustrasi bezel, crown, dan panah navigasi mini.
- **Filter bentuk jam sesuai merek & daftar seri Huawei HarmonyOS:**
  - Aplikasi internal jam (HarmonyOS AppGallery / Wear Engine) hanya ditargetkan untuk seri jam Huawei yang mendukung: **Watch GT 2–7**, **Watch 3–6**, **Watch Ultimate / 2**, **Watch Buds / 2**, **Watch Fit 1–5**, dan **Watch D / D2 / D3**.
  - **Huawei Band (6–11)** otomatis memakai **Mode Notifikasi saja** (tidak menampilkan tab Aplikasi Jam).
  - **Wear OS** dapat memakai APK mandiri `:wear` (tanpa HP) atau mode Notifikasi.
  - Merek lain (**Samsung, Xiaomi, Amazfit, Garmin, Universal**) bekerja universal melalui **Mode Notifikasi**.
- **Default mode Notifikasi (`BAND_NOTIF`):** agar tombol **Kirim Tes** langsung berhasil lewat aplikasi pendamping (mis. Huawei Health) sebelum `.hap` resmi rilis.
- **Perbaikan bug & Android Lint:**
  - Memperbaiki error Lint `MissingPermission`, warning `WakelockTimeout` (batas 4 jam), kebocoran coroutine collector, dan notifikasi error non-ongoing di `LiveNavigationService`.
  - Menghapus duplikasi `sendRouteData` saat membuat rute GPX dan menambahkan tombol **Berhenti Navigasi** di layar Rute GPX.
  - Melokalisasi pesan kesehatan lokasi (`ID`/`EN`), menyinkronkan `USER_AGENT` di `OsmRouteMapCard`, memperbaiki `clearInterval` dan normalisasi `mapImagePath` di `watch-harmonyos/index.js`, serta membersihkan warning deprecation (`OpenInNew`, `mutableIntStateOf`, `ObsoleteSdkInt`).

## 1.0.0 — Rilis Perdana
- Versi resmi perdana menggunakan Semantic Versioning (`1.0.0`).
- Menambahkan fitur **Cek Pembaruan dari GitHub** & kartu **Tentang Aplikasi** (`putuwahyu29`).
- Memperbarui `README.md` (pengguna umum & developer) serta menambahkan `AGENTS.md`.
- Memperbaiki workflow GitHub Actions, menambahkan `concurrency`, dukungan *optional release signing*, `gradle-wrapper.jar`, dan konsumsi `routeManeuvers` mandiri di `:wear`.

## 2.10.1 — UI biru logo, Beranda clean, default GT 5

- Tema warna seluruh UI diselaraskan ke logo biru: permukaan navy gelap,
  aksen cyan/biru, teks putih/abu kebiruan. Kartu peringatan krem/oranye
  dan aksen hijau lama dihapus dari Beranda, Rute GPX, Setelan, pratinjau
  jam, peta, dan Wear OS.
- Beranda: satu kartu status navy ringkas dengan sakelar berlabel
  "Teruskan", daftar izin bersih, bantuan "Opsi terkunci di Android 13+?"
  menjadi teks kecil yang bisa dilipat, jarak dan radius kartu konsisten.
- Jam target Huawei kini default Jam Bulat dan ditampilkan sebagai
  **Huawei Watch GT 5** (bukan Smartband), termasuk migrasi satu kali
  untuk profil Smartband lama; pilihan Smartband manual tetap dihormati
  setelahnya. Logika transport per merek tidak berubah.

## 2.10.0 — Persiapan v1 Wear Engine + DevEco (jam 1.1.0, Wear OS 2.9.0-wear)

- HP: `CompositeWatchBridge` fan-out Wear OS + HarmonyOS dengan saklar
  per transport dari merek jam di Pengaturan (Huawei → HarmonyOS,
  Wear OS/Samsung → Wear OS, Universal → keduanya, merek tanpa aplikasi
  jam → notifikasi saja). Terpasang di `NavBandApp`; jalur notifikasi
  dan Wear OS tidak berubah perilaku.
- HP: `HarmonyOsWearEngineBridge` nyata di atas lapisan
  `WearEngineTransport` dengan binding refleksi ke `HiWear` bila SDK
  Wear Engine hadir di runtime (auth `DEVICE_MANAGER`, perangkat
  terhubung, `setPeerPkgName com.awd.wristroute.watch` + fingerprint
  dari `wearPeerFingerprint`, ping 204/205, pesan ≤ 1 KB, file
  `offline_route.json`/`map_snapshot.png` ≤ 4 MB, receiver
  hello/command). Tanpa SDK/izin/fingerprint: degradasi jujur
  NotConfigured/Error + false, tidak pernah crash. Dependensi HMS
  sengaja belum diaktifkan (versi SDK terkini belum terverifikasi;
  blok terkommentari + repository Huawei terfilter `com.huawei.*` di
  `settings.gradle.kts`, ProGuard keep `com.huawei.**`).
- `PayloadGuard`: nama jalan/ETA dipotong terjamin agar `nav_state`
  dan amplop telemetri selalu ≤ 1 KB (batas pesan P2P); file > 4 MB
  ditolak sebelum transport.
- Controller mengirim amplop telemetri berversi di samping `nav_state`
  legacy; parser Wear OS dan jam HarmonyOS menerima kedua bentuk.
  HP menjawab `hello` jam dengan `hello_ack`.
- Jam: proyek DevEco FA lite wearable lengkap (build-profile/hvigor/
  oh-package root+entry, `config.json` bundle `com.awd.wristroute.watch`
  v1.1.0, `js/MainAbility` menggantikan `js/default`, i18n, ikon
  vektor, `peer-config.js`). `index.js` diperbaiki: file dibedakan
  berdasarkan nama (rute vs gambar), amplop + legacy, BASI > 10 detik,
  terputus > 30 detik + reset status, getar edge-trigger per
  manuver/ambang, keadaan awal menunggu HP (bukan data contoh),
  handshake hello berpenjaga.
- Dokumentasi: `docs/wear-engine-pengajuan.md` (akun, HUAWEI ID,
  pengajuan `DEVICE_MANAGER`, fingerprint debug/release, DevEco,
  signing manual + UDID, sideload, peringatan Samsung belum terbukti)
  dan `watch-harmonyos/README.md`.
- Unit test baru `PayloadGuardTest` + `CompositeWatchBridgeTest`.
- Belum terbukti/menunggu Wahyu: persetujuan Wear Engine, versi SDK
  resmi + file `wearengine.js`, fingerprint kedua aplikasi, build HAP
  di DevEco, sideload GT 5 (terutama lewat Samsung), P2P nyata.

## Fondasi repo: Gradle wrapper + LICENSE

- Gradle wrapper ditambahkan: `gradlew`, `gradlew.bat`, dan
  `gradle/wrapper/gradle-wrapper.properties` menunjuk Gradle 8.8
  (cocok AGP 8.6.1 dan sama dengan CI). `gradle-wrapper.jar` resmi
  diekstrak dari distribusi Gradle lokal tetapi belum ter-push karena
  jalur push hanya menerima berkas teks; perlu sekali push git biasa.
- `LICENSE` ditambahkan sebagai placeholder hak cipta penuh
  (all rights reserved) atas nama putuwahyu29, sampai lisensi final
  diputuskan.

## 2.9.0 — Unit kedua MVP: foreground service + frame heading-up

- Panduan live kini berjalan di `LiveNavigationService`, foreground
  service bertipe `location` (izin `FOREGROUND_SERVICE` +
  `FOREGROUND_SERVICE_LOCATION`): LocationManager dimiliki service,
  fix mengalir ke `LiveNavigationController`, panduan tahan layar mati
  dan background. Notifikasi persisten ringkas berisi jarak, arah,
  nama jalan, ETA, dan aksi **Berhenti**; berhenti otomatis saat tiba.
- Izin lokasi ditolak atau lokasi HP mati tidak lagi diam: keadaan
  `LocationHealth` ditampilkan di UI (snackbar) dan notifikasi, service
  berhenti dengan jujur alih-alih pura-pura memandu.
- Mode `Peta` mengirim frame map **heading-up** berkala ke jam: tile
  OSM asli (cache disk) + polyline rute + puck pengendara, diputar
  mengikuti bearing, pengendara di bawah tengah frame 280x280, zoom
  menyesuaikan kecepatan, ukuran dibatasi maks 48 KB (PNG, menyusut,
  lalu JPEG). Interval min 1,5 detik dan hanya saat bergerak >= 8 m
  atau berbelok >= 10 derajat, refresh paksa tiap 6 detik; telemetri
  `nav_state` tetap terpisah 1x/detik.
- Aplikasi Wear OS dan HarmonyOS menandai frame **BASI** bila frame
  terbaru berumur lebih dari 10 detik.
- Logika murni baru (`HeadingUpFrame`, `FrameThrottle`,
  `LiveServicePolicy`) dengan unit test rotasi/proyeksi heading-up,
  throttle frame, dan matriks keputusan service.
- Wear OS naik ke 2.8.0-wear. Kanal HarmonyOS tetap stub Wear Engine
  sampai v1; frame mengalir lewat bridge yang sama begitu aktif.

## Logo baru bertema biru

- Ikon aplikasi HP dan Wear OS diganti logo WristRoute baru: muka jam
  bulat bezel cyan, peta mini navy, garis rute cyan menyala dari pin
  lokasi ke panah belokan kanan atas, latar navy pekat.
- Terpasang sebagai adaptive icon vektor (`ic_launcher_background` +
  `ic_launcher_foreground`) agar tajam di semua ukuran; versi SVG ada di
  `branding/wristroute-logo.svg`, master raster WebP disimpan lokal.

## 2.8.0 — Unit pertama MVP: manuver asli + mesin navigasi live

- Manuver OSRM tidak lagi dibuang: setiap step diparse penuh menjadi
  manuver terstruktur (jenis belokan, modifier, nama jalan, jarak, durasi,
  lokasi, bearing, exit bundaran) oleh `OsrmRouteParser` murni Kotlin.
- Format `offline_route` naik ke **v2**: `waypoints` kini geometri murni
  tanpa manuver palsu `STRAIGHT`, dan daftar `maneuvers` membawa perintah
  belok sungguhan. Pembaca v1 tetap bisa menggambar rute; aplikasi jam
  HarmonyOS dan Wear OS kini memakai daftar manuver untuk petunjuk belok.
- Mesin navigasi live baru di HP (`LiveNavigationEngine`): snap-to-route,
  jarak ke manuver berikutnya, ETA dan sisa jarak, deteksi keluar jalur
  dengan hysteresis (ambang 45 m, konfirmasi 3 fix, batas keras 120 m,
  pulih di 25 m), pemicu reroute sekali per penyimpangan, dan deteksi tiba.
- `LiveNavigationController` menyambungkan mesin ke lokasi HP, telemetri
  `nav_state` ter-throttle 1x/detik ke jam, dan reroute otomatis lewat
  `RouteService` saat keluar jalur terkonfirmasi. Panduan mulai otomatis
  begitu rute selesai dibuat.
- Protokol amplop berversi (`NavEnvelope`/`NavTelemetry`) sesuai desain
  roadmap: `{v, type, seq, ts, session, payload}`, telemetri < 1 KB.
- Unit test baru: parser manuver (termasuk bundaran, belok tajam, nama
  jalan kosong), snap/off-route/reroute/ETA/tiba, telemetri, serialisasi v2.
- Package final `com.awd.wristroute` (rename dari `com.navband.app`).

Berikutnya (unit MVP lanjutan): foreground service lokasi agar panduan
tahan layar mati, frame snapshot berkala heading-up, Gradle wrapper + LICENSE.

## 2.7.0

- Pemilih merek dan bentuk jam dengan pratinjau adaptif.
