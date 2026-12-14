package com.tobevpn.app.newyear

import androidx.compose.foundation.layout.requiredSize
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.material.icons.filled.Close
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.ui.draw.shadow
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.foundation.background
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.layout.heightIn
import com.tobevpn.app.presentation.components.verticalScrollWithCues
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tobevpn.app.R
import java.text.DateFormat
import java.util.Date

/*
 * The achievements had: a small gold badge in the account card's corner
 * (once there is one) that opens their list.
 */

// The brand's colours (the shield's gradient), as the app's section icons
// use their accent: a tinted icon on a faint tinted square.
private val BrandTeal = Color(0xFF00DEAC)
private val BrandBlue = Color(0xFF0FA2ED)
private val Brand = Brush.linearGradient(listOf(BrandTeal, BrandBlue))
private val BrandFaint = Brush.linearGradient(listOf(BrandTeal.copy(alpha = 0.18f), BrandBlue.copy(alpha = 0.18f)))

// Light theme: the neon teal reads poorly on white; a deeper teal, fainter fills.
private val BrandTealDeep = Color(0xFF00A884)
private val BrandFaintLight = Brush.linearGradient(listOf(Color(0xFF00A884).copy(alpha = 0.12f), Color(0xFF0B84C6).copy(alpha = 0.12f)))
private val BrandLineLight = Brush.linearGradient(listOf(Color(0xFF00A884).copy(alpha = 0.45f), Color(0xFF0B84C6).copy(alpha = 0.45f)))

/** The app's own theme (which may differ from the system's). */
@Composable
private fun isLight() = !frostDark()

/** The New Year achievements' mark: Santa's face (our own drawing), on its own. */
@Composable
private fun AchievementsMark(size: androidx.compose.ui.unit.Dp, iconSize: androidx.compose.ui.unit.Dp, corner: androidx.compose.ui.unit.Dp) {
    // Just Santa's face, no tile behind it.
    SantaHead(Modifier.size(size))
}

// Where the beard's puffs lie (x, y, radius), round the chin.
private val BEARD_PUFFS = listOf(
    doubleArrayOf(10.2, 22.5, 3.0), doubleArrayOf(10.8, 27.0, 3.3), doubleArrayOf(13.0, 30.8, 3.4),
    doubleArrayOf(16.4, 33.4, 3.4), doubleArrayOf(20.0, 34.6, 3.6), doubleArrayOf(23.6, 33.4, 3.4),
    doubleArrayOf(27.0, 30.8, 3.4), doubleArrayOf(29.2, 27.0, 3.3), doubleArrayOf(29.8, 22.5, 3.0),
)

/** Santa's head: a red cap with a white trim and pompom, the face, rosy cheeks, a white beard. */
@Composable
internal fun SantaHead(modifier: Modifier = Modifier, wink: () -> Float = { 0f }) {
    androidx.compose.foundation.Canvas(modifier) {
        val winking = wink()
        drawIntoCanvas { canvas ->
            val native = canvas.nativeCanvas
            native.save()
            native.scale(size.width / 40f, size.height / 40f)
            val c = Ctx(native)
            // A fluffy beard (behind the face's lower part): puffs along a U,
            // a wavy edge, not a smooth oval.
            c.fillStyle = "#ffffff"
            c.beginPath()
            c.ellipse(20, 26, 10, 7, 0, 0, PI * 2)
            c.fill()
            for (puff in BEARD_PUFFS) {
                c.beginPath()
                c.arc(puff[0], puff[1], puff[2], 0, PI * 2)
                c.fill()
            }
            // Face.
            c.fillStyle = "#f6c9a5"
            c.beginPath()
            c.ellipse(20, 21, 8.5, 7, 0, 0, PI * 2)
            c.fill()
            // Cheeks.
            c.fillStyle = "rgba(232, 96, 96, 0.45)"
            c.beginPath()
            c.arc(14.5, 23, 2, 0, PI * 2)
            c.arc(25.5, 23, 2, 0, PI * 2)
            c.fill()
            // Eyes: the right one shuts as he winks.
            c.fillStyle = "#3a2516"
            c.beginPath()
            c.arc(16.8, 20.5, 1.1, 0, PI * 2)
            c.fill()
            if (winking < 0.5f) {
                c.beginPath()
                c.ellipse(23.2, 20.5, 1.1, 1.1 * (1 - winking * 2), 0, 0, PI * 2)
                c.fill()
            } else {
                // Shut: a little smiling arc.
                c.strokeStyle = "#3a2516"
                c.lineWidth = 0.9
                c.beginPath()
                c.moveTo(21.6, 20.3)
                c.quadraticCurveTo(23.2, 21.9, 24.8, 20.3)
                c.stroke()
            }
            // Moustache.
            c.fillStyle = "#ffffff"
            c.beginPath()
            c.ellipse(16.8, 26, 3.6, 1.9, 0.25, 0, PI * 2)
            c.ellipse(23.2, 26, 3.6, 1.9, -0.25, 0, PI * 2)
            c.fill()
            // As he winks, he smiles (below the moustache).
            if (winking > 0.3f) {
                c.globalAlpha = ((winking - 0.3f) / 0.7f).coerceIn(0f, 1f)
                c.fillStyle = "#a8323a"
                c.strokeStyle = "#7a1f26"
                c.lineWidth = 0.5
                c.beginPath()
                // Lopsided: up on the winking side.
                c.moveTo(18.4, 29)
                c.quadraticCurveTo(21.6, 30.7, 24.4, 27.4)
                c.quadraticCurveTo(21.6, 29.5, 18.4, 29)
                c.closePath()
                c.fill()
                c.stroke()
                c.globalAlpha = 1
            }
            // Cap, its tip falling to the right, and the pompom.
            c.fillStyle = "#d7263d"
            c.beginPath()
            c.moveTo(9.5, 16)
            c.quadraticCurveTo(13, 3, 24, 4)
            c.quadraticCurveTo(32, 5, 33, 13)
            c.lineTo(30.5, 16)
            c.closePath()
            c.fill()
            c.fillStyle = "#ffffff"
            c.beginPath()
            c.arc(33, 14, 3, 0, PI * 2)
            c.fill()
            // The trim.
            c.beginPath()
            c.roundRect(8, 14.5, 24, 5, 2.5)
            c.fill()
            native.restore()
        }
    }
}

/** The badge in the account card's corner; how many there are, if more than one. */
@Composable
fun AchievementsBadge(count: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(30.dp)
            .clip(RoundedCornerShape(9.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        // The achievements as such (each one in the list has its own badge).
        AchievementsMark(size = 30.dp, iconSize = 19.dp, corner = 9.dp)
    }
}

/** Cards seen at once in the list; more scroll. */
private const val MAX_VISIBLE_ACHIEVEMENTS = 5

/** The list of the achievements had, in the app's dialog style. */
@Composable
fun AchievementsDialog(achievements: List<NewYear.Achievement>, onDismiss: () -> Unit) {
    val shown = androidx.compose.runtime.remember { androidx.compose.animation.core.MutableTransitionState(false) }
    shown.targetState = true
    // Tapped, Santa winks, then turns round; only then (the first time) the
    // achievement "You found Santa" slides in at the top and unfolds into
    // the list.
    var winks by androidx.compose.runtime.remember { androidx.compose.runtime.mutableIntStateOf(0) }
    val wink = androidx.compose.runtime.remember { androidx.compose.animation.core.Animatable(0f) }
    val turn = androidx.compose.runtime.remember { androidx.compose.animation.core.Animatable(0f) }
    var earned by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    // Santa's already in the list when the window opened: shown at once.
    val santaAtOpen = androidx.compose.runtime.remember { achievements.any { it.id == NewYear.ACHIEVEMENT_SANTA } }
    var santaRevealed by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(santaAtOpen) }
    androidx.compose.runtime.LaunchedEffect(winks) {
        if (winks == 0) return@LaunchedEffect
        val isNew = NewYear.unlockSantaAchievement()
        wink.animateTo(1f, androidx.compose.animation.core.tween(120))
        kotlinx.coroutines.delay(220)
        wink.animateTo(0f, androidx.compose.animation.core.tween(140))
        turn.snapTo(0f)
        turn.animateTo(360f, androidx.compose.animation.core.tween(700, easing = androidx.compose.animation.core.FastOutSlowInEasing))
        if (!isNew) return@LaunchedEffect
        earned = true
        kotlinx.coroutines.delay(250)
        santaRevealed = true
        kotlinx.coroutines.delay(4_500)
        earned = false
    }
    val dark = frostDark()
    // Large tablets: the cards two to a row in a wider window.
    val twoColumns = com.tobevpn.app.presentation.theme.isLargeTabletLayout()
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        com.tobevpn.app.presentation.theme.AppScaledContent {
            val dialogWindow = (androidx.compose.ui.platform.LocalView.current.parent as? androidx.compose.ui.window.DialogWindowProvider)?.window
            androidx.compose.runtime.SideEffect { dialogWindow?.setDimAmount(0f) }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = androidx.compose.runtime.remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                androidx.compose.animation.AnimatedVisibility(
                    visibleState = shown,
                    enter = androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(180)),
                    exit = androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(180)),
                ) {
                    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.32f)))
                }
                androidx.compose.animation.AnimatedVisibility(
                    visibleState = shown,
                    enter = androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(180)) +
                        androidx.compose.animation.scaleIn(androidx.compose.animation.core.tween(180), initialScale = 0.9f),
                    exit = androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(180)) +
                        androidx.compose.animation.scaleOut(androidx.compose.animation.core.tween(180), targetScale = 0.9f),
                ) {
                    androidx.compose.material3.Surface(
                        modifier = Modifier
                            // Never past the screen: the list scrolls inside instead.
                            .systemBarsPadding()
                            .padding(horizontal = 28.dp, vertical = 16.dp)
                            .widthIn(min = 280.dp, max = if (twoColumns) 720.dp else 400.dp)
                            .fillMaxWidth()
                            .clickable(
                                interactionSource = androidx.compose.runtime.remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                                indication = null,
                                onClick = {},
                            ),
                        shape = RoundedCornerShape(28.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        tonalElevation = 6.dp,
                    ) {
                        Box(Modifier.newYearFrost(RoundedCornerShape(28.dp), 2913, frostDark())) {
                            // Closed by a cross in the corner.
                            androidx.compose.material3.IconButton(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(6.dp),
                            ) {
                                androidx.compose.material3.Icon(
                                    imageVector = androidx.compose.material.icons.Icons.Filled.Close,
                                    contentDescription = stringResource(R.string.achievements_close),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Column(
                                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                // Santa, larger; tap him and he winks (the first time: an achievement).
                                SantaHead(
                                    Modifier
                                        .size(84.dp)
                                        // A full circle, in the screen's plane.
                                        .graphicsLayer { rotationZ = turn.value }
                                        .clickable(
                                            interactionSource = androidx.compose.runtime.remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                                            indication = null,
                                        ) {
                                            winks += 1
                                        },
                                    wink = { wink.value },
                                )
                                androidx.compose.foundation.layout.Spacer(Modifier.size(12.dp))
                                Text(
                                    stringResource(R.string.achievements_title),
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    stringResource(
                                        R.string.achievements_count,
                                        achievements.count { santaRevealed || it.id != NewYear.ACHIEVEMENT_SANTA },
                                    ),
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 2.dp),
                                )
                                androidx.compose.foundation.layout.Spacer(Modifier.size(16.dp))
                                // At most five cards in view (measured off a shown one), the rest scrolled to.
                                var cardHeight by androidx.compose.runtime.remember { androidx.compose.runtime.mutableIntStateOf(0) }
                                val density = androidx.compose.ui.platform.LocalDensity.current
                                val listMax = if (cardHeight > 0) {
                                    with(density) { (cardHeight * MAX_VISIBLE_ACHIEVEMENTS).toDp() } + 10.dp * (MAX_VISIBLE_ACHIEVEMENTS - 1)
                                } else {
                                    androidx.compose.ui.unit.Dp.Unspecified
                                }
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = listMax)
                                        // Takes what is left under Santa and the title; scrolls when
                                        // the achievements are more than fit.
                                        .weight(1f, fill = false)
                                        // As the app's lists: the edge with more fades out, a small arrow there.
                                        .verticalScrollWithCues(androidx.compose.foundation.rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    @Composable
                                    fun Cell(achievement: NewYear.Achievement, modifier: Modifier) {
                                        if (achievement.id == NewYear.ACHIEVEMENT_SANTA && !santaAtOpen) {
                                            // Just found: unfolds into the list after Santa's turn.
                                            androidx.compose.animation.AnimatedVisibility(
                                                visible = santaRevealed,
                                                modifier = modifier,
                                                enter = androidx.compose.animation.expandVertically(androidx.compose.animation.core.tween(450)) +
                                                    androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(400, delayMillis = 200)),
                                            ) {
                                                AchievementCard(achievement, Modifier.fillMaxHeight())
                                            }
                                        } else {
                                            Box(modifier) { AchievementCard(achievement, Modifier.fillMaxHeight()) }
                                        }
                                    }
                                    // One row of cards (one or two); its height measured for the five-row cap.
                                    for (row in achievements.chunked(if (twoColumns) 2 else 1)) {
                                        androidx.compose.foundation.layout.Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(androidx.compose.foundation.layout.IntrinsicSize.Min)
                                                .onSizeChanged {
                                                    val revealing = row.any { it.id == NewYear.ACHIEVEMENT_SANTA && !santaAtOpen }
                                                    if (it.height > 0 && !revealing) cardHeight = maxOf(cardHeight, it.height)
                                                },
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            for (achievement in row) {
                                                Cell(achievement, Modifier.weight(1f).fillMaxHeight())
                                            }
                                            if (twoColumns && row.size == 1) {
                                                androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                androidx.compose.animation.AnimatedVisibility(
                    visible = earned,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(top = 12.dp, start = 16.dp, end = 16.dp),
                    enter = androidx.compose.animation.slideInVertically(androidx.compose.animation.core.tween(650, easing = androidx.compose.animation.core.LinearOutSlowInEasing)) { -it * 2 } +
                        androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(450)),
                    exit = androidx.compose.animation.slideOutVertically(androidx.compose.animation.core.tween(500, easing = androidx.compose.animation.core.FastOutLinearInEasing)) { -it * 2 } +
                        androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(400)),
                ) {
                    AchievementCard(
                        NewYear.Achievement(NewYear.ACHIEVEMENT_SANTA, 0L),
                        justEarned = true,
                        modifier = Modifier.shadow(10.dp, RoundedCornerShape(18.dp)),
                    )
                }
            }
        }
    }
}

/**
 * An achievement as it shows in the list, and the same as it is earned
 * (`justEarned`: on its own, solid, saying it was just earned).
 */
@Composable
internal fun AchievementCard(achievement: NewYear.Achievement, modifier: Modifier = Modifier, justEarned: Boolean = false) {
    val (title, text) = when (achievement.id) {
        NewYear.ACHIEVEMENT_THIEF -> R.string.achievement_thief_title to R.string.achievement_thief_text
        NewYear.ACHIEVEMENT_SANTA -> R.string.achievement_santa_title to R.string.achievement_santa_text
        NewYear.ACHIEVEMENT_HAT -> R.string.achievement_hat_title to R.string.achievement_hat_text
        NewYear.ACHIEVEMENT_SPEED -> R.string.achievement_speed_title to R.string.achievement_speed_text
        NewYear.ACHIEVEMENT_YEAR -> R.string.achievement_year_title to R.string.achievement_year_text
        NewYear.ACHIEVEMENT_SNOWBALL -> R.string.achievement_snowball_title to R.string.achievement_snowball_text
        NewYear.ACHIEVEMENT_MIRACLE -> R.string.achievement_miracle_title to R.string.achievement_miracle_text
        NewYear.ACHIEVEMENT_SALUTE -> R.string.achievement_salute_title to R.string.achievement_salute_text
        NewYear.ACHIEVEMENT_SWEEP -> R.string.achievement_sweep_title to R.string.achievement_sweep_text
        else -> return
    }
    Row(
        modifier = modifier
            .then(if (justEarned) Modifier else Modifier.fillMaxWidth())
            .clip(RoundedCornerShape(18.dp))
            .background(
                if (justEarned) MaterialTheme.colorScheme.surfaceContainerHighest
                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f),
            )
            .border(1.dp, if (isLight()) BrandLineLight else Brand, RoundedCornerShape(18.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Every badge in the same slot, so the text starts at one line; Santa
        // (lighter, with air round him) drawn larger in it.
        Box(Modifier.size(46.dp), contentAlignment = Alignment.Center) {
        when (achievement.id) {
            NewYear.ACHIEVEMENT_SANTA -> SantaHead(Modifier.requiredSize(54.dp))
            NewYear.ACHIEVEMENT_HAT -> androidx.compose.foundation.Image(
                painter = androidx.compose.ui.res.painterResource(R.drawable.ny_furhat),
                contentDescription = null,
                modifier = Modifier.size(46.dp),
            )
            NewYear.ACHIEVEMENT_SPEED -> SpeedBadge(Modifier.size(46.dp))
            NewYear.ACHIEVEMENT_YEAR -> YearFlipBadge(Modifier.size(40.dp))
            NewYear.ACHIEVEMENT_MIRACLE -> MiracleBadge(Modifier.size(42.dp))
            NewYear.ACHIEVEMENT_SALUTE -> SaluteBadge(Modifier.size(42.dp))
            NewYear.ACHIEVEMENT_SWEEP -> SweepBadge(Modifier.size(42.dp))
            NewYear.ACHIEVEMENT_SNOWBALL -> androidx.compose.foundation.Image(
                painter = androidx.compose.ui.res.painterResource(R.drawable.ny_wreath_pine),
                contentDescription = null,
                modifier = Modifier.size(46.dp),
            )
            else -> ThiefBadge(Modifier.size(46.dp))
        }
        }
        Column(modifier = if (justEarned) Modifier.widthIn(max = 260.dp) else Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(title),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f, fill = !justEarned),
                )
                if (achievement.earnedAt > 0L) {
                    // Just the date, in figures without the year, in the card's top right corner.
                    Text(
                        java.text.SimpleDateFormat("dd.MM", java.util.Locale.ROOT).format(Date(achievement.earnedAt)),
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
            }
            Text(
                stringResource(text),
                fontSize = 12.sp,
                lineHeight = 16.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
    }
}

/** "Speed demon"'s badge: a speedometer on its own (as Santa and the hat, no ring), its needle hard over. */
@Composable
internal fun SpeedBadge(modifier: Modifier = Modifier) {
    androidx.compose.foundation.Canvas(modifier) {
        drawIntoCanvas { canvas ->
            val native = canvas.nativeCanvas
            native.save()
            native.scale(size.width / 40f, size.height / 40f)
            val c = Ctx(native)
            val cx = 20.0
            val cy = 23.0
            // The dial: a round face cut flat at the bottom, in a steel bezel.
            fun dial(r: Double, h: Double) {
                val a = kotlin.math.asin(h / r)
                c.beginPath()
                c.arc(cx, cy, r, a, PI - a, true)
                c.closePath()
                c.fill()
            }
            val bezel = c.createLinearGradient(0, 4, 0, 34)
            bezel.addColorStop(0, "#e3eaf0")
            bezel.addColorStop(1, "#8d9aa6")
            c.fillStyle = bezel
            dial(18.0, 11.0)
            c.fillStyle = "#15232f"
            dial(16.0, 9.6)
            // The scale, green to red, and its ticks.
            val scale = c.createLinearGradient(8, 0, 32, 0)
            scale.addColorStop(0, "#00deac")
            scale.addColorStop(0.6, "#f7d26a")
            scale.addColorStop(1, "#ff4d5e")
            c.strokeStyle = scale
            c.lineWidth = 3.0
            c.lineCap = "round"
            c.beginPath()
            c.arc(cx, cy, 11.5, PI * 0.8, PI * 2.2)
            c.stroke()
            c.strokeStyle = "rgba(255,255,255,0.7)"
            c.lineWidth = 1.0
            for (i in 0..6) {
                val a = PI * 0.8 + PI * 1.4 * i / 6
                c.beginPath()
                c.moveTo(cx + cos(a) * 7.4, cy + sin(a) * 7.4)
                c.lineTo(cx + cos(a) * 8.9, cy + sin(a) * 8.9)
                c.stroke()
            }
            // The needle, hard over to the red, on a red hub.
            val needle = PI * 2.08
            c.strokeStyle = "#ffffff"
            c.lineWidth = 1.8
            c.beginPath()
            c.moveTo(cx, cy)
            c.lineTo(cx + cos(needle) * 10.5, cy + sin(needle) * 10.5)
            c.stroke()
            c.fillStyle = "#ff4d5e"
            c.beginPath()
            c.arc(cx, cy, 2.4, 0, PI * 2)
            c.fill()
            c.fillStyle = "#ffffff"
            c.beginPath()
            c.arc(cx, cy, 0.9, 0, PI * 2)
            c.fill()
            native.restore()
        }
    }
}

/** An achievement earned away from its own screen: its card slides in over whatever is open. */
@Composable
fun AchievementToastHost(modifier: Modifier = Modifier) {
    val id by NewYear.justEarned.collectAsStateWithLifecycle()
    var shown by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<String?>(null) }
    var visible by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(id) {
        val next = id ?: return@LaunchedEffect
        // Another one still showing: it slides away first, never swapped in place.
        if (visible) {
            visible = false
            kotlinx.coroutines.delay(600)
        }
        // After the result has shown.
        kotlinx.coroutines.delay(700)
        shown = next
        visible = true
        kotlinx.coroutines.delay(4_500)
        visible = false
        kotlinx.coroutines.delay(600)
        NewYear.earnedShown()
    }
    shown?.let {
        AchievementBanner(
            visible = visible,
            id = it,
            modifier = modifier
                .statusBarsPadding()
                .padding(top = 12.dp, start = 16.dp, end = 16.dp),
        )
    }
}

