package com.tobevpn.app.newyear

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin
import kotlin.math.sqrt

/*
 * The moment the VPN comes on, during the New Year decor: the round button
 * turns into a full moon for a moment, and Santa's sleigh with its reindeer
 * flies across it in silhouette; then the moon fades back into the button.
 */

/** The whole moment, ms. */
private const val MOON_MS = 3400
/** The moon fades in and out over these (ms). */
private const val MOON_FADE_MS = 450f
/** The sleigh crosses between these (ms). */
private const val FLY_FROM_MS = 250f
private const val FLY_TO_MS = 2950f

/**
 * A moment on the button (the moon, the snow globe): its clock ([t], 0 when
 * nothing plays, else 0..1 through it) and [fade], 1 but for a cut-short
 * moment fading out. They run in the button's own scope, so a change of the
 * connection does not freeze one half way: a tap in the middle of one (the
 * VPN turned the other way) fades it out quickly instead.
 */
@androidx.compose.runtime.Stable
class ButtonMoment internal constructor(private val scope: kotlinx.coroutines.CoroutineScope) {
    private val clock = Animatable(0f)
    private val cutting = Animatable(1f)
    private var job: kotlinx.coroutines.Job? = null
    val t: Float get() = clock.value
    val fade: Float get() = cutting.value
    val playing: Boolean get() = clock.value > 0f

    internal fun play(ms: Int, after: () -> Unit = {}) {
        job?.cancel()
        job = scope.launch {
            cutting.snapTo(1f)
            clock.snapTo(0f)
            clock.animateTo(1f, tween(ms, easing = LinearEasing))
            clock.snapTo(0f)
            // Only a moment seen to its end gets here.
            after()
        }
    }

    internal fun cut() {
        if (!playing) return
        job?.cancel()
        job = scope.launch {
            cutting.animateTo(0f, tween(250))
            clock.snapTo(0f)
            cutting.snapTo(1f)
        }
    }
}

/**
 * The moon: plays once each time [connected] turns true while the decor is
 * on (not when the screen opens already connected); cut short if it turns
 * false meanwhile.
 */
@Composable
fun rememberMoonMoment(connected: Boolean): ButtonMoment {
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val moment = remember { ButtonMoment(scope) }
    val was = remember { booleanArrayOf(connected) }
    LaunchedEffect(connected) {
        val turnedOn = connected && !was[0]
        was[0] = connected
        when {
            !connected -> moment.cut()
            turnedOn && NewYear.state.value.active && NewYear.state.value.scenes ->
                // Seen to the end, the first time: «A sign of a miracle».
                moment.play(MOON_MS) { NewYear.unlockMiracleAchievement() }
        }
    }
    return moment
}

/** The achievement's badge: the moon, the sleigh across it. */
@Composable
internal fun MiracleBadge(modifier: Modifier = Modifier) {
    androidx.compose.foundation.Canvas(modifier.then(Modifier.clip(androidx.compose.foundation.shape.CircleShape))) {
        drawMoon(1f)
        drawSleighAcross(0.5f, 1f, 600f)
    }
}

/** How much of the moon shows at [t] of the moment (0..1). */
fun moonAlpha(t: Float): Float {
    if (t <= 0f || t >= 1f) return 0f
    val ms = t * MOON_MS
    return minOf(ms / MOON_FADE_MS, (MOON_MS - ms) / MOON_FADE_MS, 1f).coerceIn(0f, 1f)
}

/** Draws the moon and the flying sleigh over the button's content (inside its circle). */
fun Modifier.moonMoment(m: ButtonMoment): Modifier = drawWithContent {
    val k = m.t
    val a = moonAlpha(k) * m.fade
    // The button's own face (its icon) gives way to the moon.
    drawContent()
    if (a <= 0f) return@drawWithContent
    drawMoon(a)
    val ms = k * MOON_MS
    val fly = ((ms - FLY_FROM_MS) / (FLY_TO_MS - FLY_FROM_MS))
    if (fly in 0f..1f) drawSleighAcross(fly, a, ms)
}

private fun DrawScope.drawMoon(alpha: Float) {
    val r = size.minDimension / 2
    drawCircle(
        Brush.radialGradient(
            listOf(Color(0xFFFFFCEE), Color(0xFFF7E9B8), Color(0xFFE6CD86)),
            center = center + Offset(-r * 0.25f, -r * 0.3f),
            radius = r * 1.35f,
        ),
        alpha = alpha,
    )
    // Seas and craters, faint.
    val sea = Color(0xFFCDB26C)
    for ((x, y, rr) in listOf(
        Triple(-0.32f, -0.12f, 0.22f), Triple(0.18f, 0.28f, 0.17f), Triple(0.36f, -0.3f, 0.1f),
        Triple(-0.12f, 0.44f, 0.08f), Triple(0.05f, -0.5f, 0.07f), Triple(-0.5f, 0.25f, 0.06f),
    )) {
        drawCircle(sea.copy(alpha = 0.28f * alpha), r * rr, center + Offset(r * x, r * y))
    }
    // A soft rim.
    drawCircle(Color(0xFFFFF4CC).copy(alpha = 0.5f * alpha), r - 1.5f, style = Stroke(3f))
}

/**
 * The sleigh team in silhouette, flying left to right on a gentle rise,
 * [p] 0..1 across, [ms] for the gallop.
 */
private fun DrawScope.drawSleighAcross(p: Float, alpha: Float, ms: Float) {
    val d = size.minDimension
    // The team, 100 units long, a little under the button's width.
    val unit = d * 0.0078f
    val length = 100f * unit
    val x = -length + p * (d + length * 1.15f)
    val y = d * (0.64f - 0.2f * p) + sin(p * PI.toFloat() * 2f) * d * 0.015f
    val ink = Color(0xFF0E1726).copy(alpha = alpha)
    translate(x, y) {
        rotate(-9f, pivot = Offset.Zero) {
            scale(unit, unit, pivot = Offset.Zero) {
                drawTeam(ink, ms, alpha)
            }
        }
    }
}

/** The team in units (the sleigh's rear runner at 0,0; facing right, +x). */
private fun DrawScope.drawTeam(ink: Color, ms: Float, alpha: Float) {
    val gallop = ms / 1000f * 9f
    // The sleigh: its body with a curled back, the runner curling up in front.
    val body = Path().apply {
        moveTo(0f, -18f)
        quadraticTo(-3f, -16f, 1f, -6f)
        lineTo(25f, -6f)
        quadraticTo(29f, -8f, 28f, -13f)
        lineTo(8f, -12f)
        quadraticTo(5f, -17f, 0f, -18f)
        close()
    }
    drawPath(body, ink)
    val runner = Path().apply {
        moveTo(-1f, -1f)
        lineTo(27f, -1f)
        quadraticTo(33f, -1f, 33f, -6f)
    }
    drawPath(runner, ink, style = Stroke(1.6f, cap = StrokeCap.Round))
    drawLine(ink, Offset(6f, -6f), Offset(6f, -1f), 1.4f)
    drawLine(ink, Offset(21f, -6f), Offset(21f, -1f), 1.4f)
    // The sack behind, Santa in front of it: body, head, the hat's tip blown back.
    drawCircle(ink, 5.5f, Offset(6f, -17f))
    drawCircle(ink, 5.5f, Offset(14f, -15f))
    drawCircle(ink, 3.3f, Offset(16.5f, -22.5f))
    val hat = Path().apply {
        moveTo(13.5f, -24f)
        lineTo(19.5f, -25f)
        quadraticTo(15f, -30f, 9f, -28f)
        close()
    }
    drawPath(hat, ink)
    // His arm out to the reins.
    drawLine(ink, Offset(16f, -16f), Offset(24f, -18f), 2.2f, StrokeCap.Round)
    // The reins to the team.
    drawLine(ink, Offset(24f, -18f), Offset(44f, -21f), 0.8f)
    drawLine(ink, Offset(44f, -21f), Offset(80f, -24f), 0.8f)
    // Three reindeer, the lead one Rudolph.
    for (i in 0 until 3) {
        val rx = 38f + i * 20f
        drawReindeer(ink, rx, -18f - i * 1.5f, gallop + i * 1.3f)
    }
    // Rudolph's nose, aglow.
    val nose = Offset(38f + 2 * 20f + 17.5f, -18f - 3f - 7.5f)
    drawCircle(
        Brush.radialGradient(listOf(Color(0xFFFF4A4A).copy(alpha = alpha), Color(0x00FF4A4A)), center = nose, radius = 4f),
        radius = 4f, center = nose,
    )
    drawCircle(Color(0xFFFF3B3B).copy(alpha = alpha), 1.2f, nose)
}

/** A reindeer facing right, its back at [x],[y] (units), legs in gallop phase [g]. */
private fun DrawScope.drawReindeer(ink: Color, x: Float, y: Float, g: Float) {
    val s = sin(g)
    // Body.
    drawOval(ink, topLeft = Offset(x, y - 3.5f), size = androidx.compose.ui.geometry.Size(14f, 7f))
    // Neck and head.
    drawLine(ink, Offset(x + 12f, y - 1f), Offset(x + 15.5f, y - 6.5f), 3f, StrokeCap.Round)
    drawOval(ink, topLeft = Offset(x + 13.5f, y - 9f), size = androidx.compose.ui.geometry.Size(5.5f, 3.2f))
    // Antlers.
    drawLine(ink, Offset(x + 15f, y - 8.5f), Offset(x + 13f, y - 14f), 0.9f, StrokeCap.Round)
    drawLine(ink, Offset(x + 13.8f, y - 11.5f), Offset(x + 11f, y - 13f), 0.8f, StrokeCap.Round)
    drawLine(ink, Offset(x + 14.6f, y - 10f), Offset(x + 16.5f, y - 13.5f), 0.8f, StrokeCap.Round)
    // Tail.
    drawLine(ink, Offset(x + 0.5f, y - 1.5f), Offset(x - 1.5f, y - 3f), 1.2f, StrokeCap.Round)
    // Legs: forelegs reaching forward, hind legs kicking back, in turn.
    drawLine(ink, Offset(x + 11f, y + 2f), Offset(x + 15f + 2f * s, y + 6.5f), 1.3f, StrokeCap.Round)
    drawLine(ink, Offset(x + 10f, y + 2f), Offset(x + 13f - 2f * s, y + 7f), 1.3f, StrokeCap.Round)
    drawLine(ink, Offset(x + 3f, y + 2f), Offset(x - 1.5f - 2f * s, y + 6f), 1.3f, StrokeCap.Round)
    drawLine(ink, Offset(x + 4f, y + 2f), Offset(x + 0.5f + 2f * s, y + 7f), 1.3f, StrokeCap.Round)
}

/*
 * And the moment the VPN goes off: the button is a clear glass snow globe,
 * shaken: the snow swirls in it, then drifts down and settles in a drift at
 * the bottom; then the globe fades away into the plain button.
 */

private const val SLEEP_MS = 3400
private const val SLEEP_FADE_MS = 800f

/**
 * The snow globe: plays once each time the VPN goes [disconnected] after it
 * was [connected] (not on a reconnect or a server change, which pass through
 * connecting), while the decor is on; cut short as soon as it is turned on
 * again (connecting).
 */
@Composable
fun rememberSleepMoment(connected: Boolean, disconnected: Boolean): ButtonMoment {
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val moment = remember { ButtonMoment(scope) }
    val wasOn = remember { booleanArrayOf(connected) }
    LaunchedEffect(connected, disconnected) {
        if (connected) wasOn[0] = true
        when {
            !disconnected -> moment.cut()
            wasOn[0] -> {
                wasOn[0] = false
                if (NewYear.state.value.active && NewYear.state.value.scenes) moment.play(SLEEP_MS)
            }
        }
    }
    return moment
}

/** Draws the shaken snow globe over the button's content (inside its circle). */
fun Modifier.sleepMoment(m: ButtonMoment): Modifier = drawWithContent {
    drawContent()
    val k = m.t
    if (k <= 0f || k >= 1f) return@drawWithContent
    val ms = k * SLEEP_MS
    // In and out softly (eased), the globe forming as it comes.
    val a = smooth(minOf(ms / SLEEP_FADE_MS, (SLEEP_MS - ms) / SLEEP_FADE_MS, 1f)) * m.fade
    val form = smooth(ms / (SLEEP_FADE_MS * 1.2f))
    drawSnowGlobe(a, ms / 1000f, form)
}

/** A flake in the globe: where it starts (radii from the middle), its swirl and fall. */
private class ShakenFlake(val x: Float, val y: Float, val size: Float, val swirl: Float, val phase: Float, val fall: Float)

private val SHAKEN_FLAKES: List<ShakenFlake> = run {
    val r = kotlin.random.Random(1231)
    val out = ArrayList<ShakenFlake>()
    while (out.size < 70) {
        val x = r.nextFloat() * 2f - 1f
        val y = r.nextFloat() * 2f - 1f
        if (x * x + y * y > 0.8f) continue
        out += ShakenFlake(
            x = x, y = y,
            size = 0.012f + r.nextFloat() * 0.022f,
            swirl = 0.15f + r.nextFloat() * 0.25f,
            phase = r.nextFloat() * 6.28f,
            fall = 0.25f + r.nextFloat() * 0.3f,
        )
    }
    out
}

/** The drift's top at [x] (radii), [h] its height so far (radii). */
private fun driftTop(x: Float, h: Float) = 0.86f - h + sin(x * 5f) * 0.025f

private fun smooth(x: Float): Float {
    val k = x.coerceIn(0f, 1f)
    return k * k * (3f - 2f * k)
}

/** [form] 0..1: the rim and shine drawn round as the glass appears. */
private fun DrawScope.drawSnowGlobe(alpha: Float, t: Float, form: Float) {
    val r = size.minDimension / 2
    // The glass: clear, a faint cool tint deepening to the rim.
    drawCircle(
        Brush.radialGradient(
            listOf(Color(0x14DDEEFF), Color(0x22CFE4FF), Color(0x55B9D6F5)),
            center = center, radius = r,
        ),
        alpha = alpha,
    )
    // The drift growing at the bottom as the snow settles.
    val h = 0.2f * (t / 2.6f).coerceIn(0f, 1f).let { 1f - (1f - it) * (1f - it) }
    val drift = Path().apply {
        moveTo(center.x - r, center.y + driftTop(-1f, h) * r)
        var x = -1f
        while (x <= 1f) {
            lineTo(center.x + x * r, center.y + driftTop(x, h) * r)
            x += 0.05f
        }
        lineTo(center.x + r, center.y + r)
        lineTo(center.x - r, center.y + r)
        close()
    }
    drawPath(
        drift,
        Brush.verticalGradient(
            listOf(Color.White, Color(0xFFDCE8F5)),
            startY = center.y + (0.86f - h) * r, endY = center.y + r,
        ),
        alpha = alpha * 0.95f,
    )
    // The snow: the shake swelling then dying away (no jolt at the start),
    // the flakes then falling and settling; each fades in on its own.
    val calm = kotlin.math.exp(-t / 1.1f)
    val shake = smooth(t / 0.6f) * calm
    for (f in SHAKEN_FLAKES) {
        val swirl = f.swirl * shake
        val own = smooth((t - 0.1f - f.phase / 6.28f * 0.5f) / 0.45f)
        if (own <= 0f) continue
        val x = f.x + sin(t * 3.2f + f.phase) * swirl
        var y = f.y - 0.3f * shake + kotlin.math.cos(t * 2.7f + f.phase) * swirl * 0.7f + f.fall * t * (1f - calm * 0.6f)
        val floor = driftTop(x, h)
        val settled = y >= floor
        if (settled) y = floor
        if (x * x + y * y > 0.95f) continue
        // Settled flakes melt into the drift.
        val a = alpha * own * if (settled) 0.4f else 0.95f
        drawCircle(Color.White.copy(alpha = a), f.size * r, center + Offset(x * r, y * r))
    }
    // The glass's shine: a curved window of light at the upper left, a small glint below right.
    drawArc(
        Color.White.copy(alpha = 0.55f * alpha), 195f, 70f * form, false,
        topLeft = center - Offset(r * 0.78f, r * 0.78f),
        size = androidx.compose.ui.geometry.Size(r * 1.56f, r * 1.56f),
        style = Stroke(r * 0.07f, cap = StrokeCap.Round),
    )
    drawCircle(Color.White.copy(alpha = 0.6f * alpha * form), r * 0.05f, center + Offset(-r * 0.42f, -r * 0.62f))
    drawArc(
        Color.White.copy(alpha = 0.3f * alpha), 20f, 35f * form, false,
        topLeft = center - Offset(r * 0.8f, r * 0.8f),
        size = androidx.compose.ui.geometry.Size(r * 1.6f, r * 1.6f),
        style = Stroke(r * 0.035f, cap = StrokeCap.Round),
    )
    // Its rim.
    drawArc(
        Color.White.copy(alpha = 0.45f * alpha), -90f, 360f * form, false,
        topLeft = center - Offset(r * 0.98f, r * 0.98f),
        size = androidx.compose.ui.geometry.Size(r * 1.96f, r * 1.96f),
        style = Stroke(r * 0.03f),
    )
}
