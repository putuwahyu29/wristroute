# WristRoute — Aplikasi Jam HarmonyOS Lite Wearable

Kode sumber aplikasi pendamping jam untuk **Huawei Watch GT series**
(lite wearable, layar bundar 466×466), versi **1.1.0**, bundle
**`com.awd.wristroute.watch`**. Tiga mode tampilan: **Teks**, **HUD**
(progress rail jarak belokan), dan **Peta** (frame heading-up dari HP),
plus GPS mandiri mengikuti rute offline.

See [`WATCH_SETUP_GUIDE.md`](WATCH_SETUP_GUIDE.md) for Huawei Wear Engine, signing, and sideloading notes. Note that Huawei's official Wear Engine sideload flow targets Huawei phones running pre-HarmonyOS 5; compatibility on non-Huawei Android phones should be verified on target hardware.

## Struktur proyek (DevEco FA, bukan Stage)

```
watch-harmonyos/
├── build-profile.json5          # profil proyek (DevEco mengisi signing/SDK)
├── hvigorfile.ts
├── oh-package.json5
└── entry/
    ├── build-profile.json5      # apiType fa
    ├── hvigorfile.ts
    ├── oh-package.json5
    └── src/main/
        ├── config.json          # bundleName, liteWearable, izin, distroFilter
        ├── js/MainAbility/
        │   ├── app.js
        │   ├── i18n/            # en-US, id-ID
        │   └── pages/index/
        │       ├── index.js     # logika utama
        │       ├── index.hml / index.css
        │       └── peer-config.js   # package + fingerprint HP
        └── resources/base/
            ├── element/string.json
            └── media/icon.svg   # ekspor PNG bila DevEco mewajibkan
```

## Protokol dari HP

| Kanal | Isi | Aturan |
| --- | --- | --- |
| Pesan ≤ 1 KB | `nav_state` legacy | petunjuk belok datar |
| Pesan ≤ 1 KB | amplop `telemetry` `{v,type,seq,ts,session,payload}` | navigasi live |
| Pesan ≤ 1 KB | `hello` (jam→HP) / `hello_ack` (HP→jam) | handshake |
| File ≤ 4 MB | `offline_route.json` | rute v2: geometri + manuver |
| File ≤ 4 MB | `map_snapshot.png` | frame peta heading-up |

File **selalu** dibedakan berdasarkan nama: rute tidak pernah ditampilkan
sebagai gambar dan sebaliknya. Telemetri ditandai **BASI** setelah
10 detik tanpa pesan dan **terputus** setelah 30 detik. Getar bersifat
edge-trigger (sekali per ambang 200 m dan 60 m per manuver), bukan per
pesan. Keadaan awal adalah "Menunggu HP", bukan data contoh.

## Yang wajib diverifikasi saat pertama dibuka di DevEco

1. **SDK `wearengine.js`** — modul impor persisnya belum terbukti.
   Indikasi resmi: file SDK diunduh manual dan ditaruh ke proyek.
   Sesuaikan `import { P2pClient } from 'wearengine'` di `index.js`
   dengan file sebenarnya. API JS Wear Engine untuk lite wearable
   teruji di GT 4/GT 5 menurut forum resmi Huawei; lite tidak mendukung
   async API (kode ini callback-sinkron).
2. **Versi SDK + signing** di `build-profile.json5` — biarkan DevEco
   menulis ulang sesuai SDK terpasang; signing manual + debug profile
   `.p7b` berisi UDID jam (lihat dokumen pengajuan). Material signing
   tidak pernah di-commit.
3. **Ikon** `$media:icon` — repo membawa `icon.svg`; ekspor
   `icon.png` ke folder yang sama bila lite wearable menolak SVG.
4. **`distroFilter`** di `config.json` — cocokkan skema bentuk layar
   (bulat/persegi) dengan SDK terpasang.
5. **`peer-config.js`** — isi `phoneFingerprint` dengan SHA-256
   sertifikat aplikasi HP. Kosong = P2P nonaktif dan jam menampilkan
   keadaan menunggu yang jujur.
6. **Build HAP** lewat Hvigor Build Hap(s); hasil di
   `entry/build/outputs/hap/` (path mengikuti versi DevEco).
7. **Sideload** — panduan resmi mengasumsikan HP Huawei pra-HarmonyOS 5
   (HAP ke `/sdcard/haps/`, pair via Huawei Health, instal via DevEco
   Assistant). Lewat Samsung belum terbukti; lihat rencana bukti
   empiris di dokumen pengajuan.

## Catatan

- Folder lama `entry/src/main/js/default/` sudah dipindah ke
  `js/MainAbility/`; jangan mengedit salinan lama bila masih terlihat
  di riwayat.
- Workflow `.github/workflows/build-harmonyos-hap.yml` memvalidasi
  sumber ini; build HAP di CI tetap butuh command line tools Huawei +
  secret signing (lihat `WATCH_SETUP_GUIDE.md`).
