package com.tobevpn.app.presentation.main

import com.tobevpn.app.newyear.moonMoment
import com.tobevpn.app.newyear.sleepMoment
import com.tobevpn.app.newyear.GarlandPart
import com.tobevpn.app.newyear.LocalSnowSurfaces
import com.tobevpn.app.newyear.NewYear
import com.tobevpn.app.newyear.NewYearCountdown
import com.tobevpn.app.newyear.NewYearOfferDialog
import com.tobevpn.app.newyear.NewYearSnowOverlay
import com.tobevpn.app.newyear.SantaWorkshopDialog
import com.tobevpn.app.newyear.TitleWithBadge
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInWindow
import com.tobevpn.app.newyear.YearSummaryChip
import com.tobevpn.app.newyear.YearSummaryOverlay
import com.tobevpn.app.newyear.SnowSurfaces
import com.tobevpn.app.newyear.newYearGarland
import com.tobevpn.app.newyear.newYearOutfit
import com.tobevpn.app.newyear.snowDome
import com.tobevpn.app.newyear.snowLedge
import com.tobevpn.app.newyear.snowPointer
import androidx.compose.ui.graphics.luminance
import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.foundation.gestures.ScrollableDefaults
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material.icons.outlined.SystemUpdateAlt
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import com.tobevpn.app.newyear.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tobevpn.app.BuildConfig
import com.tobevpn.app.R
import com.tobevpn.app.billing.LocalExternalPurchasesAllowed
import com.tobevpn.app.billing.paymentUnavailableMessage
import com.tobevpn.app.data.remote.dto.PurchasePlanDto
import com.tobevpn.app.domain.model.AuthState
import com.tobevpn.app.domain.model.ConnectionState
import com.tobevpn.app.domain.model.Server
import com.tobevpn.app.domain.model.UsageInfo
import com.tobevpn.app.domain.model.UserPlan
import com.tobevpn.app.presentation.components.APP_MODAL_SHEET_DRAG_HANDLE_HEIGHT
import com.tobevpn.app.presentation.components.APP_MODAL_SHEET_HEIGHT_FRACTION
import com.tobevpn.app.presentation.components.InLayoutBottomSheet
import com.tobevpn.app.presentation.components.SubscriptionExpiryUrgency
import com.tobevpn.app.presentation.components.VerticalScrollEdgeArrow
import com.tobevpn.app.presentation.components.countryFlagForUi
import com.tobevpn.app.presentation.components.endEdgeFade
import com.tobevpn.app.presentation.components.fixedLayoutTextStyle
import com.tobevpn.app.presentation.components.heldWhileMoving
import com.tobevpn.app.presentation.components.rememberInLayoutSheetState
import com.tobevpn.app.presentation.components.rememberResistantModalBottomSheetState
import com.tobevpn.app.presentation.components.serverCountryCodeForUi
import com.tobevpn.app.presentation.components.serverDisplayName
import com.tobevpn.app.presentation.components.startEdgeFade
import com.tobevpn.app.presentation.components.subscriptionExpiryMillisLeft
import com.tobevpn.app.presentation.components.subscriptionExpiryUrgency
import com.tobevpn.app.presentation.components.verticalFadingEdges
import com.tobevpn.app.presentation.components.verticalScrollWithCues
import com.tobevpn.app.presentation.components.withSmallerEmoji
import com.tobevpn.app.presentation.theme.AppAlertDialog
import com.tobevpn.app.presentation.theme.AppScaledContent
import com.tobevpn.app.presentation.theme.LocalAppBaseDensity
import com.tobevpn.app.presentation.theme.LocalAppDarkTheme
import com.tobevpn.app.presentation.theme.LocalAppInterfaceScale
import com.tobevpn.app.presentation.theme.VpnGreen
import com.tobevpn.app.presentation.theme.VpnOrange
import com.tobevpn.app.presentation.theme.VpnRed
import com.tobevpn.app.presentation.theme.foldPaneWeights
import com.tobevpn.app.presentation.theme.isLargeTabletLayout
import com.tobevpn.app.presentation.theme.rememberAppWindowAdaptiveLayout
import com.tobevpn.app.presentation.theme.responsiveMaxWidth
import com.tobevpn.app.util.trafficResetText
import kotlin.math.ceil
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    onNavigateToServers: () -> Unit,
    onNavigateToAuth: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToStats: () -> Unit,
    onNavigateToSpeedTest: () -> Unit = {},
    onNavigateToRouter: () -> Unit = {},
    onNavigateToNotifications: () -> Unit = {},
    /** Bumped by «Открыть тарифы» in an announcement: open the plans sheet. */
    openPlansRequest: Int = 0,
    openYearSummaryRequest: Int = 0,
    /** Another window over Home (the display scale hint): the Keenetic offer waits for it. */
    otherDialogShown: Boolean = false,
    quickSettingsConnectRequest: Int = 0,
    viewModel: MainViewModel = hiltViewModel(),
) {
    val keeneticOffer by viewModel.keeneticOffer.collectAsStateWithLifecycle()
    val hasUnreadNotifications by viewModel.hasUnreadNotifications.collectAsStateWithLifecycle()

    val connectionState by viewModel.connectionState.collectAsStateWithLifecycle()
    val usageInfo by viewModel.usageInfo.collectAsStateWithLifecycle()
    val trafficResetAt by viewModel.trafficResetAt.collectAsStateWithLifecycle()
    val authState by viewModel.authState.collectAsStateWithLifecycle()
    val currentServer by viewModel.currentServer.collectAsStateWithLifecycle()
    val automaticServerSelection by viewModel.automaticServerSelection.collectAsStateWithLifecycle()
    val sessionTime by viewModel.sessionTimeSeconds.collectAsStateWithLifecycle()
    val sessionBytes by viewModel.sessionBytes.collectAsStateWithLifecycle()
    val rubToUsdRate by viewModel.rubToUsdRate.collectAsStateWithLifecycle()
    val purchasePlans by viewModel.purchasePlans.collectAsStateWithLifecycle()
    val purchasePlansFromCache by viewModel.purchasePlansFromCache.collectAsStateWithLifecycle()
    val purchasePlansLoading by viewModel.purchasePlansLoading.collectAsStateWithLifecycle()
    val purchasePlansLoaded by viewModel.purchasePlansLoaded.collectAsStateWithLifecycle()
    // Saved plans are ready before the subscription sheet is first opened.
    LaunchedEffect(authState is AuthState.Authenticated) {
        if (authState is AuthState.Authenticated) viewModel.warmPurchasePlansFromCache()
    }
    val currentLimits by viewModel.currentLimits.collectAsStateWithLifecycle()
    val connectionPreparation by viewModel.connectionPreparation.collectAsStateWithLifecycle()
    // As on PC: at home, the router may already send this phone through the VPN.
    val routerVpn by viewModel.routerVpn.collectAsStateWithLifecycle()
    val paymentSuccessVisible by viewModel.paymentSuccessVisible.collectAsStateWithLifecycle()
    val subscriptionUsageBlocked by viewModel.subscriptionUsageBlocked.collectAsStateWithLifecycle()
    val subscriptionReminderSnooze by
        viewModel.subscriptionReminderSnooze.collectAsStateWithLifecycle()
    val appFilterReminder by viewModel.appFilterReminder.collectAsStateWithLifecycle()
    val activity = LocalActivity.current
    val pageMaxWidth = responsiveMaxWidth(560.dp)
    val tabletDetailsMaxWidth = responsiveMaxWidth(560.dp)
    val tabletReminderMaxWidth = responsiveMaxWidth(520.dp)
    val adaptiveWindowLayout = rememberAppWindowAdaptiveLayout()
    val useTwoPaneLayout = adaptiveWindowLayout.useExpandedTwoPane
    val useLargeTabletLayout = isLargeTabletLayout() && !adaptiveWindowLayout.hasVerticalFold
    var animatedTwoPaneLayout by rememberSaveable {
        mutableStateOf(useTwoPaneLayout)
    }
    val isAnonExhausted = authState is AuthState.Anonymous && usageInfo.isExhausted
    val reminderAuth = authState as? AuthState.Authenticated
    val reminderSnooze = subscriptionReminderSnooze

    // Keep the previous layout through an Activity recreation caused by
    // folding/unfolding, then animate to the layout required by the new window.
    // On ordinary recomposition this simply follows the current breakpoint.
    LaunchedEffect(useTwoPaneLayout) {
        animatedTwoPaneLayout = useTwoPaneLayout
    }

    // Re-sync on every resume (e.g. after payment in Telegram)
    LifecycleResumeEffect(Unit) {
        viewModel.onResume()
        onPauseOrDispose { viewModel.onPause() }
    }

    // Kept across a return (as the devices sheet), so the in-layout sheet is
    // simply there again and its saved "open before" state matches.
    var showSubscriptionSheet by rememberSaveable { mutableStateOf(false) }
    var selectCurrentTariffOnSubscriptionOpen by rememberSaveable {
        mutableStateOf(false)
    }
    var showTemporaryAccessDialog by remember { mutableStateOf(false) }
    var navigateToAuthAfterTemporaryAccessDialog by remember { mutableStateOf(false) }
    var showBlockedDialog by remember { mutableStateOf(false) }
    val onBlockedClick: () -> Unit = { showBlockedDialog = true }
    val prevBlocked = remember { mutableStateOf(subscriptionUsageBlocked) }
    var handledQuickSettingsConnectRequest by rememberSaveable { mutableStateOf(0) }
    val showTemporaryAccessBanner = authState is AuthState.Anonymous

    LaunchedEffect(navigateToAuthAfterTemporaryAccessDialog) {
        if (navigateToAuthAfterTemporaryAccessDialog) {
            // Keep this screen composed until the exit animation finishes.
            kotlinx.coroutines.delay(180)
            navigateToAuthAfterTemporaryAccessDialog = false
            onNavigateToAuth()
        }
    }

    LaunchedEffect(subscriptionUsageBlocked) {
        if (subscriptionUsageBlocked) {
            showSubscriptionSheet = false
            if (!prevBlocked.value) {
                kotlinx.coroutines.delay(1000)
                showBlockedDialog = true
            }
        } else {
            showBlockedDialog = false
        }
        prevBlocked.value = subscriptionUsageBlocked
    }

    val externalPurchasesEnabled = LocalExternalPurchasesAllowed.current
    val openPurchaseUrl: (String?) -> Unit = { url ->
        val currentActivity = activity
        if (externalPurchasesEnabled && !url.isNullOrBlank() && currentActivity != null) {
            viewModel.openPurchaseUrl(currentActivity, url)
        }
    }

    val vpnPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            viewModel.toggleConnection()
        }
    }

    val onConnectClick: () -> Unit = connectClick@{
        if (connectionPreparation ||
            connectionState is ConnectionState.Connecting ||
            connectionState is ConnectionState.Connected
        ) {
            viewModel.toggleConnection()
        } else {
            val currentActivity = activity ?: return@connectClick
            val vpnIntent = viewModel.getVpnPermissionIntent(currentActivity)
            if (vpnIntent != null) {
                vpnPermissionLauncher.launch(vpnIntent)
            } else {
                viewModel.toggleConnection()
            }
        }
    }

    var handledOpenPlansRequest by rememberSaveable { mutableStateOf(openPlansRequest) }
    LaunchedEffect(openPlansRequest) {
        if (openPlansRequest == handledOpenPlansRequest) return@LaunchedEffect
        handledOpenPlansRequest = openPlansRequest
        viewModel.requestSubscriptionSheet {
            selectCurrentTariffOnSubscriptionOpen = false
            showSubscriptionSheet = true
        }
    }

    LaunchedEffect(quickSettingsConnectRequest) {
        if (quickSettingsConnectRequest <= 0 ||
            handledQuickSettingsConnectRequest == quickSettingsConnectRequest
        ) {
            return@LaunchedEffect
        }
        handledQuickSettingsConnectRequest = quickSettingsConnectRequest
        if (connectionPreparation ||
            connectionState is ConnectionState.Connecting ||
            connectionState is ConnectionState.Connected
        ) {
            return@LaunchedEffect
        }
        onConnectClick()
    }

    // New Year: snow, the button's outfit, the garland, the countdown.
    val newYear by NewYear.state.collectAsStateWithLifecycle()
    val snowSurfaces = remember { SnowSurfaces() }
    val darkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
    var newYearOffer by remember { mutableStateOf(false) }
    var santaWorkshop by remember { mutableStateOf(false) }
    var yearSummary by remember { mutableStateOf(false) }
    // A large tablet: the middle of the cards' column (window x), the top
    // bar's New Year chip stands over it.
    var cardsCenterX by remember { mutableStateOf<Float?>(null) }
    // Whether it is the summary's days, asked again each second: at midnight
    // on 1 January the countdown gives way to it there and then.
    val summaryDays by androidx.compose.runtime.produceState(NewYear.summaryShown()) {
        while (true) {
            kotlinx.coroutines.delay(1000L - NewYear.nowMillis() % 1000L)
            value = NewYear.summaryShown()
        }
    }
    // The decor's window (1 Dec – 14 Jan) likewise: it ends by itself on 15 January.
    LaunchedEffect(summaryDays) { NewYear.refresh() }
    // From a push or an announcement: opened once signed in (any day: the
    // push is what says the summary is ready).
    var handledYearSummaryRequest by rememberSaveable { mutableStateOf(openYearSummaryRequest) }
    val signedIn = authState is AuthState.Authenticated
    LaunchedEffect(openYearSummaryRequest, signedIn) {
        if (openYearSummaryRequest == handledYearSummaryRequest || !signedIn) return@LaunchedEffect
        handledYearSummaryRequest = openYearSummaryRequest
        yearSummary = true
    }
    val paidPlan = (authState as? AuthState.Authenticated)?.plan.let { it == UserPlan.PAID || it == UserPlan.ADMIN }
    val myTelegramId = (authState as? AuthState.Authenticated)?.telegramId
    val friendSecret = com.tobevpn.app.newyear.FriendSecret.has(myTelegramId)
    var friendSecretOpen by remember { mutableStateOf(false) }
    var friendShown by remember { mutableStateOf<com.tobevpn.app.newyear.FriendSecret?>(null) }
    // Everyone else: fireworks over the screen (while the decor is on).
    val titleFireworks = com.tobevpn.app.newyear.rememberTitleFireworks()
    LaunchedEffect(paidPlan, newYear.enabled) {
        // From 00:00 on 1 December, checked each minute.
        while (true) {
            newYearOffer = NewYear.offerDue(paidPlan)
            kotlinx.coroutines.delay(60_000)
        }
    }

    CompositionLocalProvider(LocalSnowSurfaces provides snowSurfaces) {
    Box(modifier = Modifier.fillMaxSize().then(if (newYear.active) Modifier.snowPointer() else Modifier)) {
        Scaffold(
            topBar = {
                TopAppBar(
                title = {
                    // Baseline-align the partner suffix with the app name so
                    // the smaller text sits on the same typographic baseline
                    // as the larger one (matches the desktop CSS
                    // `align-items: baseline`). Alignment.Bottom would
                    // line up the bottom edges of the bounding boxes
                    // instead, leaving the small text floating noticeably
                    // above the baseline of the bold word.
                    // The New Year's chip (the countdown, or the year's summary)
                    // centred in the room between the name and the bell.
                    TitleWithBadge(
                    centerInWindow = if (useLargeTabletLayout && useTwoPaneLayout) cardsCenterX else null,
                    title = {
                    Row {
                        Text(
                            "ToBeVPN",
                            style = fixedLayoutTextStyle(
                                if (useLargeTabletLayout) MaterialTheme.typography.titleLarge.copy(fontSize = 28.sp)
                                else MaterialTheme.typography.titleLarge,
                            ),
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .alignByBaseline()
                                .newYearGarland(newYear.active && newYear.logo, GarlandPart.TITLE, darkTheme)
                                // A secret for our own (by account): the name opens it.
                                .then(
                                    if (friendSecret || (newYear.active && newYear.fireworks)) {
                                        Modifier.clickable(
                                            interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                                            indication = null,
                                        ) {
                                            // More taps while it is on: more volleys (debug goes round otherwise).
                                            val mine = if (titleFireworks.active) null else com.tobevpn.app.newyear.FriendSecret.forOpening(myTelegramId)
                                            if (mine != null) {
                                                friendShown = mine
                                                friendSecretOpen = true
                                            } else if (newYear.active && newYear.fireworks) {
                                                titleFireworks.launch()
                                            }
                                        }
                                    } else {
                                        Modifier
                                    },
                                ),
                            maxLines = 1,
                            softWrap = false,
                        )
                        // Co-brand label. Sets the user's expectation that the
                        // partner's domain shows up at purchase, so the redirect
                        // doesn't read as a phishing/wrong-payment surprise.
                        Text(
                            text = stringResource(R.string.app_partner),
                            style = fixedLayoutTextStyle(
                                if (useLargeTabletLayout) MaterialTheme.typography.titleSmall.copy(fontSize = 17.sp)
                                else MaterialTheme.typography.titleSmall,
                            ),
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .alignByBaseline()
                                .padding(start = 8.dp)
                                .newYearGarland(newYear.active && newYear.logo, GarlandPart.PARTNER, darkTheme)
                                // Our own (with a greeting on the name): fireworks here.
                                .then(
                                    if (friendSecret && newYear.active && newYear.fireworks) {
                                        Modifier.clickable(
                                            interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                                            indication = null,
                                        ) { titleFireworks.launch() }
                                    } else {
                                        Modifier
                                    },
                                ),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    },
                    badge = {
                    if (newYear.active && newYear.countdown && !summaryDays) {
                        NewYearCountdown(onClick = { santaWorkshop = true })
                    }
                    // 1–14 January: the year's summary (whether or not the decor is on),
                    // for those signed in with a subscription (not a trial, not expired).
                    if (paidPlan && summaryDays) {
                        // Fetches the year now, so the window opens straight onto it.
                        hiltViewModel<com.tobevpn.app.newyear.YearSummaryViewModel>()
                        YearSummaryChip(onClick = { yearSummary = true })
                    }
                    },
                    )
                },
                actions = {
                    // A large tablet: the bell and the gear a third bigger (laid out so).
                    val barDensity = androidx.compose.ui.platform.LocalDensity.current
                    androidx.compose.runtime.CompositionLocalProvider(
                        androidx.compose.ui.platform.LocalDensity provides if (useLargeTabletLayout) {
                            androidx.compose.ui.unit.Density(barDensity.density * 1.3f, barDensity.fontScale)
                        } else {
                            barDensity
                        },
                    ) {
                    NotificationsBell(
                        hasUnread = hasUnreadNotifications,
                        onClick = onNavigateToNotifications,
                    )
                    IconButton(onClick = onNavigateToSettings) {
                        Icon(
                            Icons.Default.Settings,
                            contentDescription = stringResource(R.string.settings),
                            tint = if (androidx.compose.foundation.isSystemInDarkTheme()) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                Color.Black
                            },
                        )
                    }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
                )
            },
        ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentAlignment = Alignment.TopCenter,
        ) {
        // A large tablet: the button and the cards a little bigger (laid out so).
        val homeDensity = androidx.compose.ui.platform.LocalDensity.current
        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.ui.platform.LocalDensity provides if (useLargeTabletLayout) {
                androidx.compose.ui.unit.Density(homeDensity.density * 1.05f, homeDensity.fontScale)
            } else {
                homeDensity
            },
        ) {
        AnimatedContent(
            targetState = animatedTwoPaneLayout,
            modifier = Modifier.fillMaxSize(),
            transitionSpec = {
                (fadeIn(
                    animationSpec = tween(
                        durationMillis = 280,
                        delayMillis = 45,
                        easing = FastOutSlowInEasing,
                    ),
                ) + scaleIn(
                    animationSpec = tween(320, easing = FastOutSlowInEasing),
                    initialScale = 0.985f,
                )).togetherWith(
                    fadeOut(animationSpec = tween(180)) + scaleOut(
                        animationSpec = tween(220, easing = FastOutSlowInEasing),
                        targetScale = 0.995f,
                    ),
                )
            },
            contentAlignment = Alignment.TopCenter,
            label = "home_adaptive_layout",
        ) { twoPaneLayout ->
        val foldableTwoPaneLayout = twoPaneLayout && !useLargeTabletLayout
        val paneWeights = if (foldableTwoPaneLayout &&
            adaptiveWindowLayout.hasSeparatingVerticalFold
        ) {
            foldPaneWeights(
                windowWidthDp = adaptiveWindowLayout.widthDp,
                horizontalPaddingDp = 20f,
                foldStartFraction = adaptiveWindowLayout.foldStartFraction,
                foldEndFraction = adaptiveWindowLayout.foldEndFraction,
            )
        } else null
        val leftPaneWeight = when {
            paneWeights != null -> paneWeights.left
            foldableTwoPaneLayout -> 0.45f
            else -> 0.50f
        }
        val rightPaneWeight = when {
            paneWeights != null -> paneWeights.right
            foldableTwoPaneLayout -> 0.55f
            else -> 0.50f
        }
        if (twoPaneLayout) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        horizontal = if (useLargeTabletLayout) 48.dp else 20.dp,
                        vertical = 24.dp,
                    ),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier
                        .weight(leftPaneWeight)
                        .fillMaxHeight()
                        .offset(
                            x = when {
                                useLargeTabletLayout -> (-16).dp
                                else -> 0.dp
                            },
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    ConnectButtonLarge(
                        connectionState = connectionState,
                        isPreparing = connectionPreparation,
                        blocked = subscriptionUsageBlocked,
                        enlarged = useLargeTabletLayout,
                        medium = !useLargeTabletLayout,
                        onClick = if (subscriptionUsageBlocked) onBlockedClick else onConnectClick,
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    StatusText(
                        connectionState = connectionState,
                        isPreparing = connectionPreparation,
                        suppressError = isAnonExhausted || subscriptionUsageBlocked,
                        reminder = appFilterReminder,
                        enlarged = useLargeTabletLayout,
                        medium = foldableTwoPaneLayout,
                        routerVpn = routerVpn,
                        onRouterTurnOff = onConnectClick,
                    )

                    // The temporary-access notice belongs to the connect
                    // column: it explains what happens to the button the user
                    // is looking at, so it sits under the status caption
                    // instead of floating above the details cards.
                    if (showTemporaryAccessBanner) {
                        Spacer(modifier = Modifier.height(20.dp))
                        Box(
                            modifier = Modifier
                                .widthIn(max = tabletReminderMaxWidth)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center,
                        ) {
                            TemporaryAccessBanner(
                                onClick = { showTemporaryAccessDialog = true },
                                modifier = Modifier.fillMaxWidth(0.82f),
                            )
                        }
                    }

                    if (reminderAuth != null && reminderSnooze != null) {
                        Spacer(modifier = Modifier.height(20.dp))
                        Box(
                            modifier = Modifier
                                .widthIn(max = tabletReminderMaxWidth)
                                .fillMaxWidth(),
                        ) {
                            SubscriptionReminderBanner(
                                auth = reminderAuth,
                                snoozedUntilMillis = reminderSnooze.untilMillis,
                                snoozedForExpiryMillis = reminderSnooze.expiresAtMillis,
                                onRenew = {
                                    viewModel.requestSubscriptionSheet {
                                        selectCurrentTariffOnSubscriptionOpen = true
                                        showSubscriptionSheet = true
                                    }
                                },
                                onSnooze = {
                                    viewModel.snoozeSubscriptionReminder(reminderAuth.planExpiresAt)
                                },
                            )
                        }
                    }
                }

                if (paneWeights != null && paneWeights.hinge > 0f) {
                    Spacer(
                        modifier = Modifier
                            .weight(paneWeights.hinge)
                            .fillMaxHeight(),
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(rightPaneWeight)
                        .fillMaxHeight()
                        .offset(x = if (useLargeTabletLayout) (-24).dp else 0.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                            modifier = Modifier
                                .widthIn(max = tabletDetailsMaxWidth)
                                .fillMaxWidth()
                                .onGloballyPositioned { coords ->
                                    if (useLargeTabletLayout) {
                                        val b = coords.boundsInWindow()
                                        cardsCenterX = (b.left + b.right) / 2f
                                    }
                                }
                                .verticalScrollWithCues(rememberScrollState())
                                .padding(vertical = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            if (isAnonExhausted) {
                                LimitExhaustedCard(onLoginClick = onNavigateToAuth)
                                Spacer(modifier = Modifier.height(16.dp))
                            }

                            HomeDetailsCards(
                                subscriptionUsageBlocked = subscriptionUsageBlocked,
                                authState = authState,
                                usageInfo = usageInfo,
                                trafficResetAt = trafficResetAt,
                                currentServer = currentServer,
                                automaticServerSelection = automaticServerSelection,
                                sessionBytes = sessionBytes,
                                sessionTime = sessionTime,
                                onNavigateToServers = onNavigateToServers,
                                onNavigateToStats = onNavigateToStats,
                                onNavigateToSpeedTest = onNavigateToSpeedTest,
                                onBlockedClick = onBlockedClick,
                                onOpenSubscription = {
                                    viewModel.requestSubscriptionSheet {
                                        selectCurrentTariffOnSubscriptionOpen = false
                                        showSubscriptionSheet = true
                                    }
                                },
                            )

                            Spacer(modifier = Modifier.height(24.dp))
                        }

                        if (paymentSuccessVisible) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .widthIn(max = tabletDetailsMaxWidth)
                                    .fillMaxWidth()
                                    .padding(top = 8.dp),
                            ) {
                                PaymentSuccessBanner(onDismiss = viewModel::dismissPaymentSuccess)
                            }
                        }
                }
            }
        } else {
        // Android's stretch when pulled past its end, the New Year snow told
        // how hard (it crumbles); the drifts on the cards and the button are
        // drawn inside the content (SnowPilesLayer), so they stretch with it.
        val homeOverscroll = com.tobevpn.app.newyear.rememberSnowAwareOverscroll()
        Column(
            modifier = Modifier
                .widthIn(max = pageMaxWidth)
                .fillMaxSize()
                .verticalScrollWithCues(rememberScrollState(), overscroll = homeOverscroll),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Box(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
            if (showTemporaryAccessBanner) {
                TemporaryAccessBanner(
                    onClick = { showTemporaryAccessDialog = true },
                    modifier = Modifier.fillMaxWidth(0.82f),
                )
            }

            Spacer(modifier = Modifier.height(84.dp))

            // Connect button
            ConnectButtonLarge(
                connectionState = connectionState,
                isPreparing = connectionPreparation,
                blocked = subscriptionUsageBlocked,
                onClick = if (subscriptionUsageBlocked) onBlockedClick else onConnectClick,
            )

            // The status line sits midway between the button and the cards
            // below (the cards keep their place: the two gaps add up as before).
            Spacer(modifier = Modifier.height(31.dp))

            // When the anonymous limit is exhausted we surface a dedicated banner
            // below, so suppress the generic red error text to avoid duplication.
            StatusText(
                connectionState = connectionState,
                isPreparing = connectionPreparation,
                suppressError = isAnonExhausted || subscriptionUsageBlocked,
                reminder = appFilterReminder,
                routerVpn = routerVpn,
                onRouterTurnOff = onConnectClick,
            )

            Spacer(modifier = Modifier.height(9.dp))

            if (isAnonExhausted) {
                LimitExhaustedCard(onLoginClick = onNavigateToAuth)
                Spacer(modifier = Modifier.height(16.dp))
            } else {
                Spacer(modifier = Modifier.height(8.dp))
            }

            if (reminderAuth != null && reminderSnooze != null) {
                SubscriptionReminderBanner(
                    auth = reminderAuth,
                    snoozedUntilMillis = reminderSnooze.untilMillis,
                    snoozedForExpiryMillis = reminderSnooze.expiresAtMillis,
                    onRenew = {
                        viewModel.requestSubscriptionSheet {
                            selectCurrentTariffOnSubscriptionOpen = true
                            showSubscriptionSheet = true
                        }
                    },
                    onSnooze = {
                        viewModel.snoozeSubscriptionReminder(reminderAuth.planExpiresAt)
                    },
                )
                Spacer(modifier = Modifier.height(16.dp))
            }

            HomeDetailsCards(
                subscriptionUsageBlocked = subscriptionUsageBlocked,
                authState = authState,
                usageInfo = usageInfo,
                trafficResetAt = trafficResetAt,
                currentServer = currentServer,
                automaticServerSelection = automaticServerSelection,
                sessionBytes = sessionBytes,
                sessionTime = sessionTime,
                onNavigateToServers = onNavigateToServers,
                onNavigateToStats = onNavigateToStats,
                onNavigateToSpeedTest = onNavigateToSpeedTest,
                onBlockedClick = onBlockedClick,
                onOpenSubscription = {
                    viewModel.requestSubscriptionSheet {
                        selectCurrentTariffOnSubscriptionOpen = false
                        showSubscriptionSheet = true
                    }
                },
            )

            Spacer(modifier = Modifier.height(24.dp))
        }
            if (newYear.active && newYear.snow) {
                com.tobevpn.app.newyear.SnowPilesLayer(Modifier.matchParentSize())
            }
          }
        }
        if (paymentSuccessVisible) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .widthIn(max = pageMaxWidth)
                    .padding(top = 8.dp),
            ) {
                PaymentSuccessBanner(onDismiss = viewModel::dismissPaymentSuccess)
            }
        }
        }
        }
        }
        }
        }
        TemporaryAccessTopDialog(
            visible = showTemporaryAccessDialog && showTemporaryAccessBanner,
            onAuthorize = {
                showTemporaryAccessDialog = false
                navigateToAuthAfterTemporaryAccessDialog = true
            },
            onDismiss = { showTemporaryAccessDialog = false },
        )
            // Over everything on Home: the snow, the drifts, the button's outfit.
        if (newYear.active && (newYear.snow || newYear.outfit)) {
            NewYearSnowOverlay(surfaces = snowSurfaces, dark = darkTheme, state = newYear)
        }
    }
    }

    AnimatedVisibility(
        visible = showBlockedDialog,
        enter = fadeIn(tween(250)) + scaleIn(tween(250), initialScale = 0.95f),
        exit = fadeOut(tween(0)),
    ) {
        BlockedDialog(onDismiss = { showBlockedDialog = false })
    }

    // After the startup splash and a beat of Home, never over them.
    val splashDone by com.tobevpn.app.presentation.StartupSplashState.done.collectAsStateWithLifecycle()
    var keeneticOfferReady by remember { mutableStateOf(false) }
    // A beat after the splash, or after another window over Home (the display
    // scale hint) is closed, so the two never stack.
    LaunchedEffect(splashDone, keeneticOffer, otherDialogShown) {
        keeneticOfferReady = false
        if (splashDone && keeneticOffer && !otherDialogShown) {
            kotlinx.coroutines.delay(KEENETIC_OFFER_DELAY_MS)
            keeneticOfferReady = true
        }
    }
    // "Learn more" removes the window at once (no fade-out over the router
    // screen sliding in).
    var keeneticOfferGone by remember { mutableStateOf(false) }
    if (!keeneticOfferGone) com.tobevpn.app.presentation.settings.AppConfirmDialog(
        visible = keeneticOffer && keeneticOfferReady && !showBlockedDialog && !otherDialogShown,
        title = stringResource(R.string.keenetic_offer_title),
        message = stringResource(R.string.keenetic_offer_text),
        confirmText = stringResource(R.string.keenetic_offer_open),
        dismissText = stringResource(R.string.keenetic_offer_later),
        onConfirm = {
            keeneticOfferGone = true
            viewModel.dismissKeeneticOffer()
            onNavigateToRouter()
        },
        onDismiss = viewModel::dismissKeeneticOffer,
    )

    NewYearOfferDialog(
        visible = newYearOffer && splashDone && !showBlockedDialog,
        onAccept = {
            newYearOffer = false
            NewYear.acceptOffer()
            viewModel.setDarkThemeForNewYear()
        },
        onDismiss = {
            newYearOffer = false
            NewYear.markOfferAnswered()
        },
    )
    if (santaWorkshop) SantaWorkshopDialog(onDismiss = { santaWorkshop = false })
    YearSummaryOverlay(visible = yearSummary, onDismiss = { yearSummary = false })
    com.tobevpn.app.newyear.FriendSecretOverlay(friendShown, visible = friendSecretOpen, onDismiss = { friendSecretOpen = false })
    com.tobevpn.app.newyear.TitleFireworksLayer(titleFireworks)

    if (showSubscriptionSheet) {
        SubscriptionBottomSheet(
            authState = authState,
            trafficResetAt = trafficResetAt,
            rubToUsdRate = rubToUsdRate,
            purchasePlans = purchasePlans,
            purchasePlansFromCache = purchasePlansFromCache,
            purchasePlansLoading = purchasePlansLoading,
            purchasePlansLoaded = purchasePlansLoaded,
            currentLimits = currentLimits,
            initiallySelectCurrentTariff = selectCurrentTariffOnSubscriptionOpen,
            externalPurchasesEnabled = externalPurchasesEnabled,
            onLoadPurchasePlans = viewModel::loadPurchasePlans,
            onOpenPurchaseUrl = openPurchaseUrl,
            onDismiss = { showSubscriptionSheet = false },
            onNavigateToAuth = onNavigateToAuth,
        )
    }
}

@Composable
private fun HomeDetailsCards(
    subscriptionUsageBlocked: Boolean,
    authState: AuthState,
    usageInfo: UsageInfo,
    trafficResetAt: Long?,
    currentServer: Server?,
    automaticServerSelection: Boolean,
    sessionBytes: Long,
    sessionTime: Long,
    onNavigateToServers: () -> Unit,
    onNavigateToStats: () -> Unit,
    onNavigateToSpeedTest: () -> Unit,
    onBlockedClick: () -> Unit,
    onOpenSubscription: () -> Unit,
) {
    val cardRadius = with(LocalDensity.current) { 16.dp.toPx() }
    // The cards pad themselves 24 dp in from the sides.
    val cardInset = with(LocalDensity.current) { 24.dp.toPx() }
    Box(Modifier.snowLedge(0, cardRadius, cardInset)) {
        ServerSelectorCard(
            server = if (subscriptionUsageBlocked) null else currentServer,
            onClick = if (subscriptionUsageBlocked) ({}) else onNavigateToServers,
            isAuthenticated = authState is AuthState.Authenticated,
            automatic = automaticServerSelection,
        )
    }

    Spacer(modifier = Modifier.height(16.dp))

    Box(Modifier.snowLedge(1, cardRadius, cardInset)) {
        TrafficCard(
            sessionBytes = sessionBytes,
            sessionTime = sessionTime,
            onStatsClick = onNavigateToStats,
        )
    }

    Spacer(modifier = Modifier.height(16.dp))

    Box(Modifier.snowLedge(2, cardRadius, cardInset)) {
        SpeedTestCard(onClick = onNavigateToSpeedTest)
    }

    Spacer(modifier = Modifier.height(16.dp))

    // The traffic summary in either card reads the reset date from here.
    CompositionLocalProvider(LocalTrafficResetAt provides trafficResetAt) {
      Box(Modifier.snowLedge(3, cardRadius, cardInset)) {
        if (subscriptionUsageBlocked) {
            BlockedSubscriptionCard(onClick = onBlockedClick)
        } else when (authState) {
            is AuthState.Anonymous -> {
                AnonymousSubscriptionCard(
                    usageInfo = usageInfo,
                    onClick = onOpenSubscription,
                )
            }

            is AuthState.Authenticated -> {
                PlanCard(
                    auth = authState,
                    usageInfo = usageInfo,
                    onClick = onOpenSubscription,
                )
            }
        }
      }
    }
}

/** Weight of the traffic summary next to the plan column (weight 1): 48 / 52. */
private const val USAGE_SUMMARY_WEIGHT = 0.48f / 0.52f

/** Next traffic limit reset for SubscriptionUsageSummary (HomeDetailsCards). */
private val LocalTrafficResetAt = compositionLocalOf<Long?> { null }

/**
 * Wall clock for the reset wording, ticking each minute while a reset date is
 * known: an open Home otherwise kept "tomorrow" past midnight and the old
 * time after the reset itself.
 */
@Composable
private fun rememberResetClock(resetAt: Long?): Long {
    val now by produceState(System.currentTimeMillis(), resetAt) {
        if (resetAt == null) return@produceState
        while (true) {
            delay(MINUTE_MS - System.currentTimeMillis() % MINUTE_MS)
            value = System.currentTimeMillis()
        }
    }
    return now
}

private const val MINUTE_MS = 60_000L

@Composable
private fun SpeedTestCard(onClick: () -> Unit) {
    val isDark = androidx.compose.foundation.isSystemInDarkTheme()
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                Icons.Default.Speed,
                contentDescription = null,
                tint = if (isDark) MaterialTheme.colorScheme.primary else Color.Black,
                modifier = Modifier.size(28.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.speed_test_title),
                    style = fixedLayoutTextStyle(MaterialTheme.typography.titleSmall),
                    fontWeight = FontWeight.SemiBold,
                    color = if (isDark) MaterialTheme.colorScheme.onSurface else Color.Black,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(R.string.speed_test_subtitle),
                    style = fixedLayoutTextStyle(MaterialTheme.typography.bodySmall),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun AnonymousSubscriptionCard(
    usageInfo: UsageInfo,
    onClick: () -> Unit,
) {
    val isDark = androidx.compose.foundation.isSystemInDarkTheme()
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.subscription),
                    style = fixedLayoutTextStyle(MaterialTheme.typography.titleSmall),
                    fontWeight = FontWeight.SemiBold,
                    color = if (isDark) MaterialTheme.colorScheme.onSurface else Color.Black,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    stringResource(R.string.free_tier_hint),
                    style = fixedLayoutTextStyle(MaterialTheme.typography.bodySmall),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            // 48% of the card instead of a fixed width, so the figures and
            // the reset line grow with the interface scale.
            SubscriptionUsageSummary(
                usageInfo = usageInfo,
                modifier = Modifier.weight(USAGE_SUMMARY_WEIGHT),
            )
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun PaymentSuccessBanner(
    onDismiss: () -> Unit,
) {
    val isDark = androidx.compose.foundation.isSystemInDarkTheme()
    val container = if (isDark) Color(0xFF17271D) else Color(0xFFEAF7EE)
    val border = if (isDark) Color(0xFF326846) else Color(0xFFB7DFC4)
    val foreground = if (isDark) Color(0xFFE4E8E5) else Color(0xFF16221A)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = container),
        border = BorderStroke(1.dp, border),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, top = 10.dp, end = 6.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = null,
                modifier = Modifier.size(22.dp),
                tint = VpnGreen,
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.payment_success_title),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = foreground,
                )
                Text(
                    text = stringResource(R.string.payment_success_description),
                    style = MaterialTheme.typography.bodySmall,
                    color = foreground.copy(alpha = 0.78f),
                )
            }
            IconButton(onClick = onDismiss) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(R.string.cancel),
                    tint = foreground.copy(alpha = 0.75f),
                )
            }
        }
    }
}

@Composable
private fun TemporaryAccessBanner(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = androidx.compose.foundation.isSystemInDarkTheme()
    val container = if (isDark) Color(0xFF2A2021) else Color(0xFFFFF1F1)
    val border = if (isDark) Color(0xFF7A3430) else Color(0xFFFFC6C2)
    val accent = if (isDark) Color(0xFFFF8A80) else VpnRed

    // Width is decided by the caller's container, not by the banner itself,
    // so it can line up with the other blocks of whichever column hosts it.
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = container),
        border = androidx.compose.foundation.BorderStroke(1.dp, border),
    ) {
        Text(
            text = stringResource(R.string.temporary_access_banner),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = accent,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
        )
    }
}

@Composable
private fun TemporaryAccessTopDialog(
    visible: Boolean,
    onAuthorize: () -> Unit,
    onDismiss: () -> Unit,
) {
    val isDark = androidx.compose.foundation.isSystemInDarkTheme()
    val dialogMaxWidth = responsiveMaxWidth(520.dp)
    val dialogTextColor = if (isDark) {
        MaterialTheme.colorScheme.onSurface
    } else {
        Color.Black
    }
    val secondaryButtonColors = ButtonDefaults.buttonColors(
        containerColor = if (isDark) {
            MaterialTheme.colorScheme.surfaceVariant
        } else {
            Color.White
        },
        contentColor = dialogTextColor,
    )
    val secondaryButtonBorder = BorderStroke(
        width = 1.dp,
        color = if (isDark) {
            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.16f)
        } else {
            Color(0xFFD0D0D0)
        },
    )
    val transitionState = remember { MutableTransitionState(false) }
    transitionState.targetState = visible

    if (transitionState.currentState || transitionState.targetState) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
        ) {
            AnimatedVisibility(
                visibleState = transitionState,
                enter = fadeIn(tween(180)),
                exit = fadeOut(tween(180)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.32f)),
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                contentAlignment = Alignment.TopCenter,
            ) {
                AnimatedVisibility(
                    visibleState = transitionState,
                    enter = fadeIn(tween(180)) + scaleIn(tween(180), initialScale = 0.9f),
                    exit = fadeOut(tween(180)) + scaleOut(tween(180), targetScale = 0.9f),
                ) {
                    Card(
                    modifier = Modifier
                        .widthIn(max = dialogMaxWidth)
                        .fillMaxWidth()
                        .clickable(
                            interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                            indication = null,
                            onClick = {},
                        ),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                    ),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(VpnRed.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ErrorOutline,
                                    contentDescription = null,
                                    tint = VpnRed,
                                    modifier = Modifier.size(29.dp),
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Text(
                                text = stringResource(R.string.temporary_access_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.fillMaxWidth(),
                                textAlign = TextAlign.Center,
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            Text(
                                text = stringResource(R.string.temporary_access_description),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.fillMaxWidth(),
                                textAlign = TextAlign.Center,
                            )

                            Spacer(modifier = Modifier.height(18.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Button(
                                    onClick = onDismiss,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(46.dp),
                                    shape = RoundedCornerShape(13.dp),
                                    colors = secondaryButtonColors,
                                    border = secondaryButtonBorder,
                                    contentPadding = PaddingValues(horizontal = 10.dp),
                                ) {
                                    Text(
                                        text = stringResource(R.string.cancel),
                                        style = fixedLayoutTextStyle(MaterialTheme.typography.labelLarge),
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Button(
                                    onClick = onAuthorize,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(46.dp),
                                    shape = RoundedCornerShape(13.dp),
                                    colors = if (isDark) {
                                        ButtonDefaults.buttonColors()
                                    } else {
                                        ButtonDefaults.buttonColors(
                                            containerColor = Color(0xFF3F3F3F),
                                            contentColor = Color.White,
                                        )
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp),
                                ) {
                                    Text(
                                        text = stringResource(R.string.temporary_access_authorize),
                                        style = fixedLayoutTextStyle(MaterialTheme.typography.labelLarge),
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ConnectButtonLarge(
    connectionState: ConnectionState,
    isPreparing: Boolean,
    blocked: Boolean = false,
    enlarged: Boolean = false,
    medium: Boolean = false,
    onClick: () -> Unit,
) {
    val isConnected = connectionState is ConnectionState.Connected
    val isConnecting = isPreparing || connectionState is ConnectionState.Connecting

    val targetColor = when {
        blocked -> VpnRed
        isConnected -> VpnGreen
        isConnecting -> VpnOrange
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    val backgroundColor by animateColorAsState(
        targetValue = targetColor,
        animationSpec = tween(400),
        label = "bg",
    )
    val iconColor = when {
        blocked -> MaterialTheme.colorScheme.surface
        isConnected || isConnecting -> MaterialTheme.colorScheme.surface
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val scale by animateFloatAsState(
        targetValue = if (isConnecting) 0.95f else 1f,
        animationSpec = tween(300),
        label = "scale",
    )

    val interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val rippleIndication = androidx.compose.material3.ripple(
        color = MaterialTheme.colorScheme.onSurface,
    )
    // New Year: on connecting, the button is a full moon for a moment, Santa's
    // sleigh flying across it.
    val moon = com.tobevpn.app.newyear.rememberMoonMoment(isConnected)
    // And on turning off: the button falls asleep (a moon in a nightcap, "z"s).
    val sleep = com.tobevpn.app.newyear.rememberSleepMoment(
        connected = isConnected,
        disconnected = !isPreparing && connectionState is ConnectionState.Disconnected,
    )
    val buttonSize = when {
        enlarged -> 288.dp
        medium -> 264.dp
        // Phones: a larger button, the screen has room for it.
        else -> 212.dp
    }
    val iconSize = when {
        enlarged -> 102.4.dp
        medium -> 94.dp
        else -> 76.dp
    }
    Box(
        modifier = Modifier
            .size(buttonSize)
            .snowDome { scale }
            .scale(scale)
            .newYearOutfit()
            .clip(CircleShape)
            .background(backgroundColor)
            .clickable(
                interactionSource = interactionSource,
                indication = rippleIndication,
                onClick = {
                    // Turning on or off jolts the button: its snow flies off.
                    com.tobevpn.app.newyear.SnowJolt.button()
                    onClick()
                },
            )
            .moonMoment(moon)
            .sleepMoment(sleep),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Default.PowerSettingsNew,
            contentDescription = when {
                blocked -> "Blocked"
                isConnecting -> "Cancel connection"
                isConnected -> "Disconnect"
                else -> "Connect"
            },
            tint = iconColor,
            modifier = Modifier.size(iconSize),
        )
    }
}

@Composable
private fun StatusText(
    connectionState: ConnectionState,
    isPreparing: Boolean = false,
    suppressError: Boolean = false,
    reminder: String? = null,
    enlarged: Boolean = false,
    medium: Boolean = false,
    routerVpn: com.tobevpn.app.router.RouterRepository.Protection? = null,
    onRouterTurnOff: () -> Unit = {},
) {
    val disconnected = stringResource(R.string.state_disconnected)
    // Off in the app but sent through the VPN by the home router: said so,
    // in the "on" colour, rather than "Disconnected" (as on PC).
    val routerOnly = routerVpn != null && !isPreparing &&
        (connectionState is ConnectionState.Disconnected || connectionState is ConnectionState.Error)
    val routerText = listOfNotNull(stringResource(R.string.state_router_vpn), routerVpn?.serverName).joinToString(" · ")
    // Connection errors win over the ambient reminder — once the user has
    // hit Connect, the actual error text is more useful than a generic
    // "pick at least one app" hint. When there's no error, show the
    // reminder instead (rendered with the same red ErrorCard so the
    // visual weight matches). The reminder vanishes the moment its
    // condition flips (mode flipped to Off, or user picked an app).
    val errorMessage = if (isPreparing) {
        null
    } else {
        (connectionState as? ConnectionState.Error)
            ?.takeUnless { suppressError }
            ?.message
            ?: reminder
    }
    if (errorMessage != null) {
        ErrorCard(message = errorMessage)
        return
    }
    val (text, color) = if (isPreparing) {
        stringResource(R.string.state_connecting) to VpnOrange
    } else {
        when (connectionState) {
            is ConnectionState.Disconnected -> if (routerOnly) routerText to VpnGreen else disconnected to MaterialTheme.colorScheme.onSurfaceVariant
            is ConnectionState.Connecting -> stringResource(R.string.state_connecting) to VpnOrange
            is ConnectionState.Connected -> stringResource(R.string.state_connected) to VpnGreen
            is ConnectionState.Error -> if (routerOnly) routerText to VpnGreen else disconnected to MaterialTheme.colorScheme.onSurfaceVariant
        }
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Text(
        text = text,
        style = fixedLayoutTextStyle(
            if (enlarged) {
                MaterialTheme.typography.displaySmall.copy(
                    fontSize = 35.2.sp,
                    lineHeight = 44.8.sp,
                )
            } else if (medium) {
                MaterialTheme.typography.titleLarge.copy(
                    fontSize = 26.sp,
                    lineHeight = 32.sp,
                )
            } else {
                MaterialTheme.typography.titleLarge
            },
        ),
        fontWeight = FontWeight.SemiBold,
        color = color,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
    )
    // Connected in the app as well: the app's tunnel is not needed at home.
    AnimatedVisibility(
        visible = routerVpn != null && connectionState is ConnectionState.Connected && !isPreparing,
        enter = fadeIn(tween(320)) + expandVertically(tween(320)),
        exit = fadeOut(tween(220)) + shrinkVertically(tween(220)),
    ) {
        RouterVpnHint(serverName = routerVpn?.serverName, onTurnOff = onRouterTurnOff)
    }
    }
}

/** The home router already sends this phone through the VPN, with a way to turn the app's off. */
@Composable
private fun RouterVpnHint(serverName: String?, onTurnOff: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .padding(top = 14.dp)
            .widthIn(max = 420.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(VpnGreen.copy(alpha = 0.12f))
            .padding(start = 14.dp, top = 10.dp, bottom = 10.dp, end = 8.dp),
    ) {
        Text(
            if (serverName != null) {
                stringResource(R.string.home_router_vpn_hint, serverName)
            } else {
                stringResource(R.string.home_router_vpn_hint_plain)
            },
            style = fixedLayoutTextStyle(MaterialTheme.typography.bodySmall),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = onTurnOff) { Text(stringResource(R.string.home_router_vpn_turn_off)) }
    }
}

@Composable
private fun ErrorCard(message: String) {
    val isDark = androidx.compose.foundation.isSystemInDarkTheme()
    // Soft red wash that matches the rest of the card-based brand
    // styling on Home — full-bleed VpnRed text was visually shouting
    // against the otherwise-grey palette. Card height shrinks to the
    // wrap-content of the message so a single-line warning doesn't
    // leave a tall empty box.
    val container = if (isDark) Color(0xFF3A1F22) else Color(0xFFFDECEE)
    val border = if (isDark) Color(0xFF6B2A2F) else Color(0xFFF3C4CA)
    val accent = VpnRed
    val onSurfaceStrong = if (isDark) MaterialTheme.colorScheme.onSurface else Color(0xFF2D2F37)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = container),
        border = androidx.compose.foundation.BorderStroke(1.dp, border),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.ErrorOutline,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = message,
                style = fixedLayoutTextStyle(MaterialTheme.typography.bodyMedium),
                color = onSurfaceStrong,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun SubscriptionReminderBanner(
    auth: AuthState.Authenticated,
    snoozedUntilMillis: Long,
    snoozedForExpiryMillis: Long?,
    onRenew: () -> Unit,
    onSnooze: () -> Unit,
) {
    val dayMs = 86_400_000L
    val expiresAt = auth.planExpiresAt

    val title: String? = when {
        auth.plan == UserPlan.EXPIRED -> {
            stringResource(R.string.subscription_expired_title)
        }
        (auth.plan == UserPlan.PAID || auth.plan == UserPlan.ADMIN) && expiresAt != null -> {
            val msLeft = subscriptionExpiryMillisLeft(expiresAt)
            if (msLeft in 0..(3 * dayMs)) {
                val daysLeft = ceil(msLeft.toDouble() / dayMs).toInt()
                if (daysLeft <= 0) stringResource(R.string.subscription_expiry_today)
                else pluralStringResource(
                    R.plurals.subscription_expiring_title, daysLeft, daysLeft,
                )
            } else null
        }
        else -> null
    }

    if (title == null) return

    var snoozeClockMillis by remember(
        snoozedUntilMillis,
        snoozedForExpiryMillis,
        expiresAt,
    ) {
        mutableStateOf(System.currentTimeMillis())
    }
    LaunchedEffect(snoozedUntilMillis, snoozedForExpiryMillis, expiresAt) {
        val nowMillis = System.currentTimeMillis()
        snoozeClockMillis = nowMillis
        if (
            isSubscriptionReminderSnoozed(
                snoozedUntilMillis = snoozedUntilMillis,
                snoozedForExpiryMillis = snoozedForExpiryMillis,
                currentExpiryMillis = expiresAt,
                nowMillis = nowMillis,
            )
        ) {
            kotlinx.coroutines.delay((snoozedUntilMillis - nowMillis).coerceAtLeast(1L))
            snoozeClockMillis = System.currentTimeMillis()
        }
    }
    val persistentlySnoozed = isSubscriptionReminderSnoozed(
        snoozedUntilMillis = snoozedUntilMillis,
        snoozedForExpiryMillis = snoozedForExpiryMillis,
        currentExpiryMillis = expiresAt,
        nowMillis = snoozeClockMillis,
    )
    // Hide immediately while the DataStore write is still completing.
    var dismissedLocally by remember(auth.plan, expiresAt) { mutableStateOf(false) }
    if (persistentlySnoozed || dismissedLocally) return

    val dark = androidx.compose.foundation.isSystemInDarkTheme()
    // This banner is shown only in the critical final 72 hours (or after
    // expiry), so it must match the red date/gradient state. Orange remains
    // reserved for the earlier 3-to-7-day warning period, which has no banner.
    val accent = VpnRed
    val cardColor = if (dark) Color(0xFF2A1A1A) else Color(0xFFFFEBEE)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = cardColor),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = accent,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.subscription_renew_reminder_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = onRenew,
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp),
                    shape = RoundedCornerShape(13.dp),
                    colors = if (dark) {
                        ButtonDefaults.buttonColors()
                    } else {
                        ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF3F3F3F),
                            contentColor = Color.White,
                        )
                    },
                ) {
                    Text(stringResource(R.string.subscription_renew_action))
                }
                Spacer(modifier = Modifier.width(8.dp))
                TextButton(
                    onClick = {
                        dismissedLocally = true
                        onSnooze()
                    },
                    modifier = Modifier.height(46.dp),
                    shape = RoundedCornerShape(13.dp),
                    colors = if (dark) {
                        ButtonDefaults.textButtonColors(contentColor = Color.White)
                    } else {
                        ButtonDefaults.textButtonColors(contentColor = Color.Black)
                    },
                ) {
                    Text(stringResource(R.string.update_banner_later))
                }
            }
        }
    }
}

@Composable
private fun LimitExhaustedCard(onLoginClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.error.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(30.dp),
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.limit_exhausted_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onErrorContainer,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.limit_exhausted_description),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f),
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = onLoginClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp),
            ) {
                Text(
                    text = stringResource(R.string.login_action),
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
private fun ServerSelectorCard(
    server: Server?,
    onClick: () -> Unit,
    isAuthenticated: Boolean,
    automatic: Boolean,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Country flag
            Text(
                text = if (server != null) countryFlagForUi(server.country, server.name) else "\uD83C\uDF10",
                style = fixedLayoutTextStyle(TextStyle(fontSize = 32.sp)),
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = server?.let { serverDisplayName(it.name, it.country) }
                        ?: stringResource(R.string.server_choose),
                    style = fixedLayoutTextStyle(MaterialTheme.typography.titleMedium),
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    color = if (androidx.compose.foundation.isSystemInDarkTheme()) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        Color.Black
                    },
                )
                if (server != null) {
                    if (!server.isSelectable) {
                        Text(
                            text = stringResource(R.string.server_unavailable),
                            style = fixedLayoutTextStyle(MaterialTheme.typography.bodySmall),
                            color = VpnRed,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    } else {
                        Text(
                            text = if (automatic) {
                                stringResource(R.string.server_auto_selected)
                            } else {
                                countryName(serverCountryCodeForUi(server.country, server.name))
                            },
                            style = fixedLayoutTextStyle(MaterialTheme.typography.bodySmall),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            // Ping
            if (server != null && server.ping > 0) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${server.ping}",
                        style = fixedLayoutTextStyle(MaterialTheme.typography.titleMedium),
                        fontWeight = FontWeight.Bold,
                        color = pingColor(server.ping),
                    )
                    Text(
                        text = "ms",
                        style = fixedLayoutTextStyle(MaterialTheme.typography.labelSmall),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
            } else if (server != null && server.ping < 0) {
                Text(
                    text = stringResource(R.string.server_unavailable),
                    style = fixedLayoutTextStyle(MaterialTheme.typography.labelSmall),
                    color = VpnRed,
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Select server",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun TrafficCard(
    sessionBytes: Long,
    sessionTime: Long,
    onStatsClick: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .clickable(onClick = onStatsClick),
        shape = RoundedCornerShape(16.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.current_session),
                    style = fixedLayoutTextStyle(MaterialTheme.typography.titleSmall),
                    fontWeight = FontWeight.SemiBold,
                    color = if (androidx.compose.foundation.isSystemInDarkTheme()) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        Color.Black
                    },
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = stringResource(R.string.detailed_stats),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                StatItem(
                    label = stringResource(R.string.traffic),
                    value = formatBytes(sessionBytes),
                    modifier = Modifier.weight(1f),
                )
                StatItem(
                    label = stringResource(R.string.time),
                    value = formatTime(sessionTime),
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun StatItem(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = value,
            style = fixedLayoutTextStyle(MaterialTheme.typography.titleMedium),
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = label,
            style = fixedLayoutTextStyle(MaterialTheme.typography.labelSmall),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SubscriptionUsageSummary(
    usageInfo: UsageInfo,
    modifier: Modifier = Modifier,
) {
    if (usageInfo.bytesLimit <= 0L) return

    val useLargeTabletLayout = isLargeTabletLayout()
    val progress = usageInfo.trafficProgress
    val minimumUsageFontSize = fixedLayoutTextStyle(
        TextStyle(fontSize = 11.sp),
    ).fontSize
    val maximumUsageFontSize = fixedLayoutTextStyle(
        TextStyle(fontSize = 13.sp),
    ).fontSize
    // The bar is as long as the usage figures above it (measured after the
    // font is fitted), not as wide as the column.
    var usageTextWidthPx by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    Column(
        modifier = modifier
            // Sized by the caller's weight; capped so the bar stays compact
            // on wide cards.
            .widthIn(max = if (useLargeTabletLayout) 280.dp else 240.dp)
            .padding(start = 12.dp, end = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "${formatBytes(usageInfo.bytesUsed)} / ${formatBytes(usageInfo.bytesLimit)}",
            style = fixedLayoutTextStyle(MaterialTheme.typography.titleSmall),
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            softWrap = false,
            autoSize = TextAutoSize.StepBased(
                minFontSize = minimumUsageFontSize,
                maxFontSize = maximumUsageFontSize,
            ),
            onTextLayout = { layout ->
                if (layout.lineCount > 0) {
                    usageTextWidthPx = (layout.getLineRight(0) - layout.getLineLeft(0)).roundToInt()
                }
            },
        )
        Spacer(modifier = Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .then(
                    if (usageTextWidthPx > 0) {
                        Modifier.width(with(density) { usageTextWidthPx.toDp() })
                    } else {
                        Modifier.fillMaxWidth()
                    },
                )
                .height(9.dp)
                .clip(RoundedCornerShape(99.dp)),
            color = progressColor(progress),
            // The card's own colour hid the track; a translucent one shows
            // where the limit ends, as on the desktop.
            trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
            // A solid bar like the desktop one: no Material 3 gap between
            // fill and track and no stop dot at the end.
            strokeCap = StrokeCap.Round,
            gapSize = 0.dp,
            drawStopIndicator = {},
        )
        // Under the bar: when the limit renews; in red once it is used up
        // (desktop HomeScreen).
        val resetAt = LocalTrafficResetAt.current
        val reset = trafficResetText(
            LocalContext.current,
            resetAt,
            usageInfo.bytesLimit,
            now = rememberResetClock(resetAt),
        )
        val exhausted = usageInfo.bytesUsed >= usageInfo.bytesLimit
        val note = when {
            exhausted && reset != null -> stringResource(R.string.traffic_exhausted_reset, reset.whenText)
            exhausted -> stringResource(R.string.traffic_exhausted)
            reset != null -> stringResource(R.string.traffic_reset_short, reset.whenText)
            else -> null
        }
        if (note != null) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = note,
                // labelSmall's letter spacing pushed "Сброс трафика 03.11.2026"
                // onto two lines; the red "used up" note may still wrap.
                style = fixedLayoutTextStyle(
                    MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.sp),
                ),
                fontWeight = if (exhausted) FontWeight.SemiBold else FontWeight.Normal,
                color = if (exhausted) VpnRed else MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = if (exhausted) 2 else 1,
                softWrap = exhausted,
                overflow = TextOverflow.Ellipsis,
                // Shrinks to fit the column, like the usage figures above.
                autoSize = if (exhausted) null else TextAutoSize.StepBased(
                    minFontSize = minimumUsageFontSize * 0.85f,
                    maxFontSize = minimumUsageFontSize,
                ),
            )
        }
    }
}

@Composable
private fun PlanCard(
    auth: AuthState.Authenticated,
    usageInfo: UsageInfo,
    onClick: () -> Unit,
) {
    val serverPlanName = auth.planDisplayName?.takeIf {
        it.isNotBlank() && auth.plan != UserPlan.EXPIRED
    }
    val planLabel = when (auth.plan) {
        UserPlan.ADMIN, UserPlan.PAID ->
            serverPlanName ?: stringResource(R.string.plan_unknown_name)
        UserPlan.EXPIRED -> stringResource(R.string.plan_expired)
        UserPlan.FREE_TRIAL -> serverPlanName ?: stringResource(R.string.plan_free)
    }
    val planColor = when (auth.plan) {
        UserPlan.ADMIN, UserPlan.PAID -> VpnGreen
        UserPlan.EXPIRED -> VpnRed
        UserPlan.FREE_TRIAL -> VpnOrange
    }
    val expiresAt = auth.planExpiresAt.takeIf {
        auth.plan == UserPlan.ADMIN || auth.plan == UserPlan.PAID
    }
    val expiresDate = expiresAt?.let(::formatDate)
    val expiresText = when {
        expiresDate != null -> stringResource(R.string.plan_until, expiresDate)
        auth.plan == UserPlan.EXPIRED -> stringResource(R.string.plan_renew)
        else -> ""
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.subscription),
                    style = fixedLayoutTextStyle(MaterialTheme.typography.labelSmall),
                    color = if (androidx.compose.foundation.isSystemInDarkTheme()) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        Color.Black
                    },
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = withSmallerEmoji(planLabel),
                    style = fixedLayoutTextStyle(MaterialTheme.typography.titleMedium),
                    fontWeight = FontWeight.Bold,
                    color = planColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    softWrap = false,
                )
                if (expiresText.isNotEmpty()) {
                    val displayedExpiresText = if (expiresAt != null && expiresDate != null) {
                        textWithAccentedDate(
                            text = expiresText,
                            date = expiresDate,
                            dateColor = subscriptionExpiryDateColor(expiresAt),
                        )
                    } else {
                        AnnotatedString(expiresText)
                    }
                    Text(
                        text = displayedExpiresText,
                        style = fixedLayoutTextStyle(MaterialTheme.typography.bodySmall),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            // 48% of the card instead of a fixed width, so the figures and
            // the reset line grow with the interface scale.
            SubscriptionUsageSummary(
                usageInfo = usageInfo,
                modifier = Modifier.weight(USAGE_SUMMARY_WEIGHT),
            )
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun BlockedSubscriptionCard(onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Outlined.ErrorOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.subscription),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                )
                Text(
                    text = stringResource(R.string.error_usage_blocked),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                )
            }
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onErrorContainer,
            )
        }
    }
}

/** How long Home is on screen after the splash before the Keenetic offer. */
private const val KEENETIC_OFFER_DELAY_MS = 700L

@Composable
private fun BlockedDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val link = stringResource(R.string.block_appeal_link)
    val isDark = androidx.compose.foundation.isSystemInDarkTheme()
    val buttonTextColor = if (isDark) MaterialTheme.colorScheme.onSurface else Color.Black
    AppAlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Outlined.ErrorOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(36.dp),
            )
        },
        title = {
            Text(
                text = stringResource(R.string.error_usage_blocked),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        text = {
            Text(
                text = stringResource(R.string.block_appeal_message),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(onClick = {
                onDismiss()
                // Support in Telegram, straight into the app (tg://).
                com.tobevpn.app.util.TelegramDeepLinks.open(context, link)
            }) {
                Text(
                    stringResource(R.string.block_appeal_button),
                    color = buttonTextColor,
                )
            }
        },
    )
}

@Composable
internal fun DirectDownloadUpdateRequiredDialog(onQuit: () -> Unit) {
    val isDark = androidx.compose.foundation.isSystemInDarkTheme()
    val buttonTextColor = if (isDark) MaterialTheme.colorScheme.onSurface else Color.Black
    val updateViewModel = com.tobevpn.app.update.rememberAppUpdateViewModel()
    val updateState by updateViewModel.state.collectAsStateWithLifecycle()
    val manualCheckInFlight by updateViewModel.manualCheckInFlight.collectAsStateWithLifecycle()

    val title: String
    val message: String
    val confirmText: String
    val confirmAction: () -> Unit

    when (val s = updateState) {
        is com.tobevpn.app.update.UpdateUiState.Downloading -> {
            title = stringResource(R.string.update_banner_downloading_title, s.info.versionName)
            val downloadedMb = String.format("%.1f", s.downloadedBytes / (1024.0 * 1024.0))
            val totalMb = if (s.totalBytes > 0)
                String.format("%.1f", s.totalBytes / (1024.0 * 1024.0))
            else null
            message = if (totalMb != null) "$downloadedMb МБ / $totalMb МБ" else "$downloadedMb МБ"
            confirmText = ""
            confirmAction = {}
        }
        is com.tobevpn.app.update.UpdateUiState.ReadyToInstall -> {
            title = stringResource(R.string.update_banner_ready_title, s.info.versionName)
            message = stringResource(R.string.update_banner_install)
            confirmText = stringResource(R.string.update_banner_install)
            confirmAction = {
                try {
                    val contentUri = updateViewModel.installer.resolveContentUri(s.localUri)
                    updateViewModel.installer.install(contentUri)
                } catch (_: android.content.ActivityNotFoundException) {
                }
            }
        }
        is com.tobevpn.app.update.UpdateUiState.Failed -> {
            title = stringResource(R.string.update_banner_failed_title)
            message = s.reason.take(200)
            confirmText = stringResource(R.string.update_banner_retry)
            confirmAction = { updateViewModel.retry() }
        }
        is com.tobevpn.app.update.UpdateUiState.Available -> {
            title = stringResource(R.string.update_required_title)
            message = stringResource(R.string.update_required_message)
            confirmText = stringResource(R.string.update_required_button)
            confirmAction = { updateViewModel.startDownload() }
        }
        com.tobevpn.app.update.UpdateUiState.Idle -> {
            title = stringResource(R.string.update_required_title)
            message = stringResource(R.string.update_required_message)
            confirmText = stringResource(R.string.update_required_button)
            confirmAction = { updateViewModel.forceCheck() }
        }
    }

    val showProgress = updateState is com.tobevpn.app.update.UpdateUiState.Downloading

    AppAlertDialog(
        onDismissRequest = {},
        icon = {
            Icon(
                imageVector = Icons.Outlined.SystemUpdateAlt,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp),
            )
        },
        title = {
            Text(
                text = title,
                style = fixedLayoutTextStyle(MaterialTheme.typography.headlineSmall),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (showProgress) {
                    val downloading = updateState as com.tobevpn.app.update.UpdateUiState.Downloading
                    val trackColour = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.18f)
                    if (downloading.totalBytes > 0L) {
                        val target = (downloading.downloadedBytes.toDouble() / downloading.totalBytes.toDouble())
                            .coerceIn(0.0, 1.0)
                            .toFloat()
                        val animated by animateFloatAsState(
                            targetValue = target,
                            animationSpec = tween(durationMillis = 400, easing = androidx.compose.animation.core.LinearEasing),
                            label = "blockedUpdateProgress",
                        )
                        androidx.compose.material3.LinearProgressIndicator(
                            progress = { animated },
                            color = com.tobevpn.app.presentation.theme.VpnGreen,
                            trackColor = trackColour,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp)
                                .height(4.dp),
                        )
                    } else {
                        androidx.compose.material3.LinearProgressIndicator(
                            color = com.tobevpn.app.presentation.theme.VpnGreen,
                            trackColor = trackColour,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp)
                                .height(4.dp),
                        )
                    }
                }
                Text(
                    text = message,
                    style = fixedLayoutTextStyle(MaterialTheme.typography.bodyMedium),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            if (confirmText.isNotEmpty()) {
                TextButton(
                    onClick = confirmAction,
                    enabled = !manualCheckInFlight,
                ) {
                    Text(
                        text = confirmText,
                        style = fixedLayoutTextStyle(MaterialTheme.typography.labelLarge),
                        color = buttonTextColor,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onQuit) {
                Text(
                    text = stringResource(R.string.update_required_quit),
                    style = fixedLayoutTextStyle(MaterialTheme.typography.labelLarge),
                    color = buttonTextColor,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SubscriptionBottomSheet(
    authState: AuthState,
    trafficResetAt: Long?,
    rubToUsdRate: Double?,
    purchasePlans: com.tobevpn.app.data.remote.dto.PurchasePlansDto?,
    purchasePlansFromCache: Boolean,
    purchasePlansLoading: Boolean,
    purchasePlansLoaded: Boolean,
    currentLimits: CurrentPlanLimits?,
    initiallySelectCurrentTariff: Boolean,
    externalPurchasesEnabled: Boolean,
    onLoadPurchasePlans: () -> Unit,
    onOpenPurchaseUrl: (String?) -> Unit,
    onDismiss: () -> Unit,
    onNavigateToAuth: () -> Unit,
) {
    val context = LocalContext.current
    val isDarkTheme = LocalAppDarkTheme.current
    // Drawn inside the main screen, not in a window of its own: it slides in
    // and out slowly and evenly, like the devices sheet.
    val sheetState = rememberInLayoutSheetState()
    // Plans and limits that arrive while the sheet slides are applied once
    // it stands still: rebuilding the plans mid-motion made it stutter.
    val held = sheetState.heldWhileMoving(
        SubscriptionSheetInputs(
            authState, trafficResetAt, rubToUsdRate, purchasePlans,
            purchasePlansFromCache, purchasePlansLoading, purchasePlansLoaded, currentLimits,
        ),
    )
    @Suppress("NAME_SHADOWING") val authState = held.authState
    @Suppress("NAME_SHADOWING") val trafficResetAt = held.trafficResetAt
    @Suppress("NAME_SHADOWING") val rubToUsdRate = held.rubToUsdRate
    @Suppress("NAME_SHADOWING") val purchasePlans = held.purchasePlans
    @Suppress("NAME_SHADOWING") val purchasePlansFromCache = held.purchasePlansFromCache
    @Suppress("NAME_SHADOWING") val purchasePlansLoading = held.purchasePlansLoading
    @Suppress("NAME_SHADOWING") val purchasePlansLoaded = held.purchasePlansLoaded
    @Suppress("NAME_SHADOWING") val currentLimits = held.currentLimits
    val hostViewHeightPx = LocalView.current.height
    val baseDensity = LocalAppBaseDensity.current ?: LocalDensity.current
    val interfaceScale = LocalAppInterfaceScale.current
    val fallbackWindowHeightPx = with(baseDensity) {
        LocalConfiguration.current.screenHeightDp.dp.toPx()
    }
    val windowHeightPx = hostViewHeightPx
        .takeIf { it > 0 }
        ?.toFloat()
        ?: fallbackWindowHeightPx
    val targetSheetHeightPx = windowHeightPx * APP_MODAL_SHEET_HEIGHT_FRACTION
    val scaledDragHandleHeightPx = with(baseDensity) {
        (APP_MODAL_SHEET_DRAG_HANDLE_HEIGHT * interfaceScale).toPx()
    }

    // Fetch when the sheet appears and again after returning from Telegram,
    // where the user may have activated a promo code.
    LifecycleResumeEffect(authState) {
        if (authState is AuthState.Authenticated) {
            onLoadPurchasePlans()
        }
        onPauseOrDispose {}
    }

    // The content moves with the sheet as one piece: its own fade and
    // offset made a second motion after the sheet had nearly stopped.

    InLayoutBottomSheet(
        state = sheetState,
        onDismiss = onDismiss,
        // A large tablet: the sheet itself narrower, in the middle of the screen.
        modifier = if (isLargeTabletLayout()) Modifier.widthIn(max = 820.dp) else Modifier,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = {
            AppScaledContent {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    androidx.compose.material3.BottomSheetDefaults.DragHandle()
                }
            }
        },
        // Pure white sheet on light theme so it reads as a clean modal
        // surface against the off-white app background. Dark theme keeps
        // the M3 default surfaceContainerLow.
        containerColor = if (isDarkTheme) {
            androidx.compose.material3.BottomSheetDefaults.ContainerColor
        } else {
            Color.White
        },
    ) {
        val modalDensity = LocalDensity.current
        val sheetBodyHeight = with(modalDensity) {
            (targetSheetHeightPx - scaledDragHandleHeightPx)
                .coerceAtLeast(1f)
                .toDp()
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = sheetBodyHeight),
        ) {
            AppScaledContent {
                Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 24.dp)
                            .padding(
                                bottom = if (externalPurchasesEnabled) 20.dp else 8.dp,
                            ),
                    ) {
            // Header
            Text(
                text = stringResource(R.string.subscription),
                style = fixedLayoutTextStyle(MaterialTheme.typography.headlineSmall),
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 16.dp),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )

            // Current plan info
            val quotaMonth = stringResource(R.string.plan_quota_month)
            val unknownPlanData = stringResource(R.string.plan_unknown_name)
            val unlimitedTrafficText = stringResource(R.string.plan_unlimited_traffic)
            val unknownDevicesText = stringResource(R.string.plan_devices_unknown)
            val trafficLimitBytes = currentLimits?.trafficLimitBytes
            val currentDeviceLimit = currentLimits?.deviceLimit
            val trafficGb: Int? = trafficLimitBytes
                ?.takeIf { it > 0 }
                ?.let { (it / (1024L * 1024L * 1024L)).toInt() }
            val deviceLimit: Int? = currentDeviceLimit?.takeIf { it > 0 }
            val showLimits = authState is AuthState.Authenticated &&
                (authState.plan == UserPlan.PAID || authState.plan == UserPlan.ADMIN)
            val limitsLoading = showLimits &&
                currentLimits == null &&
                (purchasePlansLoading || !purchasePlansLoaded)
            SubscriptionCurrentPlanCard(
                authState = authState,
                trafficLimitBytes = trafficLimitBytes,
                deviceLimit = currentDeviceLimit,
                limitsLoading = limitsLoading,
                trafficResetAt = trafficResetAt,
            )

            if (authState is AuthState.Anonymous) {
                // Anonymous users see only their current plan and a sign-in
                // action: tariffs and prices make sense only for an account.
                Spacer(modifier = Modifier.height(20.dp))
                Button(
                    onClick = {
                        onDismiss()
                        onNavigateToAuth()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(14.dp),
                    // Match the "Купить" / "Сканировать QR" CTA family.
                    colors = if (isDarkTheme) {
                        androidx.compose.material3.ButtonDefaults.buttonColors()
                    } else {
                        androidx.compose.material3.ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF3F3F3F),
                            contentColor = Color.White,
                        )
                    },
                ) {
                    SubscriptionActionText(stringResource(R.string.subscription_sign_in_action))
                }
            } else {
            Spacer(modifier = Modifier.height(20.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(20.dp))

            // Available plans
            Text(
                text = stringResource(R.string.available_plans),
                style = fixedLayoutTextStyle(MaterialTheme.typography.titleMedium),
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(bottom = 12.dp),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )

            data class PlanInfo(
                val key: String,
                val title: String,
                val priceDisplay: String,
                val description: String,
                val botPaymentUrl: String? = null,
                val originalPriceDisplay: String? = null,
                val discountPercent: Int = 0,
            )
            data class TariffInfo(
                val key: String,
                val title: String,
                val periods: List<PlanInfo>,
            )

            val isRussian = LocalConfiguration.current.locales[0].language == "ru"

            // Build the per-row description ("200 ГБ / месяц · до 5 устройств") from each
            // backend plan, falling back to an explicit unknown quota when the data is missing.
            @Composable
            fun planDescription(sourcePlanForDesc: PurchasePlanDto?): String {
                if (purchasePlansFromCache) return "$quotaMonth \u00B7 $unknownDevicesText"
                val trafficGb = sourcePlanForDesc?.trafficLimit?.toInt()
                val deviceLimit = sourcePlanForDesc?.deviceLimit
                val trafficPart = when {
                    trafficGb == null -> quotaMonth
                    trafficGb <= 0 -> unlimitedTrafficText
                    else -> stringResource(R.string.plan_traffic_month_fmt, trafficGb)
                }
                val devicePart = deviceLimit
                    ?.takeIf { it > 0 }
                    ?.let { stringResource(R.string.plan_devices_fmt, it) }
                    ?: unknownDevicesText
                return "$trafficPart \u00B7 $devicePart"
            }

            fun formatRubAmount(amount: String): String {
                val value = amount.toDoubleOrNull() ?: return "$amount\u20BD"
                val intPart = value.toInt()
                val formatted = if (intPart >= 1000) "%,d".format(intPart).replace(',', ' ') else intPart.toString()
                return "$formatted\u20BD"
            }

            fun formatUsdAmount(amount: String): String {
                val value = amount.toDoubleOrNull() ?: return "$$amount"
                return "$%.2f".format(value)
            }

            fun formatXtrAmount(amount: String): String {
                val value = amount.toDoubleOrNull() ?: return "$amount \u2B50"
                return "${value.toInt()} \u2B50"
            }

            data class DurationPriceDisplay(
                val finalPrice: String,
                val originalPrice: String? = null,
                val discountPercent: Int = 0,
            )

            fun formatAmount(currency: String, amount: String): String {
                return when (currency.uppercase()) {
                    "RUB" -> {
                        if (!isRussian) {
                            val rubValue = amount.toDoubleOrNull()
                            if (rubValue != null && rubToUsdRate != null) {
                                "$%.2f".format(rubValue * rubToUsdRate)
                            } else {
                                formatRubAmount(amount)
                            }
                        } else {
                            formatRubAmount(amount)
                        }
                    }
                    "USD" -> formatUsdAmount(amount)
                    "XTR" -> formatXtrAmount(amount)
                    else -> "$amount $currency".trim()
                }
            }

            // Prefer final_amount calculated by Remnashop. The legacy prices[]
            // value is used only when payment_methods[] is unavailable.
            fun formatDurationPrice(
                duration: com.tobevpn.app.data.remote.dto.PurchaseDurationDto,
                planDurations: List<com.tobevpn.app.data.remote.dto.PurchaseDurationDto>,
            ): DurationPriceDisplay {
                if (purchasePlansFromCache) {
                    return DurationPriceDisplay(finalPrice = unknownPlanData)
                }
                val preferredCurrencies = if (isRussian) {
                    listOf("RUB", "USD", "XTR")
                } else {
                    listOf("USD", "RUB", "XTR")
                }
                val resolved = resolvePurchasePrice(duration, preferredCurrencies, planDurations)
                    ?: return DurationPriceDisplay(finalPrice = unknownPlanData)
                val hasDiscount = resolved.hasDiscount
                return DurationPriceDisplay(
                    finalPrice = formatAmount(resolved.currency, resolved.finalAmount),
                    originalPrice = resolved.originalAmount
                        .takeIf { hasDiscount }
                        ?.let { formatAmount(resolved.currency, it) },
                    discountPercent = resolved.discountPercent.takeIf { hasDiscount } ?: 0,
                )
            }

            // Map server-side `days` to the deeplink key / localized title resource.
            fun planKey(days: Int): String = when (days) {
                1 -> "day"
                7 -> "week"
                30 -> "month"
                90 -> "3month"
                365 -> "year"
                else -> "d$days"
            }

            val planDayTitle = stringResource(R.string.plan_day)
            val planWeekTitle = stringResource(R.string.plan_week)
            val planMonthTitle = stringResource(R.string.plan_month)
            val planThreeMonthTitle = stringResource(R.string.plan_3month)
            val planYearTitle = stringResource(R.string.plan_year)
            fun planTitle(days: Int): String = when (days) {
                1 -> planDayTitle
                7 -> planWeekTitle
                30 -> planMonthTitle
                90 -> planThreeMonthTitle
                365 -> planYearTitle
                else -> "$days"
            }

            val sourcePlans = purchasePlans?.plans
                ?.filter { it.durations.orEmpty().any { d -> d.days > 0 } }
                ?.sortedWith(compareBy<PurchasePlanDto> { it.orderIndex }.thenBy { it.name })
                ?: emptyList()
            val hasServerPlans = sourcePlans.isNotEmpty()
            val currentPlanDisplayName = (authState as? AuthState.Authenticated)
                ?.planDisplayName
            val preferredTariffKey = initialPurchasePlanTabKey(
                plans = sourcePlans,
                currentPlanDisplayName = currentPlanDisplayName,
                selectCurrentPlan = initiallySelectCurrentTariff,
            )

            val plansLoading = authState is AuthState.Authenticated &&
                !hasServerPlans &&
                (purchasePlansLoading || !purchasePlansLoaded)
            val tariffs: List<TariffInfo> = when {
                hasServerPlans -> {
                    sourcePlans.map { sourcePlan ->
                        val description = planDescription(sourcePlan)
                        TariffInfo(
                            key = sourcePlan.id.toString(),
                            title = sourcePlan.name,
                            periods = sourcePlan.durations.orEmpty()
                                .filter { it.days > 0 }
                                .sortedBy { it.orderIndex }
                                .map { d ->
                                    val displayedPrice = formatDurationPrice(
                                        d,
                                        sourcePlan.durations.orEmpty(),
                                    )
                                    PlanInfo(
                                        key = "${sourcePlan.id}:${planKey(d.days)}",
                                        title = planTitle(d.days),
                                        priceDisplay = displayedPrice.finalPrice,
                                        description = description,
                                        botPaymentUrl = d.botPaymentUrl.takeUnless {
                                            purchasePlansFromCache || !externalPurchasesEnabled
                                        },
                                        originalPriceDisplay = displayedPrice.originalPrice,
                                        discountPercent = displayedPrice.discountPercent,
                                    )
                                },
                        )
                    }
                }
                plansLoading -> emptyList()
                else -> {
                    // Last-resort shape for first launch with no cached tariff structure.
                    // Real prices, limits and payment links are intentionally hidden.
                    val description = planDescription(null)
                    listOf(
                        TariffInfo(
                            key = "fallback",
                            title = unknownPlanData,
                            periods = listOf(
                                PlanInfo("day", stringResource(R.string.plan_day), unknownPlanData, description),
                                PlanInfo("week", stringResource(R.string.plan_week), unknownPlanData, description),
                                PlanInfo("month", stringResource(R.string.plan_month), unknownPlanData, description),
                                PlanInfo("3month", stringResource(R.string.plan_3month), unknownPlanData, description),
                                PlanInfo("year", stringResource(R.string.plan_year), unknownPlanData, description),
                            ),
                        ),
                    )
                }
            }

            if (plansLoading) {
                LoadingBlock(text = stringResource(R.string.plans_loading))
            } else {
                val effectiveDiscountPercent = purchasePlans
                    ?.effectiveDiscountPercent
                    ?.coerceIn(0, 100)
                    ?.takeIf { it > 0 && !purchasePlansFromCache && hasServerPlans }
                if (effectiveDiscountPercent != null) {
                    AppliedDiscountBanner(
                        discountPercent = effectiveDiscountPercent,
                        modifier = Modifier.padding(bottom = 12.dp),
                    )
                }

                var selectedTariffKey by remember(tariffs, preferredTariffKey) {
                    mutableStateOf(
                        preferredTariffKey
                            ?.takeIf { preferred -> tariffs.any { it.key == preferred } }
                            ?: tariffs.firstOrNull()?.key
                            ?: "fallback",
                    )
                }
                val selectedTariffIndex = tariffs
                    .indexOfFirst { it.key == selectedTariffKey }
                    .takeIf { it >= 0 }
                    ?: 0
                val selectedTariff = tariffs.getOrNull(selectedTariffIndex)
                val periods = selectedTariff?.periods.orEmpty()

                if (tariffs.isNotEmpty()) {
                    TariffTabs(
                        titles = tariffs.map { it.title },
                        selectedIndex = selectedTariffIndex,
                        onSelect = { index ->
                            tariffs.getOrNull(index)?.let { selectedTariffKey = it.key }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp),
                    )
                }

                var selectedPlan by remember(selectedTariff?.key, periods) {
                    mutableStateOf(
                        periods.firstOrNull { it.key == "month" || it.key.endsWith(":month") }?.key
                            ?: periods.firstOrNull()?.key
                            ?: "month",
                    )
                }
                val tariffPeriodsScrollState = rememberScrollState()
                val defaultTariffPeriodsFlingBehavior = ScrollableDefaults.flingBehavior()
                val tariffPeriodsFlingBehavior = remember(defaultTariffPeriodsFlingBehavior) {
                    VelocityScaledFlingBehavior(
                        delegate = defaultTariffPeriodsFlingBehavior,
                        velocityScale = TARIFF_LIST_FLING_VELOCITY_SCALE,
                    )
                }
                LaunchedEffect(selectedTariff?.key) {
                    tariffPeriodsScrollState.scrollTo(0)
                }
                val tariffPeriodsTopFadeAlpha = tariffPeriodsScrollState.startEdgeFade()
                val tariffPeriodsBottomFadeAlpha = tariffPeriodsScrollState.endEdgeFade()
                val keepSheetStillAtTariffListBounds = remember(tariffPeriodsScrollState) {
                    object : NestedScrollConnection {
                        private fun consumeBeyondListBounds(deltaY: Float): Float {
                            val draggingPastTop =
                                tariffPeriodsScrollState.value == 0 && deltaY > 0f
                            val draggingPastBottom =
                                tariffPeriodsScrollState.value == tariffPeriodsScrollState.maxValue &&
                                    deltaY < 0f
                            return if (draggingPastTop || draggingPastBottom) deltaY else 0f
                        }

                        override fun onPreScroll(
                            available: Offset,
                            source: NestedScrollSource,
                        ): Offset = Offset(
                            x = 0f,
                            y = consumeBeyondListBounds(available.y),
                        )

                        override fun onPostScroll(
                            consumed: Offset,
                            available: Offset,
                            source: NestedScrollSource,
                        ): Offset = Offset(
                            x = 0f,
                            y = consumeBeyondListBounds(available.y),
                        )

                        override suspend fun onPreFling(available: Velocity): Velocity = Velocity(
                            x = 0f,
                            y = consumeBeyondListBounds(available.y),
                        )

                        override suspend fun onPostFling(
                            consumed: Velocity,
                            available: Velocity,
                        ): Velocity = Velocity(
                            x = 0f,
                            y = consumeBeyondListBounds(available.y),
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalFadingEdges(
                                topAlpha = tariffPeriodsTopFadeAlpha,
                                bottomAlpha = tariffPeriodsBottomFadeAlpha,
                                fadeHeight = 38.dp,
                            ),
                    ) {
                        AnimatedContent(
                            targetState = selectedTariff?.key.orEmpty(),
                            modifier = Modifier.fillMaxWidth(),
                            transitionSpec = {
                                fadeIn(
                                    animationSpec = tween(
                                        durationMillis = 260,
                                        delayMillis = 70,
                                        easing = FastOutSlowInEasing,
                                    ),
                                ) togetherWith fadeOut(
                                    animationSpec = tween(
                                        durationMillis = 160,
                                        easing = FastOutSlowInEasing,
                                    ),
                                )
                            },
                            label = "TariffPeriodsTransition",
                        ) { tariffKey ->
                            val animatedPeriods = tariffs
                                .firstOrNull { it.key == tariffKey }
                                ?.periods
                                .orEmpty()
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .nestedScroll(keepSheetStillAtTariffListBounds)
                                    .verticalScroll(
                                        state = tariffPeriodsScrollState,
                                        flingBehavior = tariffPeriodsFlingBehavior,
                                    )
                                    .padding(vertical = 12.dp),
                            ) {
                                animatedPeriods.forEach { plan ->
                                    PlanOption(
                                        title = plan.title,
                                        priceDisplay = plan.priceDisplay,
                                        originalPriceDisplay = plan.originalPriceDisplay,
                                        discountPercent = plan.discountPercent,
                                        description = plan.description,
                                        selected = externalPurchasesEnabled && selectedPlan == plan.key,
                                        enabled = externalPurchasesEnabled,
                                        onClick = { selectedPlan = plan.key },
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                }
                            }
                        }
                    }

                    VerticalScrollEdgeArrow(
                        alpha = tariffPeriodsTopFadeAlpha,
                        isTop = true,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 2.dp),
                    )
                    VerticalScrollEdgeArrow(
                        alpha = tariffPeriodsBottomFadeAlpha,
                        isTop = false,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 2.dp),
                    )
                }

                // Where payment is allowed the purchase button sits right under
                // the list. Otherwise explain why there is no button, naming the
                // Google Play country.
                if (!externalPurchasesEnabled) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = paymentUnavailableMessage(),
                        style = fixedLayoutTextStyle(MaterialTheme.typography.bodySmall),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp),
                        textAlign = TextAlign.Center,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (!externalPurchasesEnabled) {
                    // Google Play distributes a consumption-only build. Plans and
                    // prices remain informational, but this screen must not start
                    // or deep-link into an external purchase flow.
                } else {
                    val selectedLabel = periods.firstOrNull { it.key == selectedPlan }
                        ?: periods.first()
                    val selectedActionTitle = selectedTariff
                        ?.takeIf { it.key != "fallback" && it.title.isNotBlank() }
                        ?.let { "${it.title} · ${selectedLabel.title}" }
                        ?: selectedLabel.title
                    fun normalizedTariffName(value: String?): String {
                        return value
                            ?.trim()
                            ?.lowercase()
                            ?.replace(Regex("\\s+"), " ")
                            .orEmpty()
                    }
                    fun sameTariffName(current: String?, selected: String?): Boolean {
                        val currentName = normalizedTariffName(current)
                        val selectedName = normalizedTariffName(selected)
                        if (currentName.isBlank() || selectedName.isBlank()) return false
                        return currentName == selectedName ||
                            currentName.startsWith("$selectedName ") ||
                            selectedName.startsWith("$currentName ")
                    }
                    val currentAuth = authState as? AuthState.Authenticated
                    val isPaidAccount = currentAuth != null &&
                        currentAuth.plan != UserPlan.FREE_TRIAL
                    val selectedTariffIsCurrent = sameTariffName(
                        current = currentAuth?.planDisplayName,
                        selected = selectedTariff?.title,
                    )
                    val isRenewal = isPaidAccount && selectedTariffIsCurrent
                    val selectedPaymentUrl = selectedLabel.botPaymentUrl
                        ?.takeUnless { purchasePlansFromCache }
                        ?: currentLimits
                            ?.renewalUrl
                            ?.takeIf { isRenewal && !purchasePlansFromCache }
                    val actionTextRes = when {
                        isRenewal -> R.string.renew_plan
                        isPaidAccount && selectedTariff?.key != "fallback" -> R.string.change_plan
                        else -> R.string.buy_plan
                    }
                    Button(
                        onClick = {
                            onDismiss()
                            onOpenPurchaseUrl(selectedPaymentUrl)
                        },
                        enabled = selectedPaymentUrl != null,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        // Light theme: dark-grey CTA so it stands as the
                        // strongest action on the white sheet. Dark theme: keep
                        // the default M3 button so it doesn't disappear into
                        // the dark background.
                        colors = if (isDarkTheme) {
                            androidx.compose.material3.ButtonDefaults.buttonColors()
                        } else {
                            androidx.compose.material3.ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF3F3F3F),
                                contentColor = Color.White,
                            )
                        },
                    ) {
                        SubscriptionActionText(
                            stringResource(
                                actionTextRes,
                                selectedActionTitle,
                                selectedLabel.priceDisplay,
                            )
                        )
                    }
                }
                    }
            }
                }
            }
        }
    }
}

private const val TARIFF_LIST_FLING_VELOCITY_SCALE = 0.45f

private class VelocityScaledFlingBehavior(
    private val delegate: FlingBehavior,
    private val velocityScale: Float,
) : FlingBehavior {
    override suspend fun ScrollScope.performFling(initialVelocity: Float): Float {
        val scaledVelocity = initialVelocity * velocityScale
        val remainingScaledVelocity = with(delegate) {
            performFling(scaledVelocity)
        }
        return remainingScaledVelocity / velocityScale
    }
}

@Composable
private fun TariffTabs(
    titles: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (titles.isEmpty()) return

    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val tabTextStyle = fixedLayoutTextStyle(MaterialTheme.typography.titleMedium)
    val tabFontSize = tabTextStyle.fontSize
    val maxFontSp = tabFontSize.value
    val horizontalTextPadding = 12.dp
    val minTabWidth = 56.dp

    BoxWithConstraints(modifier = modifier) {
        val tabCount = titles.size
        val horizontalPaddingPx = with(density) { (horizontalTextPadding * 2).roundToPx() }
        val minTabWidthPx = with(density) { minTabWidth.roundToPx() }
        val safetyPx = with(density) { 6.dp.roundToPx() }
        val maxWidthPx = with(density) { maxWidth.roundToPx() }.coerceAtLeast(1)
        val naturalTabWidthsPx = remember(
            titles,
            tabTextStyle,
            textMeasurer,
            horizontalPaddingPx,
            minTabWidthPx,
            safetyPx,
        ) {
            titles.map { title ->
                maxOf(
                    measureTabTitleWidthPx(
                        title = title,
                        textMeasurer = textMeasurer,
                        style = tabTextStyle,
                        fontSizeSp = maxFontSp,
                    ) + horizontalPaddingPx + safetyPx,
                    minTabWidthPx,
                )
            }
        }
        val naturalWidthPx = naturalTabWidthsPx.sum()
        val spareWidthPx = (maxWidthPx - naturalWidthPx).coerceAtLeast(0)
        val extraPerTabPx = spareWidthPx / tabCount
        val extraRemainderPx = spareWidthPx % tabCount
        val tabWidthsPx = naturalTabWidthsPx.mapIndexed { index, width ->
            width + extraPerTabPx + if (index < extraRemainderPx) 1 else 0
        }
        val tabWidths = tabWidthsPx.map { widthPx ->
            with(density) { widthPx.toDp() }
        }
        val tabStripWidthPx = tabWidthsPx.sum()
        val tabStripWidth = with(density) { tabStripWidthPx.toDp() }
        val scrollState = rememberScrollState()
        val scrollable = tabStripWidthPx > maxWidthPx
        val startFadeAlpha = scrollState.startEdgeFade(enabled = scrollable)
        val endFadeAlpha = scrollState.endEdgeFade(enabled = scrollable)
        val selectedSafeIndex = selectedIndex.coerceIn(0, tabCount - 1)
        val selectedOffsetPx = tabWidthsPx.take(selectedSafeIndex).sum()
        val indicatorOffset by animateDpAsState(
            targetValue = with(density) { selectedOffsetPx.toDp() },
            animationSpec = tween(
                durationMillis = 360,
                easing = FastOutSlowInEasing,
            ),
            label = "TariffTabIndicatorOffset",
        )
        val indicatorWidth by animateDpAsState(
            targetValue = tabWidths.getOrElse(selectedSafeIndex) { minTabWidth },
            animationSpec = tween(
                durationMillis = 360,
                easing = FastOutSlowInEasing,
            ),
            label = "TariffTabIndicatorWidth",
        )

        LaunchedEffect(scrollable, selectedSafeIndex, tabStripWidthPx, maxWidthPx) {
            if (!scrollable) return@LaunchedEffect
            val selectedStart = tabWidthsPx.take(selectedSafeIndex).sum()
            val selectedWidth = tabWidthsPx[selectedSafeIndex]
            val selectedEnd = selectedStart + selectedWidth
            val selectedCenter = selectedStart + selectedWidth / 2
            val visibleStart = scrollState.value
            val visibleEnd = visibleStart + maxWidthPx
            val edgeComfortPx = maxOf(maxWidthPx / 4, selectedWidth / 2)
            val centeredTarget = selectedCenter - maxWidthPx / 2
            val target = when {
                selectedStart < visibleStart -> centeredTarget
                selectedEnd > visibleEnd -> centeredTarget
                selectedCenter < visibleStart + edgeComfortPx -> centeredTarget
                selectedCenter > visibleEnd - edgeComfortPx -> centeredTarget
                else -> visibleStart
            }.coerceIn(0, scrollState.maxValue)
            if (target != visibleStart) {
                scrollState.animateScrollTo(
                    value = target,
                    animationSpec = tween(
                        durationMillis = 520,
                        easing = FastOutSlowInEasing,
                    ),
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalFadingEdges(
                        startAlpha = startFadeAlpha,
                        endAlpha = endFadeAlpha,
                        fadeWidth = 38.dp,
                    ),
            ) {
                Box(
                    modifier = Modifier.then(
                        if (scrollable) Modifier.horizontalScroll(scrollState) else Modifier,
                    ),
                ) {
                    Column(
                        modifier = Modifier.width(tabStripWidth),
                    ) {
                        Row(modifier = Modifier.width(tabStripWidth)) {
                            titles.forEachIndexed { index, title ->
                                val selected = selectedIndex == index
                                val titleColor by animateColorAsState(
                                    targetValue = if (selected) {
                                        MaterialTheme.colorScheme.onSurface
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    animationSpec = tween(
                                        durationMillis = 220,
                                        easing = FastOutSlowInEasing,
                                    ),
                                    label = "TariffTabTitleColor",
                                )

                                Text(
                                    text = withSmallerEmoji(title),
                                    modifier = Modifier
                                        .width(tabWidths[index])
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                        ) { onSelect(index) }
                                        .padding(horizontal = horizontalTextPadding, vertical = 10.dp),
                                    style = tabTextStyle.copy(fontSize = tabFontSize),
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Visible,
                                    fontWeight = FontWeight.Bold,
                                    color = titleColor,
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .width(tabStripWidth)
                                .height(3.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .offset(x = indicatorOffset)
                                    .width(indicatorWidth)
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(MaterialTheme.colorScheme.primary),
                            )
                        }
                    }
                }
            }

            ScrollEdgeArrow(
                alpha = startFadeAlpha,
                isStart = true,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 2.dp),
            )
            ScrollEdgeArrow(
                alpha = endFadeAlpha,
                isStart = false,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 2.dp),
            )
        }
    }
}

@Composable
private fun ScrollEdgeArrow(
    alpha: Float,
    isStart: Boolean,
    modifier: Modifier = Modifier,
) {
    Icon(
        imageVector = if (isStart) Icons.AutoMirrored.Filled.KeyboardArrowLeft else Icons.AutoMirrored.Filled.KeyboardArrowRight,
        contentDescription = null,
        modifier = modifier
            .size(22.dp)
            .alpha(alpha.coerceIn(0f, 1f)),
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

private fun Modifier.horizontalFadingEdges(
    startAlpha: Float,
    endAlpha: Float,
    fadeWidth: Dp,
): Modifier = this
    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
    .drawWithContent {
        drawContent()

        val fadeWidthPx = fadeWidth.toPx().coerceAtMost(size.width / 2f)
        if (fadeWidthPx <= 0f) return@drawWithContent

        val coercedStartAlpha = startAlpha.coerceIn(0f, 1f)
        if (coercedStartAlpha > 0.001f) {
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = 1f - coercedStartAlpha),
                        Color.Black,
                    ),
                    startX = 0f,
                    endX = fadeWidthPx,
                ),
                topLeft = Offset.Zero,
                size = Size(fadeWidthPx, size.height),
                blendMode = BlendMode.DstIn,
            )
        }

        val coercedEndAlpha = endAlpha.coerceIn(0f, 1f)
        if (coercedEndAlpha > 0.001f) {
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Black,
                        Color.Black.copy(alpha = 1f - coercedEndAlpha),
                    ),
                    startX = size.width - fadeWidthPx,
                    endX = size.width,
                ),
                topLeft = Offset(size.width - fadeWidthPx, 0f),
                size = Size(fadeWidthPx, size.height),
                blendMode = BlendMode.DstIn,
            )
        }
    }

private fun measureTabTitleWidthPx(
    title: String,
    textMeasurer: TextMeasurer,
    style: TextStyle,
    fontSizeSp: Float,
): Int {
    return textMeasurer.measure(
        text = withSmallerEmoji(title),
        style = style.copy(
            fontSize = fontSizeSp.sp,
            fontWeight = FontWeight.Bold,
        ),
        maxLines = 1,
        softWrap = false,
    ).size.width
}

/**
 * The "Current plan" card of the subscription sheet. The display scale
 * preview shows this same card, so the two can never drift apart.
 */
@Composable
internal fun SubscriptionCurrentPlanCard(
    authState: AuthState,
    trafficLimitBytes: Long?,
    deviceLimit: Int?,
    limitsLoading: Boolean = false,
    trafficResetAt: Long?,
) {
    val isDarkTheme = LocalAppDarkTheme.current
    val currentDeviceLimit = deviceLimit
    val quotaMonth = stringResource(R.string.plan_quota_month)
    val unknownPlanData = stringResource(R.string.plan_unknown_name)
    val unknownDeviceCount = stringResource(R.string.plan_unknown_device_count)
    val unknownQuotaDescription = "$quotaMonth \u00B7 ${stringResource(R.string.plan_devices_unknown)}"
    val resetClock = rememberResetClock(trafficResetAt)
    val sheetTrafficReset = if (
        authState is AuthState.Authenticated && authState.plan != UserPlan.EXPIRED
    ) {
        trafficResetText(
            LocalContext.current,
            trafficResetAt,
            trafficLimitBytes ?: 0L,
            now = resetClock,
        )
    } else {
        null
    }
    val trafficGb: Int? = trafficLimitBytes
        ?.takeIf { it > 0 }
        ?.let { (it / (1024L * 1024L * 1024L)).toInt() }
    val positiveDeviceLimit: Int? = currentDeviceLimit?.takeIf { it > 0 }
    val showLimits = authState is AuthState.Authenticated &&
        (authState.plan == UserPlan.PAID || authState.plan == UserPlan.ADMIN)
    val trafficLimitValue = when {
        trafficGb != null -> "$trafficGb ${stringResource(R.string.unit_gb)}"
        trafficLimitBytes == null -> unknownPlanData
        trafficLimitBytes <= 0 -> "\u221E"
        else -> unknownPlanData
    }
    val deviceLimitValue = when {
        positiveDeviceLimit != null -> positiveDeviceLimit.toString()
        currentDeviceLimit == null -> unknownDeviceCount
        currentDeviceLimit <= 0 -> "\u221E"
        else -> unknownDeviceCount
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = if (isDarkTheme) {
            CardDefaults.cardColors()
        } else {
            CardDefaults.cardColors(
                containerColor = com.tobevpn.app.presentation.theme.BrandCardFill,
            )
        },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.current_plan),
                    style = fixedLayoutTextStyle(MaterialTheme.typography.labelMedium),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(4.dp))
                when (authState) {
                    is AuthState.Anonymous -> {
                        CurrentPlanName(
                            text = stringResource(R.string.plan_free),
                            color = VpnOrange,
                        )
                        CurrentPlanDescription(
                            text = stringResource(R.string.plan_limited_traffic),
                        )
                    }
                    is AuthState.Authenticated -> {
                        val serverPlanName = authState.planDisplayName?.takeIf {
                            it.isNotBlank() && authState.plan != UserPlan.EXPIRED
                        }
                        when (authState.plan) {
                            UserPlan.ADMIN,
                            UserPlan.PAID -> {
                                CurrentPlanName(
                                    text = serverPlanName ?: stringResource(R.string.plan_unknown_name),
                                    color = VpnGreen,
                                )
                                val description = when {
                                    authState.planExpiresAt != null -> {
                                        val expiresDate = formatDate(authState.planExpiresAt)
                                        val description = stringResource(
                                            R.string.plan_active_until,
                                            expiresDate,
                                        )
                                        textWithAccentedDate(
                                            text = description,
                                            date = expiresDate,
                                            dateColor = subscriptionExpiryDateColor(
                                                authState.planExpiresAt,
                                            ),
                                        )
                                    }
                                    limitsLoading -> AnnotatedString(
                                        stringResource(R.string.loading_data),
                                    )
                                    trafficLimitBytes == null || currentDeviceLimit == null ->
                                        AnnotatedString(unknownQuotaDescription)
                                    trafficLimitBytes <= 0 && currentDeviceLimit <= 0 ->
                                        AnnotatedString(
                                            stringResource(R.string.plan_unlimited_access),
                                        )
                                    else -> AnnotatedString(
                                        stringResource(R.string.plan_active),
                                    )
                                }
                                CurrentPlanDescription(
                                    text = description,
                                    maxLines = 2,
                                )
                            }
                            UserPlan.EXPIRED -> {
                                CurrentPlanName(
                                    text = stringResource(R.string.plan_expired),
                                    color = VpnRed,
                                )
                                CurrentPlanDescription(
                                    text = stringResource(R.string.plan_renew_full),
                                )
                            }
                            UserPlan.FREE_TRIAL -> {
                                CurrentPlanName(
                                    text = serverPlanName ?: stringResource(R.string.plan_free),
                                    color = VpnOrange,
                                )
                                CurrentPlanDescription(
                                    text = stringResource(R.string.plan_limited_traffic),
                                )
                            }
                        }
                    }
                }
                // Without the limits block (trial) the reset gets its own chip.
                if (!showLimits && sheetTrafficReset != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    TrafficResetPill(
                        text = sheetTrafficReset.chip,
                        hint = stringResource(R.string.traffic_reset_hint),
                    )
                }
            }
            if (showLimits) {
                Spacer(modifier = Modifier.width(16.dp))
                if (limitsLoading) {
                    LoadingInline(text = stringResource(R.string.loading_data))
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        // The reset date replaces "per month" under the
                        // limit it renews (desktop SubscriptionSheet).
                        LimitStat(
                            value = trafficLimitValue,
                            label = stringResource(R.string.per_month_short),
                            resetPill = sheetTrafficReset?.dateTime,
                            resetHint = sheetTrafficReset?.let {
                                stringResource(R.string.traffic_reset_hint)
                            },
                        )
                        Text(
                            text = "·",
                            style = fixedLayoutTextStyle(
                                TextStyle(fontSize = 22.sp),
                            ),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        LimitStat(
                            value = deviceLimitValue,
                            label = stringResource(R.string.devices_label),
                        )
                    }
            }
        }
    }
    }
}

@Composable
private fun CurrentPlanName(text: String, color: Color) {
    Text(
        text = withSmallerEmoji(text),
        // Room between the plan name and the line under it.
        modifier = Modifier.padding(bottom = 4.dp),
        style = fixedLayoutTextStyle(MaterialTheme.typography.titleLarge),
        fontWeight = FontWeight.Bold,
        color = color,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun CurrentPlanDescription(text: String, maxLines: Int = 1) {
    CurrentPlanDescription(text = AnnotatedString(text), maxLines = maxLines)
}

@Composable
private fun CurrentPlanDescription(text: AnnotatedString, maxLines: Int = 1) {
    Text(
        text = text,
        // bodySmall, like the expiry line on the Home plan card: with the
        // traffic reset pill on the right, bodyMedium wrapped "Активна до …".
        style = fixedLayoutTextStyle(MaterialTheme.typography.bodySmall),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = maxLines,
        softWrap = maxLines > 1,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun subscriptionExpiryDateColor(expiresAtMillis: Long): Color =
    when (subscriptionExpiryUrgency(expiresAtMillis)) {
        SubscriptionExpiryUrgency.CRITICAL -> VpnRed
        SubscriptionExpiryUrgency.WARNING -> VpnOrange
        SubscriptionExpiryUrgency.NORMAL -> MaterialTheme.colorScheme.onSurfaceVariant
    }

private fun textWithAccentedDate(
    text: String,
    date: String,
    dateColor: Color,
): AnnotatedString = buildAnnotatedString {
    append(text)
    val dateStart = text.lastIndexOf(date)
    if (dateStart >= 0) {
        addStyle(
            style = SpanStyle(color = dateColor),
            start = dateStart,
            end = dateStart + date.length,
        )
    }
}

@Composable
private fun SubscriptionActionText(text: String) {
    Text(
        text = withSmallerEmoji(text),
        modifier = Modifier.fillMaxWidth(),
        style = fixedLayoutTextStyle(MaterialTheme.typography.labelLarge),
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun LoadingInline(text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(18.dp),
            strokeWidth = 2.dp,
        )
        Text(
            text = text,
            style = fixedLayoutTextStyle(MaterialTheme.typography.bodySmall),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun LoadingBlock(text: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(76.dp),
        contentAlignment = Alignment.Center,
    ) {
        LoadingInline(text = text)
    }
}

@Composable
private fun AppliedDiscountBanner(
    discountPercent: Int,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalAppDarkTheme.current
    val accentColor = if (isDark) Color(0xFF81C784) else Color(0xFF2E7D32)
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = accentColor.copy(alpha = if (isDark) 0.16f else 0.10f),
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Outlined.LocalOffer,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.purchase_discount_applied, discountPercent),
                style = fixedLayoutTextStyle(MaterialTheme.typography.bodyMedium),
                fontWeight = FontWeight.SemiBold,
                color = accentColor,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun PlanOption(
    title: String,
    priceDisplay: String,
    originalPriceDisplay: String?,
    discountPercent: Int,
    description: String,
    selected: Boolean,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    // On light theme, selected row uses the brand card fill (same neutral
    // grey as Home cards) and unselected is transparent — the selected dot
    // + grey row is enough to mark the choice. Dark theme keeps the M3
    // default primaryContainer for selected so it stays accessible against
    // the dark sheet background.
    val isDark = LocalAppDarkTheme.current
    val containerColor = when {
        selected && isDark -> MaterialTheme.colorScheme.primaryContainer
        selected -> com.tobevpn.app.presentation.theme.BrandCardFill
        else -> Color.Transparent
    }
    val contentColor = if (selected && isDark) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    // Use Card's own onClick handler instead of the outer clickable Modifier
    // — Card draws the ripple inside its own clipped shape, so the press
    // effect now matches the rounded corners of the row instead of leaking
    // out into a square.
    Card(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Selection indicator. On light theme the selected ring uses
            // BrandSelectionRing (#5A5D6C) so it stands out against the
            // light grey row; dark theme keeps M3 primary so it picks up
            // the dynamic accent colour on dark surfaces.
            val ringColor = if (selected) {
                if (isDark) {
                    MaterialTheme.colorScheme.primary
                } else {
                    com.tobevpn.app.presentation.theme.BrandSelectionRing
                }
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
            val dotColor = if (isDark) {
                MaterialTheme.colorScheme.onPrimary
            } else {
                Color.White
            }
            if (enabled) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(ringColor),
                    contentAlignment = Alignment.Center,
                ) {
                    if (selected) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(dotColor),
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = fixedLayoutTextStyle(MaterialTheme.typography.titleSmall),
                    fontWeight = FontWeight.SemiBold,
                    color = contentColor,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = description,
                    style = fixedLayoutTextStyle(MaterialTheme.typography.bodySmall),
                    color = contentColor.copy(alpha = 0.7f),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                if (originalPriceDisplay != null && discountPercent > 0) {
                    val discountColor = if (isDark) Color(0xFF81C784) else Color(0xFF2E7D32)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Text(
                            text = originalPriceDisplay,
                            style = fixedLayoutTextStyle(MaterialTheme.typography.labelSmall),
                            color = contentColor.copy(alpha = 0.58f),
                            textDecoration = TextDecoration.LineThrough,
                            maxLines = 1,
                            softWrap = false,
                        )
                        Text(
                            text = stringResource(R.string.purchase_discount_percent, discountPercent),
                            style = fixedLayoutTextStyle(MaterialTheme.typography.labelSmall),
                            fontWeight = FontWeight.Bold,
                            color = discountColor,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
                Text(
                    text = priceDisplay,
                    style = fixedLayoutTextStyle(MaterialTheme.typography.titleMedium),
                    fontWeight = FontWeight.Bold,
                    color = contentColor,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

private fun formatDate(epochMillis: Long): String {
    val sdf = java.text.SimpleDateFormat("dd.MM.yyyy", java.util.Locale.getDefault())
    sdf.timeZone = java.util.TimeZone.getDefault()
    return sdf.format(java.util.Date(epochMillis))
}

private fun progressColor(progress: Float) = when {
    progress < 0.7f -> VpnGreen
    progress < 0.9f -> VpnOrange
    else -> VpnRed
}

private fun pingColor(ping: Long) = when {
    ping < 100 -> VpnGreen
    ping < 200 -> VpnOrange
    else -> VpnRed
}

private fun formatBytes(bytes: Long): String = when {
    bytes < 1024 -> "$bytes B"
    bytes < 1024 * 1024 -> "%.1f KB".format(bytes / 1024.0)
    bytes < 1024 * 1024 * 1024 -> "%.1f MB".format(bytes / (1024.0 * 1024.0))
    else -> "%.2f GB".format(bytes / (1024.0 * 1024.0 * 1024.0))
}

private fun formatTime(seconds: Long): String {
    val h = seconds / 3600
    val m = (seconds % 3600) / 60
    val s = seconds % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
}

@Composable
private fun LimitStat(
    value: String,
    label: String,
    resetPill: String? = null,
    resetHint: String? = null,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = fixedLayoutTextStyle(TextStyle(fontSize = 18.sp)),
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
        if (resetPill != null) {
            Spacer(modifier = Modifier.height(2.dp))
            TrafficResetPill(text = resetPill, hint = resetHint)
        } else {
            Text(
                text = label,
                style = fixedLayoutTextStyle(MaterialTheme.typography.labelSmall),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * "↻ 03.11 в 05:10": the traffic reset in a pill, icon as tall as the text.
 * A tap explains it in a tooltip above the pill.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TrafficResetPill(text: String, hint: String? = null) {
    if (hint == null) {
        TrafficResetPillContent(text = text, modifier = Modifier)
        return
    }
    val tooltipState = rememberTooltipState(isPersistent = true)
    val scope = rememberCoroutineScope()
    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
        tooltip = {
            PlainTooltip(modifier = Modifier.widthIn(max = 260.dp)) {
                Text(text = hint, style = fixedLayoutTextStyle(MaterialTheme.typography.bodySmall))
            }
        },
        state = tooltipState,
    ) {
        TrafficResetPillContent(
            text = text,
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                // No ripple: the tooltip itself is the feedback.
                .clickable(
                    interactionSource = null,
                    indication = null,
                    onClickLabel = hint,
                ) { scope.launch { tooltipState.show() } },
        )
    }
}

@Composable
private fun TrafficResetPillContent(text: String, modifier: Modifier) {
    // No extra tracking: the pill must not push the plan's expiry line on
    // the left onto two lines.
    val style = fixedLayoutTextStyle(MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.sp))
    val iconSize = with(LocalDensity.current) { style.fontSize.toDp() }
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
            .padding(horizontal = 6.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Icon(
            imageVector = Icons.Rounded.Refresh,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(iconSize),
        )
        Text(
            text = text,
            style = style,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
private fun countryName(code: String): String = when (code.uppercase()) {
    "NL" -> stringResource(R.string.country_NL)
    "DE" -> stringResource(R.string.country_DE)
    "US" -> stringResource(R.string.country_US)
    "GB" -> stringResource(R.string.country_GB)
    "FI" -> stringResource(R.string.country_FI)
    "SE" -> stringResource(R.string.country_SE)
    "FR" -> stringResource(R.string.country_FR)
    "JP" -> stringResource(R.string.country_JP)
    "SG" -> stringResource(R.string.country_SG)
    "CA" -> stringResource(R.string.country_CA)
    "AU" -> stringResource(R.string.country_AU)
    "TR" -> stringResource(R.string.country_TR)
    "UN" -> stringResource(R.string.country_UN)
    else -> code
}

/** What the subscription sheet shows, held while it slides. */
private data class SubscriptionSheetInputs(
    val authState: AuthState,
    val trafficResetAt: Long?,
    val rubToUsdRate: Double?,
    val purchasePlans: com.tobevpn.app.data.remote.dto.PurchasePlansDto?,
    val purchasePlansFromCache: Boolean,
    val purchasePlansLoading: Boolean,
    val purchasePlansLoaded: Boolean,
    val currentLimits: CurrentPlanLimits?,
)

/** The bell on Home: the announcements feed, with a dot while something is new. */
@Composable
private fun NotificationsBell(hasUnread: Boolean, onClick: () -> Unit) {
    val tint = if (androidx.compose.foundation.isSystemInDarkTheme()) {
        MaterialTheme.colorScheme.onSurface
    } else {
        Color.Black
    }
    IconButton(onClick = onClick) {
        Box {
            Icon(
                Icons.Outlined.Notifications,
                contentDescription = stringResource(
                    if (hasUnread) R.string.notifications_bell_new else R.string.notifications_title,
                ),
                tint = tint,
            )
            if (hasUnread) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(9.dp)
                        .background(MaterialTheme.colorScheme.surface, CircleShape)
                        .padding(1.5.dp)
                        .background(Color(0xFFF44336), CircleShape),
                )
            }
        }
    }
}
