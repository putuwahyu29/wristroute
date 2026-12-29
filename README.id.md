# WristRoute

<p align="center">
  <img src="branding/wristroute-logo.svg" width="128" height="128" alt="Logo WristRoute">
</p>

<p align="center">
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-MIT-yellow.svg?style=flat-square" alt="Lisensi MIT"></a>
  <img src="https://img.shields.io/badge/Platform-Android%20%7C%20Wear%20OS-green?style=flat-square&logo=android" alt="Platform">
  <img src="https://img.shields.io/badge/Language-Kotlin-purple?style=flat-square&logo=kotlin" alt="Kotlin">
  <img src="https://img.shields.io/badge/UI-Jetpack%20Compose-blue?style=flat-square&logo=jetpackcompose" alt="Jetpack Compose">
  <img src="https://img.shields.io/badge/Versi-v1.0.1-0ea5e9?style=flat-square" alt="Versi">
</p>

**WristRoute** adalah aplikasi Android open-source yang meneruskan petunjuk belok dari **Google Maps** dan **rute OpenStreetMap / GPX** ke smartwatch atau smartband Anda. Repositori ini juga mencakup aplikasi pendamping **Wear OS** mandiri (`:wear`) dan proyek sumber **HarmonyOS Lite Wearable** (`watch-harmonyos/`) untuk jam Huawei Watch GT.

---

## Language / Bahasa
* [English (Main)](README.md)
* [Bahasa Indonesia](README.id.md)

---

## Daftar Isi
- [Fitur Utama](#fitur-utama)
- [Perangkat yang Didukung](#perangkat-yang-didukung)
- [Cara Memasang (APK Signed)](#cara-memasang-apk-signed)
- [Cek Pembaruan Aplikasi](#cek-pembaruan-aplikasi)
- [Struktur Proyek](#struktur-proyek)
- [Build & Uji Lokal](#build--uji-lokal)
- [Standar CI/CD & Rilis](#standar-cicd--rilis)
- [Status Huawei Wear Engine](#status-huawei-wear-engine)
- [Kontribusi & Lisensi](#kontribusi--lisensi)

---

## Fitur Utama
- **Penerus Navigasi Google Maps** — Membaca notifikasi navigasi aktif dan menampilkan panah arah, nama jalan, jarak, serta ETA ke jam tangan.
- **OpenStreetMap & Rute GPX** — Tempel tautan rute Google Maps atau hitung rute melalui OSRM/Nominatim, pratinjau di peta interaktif, dan ekspor file `.gpx`.
- **Mesin Navigasi Langsung** — Layanan navigasi latar belakang dengan frame *heading-up*, telemetri, dan opsi hemat baterai (*Eco Mode*).
- **Aplikasi Wear OS Mandiri (`:wear`)** — Terhubung otomatis dengan aplikasi HP melalui Wearable Data Layer (memakai `applicationId` dan kunci signing yang sama) serta mendukung manuver rute offline.
- **Onboarding Perangkat Visual** — Pilih merek dan bentuk jam dengan pratinjau langsung.
- **Dwi Bahasa** — Mendukung Bahasa Indonesia dan English.
- **Utamakan Privasi** — Tanpa backend, tanpa login akun, dan tanpa pelacakan.

## Perangkat yang Didukung
| Platform / Merek | Mode yang Didukung |
| --- | --- |
| **Wear OS** | APK Wear OS mandiri (`:wear`) + Mode Notifikasi |
| **Huawei Watch GT 2–7, Watch 3–6, Ultimate, Buds, Fit, D** | Mode Notifikasi (sumber `watch-harmonyos/` disiapkan untuk DevEco Studio) |
| **Huawei Band 6–11** | Mode Notifikasi |
| **Smartwatch & Smartband Lainnya** | Mode Notifikasi melalui aplikasi pendamping jam |

## Cara Memasang (APK Signed)
1. Buka halaman **[GitHub Releases](https://github.com/putuwahyu29/wristroute/releases)**.
2. Unduh APK rilis bertanda tangan (*signed*) sesuai perangkat Anda:
   - **`wristroute-v<versi>-universal-release.apk`** — Aplikasi HP Android (`minSdk 26`).
   - **`wristroute-wear-v<versi>-universal-release.apk`** — Aplikasi pendamping Wear OS opsional (`minSdk 30`).
3. Izinkan instalasi dari browser/pengelola file jika diminta, lalu pasang.
4. Berikan izin **Akses Notifikasi** dan aktifkan notifikasi aplikasi di aplikasi pendamping jam Anda.

> Hanya **APK release bertanda tangan (signed)** yang diterbitkan di GitHub Releases. Build debug tidak pernah dipublikasikan sebagai rilis GitHub.

## Cek Pembaruan Aplikasi
Buka **Pengaturan → Tentang Aplikasi → Cek Pembaruan dari GitHub**. WristRoute memeriksa `https://api.github.com/repos/putuwahyu29/wristroute/releases/latest`, membandingkan Semantic Versioning terhadap `BuildConfig.VERSION_NAME`, dan menyediakan tautan langsung ke APK HP bertanda tangan terbaru.

## Struktur Proyek
```text
wristroute/
├── app/                     # Aplikasi Android HP (:app, Kotlin + Compose + Material 3)
├── wear/                    # Aplikasi Wear OS mandiri (:wear, minSdk 30)
├── watch-harmonyos/         # Sumber DevEco Studio FA Lite Wearable (Huawei Watch GT)
├── branding/                # Aset logo vektor (SVG)
├── CHANGELOG.md
├── LICENSE                  # Lisensi MIT
└── .github/workflows/       # Workflow CI/Release Android & validasi HAP HarmonyOS
```

## Build & Uji Lokal
**Prasyarat:** JDK 17+, Android SDK 35 (`platforms;android-35`, `build-tools;35.0.0`).

```bash
# Jalankan unit test dan verifikasi kompilasi debug untuk HP & Wear OS
./gradlew :app:testDebugUnitTest :app:assembleDebug :wear:assembleDebug
```

## Standar CI/CD & Rilis
- **Workflow:** [`.github/workflows/build-android.yml`](.github/workflows/build-android.yml)
  - Pada push/PR ke `main`: menjalankan unit test dan memverifikasi kompilasi debug.
  - Pada tag versi (`v*`): **wajib** mengisi keempat secret signing di bawah ini (`apksigner verify` dijalankan sebelum upload; workflow gagal jika secret kosong alih-alih jatuh ke debug APK):
    - `ANDROID_KEYSTORE_BASE64`
    - `ANDROID_KEYSTORE_PASSWORD`
    - `ANDROID_KEY_ALIAS`
    - `ANDROID_KEY_PASSWORD`
  - **Judul Rilis:** `WristRoute vX.Y.Z`
  - **Asset Rilis:** `wristroute-vX.Y.Z-universal-release.apk` dan `wristroute-wear-vX.Y.Z-universal-release.apk`
- **Versi:** Semantic Versioning (`MAJOR.MINOR.PATCH`). Pastikan `versionCode` dan `versionName` sinkron di `app/build.gradle.kts` dan `wear/build.gradle.kts`. Kedua modul harus memakai `applicationId` dan kunci signing yang sama agar Wearable Data Layer P2P aktif.
- **Workflow HarmonyOS:** [`.github/workflows/build-harmonyos-hap.yml`](.github/workflows/build-harmonyos-hap.yml) berjalan manual (`workflow_dispatch`) untuk memvalidasi sumber `watch-harmonyos/`; lihat [`watch-harmonyos/WATCH_SETUP_GUIDE.md`](watch-harmonyos/WATCH_SETUP_GUIDE.md).

## Status Huawei Wear Engine
`HarmonyOsWearEngineBridge` memakai binding refleksi (`ReflectiveWearEngineTransport`) agar build Android tetap berjalan aman selama persetujuan Huawei Wear Engine, koordinat SDK, dan `wearPeerFingerprint` belum dikonfigurasi. Saat belum dikonfigurasi, bridge secara jujur melaporkan `NotConfigured` tanpa crash.

## Kontribusi & Lisensi
- **Pembuat & Pengelola:** Agus Wahyu Dupayana ([@putuwahyu29](https://github.com/putuwahyu29))
- **Lisensi:** [Lisensi MIT](LICENSE)
- Kontribusi, laporan bug, dan pull request sangat dipersilakan. Pastikan tidak pernah melakukan commit keystore, secret, atau APK hasil build ke Git.
