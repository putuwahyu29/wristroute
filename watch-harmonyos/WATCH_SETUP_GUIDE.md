# Panduan Aplikasi Pendamping Jam (**Huawei Watch GT 5 / HarmonyOS**)

Folder `watch-harmonyos/` berisi kode sumber **HarmonyOS Lite Wearable** (JS/HML/CSS) untuk layar bundar **466×466** milik **Huawei Watch GT 5**, dengan desain orisinal **WristRoute** (3 mode: **Teks**, **HUD** dengan *progress rail* jarak belokan, dan **Peta**), sinkronisasi **Wear Engine**, **dan** mode **GPS Mandiri (`@system.geolocation`)** untuk mengikuti rute offline (`offline_route.json`).

> **Catatan teknis penting:**
> 1. File `.hap` untuk Huawei Watch GT 5 **harus** di-build & ditandatangani di **DevEco Studio** memakai akun **Huawei Developer** + persetujuan **Wear Engine** (tidak dapat dikompilasi di VM Linux/Android SDK ini).
> 2. **Tentang Peta Offline & Navigasi Tanpa HP di seri Watch GT:**
>    - Aplikasi pihak ketiga di *Lite Wearable* (Watch GT 5) memiliki ruang penyimpanan & RAM terbatas sehingga **tidak bisa** menjalankan mesin *vector map* dan *offline routing/rerouting* bebas satu negara seperti di HP.
>    - Pendekatan yang realistis adalah **pre-cache paket rute ringan** saat masih dekat HP: **potongan gambar peta raster** (`map_snapshot.png`, ~6–15 KB per frame/tile) + daftar *waypoint* belokan **`offline_route.json`**. Saat di jalan tanpa HP, jam memakai **GPS bawaan** (`@system.geolocation`) untuk menghitung jarak ke titik belok berikutnya, kecepatan (`km/h`), dan menggetarkan jam (`vibrator`).
>    - Untuk *peta offline satu provinsi + kontur penuh* di Watch GT 5, gunakan fitur **Impor `.gpx` dari tab Rute GPX → Huawei Health → Olahraga Outdoor → Rute**.

## Langkah Build `.hap` di DevEco Studio
Ringkasnya:
1. Daftar developer + verifikasi identitas, ajukan **HUAWEI ID Service**
   (package `com.awd.wristroute`, SHA-256 fingerprint, multi-store), lalu
   ajukan **Wear Engine** untuk aplikasi HP; review umumnya 1–2 minggu.
2. Buka folder `watch-harmonyos/` di **DevEco Studio** (proyek FA *Lite
   Wearable* sudah disiapkan: `build-profile.json5`, `hvigorfile.ts`,
   `oh-package.json5`, `entry/src/main/js/MainAbility/`).
3. Unduh file SDK `wearengine.js` resmi, taruh ke proyek, sesuaikan impor
   di `index.js`; isi fingerprint HP di
   `entry/src/main/js/MainAbility/pages/index/peer-config.js`.
4. Signing manual + debug profile `.p7b` berisi UDID jam, build HAP via
   Hvigor, sideload lewat DevEco Assistant (HAP di `/sdcard/haps/`).
   Jalur resmi mengasumsikan HP Huawei pra-HarmonyOS 5; kompatibilitas
   di HP Android non-Huawei perlu diverifikasi langsung pada perangkat.

## Format Paket JSON
### 1. Live Turn (`nav_state`)
```json
{
  "type": "nav_state",
  "source": "gmaps",
  "mode": "hud",
  "dir": "LEFT",
  "dist": "200 m",
  "street": "Jl. Jend. Sudirman",
  "eta": "12 mnt · 4,8 km",
  "speed": 42,
  "vib": true,
  "doubleVib": true,
  "hasMap": false,
  "ts": 1700000000000
}
```
### 2. Rute Offline Mandiri (`offline_route`)
```json
{
  "type": "offline_route",
  "hasOfflineMap": true,
  "waypoints": [
    { "lat": -6.1754, "lon": 106.8271, "dir": "STRAIGHT", "street": "Jl. Medan Merdeka" },
    { "lat": -6.1944, "lon": 106.8229, "dir": "ARRIVE", "street": "Bundaran HI" }
  ]
}
```
> Di sisi Android (`:app`), `HarmonyOsWearEngineBridge` + transport refleksi `ReflectiveWearEngineTransport` sudah nyata dan terpasang di `CompositeWatchBridge` (saklar merek jam). Ia mengikat API Wear Engine bila SDK hadir di APK dan terdegradasi jujur (false + status) selama persetujuan/dependensi SDK/fingerprint belum ada. Selain `nav_state` legacy di atas, HP kini juga mengirim amplop `telemetry` berversi, dan file dibedakan tegas berdasarkan nama: `offline_route.json` (rute) vs `map_snapshot.png` (frame).

## Otomatisasi Build `.hap` via GitHub Actions
Workflow [`.github/workflows/build-harmonyos-hap.yml`](../.github/workflows/build-harmonyos-hap.yml) sudah disiapkan (dijalankan manual via tab **Actions → Run workflow**).

Karena Huawei tidak mengizinkan unduhan publik `commandline-tools-linux-*.zip` tanpa login dan *Lite Wearable* wajib *manual signing*, tambahkan prasyarat berikut sebelum menjalankan job build:
1. File konfigurasi proyek DevEco FA (`build-profile.json5`, `oh-package.json5`, `hvigorfile.ts`) sudah ada di repo; buka sekali di **DevEco Studio** (SDK *Lite Wearable*) untuk memverifikasi versi SDK/signing, lalu commit penyesuaiannya bila DevEco menulis ulang.
2. Tambahkan **Repository Secrets** di GitHub (`Settings → Secrets and variables → Actions`):

| Secret | Keterangan |
| --- | --- |
| `HARMONYOS_CLI_TOOLS_URL` | URL unduhan pribadi untuk `commandline-tools-linux-*.zip` (hasil unduh dari Huawei Developer) |
| `HARMONYOS_P12_BASE64` | Isi file keystore `.p12` dalam format Base64 (`base64 -w0 keystore.p12`) |
| `HARMONYOS_CER_BASE64` | Isi file sertifikat `.cer` dalam format Base64 |
| `HARMONYOS_P7B_BASE64` | Isi file provisioning profile `.p7b` dalam format Base64 |
| `HARMONYOS_KEY_ALIAS` | Alias kunci di dalam `.p12` |
| `HARMONYOS_STORE_PASS` | Password keystore `.p12` |
| `HARMONYOS_KEY_PASS` | Password kunci (disarankan sama dengan `HARMONYOS_STORE_PASS`) |

> **Catatan Lite Wearable:** pada beberapa versi SDK lama (*legacy lite*), `hap-sign-tool` menandatangani file `.bin` di dalam arsip `.hap` (`-inForm bin`). Jika langkah signing di CI gagal karena format paket, sesuaikan `-inForm` dengan log build DevEco Studio Anda.

