package com.tobevpn.app.newyear

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/*
 * Fireworks over Home: the "ToBeVPN" title tapped by anyone without a secret
 * of their own (while the New Year decor is on). Each tap sends up a volley
 * of rockets from the bottom; each bursts into a coloured ball of sparks that
 * drift down and fade. Drawn over everything, taking no touches.
 */

private const val ROCKETS = 9
private const val ROCKET_GAP = 0.42f
private const val RISE = 0.9f
private const val SPARK_LIFE = 3.0f
private const val SPARKS = 110
private const val DRAG = 1.2f
/** At most this many volleys in the sky at once (more taps are let go, to spare the phone); all of them, the achievement. */
private const val MAX_VOLLEYS = 3
private const val SHOW_LENGTH = (ROCKETS - 1) * ROCKET_GAP + RISE + SPARK_LIFE

private val PALETTE = listOf(
    Color(0xFFFFD54F), Color(0xFFFF5252), Color(0xFF69F0AE), Color(0xFF40C4FF),
    Color(0xFFE040FB), Color(0xFFFFAB40), Color(0xFFFFFFFF),
)

@Stable
class TitleFireworks {
    /** Each volley: when it went up (s, on the shared clock) and its seed. */
    internal val volleys = mutableStateListOf<Pair<Float, Int>>()
    internal var now by mutableFloatStateOf(0f)
    private var seed = 1

    /** Some volley still in the sky. */
    val active: Boolean get() = volleys.isNotEmpty()

    fun launch() {
        if (volleys.size >= MAX_VOLLEYS) return
        volleys += now to seed++
        NewYear.markFireworksFound()
        // A cannonade: «Салютный залп».
        if (volleys.size == MAX_VOLLEYS) NewYear.unlockSaluteAchievement()
    }
}

@Composable
fun rememberTitleFireworks(): TitleFireworks = remember { TitleFireworks() }

/** The achievement's badge: three bursts in a night sky. */
@Composable
internal fun SaluteBadge(modifier: Modifier = Modifier) {
    Canvas(modifier.then(Modifier.clip(androidx.compose.foundation.shape.CircleShape))) {
        drawCircle(Brush.verticalGradient(listOf(Color(0xFF0B1630), Color(0xFF1C3358))))
        val u = size.minDimension
        for ((c, colour, rad) in listOf(
            Triple(Offset(0.38f, 0.36f), Color(0xFFFFD54F), 0.26f),
            Triple(Offset(0.7f, 0.5f), Color(0xFFFF5252), 0.18f),
            Triple(Offset(0.42f, 0.72f), Color(0xFF40C4FF), 0.14f),
        )) {
            val p = Offset(c.x * u, c.y * u)
            for (k in 0 until 14) {
                val a = k / 14f * 2f * PI.toFloat()
                val d = Offset(cos(a), sin(a))
                drawLine(colour, p + d * (rad * u * 0.35f), p + d * (rad * u), strokeWidth = u * 0.03f, cap = StrokeCap.Round)
            }
            drawCircle(Color.White, u * 0.025f, p)
        }
    }
}

/** The fireworks' layer: fills its parent, draws only while a volley is on. */
@Composable
fun TitleFireworksLayer(fireworks: TitleFireworks) {
    if (fireworks.volleys.isEmpty()) return
    LaunchedEffect(Unit) {
        val start = withFrameNanos { it } - (fireworks.now * 1e9f).toLong()
        while (fireworks.volleys.isNotEmpty()) {
            withFrameNanos { fireworks.now = (it - start) / 1e9f }
            fireworks.volleys.removeAll { fireworks.now - it.first > SHOW_LENGTH }
        }
    }
    Canvas(Modifier.fillMaxSize()) {
        val now = fireworks.now
        for ((at, seed) in fireworks.volleys) drawVolley(now - at, seed)
    }
}

private fun DrawScope.drawVolley(t: Float, seed: Int) {
    val r = Random(seed * 7919)
    val w = size.width
    val h = size.height
    val unit = minOf(w, h)
    for (i in 0 until ROCKETS) {
        // Where it starts, where it bursts, its colours: fixed for the volley.
        val x0 = w * (0.15f + r.nextFloat() * 0.7f)
        val x1 = x0 + w * (r.nextFloat() - 0.5f) * 0.18f
        val y1 = h * (0.16f + r.nextFloat() * 0.3f)
        val main = PALETTE[r.nextInt(PALETTE.size)]
        val second = PALETTE[r.nextInt(PALETTE.size)]
        val power = unit * (0.6f + r.nextFloat() * 0.25f)
        val sparkSeed = r.nextInt()
        val lt = t - i * ROCKET_GAP
        if (lt < 0f) continue
        if (lt < RISE) {
            // The rocket climbing, slowing near the top, a fading trail.
            val k = lt / RISE
            val e = 1f - (1f - k) * (1f - k)
            val p = Offset(x0 + (x1 - x0) * e, h + 10f - (h + 10f - y1) * e)
            val prev = (k - 0.12f).coerceAtLeast(0f).let { 1f - (1f - it) * (1f - it) }
            val q = Offset(x0 + (x1 - x0) * prev, h + 10f - (h + 10f - y1) * prev)
            drawLine(
                Brush.linearGradient(listOf(Color.Transparent, Color(0xFFFFE9B0)), start = q, end = p),
                q, p, strokeWidth = 3.5f * density, cap = StrokeCap.Round,
            )
            drawCircle(Color.White, 3.5f * density, p)
            continue
        }
        val st = lt - RISE
        if (st > SPARK_LIFE) continue
        val burst = Offset(x1, y1)
        // A flash at the burst.
        if (st < 0.4f) {
            val f = 1f - st / 0.4f
            drawCircle(
                Brush.radialGradient(listOf(main.copy(alpha = 0.6f * f), Color.Transparent), center = burst, radius = unit * 0.3f),
                radius = unit * 0.3f, center = burst,
            )
        }
        val sr = Random(sparkSeed)
        val life = st / SPARK_LIFE
        for (j in 0 until SPARKS) {
            val ang = (j + sr.nextFloat() * 0.6f) / SPARKS * 2f * PI.toFloat()
            val speed = power * (0.55f + sr.nextFloat() * 0.45f)
            val colour = if (j % 3 == 0) second else main
            val tw = sr.nextFloat() * 6.28f
            fun at(s: Float): Offset {
                val go = (1f - exp(-DRAG * s)) / DRAG
                val fall = 0.22f * unit * (s - go)
                return burst + Offset(cos(ang) * speed * go, sin(ang) * speed * go + fall)
            }
            val p = at(st)
            val tail = at((st - 0.09f).coerceAtLeast(0f))
            // Fading out, twinkling towards the end.
            val fade = (1f - life * life).coerceIn(0f, 1f)
            val twinkle = if (life > 0.5f) 0.5f + 0.5f * sin(st * 30f + tw) else 1f
            val a = fade * twinkle
            drawLine(colour.copy(alpha = 0.6f * a), tail, p, strokeWidth = 3.2f * density, cap = StrokeCap.Round)
            drawCircle(colour.copy(alpha = a), 2.8f * density * (1f - 0.4f * life), p)
        }
    }
}

/** The snow clearer's badge: a clean block, a shovel tossing its snow off. */
@Composable
internal fun SweepBadge(modifier: Modifier = Modifier) {
    Canvas(modifier.then(Modifier.clip(androidx.compose.foundation.shape.CircleShape))) {
        drawCircle(Brush.verticalGradient(listOf(Color(0xFF0B1630), Color(0xFF1C3358))))
        val u = size.minDimension
        // The block, swept: a card with a teal edge.
        drawRoundRect(
            Color(0xFF26C6DA),
            topLeft = Offset(0.2f * u, 0.62f * u),
            size = androidx.compose.ui.geometry.Size(0.6f * u, 0.16f * u),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(0.04f * u),
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 0.035f * u),
        )
        // The shovel: handle and blade, its snow flying up and off.
        drawLine(Color(0xFFB0855A), Offset(0.3f * u, 0.22f * u), Offset(0.55f * u, 0.5f * u), strokeWidth = 0.05f * u, cap = StrokeCap.Round)
        drawLine(Color(0xFFB0855A), Offset(0.24f * u, 0.27f * u), Offset(0.36f * u, 0.17f * u), strokeWidth = 0.045f * u, cap = StrokeCap.Round)
        val blade = androidx.compose.ui.graphics.Path().apply {
            moveTo(0.5f * u, 0.47f * u)
            lineTo(0.66f * u, 0.43f * u)
            lineTo(0.7f * u, 0.58f * u)
            lineTo(0.56f * u, 0.62f * u)
            close()
        }
        drawPath(blade, Color(0xFFB0BEC5))
        drawCircle(Color.White, 0.06f * u, Offset(0.62f * u, 0.45f * u))
        for ((x, y, r) in listOf(Triple(0.72f, 0.32f, 0.04f), Triple(0.8f, 0.24f, 0.03f), Triple(0.68f, 0.22f, 0.025f), Triple(0.84f, 0.36f, 0.02f))) {
            drawCircle(Color.White, r * u, Offset(x * u, y * u))
        }
    }
}
