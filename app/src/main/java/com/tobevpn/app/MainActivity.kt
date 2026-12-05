package com.tobevpn.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.rememberNavController
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.tobevpn.app.data.local.PrefsDataStore
import com.tobevpn.app.data.remote.BootstrapManager
import com.tobevpn.app.notifications.AnnouncementPushes
import com.tobevpn.app.notifications.NotificationsRepository
import com.tobevpn.app.notifications.PushRegistrar
import kotlinx.coroutines.launch
import com.tobevpn.app.domain.model.DEFAULT_FONT_SCALE
import com.tobevpn.app.domain.model.DEFAULT_INTERFACE_SCALE
import com.tobevpn.app.presentation.navigation.AppNavHost
import com.tobevpn.app.presentation.navigation.MainRoute
import com.tobevpn.app.presentation.onboarding.OnboardingScreen
import com.tobevpn.app.presentation.splash.SplashScreen
import com.tobevpn.app.domain.model.ThemeMode
import com.tobevpn.app.presentation.theme.ToBeVPNTheme
import com.tobevpn.app.update.MandatoryUpdateGate
import com.tobevpn.app.update.UpdateBannerCheck
import com.tobevpn.app.update.UpdateBannerHost
import com.tobevpn.app.util.DeepLinkBus
import com.tobevpn.app.util.DeepLinkDestination
import com.tobevpn.app.util.SafeDiagnostics
import com.tobevpn.app.vpn.VpnToggleController
import com.tobevpn.app.billing.LocalExternalPurchasesAllowed
import com.tobevpn.app.billing.LocalPlayBillingCountry
import com.tobevpn.app.billing.PlayBillingCountry
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    @Inject
    lateinit var prefsDataStore: PrefsDataStore

    @Inject
    lateinit var deepLinkBus: DeepLinkBus

    @Inject
    lateinit var vpnToggleController: VpnToggleController

    @Inject
    lateinit var playBillingCountry: PlayBillingCountry

    @Inject
    lateinit var bootstrapManager: BootstrapManager

    @Inject
    lateinit var pushRegistrar: PushRegistrar

    @Inject
    lateinit var notificationsRepository: NotificationsRepository

    private val quickSettingsConnectRequests = MutableStateFlow(0)
    private val onboardingPreviewRequests = MutableStateFlow(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        // Phones: portrait only. Tablets and unfolded foldables (600 dp and
        // wider on the short side) keep turning with the device.
        if (resources.configuration.smallestScreenWidthDp < 600) {
            requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
        val systemSplash = installSplashScreen()
        super.onCreate(savedInstanceState)
        SafeDiagnostics.trace(
            TAG,
            "Main activity created: restored=${savedInstanceState != null}",
        )
        // Immediately dismiss the system splash
        systemSplash.setKeepOnScreenCondition { false }
        enableEdgeToEdge()
        dispatchDeepLink(intent)
        dispatchQuickSettingsIntent(intent)
        dispatchQuickSettingsPreferencesIntent(intent)
        dispatchOnboardingPreviewIntent(intent)
        dispatchNewYearTimeTravel(intent)
        // A recreated activity has already opened its push's announcement.
        if (savedInstanceState == null) dispatchNotificationIntent(intent)

        // The bot session, the push registration and the bell's feed belong
        // to the open window, not to the process: FCM may start the process
        // just to show a push, and a mass send must not make every phone call
        // the bot.
        lifecycleScope.launch {
            runCatching { bootstrapManager.ensureBootstrapped() }
            pushRegistrar.registerIfNeeded()
            // Each time the window is shown; the repository loads the feed
            // the first time and then at most once a day.
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                notificationsRepository.onAppOpened()
            }
        }

        playBillingCountry.refresh()

        setContent {
            val externalPurchasesAllowed by playBillingCountry.externalPurchasesAllowed
                .collectAsStateWithLifecycle()
            val playCountry by playBillingCountry.country.collectAsStateWithLifecycle()
            val quickSettingsConnectRequest by quickSettingsConnectRequests.collectAsStateWithLifecycle()
            val onboardingPreview by onboardingPreviewRequests.collectAsStateWithLifecycle()
            val updateRequired by prefsDataStore.observeUpdateRequired()
                .collectAsStateWithLifecycle(initialValue = false)
            val notificationPermissionPrompted by prefsDataStore.notificationPermissionPrompted
                .collectAsStateWithLifecycle(initialValue = true)
            val themeModeFlow = remember(prefsDataStore) {
                prefsDataStore.themeMode.map { ThemeMode.fromName(it) }
            }
            val themeMode by themeModeFlow
                .collectAsStateWithLifecycle(initialValue = ThemeMode.SYSTEM)
            val interfaceScale by prefsDataStore.interfaceScale
                .collectAsStateWithLifecycle(initialValue = DEFAULT_INTERFACE_SCALE)
            val fontScale by prefsDataStore.fontScale
                .collectAsStateWithLifecycle(initialValue = DEFAULT_FONT_SCALE)
            val boldText by prefsDataStore.boldText
                .collectAsStateWithLifecycle(initialValue = false)
            val outlinedText by prefsDataStore.outlinedText
                .collectAsStateWithLifecycle(initialValue = false)
            val notificationPermissionLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission(),
            ) {}
            var showStartupSplash by rememberSaveable {
                mutableStateOf(savedInstanceState == null)
            }
            // The New Year mood just turned on: the splash again, in its globe.
            val newYearReplay by com.tobevpn.app.newyear.NewYear.replaySplash.collectAsStateWithLifecycle()
            var newYearReplaySeen by rememberSaveable { mutableStateOf(newYearReplay) }
            LaunchedEffect(newYearReplay) {
                if (newYearReplay != newYearReplaySeen) {
                    newYearReplaySeen = newYearReplay
                    showStartupSplash = true
                }
            }

            LaunchedEffect(notificationPermissionPrompted) {
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                    notificationPermissionPrompted
                ) {
                    return@LaunchedEffect
                }
                prefsDataStore.setNotificationPermissionPrompted()
                if (ContextCompat.checkSelfPermission(
                        this@MainActivity,
                        Manifest.permission.POST_NOTIFICATIONS,
                    ) != PackageManager.PERMISSION_GRANTED
                ) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }

            LaunchedEffect(updateRequired) {
                if (updateRequired) {
                    // A minimum-version block applies to an already-running
                    // tunnel too, not only to the next press of Connect.
                    vpnToggleController.stopVpn()
                }
            }

            // The theme wraps EVERYTHING mounted at the Activity level —
            // including the update banner and the startup splash. They used
            // to sit outside ToBeVPNTheme, so their isSystemInDarkTheme()
            // calls ignored the in-app theme override and followed the
            // system setting instead.
            ToBeVPNTheme(
                themeMode = themeMode,
                interfaceScale = interfaceScale,
                fontScale = fontScale,
                boldText = boldText,
                outlinedText = outlinedText,
            ) {
                CompositionLocalProvider(
                    LocalExternalPurchasesAllowed provides externalPurchasesAllowed,
                    LocalPlayBillingCountry provides playCountry,
                ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    // Surface establishes the app's background color and
                    // LocalContentColor for screens that don't use Scaffold
                    // (e.g. Onboarding) — without it, headline Text renders
                    // black even in dark theme.
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background,
                    ) {
                        val onboardingSeen by remember {
                            prefsDataStore.onboardingSeen.map { it as Boolean? }
                        }.collectAsStateWithLifecycle(initialValue = null)

                        val navController = rememberNavController()
                        val navPreviewAlpha by animateFloatAsState(
                            targetValue = if (BuildConfig.DEBUG && onboardingPreview) 0f else 1f,
                            animationSpec = tween(700),
                            label = "onboardingPreviewNavAlpha",
                        )
                        Box(modifier = Modifier.fillMaxSize()) {
                            onboardingSeen?.let { seen ->
                                AppNavHost(
                                    navController = navController,
                                    startFromOnboarding = !seen,
                                    deepLinkBus = deepLinkBus,
                                    quickSettingsConnectRequest = quickSettingsConnectRequest,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer { alpha = navPreviewAlpha },
                                )
                            }
                            // New Year: an achievement earned away from its own screen.
                            com.tobevpn.app.newyear.AchievementToastHost(
                                modifier = Modifier.align(Alignment.TopCenter),
                            )
                            if (BuildConfig.DEBUG) {
                                AnimatedVisibility(
                                    visible = onboardingPreview,
                                    modifier = Modifier.fillMaxSize(),
                                    enter = EnterTransition.None,
                                    exit = fadeOut(animationSpec = tween(700)),
                                ) {
                                    Surface(
                                        modifier = Modifier.fillMaxSize(),
                                        color = MaterialTheme.colorScheme.background,
                                    ) {
                                        OnboardingScreen(
                                            preview = true,
                                            onComplete = {
                                                navController.navigate(MainRoute) { launchSingleTop = true }
                                                onboardingPreviewRequests.value = false
                                                intent?.removeExtra(EXTRA_PREVIEW_ONBOARDING)
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // In-app updater banner. Mounted at the Activity level so it
                    // overlays every NavHost route — Home, Servers, Settings,
                    // Stats, etc. The state is owned by an Activity-scoped
                    // UpdateViewModel, so the Settings "Check for updates" button
                    // and this overlay stay in sync. The banner persists until
                    // the user dismisses it via the in-card "Later" button.
                    if (BuildConfig.IN_APP_UPDATES_ENABLED) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .windowInsetsPadding(WindowInsets.statusBars)
                                .padding(top = 8.dp),
                            contentAlignment = Alignment.TopCenter,
                        ) {
                            UpdateBannerCheck()
                            // Hide the top banner when the block-update dialog is up —
                            // the dialog already shows download progress in-place.
                            if (!updateRequired) {
                                UpdateBannerHost()
                            }
                        }
                    }

                    if (showStartupSplash) {
                        SplashScreen(onFinished = { showStartupSplash = false })
                    }
                    androidx.compose.runtime.LaunchedEffect(showStartupSplash) {
                        if (!showStartupSplash) com.tobevpn.app.presentation.StartupSplashState.finished()
                    }

                    if (!showStartupSplash) {
                        MandatoryUpdateGate(
                            updateRequired = updateRequired,
                            onQuit = { finishAffinity() },
                        )
                    }
                }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        SafeDiagnostics.trace(TAG, "Application UI entered foreground")
    }

    override fun onStop() {
        SafeDiagnostics.trace(TAG, "Application UI entered background")
        super.onStop()
    }

    override fun onDestroy() {
        SafeDiagnostics.trace(
            TAG,
            "Main activity destroyed: changing_configuration=$isChangingConfigurations",
        )
        super.onDestroy()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // setIntent so any subsequent getIntent() returns the new one — keeps
        // the framework's notion of "current intent" in sync with what we just
        // received, in case other code reads it later.
        setIntent(intent)
        dispatchDeepLink(intent)
        dispatchQuickSettingsIntent(intent)
        dispatchQuickSettingsPreferencesIntent(intent)
        dispatchOnboardingPreviewIntent(intent)
        dispatchNewYearTimeTravel(intent)
        dispatchNotificationIntent(intent)
    }

    /** A tapped announcement push (FCM's own or ours) carries its ID. */
    private fun dispatchNotificationIntent(intent: Intent?) {
        val id = AnnouncementPushes.notificationIdFrom(intent) ?: return
        val action = intent?.getStringExtra(AnnouncementPushes.EXTRA_ACTION)
        intent?.removeExtra(AnnouncementPushes.EXTRA_NOTIFICATION_ID)
        intent?.removeExtra(AnnouncementPushes.EXTRA_ACTION)
        // «Ваши итоги 2026 готовы»: straight to the summary; any other (or
        // unknown) action opens the announcement as before.
        if (action == AnnouncementPushes.ACTION_YEAR_SUMMARY) deepLinkBus.openYearSummary()
        else deepLinkBus.openNotification(id)
    }

    private fun dispatchDeepLink(intent: Intent?) {
        val uri = intent?.data ?: return
        if (intent.action != Intent.ACTION_VIEW) return
        if (!deepLinkBus.supports(uri)) return
        deepLinkBus.post(uri)
    }

    private fun dispatchQuickSettingsIntent(intent: Intent?) {
        val fromTile = intent?.action == ACTION_CONNECT_FROM_QS_TILE ||
            intent?.getBooleanExtra(EXTRA_CONNECT_FROM_QS_TILE, false) == true
        if (!fromTile) return
        quickSettingsConnectRequests.value += 1
    }

    private fun dispatchQuickSettingsPreferencesIntent(intent: Intent?) {
        if (intent?.action != ACTION_QS_TILE_PREFERENCES) return
        deepLinkBus.navigateTo(DeepLinkDestination.SERVERS)
    }

    /**
     * Debug and fastDebug builds: a time travel for the New Year, e.g.
     * `adb shell am start -n <app>/com.tobevpn.app.MainActivity --es newyear_time "2026-12-31 23:59:30" --ez newyear_gift true`
     * (the phone's local time; "off" goes back to now).
     */
    private fun dispatchNewYearTimeTravel(intent: Intent?) {
        if (!BuildConfig.DEBUG && BuildConfig.BUILD_TYPE != "fastDebug") return
        val raw = intent?.getStringExtra("newyear_time") ?: return
        intent.removeExtra("newyear_time")
        val at = if (raw == "off") null else runCatching {
            java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.US).parse(raw)?.time
        }.getOrNull() ?: return
        // `--ez newyear_gift true`: the first gift; `--ei newyear_gift_n 0..5`: any of the six.
        val gift = when {
            intent.hasExtra("newyear_gift_n") -> intent.getIntExtra("newyear_gift_n", 0).coerceIn(0, 5)
            intent.getBooleanExtra("newyear_gift", false) -> 0
            else -> -1
        }
        com.tobevpn.app.newyear.NewYear.debugTimeTravel(at, gift)
    }

    private fun dispatchOnboardingPreviewIntent(intent: Intent?) {
        if (BuildConfig.DEBUG &&
            intent?.getBooleanExtra(EXTRA_PREVIEW_ONBOARDING, false) == true
        ) {
            onboardingPreviewRequests.value = true
        }
    }

    companion object {
        private const val TAG = "MainActivity"
        const val ACTION_CONNECT_FROM_QS_TILE = "com.tobevpn.app.action.CONNECT_FROM_QS_TILE"
        const val EXTRA_CONNECT_FROM_QS_TILE = "com.tobevpn.app.extra.CONNECT_FROM_QS_TILE"
        private const val EXTRA_PREVIEW_ONBOARDING =
            "com.tobevpn.app.extra.PREVIEW_ONBOARDING"
        private const val ACTION_QS_TILE_PREFERENCES =
            "android.service.quicksettings.action.QS_TILE_PREFERENCES"
    }
}
