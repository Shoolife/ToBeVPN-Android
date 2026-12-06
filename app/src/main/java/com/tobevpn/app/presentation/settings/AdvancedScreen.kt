package com.tobevpn.app.presentation.settings

import com.tobevpn.app.presentation.components.FadingText
import com.tobevpn.app.presentation.components.rememberRefreshSwap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.Computer
import androidx.compose.material.icons.outlined.Router
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import com.tobevpn.app.newyear.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.mlkit.common.MlKitException
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import com.tobevpn.app.R
import com.tobevpn.app.data.remote.dto.LinkedDeviceDto
import com.tobevpn.app.domain.model.AppFilterMode
import com.tobevpn.app.domain.model.AppFilterState
import com.tobevpn.app.domain.model.AuthState
import com.tobevpn.app.domain.model.MAX_SERVER_PING_TIMEOUT_SECONDS
import com.tobevpn.app.domain.model.MIN_SERVER_PING_TIMEOUT_SECONDS
import com.tobevpn.app.presentation.components.APP_MODAL_SHEET_DRAG_HANDLE_HEIGHT
import com.tobevpn.app.presentation.components.APP_MODAL_SHEET_HEIGHT_FRACTION
import com.tobevpn.app.presentation.components.InLayoutBottomSheet
import com.tobevpn.app.presentation.components.LocalPersonalDataHidden
import com.tobevpn.app.presentation.components.PERSONAL_DATA_MASK
import com.tobevpn.app.presentation.components.SpinningRefreshIcon
import com.tobevpn.app.presentation.components.VerticalScrollEdgeArrow
import com.tobevpn.app.presentation.components.endEdgeFade
import com.tobevpn.app.presentation.components.fixedLayoutTextStyle
import com.tobevpn.app.presentation.components.heldWhileMoving
import com.tobevpn.app.presentation.components.rememberInLayoutSheetState
import com.tobevpn.app.presentation.components.rememberResistantModalBottomSheetState
import com.tobevpn.app.presentation.components.startEdgeFade
import com.tobevpn.app.presentation.components.verticalFadingEdges
import com.tobevpn.app.presentation.components.verticalScrollWithCues
import com.tobevpn.app.presentation.theme.AppAlertDialog
import com.tobevpn.app.presentation.theme.AppScaledContent
import com.tobevpn.app.presentation.theme.BrandSoftCardFill
import com.tobevpn.app.presentation.theme.LocalAppBaseDensity
import com.tobevpn.app.presentation.theme.LocalAppDarkTheme
import com.tobevpn.app.presentation.theme.LocalAppInterfaceScale
import com.tobevpn.app.presentation.theme.VpnBlue
import com.tobevpn.app.presentation.theme.VpnGreen
import com.tobevpn.app.presentation.theme.VpnOrange
import com.tobevpn.app.router.RouterInfo
import com.tobevpn.app.router.RouterLink
import com.tobevpn.app.util.DeviceQrScanAction
import com.tobevpn.app.util.DeviceQrScanParser
import com.tobevpn.app.util.SafeDiagnostics
import com.tobevpn.app.util.TelegramLinks
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch


private const val TAG = "AdvancedScreen"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdvancedScreen(
    onBack: () -> Unit,
    onNavigateToAppFilter: () -> Unit,
    onNavigateToRouter: () -> Unit = {},
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val authState by viewModel.authState.collectAsStateWithLifecycle()
    val tvPairResult by viewModel.tvPairResult.collectAsStateWithLifecycle()
    val linkedDevicesState by viewModel.linkedDevicesState.collectAsStateWithLifecycle()
    val routerHere by viewModel.routerHere.collectAsStateWithLifecycle()
    val routerLink by viewModel.routerLink.collectAsStateWithLifecycle()
    // The device list is fetched with the screen, so the sheet opens with it.
    val signedIn = authState is AuthState.Authenticated
    LaunchedEffect(signedIn) {
        // Not again on every return from the Router section: a fresh list is
        // kept, so the sheet does not rebuild in the middle of its animation.
        if (signedIn) viewModel.refreshLinkedDevicesIfStale()
    }
    val appFilterState by viewModel.appFilterSummary.collectAsStateWithLifecycle()
    val emailSaveResult by viewModel.emailSaveResult.collectAsStateWithLifecycle()
    val savedEmail by viewModel.userEmail.collectAsStateWithLifecycle()
    val pauseAtHomeRouter by viewModel.pauseAtHomeRouter.collectAsStateWithLifecycle()
    val serverPingTimeoutSeconds by viewModel.serverPingTimeoutSeconds.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val devicesLimitReachedText = stringResource(R.string.devices_limit_reached)
    val authOpenTelegramErrorText = stringResource(R.string.auth_error_open_telegram)
    val unsupportedQrText = stringResource(R.string.devices_unsupported_qr)
    val scannerUnavailableText = stringResource(R.string.devices_scanner_unavailable)
    val fallbackScanPrompt = stringResource(R.string.devices_scan_prompt)
    // Saveable: the sheet is drawn inside this screen, so coming back from
    // the Router section finds it open again, as Back from the router does
    // on PC.
    var showDevicesSheet by rememberSaveable { mutableStateOf(false) }
    var showPairingCodeInput by remember { mutableStateOf(false) }

    val linkedDevicesCount = linkedDevicesState.currentCount ?: linkedDevicesState.devices.size
    val canLinkMoreDevices = linkedDevicesState.maxDevices == 0 ||
        linkedDevicesCount < linkedDevicesState.maxDevices

    val handleScannedQr: (String) -> Unit = { scanned ->
        when (val action = DeviceQrScanParser.parse(scanned.trim())) {
            is DeviceQrScanAction.OpenTelegramAuth -> {
                if (!TelegramLinks.openStartLink(context, action.link)) {
                    viewModel.setTvPairError(authOpenTelegramErrorText)
                }
            }

            is DeviceQrScanAction.LegacyPairingCode -> {
                viewModel.requestTvPairConfirmation(action.code)
            }

            DeviceQrScanAction.Unsupported -> {
                viewModel.setTvPairError(unsupportedQrText)
            }
        }
    }
    // Built-in ZXing camera scanner: works without Google Play services.
    val fallbackScanLauncher = rememberLauncherForActivityResult(ScanContract()) { result ->
        result.contents?.let(handleScannedQr)
    }
    val startFallbackScan: () -> Unit = {
        try {
            fallbackScanLauncher.launch(
                ScanOptions()
                    .setDesiredBarcodeFormats(ScanOptions.QR_CODE)
                    .setPrompt(fallbackScanPrompt)
                    .setBeepEnabled(false)
                    .setOrientationLocked(false),
            )
        } catch (_: Exception) {
            viewModel.setTvPairError(scannerUnavailableText)
        }
    }

    val startDeviceQrScan: () -> Unit = startPairing@{
        if (!canLinkMoreDevices) {
            viewModel.setTvPairError(devicesLimitReachedText)
            return@startPairing
        }
        try {
            val options = GmsBarcodeScannerOptions.Builder()
                .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
                .build()
            val scanner = GmsBarcodeScanning.getClient(context, options)
            scanner.startScan()
                .addOnSuccessListener { barcode ->
                    handleScannedQr(barcode.rawValue.orEmpty())
                }
                .addOnFailureListener { error ->
                    // A cancel is the user closing the scanner. Anything else -
                    // most often the scanner module missing or not yet
                    // downloaded in Play services - used to end here silently,
                    // so the camera simply never opened (vivo V2061). Fall
                    // back to the built-in scanner instead.
                    if ((error as? MlKitException)?.errorCode == MlKitException.CANCELLED) {
                        return@addOnFailureListener
                    }
                    SafeDiagnostics.warn(
                        TAG,
                        "Play services QR scanner unavailable, using built-in: " +
                            SafeDiagnostics.failureSummary(error),
                    )
                    startFallbackScan()
                }
        } catch (error: Exception) {
            SafeDiagnostics.warn(
                TAG,
                "Play services QR scanner failed to start, using built-in: " +
                    SafeDiagnostics.failureSummary(error),
            )
            startFallbackScan()
        }
    }

    val largeTablet = com.tobevpn.app.presentation.theme.isLargeTabletLayout()
    Box(modifier = Modifier.fillMaxSize()) {
    Scaffold(
        topBar = {
            // A large tablet: the title alone in the middle (back is a tab at the side).
            if (largeTablet) {
                androidx.compose.material3.CenterAlignedTopAppBar(
                    title = {
                        Text(
                            text = stringResource(R.string.settings_advanced),
                            style = fixedLayoutTextStyle(MaterialTheme.typography.titleLarge.copy(fontSize = 28.sp)),
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                )
            } else
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.settings_advanced),
                        style = fixedLayoutTextStyle(MaterialTheme.typography.titleLarge),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back),
                        )
                    }
                },
            )
        },
    ) { paddingValues ->
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize().padding(paddingValues),
            contentAlignment = Alignment.TopCenter,
        ) {
        val viewportHeight = maxHeight
        Column(
            modifier = Modifier
                // A large tablet: a narrower column in the middle of the screen.
                .then(if (largeTablet) Modifier.widthIn(max = 1040.dp) else Modifier)
                .fillMaxSize()
                .padding(horizontal = if (largeTablet) 72.dp else 16.dp)
                .verticalScrollWithCues(rememberScrollState())
                .then(if (largeTablet) Modifier.heightIn(min = viewportHeight) else Modifier),
            verticalArrangement = if (largeTablet) Arrangement.Center else Arrangement.Top,
        ) {
            val leftBlocks: @Composable () -> Unit = {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = authState is AuthState.Authenticated) {
                                showDevicesSheet = true
                                // The screen fetched the list when it opened.
                                viewModel.refreshLinkedDevicesIfStale()
                            }
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.devices_title),
                                style = fixedLayoutTextStyle(MaterialTheme.typography.titleMedium),
                                fontWeight = FontWeight.SemiBold,
                                color = if (isSystemInDarkTheme()) {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    Color.Black
                                },
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (authState is AuthState.Authenticated) {
                                    stringResource(R.string.devices_manage_hint)
                                } else {
                                    stringResource(R.string.devices_sign_in_hint)
                                },
                                style = fixedLayoutTextStyle(MaterialTheme.typography.bodyMedium),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = if (authState is AuthState.Authenticated) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else {
                                MaterialTheme.colorScheme.outline
                            },
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // The phone's VPN pauses at home while the router carries it.
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    TextStyleToggleRow(
                        title = stringResource(R.string.pause_at_home_title),
                        description = stringResource(R.string.pause_at_home_description),
                        checked = pauseAtHomeRouter,
                        onCheckedChange = viewModel::setPauseAtHomeRouter,
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                AppFilterRow(state = appFilterState, onClick = onNavigateToAppFilter)
            }
            val rightBlocks: @Composable () -> Unit = {
                ServerPingTimeoutCard(
                    valueSeconds = serverPingTimeoutSeconds,
                    onValueChangeFinished = viewModel::setServerPingTimeoutSeconds,
                )

                if (authState is AuthState.Authenticated) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            EmailInput(
                                savedEmail = savedEmail,
                                emailSaveResult = emailSaveResult,
                                onSave = { viewModel.saveEmail(it) },
                                onClearResult = { viewModel.clearEmailResult() },
                            )
                        }
                    }
                }
            }
            if (largeTablet) {
                // A large tablet: two columns, devices, the router and apps on
                // the left, the check's timeout and the email on the right.
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Column(modifier = Modifier.weight(1f)) { leftBlocks() }
                    Column(modifier = Modifier.weight(1f)) { rightBlocks() }
                }
            } else {
                leftBlocks()
                Spacer(modifier = Modifier.height(16.dp))
                rightBlocks()
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
        }
    }
    if (largeTablet) {
        SideEdgeTab(
            fromLeft = true,
            icon = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = stringResource(R.string.back),
            onClick = onBack,
            modifier = Modifier
                .align(Alignment.CenterStart)
                // Where it stands on Settings and About: the middle under the top bar.
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(top = 64.dp),
        )
    }
    }

    // The sheet is composed hidden a moment after this screen came in, so
    // the first "Devices" tap only slides it in.
    var devicesSheetReady by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(DEVICES_SHEET_WARMUP_MS)
        devicesSheetReady = true
    }
    if ((showDevicesSheet || devicesSheetReady) && authState is AuthState.Authenticated) {
        LinkedDevicesBottomSheet(
            visible = showDevicesSheet,
            state = linkedDevicesState,
            onDismiss = { showDevicesSheet = false },
            onRefresh = { viewModel.refreshLinkedDevices(userRequested = true) },
            onScanQr = startDeviceQrScan,
            onEnterCode = { showPairingCodeInput = true },
            onDisconnect = { deviceId, resetSubscription ->
                viewModel.disconnectDevice(deviceId, resetSubscription)
            },
            onClearError = { viewModel.clearLinkedDevicesError() },
            routerHere = routerHere,
            routerLink = routerLink,
            onOpenRouter = onNavigateToRouter,
        )
    }

    when (val result = tvPairResult) {
        null -> {}
        is TvPairResult.PendingConfirmation -> {
            val isDark = LocalAppDarkTheme.current
            val dialogShape = RoundedCornerShape(28.dp)
            val dialogBorderColor = if (isDark) {
                Color.White.copy(alpha = 0.16f)
            } else {
                Color.Black.copy(alpha = 0.18f)
            }
            val dialogContainerColor = if (isDark) {
                MaterialTheme.colorScheme.surfaceContainer
            } else {
                MaterialTheme.colorScheme.surface
            }
            val codeContainerColor = MaterialTheme.colorScheme.surfaceVariant
            AppAlertDialog(
                modifier = Modifier.border(
                    width = 1.dp,
                    color = dialogBorderColor,
                    shape = dialogShape,
                ),
                onDismissRequest = { viewModel.clearTvPairResult() },
                shape = dialogShape,
                containerColor = dialogContainerColor,
                title = {
                    DialogTitleText(stringResource(R.string.link_tv_confirm_title))
                },
                text = {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        DialogBodyText(stringResource(R.string.link_tv_confirm_text))
                        Spacer(modifier = Modifier.height(12.dp))
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = codeContainerColor,
                            ) {
                                Text(
                                    text = stringResource(
                                        R.string.devices_pairing_code_value,
                                        result.code,
                                    ),
                                    style = fixedLayoutTextStyle(
                                        MaterialTheme.typography.titleMedium,
                                    ),
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isDark) {
                                        MaterialTheme.colorScheme.onSurface
                                    } else {
                                        Color.Black
                                    },
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(
                                        horizontal = 14.dp,
                                        vertical = 10.dp,
                                    ),
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = { viewModel.clearTvPairResult() },
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = if (isDark) {
                                ButtonDefaults.outlinedButtonColors()
                            } else {
                                ButtonDefaults.outlinedButtonColors(contentColor = Color.Black)
                            },
                            border = if (isDark) {
                                ButtonDefaults.outlinedButtonBorder()
                            } else {
                                BorderStroke(1.dp, Color(0xFFD6D6D6))
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp),
                        ) {
                            DialogButtonText(stringResource(R.string.cancel))
                        }
                        Button(
                            onClick = { viewModel.confirmTvPairing(result.code) },
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = if (isDark) {
                                ButtonDefaults.buttonColors()
                            } else {
                                ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF3F3F3F),
                                    contentColor = Color.White,
                                )
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp),
                        ) {
                            DialogButtonText(stringResource(R.string.link_tv_confirm_action))
                        }
                    }
                },
                dismissButton = {},
            )
        }

        is TvPairResult.Loading -> {
            AppAlertDialog(
                onDismissRequest = {},
                title = { DialogTitleText(stringResource(R.string.devices_scan_qr)) },
                text = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = stringResource(R.string.link_tv_linking),
                            style = fixedLayoutTextStyle(MaterialTheme.typography.bodyMedium),
                            textAlign = TextAlign.Center,
                        )
                    }
                },
                confirmButton = {},
            )
        }

        is TvPairResult.Success -> {
            AppAlertDialog(
                onDismissRequest = { viewModel.clearTvPairResult() },
                title = { DialogTitleText(stringResource(R.string.link_tv_success_title)) },
                text = { DialogBodyText(stringResource(R.string.link_tv_success_text)) },
                confirmButton = {
                    Button(onClick = { viewModel.clearTvPairResult() }) {
                        DialogButtonText(stringResource(R.string.ok))
                    }
                },
            )
        }

        is TvPairResult.Error -> {
            val isDark = LocalAppDarkTheme.current
            AppAlertDialog(
                onDismissRequest = { viewModel.clearTvPairResult() },
                title = { DialogTitleText(stringResource(R.string.link_tv_error_title)) },
                text = { DialogBodyText(result.message) },
                confirmButton = {
                    Button(
                        onClick = { viewModel.clearTvPairResult() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = if (isDark) {
                            ButtonDefaults.buttonColors()
                        } else {
                            ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF3F3F3F),
                                contentColor = Color.White,
                            )
                        },
                    ) {
                        DialogButtonText(stringResource(R.string.ok))
                    }
                },
            )
        }
    }

    if (showPairingCodeInput) {
        PairingCodeInputDialog(
            onDismiss = { showPairingCodeInput = false },
            onSubmit = { code ->
                showPairingCodeInput = false
                viewModel.requestTvPairConfirmation(code)
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ServerPingTimeoutCard(
    valueSeconds: Int,
    onValueChangeFinished: (Int) -> Unit,
) {
    var sliderValue by remember { mutableFloatStateOf(valueSeconds.toFloat()) }
    val selectedSeconds = sliderValue.roundToInt().coerceIn(
        MIN_SERVER_PING_TIMEOUT_SECONDS,
        MAX_SERVER_PING_TIMEOUT_SECONDS,
    )
    val canDecrease = selectedSeconds > MIN_SERVER_PING_TIMEOUT_SECONDS
    val canIncrease = selectedSeconds < MAX_SERVER_PING_TIMEOUT_SECONDS
    val sliderColors = SliderDefaults.colors(
        thumbColor = VpnBlue,
        activeTrackColor = VpnBlue,
        activeTickColor = Color.White,
        inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.16f),
        inactiveTickColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.42f),
    )

    LaunchedEffect(valueSeconds) {
        sliderValue = valueSeconds.toFloat()
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.server_ping_timeout_title),
                        style = fixedLayoutTextStyle(MaterialTheme.typography.titleMedium),
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.server_ping_timeout_description),
                        style = fixedLayoutTextStyle(MaterialTheme.typography.bodySmall),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = stringResource(R.string.server_ping_timeout_value, selectedSeconds),
                    style = fixedLayoutTextStyle(MaterialTheme.typography.labelLarge),
                    fontWeight = FontWeight.Bold,
                    color = VpnBlue,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier
                        .width(52.dp)
                        .padding(top = 2.dp),
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PingTimeoutStepButton(
                    icon = Icons.Filled.Remove,
                    contentDescription = stringResource(R.string.server_ping_timeout_decrease),
                    enabled = canDecrease,
                    onClick = {
                        val selected = (selectedSeconds - 1)
                            .coerceAtLeast(MIN_SERVER_PING_TIMEOUT_SECONDS)
                        sliderValue = selected.toFloat()
                        onValueChangeFinished(selected)
                    },
                )
                // The state-based Slider is the one that takes a custom track
                // (Material3 1.5); the value is pushed into it as the
                // value-based one did.
                val timeoutRange = MIN_SERVER_PING_TIMEOUT_SECONDS.toFloat()..
                    MAX_SERVER_PING_TIMEOUT_SECONDS.toFloat()
                val timeoutSteps = MAX_SERVER_PING_TIMEOUT_SECONDS -
                    MIN_SERVER_PING_TIMEOUT_SECONDS - 1
                val timeoutState = remember(timeoutSteps, timeoutRange) {
                    SliderState(selectedSeconds.toFloat(), timeoutSteps, timeoutRange)
                }
                timeoutState.value = selectedSeconds.toFloat()
                Slider(
                    state = timeoutState,
                    onValueChange = { sliderValue = it.roundToInt().toFloat() },
                    // Read the state here, not the value captured at the
                    // last recomposition: a quick tap on the track can finish
                    // before it, and the old value was saved.
                    onValueChangeFinished = {
                        onValueChangeFinished(
                            sliderValue.roundToInt().coerceIn(
                                MIN_SERVER_PING_TIMEOUT_SECONDS,
                                MAX_SERVER_PING_TIMEOUT_SECONDS,
                            ),
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 6.dp),
                    colors = sliderColors,
                    track = { sliderState ->
                        SliderDefaults.Track(
                            sliderState = sliderState,
                            colors = sliderColors,
                            drawStopIndicator = null,
                            drawTick = { offset, color ->
                                val edgeInset = center.y
                                val isEndpoint = offset.x <= edgeInset + 0.5f ||
                                    offset.x >= size.width - edgeInset - 0.5f
                                if (!isEndpoint) {
                                    drawCircle(
                                        color = color,
                                        center = offset,
                                        radius = SliderDefaults.TickSize.toPx() / 2f,
                                    )
                                }
                            },
                        )
                    },
                )
                PingTimeoutStepButton(
                    icon = Icons.Filled.Add,
                    contentDescription = stringResource(R.string.server_ping_timeout_increase),
                    enabled = canIncrease,
                    onClick = {
                        val selected = (selectedSeconds + 1)
                            .coerceAtMost(MAX_SERVER_PING_TIMEOUT_SECONDS)
                        sliderValue = selected.toFloat()
                        onValueChangeFinished(selected)
                    },
                )
            }
        }
    }
}

@Composable
private fun PingTimeoutStepButton(
    icon: ImageVector,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.size(40.dp),
        colors = IconButtonDefaults.iconButtonColors(
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onSurface,
            disabledContainerColor = Color.Transparent,
            disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f),
        ),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun DialogTitleText(text: String) {
    Text(
        text = text,
        style = fixedLayoutTextStyle(MaterialTheme.typography.headlineSmall),
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun DialogBodyText(text: String) {
    Text(
        text = text,
        style = fixedLayoutTextStyle(MaterialTheme.typography.bodyMedium),
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun DialogButtonText(text: String) {
    Text(
        text = text,
        style = fixedLayoutTextStyle(MaterialTheme.typography.labelLarge),
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun PairingCodeInputDialog(
    onDismiss: () -> Unit,
    onSubmit: (String) -> Unit,
) {
    var code by remember { mutableStateOf("") }
    val normalizedCode = code.trim()
    var showCodeError by remember { mutableStateOf(false) }
    // Dialogs are rendered in a separate Android window. Reading the system
    // theme here would ignore the theme explicitly selected in ToBeVPN.
    val isDark = LocalAppDarkTheme.current

    AppAlertDialog(
        onDismissRequest = onDismiss,
        title = { DialogTitleText(stringResource(R.string.devices_enter_code)) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = stringResource(R.string.devices_enter_code_hint),
                    style = fixedLayoutTextStyle(MaterialTheme.typography.bodyMedium),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = code,
                    onValueChange = { value ->
                        showCodeError = false
                        code = value
                            .filterNot { it.isWhitespace() }
                            .take(32)
                            .uppercase()
                    },
                    singleLine = true,
                    textStyle = fixedLayoutTextStyle(MaterialTheme.typography.bodyLarge),
                    label = {
                        Text(
                            text = stringResource(R.string.devices_pairing_code_label),
                            style = fixedLayoutTextStyle(MaterialTheme.typography.bodyMedium),
                        )
                    },
                    leadingIcon = {
                        Icon(
                            Icons.Filled.Key,
                            contentDescription = null,
                        )
                    },
                    isError = showCodeError,
                    supportingText = if (showCodeError) {
                        {
                            Text(
                                text = stringResource(R.string.devices_pairing_code_required),
                                style = fixedLayoutTextStyle(MaterialTheme.typography.bodySmall),
                            )
                        }
                    } else {
                        null
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = settingsInputFieldColors(),
                )
            }
        },
        confirmButton = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = if (isDark) {
                        ButtonDefaults.outlinedButtonColors()
                    } else {
                        ButtonDefaults.outlinedButtonColors(contentColor = Color.Black)
                    },
                    border = if (isDark) {
                        ButtonDefaults.outlinedButtonBorder()
                    } else {
                        BorderStroke(1.dp, Color(0xFFD6D6D6))
                    },
                    contentPadding = PaddingValues(horizontal = 12.dp),
                ) {
                    DialogButtonText(stringResource(R.string.cancel))
                }
                Button(
                    onClick = {
                        if (normalizedCode.isBlank()) {
                            showCodeError = true
                        } else {
                            onSubmit(normalizedCode)
                        }
                    },
                    enabled = normalizedCode.isNotBlank(),
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = if (isDark) {
                        ButtonDefaults.buttonColors()
                    } else {
                        ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF3F3F3F),
                            contentColor = Color.White,
                        )
                    },
                    contentPadding = PaddingValues(horizontal = 12.dp),
                ) {
                    DialogButtonText(stringResource(R.string.continue_btn))
                }
            }
        },
        dismissButton = {},
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LinkedDevicesBottomSheet(
    visible: Boolean,
    state: LinkedDevicesUiState,
    onDismiss: () -> Unit,
    onRefresh: () -> Unit,
    onScanQr: () -> Unit,
    onEnterCode: () -> Unit,
    onDisconnect: (deviceId: String, resetSubscription: Boolean) -> Unit,
    onClearError: () -> Unit,
    routerHere: RouterInfo? = null,
    routerLink: RouterLink? = null,
    onOpenRouter: () -> Unit = {},
) {
    val sheetState = rememberInLayoutSheetState()
    // What the sheet shows is held while it slides in: a list or router
    // card arriving then would rebuild and resize it mid-motion. Updates
    // land once it stands still.
    val shown = sheetState.heldWhileMoving(Triple(state, routerHere, routerLink))
    LinkedDevicesSheetBody(
        state = shown.first,
        routerHere = shown.second,
        routerLink = shown.third,
        sheetState = sheetState,
        onDismiss = onDismiss,
        onRefresh = onRefresh,
        onScanQr = onScanQr,
        onEnterCode = onEnterCode,
        onDisconnect = onDisconnect,
        onClearError = onClearError,
        onOpenRouter = onOpenRouter,
        visible = visible,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LinkedDevicesSheetBody(
    state: LinkedDevicesUiState,
    routerHere: RouterInfo?,
    routerLink: RouterLink?,
    sheetState: com.tobevpn.app.presentation.components.InLayoutSheetState,
    onDismiss: () -> Unit,
    onRefresh: () -> Unit,
    onScanQr: () -> Unit,
    onEnterCode: () -> Unit,
    onDisconnect: (deviceId: String, resetSubscription: Boolean) -> Unit,
    onClearError: () -> Unit,
    onOpenRouter: () -> Unit,
    visible: Boolean,
) {
    // The device whose "Disconnect" was tapped: asked first, with the
    // choice to reset the subscription link.
    var confirmingDevice by remember { mutableStateOf<LinkedDeviceDto?>(null) }
    val askDisconnect: (String) -> Unit = { deviceId ->
        confirmingDevice = state.devices.firstOrNull { it.deviceId == deviceId }
    }
    confirmingDevice?.let { device ->
        UnlinkDeviceDialog(
            deviceName = deviceTitle(device),
            onConfirm = { resetSubscription ->
                confirmingDevice = null
                onDisconnect(device.deviceId, resetSubscription)
            },
            onDismiss = { confirmingDevice = null },
        )
    }
    val devicesCount = state.currentCount ?: state.devices.size
    val currentDevice = state.devices.firstOrNull {
        it.matchesDeviceAliases(state.currentDeviceAliases)
    }
    val notCurrent = state.devices.filterNot {
        it.matchesDeviceAliases(state.currentDeviceAliases)
    }
    // Home routers get their own section above the other devices, as on PC:
    // first the router of this network (it opens the Router section), then
    // the account's routers elsewhere. The account's router of this network
    // is the same box, so it is not listed twice.
    val gatewayHere = routerHere?.gateway
    // The connected router of this network: the same address and, when the
    // router shows its mark, the same router (several can be connected).
    val linkedHere = routerLink?.takeIf { link ->
        val mark = routerHere?.mark
        val hwid = link.hwid
        link.host == gatewayHere && (mark == null || hwid == null || com.tobevpn.app.router.routerMark(hwid) == mark)
    }
    val isRouterHere: (LinkedDeviceDto) -> Boolean = { device ->
        val hwid = linkedHere?.hwid
        if (hwid != null) {
            device.hwid.equals(hwid, ignoreCase = true) || device.deviceId.equals(hwid, ignoreCase = true)
        } else {
            val mark = routerHere?.mark
            val id = device.hwid ?: device.deviceId
            // The router's own mark tells two routers of one model apart.
            // Without a mark the router has no current ToBeVPN: not one of
            // the account's routers.
            mark != null && com.tobevpn.app.router.routerMark(id) == mark
        }
    }
    val routerDevices = notCurrent.filter { it.inferredKind() == DeviceKind.Router && !isRouterHere(it) }
    val otherDevices = notCurrent.filterNot { it.inferredKind() == DeviceKind.Router }
    // The icon and buttons follow the real state; content and placeholders
    // swap with a fade (as on every screen), so the list follows the swap.
    val refreshing = state.isLoading || state.isRefreshing
    val refreshSwap = rememberRefreshSwap(refreshing)
    val refreshActive = refreshSwap.refreshing
    val swapFade = Modifier.graphicsLayer { alpha = refreshSwap.alpha }
    // Fades a single card without a layer of its own: a layer as big as the
    // card cut the frost's rim (half of it lies outside) while fading, so the
    // rim flickered.
    val swapFadeCard = Modifier.graphicsLayer {
        alpha = refreshSwap.alpha
        compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.ModulateAlpha
    }
    val canLinkMoreDevices = state.maxDevices == 0 || devicesCount < state.maxDevices
    // The sheet has its own Android window, so use the effective in-app theme
    // instead of the device theme for the sheet and all of its controls.
    val isDark = LocalAppDarkTheme.current
    val sheetContainerColor = if (isDark) {
        BottomSheetDefaults.ContainerColor
    } else {
        Color.White
    }
    val refreshIconColor = if (isDark) {
        MaterialTheme.colorScheme.onSurface
    } else {
        Color.Black
    }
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
    // ModalBottomSheet is hosted in a separate ComposeView whose LocalDensity is the unscaled
    // platform density. The requested percentage therefore has to be kept in physical pixels.
    // Converting the window through the app-scaled density would turn 93% into about 72% at 1.3x.
    val targetSheetHeightPx = windowHeightPx * APP_MODAL_SHEET_HEIGHT_FRACTION
    // DragHandle is wrapped in AppScaledContent, so its physical 48.dp height scales too and sits
    // outside the body measured below.
    val scaledDragHandleHeightPx = with(baseDensity) {
        (APP_MODAL_SHEET_DRAG_HANDLE_HEIGHT * interfaceScale).toPx()
    }
    val lightOutlinedButtonColors = ButtonDefaults.outlinedButtonColors(
        contentColor = Color.Black,
        disabledContentColor = Color.Black.copy(alpha = 0.38f),
    )
    val lightOutlinedButtonBorder = BorderStroke(1.dp, Color(0xFFD6D6D6))
    val otherDevicesScrollState = rememberScrollState()
    val refreshPlaceholderAlpha = if (refreshActive) {
        deviceRefreshPlaceholderAlpha()
    } else {
        1f
    }
    LaunchedEffect(refreshActive) {
        if (refreshActive) otherDevicesScrollState.scrollTo(0)
    }
    val keepSheetStillAtListBounds = remember(otherDevicesScrollState) {
        object : NestedScrollConnection {
            private fun consumeBeyondListBounds(deltaY: Float): Float {
                val draggingPastTop = otherDevicesScrollState.value == 0 && deltaY > 0f
                val draggingPastBottom =
                    otherDevicesScrollState.value == otherDevicesScrollState.maxValue && deltaY < 0f
                return if (draggingPastTop || draggingPastBottom) {
                    deltaY
                } else {
                    0f
                }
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
    val otherDevicesTopFadeAlpha = otherDevicesScrollState.startEdgeFade(enabled = !refreshActive)
    // A large tablet: the routers' tiles scroll on their own under the fixed top.
    val routersScrollState = rememberScrollState()
    LaunchedEffect(refreshActive) {
        if (refreshActive) routersScrollState.scrollTo(0)
    }
    val keepSheetStillAtRoutersBounds = remember(routersScrollState) { keepSheetStillAt(routersScrollState) }
    val routersTopFadeAlpha = routersScrollState.startEdgeFade(enabled = !refreshActive)
    val routersBottomFadeAlpha = routersScrollState.endEdgeFade(enabled = !refreshActive)
    val otherDevicesBottomFadeAlpha = otherDevicesScrollState.endEdgeFade(enabled = !refreshActive)
    // The content moves with the sheet as one piece: its own fade and
    // offset made a second motion after the sheet had nearly stopped.

    InLayoutBottomSheet(
        state = sheetState,
        onDismiss = onDismiss,
        visible = visible,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = {
            AppScaledContent {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    BottomSheetDefaults.DragHandle()
                }
            }
        },
        containerColor = sheetContainerColor,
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
                .height(sheetBodyHeight),
        ) {
            AppScaledContent {
                // A large tablet: two columns: on the left the heading, its
                // buttons, this device and the routers; on the right the other
                // devices, their list the whole height.
                val twoColumns = com.tobevpn.app.presentation.theme.isLargeTabletLayout()
                val header: @Composable () -> Unit = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.devices_title),
                                style = fixedLayoutTextStyle(MaterialTheme.typography.headlineSmall),
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (state.maxDevices == 0) {
                                    stringResource(
                                        R.string.devices_count_unlimited,
                                        devicesCount,
                                    )
                                } else {
                                    stringResource(
                                        R.string.devices_count,
                                        devicesCount,
                                        state.maxDevices,
                                    )
                                },
                                style = fixedLayoutTextStyle(MaterialTheme.typography.bodyMedium),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(
                            onClick = onRefresh,
                            enabled = !state.isLoading,
                        ) {
                            SpinningRefreshIcon(
                                spinning = refreshing,
                                contentDescription = stringResource(R.string.devices_refresh),
                                tint = refreshIconColor,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Button(
                            onClick = onScanQr,
                            enabled = !refreshing && canLinkMoreDevices,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                            colors = if (isDark) {
                                ButtonDefaults.buttonColors()
                            } else {
                                ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF3F3F3F),
                                    contentColor = Color.White,
                                )
                            },
                        ) {
                            DeviceActionText(stringResource(R.string.devices_scan_qr))
                        }
                        OutlinedButton(
                            onClick = onEnterCode,
                            enabled = !refreshing && canLinkMoreDevices,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                            colors = if (isDark) {
                                ButtonDefaults.outlinedButtonColors()
                            } else {
                                lightOutlinedButtonColors
                            },
                            border = if (isDark) {
                                ButtonDefaults.outlinedButtonBorder()
                            } else {
                                lightOutlinedButtonBorder
                            },
                        ) {
                            DeviceActionText(stringResource(R.string.devices_enter_code))
                        }
                    }
                    if (!canLinkMoreDevices) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.devices_limit_reached),
                            style = fixedLayoutTextStyle(MaterialTheme.typography.bodySmall),
                            color = MaterialTheme.colorScheme.error,
                        )
                    }

                    state.errorMessage?.let { message ->
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = message,
                            style = fixedLayoutTextStyle(MaterialTheme.typography.bodySmall),
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.clickable { onClearError() },
                        )
                    }
                }
                val thisAndRouters: @Composable ColumnScope.() -> Unit = {
                    Column(if (twoColumns) Modifier else swapFade) {
                        if (refreshActive) {
                            Text(
                                text = stringResource(R.string.devices_this_device),
                                style = fixedLayoutTextStyle(MaterialTheme.typography.titleSmall),
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Box(if (twoColumns) swapFadeCard else Modifier) {
                            LinkedDeviceLoadingCard(
                                alpha = refreshPlaceholderAlpha,
                                isCurrent = true,
                                matchTextHeight = twoColumns,
                            )
                            }
                            Spacer(modifier = Modifier.height(20.dp))
                        } else {
                            currentDevice?.let { device ->
                                Text(
                                    text = stringResource(R.string.devices_this_device),
                                    style = fixedLayoutTextStyle(MaterialTheme.typography.titleSmall),
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Box(if (twoColumns) swapFadeCard else Modifier) {
                                LinkedDeviceCard(
                                    device = device,
                                    isCurrent = true,
                                    isBusy = false,
                                    onDisconnect = askDisconnect,
                                )
                                }
                                Spacer(modifier = Modifier.height(20.dp))
                            }
                        }
                    }

                    Column(if (twoColumns) Modifier.weight(1f, fill = false) else swapFade) {
                        // The routers keep their section while refreshing, with placeholders.
                        if (routerDevices.isNotEmpty() || gatewayHere != null) {
                            Text(
                                text = stringResource(
                                    if (routerDevices.size + (if (gatewayHere != null) 1 else 0) > 1) {
                                        R.string.devices_routers
                                    } else {
                                        R.string.devices_router
                                    },
                                ),
                                style = fixedLayoutTextStyle(MaterialTheme.typography.titleSmall),
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            if (twoColumns) {
                                // A large tablet: the routers as tiles, two to a row, as the other devices.
                                val routerHereMeta = if (gatewayHere != null) {
                                    when {
                                        linkedHere != null -> listOfNotNull(
                                            routerHere.model?.takeIf { it != linkedHere.name },
                                            stringResource(R.string.router_this_network),
                                        ).joinToString(" • ")
                                        notCurrent.any { it.inferredKind() == DeviceKind.Router && isRouterHere(it) } ->
                                            stringResource(R.string.router_card_installed)
                                        routerHere.openWrt -> stringResource(R.string.router_card_protect_home)
                                        routerHere.firmware == "keenetic" -> stringResource(R.string.router_card_keenetic)
                                        else -> gatewayHere
                                    }
                                } else ""
                                val routerHereTitle = if (gatewayHere != null) {
                                    linkedHere?.name ?: routerHere.model ?: stringResource(R.string.router_not_detected)
                                } else ""
                                val otherNetwork = stringResource(R.string.router_other_network)
                                val items: List<@Composable () -> Unit> = if (refreshActive) {
                                    List(routerDevices.size + (if (gatewayHere != null) 1 else 0)) {
                                        { LinkedDeviceLoadingTile(alpha = refreshPlaceholderAlpha) }
                                    }
                                } else {
                                    listOfNotNull<@Composable () -> Unit>(
                                        if (gatewayHere != null) {
                                            { RouterHereTile(title = routerHereTitle, meta = routerHereMeta, onClick = onOpenRouter) }
                                        } else null,
                                    ) + routerDevices.map { device ->
                                        {
                                            LinkedDeviceTile(
                                                device = device,
                                                isBusy = state.busyDeviceId == device.deviceId,
                                                onDisconnect = askDisconnect,
                                                subtitle = if (gatewayHere != null) otherNetwork else null,
                                            )
                                        }
                                    }
                                }
                                // Only the tiles scroll (the heading, buttons and this
                                // device stay put), faded at the edges, with arrows.
                                Box(modifier = Modifier.weight(1f, fill = false).fillMaxWidth()) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .verticalFadingEdges(
                                                topAlpha = routersTopFadeAlpha,
                                                bottomAlpha = routersBottomFadeAlpha,
                                                fadeHeight = 38.dp,
                                            )
                                            .nestedScroll(keepSheetStillAtRoutersBounds)
                                            .verticalScroll(routersScrollState)
                                            .then(swapFadeCard)
                                            .padding(bottom = 12.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        items.chunked(2).forEach { pair ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            ) {
                                                pair.forEach { item -> Box(modifier = Modifier.weight(1f).fillMaxHeight()) { item() } }
                                                if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                                            }
                                        }
                                    }
                                    VerticalScrollEdgeArrow(
                                        alpha = routersTopFadeAlpha,
                                        isTop = true,
                                        modifier = Modifier.align(Alignment.TopCenter).padding(top = 2.dp),
                                    )
                                    VerticalScrollEdgeArrow(
                                        alpha = routersBottomFadeAlpha,
                                        isTop = false,
                                        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 2.dp),
                                    )
                                }
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    if (refreshActive) {
                                        repeat(routerDevices.size + (if (gatewayHere != null) 1 else 0)) {
                                            LinkedDeviceLoadingCard(alpha = refreshPlaceholderAlpha, isCurrent = false)
                                        }
                                    } else {
                                        if (gatewayHere != null) {
                                            RouterHereCard(
                                                title = linkedHere?.name ?: routerHere.model
                                                    ?: stringResource(R.string.router_not_detected),
                                                meta = when {
                                                    linkedHere != null -> listOfNotNull(
                                                        routerHere.model?.takeIf { it != linkedHere.name },
                                                        stringResource(R.string.router_this_network),
                                                    ).joinToString(" • ")
                                                    // ToBeVPN runs on it, set up from another device.
                                                    notCurrent.any { it.inferredKind() == DeviceKind.Router && isRouterHere(it) } ->
                                                        stringResource(R.string.router_card_installed)
                                                    routerHere.openWrt -> stringResource(R.string.router_card_protect_home)
                                                    routerHere.firmware == "keenetic" -> stringResource(R.string.router_card_keenetic)
                                                    else -> gatewayHere
                                                },
                                                // The sheet slides away first, then the Router
                                                // section comes in; it slides back on return.
                                                onClick = {
                                                    // The sheet is part of this screen: it
                                                    // leaves with it and is there on return.
                                                    onOpenRouter()
                                                },
                                            )
                                        }
                                        routerDevices.forEach { device ->
                                            LinkedDeviceCard(
                                                device = device,
                                                isCurrent = false,
                                                isBusy = state.busyDeviceId == device.deviceId,
                                                onDisconnect = askDisconnect,
                                                subtitle = if (gatewayHere != null) stringResource(R.string.router_other_network) else null,
                                            )
                                        }
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(20.dp))
                        }
                    }
                }
                val otherTitle: @Composable () -> Unit = {
                    Text(
                        text = stringResource(R.string.devices_other_devices),
                        style = fixedLayoutTextStyle(MaterialTheme.typography.titleSmall),
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        modifier = swapFade,
                    )
                }
                val otherList: @Composable ColumnScope.() -> Unit = {
                    if (!refreshActive && otherDevices.isEmpty()) {
                        Text(
                            text = stringResource(R.string.devices_empty),
                            style = fixedLayoutTextStyle(MaterialTheme.typography.bodyMedium),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 24.dp).then(swapFade),
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalFadingEdges(
                                        topAlpha = otherDevicesTopFadeAlpha,
                                        bottomAlpha = otherDevicesBottomFadeAlpha,
                                        fadeHeight = 38.dp,
                                    ),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .nestedScroll(keepSheetStillAtListBounds)
                                        .verticalScroll(otherDevicesScrollState)
                                        .then(swapFade)
                                        // The scrolling viewport spans the entire sheet. Cards keep
                                        // the same 24.dp side insets as the fixed content above.
                                        .padding(horizontal = 24.dp, vertical = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    if (refreshActive) {
                                        repeat(3) {
                                            LinkedDeviceLoadingCard(
                                                alpha = refreshPlaceholderAlpha,
                                                isCurrent = false,
                                            )
                                        }
                                    } else {
                                        otherDevices.forEach { device ->
                                            LinkedDeviceCard(
                                                device = device,
                                                isCurrent = false,
                                                isBusy = state.busyDeviceId == device.deviceId,
                                                onDisconnect = askDisconnect,
                                            )
                                        }
                                    }
                                }
                            }

                            VerticalScrollEdgeArrow(
                                alpha = otherDevicesTopFadeAlpha,
                                isTop = true,
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .padding(top = 2.dp),
                            )
                            VerticalScrollEdgeArrow(
                                alpha = otherDevicesBottomFadeAlpha,
                                isTop = false,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 2.dp),
                            )
                        }
                    }
                }
                if (twoColumns) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .navigationBarsPadding()
                            .padding(bottom = 8.dp),
                    ) {
                        // The other devices on the left, the heading, this device and the routers on the right.
                        Column(
                            modifier = Modifier
                                .weight(1.35f)
                                .fillMaxHeight(),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                // Stays put while the list refreshes (only the tiles swap).
                                Text(
                                    text = stringResource(R.string.devices_other_devices),
                                    // A little smaller than «Устройства» opposite.
                                    style = fixedLayoutTextStyle(MaterialTheme.typography.titleLarge),
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                // The count in the column's top right corner.
                                if (otherDevices.isNotEmpty()) {
                                    Spacer(modifier = Modifier.weight(1f))
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                                            .padding(horizontal = 10.dp, vertical = 2.dp),
                                    ) {
                                        Text(
                                            text = otherDevices.size.toString(),
                                            style = fixedLayoutTextStyle(MaterialTheme.typography.labelLarge),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            if (!refreshActive && otherDevices.isEmpty()) {
                                otherList()
                            } else {
                                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .verticalFadingEdges(
                                                topAlpha = otherDevicesTopFadeAlpha,
                                                bottomAlpha = otherDevicesBottomFadeAlpha,
                                                fadeHeight = 38.dp,
                                            )
                                            .nestedScroll(keepSheetStillAtListBounds)
                                            .verticalScroll(otherDevicesScrollState)
                                            .then(swapFade)
                                            .padding(horizontal = 24.dp, vertical = 12.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        val tiles: List<LinkedDeviceDto?> = if (refreshActive) List(4) { null } else otherDevices
                                        tiles.chunked(2).forEach { pair ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            ) {
                                                pair.forEach { device ->
                                                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                                        if (device == null) {
                                                            LinkedDeviceLoadingTile(alpha = refreshPlaceholderAlpha)
                                                        } else {
                                                            LinkedDeviceTile(
                                                                device = device,
                                                                isBusy = state.busyDeviceId == device.deviceId,
                                                                onDisconnect = askDisconnect,
                                                            )
                                                        }
                                                    }
                                                }
                                                if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                                            }
                                        }
                                    }
                                    VerticalScrollEdgeArrow(
                                        alpha = otherDevicesTopFadeAlpha,
                                        isTop = true,
                                        modifier = Modifier.align(Alignment.TopCenter).padding(top = 2.dp),
                                    )
                                    VerticalScrollEdgeArrow(
                                        alpha = otherDevicesBottomFadeAlpha,
                                        isTop = false,
                                        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 2.dp),
                                    )
                                }
                            }
                        }
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .fillMaxHeight()
                                .padding(vertical = 8.dp)
                                .background(MaterialTheme.colorScheme.outlineVariant),
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .padding(horizontal = 24.dp),
                        ) {
                            header()
                            Spacer(modifier = Modifier.height(20.dp))
                            HorizontalDivider()
                            Spacer(modifier = Modifier.height(20.dp))
                            thisAndRouters()
                        }
                    }
                } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .navigationBarsPadding()
                        .padding(bottom = 8.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp),
                    ) {
                    header()

                    Spacer(modifier = Modifier.height(20.dp))
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(20.dp))

                    thisAndRouters()

                    // Fades with the blocks above it: it moves when they swap.
                    otherTitle()
                    Spacer(modifier = Modifier.height(8.dp))
                    }

                    otherList()
                }
                }
            }
        }
    }
}

@Composable
private fun DeviceActionText(text: String) {
    Text(
        text = text,
        modifier = Modifier.fillMaxWidth(),
        style = fixedLayoutTextStyle(MaterialTheme.typography.labelLarge),
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun deviceRefreshPlaceholderAlpha(): Float {
    val transition = rememberInfiniteTransition(label = "devices-refresh")
    val alpha by transition.animateFloat(
        initialValue = 0.42f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 720),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "devices-placeholder-alpha",
    )
    return alpha
}

@Composable
private fun LinkedDeviceLoadingCard(
    alpha: Float,
    isCurrent: Boolean,
    // The bars as tall as the real lines of text, so the card is as tall as the real one.
    matchTextHeight: Boolean = false,
) {
    val isDark = LocalAppDarkTheme.current
    val placeholderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f)
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = if (isDark) {
            CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            )
        } else {
            CardDefaults.cardColors(
                containerColor = BrandSoftCardFill,
            )
        },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .alpha(alpha),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(placeholderColor),
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                if (matchTextHeight) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.56f)
                            .clip(RoundedCornerShape(6.dp))
                            .background(placeholderColor),
                    ) {
                        Text(" ", style = fixedLayoutTextStyle(MaterialTheme.typography.titleSmall), color = Color.Transparent)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.38f)
                            .clip(RoundedCornerShape(6.dp))
                            .background(placeholderColor),
                    ) {
                        Text(" ", style = fixedLayoutTextStyle(MaterialTheme.typography.bodyMedium), color = Color.Transparent)
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.56f)
                            .height(18.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(placeholderColor),
                    )
                    Spacer(modifier = Modifier.height(7.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.38f)
                            .height(15.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(placeholderColor),
                    )
                }
            }
            Spacer(modifier = Modifier.width(16.dp))
            Box(
                modifier = Modifier
                    .width(if (isCurrent) 126.dp else 132.dp)
                    .height(if (isCurrent) 16.dp else 40.dp)
                    .clip(RoundedCornerShape(if (isCurrent) 6.dp else 12.dp))
                    .background(placeholderColor),
            )
        }
    }
}

@Composable
private fun LinkedDeviceCard(
    device: LinkedDeviceDto,
    isCurrent: Boolean,
    isBusy: Boolean,
    onDisconnect: (String) -> Unit,
    subtitle: String? = null,
) {
    val isDark = LocalAppDarkTheme.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = if (isDark) {
            CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            )
        } else {
            CardDefaults.cardColors(
                containerColor = BrandSoftCardFill,
            )
        },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DeviceKindIcon(device.inferredKind())
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = deviceTitle(device),
                    style = fixedLayoutTextStyle(MaterialTheme.typography.titleSmall),
                    fontWeight = FontWeight.SemiBold,
                    color = if (isDark) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        Color.Black
                    },
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = subtitle ?: deviceSubtitle(device),
                    style = fixedLayoutTextStyle(MaterialTheme.typography.bodyMedium),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )

                val timestamp = device.lastSeenAt ?: device.linkedAt
                if (timestamp != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(
                            R.string.devices_last_active,
                            formatDeviceDate(timestamp),
                        ),
                        style = fixedLayoutTextStyle(MaterialTheme.typography.bodySmall),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

            }

            Spacer(modifier = Modifier.width(16.dp))
            if (isCurrent) {
                Text(
                    text = stringResource(R.string.devices_current_badge),
                    style = fixedLayoutTextStyle(MaterialTheme.typography.labelMedium),
                    color = VpnGreen,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            } else {
                FilledTonalButton(
                    onClick = { onDisconnect(device.deviceId) },
                    enabled = !isBusy,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.68f),
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.LinkOff,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.devices_disconnect),
                        style = fixedLayoutTextStyle(MaterialTheme.typography.labelLarge),
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun AppFilterRow(
    state: AppFilterState,
    onClick: () -> Unit,
) {
    val subtitle = when (state.mode) {
        AppFilterMode.OFF ->
            stringResource(R.string.app_filter_subtitle_off)
        AppFilterMode.WHITELIST ->
            stringResource(R.string.app_filter_subtitle_whitelist, state.selectedPackages.size)
        AppFilterMode.BLACKLIST ->
            stringResource(R.string.app_filter_subtitle_blacklist, state.selectedPackages.size)
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.settings_app_filter),
                    style = fixedLayoutTextStyle(MaterialTheme.typography.titleMedium),
                    fontWeight = FontWeight.SemiBold,
                    color = if (isSystemInDarkTheme()) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        Color.Black
                    },
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    subtitle,
                    style = fixedLayoutTextStyle(MaterialTheme.typography.bodyMedium),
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
private fun deviceTitle(device: LinkedDeviceDto): String {
    val kind = device.inferredKind()
    val fallback = when (kind) {
        DeviceKind.Tv -> stringResource(R.string.devices_type_tv)
        DeviceKind.Desktop -> stringResource(R.string.devices_type_desktop)
        DeviceKind.Phone -> stringResource(R.string.devices_type_phone)
        DeviceKind.Router -> stringResource(R.string.devices_type_router)
        DeviceKind.Generic -> stringResource(R.string.devices_type_generic)
    }
    // With personal data hidden the user-given device name (often the
    // owner's name) is skipped in favour of the model.
    val hideName = LocalPersonalDataHidden.current
    if (kind == DeviceKind.Desktop) {
        val name = if (hideName) "" else device.deviceName?.trim().orEmpty()
        if (name.isNotBlank() && !isTechnicalDesktopName(name)) return name
        val model = cleanDesktopModel(device.deviceModel, device.platform)
        if (model.isNotBlank()) return model
        val platform = device.platform?.trim()?.takeIf { it.isNotBlank() }
        return if (platform != null) "$fallback $platform" else fallback
    }
    return device.deviceName?.takeIf { it.isNotBlank() && !hideName }
        ?: device.deviceModel?.takeIf { it.isNotBlank() }
        ?: fallback
}

@Composable
private fun deviceSubtitle(device: LinkedDeviceDto): String {
    val type = when (device.inferredKind()) {
        DeviceKind.Tv -> stringResource(R.string.devices_type_tv)
        DeviceKind.Desktop -> stringResource(R.string.devices_type_desktop)
        DeviceKind.Phone -> stringResource(R.string.devices_type_phone)
        DeviceKind.Router -> stringResource(R.string.devices_type_router)
        DeviceKind.Generic -> stringResource(R.string.devices_type_generic)
    }
    val platform = device.platform?.takeIf { it.isNotBlank() }
    return if (platform != null) "$type • $platform" else type
}

private enum class DeviceKind {
    Phone,
    Desktop,
    Tv,
    Router,
    Generic,
}

private val technicalDesktopNameRegex = Regex("^[a-z0-9][a-z0-9._-]{1,31}$")

private fun LinkedDeviceDto.inferredKind(): DeviceKind {
    val type = deviceType?.trim()?.lowercase(java.util.Locale.ROOT).orEmpty()
    val platform = platform?.trim()?.lowercase(java.util.Locale.ROOT).orEmpty()
    val userAgent = userAgent?.trim()?.lowercase(java.util.Locale.ROOT).orEmpty()
    // A home router with ToBeVPN fetches its subscription with a "/router/"
    // User-Agent and OpenWrt as its OS.
    if (type == "router" || userAgent.contains("/router/") || platform == "openwrt") {
        return DeviceKind.Router
    }
    if (type == "tv" || platform == "android tv" || userAgent.contains("/androidtv/")) {
        return DeviceKind.Tv
    }
    if (
        type == "desktop" ||
        platform == "linux" ||
        platform == "windows" ||
        platform == "macos" ||
        userAgent.contains("/linux/") ||
        userAgent.contains("/windows/") ||
        userAgent.contains("/macos/")
    ) {
        return DeviceKind.Desktop
    }
    // As on PC: what is neither a computer, a TV nor a router is a phone.
    return when {
        type == "phone" || type == "mobile" || type == "android" -> DeviceKind.Phone
        platform == "android" || platform == "ios" || userAgent.contains("/android/") -> DeviceKind.Phone
        else -> DeviceKind.Generic
    }
}

private fun isTechnicalDesktopName(value: String): Boolean =
    technicalDesktopNameRegex.matches(value) && value == value.lowercase(java.util.Locale.ROOT)

private fun cleanDesktopModel(model: String?, platform: String?): String {
    val trimmed = model?.trim().orEmpty()
    if (trimmed.isBlank()) return ""
    val normalized = trimmed.lowercase(java.util.Locale.ROOT)
    val normalizedPlatform = platform?.trim()?.lowercase(java.util.Locale.ROOT).orEmpty()
    if (normalized == "desktop" || normalized == "pc" || normalized == normalizedPlatform) return ""
    return trimmed
}

private fun LinkedDeviceDto.matchesDeviceAliases(aliases: Set<String>): Boolean {
    if (aliases.isEmpty()) return false
    val normalizedAliases = aliases.mapTo(mutableSetOf()) {
        it.trim().lowercase(java.util.Locale.ROOT)
    }
    return listOf(deviceId, hwid).any { value ->
        value?.trim()?.lowercase(java.util.Locale.ROOT) in normalizedAliases
    }
}

private fun formatDeviceDate(epochSeconds: Long): String {
    val sdf = java.text.SimpleDateFormat("dd.MM.yyyy HH:mm", java.util.Locale.getDefault())
    sdf.timeZone = java.util.TimeZone.getDefault()
    return sdf.format(java.util.Date(epochSeconds * 1000))
}

// A block header: a small tinted icon badge next to the title, matching the
// look of the category tiles on the main Settings screen.
@Composable
private fun SectionTitle(icon: ImageVector, accent: Color, title: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(accent.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(20.dp),
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = title,
            style = fixedLayoutTextStyle(MaterialTheme.typography.titleMedium),
            fontWeight = FontWeight.SemiBold,
            color = if (isSystemInDarkTheme()) {
                MaterialTheme.colorScheme.onSurface
            } else {
                Color.Black
            },
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun EmailInput(
    savedEmail: String?,
    emailSaveResult: EmailSaveResult?,
    onSave: (String) -> Unit,
    onClearResult: () -> Unit,
) {
    var isEditing by remember(savedEmail) { mutableStateOf(savedEmail.isNullOrBlank()) }
    val isSaving = emailSaveResult == EmailSaveResult.Saving

    LaunchedEffect(emailSaveResult) {
        if (emailSaveResult == EmailSaveResult.Success) {
            isEditing = false
        }
    }

    if (!isEditing && !savedEmail.isNullOrBlank()) {
        SectionTitle(
            icon = Icons.Filled.Email,
            accent = VpnOrange,
            title = stringResource(R.string.email_label),
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                if (LocalPersonalDataHidden.current) PERSONAL_DATA_MASK else savedEmail,
                style = fixedLayoutTextStyle(TextStyle(fontSize = 15.sp)),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
            FilledTonalIconButton(
                onClick = {
                    onClearResult()
                    isEditing = true
                },
                colors = if (isSystemInDarkTheme()) {
                    IconButtonDefaults.filledTonalIconButtonColors()
                } else {
                    IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = Color(0xFFD8D8D8),
                        contentColor = Color.Black,
                    )
                },
            ) {
                Icon(
                    imageVector = Icons.Filled.Edit,
                    contentDescription = stringResource(R.string.email_change),
                )
            }
        }
        return
    }

    var email by remember(savedEmail) { mutableStateOf(savedEmail.orEmpty()) }
    var isError by remember { mutableStateOf(false) }

    SectionTitle(
        icon = Icons.Filled.Email,
        accent = VpnOrange,
        title = stringResource(R.string.email_label),
    )
    Spacer(modifier = Modifier.height(8.dp))
    Text(
        stringResource(R.string.email_subscription_hint),
        style = fixedLayoutTextStyle(MaterialTheme.typography.bodySmall),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(modifier = Modifier.height(8.dp))
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth(),
    ) {
        OutlinedTextField(
            value = email,
            onValueChange = {
                email = it
                isError = false
                if (emailSaveResult == EmailSaveResult.Error) onClearResult()
            },
            textStyle = fixedLayoutTextStyle(MaterialTheme.typography.bodyLarge),
            placeholder = {
                Text(
                    text = stringResource(R.string.email_label),
                    style = fixedLayoutTextStyle(MaterialTheme.typography.bodyMedium),
                )
            },
            leadingIcon = {
                Icon(
                    Icons.Filled.Email,
                    contentDescription = null,
                )
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            isError = isError || emailSaveResult == EmailSaveResult.Error,
            modifier = Modifier
                .weight(1f)
                .align(Alignment.CenterVertically),
            enabled = !isSaving,
            shape = RoundedCornerShape(14.dp),
            colors = settingsInputFieldColors(),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Button(
            onClick = {
                val trimmed = email.trim()
                if (trimmed.contains("@") && trimmed.contains(".")) {
                    onSave(trimmed)
                } else {
                    isError = true
                }
            },
            enabled = !isSaving && email.isNotBlank(),
            modifier = Modifier.align(Alignment.CenterVertically),
            shape = RoundedCornerShape(14.dp),
            colors = if (isSystemInDarkTheme()) {
                ButtonDefaults.buttonColors()
            } else {
                ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF3F3F3F),
                    contentColor = Color.White,
                )
            },
        ) {
            if (isSaving) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                )
            } else {
                DialogButtonText(stringResource(R.string.ok))
            }
        }
    }
    if (emailSaveResult == EmailSaveResult.Error) {
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            stringResource(R.string.email_save_error),
            style = fixedLayoutTextStyle(MaterialTheme.typography.bodySmall),
            color = MaterialTheme.colorScheme.error,
        )
    }
    if (!savedEmail.isNullOrBlank()) {
        Spacer(modifier = Modifier.height(4.dp))
        TextButton(
            onClick = {
                onClearResult()
                isEditing = false
            },
            colors = if (isSystemInDarkTheme()) {
                ButtonDefaults.textButtonColors()
            } else {
                ButtonDefaults.textButtonColors(contentColor = Color.Black)
            },
        ) {
            DialogButtonText(stringResource(R.string.cancel))
        }
    }
}

@Composable
private fun settingsInputFieldColors() = if (isSystemInDarkTheme()) {
    OutlinedTextFieldDefaults.colors()
} else {
    OutlinedTextFieldDefaults.colors(
        focusedBorderColor = Color(0xFF3F3F3F),
        focusedLabelColor = Color(0xFF3F3F3F),
        cursorColor = Color(0xFF3F3F3F),
        focusedTextColor = Color.Black,
        unfocusedTextColor = Color.Black,
        focusedTrailingIconColor = Color(0xFF3F3F3F),
        unfocusedTrailingIconColor = Color(0xFF5F5F5F),
    )
}

/**
 * Asks before a device leaves the account, with "Reset the subscription
 * link" on by default: a removed device that kept the link could otherwise
 * connect with it again and come back.
 */
@Composable
private fun UnlinkDeviceDialog(
    deviceName: String,
    onConfirm: (resetSubscription: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val darkTheme = LocalAppDarkTheme.current
    val dialogShape = RoundedCornerShape(28.dp)
    var resetLink by rememberSaveable { mutableStateOf(true) }
    AppAlertDialog(
        modifier = Modifier.border(
            width = 1.dp,
            color = if (darkTheme) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.18f),
            shape = dialogShape,
        ),
        onDismissRequest = onDismiss,
        shape = dialogShape,
        containerColor = if (darkTheme) {
            MaterialTheme.colorScheme.surfaceContainer
        } else {
            MaterialTheme.colorScheme.surface
        },
        icon = {
            Icon(
                imageVector = Icons.Default.LinkOff,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
            )
        },
        title = {
            Text(
                text = stringResource(R.string.devices_unlink_title),
                style = fixedLayoutTextStyle(MaterialTheme.typography.headlineSmall),
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    text = stringResource(R.string.devices_unlink_text, deviceName),
                    style = fixedLayoutTextStyle(MaterialTheme.typography.bodyMedium),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                        .toggleable(
                            value = resetLink,
                            role = Role.Checkbox,
                            onValueChange = { resetLink = it },
                        )
                        .padding(end = 14.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Checkbox(
                        checked = resetLink,
                        onCheckedChange = null,
                        modifier = Modifier.padding(12.dp),
                    )
                    Column(modifier = Modifier.padding(top = 12.dp)) {
                        Text(
                            text = stringResource(R.string.reset_link_option),
                            style = fixedLayoutTextStyle(MaterialTheme.typography.titleSmall),
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(
                                if (resetLink) R.string.reset_link_option_on else R.string.reset_link_option_off,
                            ),
                            style = fixedLayoutTextStyle(MaterialTheme.typography.bodySmall),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        },
        confirmButton = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp),
                    shape = RoundedCornerShape(13.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp),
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
                    onClick = { onConfirm(resetLink) },
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp),
                    shape = RoundedCornerShape(13.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                ) {
                    Text(
                        text = stringResource(R.string.devices_unlink_confirm),
                        style = fixedLayoutTextStyle(MaterialTheme.typography.labelLarge),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        },
        dismissButton = {},
    )
}

/** The device type as a rounded icon tile, as on PC. */
/**
 * A large tablet's other device: a tile (two to a row) with its icon large,
 * the name over two lines, the kind and when it was last seen; its
 * «Отключить» (as on the rows) in the top corner, beside the icon.
 */
@Composable
private fun LinkedDeviceTile(
    device: LinkedDeviceDto,
    isBusy: Boolean,
    onDisconnect: (String) -> Unit,
    subtitle: String? = null,
) {
    val isDark = LocalAppDarkTheme.current
    Card(
        modifier = Modifier.fillMaxSize(),
        shape = RoundedCornerShape(18.dp),
        colors = if (isDark) {
            CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
        } else {
            CardDefaults.cardColors(containerColor = BrandSoftCardFill)
        },
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = when (device.inferredKind()) {
                            DeviceKind.Tv -> Icons.Outlined.Tv
                            DeviceKind.Desktop -> Icons.Outlined.Computer
                            DeviceKind.Router -> Icons.Outlined.Router
                            DeviceKind.Phone, DeviceKind.Generic -> Icons.Outlined.Smartphone
                        },
                        contentDescription = null,
                        modifier = Modifier.size(26.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                FilledTonalButton(
                    onClick = { onDisconnect(device.deviceId) },
                    enabled = !isBusy,
                    modifier = Modifier.widthIn(min = 44.dp).defaultMinSize(minWidth = 44.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.68f),
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        // Only the icon: the button keeps its shape and colour.
                        Icon(
                            imageVector = Icons.Default.LinkOff,
                            contentDescription = stringResource(R.string.devices_disconnect),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = deviceTitle(device),
                style = fixedLayoutTextStyle(MaterialTheme.typography.titleSmall),
                fontWeight = FontWeight.SemiBold,
                color = if (isDark) MaterialTheme.colorScheme.onSurface else Color.Black,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle ?: deviceSubtitle(device),
                style = fixedLayoutTextStyle(MaterialTheme.typography.bodyMedium),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val timestamp = device.lastSeenAt ?: device.linkedAt
            if (timestamp != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.devices_last_active, formatDeviceDate(timestamp)),
                    style = fixedLayoutTextStyle(MaterialTheme.typography.bodySmall),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** Keeps the sheet still when a list inside it is dragged past its ends. */
private fun keepSheetStillAt(state: androidx.compose.foundation.ScrollState): NestedScrollConnection =
    object : NestedScrollConnection {
        private fun beyond(deltaY: Float): Float {
            val pastTop = state.value == 0 && deltaY > 0f
            val pastBottom = state.value == state.maxValue && deltaY < 0f
            return if (pastTop || pastBottom) deltaY else 0f
        }
        override fun onPreScroll(available: Offset, source: NestedScrollSource) = Offset(0f, beyond(available.y))
        override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource) = Offset(0f, beyond(available.y))
        override suspend fun onPreFling(available: Velocity) = Velocity(0f, beyond(available.y))
        override suspend fun onPostFling(consumed: Velocity, available: Velocity) = Velocity(0f, beyond(available.y))
    }

/** A large tablet: a tile's placeholder while the list refreshes, shaped as a tile. */
@Composable
private fun LinkedDeviceLoadingTile(alpha: Float) {
    val isDark = LocalAppDarkTheme.current
    val placeholderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f)
    Card(
        modifier = Modifier.fillMaxSize(),
        shape = RoundedCornerShape(18.dp),
        colors = if (isDark) {
            CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
        } else {
            CardDefaults.cardColors(containerColor = BrandSoftCardFill)
        },
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp).alpha(alpha)) {
            Row(verticalAlignment = Alignment.Top) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(placeholderColor),
                )
                Spacer(modifier = Modifier.weight(1f))
                Box(
                    modifier = Modifier
                        .size(width = 44.dp, height = 36.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(placeholderColor),
                )
            }
            // The bars as tall as the real tile's lines, so the tile is as tall as a real one.
            Spacer(modifier = Modifier.height(14.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.62f)
                    .clip(RoundedCornerShape(6.dp))
                    .background(placeholderColor),
            ) {
                Text(" ", style = fixedLayoutTextStyle(MaterialTheme.typography.titleSmall), color = Color.Transparent)
            }
            Spacer(modifier = Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.42f)
                    .clip(RoundedCornerShape(6.dp))
                    .background(placeholderColor),
            ) {
                Text(" ", style = fixedLayoutTextStyle(MaterialTheme.typography.bodyMedium), color = Color.Transparent)
            }
        }
    }
}

/** A large tablet: the router of this network as a tile; opens the Router section. */
@Composable
private fun RouterHereTile(title: String, meta: String, onClick: () -> Unit) {
    val isDark = LocalAppDarkTheme.current
    Card(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = if (isDark) {
            CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
        } else {
            CardDefaults.cardColors(containerColor = BrandSoftCardFill)
        },
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Router,
                        contentDescription = null,
                        modifier = Modifier.size(26.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = title,
                style = fixedLayoutTextStyle(MaterialTheme.typography.titleSmall),
                fontWeight = FontWeight.SemiBold,
                color = if (isDark) MaterialTheme.colorScheme.onSurface else Color.Black,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = meta,
                style = fixedLayoutTextStyle(MaterialTheme.typography.bodyMedium),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun DeviceKindIcon(kind: DeviceKind) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = when (kind) {
                DeviceKind.Tv -> Icons.Outlined.Tv
                DeviceKind.Desktop -> Icons.Outlined.Computer
                DeviceKind.Router -> Icons.Outlined.Router
                DeviceKind.Phone, DeviceKind.Generic -> Icons.Outlined.Smartphone
            },
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** The router of the phone's current network: opens the Router section. */
@Composable
private fun RouterHereCard(title: String, meta: String, onClick: () -> Unit) {
    val isDark = LocalAppDarkTheme.current
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isDark) MaterialTheme.colorScheme.surfaceContainerHigh else BrandSoftCardFill,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DeviceKindIcon(DeviceKind.Router)
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                // A new name (renamed on the Router screen or elsewhere) fades in.
                FadingText(
                    text = title,
                    style = fixedLayoutTextStyle(MaterialTheme.typography.titleSmall),
                    fontWeight = FontWeight.SemiBold,
                    color = if (isDark) MaterialTheme.colorScheme.onSurface else Color.Black,
                )
                Spacer(modifier = Modifier.height(4.dp))
                FadingText(
                    text = meta,
                    style = fixedLayoutTextStyle(MaterialTheme.typography.bodyMedium),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** After this screen's own transition, the devices sheet is prepared hidden. */
private const val DEVICES_SHEET_WARMUP_MS = 1_200L
