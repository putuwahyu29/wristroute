package com.awd.wristroute.ui.i18n

import com.awd.wristroute.model.ArrowStyle
import com.awd.wristroute.model.LabelLanguage
import com.awd.wristroute.model.ThemeMode
import com.awd.wristroute.model.WatchBrand
import com.awd.wristroute.model.WatchFormFactor

data class AppStrings(
    val tabHome: String,
    val tabGpx: String,
    val tabSettings: String,
    val titleHome: String,
    val titleGpx: String,
    val titleSettings: String,

    val targetWatchLabel: String,
    val changeWatchBtn: String,
    val pickerTitle: String,
    val pickerSubtitle: String,
    val pickerBrandHeading: String,
    val pickerFormHeading: String,
    val doneBtn: String,

    val statusNeedsPermission: String,
    val statusNeedsPermissionDesc: String,
    val statusPaused: String,
    val statusPausedDesc: String,
    val statusReady: String,
    val statusReadyDesc: (Int) -> String,
    val statusWaiting: String,
    val statusWaitingDesc: String,
    val forwardingToggleLabel: String,

    val permissionsTitle: String,
    val permNotifAccessTitle: String,
    val permNotifAccessDesc: String,
    val permNotifMasterOffDesc: String,
    val permNotifAccessBtn: String,
    val permPostNotifTitle: String,
    val permPostNotifDesc: String,
    val permPostNotifBtn: String,
    val permBatteryTitle: String,
    val permBatteryDesc: String,
    val permBatteryBtn: String,
    val permActiveBadge: String,
    val restrictedTitle: String,
    val restrictedDesc: String,
    val restrictedBtn: String,

    val previewTitle: String,
    val badgeLive: String,
    val badgeSample: String,
    val justNow: String,
    val pickDirectionLabel: String,
    val sendTestBtn: String,
    val sendTestDelayedBtn: (Int) -> String,
    val simulateBtn: String,
    val stopSimulateBtn: String,
    val simulationDoneToast: String,
    val clearNotifToast: String,
    val companionFallback: String,
    val companionNotFoundToast: String,
    val mapsNotFoundToast: String,
    val testSentToast: (String) -> String,
    val testDelayedHintToast: String,
    val testFailedToast: String,
    val notifEnabledToast: String,
    val notifNeededToast: String,

    val setupGuideTitle: String,
    val liveUpdatesSettingsBtn: String,
    val setupSteps: List<String>,

    val gpxCardTitle: String,
    val gpxExampleChip: String,
    val gpxMyLocation: String,
    val gpxLocating: String,
    val gpxStartLabel: String,
    val gpxStartPlaceholder: String,
    val gpxEndLabel: String,
    val gpxEndPlaceholder: String,
    val gpxNameLabel: String,
    val gpxNamePlaceholder: String,
    val gpxModeLabel: String,
    val gpxModeCycling: String,
    val gpxModeWalking: String,
    val gpxModeDriving: String,
    val gpxSearchNote: String,
    val gpxGenerateBtn: String,
    val gpxGeneratingBtn: String,
    val gpxPointsLabel: String,
    val gpxShareBtn: String,
    val gpxSaveBtn: String,
    val gpxStepsTitle: String,
    val gpxGuideTitle: String,
    val gpxGuideSteps: List<String>,
    val gpxSavedToast: String,
    val gpxSaveFailedToast: String,
    val gpxShareFailedToast: String,
    val gpxLinkLoadedToast: String,
    val gpxLocationSetToast: String,
    val gpxLocationDeniedToast: String,
    val gpxNeedEndError: String,
    val mapPickStart: String,
    val mapPickEnd: String,
    val mapFitRoute: String,

    val previewBandTab: String,
    val previewWatchOsTab: String,
    val watchSourceMap: String,
    val watchModeText: String,
    val watchModeMap: String,
    val watchCompanionHint: String,
    val watchGmapsMapHint: String,
    val watchRouteEmptyMapHint: String,
    val watchOsmLoading: String,
    val watchPacketPreparedToast: String,

    val appearanceTitle: String,
    val themeLabel: String,
    val languageLabel: String,
    val watchDisplayTitle: String,
    val screenProfileLabel: String,
    val screenProfileDesc: String,
    val arrowStyleLabel: String,
    val doubleVibrateTitle: String,
    val doubleVibrateDesc: String,
    val ecoModeTitle: String,
    val ecoModeDesc: String,
    val showEtaTitle: String,
    val showEtaDesc: String,
    val updateIntervalLabel: String,
    val secondsShort: String,
    val systemTitle: String,
    val sysNotifAccess: String,
    val sysBattery: String,
    val sysAppInfo: String,
    val aboutTitle: String,
    val aboutDescription: String,
    val aboutDeveloperLabel: String,
    val aboutVersionLabel: (String) -> String,
    val aboutGithubBtn: String,
    val updateCheckBtn: String,
    val updateChecking: String,
    val updateUpToDate: (String) -> String,
    val updateAvailable: (String) -> String,
    val updateDownloadBtn: String,
    val updateNoRelease: String,
    val updateError: (String) -> String,
    val footerText: String
) {
    fun screenProfileLabel(profile: com.awd.wristroute.model.BandScreenProfile): String = when (profile) {
        com.awd.wristroute.model.BandScreenProfile.COMPACT -> if (isEnglish) "Compact" else "Ringkas"
        com.awd.wristroute.model.BandScreenProfile.STANDARD -> if (isEnglish) "Standard" else "Standar"
        com.awd.wristroute.model.BandScreenProfile.WIDE -> if (isEnglish) "Wide" else "Lebar"
    }

    fun themeLabel(mode: ThemeMode): String = when (mode) {
        ThemeMode.SYSTEM -> if (isEnglish) "System" else "Sistem"
        ThemeMode.LIGHT -> if (isEnglish) "Light" else "Terang"
        ThemeMode.DARK -> if (isEnglish) "Dark" else "Gelap"
    }

    fun arrowStyleTitle(style: ArrowStyle): String = when (style) {
        ArrowStyle.GEOMETRIC_BLOCKS -> if (isEnglish) "Blocks & Triangles" else "Kotak & Segitiga"
        ArrowStyle.SOLID_PIXEL -> if (isEnglish) "Solid Pixel" else "Pixel Kotak"
        ArrowStyle.COMPACT_UNICODE -> if (isEnglish) "Single Symbol" else "Simbol Ringkas"
        ArrowStyle.STANDARD_ARROW -> if (isEnglish) "Standard Arrows" else "Panah Standar"
        ArrowStyle.ASCII_SIMPLE -> if (isEnglish) "Plain ASCII" else "ASCII Universal"
        ArrowStyle.MONO_DOT_GRID -> if (isEnglish) "Dot Grid (No Hangul Space)" else "Grid Titik (Tanpa Hangul)"
        ArrowStyle.TEXT_ONLY -> if (isEnglish) "Text Only" else "Teks Saja"
    }

    fun arrowStyleDesc(style: ArrowStyle): String = when (style) {
        ArrowStyle.GEOMETRIC_BLOCKS -> if (isEnglish) {
            "Geometric arrows (■ ◢ ◣ ◤ ◥) — best for Huawei GT/Band"
        } else {
            "Panah blok geometris (■ ◢ ◣ ◤ ◥) — optimal di Huawei GT/Band"
        }
        ArrowStyle.SOLID_PIXEL -> if (isEnglish) {
            "Solid squares only (■)"
        } else {
            "Kotak solid saja (■)"
        }
        ArrowStyle.COMPACT_UNICODE -> if (isEnglish) {
            "Non-emoji 1-line symbols (▲ ◀ ▶ ◤ ◥ ○ ●)"
        } else {
            "Simbol 1 baris non-emoji (▲ ◀ ▶ ◤ ◥ ○ ●)"
        }
        ArrowStyle.STANDARD_ARROW -> if (isEnglish) {
            "Classic Unicode arrows (↑ ← → ↖ ↗ ↺ ↻) — Wear OS / Galaxy / Garmin"
        } else {
            "Panah Unicode klasik (↑ ← → ↖ ↗ ↺ ↻) — Wear OS / Galaxy / Garmin"
        }
        ArrowStyle.ASCII_SIMPLE -> if (isEnglish) {
            "Pure ASCII text (^ <- -> <-U) — works on every firmware"
        } else {
            "Teks ASCII murni (^ <- -> <-U) — terbaca di semua firmware"
        }
        ArrowStyle.MONO_DOT_GRID -> if (isEnglish) {
            "Dot matrix (●) with wide spaces (for bands that collapse filler spaces)"
        } else {
            "Matriks titik (●) dengan spasi lebar (untuk band yang menghapus filler)"
        }
        ArrowStyle.TEXT_ONLY -> if (isEnglish) {
            "No arrow glyph — clean distance, direction & street name only"
        } else {
            "Tanpa simbol panah — hanya jarak, arah & nama jalan"
        }
    }

    fun brandLabel(brand: WatchBrand): String = when (brand) {
        WatchBrand.OTHER -> if (isEnglish) "Universal" else "Lainnya"
        else -> brand.displayName
    }

    fun brandCompanionLabel(brand: WatchBrand): String = when (brand) {
        WatchBrand.OTHER -> if (isEnglish) "Watch App" else "Aplikasi Jam"
        else -> brand.companionAppName
    }

    fun companionNotInstalledToast(brand: WatchBrand): String = when (brand) {
        WatchBrand.OTHER -> companionNotFoundToast
        else -> if (isEnglish) {
            "${brand.companionAppName} is not installed on this phone"
        } else {
            "${brand.companionAppName} belum terpasang di HP"
        }
    }

    /** Display name for the target device, reflecting supported series per brand. */
    fun targetWatchName(brand: WatchBrand, form: WatchFormFactor): String = when {
        brand == WatchBrand.HUAWEI && form == WatchFormFactor.ROUND_WATCH ->
            "Huawei Watch (GT / Ultimate / Watch)"
        brand == WatchBrand.HUAWEI && form == WatchFormFactor.SQUARE_WATCH ->
            "Huawei Watch Fit / Watch D"
        brand == WatchBrand.HUAWEI && form == WatchFormFactor.SMARTBAND ->
            "Huawei Band"
        else -> "${brandLabel(brand)} · ${formFactorLabel(form)}"
    }

    fun formFactorLabel(form: WatchFormFactor): String = when (form) {
        WatchFormFactor.SMARTBAND -> "Smartband"
        WatchFormFactor.ROUND_WATCH -> if (isEnglish) "Round Watch" else "Jam Bulat"
        WatchFormFactor.SQUARE_WATCH -> if (isEnglish) "Square Watch" else "Jam Kotak"
    }

    fun formFactorExampleFor(brand: WatchBrand, form: WatchFormFactor): String = when (brand) {
        WatchBrand.HUAWEI -> when (form) {
            WatchFormFactor.ROUND_WATCH -> "GT 2–7 · Watch 3–6 · Ultimate · Buds"
            WatchFormFactor.SQUARE_WATCH -> "Watch Fit 1–5 · Watch D / D2 / D3"
            WatchFormFactor.SMARTBAND -> if (isEnglish) "Band 6–11 (Notif only)" else "Band 6–11 (Notif saja)"
        }
        WatchBrand.WEAR_OS -> when (form) {
            WatchFormFactor.ROUND_WATCH -> if (isEnglish) "Round Wear OS (standalone)" else "Wear OS bulat (mandiri)"
            WatchFormFactor.SQUARE_WATCH -> if (isEnglish) "Square Wear OS (standalone)" else "Wear OS kotak (mandiri)"
            WatchFormFactor.SMARTBAND -> "Smartband"
        }
        WatchBrand.SAMSUNG -> when (form) {
            WatchFormFactor.ROUND_WATCH -> "Galaxy Watch (Notif / Wear OS)"
            WatchFormFactor.SQUARE_WATCH -> "Galaxy Watch Ultra / Square"
            WatchFormFactor.SMARTBAND -> "Galaxy Fit"
        }
        WatchBrand.XIAOMI -> when (form) {
            WatchFormFactor.SMARTBAND -> "Xiaomi Smart Band"
            WatchFormFactor.ROUND_WATCH -> "Xiaomi Watch S / S Pro"
            WatchFormFactor.SQUARE_WATCH -> "Redmi Watch"
        }
        WatchBrand.AMAZFIT -> when (form) {
            WatchFormFactor.ROUND_WATCH -> "GTR · Balance · T-Rex"
            WatchFormFactor.SQUARE_WATCH -> "GTS · Bip · Active"
            WatchFormFactor.SMARTBAND -> "Amazfit Band"
        }
        WatchBrand.GARMIN -> when (form) {
            WatchFormFactor.ROUND_WATCH -> "Forerunner · Fenix · Venu"
            WatchFormFactor.SQUARE_WATCH -> "Venu Sq · Instinct"
            WatchFormFactor.SMARTBAND -> "Vivosmart"
        }
        WatchBrand.OTHER -> when (form) {
            WatchFormFactor.ROUND_WATCH -> if (isEnglish) "Any round watch" else "Semua jam bulat"
            WatchFormFactor.SQUARE_WATCH -> if (isEnglish) "Any square watch" else "Semua jam kotak"
            WatchFormFactor.SMARTBAND -> if (isEnglish) "Any smartband" else "Semua smartband"
        }
    }

    fun capabilityBadge(brand: WatchBrand, form: WatchFormFactor): String = when {
        brand == WatchBrand.HUAWEI && form == WatchFormFactor.SMARTBAND ->
            if (isEnglish) "Notifications only" else "Notifikasi saja"
        brand == WatchBrand.HUAWEI ->
            if (isEnglish) "Notif + Watch App (soon)" else "Notif + Aplikasi Jam (segera)"
        brand == WatchBrand.WEAR_OS ->
            if (isEnglish) "Notif + Standalone APK" else "Notif + APK Mandiri"
        else ->
            if (isEnglish) "Notifications only" else "Notifikasi saja"
    }

    fun brandCapabilityNote(brand: WatchBrand, form: WatchFormFactor = brand.defaultFormFactor): String = when {
        brand == WatchBrand.HUAWEI && form == WatchFormFactor.SMARTBAND -> if (isEnglish) {
            "Huawei Band series does not support internal HarmonyOS apps — works via Huawei Health notifications."
        } else {
            "Seri Huawei Band tidak mendukung aplikasi internal HarmonyOS — gunakan mode Notifikasi lewat Huawei Health."
        }
        brand == WatchBrand.HUAWEI -> if (isEnglish) {
            "Supports notifications (ready now) & HarmonyOS AppGallery watch app (coming soon for Watch GT / Watch / Ultimate / Buds / Fit / D)."
        } else {
            "Mendukung Notifikasi (siap dipakai) & Aplikasi Jam HarmonyOS (segera untuk Watch GT / Watch / Ultimate / Buds / Fit / D)."
        }
        brand == WatchBrand.WEAR_OS -> if (isEnglish) {
            "Works via notifications, and the standalone Wear OS APK can also run directly on the watch with GPS without a phone."
        } else {
            "Berjalan lewat Notifikasi, dan APK Wear OS mandiri juga bisa jalan langsung di jam dengan GPS tanpa HP."
        }
        else -> if (isEnglish) {
            "Works universally via Notification mode on this brand's companion app."
        } else {
            "Berjalan universal lewat mode Notifikasi melalui aplikasi pendamping merek ini."
        }
    }

    fun watchAppCaptionFor(brand: WatchBrand): String = when (brand) {
        WatchBrand.HUAWEI -> if (isEnglish) {
            "HarmonyOS • Watch App (coming soon)"
        } else {
            "HarmonyOS • Aplikasi Jam (segera)"
        }
        WatchBrand.WEAR_OS -> if (isEnglish) {
            "Wear OS • Standalone Watch App & GPS"
        } else {
            "Wear OS • Aplikasi Jam Mandiri & GPS"
        }
        else -> watchCompanionHint
    }

    fun watchAppNotConnectedToast(brand: WatchBrand): String = when (brand) {
        WatchBrand.HUAWEI -> if (isEnglish) {
            "HarmonyOS watch app is not installed yet — switch to Notifications mode to test now."
        } else {
            "Aplikasi jam HarmonyOS belum tersedia — pakai mode Notifikasi untuk tes sekarang."
        }
        WatchBrand.WEAR_OS -> watchPacketPreparedToast
        else -> if (isEnglish) "Use Notification mode" else "Gunakan mode Notifikasi"
    }

    fun dynamicSetupSteps(brand: WatchBrand): List<String> {
        val companion = brandCompanionLabel(brand)
        val installStep = if (isEnglish) {
            "Complete the permission checklist above (Notification Access, Post Notifications, and Unrestricted Battery)."
        } else {
            "Selesaikan checklist izin di atas (Akses Notifikasi, Kirim Notifikasi, dan Optimasi Baterai dimatikan)."
        }
        val companionStep = if (isEnglish) {
            "Open $companion, enable notifications for WristRoute, and disable notifications for Google Maps."
        } else {
            "Buka $companion, aktifkan notifikasi WristRoute, lalu matikan notifikasi Google Maps."
        }
        val liveUpdatesStep = if (isEnglish) {
            "Turn off Google Maps Live Updates: tap the button below (Settings → Apps → Maps → Notifications → turn off \"Live Updates\")."
        } else {
            "Matikan Live Updates Google Maps: ketuk tombol di bawah (Setelan → Aplikasi → Maps → Notifikasi → matikan \"Live Updates\")."
        }
        val firstNavStep = if (isEnglish) {
            "Tap Send Test to confirm it reaches your watch, then open Google Maps and start navigation — turns appear automatically."
        } else {
            "Ketuk Kirim Tes untuk memastikan sampai ke jam, lalu buka Google Maps dan mulai navigasi — arah akan muncul otomatis."
        }
        val extraStep = when (brand) {
            WatchBrand.HUAWEI -> if (isEnglish) {
                "Offline route: import .gpx in Huawei Health (Me → My Routes)."
            } else {
                "Rute offline: impor .gpx di Huawei Health (Saya → Rute Saya)."
            }
            WatchBrand.WEAR_OS, WatchBrand.SAMSUNG -> if (isEnglish) {
                "App mode: install WristRoute Wear on the watch for GPS or phone sync."
            } else {
                "Mode aplikasi: pasang WristRoute Wear di jam untuk GPS atau sinkron HP."
            }
            WatchBrand.AMAZFIT, WatchBrand.GARMIN -> if (isEnglish) {
                "Offline route: import .gpx in $companion."
            } else {
                "Rute offline: impor .gpx di $companion."
            }
            WatchBrand.XIAOMI, WatchBrand.OTHER -> null
        }
        return listOfNotNull(installStep, companionStep, liveUpdatesStep, firstNavStep, extraStep)
    }

    val isEnglish: Boolean get() = titleSettings == "Settings"
}

fun stringsFor(language: LabelLanguage): AppStrings = when (language) {
    LabelLanguage.INDONESIAN -> IndonesianStrings
    LabelLanguage.ENGLISH -> EnglishStrings
}

private val IndonesianStrings = AppStrings(
    tabHome = "Beranda",
    tabGpx = "Rute GPX",
    tabSettings = "Setelan",
    titleHome = "WristRoute",
    titleGpx = "Rute GPX",
    titleSettings = "Setelan",

    targetWatchLabel = "Jam target",
    changeWatchBtn = "Ubah",
    pickerTitle = "Pilih jam & bentuk layar",
    pickerSubtitle = "Menyesuaikan pratinjau dan mode jam.",
    pickerBrandHeading = "Merek / ekosistem",
    pickerFormHeading = "Bentuk layar",
    doneBtn = "Selesai",

    statusNeedsPermission = "Izin belum lengkap",
    statusNeedsPermissionDesc = "Aktifkan izin notifikasi dulu",
    statusPaused = "Dijeda",
    statusPausedDesc = "Aktifkan sakelar untuk mulai",
    statusReady = "Aktif",
    statusReadyDesc = { count -> "$count arah terkirim" },
    statusWaiting = "Menunggu layanan",
    statusWaitingDesc = "Matikan lalu nyalakan lagi Akses Notifikasi",
    forwardingToggleLabel = "Teruskan",

    permissionsTitle = "Izin Android",
    permNotifAccessTitle = "Akses Notifikasi",
    permNotifAccessDesc = "Membaca arah dari Google Maps",
    permNotifMasterOffDesc = "Toggle utama akses notifikasi mati atau layanan belum terhubung. Ketuk untuk mengaktifkan ulang.",
    permNotifAccessBtn = "Aktifkan",
    permPostNotifTitle = "Kirim Notifikasi",
    permPostNotifDesc = "Meneruskan arah ke aplikasi jam",
    permPostNotifBtn = "Izinkan",
    permBatteryTitle = "Optimasi Baterai",
    permBatteryDesc = "Pilih \"Tidak dibatasi\"",
    permBatteryBtn = "Atur",
    permActiveBadge = "Aktif",
    restrictedTitle = "Opsi terkunci di Android 13+?",
    restrictedDesc = "Info Aplikasi → ⋮ → Izinkan setelan yang dibatasi.",
    restrictedBtn = "Info Aplikasi",

    previewTitle = "Pratinjau",
    badgeLive = "LIVE",
    badgeSample = "CONTOH",
    justNow = "Baru saja",
    pickDirectionLabel = "Uji arah",
    sendTestBtn = "Kirim Tes ke Jam",
    sendTestDelayedBtn = { sec -> "${sec} dtk" },
    simulateBtn = "Simulasi Rute",
    stopSimulateBtn = "Hentikan",
    simulationDoneToast = "Simulasi selesai",
    clearNotifToast = "Notifikasi dibersihkan",
    companionFallback = "Aplikasi Jam",
    companionNotFoundToast = "Buka aplikasi pendamping jam",
    mapsNotFoundToast = "Google Maps tidak terpasang",
    testSentToast = { title -> "Terkirim: $title" },
    testDelayedHintToast = "Kunci layar HP sekarang — tes dikirim dalam 5 detik",
    testFailedToast = "Gagal kirim. Cek izin notifikasi.",
    notifEnabledToast = "Izin notifikasi aktif",
    notifNeededToast = "Izin notifikasi dibutuhkan",

    setupGuideTitle = "Tutorial setup sampai navigasi pertama",
    liveUpdatesSettingsBtn = "Matikan Live Updates di Maps",
    setupSteps = listOf(
        "Aktifkan notifikasi WristRoute di aplikasi jam, matikan notifikasi Google Maps.",
        "Jika arah tidak terbaca: Setelan → Aplikasi → Maps → Notifikasi → matikan \"Live Updates\"."
    ),

    gpxCardTitle = "Rute GPX Offline",
    gpxExampleChip = "Contoh rute",
    gpxMyLocation = "Lokasiku",
    gpxLocating = "Mencari GPS...",
    gpxStartLabel = "Titik awal",
    gpxStartPlaceholder = "Ketuk peta, Lokasiku, atau tempel link",
    gpxEndLabel = "Tujuan",
    gpxEndPlaceholder = "Nama tempat, koordinat, atau link Maps",
    gpxNameLabel = "Nama rute (opsional)",
    gpxNamePlaceholder = "Gowes Pagi",
    gpxModeLabel = "Mode",
    gpxModeCycling = "Sepeda",
    gpxModeWalking = "Jalan / Lari",
    gpxModeDriving = "Motor / Mobil",
    gpxSearchNote = "Cari tempat via OpenStreetMap. Jika tidak ketemu, bagikan pin dari Google Maps → WristRoute.",
    gpxGenerateBtn = "Buat Rute GPX",
    gpxGeneratingBtn = "Menghitung...",
    gpxPointsLabel = "titik",
    gpxShareBtn = "Bagikan GPX",
    gpxSaveBtn = "Simpan File",
    gpxStepsTitle = "Langkah awal",
    gpxGuideTitle = "Impor ke jam",
    gpxGuideSteps = listOf(
        "Tentukan awal & tujuan, lalu tekan Buat Rute GPX.",
        "Simpan atau bagikan file .gpx.",
        "HarmonyOS (Huawei Health): Saya → Rute Saya → Impor Rute → Kirim ke jam.",
        "Zepp / Garmin: impor file .gpx yang sama ke menu Rute."
    ),
    gpxSavedToast = "GPX tersimpan",
    gpxSaveFailedToast = "Gagal menyimpan GPX",
    gpxShareFailedToast = "Gagal membagikan GPX",
    gpxLinkLoadedToast = "Link dimuat ke Rute GPX",
    gpxLocationSetToast = "Titik awal memakai lokasimu saat ini",
    gpxLocationDeniedToast = "Izin lokasi diperlukan untuk Lokasiku",
    gpxNeedEndError = "Isi Tujuan atau tempel link rute /dir/ di Titik awal.",
    mapPickStart = "Set Awal",
    mapPickEnd = "Set Tujuan",
    mapFitRoute = "Pas rute",

    previewBandTab = "Notifikasi",
    previewWatchOsTab = "Aplikasi Jam",
    watchSourceMap = "Peta WristRoute",
    watchModeText = "Teks",
    watchModeMap = "Peta",
    watchCompanionHint = "Mode Aplikasi Jam",
    watchGmapsMapHint = "Google Maps kirim teks arah • peta pakai OSM sekitar GPS",
    watchRouteEmptyMapHint = "Buat rute di Rute GPX untuk garis rute",
    watchOsmLoading = "Memuat peta OSM...",
    watchPacketPreparedToast = "Belum ada jam Wear OS terhubung",

    appearanceTitle = "Tampilan",
    themeLabel = "Tema",
    languageLabel = "Bahasa",
    watchDisplayTitle = "Notifikasi Jam",
    screenProfileLabel = "Ukuran layar jam",
    screenProfileDesc = "Sesuaikan lebar teks untuk layar band, kotak, atau bulat",
    arrowStyleLabel = "Gaya Panah",
    doubleVibrateTitle = "Getar 2× dekat belokan",
    doubleVibrateDesc = "Kirim getaran ganda saat jarak ≤100 m & tiba",
    ecoModeTitle = "Mode Hemat",
    ecoModeDesc = "Hanya kirim saat arah berubah atau ambang 300/100/50 m",
    showEtaTitle = "Tampilkan ETA",
    showEtaDesc = "Sisa waktu & jarak di bawah nama jalan",
    updateIntervalLabel = "Jeda pembaruan jarak",
    secondsShort = "dtk",
    systemTitle = "Sistem",
    sysNotifAccess = "Akses Notifikasi",
    sysBattery = "Optimasi Baterai",
    sysAppInfo = "Info Aplikasi",
    aboutTitle = "Tentang Aplikasi",
    aboutDescription = "WristRoute membantu menampilkan petunjuk navigasi Google Maps dan rute GPX langsung di smartwatch atau smartband Anda.",
    aboutDeveloperLabel = "Dibuat oleh Agus Wahyu Dupayana (@putuwahyu29)",
    aboutVersionLabel = { v -> "Versi v$v" },
    aboutGithubBtn = "Buka Repositori GitHub",
    updateCheckBtn = "Cek Pembaruan dari GitHub",
    updateChecking = "Memeriksa pembaruan…",
    updateUpToDate = { v -> "Sudah menggunakan versi terbaru (v$v)." },
    updateAvailable = { v -> "Pembaruan tersedia: v$v" },
    updateDownloadBtn = "Unduh APK dari GitHub",
    updateNoRelease = "Belum ada rilis yang diterbitkan di GitHub.",
    updateError = { err -> "Gagal memeriksa pembaruan: $err" },
    footerText = "WristRoute v${com.awd.wristroute.BuildConfig.VERSION_NAME} · Agus Wahyu Dupayana"
)

private val EnglishStrings = AppStrings(
    tabHome = "Home",
    tabGpx = "GPX Route",
    tabSettings = "Settings",
    titleHome = "WristRoute",
    titleGpx = "GPX Route",
    titleSettings = "Settings",

    targetWatchLabel = "Target watch",
    changeWatchBtn = "Change",
    pickerTitle = "Choose watch & display",
    pickerSubtitle = "Adapts preview and available modes.",
    pickerBrandHeading = "Brand / ecosystem",
    pickerFormHeading = "Display shape",
    doneBtn = "Done",

    statusNeedsPermission = "Permissions needed",
    statusNeedsPermissionDesc = "Enable notification access first",
    statusPaused = "Paused",
    statusPausedDesc = "Turn on switch to start",
    statusReady = "Active",
    statusReadyDesc = { count -> "$count alerts sent" },
    statusWaiting = "Waiting for service",
    statusWaitingDesc = "Toggle Notification Access off and on",
    forwardingToggleLabel = "Forward",

    permissionsTitle = "Android Permissions",
    permNotifAccessTitle = "Notification Access",
    permNotifAccessDesc = "Reads turns from Google Maps",
    permNotifMasterOffDesc = "Master notification access toggle is off or the listener is disconnected. Tap to re-enable.",
    permNotifAccessBtn = "Enable",
    permPostNotifTitle = "Post Notifications",
    permPostNotifDesc = "Forwards arrows to watch app",
    permPostNotifBtn = "Allow",
    permBatteryTitle = "Battery Optimization",
    permBatteryDesc = "Set to \"Unrestricted\"",
    permBatteryBtn = "Open",
    permActiveBadge = "On",
    restrictedTitle = "Locked on Android 13+?",
    restrictedDesc = "App Info → ⋮ → Allow restricted settings.",
    restrictedBtn = "App Info",

    previewTitle = "Preview",
    badgeLive = "LIVE",
    badgeSample = "SAMPLE",
    justNow = "Just now",
    pickDirectionLabel = "Preview turn",
    sendTestBtn = "Send Test to Watch",
    sendTestDelayedBtn = { sec -> "${sec}s" },
    simulateBtn = "Simulate Route",
    stopSimulateBtn = "Stop",
    simulationDoneToast = "Simulation finished",
    clearNotifToast = "Alert cleared",
    companionFallback = "Watch App",
    companionNotFoundToast = "Open your watch companion app",
    mapsNotFoundToast = "Google Maps not installed",
    testSentToast = { title -> "Sent: $title" },
    testDelayedHintToast = "Lock your screen now — test fires in 5 seconds",
    testFailedToast = "Send failed. Check permission.",
    notifEnabledToast = "Notifications enabled",
    notifNeededToast = "Notification permission required",

    setupGuideTitle = "Setup tutorial to first navigation",
    liveUpdatesSettingsBtn = "Turn off Live Updates in Maps",
    setupSteps = listOf(
        "Enable WristRoute alerts in your watch app and turn off Google Maps alerts.",
        "If turns aren't detected: Settings → Apps → Maps → Notifications → turn off \"Live Updates\"."
    ),

    gpxCardTitle = "Offline GPX Route",
    gpxExampleChip = "Sample route",
    gpxMyLocation = "My Location",
    gpxLocating = "Getting GPS...",
    gpxStartLabel = "Start",
    gpxStartPlaceholder = "Tap map, My Location, or paste link",
    gpxEndLabel = "Destination",
    gpxEndPlaceholder = "Place, coordinates, or Maps link",
    gpxNameLabel = "Route name (optional)",
    gpxNamePlaceholder = "Morning Ride",
    gpxModeLabel = "Mode",
    gpxModeCycling = "Bike",
    gpxModeWalking = "Walk / Run",
    gpxModeDriving = "Drive",
    gpxSearchNote = "Search uses OpenStreetMap. For unlisted spots, share the pin from Google Maps → WristRoute.",
    gpxGenerateBtn = "Generate GPX",
    gpxGeneratingBtn = "Routing...",
    gpxPointsLabel = "pts",
    gpxShareBtn = "Share GPX",
    gpxSaveBtn = "Save File",
    gpxStepsTitle = "First steps",
    gpxGuideTitle = "Import to watch",
    gpxGuideSteps = listOf(
        "Pick start and destination, then tap Generate GPX.",
        "Save or share the .gpx file.",
        "HarmonyOS (Huawei Health): Me → My Routes → Import Route → Send to watch.",
        "Zepp / Garmin: import the same .gpx under Routes."
    ),
    gpxSavedToast = "GPX saved",
    gpxSaveFailedToast = "Failed to save GPX",
    gpxShareFailedToast = "Failed to share GPX",
    gpxLinkLoadedToast = "Link loaded into GPX Route",
    gpxLocationSetToast = "Start set to current location",
    gpxLocationDeniedToast = "Location permission needed for My Location",
    gpxNeedEndError = "Enter a Destination or paste a /dir/ link in Start.",
    mapPickStart = "Set Start",
    mapPickEnd = "Set End",
    mapFitRoute = "Fit route",

    previewBandTab = "Alerts",
    previewWatchOsTab = "Watch App",
    watchSourceMap = "WristRoute Map",
    watchModeText = "Text",
    watchModeMap = "Map",
    watchCompanionHint = "Watch App mode",
    watchGmapsMapHint = "Google Maps sends turns • map uses OSM around GPS",
    watchRouteEmptyMapHint = "Create a route in GPX Route for route line",
    watchOsmLoading = "Loading OSM map...",
    watchPacketPreparedToast = "No Wear OS watch connected",

    appearanceTitle = "Appearance",
    themeLabel = "Theme",
    languageLabel = "Language",
    watchDisplayTitle = "Watch Notification",
    screenProfileLabel = "Watch screen size",
    screenProfileDesc = "Tune text fit for slim bands, square, or round displays",
    arrowStyleLabel = "Arrow Style",
    doubleVibrateTitle = "Double buzz near turn",
    doubleVibrateDesc = "Send two pulses at ≤100 m and on arrival",
    ecoModeTitle = "Eco Mode",
    ecoModeDesc = "Forward only on turn changes or 300/100/50 m",
    showEtaTitle = "Show ETA",
    showEtaDesc = "Time and distance below street name",
    updateIntervalLabel = "Distance update interval",
    secondsShort = "s",
    systemTitle = "System",
    sysNotifAccess = "Notification Access",
    sysBattery = "Battery Optimization",
    sysAppInfo = "App Info",
    aboutTitle = "About App",
    aboutDescription = "WristRoute brings Google Maps turn-by-turn navigation and GPX routes right to your smartwatch or smartband.",
    aboutDeveloperLabel = "Created by Agus Wahyu Dupayana (@putuwahyu29)",
    aboutVersionLabel = { v -> "Version v$v" },
    aboutGithubBtn = "Open GitHub Repository",
    updateCheckBtn = "Check for Updates on GitHub",
    updateChecking = "Checking for updates…",
    updateUpToDate = { v -> "You're on the latest version (v$v)." },
    updateAvailable = { v -> "Update available: v$v" },
    updateDownloadBtn = "Download APK from GitHub",
    updateNoRelease = "No release published on GitHub yet.",
    updateError = { err -> "Failed to check updates: $err" },
    footerText = "WristRoute v${com.awd.wristroute.BuildConfig.VERSION_NAME} · Agus Wahyu Dupayana"
)
