package com.tobevpn.app.newyear

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.tappableElement
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.tobevpn.app.R
import com.tobevpn.app.data.remote.BotApi
import com.tobevpn.app.data.remote.dto.YearlyRewardDto
import com.tobevpn.app.data.remote.dto.YearlyStatsDto
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import javax.inject.Inject
import kotlin.math.PI
import kotlin.math.absoluteValue
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

// «Ваш 2026 с ToBeVPN»: the account's year from the server
// (GET api/user/stats/yearly), as stories over the whole screen: each slide
// its own colours, snow behind, the figures counting up; turned by the
// reader only (a tap on the right or a swipe goes on, on the left back).
// From 1 to 14 January by the phone's own clock and time zone (each at their
// own midnight), in place of the countdown to Santa's workshop.

sealed interface YearSummaryState {
    data object Loading : YearSummaryState
    data class Ready(val stats: YearlyStatsDto, val local: LocalYear = LocalYear()) : YearSummaryState
    /** The device is not linked to Telegram (403) or the account is not found (404). */
    data object NoAccount : YearSummaryState
    data object Failed : YearSummaryState
}

/** One of the server's six gifts, for the debug time travel only (none in release builds: [DebugGifts]). */
private val DEBUG_REWARD: YearlyRewardDto?
    get() = DebugGifts.all.getOrNull(NewYear.debugGift.coerceIn(0, (DebugGifts.all.size - 1).coerceAtLeast(0)))

sealed interface GiftState {
    data object Idle : GiftState
    data object Activating : GiftState
    data object Done : GiftState
    /** [invalid]: the server refused the code (taken, expired); else a network failure. */
    data class Failed(val invalid: Boolean) : GiftState
}

/** What the phone itself knows of the year: its speed tests, the New Year's secrets found. */
data class LocalYear(
    val speedTests: Int = 0,
    val bestMbps: Double = 0.0,
    val bestPingMs: Long = -1,
    val achievements: List<String> = emptyList(),
    /** The user's invite link, for «Пригласить друга» on the last slide. */
    val referralUrl: String? = null,
    /** The first name from Telegram, and the cached Telegram photo (a file). */
    val firstName: String? = null,
    val avatar: String? = null,
)

@HiltViewModel
class YearSummaryViewModel @Inject constructor(
    private val botApi: BotApi,
    private val prefsDataStore: com.tobevpn.app.data.local.PrefsDataStore,
    private val authRepository: com.tobevpn.app.data.repository.AuthRepository,
    private val promocodeRepository: com.tobevpn.app.data.repository.PromocodeRepository,
    private val vpnRepository: com.tobevpn.app.data.repository.VpnRepository,
    private val connectionManager: com.tobevpn.app.vpn.VpnConnectionManager,
) : ViewModel() {
    private val _gift = MutableStateFlow<GiftState>(GiftState.Idle)
    val gift: StateFlow<GiftState> = _gift.asStateFlow()

    /**
     * «Активировать новогодний подарок»: the reward's code through the app's
     * own promo-code activation (it keeps one request_id per code for a safe
     * replay after a lost answer, and runs one activation at a time). After
     * a failure the summary is read again: it may have gone through after all.
     */
    fun activateGift() {
        val code = (_state.value as? YearSummaryState.Ready)?.stats?.reward?.code
            ?: DEBUG_REWARD?.code?.takeIf { NewYear.debugFakeReward }
            ?: return
        if (_gift.value == GiftState.Activating || _gift.value == GiftState.Done) return
        _gift.value = GiftState.Activating
        viewModelScope.launch {
            if (NewYear.debugFakeReward && code == DEBUG_REWARD?.code) {
                delay(1200) // as if the server took a moment; nothing is sent
                markClaimed()
                _gift.value = GiftState.Done
                return@launch
            }
            try {
                promocodeRepository.activate(code)
                markClaimed()
                _gift.value = GiftState.Done
                refreshAccount()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val invalid = (e as? retrofit2.HttpException)?.code() == 400
                _gift.value = if (claimedOnServer()) {
                    GiftState.Done
                } else {
                    GiftState.Failed(invalid)
                }
            }
        }
    }

    private fun markClaimed() {
        val ready = _state.value as? YearSummaryState.Ready ?: return
        val reward = ready.stats.reward ?: return // the debug sample: the gift state says it is done
        _state.value = ready.copy(stats = ready.stats.copy(reward = reward.copy(claimed = true)))
    }

    private suspend fun claimedOnServer(): Boolean = try {
        val reward = botApi.getYearlyStats(NewYear.summaryYear()).body()?.data?.reward
        if (reward?.claimed == true) markClaimed()
        reward?.claimed == true
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        false
    }

    /** The gift added days and reset the traffic: the subscription and servers anew. */
    private suspend fun refreshAccount() {
        val connected = connectionManager.connectionState.value is com.tobevpn.app.domain.model.ConnectionState.Connected
        runCatching { authRepository.syncSubscription(overwriteUsage = !connected, force = true) }
        vpnRepository.refreshServers(forceRefresh = true)
    }

    private suspend fun localYear(): LocalYear {
        val year = NewYear.summaryYear()
        val raw = prefsDataStore.speedTestHistoryJson.first()
        var tests = 0
        var best = 0.0
        var ping = -1L
        if (!raw.isNullOrBlank()) runCatching {
            val array = org.json.JSONArray(raw)
            val c = java.util.Calendar.getInstance()
            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                val at = item.optLong("timestamp", 0L)
                if (at <= 0L) continue
                c.timeInMillis = at
                if (c.get(java.util.Calendar.YEAR) != year) continue
                val mbps = item.optDouble("download", 0.0)
                if (!mbps.isFinite() || mbps <= 0.0) continue
                tests++
                if (mbps > best) best = mbps
                val p = item.optLong("ping", -1L)
                if (p >= 0 && (ping < 0 || p < ping)) ping = p
            }
        }
        val link = try {
            botApi.getReferrals(limit = 1).data?.referralUrl?.takeIf { it.isNotBlank() }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
        val auth = authRepository.observeAuthState().first() as? com.tobevpn.app.domain.model.AuthState.Authenticated
        // «Иван» of «Иван Зайчиков»; nothing if it is not a word (an empty name, a lone emoji).
        val first = auth?.name?.trim()?.split(Regex("\\s+"))?.firstOrNull()
            ?.takeIf { it.any(Char::isLetter) && it.length <= 24 }
        val photo = auth?.photoUrl?.takeIf { it.isNotBlank() && java.io.File(it).exists() }
        return LocalYear(tests, best, ping, NewYear.achievements.value.map { it.id }, link, first, photo)
    }

    private val _state = MutableStateFlow<YearSummaryState>(YearSummaryState.Loading)
    val state: StateFlow<YearSummaryState> = _state.asStateFlow()

    // Made as soon as the chip shows on Home (the same instance the window
    // then uses): by the time it is tapped the year is here, no loading.
    init { load() }

    /** Opening the window after a failed fetch: try again. */
    fun retryIfFailed() {
        if (_state.value == YearSummaryState.Failed) load()
    }

    fun load() {
        _state.value = YearSummaryState.Loading
        viewModelScope.launch {
            _state.value = try {
                val response = botApi.getYearlyStats(NewYear.summaryYear())
                val data = response.body()?.data
                when {
                    response.isSuccessful && data != null -> YearSummaryState.Ready(data, localYear())
                    response.code() == 403 || response.code() == 404 -> YearSummaryState.NoAccount
                    else -> YearSummaryState.Failed
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: IOException) {
                YearSummaryState.Failed
            } catch (_: RuntimeException) {
                YearSummaryState.Failed
            }
        }
    }
}

/** In the top bar, 1–14 January: «🎁 Итоги 2026», opens the summary. */
@Composable
fun YearSummaryChip(onClick: () -> Unit) {
    // A large tablet: wider, with words, as the countdown it replaces.
    val big = com.tobevpn.app.presentation.theme.isLargeTabletLayout()
    // A slow golden shimmer across it, so it is noticed.
    val shimmer by rememberInfiniteTransition(label = "chip").animateFloat(
        initialValue = -1f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing)),
        label = "shimmer",
    )
    Row(
        modifier = Modifier
            .padding(horizontal = 8.dp)
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .background(
                Brush.linearGradient(
                    listOf(Color.Transparent, GOLD.copy(alpha = 0.28f), Color.Transparent),
                    start = Offset(shimmer * 300f - 120f, 0f),
                    end = Offset(shimmer * 300f + 120f, 60f),
                ),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = if (big) 26.dp else 10.dp, vertical = if (big) 2.dp else 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("🎁", fontSize = 13.sp)
        Text(
            text = stringResource(if (big) R.string.year_summary_chip_long else R.string.year_summary_chip, NewYear.summaryYear()),
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(start = if (big) 8.dp else 5.dp),
            maxLines = 1,
        )
    }
}

private val ACCENT = Color(0xFF2FE0C0)
private val GOLD = Color(0xFFF5C46B)

/** The slides' colours (top, bottom), each its own. */
private val INTRO = Color(0xFF0A1A3A) to Color(0xFF1B4C8C)
private val DAYS = Color(0xFF04303A) to Color(0xFF0D6670)
private val TRAFFIC = Color(0xFF1E0D46) to Color(0xFF173E9A)
private val PAID = Color(0xFF2E0A2A) to Color(0xFF7A1F4A)
private val FRIENDS = Color(0xFF062E24) to Color(0xFF1C7350)
private val TASKS = Color(0xFF2E1C06) to Color(0xFF8A5212)
private val SPEED = Color(0xFF0A1E3C) to Color(0xFF0F6E8C)
private val TITLE = Color(0xFF241046) to Color(0xFF7A4A10)
private val LETTER = Color(0xFF14233F) to Color(0xFF3B2F63)
private val SECRETS = Color(0xFF0E2A1A) to Color(0xFF6E1A22)
private val FINAL = Color(0xFF26060E) to Color(0xFF9A1C2E)

/** One slide: an emoji, a figure counted up to (and how it is written), what it is, a line under it. */
private data class Slide(
    val colors: Pair<Color, Color>,
    val emoji: String,
    val value: Double?,
    val format: (Double) -> String,
    val title: String,
    val note: String? = null,
    val intro: Boolean = false,
    /** Instead of a figure, a word in the same gold (the title of the year). */
    val word: String? = null,
    /** The user's Telegram photo (a file) in place of the emoji, the emoji on its corner. */
    val avatar: String? = null,
    /** A guess first: the question, then these choices (the real figure among them). */
    val quiz: String? = null,
    val choices: List<Double> = emptyList(),
    /** A letter: the note is its text, set larger and brighter. */
    val letter: Boolean = false,
)

/**
 * The summary over Home: a layer in the app's own window (not a dialog's
 * window, whose making and unmaking jerked the screen on opening and
 * closing). It fades and zooms in; closing plays that backwards while the
 * music fades, then it is gone. Back closes it.
 */
@Composable
fun YearSummaryOverlay(visible: Boolean, onDismiss: () -> Unit) {
    androidx.activity.compose.BackHandler(enabled = visible, onBack = onDismiss)
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(260)) + scaleIn(tween(320, easing = FastOutSlowInEasing), initialScale = 0.94f),
        exit = fadeOut(tween(300, easing = FastOutSlowInEasing)) + scaleOut(tween(300, easing = FastOutSlowInEasing), targetScale = 0.95f),
    ) {
        val closing = transition.targetState != androidx.compose.animation.EnterExitState.Visible
        SummaryContent(closing, onDismiss)
    }
}

@Composable
private fun SummaryContent(closing: Boolean, close: () -> Unit) {
    com.tobevpn.app.presentation.theme.OverDarkBars()
    val viewModel: YearSummaryViewModel = hiltViewModel()
    LaunchedEffect(Unit) { viewModel.retryIfFailed() }
    val state by viewModel.state.collectAsStateWithLifecycle()
    // Three-button navigation (it can be tapped; the gesture line cannot):
    // the summary ends above the buttons, the app's own dark under them, as
    // on every other screen. With gestures it goes to the very bottom.
    val density = androidx.compose.ui.platform.LocalDensity.current
    val buttonsPx = WindowInsets.tappableElement.getBottom(density)
    val buttons = with(density) { buttonsPx.toDp() }
    val bars = with(density) {
        PaddingValues(
            top = WindowInsets.systemBars.getTop(this).toDp(),
            bottom = if (buttonsPx > 0) 0.dp else WindowInsets.systemBars.getBottom(this).toDp(),
        )
    }
    val music = rememberSummaryMusic()
    LaunchedEffect(closing) { if (closing) music?.fadeOut() }
    CompositionLocalProvider(LocalBars provides bars, LocalMusic provides music) {
        Box(
            Modifier
                .fillMaxSize()
                // Nothing under it on Home is touched through it.
                .pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent() } },
        ) {
            if (buttonsPx > 0) {
                Box(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(buttons)
                        .background(MaterialTheme.colorScheme.background),
                )
            }
            Box(Modifier.fillMaxSize().padding(bottom = buttons)) {
                when (val s = state) {
                    is YearSummaryState.Ready -> Stories(s.stats, s.local, close)
                    else -> Box(Modifier.fillMaxSize()) {
                        Backdrop(INTRO)
                        when (s) {
                            // Still on its way (a slow network): the opening's tree and
                            // year, gently breathing, not a spinner; the slides start
                            // as soon as it comes.
                            YearSummaryState.Loading -> Waiting()
                            YearSummaryState.NoAccount -> Message(stringResource(R.string.year_summary_no_account), null)
                            else -> Message(stringResource(R.string.year_summary_failed)) { viewModel.load() }
                        }
                        CloseButton(close)
                    }
                }
            }
        }
    }
}

private val LocalBars = staticCompositionLocalOf { PaddingValues() }

@Composable
private fun BoxScope.CloseButton(onDismiss: () -> Unit) {
    val music = LocalMusic.current
    Row(Modifier.align(Alignment.TopEnd).padding(LocalBars.current).padding(top = 14.dp, end = 4.dp)) {
        if (music != null) {
            IconButton(onClick = { music.toggle() }) {
                Icon(
                    if (music.muted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.9f),
                )
            }
        }
        IconButton(onClick = onDismiss) {
            Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.achievements_close), tint = Color.White.copy(alpha = 0.9f))
        }
    }
}

private val LocalMusic = staticCompositionLocalOf<SummaryMusic?> { null }

/**
 * Music under the summary: «Jingle Bells» (public domain), our own
 * arrangement (res/raw/year_summary_music.ogg, made by
 * tools/music/jingle_bells.py). Debug builds play instead a file put on the
 * phone by hand, if any (Android/data/<app>/files/music/, the first
 * mp3/m4a/ogg/aac/wav/flac there), to try others. It comes in softly and
 * goes round (the track fades in and out by itself) until it is closed; on
 * from the start (the button beside the cross mutes it).
 */
class SummaryMusic(internal val player: android.media.MediaPlayer, startMuted: Boolean) {
    var muted by mutableStateOf(startMuted)
        private set
    var level = 0f
    fun toggle() {
        muted = !muted
        apply()
    }
    fun apply() {
        val v = if (muted) 0f else level
        runCatching { player.setVolume(v, v) }
    }
    /** Closing: down to nothing over the window's own fade. */
    var closing = false
        private set
    suspend fun fadeOut() {
        closing = true
        val from = level
        for (i in 1..10) {
            level = from * (1f - i / 10f)
            apply()
            delay(30)
        }
    }
}

@Composable
internal fun rememberSummaryMusic(
    @androidx.annotation.RawRes track: Int = R.raw.year_summary_music,
    // Only the summary's own track may be swapped for a file in debug.
    tryFile: Boolean = track == R.raw.year_summary_music,
): SummaryMusic? {
    val context = androidx.compose.ui.platform.LocalContext.current
    val file = remember {
        if (!NewYear.preview || !tryFile) null
        else context.getExternalFilesDir("music")?.listFiles()
            ?.filter { it.isFile && it.extension.lowercase() in setOf("mp3", "m4a", "ogg", "aac", "wav", "flac") }
            ?.minByOrNull { it.name }
    }
    val music = remember(file) {
        val player = android.media.MediaPlayer()
        runCatching {
            player.setAudioAttributes(
                android.media.AudioAttributes.Builder()
                    .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                    .setContentType(android.media.AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build(),
            )
            if (file != null) {
                player.setDataSource(file.absolutePath)
            } else {
                context.resources.openRawResourceFd(track).use {
                    player.setDataSource(it.fileDescriptor, it.startOffset, it.length)
                }
            }
            player.setVolume(0f, 0f)
            // The track comes in and fades out by itself: round again until closed.
            player.isLooping = true
        }
        SummaryMusic(player, startMuted = false)
    }
    androidx.compose.runtime.DisposableEffect(music) {
        // Released off the main thread: it can take a while, and the screen
        // is mid-animation then.
        onDispose {
            val player = music.player
            Thread { runCatching { player.stop() }; player.release() }.start()
        }
    }
    LaunchedEffect(music) {
        val player = music.player
        val ready = kotlinx.coroutines.CompletableDeferred<Unit>()
        player.setOnPreparedListener { ready.complete(Unit) }
        // After the opening animation, not during it.
        delay(320)
        runCatching { player.prepareAsync() }.onFailure { return@LaunchedEffect }
        ready.await()
        player.start()
        // Comes in over 2.5 s (ours fades in by itself too; a file tried in
        // debug may not); not if it is already closing.
        val steps = 50
        for (i in 1..steps) {
            if (music.closing) break
            music.level = 0.8f * i / steps
            music.apply()
            delay(50)
        }
    }
    return music
}

@Composable
private fun BoxScope.Waiting() {
    val breath by rememberInfiniteTransition(label = "wait").animateFloat(
        0.94f, 1.04f, infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "breath",
    )
    Column(
        modifier = Modifier.align(Alignment.Center).graphicsLayer { scaleX = breath; scaleY = breath },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("🎄", fontSize = 72.sp)
        Spacer(Modifier.height(10.dp))
        BigFigure(NewYear.summaryYear().toString())
    }
}

@Composable
private fun BoxScope.Message(text: String, retry: (() -> Unit)?) {
    Column(
        modifier = Modifier.align(Alignment.Center).padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text, color = Color.White, textAlign = TextAlign.Center, fontSize = 17.sp)
        if (retry != null) {
            Spacer(Modifier.height(16.dp))
            OutlinedButton(onClick = retry) { Text(stringResource(R.string.year_summary_retry), color = Color.White) }
        }
    }
}

@Composable
private fun slidesOf(stats: YearlyStatsDto, local: LocalYear): List<Slide> {
    val year = NewYear.summaryYear()
    val whole: (Double) -> String = { String.format(Locale.getDefault(), "%,d", it.toLong()) }
    val out = mutableListOf(
        Slide(
            INTRO, "🎄", year.toDouble(), { it.toLong().toString() },
            local.firstName?.let { stringResource(R.string.year_summary_intro_title_named, it) }
                ?: stringResource(R.string.year_summary_intro_title),
            stringResource(R.string.year_summary_intro_note),
            intro = true,
            avatar = local.avatar,
        ),
    )
    stats.daysSinceRegistration?.takeIf { it > 0 }?.let { days ->
        out += Slide(
            DAYS, "🤝", days.toDouble(), whole,
            pluralStringResource(R.plurals.year_summary_days, days),
            sinceDate(stats.registeredAt)?.let { stringResource(R.string.year_summary_since, it) },
        )
    }
    stats.trafficLifetimeBytes?.takeIf { it > 0 }?.let { bytes ->
        val (value, decimals, unit) = trafficParts(bytes)
        // In things one can picture: HD video takes about 3 GB an hour, a
        // film two hours; a song about 8 MB.
        val gb = bytes / 1_073_741_824.0
        val films = (gb / 6).toInt()
        val songs = (bytes / 8_388_608L).toInt()
        val picture = when {
            films >= 1 -> pluralStringResource(R.plurals.year_summary_films, films, films)
            songs >= 1 -> pluralStringResource(R.plurals.year_summary_songs, songs, songs)
            else -> null
        }
        val top = stats.trafficPercentile?.takeIf { it in 1..50 }
            ?.let { stringResource(R.string.year_summary_traffic_top, it) }
        out += Slide(
            TRAFFIC, "🚀", value, { String.format(Locale.getDefault(), "%,.${decimals}f", it) },
            stringResource(unit),
            listOfNotNull(top, picture, stringResource(R.string.year_summary_traffic_note)).joinToString("\n"),
            quiz = stringResource(
                when (unit) {
                    R.string.year_summary_traffic_mb -> R.string.year_summary_quiz_traffic_mb
                    else -> R.string.year_summary_quiz_traffic_gb
                },
            ),
            choices = quizChoices(value, decimals),
        )
    }
    val paid = stats.purchaseCount + stats.renewalCount
    if (paid > 0) {
        out += Slide(
            PAID, "💳", paid.toDouble(), whole,
            pluralStringResource(R.plurals.year_summary_paid, paid),
            stringResource(R.string.year_summary_paid_note),
        )
    }
    if (stats.invitedCount > 0) {
        val notes = buildList {
            stats.referralRank?.let { add(stringResource(R.string.year_summary_rank, it)) }
            if (stats.referralBonusDays > 0) add(pluralStringResource(R.plurals.year_summary_bonus_days, stats.referralBonusDays, stats.referralBonusDays))
        }
        out += Slide(
            FRIENDS, "👥", stats.invitedCount.toDouble(), whole,
            pluralStringResource(R.plurals.year_summary_invited, stats.invitedCount),
            // The rank and the bonus apart (a blank line), so the bonus reads on its own.
            notes.joinToString("\n\n").ifEmpty { null },
        )
    }
    if (stats.appliedPromocodeCount > 0 || stats.completedTaskCount > 0) {
        val lines = buildList {
            if (stats.appliedPromocodeCount > 0) add(pluralStringResource(R.plurals.year_summary_promocodes, stats.appliedPromocodeCount, stats.appliedPromocodeCount))
            if (stats.completedTaskCount > 0) add(pluralStringResource(R.plurals.year_summary_tasks, stats.completedTaskCount, stats.completedTaskCount))
        }
        out += Slide(TASKS, "🎯", null, whole, lines.joinToString("\n"))
    }
    // The phone's own: the fastest speed test of the year.
    if (local.speedTests > 0 && local.bestMbps > 0) {
        val notes = buildList {
            add(pluralStringResource(R.plurals.year_summary_speed_tests, local.speedTests, local.speedTests))
            if (local.bestPingMs >= 0) add(stringResource(R.string.year_summary_best_ping, local.bestPingMs))
        }
        out += Slide(
            SPEED, "⚡", local.bestMbps, { String.format(Locale.getDefault(), "%,.0f", it) },
            stringResource(R.string.year_summary_speed_title), notes.joinToString("\n"),
        )
    }
    // The New Year's secrets found (the achievements).
    if (local.achievements.isNotEmpty()) {
        val names = mapOf(
            NewYear.ACHIEVEMENT_THIEF to R.string.achievement_thief_title,
            NewYear.ACHIEVEMENT_SANTA to R.string.achievement_santa_title,
            NewYear.ACHIEVEMENT_HAT to R.string.achievement_hat_title,
            NewYear.ACHIEVEMENT_SPEED to R.string.achievement_speed_title,
            NewYear.ACHIEVEMENT_YEAR to R.string.achievement_year_title,
            NewYear.ACHIEVEMENT_SNOWBALL to R.string.achievement_snowball_title,
            NewYear.ACHIEVEMENT_MIRACLE to R.string.achievement_miracle_title,
            NewYear.ACHIEVEMENT_SALUTE to R.string.achievement_salute_title,
            NewYear.ACHIEVEMENT_SWEEP to R.string.achievement_sweep_title,
        )
        val found = local.achievements.mapNotNull { names[it] }.map { "🏅 " + stringResource(it) }
        out += Slide(
            SECRETS, "🎅", found.size.toDouble(), whole,
            stringResource(R.string.year_summary_secrets_title, names.size),
            found.joinToString("\n"),
        )
    }
    // Last before the thanks: the title of the year, then a word from the team.
    out += titleSlide(stats, local)
    out += Slide(
        LETTER, "✉️", null, { "" },
        stringResource(R.string.year_summary_letter_title),
        stringResource(R.string.year_summary_letter_text) + "\n\n" + stringResource(R.string.year_summary_letter_sign),
        letter = true,
    )
    return out
}

@Composable
private fun Stories(stats: YearlyStatsDto, local: LocalYear, onDismiss: () -> Unit) {
    val slides = slidesOf(stats, local)
    val count = slides.size + 1 // and the last: thanks (and the gift)
    val pager = rememberPagerState { count }
    val scope = rememberCoroutineScope()
    val colorsOf = { page: Int -> if (page < slides.size) slides[page].colors else FINAL }

    // No going on by itself: the reader turns the slides (a tap on the
    // right or a swipe; on the left, back). The bars show where they are.
    val page = pager.settledPage
    val answers = remember { androidx.compose.runtime.mutableStateMapOf<Int, Double>() }

    Box(Modifier.fillMaxSize()) {
        // The colours blend from slide to slide as it is swiped.
        val from = colorsOf(pager.currentPage)
        val top by animateColorAsState(from.first, tween(600), label = "top")
        val bottom by animateColorAsState(from.second, tween(600), label = "bottom")
        Backdrop(top to bottom)

        HorizontalPager(
            state = pager,
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(count) {
                    detectTapGestures(
                        onTap = { at ->
                            val target = if (at.x < size.width / 3f) pager.currentPage - 1 else pager.currentPage + 1
                            if (target in 0 until count) scope.launch { pager.animateScrollToPage(target) }
                        },
                    )
                },
        ) { p ->
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        // Leaving, the slide shrinks back and fades; coming, it grows in.
                        val off = pageOffset(pager, p)
                        val k = 1f - off.absoluteValue.coerceIn(0f, 1f)
                        alpha = lerp(0.2f, 1f, k)
                        scaleX = lerp(0.86f, 1f, k)
                        scaleY = scaleX
                        rotationY = off * -18f
                        cameraDistance = 14f * density
                    },
            ) {
                val current = pager.settledPage == p
                if (p < slides.size) SlideView(slides[p], current, answers[p]) { answers[p] = it } else LastSlide(
                    // Debug time travel with the gift: ALEX's sample, as the server will give it.
                    stats.reward ?: DEBUG_REWARD?.takeIf { NewYear.debugFakeReward },
                    local.referralUrl, current, onDismiss,
                )
            }
        }

        // The bars along the top, as in stories.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(LocalBars.current)
                .padding(start = 14.dp, end = if (LocalMusic.current != null) 104.dp else 56.dp, top = 30.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            repeat(count) { i ->
                // The fill is read while drawing: only the bar is redrawn
                // each frame, nothing laid out or composed again.
                Box(
                    Modifier
                        .weight(1f)
                        .height(3.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.25f))
                        .drawBehind {
                            val fill = when {
                                i < page -> 1f
                                i == page -> 1f
                                else -> 0f
                            }
                            drawRect(Color.White, size = Size(size.width * fill, size.height))
                        },
                )
            }
        }
        CloseButton(onDismiss)
    }
}

private fun pageOffset(pager: PagerState, page: Int): Float =
    (pager.currentPage - page) + pager.currentPageOffsetFraction

/** The background: the slide's gradient, two slow glows drifting, snow falling. */
@Composable
private fun Backdrop(colors: Pair<Color, Color>) {
    val drift = rememberInfiniteTransition(label = "drift")
    val t by drift.animateFloat(0f, (2 * PI).toFloat(), infiniteRepeatable(tween(16000, easing = LinearEasing)), label = "t")
    val flakes = remember { List(70) { SummaryFlake(Random.nextFloat(), Random.nextFloat(), 0.6f + Random.nextFloat() * 2.2f, 0.25f + Random.nextFloat() * 0.7f, Random.nextFloat() * 6.28f) } }
    // Seconds since it opened, not since the phone booted: hundreds of
    // thousands of seconds in a Float step by ~8 ms, the snow jerking.
    var clock by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        val start = withFrameNanos { it }
        while (true) withFrameNanos { clock = (it - start) / 1e9f }
    }
    Canvas(Modifier.fillMaxSize()) {
        drawRect(Brush.verticalGradient(listOf(colors.first, colors.second)))
        val glow = { c: Color, x: Float, y: Float, r: Float ->
            drawCircle(Brush.radialGradient(listOf(c, Color.Transparent), center = Offset(x, y), radius = r), radius = r, center = Offset(x, y))
        }
        glow(ACCENT.copy(alpha = 0.22f), size.width * (0.25f + 0.15f * cos(t)), size.height * (0.28f + 0.08f * sin(t * 2)), size.width * 0.75f)
        glow(GOLD.copy(alpha = 0.14f), size.width * (0.8f + 0.12f * sin(t)), size.height * (0.78f + 0.06f * cos(t)), size.width * 0.7f)
        val s = clock
        for (f in flakes) {
            val y = ((f.y + s * f.speed * 0.06f) % 1f) * size.height
            val x = (f.x * size.width + sin(s * 0.8f + f.phase) * 14.dp.toPx() + size.width) % size.width
            drawCircle(Color.White.copy(alpha = 0.35f + f.speed * 0.4f), radius = f.r.dp.toPx(), center = Offset(x, y))
        }
    }
}

private class SummaryFlake(val x: Float, val y: Float, val r: Float, val speed: Float, val phase: Float)

@Composable
private fun SlideView(slide: Slide, current: Boolean, answer: Double? = null, onAnswer: (Double) -> Unit = {}) {
    // Each time the slide comes up: the emoji pops in, the figure counts up,
    // the lines rise in one after another. With a guess, the figure and its
    // lines wait for it.
    val pop = remember { Animatable(0f) }
    val count = remember { Animatable(0f) }
    val title = remember { Animatable(0f) }
    val note = remember { Animatable(0f) }
    val guessing = slide.choices.isNotEmpty() && answer == null
    LaunchedEffect(current) {
        if (!current) return@LaunchedEffect
        pop.snapTo(0f)
        launch { pop.animateTo(1f, spring(dampingRatio = 0.42f, stiffness = Spring.StiffnessLow)) }
    }
    LaunchedEffect(current, guessing) {
        if (!current) return@LaunchedEffect
        count.snapTo(0f); title.snapTo(0f); note.snapTo(0f)
        if (guessing) return@LaunchedEffect
        val after = if (slide.choices.isNotEmpty()) 350L else 0L // the guess's unfolding first
        launch { delay(150 + after); count.animateTo(1f, tween(1400, easing = FastOutSlowInEasing)) }
        launch { delay(380 + after); title.animateTo(1f, tween(450, easing = FastOutSlowInEasing)) }
        launch { delay(700 + after); note.animateTo(1f, tween(450, easing = FastOutSlowInEasing)) }
    }
    val bob by rememberInfiniteTransition(label = "bob").animateFloat(
        -1f, 1f, infiniteRepeatable(tween(1800, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "bob",
    )
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        if (slide.avatar != null) {
            AvatarBadge(slide.avatar, slide.emoji, Modifier.graphicsLayer {
                scaleX = pop.value; scaleY = pop.value
                translationY = bob * 4.dp.toPx()
            })
        } else {
            Text(
                slide.emoji,
                fontSize = 72.sp,
                modifier = Modifier.graphicsLayer {
                    scaleX = pop.value; scaleY = pop.value
                    rotationZ = (1f - pop.value) * -40f + bob * 4f
                    translationY = bob * 6.dp.toPx()
                },
            )
        }
        if (slide.choices.isNotEmpty() && slide.value != null) {
            Guess(slide, answer, onAnswer)
        }
        // With a guess, what follows unfolds smoothly once it is made (the
        // question and choices gliding up), not all at once.
        AnimatedVisibility(
            visible = !guessing,
            enter = androidx.compose.animation.expandVertically(tween(500, easing = FastOutSlowInEasing), expandFrom = Alignment.Top) +
                fadeIn(tween(400, delayMillis = 120)),
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (slide.value != null) {
                Spacer(Modifier.height(10.dp))
                if (slide.intro) {
                    IntroYear(slide.value.toLong().toString(), current)
                } else {
                    val glow by androidx.compose.animation.core.animateFloatAsState(
                        if (count.value >= 1f && !count.isRunning) 1f else 0f, tween(500), label = "glow",
                    )
                    BigFigure(slide.format(slide.value * count.value), glow)
                }
            }
            // The title of the year: «Ваше звание 2026 года» above, the title
            // itself in gold under it; else the figure's caption under the figure.
            if (slide.word != null) {
                Spacer(Modifier.height(10.dp))
                Text(
                    slide.title,
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    lineHeight = 32.sp,
                    modifier = Modifier.graphicsLayer { alpha = title.value; translationY = (1f - title.value) * 24.dp.toPx() },
                )
                slide.word.let { word ->
                    Spacer(Modifier.height(14.dp))
                    Text(
                        word,
                        textAlign = TextAlign.Center,
                        style = TextStyle(
                            brush = Brush.linearGradient(listOf(ACCENT, Color(0xFF8CF5E2), GOLD)),
                            fontSize = 40.sp,
                            fontWeight = FontWeight.Black,
                            lineHeight = 46.sp,
                        ),
                        modifier = Modifier.graphicsLayer {
                            val v = count.value
                            alpha = v.coerceIn(0f, 1f)
                            scaleX = 0.7f + 0.3f * v; scaleY = scaleX
                        },
                    )
                }
            } else {
                Spacer(Modifier.height(10.dp))
                Text(
                    slide.title,
                    color = Color.White,
                    fontSize = if (slide.value == null) 26.sp else 24.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    lineHeight = 32.sp,
                    modifier = Modifier.graphicsLayer { alpha = title.value; translationY = (1f - title.value) * 24.dp.toPx() },
                )
            }
            slide.note?.let {
                Spacer(Modifier.height(14.dp))
                Text(
                    it,
                    color = Color.White.copy(alpha = if (slide.letter) 0.92f else 0.78f),
                    fontSize = if (slide.letter) 17.sp else 16.sp,
                    textAlign = TextAlign.Center,
                    lineHeight = if (slide.letter) 25.sp else 23.sp,
                    modifier = Modifier.graphicsLayer { alpha = note.value; translationY = (1f - note.value) * 20.dp.toPx() },
                )
            }
            }
        }
    }
}

/**
 * The guess: the question and three choices; picked, the right one lights
 * green (and the wrong pick red), a line says how it went, and the real
 * figure counts up below.
 */
@Composable
private fun Guess(slide: Slide, answer: Double?, onAnswer: (Double) -> Unit) {
    val value = slide.value ?: return
    val right = slide.choices.minByOrNull { kotlin.math.abs(it - value) }
    Spacer(Modifier.height(14.dp))
    Text(
        slide.quiz.orEmpty(),
        color = Color.White,
        fontSize = 22.sp,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
        lineHeight = 29.sp,
    )
    Spacer(Modifier.height(18.dp))
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        slide.choices.forEach { c ->
            val target = when {
                answer == null -> Color.White.copy(alpha = 0.12f)
                c == right -> Color(0xFF2EBD6B).copy(alpha = 0.85f)
                c == answer -> Color(0xFFE0485E).copy(alpha = 0.8f)
                else -> Color.White.copy(alpha = 0.06f)
            }
            val bg by animateColorAsState(target, tween(300), label = "choice")
            Box(
                Modifier
                    .widthIn(min = 200.dp)
                    .clip(RoundedCornerShape(50))
                    .background(bg)
                    .clickable(enabled = answer == null) { onAnswer(c) }
                    .padding(horizontal = 28.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    slide.format(c) + " " + slide.title.substringBefore(' '),
                    color = Color.White.copy(alpha = if (answer != null && c != right && c != answer) 0.5f else 1f),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
    AnimatedVisibility(
        visible = answer != null,
        enter = androidx.compose.animation.expandVertically(tween(400, easing = FastOutSlowInEasing)) + fadeIn(tween(350, delayMillis = 100)),
    ) {
        Text(
            stringResource(if (answer == right) R.string.year_summary_quiz_right else R.string.year_summary_quiz_wrong),
            color = if (answer == right) Color(0xFF7CF0A8) else GOLD,
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(top = 14.dp),
        )
    }
}

/** The user's Telegram photo in a gold ring, the slide's emoji on its corner. */
@Composable
private fun AvatarBadge(path: String, emoji: String, modifier: Modifier = Modifier) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val file = remember(path) { java.io.File(path) }
    val sizePx = with(androidx.compose.ui.platform.LocalDensity.current) { 104.dp.roundToPx() }
    val request = remember(file, sizePx) { com.tobevpn.app.presentation.components.avatarRequest(context, file, sizePx) }
    Box(modifier.size(112.dp)) {
        Box(
            Modifier
                .size(112.dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(GOLD, Color(0xFFFFF3C9), ACCENT)))
                .padding(4.dp)
                .clip(CircleShape)
                .background(Color(0xFF0B1E3F)),
        ) {
            coil3.compose.AsyncImage(
                model = request,
                contentDescription = null,
                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Text(emoji, fontSize = 34.sp, modifier = Modifier.align(Alignment.BottomEnd).graphicsLayer { translationX = 8.dp.toPx(); translationY = 6.dp.toPx() })
    }
}

/** A big figure, in a gradient from the brand's turquoise to gold, glowing. */
@Composable
private fun BigFigure(text: String, glow: Float = 1f) {
    // The glow only once the figure stands still: while it counts up or
    // drops in, the blurred shadow trailed behind it like a smudge.
    Text(
        text,
        maxLines = 1,
        style = TextStyle(
            brush = Brush.linearGradient(listOf(ACCENT, Color(0xFF8CF5E2), GOLD)),
            fontSize = 84.sp,
            fontWeight = FontWeight.Black,
            shadow = if (glow <= 0.01f) null else Shadow(ACCENT.copy(alpha = 0.55f * glow), Offset(0f, 0f), 36f),
        ),
    )
}

/** «2026», its figures dropping in one by one. */
@Composable
private fun IntroYear(year: String, current: Boolean) {
    val drops = remember(year) { year.map { Animatable(0f) } }
    LaunchedEffect(current) {
        if (!current) return@LaunchedEffect
        drops.forEach { it.snapTo(0f) }
        drops.forEachIndexed { i, a ->
            launch { delay(200L + i * 140L); a.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMediumLow)) }
        }
    }
    Row {
        year.forEachIndexed { i, ch ->
            Box(
                Modifier.graphicsLayer {
                    val v = drops[i].value
                    alpha = v.coerceIn(0f, 1f)
                    translationY = (1f - v) * -120.dp.toPx()
                    rotationZ = (1f - v) * (if (i % 2 == 0) -25f else 25f)
                },
            ) {
                val glow by androidx.compose.animation.core.animateFloatAsState(
                    if (drops[i].value >= 0.999f && !drops[i].isRunning) 1f else 0f, tween(500), label = "glow",
                )
                BigFigure(ch.toString(), glow)
            }
        }
    }
}

@Composable
private fun LastSlide(reward: YearlyRewardDto?, referralUrl: String?, current: Boolean, onDismiss: () -> Unit) {
    val clipboard = LocalClipboardManager.current
    val context = androidx.compose.ui.platform.LocalContext.current
    val shareText = referralUrl?.let { stringResource(R.string.referrals_share_text, it) }
    val shareTitle = stringResource(R.string.referrals_share_chooser)
    var gift by remember { mutableStateOf(false) }
    val rise = remember { Animatable(0f) }
    LaunchedEffect(current) {
        if (!current) return@LaunchedEffect
        rise.snapTo(0f)
        rise.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessLow))
    }
    val shimmer by rememberInfiniteTransition(label = "gold").animateFloat(
        -1f, 2f, infiniteRepeatable(tween(2200, easing = LinearEasing)), label = "shimmer",
    )
    Box(Modifier.fillMaxSize()) {
        Fireworks(current)
        // «Готово» opens the gift (for now a placeholder until the server
        // gives one): the thanks fade away, the gift comes up in their place.
        AnimatedVisibility(
            visible = !gift,
            exit = fadeOut(tween(250)) + scaleOut(tween(250), targetScale = 0.92f),
        ) {
            Box(Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(horizontal = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text("🥂", fontSize = 72.sp, modifier = Modifier.graphicsLayer { scaleX = rise.value; scaleY = rise.value })
                Spacer(Modifier.height(14.dp))
                Text(
                    stringResource(R.string.year_summary_thanks, NewYear.summaryYear()),
                    color = Color.White,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    lineHeight = 32.sp,
                    modifier = Modifier.graphicsLayer { alpha = rise.value.coerceIn(0f, 1f); translationY = (1f - rise.value) * 30.dp.toPx() },
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    stringResource(R.string.year_summary_happy_new_year),
                    style = TextStyle(
                        brush = Brush.linearGradient(
                            listOf(GOLD, Color(0xFFFFF3C9), GOLD),
                            start = Offset(shimmer * 600f - 300f, 0f),
                            end = Offset(shimmer * 600f, 0f),
                        ),
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Black,
                        shadow = Shadow(GOLD.copy(alpha = 0.5f), Offset.Zero, 30f),
                    ),
                    modifier = Modifier.graphicsLayer { alpha = rise.value.coerceIn(0f, 1f) },
                )
            }
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(LocalBars.current)
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // While the mood is good: the user's own invite link, to a friend.
                if (shareText != null) {
                    OutlinedButton(
                        onClick = {
                            val send = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(android.content.Intent.EXTRA_TEXT, shareText)
                            }
                            runCatching { context.startActivity(android.content.Intent.createChooser(send, shareTitle)) }
                        },
                        border = androidx.compose.foundation.BorderStroke(1.5.dp, GOLD),
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                    ) {
                        Text(stringResource(R.string.year_summary_invite), color = GOLD, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                }
                Button(
                    onClick = { gift = true },
                    colors = ButtonDefaults.buttonColors(containerColor = GOLD, contentColor = Color(0xFF3A1A04)),
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                ) {
                    Text(stringResource(R.string.year_summary_done), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            }
            }
        }
        AnimatedVisibility(
            visible = gift,
            enter = fadeIn(tween(300, delayMillis = 150)) + scaleIn(spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessLow), initialScale = 0.6f),
        ) {
            GiftStage(reward, onDismiss)
        }
    }
}

/**
 * The New Year gift, for now a placeholder: the box hops and sways, and its
 * button only says the gift is on its way. To be the server's reward
 * (`reward` in the summary: a promo code or a bonus) once it gives one.
 */
@Composable
private fun GiftStage(reward: YearlyRewardDto?, onDismiss: () -> Unit) {
    val viewModel: YearSummaryViewModel = hiltViewModel()
    val gift by viewModel.gift.collectAsStateWithLifecycle()
    val clipboard = LocalClipboardManager.current
    // Activated just now (not opened already claimed): Google Play's review
    // dialog, a moment after, once a season. Play decides whether it shows.
    val reviewActivity = androidx.activity.compose.LocalActivity.current
    var activatedNow by remember { mutableStateOf(false) }
    LaunchedEffect(gift) {
        if (gift == GiftState.Activating) activatedNow = true
        if (gift == GiftState.Done && activatedNow && reviewActivity != null) {
            activatedNow = false
            delay(1_800)
            com.tobevpn.app.util.PlayReview.askOnce(reviewActivity, "newyear_gift_${NewYear.summaryYear()}")
        }
    }
    var tapped by remember { mutableStateOf(false) }
    var copied by remember { mutableStateOf(false) }
    LaunchedEffect(copied) { if (copied) { delay(1600); copied = false } }
    val code = reward?.code?.takeIf { reward.type == "promocode" && it.isNotBlank() }
    val claimed = reward?.claimed == true || gift == GiftState.Done
    // «👑 Some title»: the emoji above, the name in gold.
    val (emoji, name) = splitEmoji(reward?.title) ?: ("🎁" to null)
    val hop = rememberInfiniteTransition(label = "gift")
    val y by hop.animateFloat(0f, 1f, infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "hop")
    val sway by hop.animateFloat(-1f, 1f, infiniteRepeatable(tween(1300, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "sway")
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) {
        // A short screen (a small phone): everything smaller, so the gift
        // stays clear of the bars at the top and the buttons below.
        val compact = maxHeight < 700.dp
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(LocalBars.current)
                .padding(horizontal = 28.dp)
                .padding(top = 48.dp, bottom = if (compact) 150.dp else 120.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                emoji,
                fontSize = if (compact) 64.sp else 100.sp,
                modifier = Modifier.graphicsLayer {
                    translationY = -y * 14.dp.toPx()
                    rotationZ = sway * 6f
                },
            )
            Spacer(Modifier.height(if (compact) 8.dp else 16.dp))
            // «Ваш новогодний подарок» above the gift's own name, unless that
            // name says it already («🎁 Новогодний подарок»).
            if (code != null && name?.contains("подарок", ignoreCase = true) != true) {
                Text(
                    stringResource(R.string.year_summary_gift_title),
                    color = Color.White.copy(alpha = 0.8f),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(6.dp))
            }
            Text(
                name ?: stringResource(R.string.year_summary_gift_title),
                style = TextStyle(
                    brush = Brush.linearGradient(listOf(GOLD, Color(0xFFFFF3C9), GOLD)),
                    fontSize = if (compact) 24.sp else 30.sp,
                    fontWeight = FontWeight.Black,
                    lineHeight = if (compact) 29.sp else 36.sp,
                ),
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                reward?.description ?: stringResource(R.string.year_summary_gift_text),
                color = Color.White.copy(alpha = 0.9f),
                fontSize = 17.sp,
                textAlign = TextAlign.Center,
                lineHeight = 24.sp,
            )
            if (code != null) {
                // The code: tapped, copied.
                Spacer(Modifier.height(18.dp))
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.12f))
                        .clickable {
                            clipboard.setText(AnnotatedString(code))
                            copied = true
                        }
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(code, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Spacer(Modifier.width(10.dp))
                    Icon(
                        if (copied) Icons.Filled.Check else Icons.Filled.ContentCopy,
                        contentDescription = stringResource(R.string.year_summary_copy),
                        tint = if (copied) Color(0xFF7CF0A8) else Color.White.copy(alpha = 0.8f),
                        modifier = Modifier.size(20.dp),
                    )
                }
                giftUntil(reward.expiresAt)?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(stringResource(R.string.year_summary_gift_until, it), color = Color.White.copy(alpha = 0.6f), fontSize = 14.sp)
                }
            }
            // What came of the button.
            val line = when {
                code == null && tapped -> stringResource(R.string.year_summary_gift_soon) to GOLD
                gift == GiftState.Done -> stringResource(R.string.year_summary_gift_done) to Color(0xFF7CF0A8)
                gift is GiftState.Failed && (gift as GiftState.Failed).invalid ->
                    stringResource(R.string.year_summary_gift_invalid) to Color(0xFFFF8A9A)
                gift is GiftState.Failed -> stringResource(R.string.year_summary_gift_failed) to Color(0xFFFF8A9A)
                else -> null
            }
            AnimatedVisibility(
                visible = line != null,
                enter = androidx.compose.animation.expandVertically(tween(350, easing = FastOutSlowInEasing)) + fadeIn(tween(300, delayMillis = 80)),
            ) {
                Text(
                    line?.first.orEmpty(),
                    color = line?.second ?: GOLD,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 16.dp),
                )
            }
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(LocalBars.current)
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            val received = code != null && claimed
            Button(
                onClick = {
                    if (code == null) tapped = true else viewModel.activateGift()
                },
                enabled = !received && gift != GiftState.Activating,
                colors = ButtonDefaults.buttonColors(
                    containerColor = GOLD,
                    contentColor = Color(0xFF3A1A04),
                    disabledContainerColor = if (received) Color(0xFF2EBD6B) else GOLD.copy(alpha = 0.7f),
                    disabledContentColor = if (received) Color.White else Color(0xFF3A1A04),
                ),
                // Grows with its text: on a narrow screen «Активировать новогодний
                // подарок» takes two lines instead of being cut.
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
            ) {
                when {
                    gift == GiftState.Activating -> androidx.compose.material3.CircularProgressIndicator(
                        color = Color(0xFF3A1A04),
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(22.dp),
                    )
                    received -> Text(stringResource(R.string.year_summary_gift_received), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    else -> Text(stringResource(R.string.year_summary_gift_activate), fontWeight = FontWeight.Bold, fontSize = 16.sp, textAlign = TextAlign.Center)
                }
            }
            androidx.compose.material3.TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.year_summary_gift_close), color = Color.White.copy(alpha = 0.8f), fontSize = 15.sp)
            }
        }
    }
}

/** «👑 Some title» → «👑» and «Some title»; null if it does not start with an emoji. */
private fun splitEmoji(title: String?): Pair<String, String>? {
    val s = title?.trim().orEmpty()
    val space = s.indexOf(' ')
    if (space <= 0) return null
    val head = s.substring(0, space)
    if (head.any(Char::isLetterOrDigit)) return null
    return head to s.substring(space + 1).trim()
}

/** The last day the code works, in the phone's time zone («31 января»): its end is exclusive. */
private fun giftUntil(iso: String?): String? {
    if (iso.isNullOrBlank()) return null
    return try {
        val parse = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
        val end = parse.parse(iso.take(19)) ?: return null
        SimpleDateFormat("d MMMM", Locale.getDefault()).format(java.util.Date(end.time - 1))
    } catch (_: java.text.ParseException) {
        null
    }
}

/** Salutes bursting over the last slide, again and again, and confetti falling. */
@Composable
private fun Fireworks(current: Boolean) {
    val sparks = remember { mutableListOf<SummarySpark>() }
    var clock by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(current) {
        sparks.clear()
        if (!current) return@LaunchedEffect
        var last = 0L
        var nextBurst = 0f
        var t = 0f
        val colors = listOf(GOLD, ACCENT, Color(0xFFFF5C7A), Color.White, Color(0xFF8FB8FF))
        while (true) {
            withFrameNanos { now ->
                val dt = if (last == 0L) 0f else ((now - last) / 1e9f).coerceAtMost(0.05f)
                last = now
                t += dt
                if (t >= nextBurst) {
                    // A burst somewhere in the upper half.
                    val cx = 0.15f + Random.nextFloat() * 0.7f
                    val cy = 0.12f + Random.nextFloat() * 0.3f
                    val c = colors.random()
                    repeat(46) { i ->
                        val a = i / 46f * 2f * PI.toFloat() + Random.nextFloat() * 0.1f
                        val v = 0.22f + Random.nextFloat() * 0.16f
                        sparks += SummarySpark(cx, cy, cos(a) * v, sin(a) * v, c, 1f, false, 0f)
                    }
                    // And a handful of confetti from the top.
                    repeat(14) {
                        sparks += SummarySpark(Random.nextFloat(), -0.02f, (Random.nextFloat() - 0.5f) * 0.05f, 0.12f + Random.nextFloat() * 0.1f, colors.random(), 1f, true, Random.nextFloat() * 360f)
                    }
                    nextBurst = t + 0.9f + Random.nextFloat() * 0.8f
                }
                val it = sparks.iterator()
                while (it.hasNext()) {
                    val s = it.next()
                    s.x += s.vx * dt; s.y += s.vy * dt
                    if (s.confetti) {
                        s.angle += 240f * dt
                        s.life -= dt * 0.22f
                    } else {
                        s.vx *= 1f - 1.6f * dt; s.vy = s.vy * (1f - 1.6f * dt) + 0.09f * dt
                        s.life -= dt * 0.7f
                    }
                    if (s.life <= 0f || s.y > 1.05f) it.remove()
                }
                clock = t
            }
        }
    }
    Canvas(Modifier.fillMaxSize()) {
        clock // redrawn each frame
        val w = size.width; val h = size.height
        for (s in sparks) {
            val a = s.life.coerceIn(0f, 1f)
            val at = Offset(s.x * w, s.y * h)
            if (s.confetti) {
                rotate(s.angle, at) {
                    drawRect(s.color.copy(alpha = a), topLeft = at - Offset(4.dp.toPx(), 2.dp.toPx()), size = Size(8.dp.toPx(), 4.dp.toPx()))
                }
            } else {
                drawCircle(s.color.copy(alpha = a * 0.35f), radius = 5.dp.toPx(), center = at)
                drawCircle(s.color.copy(alpha = a), radius = 2.dp.toPx(), center = at)
            }
        }
    }
}

private class SummarySpark(
    var x: Float, var y: Float, var vx: Float, var vy: Float,
    val color: Color, var life: Float, val confetti: Boolean, var angle: Float,
)

/**
 * «Ваше звание 2026 года»: by the user's strongest figure, the first that
 * fits of: all the secrets found, friends brought, hundreds of gigabytes, a
 * year and more together, supporting the service, speed tests; else the
 * keeper of privacy (everyone has that one).
 */
@Composable
private fun titleSlide(stats: YearlyStatsDto, local: LocalYear): Slide {
    val gb = (stats.trafficLifetimeBytes ?: 0L) / 1_073_741_824.0
    val (emoji, name, why) = when {
        local.achievements.size >= 4 -> Triple("🕵️", R.string.year_summary_title_secrets, R.string.year_summary_title_secrets_why)
        stats.invitedCount >= 3 -> Triple("🤗", R.string.year_summary_title_friends, R.string.year_summary_title_friends_why)
        gb >= 500 || (stats.trafficPercentile ?: 101) <= 10 -> Triple("🏃", R.string.year_summary_title_marathon, R.string.year_summary_title_marathon_why)
        (stats.daysSinceRegistration ?: 0) >= 365 -> Triple("🏆", R.string.year_summary_title_veteran, R.string.year_summary_title_veteran_why)
        stats.purchaseCount + stats.renewalCount >= 3 -> Triple("💎", R.string.year_summary_title_supporter, R.string.year_summary_title_supporter_why)
        local.speedTests >= 10 -> Triple("⚡", R.string.year_summary_title_speed, R.string.year_summary_title_speed_why)
        else -> Triple("🛡️", R.string.year_summary_title_keeper, R.string.year_summary_title_keeper_why)
    }
    return Slide(
        TITLE, emoji, null, { "" },
        stringResource(R.string.year_summary_title_heading, NewYear.summaryYear()),
        stringResource(why),
        word = stringResource(name),
        avatar = local.avatar,
    )
}

/**
 * The guess's three choices: the real figure and two others, as uneven as
 * a real one (not rounded, the last digit never 0), so nothing gives the
 * real one away; in an order that is the same each time it is opened.
 */
private fun quizChoices(value: Double, decimals: Int): List<Double> {
    val rnd = Random(value.toBits())
    val step = if (decimals == 0) 1.0 else 0.1
    fun shaped(x: Double): Double {
        var v = Math.round(x / step) * step
        // Never a round figure: nudge a trailing 0 to a neighbour.
        if (Math.round(v / step) % 10 == 0L) v += step * (1 + rnd.nextInt(8))
        return Math.round(v / step) * step
    }
    val exact = Math.round(value / step) * step
    // Where the real one stands among the three is chance too (smallest,
    // middle or largest), so «the middle one» is no rule to guess by.
    fun f(from: Double, to: Double) = from + rnd.nextDouble() * (to - from)
    val factors = when (rnd.nextInt(3)) {
        0 -> listOf(f(0.30, 0.42), f(0.55, 0.78)) // the real one is the largest
        1 -> listOf(f(0.50, 0.75), f(1.35, 1.8)) // in the middle
        else -> listOf(f(1.3, 1.6), f(1.9, 2.6)) // the smallest
    }
    val others = factors.map { shaped(value * it).coerceAtLeast(step) }
    val picks = (others + exact).distinct()
    if (picks.size < 3) return emptyList() // too small to guess: just show it
    return picks.shuffled(rnd)
}

/** «20 ноября 2025» from the server's ISO date. */
private fun sinceDate(iso: String?): String? {
    if (iso.isNullOrBlank()) return null
    return try {
        val parse = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
        val date = parse.parse(iso.take(19)) ?: return null
        SimpleDateFormat("d MMMM yyyy", Locale.getDefault()).format(date)
    } catch (_: java.text.ParseException) {
        null
    }
}

/** The traffic as a figure, its decimals and its unit: 12,4 «ГБ»; always GB (even past a thousand: «1 536 ГБ»), MB under one. */
private fun trafficParts(bytes: Long): Triple<Double, Int, Int> {
    val gb = bytes / 1_073_741_824.0
    return when {
        gb >= 100 -> Triple(gb, 0, R.string.year_summary_traffic_gb)
        gb >= 1 -> Triple(gb, 1, R.string.year_summary_traffic_gb)
        else -> Triple(bytes / 1_048_576.0, 0, R.string.year_summary_traffic_mb)
    }
}
