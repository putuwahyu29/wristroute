package com.awd.wristroute

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.awd.wristroute.gpx.CurrentLocationHelper
import com.awd.wristroute.gpx.GeoPoint
import com.awd.wristroute.gpx.GoogleMapsLinkParser
import com.awd.wristroute.gpx.GpxExporter
import com.awd.wristroute.gpx.GpxRoute
import com.awd.wristroute.gpx.ParsedMapInput
import com.awd.wristroute.gpx.RouteProfile
import com.awd.wristroute.gpx.RouteService
import com.awd.wristroute.model.AppSettings
import com.awd.wristroute.model.NavigationInstruction
import com.awd.wristroute.model.ThemeMode
import com.awd.wristroute.model.TurnDirection
import com.awd.wristroute.parser.MapsNotificationParser
import com.awd.wristroute.parser.TurnArrowRenderer
import com.awd.wristroute.service.MapsNotificationListener
import com.awd.wristroute.ui.components.MapPinTarget
import com.awd.wristroute.ui.components.WatchDevicePickerSheet
import com.awd.wristroute.ui.i18n.stringsFor
import com.awd.wristroute.ui.screens.GpxRouteScreen
import com.awd.wristroute.ui.screens.HomeScreen
import com.awd.wristroute.ui.screens.SettingsScreen
import com.awd.wristroute.ui.theme.NavBandTheme
import com.awd.wristroute.watch.OsmTileHelper
import com.awd.wristroute.watch.WatchAppMode
import com.awd.wristroute.watch.WatchNavPayload
import com.awd.wristroute.watch.WatchPreviewDevice
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

private enum class NavDestination(
    val route: String,
    val icon: ImageVector
) {
    HOME("home", Icons.Rounded.Navigation),
    GPX("gpx", Icons.Rounded.Route),
    SETTINGS("settings", Icons.Rounded.Settings)
}

private data class CompanionAppInfo(
    val label: String,
    val packageName: String
)

private val knownCompanionApps = listOf(
    CompanionAppInfo("Huawei Health", "com.huawei.health"),
    CompanionAppInfo("Mi Fitness", "com.xiaomi.wearable"),
    CompanionAppInfo("Zepp", "com.huami.watch.hmwatchmanager"),
    CompanionAppInfo("Zepp Life", "com.xiaomi.hm.health"),
    CompanionAppInfo("Galaxy Wearable", "com.samsung.android.app.watchmanager"),
    CompanionAppInfo("Garmin Connect", "com.garmin.android.apps.connectmobile")
)

class MainActivity : ComponentActivity() {

    private val sharedTextFlow = MutableStateFlow<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        captureSharedText(intent)
        val app = application as NavBandApp

        setContent {
            val settings by app.settingsRepository.settingsFlow.collectAsStateWithLifecycle(
                initialValue = AppSettings()
            )
            val isDark = when (settings.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            NavBandTheme(themeMode = settings.themeMode) {
                if (!settings.deviceOnboardingDone) {
                    val onboardingScope = rememberCoroutineScope()
                    val strings = stringsFor(settings.labelLanguage)
                    com.awd.wristroute.ui.components.DeviceOnboardingScreen(
                        settings = settings,
                        strings = strings,
                        onSelectBrand = { brand ->
                            onboardingScope.launch {
                                app.settingsRepository.update { it.withBrand(brand) }
                            }
                        },
                        onSelectFormFactor = { form ->
                            onboardingScope.launch {
                                app.settingsRepository.update { it.withFormFactor(form) }
                            }
                        },
                        onFinish = {
                            onboardingScope.launch {
                                app.settingsRepository.update { it.copy(deviceOnboardingDone = true) }
                            }
                        }
                    )
                } else {
                    WristRouteRoot(
                        app = app,
                        settings = settings,
                        isDarkTheme = isDark,
                        sharedTextFlow = sharedTextFlow,
                        onConsumeSharedText = { sharedTextFlow.value = null }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        captureSharedText(intent)
    }

    private fun captureSharedText(intent: Intent?) {
        if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            val shared = intent.getStringExtra(Intent.EXTRA_TEXT)?.trim()
            if (!shared.isNullOrEmpty()) {
                sharedTextFlow.value = shared
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WristRouteRoot(
    app: NavBandApp,
    settings: AppSettings,
    isDarkTheme: Boolean,
    sharedTextFlow: MutableStateFlow<String?>,
    onConsumeSharedText: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: NavDestination.HOME.route
    val currentDestination = NavDestination.entries.firstOrNull { it.route == currentRoute } ?: NavDestination.HOME
    val strings = stringsFor(settings.labelLanguage)

    val listenerConnected by app.stateStore.listenerConnected.collectAsStateWithLifecycle()
    val activeInstruction by app.stateStore.activeInstruction.collectAsStateWithLifecycle()
    val locationHealth by app.liveNavigation.locationHealth.collectAsStateWithLifecycle()
    LaunchedEffect(locationHealth, strings.isEnglish) {
        when (locationHealth) {
            com.awd.wristroute.nav.LocationHealth.PERMISSION_DENIED ->
                snackbarHostState.showSnackbar(
                    if (strings.isEnglish) {
                        "Location permission not granted — live guidance stopped. Allow location then rebuild route."
                    } else {
                        "Izin lokasi belum diberikan — panduan live berhenti. Izinkan lokasi lalu buat rute lagi."
                    }
                )
            com.awd.wristroute.nav.LocationHealth.LOCATION_OFF ->
                snackbarHostState.showSnackbar(
                    if (strings.isEnglish) {
                        "Phone location is off — turn on location for live guidance."
                    } else {
                        "Lokasi HP mati — nyalakan lokasi agar panduan live berjalan."
                    }
                )
            else -> Unit
        }
    }
    val forwardedCount by app.stateStore.forwardedCount.collectAsStateWithLifecycle()
    val lastSnapshotBytes by app.wearEngineBridge.lastMapSizeBytes.collectAsStateWithLifecycle()
    val incomingSharedText by sharedTextFlow.collectAsStateWithLifecycle()

    var notificationAccessGranted by remember { mutableStateOf(isNotificationListenerEnabled(context)) }
    var postNotificationGranted by remember { mutableStateOf(app.notificationPublisher.canPostNotifications()) }
    var batteryIgnored by remember { mutableStateOf(isIgnoringBatteryOptimizations(context)) }
    var installedCompanion by remember { mutableStateOf(detectInstalledCompanionApp(context)) }

    var selectedSampleDirection by remember { mutableStateOf(TurnDirection.LEFT) }
    var showWatchPicker by remember { mutableStateOf(false) }
    var availableUpdate by remember { mutableStateOf<com.awd.wristroute.update.ReleaseUpdateInfo?>(null) }

    LaunchedEffect(Unit) {
        val prefs = context.getSharedPreferences("wristroute_update_prefs", Context.MODE_PRIVATE)
        val lastCheck = prefs.getLong("last_auto_check_ms", 0L)
        val now = System.currentTimeMillis()
        if (now - lastCheck >= com.awd.wristroute.update.AppUpdateChecker.AUTO_CHECK_INTERVAL_MS) {
            prefs.edit().putLong("last_auto_check_ms", now).apply()
            val result = com.awd.wristroute.update.AppUpdateChecker.checkLatestRelease(BuildConfig.VERSION_NAME)
            if (result is com.awd.wristroute.update.UpdateCheckResult.UpdateAvailable) {
                availableUpdate = result.info
            }
        }
    }

    availableUpdate?.let { info ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { availableUpdate = null },
            title = {
                androidx.compose.material3.Text(
                    if (strings.isEnglish) "Update Available (v${info.latestVersion})"
                    else "Pembaruan Tersedia (v${info.latestVersion})"
                )
            },
            text = {
                androidx.compose.material3.Text(
                    buildString {
                        append(
                            if (strings.isEnglish) {
                                "A new version of WristRoute (v${info.latestVersion}) is available. You are on v${BuildConfig.VERSION_NAME}."
                            } else {
                                "Versi baru WristRoute (v${info.latestVersion}) tersedia. Saat ini Anda memakai v${BuildConfig.VERSION_NAME}."
                            }
                        )
                        if (info.releaseNotes.isNotBlank()) {
                            append("\n\n")
                            append(info.releaseNotes.take(400))
                        }
                    }
                )
            },
            confirmButton = {
                androidx.compose.material3.Button(
                    onClick = {
                        val target = info.apkDownloadUrl ?: info.releaseUrl
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(target)))
                        }
                        availableUpdate = null
                    }
                ) {
                    androidx.compose.material3.Text(
                        if (strings.isEnglish) "Download Latest APK" else "Unduh APK Terbaru"
                    )
                }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { availableUpdate = null }) {
                    androidx.compose.material3.Text(if (strings.isEnglish) "Later" else "Nanti")
                }
            }
        )
    }

    // Interactive OSM + GPX route builder state
    val routeService = remember { RouteService() }
    var gpxPinTarget by remember { mutableStateOf(MapPinTarget.START) }
    var gpxStartPoint by remember { mutableStateOf<GeoPoint?>(null) }
    var gpxEndPoint by remember { mutableStateOf<GeoPoint?>(null) }
    var gpxStartInput by remember { mutableStateOf("") }
    var gpxEndInput by remember { mutableStateOf("") }
    var gpxRouteName by remember { mutableStateOf("") }
    var gpxProfile by remember { mutableStateOf(RouteProfile.CYCLING) }
    var gpxLoading by remember { mutableStateOf(false) }
    var gpxLocating by remember { mutableStateOf(false) }
    var gpxError by remember { mutableStateOf<String?>(null) }
    var gpxRoute by remember { mutableStateOf<GpxRoute?>(null) }
    var pendingSaveRoute by remember { mutableStateOf<GpxRoute?>(null) }
    var watchMapBitmap by remember { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(incomingSharedText) {
        val text = incomingSharedText ?: return@LaunchedEffect
        val parsed = GoogleMapsLinkParser.parse(text)
        when (parsed) {
            is ParsedMapInput.DirectionsPair -> {
                gpxStartInput = text
                gpxStartPoint = parsed.origin
                gpxEndPoint = parsed.destination
            }
            is ParsedMapInput.Coordinates -> {
                if (gpxStartInput.isBlank()) {
                    gpxStartInput = text
                    gpxStartPoint = parsed.point
                } else {
                    gpxEndInput = text
                    gpxEndPoint = parsed.point
                }
            }
            else -> {
                if (gpxStartInput.isBlank()) {
                    gpxStartInput = text
                } else {
                    gpxEndInput = text
                }
            }
        }
        gpxError = null
        navController.navigate(NavDestination.GPX.route) {
            popUpTo(NavDestination.HOME.route) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
        onConsumeSharedText()
        snackbarHostState.showSnackbar(strings.gpxLinkLoadedToast)
    }

    val refreshEnvironment = {
        notificationAccessGranted = isNotificationListenerEnabled(context)
        postNotificationGranted = app.notificationPublisher.canPostNotifications()
        batteryIgnored = isIgnoringBatteryOptimizations(context)
        installedCompanion = detectInstalledCompanionApp(context)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshEnvironment()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        postNotificationGranted = granted
        scope.launch {
            snackbarHostState.showSnackbar(
                if (granted) strings.notifEnabledToast else strings.notifNeededToast
            )
        }
    }

    val saveGpxLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/gpx+xml")
    ) { uri ->
        val routeToSave = pendingSaveRoute
        pendingSaveRoute = null
        if (uri != null && routeToSave != null) {
            val saved = runCatching {
                val xml = GpxExporter.toGpxXml(routeToSave)
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(xml.toByteArray(Charsets.UTF_8))
                } ?: error("Output stream unavailable")
            }.isSuccess
            scope.launch {
                snackbarHostState.showSnackbar(
                    if (saved) strings.gpxSavedToast else strings.gpxSaveFailedToast
                )
            }
        }
    }

    val fetchCurrentStartLocation: () -> Unit = {
        scope.launch {
            gpxLocating = true
            gpxError = null
            val result = CurrentLocationHelper.getCurrentPoint(context)
            gpxLocating = false
            if (result.isSuccess) {
                val pt = result.getOrThrow()
                gpxStartPoint = pt
                gpxStartInput = String.format(Locale.US, "%.6f, %.6f", pt.latitude, pt.longitude)
                gpxRoute = null
                gpxPinTarget = MapPinTarget.END
                snackbarHostState.showSnackbar(strings.gpxLocationSetToast)
            } else {
                val msg = result.exceptionOrNull()?.message
                gpxError = msg
                if (!msg.isNullOrBlank()) {
                    snackbarHostState.showSnackbar(msg)
                }
            }
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            fetchCurrentStartLocation()
        } else {
            scope.launch { snackbarHostState.showSnackbar(strings.gpxLocationDeniedToast) }
        }
    }

    val requestMyLocation: () -> Unit = {
        val hasFine = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (hasFine || hasCoarse) {
            fetchCurrentStartLocation()
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    val requestPostNotifications: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            openAppNotificationSettings(context)
        }
    }

    val isWatchAppActive = settings.canUseWatchApp &&
        settings.watchPreviewDevice == WatchPreviewDevice.WATCH_GT_APP

    LaunchedEffect(
        isWatchAppActive,
        settings.watchAppMode,
        settings.watchNavSource,
        gpxRoute?.createdAtMillis,
        gpxStartPoint?.latitude,
        gpxStartPoint?.longitude
    ) {
        if (isWatchAppActive && settings.watchAppMode == WatchAppMode.MAP) {
            val effectiveRoute = if (settings.watchNavSource == com.awd.wristroute.watch.WatchNavSource.WRISTROUTE_MAP) {
                gpxRoute
            } else {
                null
            }
            val png = OsmTileHelper.renderRealOsmSnapshot(
                context = context,
                route = effectiveRoute,
                focusPoint = gpxStartPoint
            )
            val decoded = withContext(Dispatchers.Default) {
                BitmapFactory.decodeByteArray(png, 0, png.size)
            }
            if (decoded != null) {
                watchMapBitmap = decoded
            }
        }
    }

    val sampleInstruction = remember(selectedSampleDirection) {
        sampleInstructionFor(selectedSampleDirection)
    }
    val previewInstruction = activeInstruction ?: sampleInstruction
    val isLiveNavigation = activeInstruction != null

    var testCountdownSeconds by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    var simulationJob by remember { mutableStateOf<Job?>(null) }
    val isSimulating = simulationJob?.isActive == true

    val dispatchTestInstruction: (NavigationInstruction, Boolean) -> Unit = { target, showToast ->
        val doubleBuzz = settings.doubleVibrateNearTurn &&
            (target.direction == TurnDirection.ARRIVE ||
                (target.distanceMeters != null && target.distanceMeters <= 100))
        if (isWatchAppActive) {
            scope.launch {
                val hasMap = settings.watchAppMode == WatchAppMode.MAP
                if (hasMap) {
                    val effectiveRoute = if (settings.watchNavSource == com.awd.wristroute.watch.WatchNavSource.WRISTROUTE_MAP) {
                        gpxRoute
                    } else {
                        null
                    }
                    val png = OsmTileHelper.renderRealOsmSnapshot(
                        context = context,
                        route = effectiveRoute,
                        focusPoint = gpxStartPoint
                    )
                    withContext(Dispatchers.Default) {
                        BitmapFactory.decodeByteArray(png, 0, png.size)
                    }?.let { watchMapBitmap = it }
                    app.wearEngineBridge.sendMapSnapshot(png)
                }
                val payload = WatchNavPayload(
                    source = settings.watchNavSource,
                    mode = settings.watchAppMode,
                    direction = target.direction,
                    distanceText = target.distanceText.orEmpty(),
                    streetName = target.streetName.orEmpty(),
                    etaText = target.etaText.orEmpty(),
                    speedKmh = 42,
                    shouldVibrate = true,
                    doubleVibrate = doubleBuzz,
                    hasMapImage = hasMap
                )
                val sentLive = app.wearEngineBridge.sendState(payload)
                if (showToast) {
                    snackbarHostState.showSnackbar(
                        if (sentLive) strings.testSentToast(target.distanceText ?: target.direction.name)
                        else strings.watchAppNotConnectedToast(settings.watchBrand)
                    )
                }
            }
        } else {
            if (!app.notificationPublisher.canPostNotifications()) {
                if (showToast) requestPostNotifications()
            } else {
                val stamped = target.copy(timestampMillis = System.currentTimeMillis())
                val formatted = TurnArrowRenderer.format(stamped, settings)
                val posted = app.notificationPublisher.publish(formatted, settings, doubleBuzz = doubleBuzz)
                if (posted) app.stateStore.incrementForwarded()
                if (showToast) {
                    scope.launch {
                        snackbarHostState.showSnackbar(
                            if (posted) strings.testSentToast(formatted.title) else strings.testFailedToast
                        )
                    }
                }
            }
        }
    }

    val sendTestAction: () -> Unit = {
        dispatchTestInstruction(previewInstruction, true)
    }

    val sendDelayedTest: () -> Unit = {
        if (testCountdownSeconds == 0) {
            if (!isWatchAppActive &&
                !app.notificationPublisher.canPostNotifications()
            ) {
                requestPostNotifications()
            } else {
                scope.launch {
                    snackbarHostState.showSnackbar(strings.testDelayedHintToast)
                }
                scope.launch {
                    for (sec in 5 downTo 1) {
                        testCountdownSeconds = sec
                        delay(1000L)
                    }
                    testCountdownSeconds = 0
                    dispatchTestInstruction(previewInstruction, true)
                }
            }
        }
    }

    val toggleSimulation: () -> Unit = {
        if (simulationJob?.isActive == true) {
            simulationJob?.cancel()
            simulationJob = null
            app.stateStore.setActiveInstruction(null)
        } else {
            simulationJob = scope.launch {
                val steps = listOf(
                    NavigationInstruction(TurnDirection.STRAIGHT, "300 m", 300, "Jl. Jend. Sudirman", "8 mnt · 2,4 km"),
                    NavigationInstruction(TurnDirection.LEFT, "200 m", 200, "Jl. M.H. Thamrin", "6 mnt · 1,8 km"),
                    NavigationInstruction(TurnDirection.LEFT, "80 m", 80, "Jl. M.H. Thamrin", "5 mnt · 1,6 km"),
                    NavigationInstruction(TurnDirection.ARRIVE, "20 m", 20, "Monumen Nasional", "0 mnt · tiba")
                )
                try {
                    steps.forEachIndexed { idx, step ->
                        selectedSampleDirection = step.direction
                        app.stateStore.setActiveInstruction(step)
                        dispatchTestInstruction(step, false)
                        if (idx < steps.lastIndex) {
                            delay(3500L)
                        }
                    }
                    delay(1500L)
                    app.stateStore.setActiveInstruction(null)
                    snackbarHostState.showSnackbar(strings.simulationDoneToast)
                } finally {
                    simulationJob = null
                }
            }
        }
    }

    val handleMapTap: (GeoPoint) -> Unit = { pt ->
        val coordText = String.format(Locale.US, "%.6f, %.6f", pt.latitude, pt.longitude)
        gpxError = null
        if (gpxPinTarget == MapPinTarget.START) {
            gpxStartPoint = pt
            gpxStartInput = coordText
            // Auto-advance picker so next tap drops the Destination pin naturally
            gpxPinTarget = MapPinTarget.END
        } else {
            gpxEndPoint = pt
            gpxEndInput = coordText
        }
    }

    val generateGpxRoute: () -> Unit = {
        scope.launch {
            gpxLoading = true
            gpxError = null
            gpxRoute = null

            val resolvedStart = routeService.resolveInput(gpxStartInput)
            if (resolvedStart.isFailure) {
                gpxError = resolvedStart.exceptionOrNull()?.message
                gpxLoading = false
                return@launch
            }

            val (startPt, pairEnd) = resolvedStart.getOrThrow()
            gpxStartPoint = startPt

            val endPt = if (pairEnd != null) {
                pairEnd
            } else {
                if (gpxEndInput.isBlank()) {
                    gpxError = strings.gpxNeedEndError
                    gpxLoading = false
                    return@launch
                }
                val resolvedEnd = routeService.resolveInput(gpxEndInput)
                if (resolvedEnd.isFailure) {
                    gpxError = resolvedEnd.exceptionOrNull()?.message
                    gpxLoading = false
                    return@launch
                }
                resolvedEnd.getOrThrow().first
            }
            gpxEndPoint = endPt

            val routeResult = routeService.buildRoute(
                start = startPt,
                end = endPt,
                profile = gpxProfile,
                customName = gpxRouteName
            )
            if (routeResult.isSuccess) {
                val built = routeResult.getOrThrow()
                gpxRoute = built
                // Pre-render real OSM PNG snapshot for Wear OS / HarmonyOS MAP mode
                val png = OsmTileHelper.renderRealOsmSnapshot(
                    context = context,
                    route = built
                )
                withContext(Dispatchers.Default) {
                    BitmapFactory.decodeByteArray(png, 0, png.size)
                }?.let { watchMapBitmap = it }
                app.wearEngineBridge.sendMapSnapshot(png)
                // Start live guidance on the rescued maneuvers: sends offline_route,
                // snap-to-route, ETA, off-route reroute, and telemetry to the watch.
                app.liveNavigation.start(built, settings.watchAppMode)
            } else {
                gpxError = routeResult.exceptionOrNull()?.message
            }
            gpxLoading = false
        }
    }

    val shareGpxRoute: (GpxRoute) -> Unit = { route ->
        val result = runCatching {
            val gpxDir = File(context.cacheDir, "gpx").apply { mkdirs() }
            val file = File(gpxDir, GpxExporter.suggestedFileName(route.name))
            file.writeText(GpxExporter.toGpxXml(route), Charsets.UTF_8)
            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/gpx+xml"
                putExtra(Intent.EXTRA_STREAM, contentUri)
                putExtra(Intent.EXTRA_SUBJECT, route.name)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(shareIntent, strings.gpxShareBtn))
        }
        if (result.isFailure) {
            scope.launch { snackbarHostState.showSnackbar(strings.gpxShareFailedToast) }
        }
    }

    val topTitle = when (currentDestination) {
        NavDestination.HOME -> strings.titleHome
        NavDestination.GPX -> strings.titleGpx
        NavDestination.SETTINGS -> strings.titleSettings
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = topTitle,
                        fontWeight = FontWeight.Bold
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        },
        bottomBar = {
            NavigationBar {
                NavDestination.entries.forEach { dest ->
                    val label = when (dest) {
                        NavDestination.HOME -> strings.tabHome
                        NavDestination.GPX -> strings.tabGpx
                        NavDestination.SETTINGS -> strings.tabSettings
                    }
                    NavigationBarItem(
                        selected = currentDestination == dest,
                        onClick = {
                            navController.navigate(dest.route) {
                                popUpTo(NavDestination.HOME.route) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(dest.icon, contentDescription = label) },
                        label = { Text(label, maxLines = 1) }
                    )
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = NavDestination.HOME.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(NavDestination.HOME.route) {
                val brandPkg = settings.watchBrand.companionPackage
                val isUniversal = settings.watchBrand == com.awd.wristroute.model.WatchBrand.OTHER
                val preferredCompanionLabel = if (isUniversal) {
                    installedCompanion?.label ?: strings.brandCompanionLabel(settings.watchBrand)
                } else {
                    strings.brandCompanionLabel(settings.watchBrand)
                }

                HomeScreen(
                    settings = settings,
                    strings = strings,
                    previewInstruction = previewInstruction,
                    isLiveNavigation = isLiveNavigation,
                    listenerConnected = listenerConnected,
                    forwardedCount = forwardedCount,
                    activeRoute = gpxRoute,
                    mapSnapshotBitmap = watchMapBitmap,
                    lastSnapshotBytes = lastSnapshotBytes,
                    testCountdownSeconds = testCountdownSeconds,
                    isSimulating = isSimulating,
                    notificationAccessGranted = notificationAccessGranted,
                    postNotificationGranted = postNotificationGranted,
                    batteryOptimizationIgnored = batteryIgnored,
                    companionAppLabel = preferredCompanionLabel,
                    onToggleForwarding = { enabled ->
                        scope.launch {
                            app.settingsRepository.update { it.copy(forwardingEnabled = enabled) }
                        }
                    },
                    onOpenWatchPicker = { showWatchPicker = true },
                    onSelectPreviewDevice = { device ->
                        scope.launch {
                            app.settingsRepository.update {
                                if (it.canUseWatchApp) {
                                    it.copy(watchPreviewDevice = device)
                                } else {
                                    it.copy(watchPreviewDevice = WatchPreviewDevice.BAND_NOTIF)
                                }
                            }
                        }
                    },
                    onSelectWatchSource = { source ->
                        scope.launch {
                            app.settingsRepository.update { it.copy(watchNavSource = source) }
                        }
                    },
                    onSelectWatchMode = { mode ->
                        scope.launch {
                            app.settingsRepository.update { it.copy(watchAppMode = mode) }
                        }
                    },
                    onSelectPreviewDirection = { dir ->
                        app.stateStore.setActiveInstruction(null)
                        selectedSampleDirection = dir
                    },
                    onSendTestNotification = sendTestAction,
                    onSendDelayedTest = sendDelayedTest,
                    onToggleSimulation = toggleSimulation,
                    onClearNotification = {
                        app.notificationPublisher.clearActive()
                        app.stateStore.setActiveInstruction(null)
                        scope.launch { snackbarHostState.showSnackbar(strings.clearNotifToast) }
                    },
                    onOpenNotificationAccess = { openNotificationListenerSettings(context) },
                    onRequestPostNotifications = requestPostNotifications,
                    onOpenBatterySettings = { openBatterySettings(context) },
                    onOpenAppInfo = { openAppInfo(context) },
                    onOpenGoogleMaps = {
                        if (!launchApp(context, MapsNotificationParser.GOOGLE_MAPS_PACKAGE)) {
                            scope.launch { snackbarHostState.showSnackbar(strings.mapsNotFoundToast) }
                        }
                    },
                    onOpenMapsNotificationSettings = { openMapsNotificationSettings(context) },
                    onOpenCompanionApp = {
                        val targetPkg = if (isUniversal) {
                            installedCompanion?.packageName
                        } else {
                            brandPkg
                        }
                        if (targetPkg == null || !launchApp(context, targetPkg)) {
                            scope.launch {
                                snackbarHostState.showSnackbar(
                                    strings.companionNotInstalledToast(settings.watchBrand)
                                )
                            }
                        }
                    }
                )
            }

            composable(NavDestination.GPX.route) {
                val activeLiveRoute by app.liveNavigation.activeRoute.collectAsStateWithLifecycle()
                GpxRouteScreen(
                    strings = strings,
                    isDarkTheme = isDarkTheme,
                    pinTarget = gpxPinTarget,
                    startPoint = gpxStartPoint,
                    endPoint = gpxEndPoint,
                    startInput = gpxStartInput,
                    endInput = gpxEndInput,
                    routeNameInput = gpxRouteName,
                    selectedProfile = gpxProfile,
                    isLoading = gpxLoading,
                    isLocating = gpxLocating,
                    errorMessage = gpxError,
                    generatedRoute = gpxRoute,
                    routeService = routeService,
                    onPinTargetChange = { gpxPinTarget = it },
                    onMapTap = handleMapTap,
                    onRequestMyLocation = requestMyLocation,
                    onStartInputChange = {
                        gpxStartInput = it
                        (GoogleMapsLinkParser.parse(it) as? ParsedMapInput.Coordinates)?.let { c ->
                            gpxStartPoint = c.point
                        }
                    },
                    onEndInputChange = {
                        gpxEndInput = it
                        (GoogleMapsLinkParser.parse(it) as? ParsedMapInput.Coordinates)?.let { c ->
                            gpxEndPoint = c.point
                        }
                    },
                    onRouteNameChange = { gpxRouteName = it },
                    onSelectProfile = { gpxProfile = it },
                    onFillExample = {
                        gpxStartPoint = GeoPoint(-6.175392, 106.827153, "Monas")
                        gpxEndPoint = GeoPoint(-6.194449, 106.822920, "Bundaran HI")
                        gpxStartInput = "Monas Jakarta"
                        gpxEndInput = "Bundaran HI Jakarta"
                        gpxRouteName = "Monas ke Bundaran HI"
                        gpxError = null
                    },
                    onGenerateRoute = generateGpxRoute,
                    onShareGpx = shareGpxRoute,
                    onSaveGpx = { route ->
                        pendingSaveRoute = route
                        saveGpxLauncher.launch(GpxExporter.suggestedFileName(route.name))
                    },
                    isLiveNavigating = activeLiveRoute != null,
                    onStopNavigation = {
                        app.liveNavigation.stop()
                    }
                )
            }

            composable(NavDestination.SETTINGS.route) {
                SettingsScreen(
                    settings = settings,
                    strings = strings,
                    onOpenWatchPicker = { showWatchPicker = true },
                    onUpdateSettings = { transform ->
                        scope.launch { app.settingsRepository.update(transform) }
                    },
                    onSendTestNotification = sendTestAction,
                    onOpenNotificationAccess = { openNotificationListenerSettings(context) },
                    onOpenBatterySettings = { openBatterySettings(context) },
                    onOpenAppInfo = { openAppInfo(context) }
                )
            }
        }
    }

    if (showWatchPicker) {
        WatchDevicePickerSheet(
            settings = settings,
            strings = strings,
            onSelectBrand = { brand ->
                scope.launch { app.settingsRepository.update { it.withBrand(brand) } }
            },
            onSelectFormFactor = { form ->
                scope.launch { app.settingsRepository.update { it.withFormFactor(form) } }
            },
            onDismiss = { showWatchPicker = false }
        )
    }
}

private fun detectInstalledCompanionApp(context: Context): CompanionAppInfo? {
    return knownCompanionApps.firstOrNull { app ->
        context.packageManager.getLaunchIntentForPackage(app.packageName) != null
    }
}

private fun sampleInstructionFor(direction: TurnDirection): NavigationInstruction {
    return when (direction) {
        TurnDirection.LEFT -> NavigationInstruction(
            direction = TurnDirection.LEFT,
            distanceText = "200 m",
            distanceMeters = 200,
            streetName = "Jl. Jend. Sudirman",
            etaText = "12 mnt · 4,8 km"
        )
        TurnDirection.RIGHT -> NavigationInstruction(
            direction = TurnDirection.RIGHT,
            distanceText = "150 m",
            distanceMeters = 150,
            streetName = "Jl. M.H. Thamrin",
            etaText = "10 mnt · 3,9 km"
        )
        TurnDirection.STRAIGHT -> NavigationInstruction(
            direction = TurnDirection.STRAIGHT,
            distanceText = "500 m",
            distanceMeters = 500,
            streetName = "Jl. Gatot Subroto",
            etaText = "8 mnt · 3,1 km"
        )
        TurnDirection.ROUNDABOUT -> NavigationInstruction(
            direction = TurnDirection.ROUNDABOUT,
            distanceText = "100 m",
            distanceMeters = 100,
            streetName = "Jl. Asia Afrika",
            roundaboutExit = 2,
            etaText = "5 mnt · 1,8 km"
        )
        TurnDirection.U_TURN_LEFT, TurnDirection.U_TURN_RIGHT -> NavigationInstruction(
            direction = direction,
            distanceText = "50 m",
            distanceMeters = 50,
            streetName = "Jl. Braga",
            etaText = "4 mnt · 1,2 km"
        )
        TurnDirection.ARRIVE -> NavigationInstruction(
            direction = TurnDirection.ARRIVE,
            distanceText = "20 m",
            distanceMeters = 20,
            streetName = "Monumen Nasional",
            etaText = "0 mnt · tiba"
        )
        else -> NavigationInstruction(
            direction = direction,
            distanceText = "300 m",
            distanceMeters = 300,
            streetName = "Jl. Diponegoro",
            etaText = "6 mnt · 2,1 km"
        )
    }
}

private fun isNotificationListenerEnabled(context: Context): Boolean {
    val enabledPackages = NotificationManagerCompat.getEnabledListenerPackages(context)
    if (context.packageName in enabledPackages) return true

    val component = ComponentName(context, MapsNotificationListener::class.java).flattenToString()
    val flat = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
    return flat?.split(':')?.any { it.equals(component, ignoreCase = true) } == true
}

private fun isIgnoringBatteryOptimizations(context: Context): Boolean {
    val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
    return pm.isIgnoringBatteryOptimizations(context.packageName)
}

private fun openNotificationListenerSettings(context: Context) {
    runCatching {
        context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
    }
}

private fun openBatterySettings(context: Context) {
    val direct = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
        data = Uri.parse("package:${context.packageName}")
    }
    if (runCatching { context.startActivity(direct) }.isFailure) {
        runCatching {
            context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
        }
    }
}

private fun openMapsNotificationSettings(context: Context) {
    val mapsNotif = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
        putExtra(Settings.EXTRA_APP_PACKAGE, MapsNotificationParser.GOOGLE_MAPS_PACKAGE)
    }
    if (runCatching { context.startActivity(mapsNotif) }.isFailure) {
        runCatching {
            context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:${MapsNotificationParser.GOOGLE_MAPS_PACKAGE}")
            })
        }
    }
}

private fun openAppInfo(context: Context) {
    runCatching {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
        }
        context.startActivity(intent)
    }
}

private fun openAppNotificationSettings(context: Context) {
    runCatching {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        }
        context.startActivity(intent)
    }
}

private fun launchApp(context: Context, packageName: String): Boolean {
    val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
    return runCatching {
        context.startActivity(launchIntent)
        true
    }.getOrDefault(false)
}
