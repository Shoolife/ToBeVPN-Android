package com.tobevpn.app.presentation.settings

import androidx.compose.foundation.layout.absoluteOffset
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SettingsBackupRestore
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import com.tobevpn.app.newyear.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.tobevpn.app.BuildConfig
import com.tobevpn.app.R
import com.tobevpn.app.billing.LocalExternalPurchasesAllowed
import com.tobevpn.app.billing.paymentUnavailableMessage
import com.tobevpn.app.domain.model.AuthState
import com.tobevpn.app.domain.model.ProfileNameDisplay
import com.tobevpn.app.domain.model.UserPlan
import com.tobevpn.app.presentation.components.AVATAR_INSET
import com.tobevpn.app.presentation.components.LocalPersonalDataHidden
import com.tobevpn.app.presentation.components.PERSONAL_DATA_MASK
import com.tobevpn.app.presentation.components.SETTINGS_AVATAR_SIZE
import com.tobevpn.app.presentation.components.SubscriptionExpiryUrgency
import com.tobevpn.app.presentation.components.avatarRequest
import com.tobevpn.app.presentation.components.fixedLayoutTextStyle
import com.tobevpn.app.presentation.components.rememberAvatarSizePx
import com.tobevpn.app.presentation.components.subscriptionExpiryUrgency
import com.tobevpn.app.presentation.components.verticalScrollWithCues
import com.tobevpn.app.presentation.components.withSmallerEmoji
import com.tobevpn.app.presentation.theme.AppScaledContent
import com.tobevpn.app.presentation.theme.SettingsTransferAccent
import com.tobevpn.app.presentation.theme.VpnBlue
import com.tobevpn.app.presentation.theme.VpnGreen
import com.tobevpn.app.presentation.theme.VpnOrange
import com.tobevpn.app.presentation.theme.VpnRed
import java.io.File
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onNavigateToAuth: () -> Unit,
    onNavigateToPersonalization: () -> Unit,
    onNavigateToAdvanced: () -> Unit,
    onNavigateToSupport: () -> Unit,
    onNavigateToAbout: () -> Unit,
    onNavigateToReferrals: () -> Unit,
    onNavigateToPromocodes: () -> Unit,
    onNavigateToSettingsTransfer: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val authState by viewModel.authState.collectAsStateWithLifecycle()
    val nameDisplay by viewModel.profileNameDisplay.collectAsStateWithLifecycle()
    val avatarLoading by viewModel.avatarLoading.collectAsStateWithLifecycle()
    var showLogoutConfirm by remember { mutableStateOf(false) }
    val barTitle: @Composable () -> Unit = {
            SettingsSingleLineText(
                text = stringResource(R.string.settings),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
        }
    val barBack: @Composable () -> Unit = {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.back),
                )
            }
        }
        // Sign out lives in the top-right corner of the screen, mirroring
        // the back button — only shown while signed in.
    val barActions: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {
            AnimatedVisibility(
                visible = authState is AuthState.Authenticated,
                enter = fadeIn(tween(ACCOUNT_CARD_FADE_IN_MS)),
                exit = fadeOut(tween(ACCOUNT_CARD_FADE_OUT_MS)),
            ) {
                IconButton(onClick = { showLogoutConfirm = true }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = stringResource(R.string.logout),
                        tint = if (isSystemInDarkTheme()) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            Color.Black
                        },
                    )
                }
            }
        }
    Scaffold(
            topBar = {
                // A large tablet: the title alone, in the middle.
                if (com.tobevpn.app.presentation.theme.isLargeTabletLayout()) {
                    // Back and sign out stand beside the blocks, mid-height (below).
                    androidx.compose.material3.CenterAlignedTopAppBar(
                        title = {
                            SettingsSingleLineText(
                                text = stringResource(R.string.settings),
                                style = MaterialTheme.typography.titleLarge.copy(fontSize = 28.sp),
                                fontWeight = FontWeight.Bold,
                            )
                        },
                    )
                } else {
                    TopAppBar(
                        title = barTitle,
                        navigationIcon = barBack,
                        actions = barActions,
                    )
                }
            },
        ) { paddingValues ->
            // A large tablet: everything fits, so it stands in the middle of the screen.
            val largeTablet = com.tobevpn.app.presentation.theme.isLargeTabletLayout()
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(horizontal = 16.dp)
                    .then(if (largeTablet) Modifier else Modifier.verticalScrollWithCues(rememberScrollState())),
                verticalArrangement = if (largeTablet) Arrangement.Center else Arrangement.Top,
            ) {
                // A large tablet: three columns: the account over the first
                // two beside Personalization, then the sections three to a row
                // (Export and import a tile among them).
                if (largeTablet) {
                    val promoTint = if (isSystemInDarkTheme()) PromocodeAccent else PromocodeAccentOnLight
                    // Narrower than the screen, in its middle: the sections' tiles
                    // not stretched across the whole width.
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                    // Back and sign out: tabs bulging from the screen's sides, mid-height.
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        SideEdgeTab(
                            fromLeft = true,
                            icon = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back),
                            onClick = onBack,
                            modifier = Modifier.offset(x = (-16).dp),
                        )
                    }
                    Row(
                        modifier = Modifier
                            .widthIn(max = 960.dp)
                            .height(IntrinsicSize.Min),
                        // The account apart from the sections: a wider gap than between the tiles.
                        horizontalArrangement = Arrangement.spacedBy(96.dp),
                    ) {
                        // The account: a tall card on the left, the whole height.
                        AccountCard(
                            authState = authState,
                            nameDisplay = nameDisplay,
                            avatarLoading = avatarLoading,
                            onNavigateToAuth = onNavigateToAuth,
                            vertical = true,
                            modifier = Modifier.weight(1.22f).fillMaxHeight(),
                        )
                        // The sections two to a row, Export and import across the bottom.
                        Column(
                            modifier = Modifier.weight(1.2f),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                SettingsCategoryTile(
                                    icon = Icons.Filled.Palette,
                                    accent = AccentViolet,
                                    label = stringResource(R.string.settings_personalization),
                                    description = stringResource(R.string.settings_personalization_desc),
                                    onClick = onNavigateToPersonalization,
                                    tileHeight = TABLET_TILE_HEIGHT,
                                )
                                SettingsCategoryTile(
                                    icon = Icons.Filled.Tune,
                                    accent = VpnBlue,
                                    label = stringResource(R.string.settings_advanced),
                                    description = stringResource(R.string.settings_advanced_desc),
                                    onClick = onNavigateToAdvanced,
                                    tileHeight = TABLET_TILE_HEIGHT,
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                SettingsCategoryTile(
                                    icon = Icons.Filled.SupportAgent,
                                    accent = VpnGreen,
                                    label = stringResource(R.string.settings_support),
                                    description = stringResource(R.string.settings_support_desc),
                                    onClick = onNavigateToSupport,
                                    tileHeight = TABLET_TILE_HEIGHT,
                                )
                                SettingsCategoryTile(
                                    icon = Icons.Filled.GroupAdd,
                                    accent = ReferralAccent,
                                    label = stringResource(R.string.settings_referrals),
                                    description = stringResource(R.string.settings_referrals_desc),
                                    onClick = onNavigateToReferrals,
                                    tileHeight = TABLET_TILE_HEIGHT,
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                SettingsCategoryTile(
                                    icon = Icons.Filled.LocalOffer,
                                    accent = PromocodeAccent,
                                    iconTint = promoTint,
                                    label = stringResource(R.string.settings_promocodes),
                                    description = stringResource(R.string.settings_promocodes_desc),
                                    onClick = onNavigateToPromocodes,
                                    tileHeight = TABLET_TILE_HEIGHT,
                                )
                                SettingsCategoryTile(
                                    icon = Icons.Filled.Info,
                                    accent = VpnOrange,
                                    label = stringResource(R.string.about),
                                    description = stringResource(R.string.settings_about_desc),
                                    onClick = onNavigateToAbout,
                                    tileHeight = TABLET_TILE_HEIGHT,
                                )
                            }
                            SettingsTransferNavigationCard(onClick = onNavigateToSettingsTransfer)
                        }
                    }
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                        androidx.compose.animation.AnimatedVisibility(
                            visible = authState is AuthState.Authenticated,
                            enter = fadeIn(tween(ACCOUNT_CARD_FADE_IN_MS)),
                            exit = fadeOut(tween(ACCOUNT_CARD_FADE_OUT_MS)),
                            modifier = Modifier.offset(x = 16.dp),
                        ) {
                            SideEdgeTab(
                                fromLeft = false,
                                icon = Icons.AutoMirrored.Filled.Logout,
                                contentDescription = stringResource(R.string.logout),
                                onClick = { showLogoutConfirm = true },
                            )
                        }
                    }
                    }
                } else {
                    AccountCard(
                        authState = authState,
                        nameDisplay = nameDisplay,
                        avatarLoading = avatarLoading,
                        onNavigateToAuth = onNavigateToAuth,
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Two-column category grid. Keep About in the bottom-right tile;
                    // Promocodes occupies the matching bottom-left position.
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            SettingsCategoryTile(
                                icon = Icons.Filled.Palette,
                                accent = AccentViolet,
                                label = stringResource(R.string.settings_personalization),
                                description = stringResource(R.string.settings_personalization_desc),
                                onClick = onNavigateToPersonalization,
                            )
                            SettingsCategoryTile(
                                icon = Icons.Filled.Tune,
                                accent = VpnBlue,
                                label = stringResource(R.string.settings_advanced),
                                description = stringResource(R.string.settings_advanced_desc),
                                onClick = onNavigateToAdvanced,
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            SettingsCategoryTile(
                                icon = Icons.Filled.SupportAgent,
                                accent = VpnGreen,
                                label = stringResource(R.string.settings_support),
                                description = stringResource(R.string.settings_support_desc),
                                onClick = onNavigateToSupport,
                            )
                            SettingsCategoryTile(
                                icon = Icons.Filled.GroupAdd,
                                accent = ReferralAccent,
                                label = stringResource(R.string.settings_referrals),
                                description = stringResource(R.string.settings_referrals_desc),
                                onClick = onNavigateToReferrals,
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            SettingsCategoryTile(
                                icon = Icons.Filled.LocalOffer,
                                accent = PromocodeAccent,
                                iconTint = if (isSystemInDarkTheme()) {
                                    PromocodeAccent
                                } else {
                                    PromocodeAccentOnLight
                                },
                                label = stringResource(R.string.settings_promocodes),
                                description = stringResource(R.string.settings_promocodes_desc),
                                onClick = onNavigateToPromocodes,
                            )
                            SettingsCategoryTile(
                                icon = Icons.Filled.Info,
                                accent = VpnOrange,
                                label = stringResource(R.string.about),
                                description = stringResource(R.string.settings_about_desc),
                                onClick = onNavigateToAbout,
                            )
                        }
                        SettingsTransferNavigationCard(onClick = onNavigateToSettingsTransfer)
                    }

                }

                // A large tablet: none, so back stands where it does on About (mid-screen).
                if (!largeTablet) Spacer(modifier = Modifier.height(16.dp))
            }
    }

    // Confirm before signing out — logout wipes the local session and needs a
    // fresh Telegram login to undo. Rendered in-composition (not a platform
    // Dialog window, which pops in/out abruptly) so it fades + scales smoothly.
    LogoutConfirmDialog(
        visible = showLogoutConfirm,
        onConfirm = {
            showLogoutConfirm = false
            viewModel.logout()
        },
        onDismiss = { showLogoutConfirm = false },
    )
    // The avatar wreaths' picker (New Year), over the whole screen.
    com.tobevpn.app.newyear.WreathPickerHost()
}

@Composable
private fun SettingsTransferNavigationCard(onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(92.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(SettingsTransferAccent.copy(alpha = 0.18f), RoundedCornerShape(13.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Filled.SettingsBackupRestore,
                    contentDescription = null,
                    tint = SettingsTransferAccent,
                    modifier = Modifier.size(24.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                SettingsSingleLineText(
                    text = stringResource(R.string.settings_transfer_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isSystemInDarkTheme()) MaterialTheme.colorScheme.onSurface else Color.Black,
                )
                Spacer(Modifier.height(2.dp))
                SettingsSingleLineText(
                    text = stringResource(R.string.settings_transfer_settings_description),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

// Confirm dialog in a real Dialog window (covers the whole screen, top bar
// included) but with an animated scrim + card so it fades and scales in/out
// smoothly instead of the abrupt pop of a plain AlertDialog. The transition
// state keeps it composed through the exit animation before the window closes.
@Composable
private fun LogoutConfirmDialog(
    visible: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AppConfirmDialog(
        visible = visible,
        title = stringResource(R.string.logout_confirm_title),
        message = stringResource(R.string.logout_confirm_message),
        confirmText = stringResource(R.string.logout),
        dismissText = stringResource(R.string.cancel),
        onConfirm = onConfirm,
        onDismiss = onDismiss,
    )
}

/**
 * The app's confirm window (logging out, the Keenetic offer): a title, a
 * message and two wide buttons, the secondary one outlined.
 */
@Composable
internal fun AppConfirmDialog(
    visible: Boolean,
    title: String,
    message: String,
    confirmText: String,
    dismissText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val darkTheme = isSystemInDarkTheme()
    val dialogTextColor = if (darkTheme) {
        MaterialTheme.colorScheme.onSurface
    } else {
        Color.Black
    }
    // Same secondary button treatment as the restart-required dialog.
    val secondaryButtonColors = if (darkTheme) {
        ButtonDefaults.outlinedButtonColors()
    } else {
        ButtonDefaults.outlinedButtonColors(contentColor = Color.Black)
    }
    val secondaryButtonBorder = if (darkTheme) {
        ButtonDefaults.outlinedButtonBorder()
    } else {
        BorderStroke(1.dp, Color(0xFFD6D6D6))
    }
    val transitionState = remember { MutableTransitionState(false) }
    transitionState.targetState = visible
    if (transitionState.currentState || transitionState.targetState) {
        Dialog(
            onDismissRequest = onDismiss,
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                // The scrim is drawn by Compose so the dialog can fade smoothly.
                // Let that full-screen layer extend behind the status and navigation
                // bars as well; otherwise their undimmed backgrounds form a sharp
                // horizontal boundary above and below the app content.
                decorFitsSystemWindows = false,
            ),
        ) {
            AppScaledContent {
                // Kill the Dialog window's built-in dim. It isn't animated and only
                // clears when the window is torn down (after our fade finishes), so
                // leaving it on makes the scrim linger a beat after the card is gone
                // — reads as a two-step, laggy close. We draw our own animated scrim
                // below instead, so everything fades out together.
                val dialogWindow = (LocalView.current.parent as? DialogWindowProvider)?.window
                SideEffect {
                    dialogWindow?.setDimAmount(0f)
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        // Tap outside the card dismisses; no ripple on the scrim.
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onDismiss,
                        ),
                    contentAlignment = Alignment.Center,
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
                    AnimatedVisibility(
                        visibleState = transitionState,
                        enter = fadeIn(tween(180)) + scaleIn(tween(180), initialScale = 0.9f),
                        // Match the scrim's exit duration exactly so the card and the
                        // dimming fade out together instead of in two visible steps.
                        exit = fadeOut(tween(180)) + scaleOut(tween(180), targetScale = 0.9f),
                    ) {
                        Surface(
                            modifier = Modifier
                                .padding(horizontal = 40.dp)
                                // Bounded like AppAlertDialog (the restart-required
                                // dialog): without a max width the card stretches to
                                // the full tablet screen and the text lines sprawl.
                                .widthIn(min = 280.dp, max = 560.dp)
                                .fillMaxWidth()
                                // Swallow taps so clicking the card doesn't dismiss it.
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = {},
                                ),
                            shape = RoundedCornerShape(28.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            tonalElevation = 6.dp,
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                            Text(
                                text = title,
                                style = fixedLayoutTextStyle(
                                    MaterialTheme.typography.headlineSmall,
                                ),
                                color = dialogTextColor,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = message,
                                style = fixedLayoutTextStyle(
                                    MaterialTheme.typography.bodyMedium,
                                ),
                                color = dialogTextColor,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Spacer(modifier = Modifier.height(24.dp))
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
                                    colors = secondaryButtonColors,
                                    border = secondaryButtonBorder,
                                    contentPadding = PaddingValues(horizontal = 12.dp),
                                ) {
                                    Text(
                                        text = dismissText,
                                        style = fixedLayoutTextStyle(
                                            MaterialTheme.typography.labelLarge,
                                        ),
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Button(
                                    onClick = onConfirm,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(46.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = if (darkTheme) {
                                        ButtonDefaults.buttonColors()
                                    } else {
                                        ButtonDefaults.buttonColors(
                                            containerColor = Color(0xFF3F3F3F),
                                            contentColor = Color.White,
                                        )
                                    },
                                    contentPadding = PaddingValues(horizontal = 12.dp),
                                ) {
                                    Text(
                                        text = confirmText,
                                        style = fixedLayoutTextStyle(
                                            MaterialTheme.typography.labelLarge,
                                        ),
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
}

@Composable
internal fun AccountCard(
    authState: AuthState,
    nameDisplay: ProfileNameDisplay,
    avatarLoading: Boolean,
    onNavigateToAuth: () -> Unit,
    /** A large tablet: a tall card on the left, everything stacked and centred. */
    vertical: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val now = System.currentTimeMillis()
    // Accent colour drives the top glow, keyed to how much of the subscription
    // is left: green with plenty of time, orange when it's running low, red
    // when it's almost gone or expired. Plans without an expiry (e.g. admin)
    // stay green; a not-signed-in card is blue.
    val targetAccentColor = when (authState) {
        is AuthState.Authenticated -> when {
            authState.plan == UserPlan.EXPIRED -> VpnRed
            authState.planExpiresAt != null -> {
                when (subscriptionExpiryUrgency(authState.planExpiresAt, now)) {
                    SubscriptionExpiryUrgency.CRITICAL -> VpnRed
                    SubscriptionExpiryUrgency.WARNING -> VpnOrange
                    SubscriptionExpiryUrgency.NORMAL -> VpnGreen
                }
            }
            else -> VpnGreen
        }
        AuthState.Anonymous -> VpnBlue
    }
    val accentColor by animateColorAsState(
        targetValue = targetAccentColor,
        animationSpec = tween(ACCOUNT_CARD_FADE_IN_MS + ACCOUNT_CARD_FADE_OUT_MS),
        label = "accountAccent",
    )
    val titleColor = if (isSystemInDarkTheme()) MaterialTheme.colorScheme.onSurface else Color.Black
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(if (vertical) 20.dp else 16.dp),
    ) {
        Box(
            contentAlignment = if (vertical) Alignment.Center else Alignment.TopStart,
            // Soft accent glow at the top, tinted by the plan tier — gives the
            // card a premium "membership" feel behind the horizontal layout.
            modifier = Modifier
                .fillMaxWidth()
                .then(if (vertical) Modifier.fillMaxHeight() else Modifier)
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0f to accentColor.copy(alpha = 0.16f),
                            0.75f to Color.Transparent,
                        ),
                    ),
                )
                // Vertical padding only — the authenticated layout splits the
                // full card width into two halves that line up with the tile
                // columns below, so it must reach the card edges.
                .padding(vertical = 18.dp),
        ) {
            // Signing out (or in) swaps the whole card: cross-fade it and let
            // the card resize smoothly instead of jumping to the new layout.
            AnimatedContent(
                targetState = authState,
                modifier = if (vertical) Modifier.fillMaxSize() else Modifier,
                contentKey = { it is AuthState.Authenticated },
                transitionSpec = {
                    fadeIn(tween(ACCOUNT_CARD_FADE_IN_MS, delayMillis = ACCOUNT_CARD_FADE_OUT_MS)) togetherWith
                        fadeOut(tween(ACCOUNT_CARD_FADE_OUT_MS)) using
                        SizeTransform(clip = false)
                },
                label = "accountCard",
            ) { cardState ->
                val authState = cardState
                when (authState) {
                    is AuthState.Anonymous -> {
                        val isDark = isSystemInDarkTheme()
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                ProfileAvatar(photoUrl = null, size = 97.dp)
                                Spacer(modifier = Modifier.width(16.dp))
                                Text(
                                    text = stringResource(R.string.not_authorized),
                                    style = fixedLayoutTextStyle(
                                        MaterialTheme.typography.titleSmall,
                                    ),
                                    fontWeight = FontWeight.SemiBold,
                                    color = titleColor,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = onNavigateToAuth,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp),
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
                                SettingsSingleLineText(
                                    text = stringResource(R.string.login_action),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                        }
                    }

                    is AuthState.Authenticated -> {
                        val serverPlanName = authState.planDisplayName?.takeIf {
                            it.isNotBlank() && authState.plan != UserPlan.EXPIRED
                        }
                        // The plan pill describes the plan itself and therefore does
                        // not change colour as the expiry date approaches. The date
                        // and the card glow carry the remaining-time indication.
                        val planLabel = when (authState.plan) {
                            UserPlan.ADMIN, UserPlan.PAID ->
                                serverPlanName ?: stringResource(R.string.plan_unknown_name)
                            UserPlan.EXPIRED -> stringResource(R.string.plan_expired)
                            UserPlan.FREE_TRIAL -> serverPlanName ?: stringResource(R.string.plan_free)
                        }
                        val planPillColor = when (authState.plan) {
                            UserPlan.ADMIN, UserPlan.PAID -> VpnGreen
                            UserPlan.FREE_TRIAL -> VpnOrange
                            UserPlan.EXPIRED -> VpnRed
                        }
                        val personalDataHidden = LocalPersonalDataHidden.current
                        // Full name + @username parsed from the panel; rendered
                        // according to the user's Personalization choice.
                        val fullName = authState.name?.takeIf { it.isNotBlank() }
                        val handle = authState.username
                            ?.takeIf { it.isNotBlank() }
                            ?.let { "@${it.removePrefix("@")}" }
                        // Overlay layout: the avatar is centred in the left half of
                        // the card (so it sits over the "Персонализация" tile below),
                        // while the plan/ID/date are a separate layer centred in the
                        // space to the RIGHT of the avatar. Two side-by-side columns
                        // can't do this because the label area starts mid-left-half.
                        val identity: @Composable () -> Unit = {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    val avatarSize = if (vertical) SETTINGS_AVATAR_SIZE * 1.4f else SETTINGS_AVATAR_SIZE
                                    // Snowballs at one's own avatar (New Year decor).
                                    com.tobevpn.app.newyear.AvatarFunBox(size = avatarSize) {
                                        ProfileAvatar(
                                            photoUrl = authState.photoUrl.takeUnless { personalDataHidden },
                                            // The tall card (a large tablet): bigger still.
                                            size = avatarSize,
                                            loading = avatarLoading && !personalDataHidden,
                                        )
                                    }
                                    if (!personalDataHidden) {
                                        Spacer(modifier = Modifier.height(if (vertical) 14.dp else 8.dp))
                                        ProfileNameBlock(
                                            mode = nameDisplay,
                                            fullName = fullName,
                                            handle = handle,
                                            telegramId = authState.telegramId,
                                            color = titleColor,
                                        )
                                    }
                                }
                        }
                        /** part: 0 all, 1 the pill and ID, 2 the expiry (the tall card shows them apart). */
                        val plan: @Composable (part: Int) -> Unit = { part ->
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    if (part != 2) {
                                    if (vertical) {
                                        // The tall card enlarges all a third: the plan's pill only a little.
                                        val d = androidx.compose.ui.platform.LocalDensity.current
                                        androidx.compose.runtime.CompositionLocalProvider(
                                            androidx.compose.ui.platform.LocalDensity provides
                                                androidx.compose.ui.unit.Density(d.density / 1.35f * 1.157f, d.fontScale),
                                        ) {
                                            PlanPill(text = planLabel, color = planPillColor)
                                        }
                                    } else {
                                        PlanPill(text = planLabel, color = planPillColor)
                                    }
                                    Spacer(modifier = Modifier.height(if (vertical) 10.dp else 6.dp))
                                    Text(
                                        text = if (personalDataHidden) {
                                            "ID $PERSONAL_DATA_MASK"
                                        } else {
                                            "ID ${authState.telegramId}"
                                        },
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable(enabled = !personalDataHidden) {
                                                val clipboard = context.getSystemService(
                                                    Context.CLIPBOARD_SERVICE,
                                                ) as ClipboardManager
                                                clipboard.setPrimaryClip(
                                                    ClipData.newPlainText(
                                                        "Telegram ID",
                                                        authState.telegramId.toString(),
                                                    ),
                                                )
                                            }
                                            .padding(horizontal = 8.dp, vertical = 4.dp),
                                        style = fixedLayoutTextStyle(
                                            if (vertical) {
                                                MaterialTheme.typography.bodySmall.copy(fontSize = 11.4.sp)
                                            } else {
                                                MaterialTheme.typography.bodySmall
                                            },
                                        ),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    }
                                    if (part != 1) {
                                    if (authState.plan == UserPlan.EXPIRED) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        val externalPurchasesAllowed = LocalExternalPurchasesAllowed.current
                                        Text(
                                            text = if (externalPurchasesAllowed) {
                                                stringResource(R.string.renew_in_bot)
                                            } else {
                                                paymentUnavailableMessage()
                                            },
                                            style = fixedLayoutTextStyle(
                                                MaterialTheme.typography.bodySmall,
                                            ),
                                            color = VpnRed,
                                            textAlign = TextAlign.Center,
                                            maxLines = if (externalPurchasesAllowed) 1 else 3,
                                            softWrap = !externalPurchasesAllowed,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    } else if (
                                        (authState.plan == UserPlan.ADMIN || authState.plan == UserPlan.PAID) &&
                                        authState.planExpiresAt != null
                                    ) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        val expiresLabel = stringResource(R.string.expires)
                                        val expiresDate = formatDate(authState.planExpiresAt)
                                        val expiresDateColor = when (
                                            subscriptionExpiryUrgency(authState.planExpiresAt, now)
                                        ) {
                                            SubscriptionExpiryUrgency.CRITICAL -> VpnRed
                                            SubscriptionExpiryUrgency.WARNING -> VpnOrange
                                            SubscriptionExpiryUrgency.NORMAL ->
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                        val expiresText = buildAnnotatedString {
                                            append(expiresLabel)
                                            append(" ")
                                            pushStyle(SpanStyle(color = expiresDateColor))
                                            append(expiresDate)
                                            pop()
                                        }
                                        Text(
                                            text = expiresText,
                                            style = fixedLayoutTextStyle(
                                                MaterialTheme.typography.bodySmall,
                                            ),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    }
                                }
                        }
                        if (vertical) {
                            // The tall card has room: the avatar and all under it a
                            // third bigger (laid out bigger, not just drawn so).
                            val base = androidx.compose.ui.platform.LocalDensity.current
                            androidx.compose.runtime.CompositionLocalProvider(
                                androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(
                                    density = base.density * 1.35f,
                                    fontScale = base.fontScale,
                                ),
                            ) {
                                // The photo and name up top, the plan down below.
                                Column(
                                    modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Spacer(modifier = Modifier.weight(0.2f))
                                    identity()
                                    Spacer(modifier = Modifier.weight(1f).heightIn(min = 16.dp))
                                    plan(1)
                                    // The expiry apart, at the very bottom.
                                    Spacer(modifier = Modifier.weight(0.6f).heightIn(min = 12.dp))
                                    // Smaller than the rest of the tall card.
                                    val dExp = androidx.compose.ui.platform.LocalDensity.current
                                    androidx.compose.runtime.CompositionLocalProvider(
                                        androidx.compose.ui.platform.LocalDensity provides
                                            androidx.compose.ui.unit.Density(dExp.density / 1.35f * 1.1f, dExp.fontScale),
                                    ) { plan(2) }
                                    Spacer(modifier = Modifier.height(6.dp))
                                }
                            }
                        } else {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.5f)
                                    .align(Alignment.CenterStart),
                                contentAlignment = Alignment.Center,
                            ) {
                                identity()
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.6f)
                                    .align(Alignment.CenterEnd),
                                contentAlignment = Alignment.Center,
                            ) {
                                plan(0)
                            }
                        }
                        }
                    }
                }
            }
            // The achievements had: a gold badge in the corner, opening their list.
            val achievements by com.tobevpn.app.newyear.NewYear.achievements.collectAsStateWithLifecycle()
            var achievementsOpen by remember { mutableStateOf(false) }
            val achievementsShown = com.tobevpn.app.newyear.NewYear.state.collectAsStateWithLifecycle().value.achievementsShown
            // Fades and grows in with the first achievement (and out when switched off).
            androidx.compose.animation.AnimatedVisibility(
                visible = achievements.isNotEmpty() && achievementsShown,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .absoluteOffset(y = (-8).dp)
                    .padding(end = 10.dp),
                enter = androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(400)) +
                    androidx.compose.animation.scaleIn(androidx.compose.animation.core.tween(400), initialScale = 0.6f),
                exit = androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(300)) +
                    androidx.compose.animation.scaleOut(androidx.compose.animation.core.tween(300), targetScale = 0.6f),
            ) {
                com.tobevpn.app.newyear.AchievementsBadge(
                    count = maxOf(1, achievements.size),
                    onClick = { achievementsOpen = true },
                )
            }
            if (achievementsOpen) {
                com.tobevpn.app.newyear.AchievementsDialog(achievements, onDismiss = { achievementsOpen = false })
            }
        }
    }
}

// Big centred profile-name label (a name or an @username). Full width + centred
// text keeps every entry on the same axis so animated swaps don't shift.
@Composable
private fun ProfileNameText(text: String, color: Color) {
    Text(
        text = text,
        modifier = Modifier.fillMaxWidth(),
        style = fixedLayoutTextStyle(
            MaterialTheme.typography.titleLarge.copy(
                fontSize = 20.sp,
                lineHeight = TextUnit.Unspecified,
            ),
        ),
        fontWeight = FontWeight.SemiBold,
        color = color,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Center,
    )
}

// Renders the text under the avatar per the chosen ProfileNameDisplay mode.
@Composable
private fun ProfileNameBlock(
    mode: ProfileNameDisplay,
    fullName: String?,
    handle: String?,
    telegramId: Long,
    color: Color,
) {
    val id = "ID $telegramId"
    when (mode) {
        ProfileNameDisplay.USERNAME -> ProfileNameText(handle ?: fullName ?: id, color)
        ProfileNameDisplay.NAME -> ProfileNameText(fullName ?: handle ?: id, color)
        ProfileNameDisplay.BOTH -> {
            ProfileNameText(fullName ?: handle ?: id, color)
            if (fullName != null && handle != null) {
                Text(
                    text = handle,
                    modifier = Modifier.fillMaxWidth(),
                    style = fixedLayoutTextStyle(
                        MaterialTheme.typography.bodyMedium.copy(
                            lineHeight = TextUnit.Unspecified,
                        ),
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
        }
        ProfileNameDisplay.ANIMATED -> {
            val labels = buildList {
                fullName?.let { add(it) }
                handle?.let { add(it) }
                if (isEmpty()) add(id)
            }
            CyclingProfileName(labels = labels, color = color)
        }
    }
}

// One line that cross-fades between the entries every few seconds. A single
// entry renders statically. Uses a fade-through (out, then in) so the two
// labels never overlap at half opacity — that mid-transition dip reads as janky.
@Composable
private fun CyclingProfileName(labels: List<String>, color: Color) {
    if (labels.size <= 1) {
        ProfileNameText(labels.firstOrNull().orEmpty(), color)
        return
    }
    var index by remember(labels) { mutableIntStateOf(0) }
    LaunchedEffect(labels) {
        while (true) {
            delay(5000)
            index = (index + 1) % labels.size
        }
    }
    AnimatedContent(
        targetState = index,
        transitionSpec = {
            fadeIn(animationSpec = tween(durationMillis = 900, delayMillis = 600)) togetherWith
                fadeOut(animationSpec = tween(durationMillis = 600))
        },
        label = "profileName",
    ) { i ->
        ProfileNameText(labels[i.coerceIn(labels.indices)], color)
    }
}

// Plan shown as a rounded neutral pill. Only the text carries the plan-state
// accent, so the pill is not confused with the remaining-time indication.
/**
 * A large tablet: back or sign out as a tab bulging from the screen's side,
 * a half-round edge towards the middle; the whole tab is pressed.
 */
@Composable
internal fun SideEdgeTab(
    fromLeft: Boolean,
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = if (fromLeft) {
        RoundedCornerShape(topEnd = 60.dp, bottomEnd = 60.dp)
    } else {
        RoundedCornerShape(topStart = 60.dp, bottomStart = 60.dp)
    }
    Box(
        modifier = modifier
            .size(width = 60.dp, height = 200.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            modifier = Modifier
                .size(30.dp)
                .offset(x = if (fromLeft) (-3).dp else 3.dp),
            tint = if (isSystemInDarkTheme()) MaterialTheme.colorScheme.onSurfaceVariant else Color.Black,
        )
    }
}

@Composable
private fun PlanPill(text: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(percent = 50))
            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f))
            .padding(horizontal = 16.dp, vertical = 7.dp),
    ) {
        Text(
            text = withSmallerEmoji(text),
            style = fixedLayoutTextStyle(
                MaterialTheme.typography.titleSmall.copy(
                    lineHeight = TextUnit.Unspecified,
                ),
            ),
            fontWeight = FontWeight.SemiBold,
            color = color,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

// Circular Telegram profile avatar. Shows a person-glyph placeholder until the
// photo loads; the AsyncImage is drawn over the placeholder and covers it once
// the bitmap arrives, so a null/blank URL or a load error keeps the glyph
// visible.
@Composable
private fun ProfileAvatar(photoUrl: String?, size: Dp, loading: Boolean = false) {
    // Neutral, theme-adaptive ring: near-white on dark, soft grey on light —
    // reads cleanly on both without picking up a plan accent.
    val ringColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.22f)
    // Stable File instance so recompositions don't re-issue the Coil request.
    val avatarFile = remember(photoUrl) {
        photoUrl?.takeIf { it.isNotBlank() }?.let { File(it) }
    }
    Box(
        // Outer ring + a small inset gap, then the inner avatar circle. Keeping
        // the ring on the outer box (with padding) means the photo sits inside
        // it rather than covering it.
        modifier = Modifier
            .size(size)
            .border(2.5.dp, ringColor, CircleShape)
            .padding(AVATAR_INSET)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Filled.Person,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(size * 0.5f),
        )
        if (avatarFile != null) {
            // photoUrl is a local file path (cached avatar), decoded at the
            // drawn size; AppNavHost warms the same request beforehand.
            val context = LocalContext.current
            val sizePx = rememberAvatarSizePx(size)
            val request = remember(avatarFile, sizePx) { avatarRequest(context, avatarFile, sizePx) }
            AsyncImage(
                model = request,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
            )
        }
        // Loading spinner while the avatar is (re)downloading. A dim scrim over
        // an existing photo makes it read clearly as "refreshing".
        if (loading) {
            if (avatarFile != null) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(Color.Black.copy(alpha = 0.35f)),
                )
            }
            CircularProgressIndicator(
                modifier = Modifier.size(size * 0.4f),
                strokeWidth = 2.5.dp,
                color = if (avatarFile == null) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    Color.White
                },
            )
        }
    }
}

// Personalization has no matching brand accent, so it gets a soft violet that
// still reads as on-brand next to the green/blue/orange of the other tiles.
private val AccentViolet = Color(0xFF8B7CF6)
private val ReferralAccent = Color(0xFFE65C9C)
// Saved fallback from visual review: dark #26C6DA, light #0097A7.
private val PromocodeAccent = Color(0xFFE57373)
private val PromocodeAccentOnLight = Color(0xFFC84C4C)

@Composable
private fun SettingsWideCategoryCard(
    icon: ImageVector,
    accent: Color,
    label: String,
    description: String,
    onClick: () -> Unit,
) {
    val titleColor = if (isSystemInDarkTheme()) {
        MaterialTheme.colorScheme.onSurface
    } else {
        Color.Black
    }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 80.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(accent.copy(alpha = 0.18f), RoundedCornerShape(15.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(27.dp),
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                SettingsSingleLineText(
                    text = label,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = titleColor,
                )
                Spacer(modifier = Modifier.height(3.dp))
                SettingsSingleLineText(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .background(
                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                        CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

/** A large tablet: the sections' tiles (as tall as on a phone). */
private val TABLET_TILE_HEIGHT = 150.dp

@Composable
private fun RowScope.SettingsCategoryTile(
    icon: ImageVector,
    accent: Color,
    iconTint: Color = accent,
    label: String,
    description: String,
    onClick: () -> Unit,
    tileHeight: Dp = 150.dp,
) {
    val titleColor = if (isSystemInDarkTheme()) {
        MaterialTheme.colorScheme.onSurface
    } else {
        Color.Black
    }
    Card(
        modifier = Modifier
            .weight(1f)
            .height(tileHeight)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(accent.copy(alpha = 0.18f), RoundedCornerShape(13.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(24.dp),
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                // Chevron in its own soft circle so it balances the coloured
                // icon badge instead of floating as a stray glyph.
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .background(
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                            CircleShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.weight(1f))
            SettingsSingleLineText(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = titleColor,
            )
            Spacer(modifier = Modifier.height(2.dp))
            SettingsSingleLineText(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SettingsSingleLineText(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    fontWeight: FontWeight? = null,
    color: Color = Color.Unspecified,
    textAlign: TextAlign? = null,
) {
    Text(
        text = text,
        modifier = modifier,
        style = fixedLayoutTextStyle(style),
        fontWeight = fontWeight,
        color = color,
        textAlign = textAlign,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
internal fun InfoRow(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = valueColor,
        )
    }
}

internal fun formatDate(epochMillis: Long): String {
    val sdf = java.text.SimpleDateFormat("dd.MM.yyyy", java.util.Locale.getDefault())
    sdf.timeZone = java.util.TimeZone.getDefault()
    return sdf.format(java.util.Date(epochMillis))
}

private const val ACCOUNT_CARD_FADE_IN_MS = 350
private const val ACCOUNT_CARD_FADE_OUT_MS = 200
