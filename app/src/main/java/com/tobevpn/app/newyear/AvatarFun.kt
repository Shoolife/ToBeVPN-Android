package com.tobevpn.app.newyear

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Snowballs at one's own avatar (Settings' account card), during the New
 * Year decor: each tap throws one from off to the lower right; it hits where
 * tapped (the avatar flinches, snow sprays), sticks as a lump that slowly
 * slides and drips; the tenth packs it in snow, and Santa's hand (the one
 * from About's logo) comes out from behind it and wipes it clean.
 */
@Composable
fun AvatarFunBox(size: Dp, content: @Composable () -> Unit) {
    val active = NewYear.state.collectAsStateWithLifecycle().value.let { it.active && it.snowballs }
    if (!active) {
        content()
        return
    }
    // Once the snowball achievement is had, the snowballs are done: the
    // avatar wears its wreath, and a tap picks it.
    val achievements by NewYear.achievements.collectAsStateWithLifecycle()
    if (achievements.any { it.id == NewYear.ACHIEVEMENT_SNOWBALL }) {
        WreathedAvatar(size, content)
        return
    }
    SnowballAvatar(size, content)
}

@Composable
private fun SnowballAvatar(size: Dp, content: @Composable () -> Unit) {
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    // A clock for the snow, ticking only while some is about.
    var now by remember { mutableLongStateOf(0L) }
    val balls = remember { mutableStateListOf<Ball>() }
    val lumps = remember { mutableStateListOf<Lump>() }
    val flakes = remember { mutableStateListOf<Flake>() }
    val alive = balls.size + lumps.size + flakes.size
    LaunchedEffect(alive > 0) {
        while (balls.size + lumps.size + flakes.size > 0) {
            withFrameMillis { t ->
                now = t
                // Landed balls become lumps, with a spray.
                val landed = balls.filter { t - it.at >= FLIGHT }
                for (b in landed) {
                    balls.remove(b)
                    lumps += Lump(t, b.x, b.y, b.seed)
                    flakes += spray(t, b.x, b.y, b.seed)
                }
                lumps.removeAll { t - it.at > LUMP_LIFE }
                flakes.removeAll { t - it.at > it.life }
            }
        }
    }

    var hits by remember { mutableIntStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    // The flinch: a squash and a tilt away from the hit.
    val flinch = remember { Animatable(0f) }
    var flinchDir by remember { mutableStateOf(0f) }
    val cover = remember { Animatable(0f) }
    // The hand, always drawn in front: out from behind the avatar (reach
    // 0..1, the part over the avatar hidden, so it comes from behind it),
    // then along one smooth path over the face and back to the edge (wipe
    // 0..1, all of it shown: it is wholly off the avatar where this turns),
    // then behind again.
    val reach = remember { Animatable(0f) }
    val wipe = remember { Animatable(0f) }
    var wiping by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .size(size)
            .pointerInput(Unit) {
                detectTapGestures { at ->
                    if (busy) return@detectTapGestures
                    val x = at.x / this.size.width
                    val y = at.y / this.size.height
                    scope.launch {
                        val t = withFrameMillis { it }
                        balls += Ball(t, x, y, Random.nextInt())
                        delay(FLIGHT)
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        flinchDir = if (x < 0.5f) 1f else -1f
                        flinch.snapTo(1f)
                        flinch.animateTo(0f, spring(dampingRatio = 0.35f, stiffness = Spring.StiffnessMedium))
                    }
                    hits += 1
                    if (hits >= HITS_TO_COVER) {
                        busy = true
                        scope.launch {
                            delay(FLIGHT + 150)
                            cover.animateTo(1f, tween(450))
                            delay(450)
                            // Crawling out from behind the avatar.
                            reach.animateTo(1f, tween(800, easing = FastOutSlowInEasing))
                            delay(100)
                            wiping = true
                            // A light tick at each turn of the strokes.
                            launch {
                                delay(WIPE_MS / 9)
                                repeat(6) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    delay(WIPE_MS / 7)
                                }
                            }
                            launch {
                                // Snow falling off the hand as it wipes.
                                while (wiping && wipe.value < 0.92f) {
                                    val t = withFrameMillis { it }
                                    if (wipe.value > 0.08f) flakes += crumbs(t, handAt(wipeAngle(wipe.value)))
                                    delay(80)
                                }
                            }
                            wipe.animateTo(1f, tween(WIPE_MS.toInt(), easing = FastOutSlowInEasing))
                            // All wiped: the snow goes now, before the wiping stops
                            // being drawn (else it would flash back for a frame).
                            lumps.clear()
                            cover.snapTo(0f)
                            wiping = false
                            wipe.snapTo(0f)
                            // Crawling back behind the avatar.
                            reach.animateTo(0f, tween(800, easing = FastOutSlowInEasing))
                            delay(450)
                            hits = 0
                            busy = false
                            // The first time: the achievement, then the wreaths to choose from.
                            if (NewYear.unlockSnowballAchievement()) AvatarWreath.openPicker.value = true
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        val f = flinch.value
        Box(
            modifier = Modifier
                .size(size)
                .graphicsLayer {
                    scaleX = 1f - 0.06f * f
                    scaleY = 1f - 0.08f * f
                    rotationZ = flinchDir * 7f * f
                },
            contentAlignment = Alignment.Center,
        ) {
            content()
            // The snow stuck on the photo, inside its circle.
            Canvas(
                Modifier
                    .size(size)
                    .clip(CircleShape)
                    .graphicsLayer { compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen },
            ) {
                for (l in lumps) drawLump(l, now)
                if (cover.value > 0f) drawCover(cover.value)
                // Wiped clean where the hand has been.
                // The forearm and hand sweep it off, like a wiper.
                if (wiping && wipe.value > 0f) {
                    val w = this.size.width
                    val steps = (wipe.value * WIPE_SAMPLES).toInt()
                    for (i in 0..steps) {
                        val hand = handAt(wipeAngle(i / WIPE_SAMPLES.toFloat())) * w
                        drawLine(
                            Color.Black, ELBOW * w, hand,
                            strokeWidth = w * 0.3f,
                            cap = StrokeCap.Round,
                            blendMode = androidx.compose.ui.graphics.BlendMode.Clear,
                        )
                        drawCircle(Color.Black, w * 0.2f, hand, blendMode = androidx.compose.ui.graphics.BlendMode.Clear)
                    }
                }
            }
        }
        // Balls in flight and loose snow: free of the circle.
        Canvas(Modifier.size(size)) {
            for (fl in flakes) drawFlake(fl, now)
            for (b in balls) drawBall(b, now)
            // The hand.
            if (wiping) {
                drawSantaArm(wipeAngle(wipe.value), shift = 0f, forearmBehind = false)
            } else if (reach.value > 0f) {
                // Crawling out from behind the avatar (and back), a little sway.
                val k = reach.value
                drawSantaArm(
                    START_ANGLE,
                    shift = -(1f - k) * CRAWL,
                    forearmBehind = true,
                    sway = sin(k * PI.toFloat() * 3f) * 0.02f * (1f - k),
                )
            }
        }
    }
}

private const val HITS_TO_COVER = 10
private const val WIPE_MS = 3200L
private const val WIPE_SAMPLES = 320
/** Santa's hand as drawn by [drawHand], scaled to the avatar. */
private const val HAND_SCALE = 1.35f
/**
 * Santa's arm, bent at the elbow: the shoulder hidden behind the avatar, the
 * elbow fixed just past its right edge (avatar widths); only the forearm and
 * hand move, turning about the elbow (angles in degrees, screen axes: -90 up,
 * -180 left, -270 down).
 */
private val SHOULDER = Offset(0.55f, 0.62f)
private val ELBOW = Offset(1.15f, 0.55f)
private const val FOREARM = 1.15f
/** The hand never above / below these (avatar heights): the arm bends rather than reach out. */
private const val HAND_TOP = 0.08f
private const val HAND_BOTTOM = 0.95f
/**
 * The forearm as the arm crawls out and back: bent up beside the avatar, the
 * hand at its top (wholly off it, so it can come in front unseen).
 */
private const val START_ANGLE = -100f
/** How far left (behind the avatar) the arm starts, so all of it is hidden, in avatar widths. */
private const val CRAWL = 1.55f
/** The wipe: down onto the face, three sweeps up and down it, back up beside it. */
private val WIPE_ANGLES = floatArrayOf(START_ANGLE, -126f, -230f, -126f, -230f, -126f, -230f, START_ANGLE)

private fun handAt(angle: Float): Offset {
    val a = Math.toRadians(angle.toDouble())
    val up = -sin(a).toFloat()
    val reach = when {
        up > 0.01f -> minOf(FOREARM, (ELBOW.y - HAND_TOP) / up)
        up < -0.01f -> minOf(FOREARM, (HAND_BOTTOM - ELBOW.y) / -up)
        else -> FOREARM
    }
    return ELBOW + Offset(cos(a).toFloat(), sin(a).toFloat()) * reach
}

/** The forearm's angle along the wipe, [k] 0..1: eased in and out at each turn, as a wiper. */
private fun wipeAngle(k: Float): Float {
    val segs = WIPE_ANGLES.size - 1
    val x = k.coerceIn(0f, 1f) * segs
    val i = x.toInt().coerceAtMost(segs - 1)
    val t = x - i
    val eased = (1f - cos(t * PI.toFloat())) / 2f
    return WIPE_ANGLES[i] + (WIPE_ANGLES[i + 1] - WIPE_ANGLES[i]) * eased
}

/**
 * Santa's arm, the forearm at [angle], moved [shift] avatar widths to the
 * right (and [sway] down). "Behind the avatar" is the avatar's circle and all
 * left of its middle: the upper arm is always behind it (the shoulder there);
 * the forearm and hand too while [forearmBehind], else in front of it.
 */
private fun DrawScope.drawSantaArm(angle: Float, shift: Float, forearmBehind: Boolean, sway: Float = 0f) {
    val w = size.width
    val move = Offset(shift, sway) * w
    val s = SHOULDER * w + move
    val e = ELBOW * w + move
    val h = handAt(angle) * w + move
    val behind = Path().apply {
        addOval(androidx.compose.ui.geometry.Rect(Offset.Zero, size))
        addRect(androidx.compose.ui.geometry.Rect(-w * 4, -w * 4, w / 2, w * 4))
    }
    val armW = w * HAND_SCALE
    clipPath(behind, androidx.compose.ui.graphics.ClipOp.Difference) {
        drawLine(SLEEVE_DARK_AV, s, e, strokeWidth = armW * 0.15f, cap = StrokeCap.Round)
        drawLine(SLEEVE_AV, s, e, strokeWidth = armW * 0.12f, cap = StrokeCap.Round)
        if (forearmBehind) drawHand(e, h, 0.15f, armW)
    }
    if (!forearmBehind) drawHand(e, h, 0.15f, armW)
}

private val SLEEVE_AV = Color(0xFFD7263D)
private val SLEEVE_DARK_AV = Color(0xFFA81B2E)

/** A few crumbs of snow off the wiping hand, [at] in avatar widths. */
private fun crumbs(t: Long, at: Offset): List<Flake> {
    val r = Random(t.toInt())
    return List(3) {
        Flake(
            at = t, x = at.x + (r.nextFloat() - 0.5f) * 0.15f, y = at.y + 0.05f,
            vx = (r.nextFloat() - 0.5f) * 0.4f, vy = r.nextFloat() * 0.2f,
            r = 0.01f + r.nextFloat() * 0.025f,
            life = 700L + r.nextInt(300),
            clump = r.nextFloat() < 0.5f,
        )
    }
}
private const val FLIGHT = 300L
private const val LUMP_LIFE = 10_000L

private val Snow = Color(0xFFFFFFFF)
private val SnowShade = Color(0xFFCFE0F2)
private val SnowDeep = Color(0xFF9FB8D3)

private class Ball(val at: Long, val x: Float, val y: Float, val seed: Int)
private class Lump(val at: Long, val x: Float, val y: Float, val seed: Int)
/** Loose snow, in units of the avatar's size per second. */
private class Flake(
    val at: Long, val x: Float, val y: Float, val vx: Float, val vy: Float,
    val r: Float, val life: Long, val clump: Boolean,
)

private fun spray(t: Long, x: Float, y: Float, seed: Int): List<Flake> {
    val r = Random(seed)
    // Back toward the thrower (the lower right is where it came from: away
    // from it is up and left), fanned out.
    val back = atan2(-0.6f, -1f)
    return List(22) {
        val a = back + (r.nextFloat() - 0.5f) * 2.6f
        val sp = 0.5f + r.nextFloat() * 1.1f
        Flake(
            at = t, x = x, y = y,
            vx = cos(a) * sp, vy = sin(a) * sp - 0.3f,
            r = 0.008f + r.nextFloat() * 0.02f,
            life = 650L + r.nextInt(500),
            clump = r.nextFloat() < 0.3f,
        )
    }
}

/** A snowball on its way: from off to the lower right, on an arc, turning, a powder trail behind. */
private fun DrawScope.drawBall(b: Ball, now: Long) {
    val w = size.width
    val k = ((now - b.at) / FLIGHT.toFloat()).coerceIn(0f, 1f)
    fun at(k: Float): Offset {
        val from = Offset(w * 1.9f, size.height * 1.5f)
        val to = Offset(b.x * w, b.y * size.height)
        val p = from + (to - from) * k
        return Offset(p.x, p.y - sin(k * PI).toFloat() * size.height * 0.4f)
    }
    val p = at(k)
    val radius = w * (0.12f - 0.035f * k)
    // The trail.
    for (i in 1..6) {
        val kk = (k - i * 0.05f).coerceAtLeast(0f)
        drawCircle(Snow.copy(alpha = 0.35f * (1f - i / 7f)), radius * (0.55f - i * 0.06f), at(kk))
    }
    // A soft shadow under, then the ball lit from the upper left.
    drawCircle(Color.Black.copy(alpha = 0.18f), radius, p + Offset(radius * 0.18f, radius * 0.22f))
    drawCircle(
        Brush.radialGradient(
            listOf(Snow, SnowShade, SnowDeep),
            center = p + Offset(-radius * 0.35f, -radius * 0.4f),
            radius = radius * 1.6f,
        ),
        radius, p,
    )
    // Packed-snow grain, turning as it flies.
    val r = Random(b.seed)
    rotate(k * 540f, pivot = p) {
        repeat(7) {
            val a = r.nextFloat() * 2 * PI
            val d = radius * 0.65f * sqrt(r.nextFloat())
            drawCircle(SnowDeep.copy(alpha = 0.45f), radius * 0.09f, p + Offset(cos(a).toFloat() * d, sin(a).toFloat() * d))
        }
    }
}

/** A lump stuck where the ball hit: an uneven blob, shaded, sliding and dripping. */
private fun DrawScope.drawLump(l: Lump, now: Long) {
    val age = (now - l.at).toFloat()
    val w = size.width
    val r = Random(l.seed)
    val pop = (age / 140f).coerceAtMost(1f).let { 1f - (1f - it) * (1f - it) }
    val slide = (age / LUMP_LIFE) * (age / LUMP_LIFE) * size.height * 0.5f
    val fade = 1f - ((age - LUMP_LIFE * 0.6f) / (LUMP_LIFE * 0.4f)).coerceIn(0f, 1f)
    val c = Offset(l.x * w, l.y * size.height + slide)
    val base = w * 0.14f * pop
    // The first frame (no age yet): nothing to draw, and a gradient of radius 0 throws.
    if (base < 1f) return
    val n = 14
    val radii = List(n) { base * (0.75f + r.nextFloat() * 0.45f) }
    // Smooth through the midpoints of an uneven polygon, squashed a little by the hit.
    fun pt(i: Int): Offset {
        val a = i * 2 * PI / n
        return c + Offset(cos(a).toFloat() * radii[i % n] * 1.12f, sin(a).toFloat() * radii[i % n] * 0.9f)
    }
    val blob = Path()
    val m0 = (pt(0) + pt(1)) / 2f
    blob.moveTo(m0.x, m0.y)
    for (i in 1..n) {
        val p = pt(i)
        val m = (p + pt(i + 1)) / 2f
        blob.quadraticTo(p.x, p.y, m.x, m.y)
    }
    blob.close()
    // Drips running down from its lower edge.
    repeat(2) { i ->
        val dx = (r.nextFloat() - 0.5f) * base * 1.1f
        val len = base * (0.4f + r.nextFloat() * 0.6f) * ((age - 600f * (i + 1)) / 3000f).coerceIn(0f, 1f)
        if (len > 0f) {
            val top = c + Offset(dx, base * 0.6f)
            drawLine(SnowShade.copy(alpha = 0.9f * fade), top, top + Offset(0f, len), strokeWidth = base * 0.22f, cap = StrokeCap.Round)
            drawCircle(Snow.copy(alpha = 0.9f * fade), base * 0.14f, top + Offset(0f, len))
        }
    }
    translate(base * 0.08f, base * 0.12f) { drawPath(blob, Color.Black.copy(alpha = 0.22f * fade)) }
    drawPath(
        blob,
        Brush.radialGradient(
            listOf(Snow, Snow, SnowShade),
            center = c + Offset(-base * 0.3f, -base * 0.35f),
            radius = base * 1.5f,
        ),
        alpha = fade,
    )
    // Grain and a glint.
    repeat(9) {
        val a = r.nextFloat() * 2 * PI
        val d = base * 0.75f * sqrt(r.nextFloat())
        drawCircle(SnowDeep.copy(alpha = 0.35f * fade), base * (0.05f + r.nextFloat() * 0.05f), c + Offset(cos(a).toFloat() * d, sin(a).toFloat() * d))
    }
    drawCircle(Color.White.copy(alpha = 0.9f * fade), base * 0.12f, c + Offset(-base * 0.35f, -base * 0.4f))
}

/** The tenth hit: the avatar packed in snow. */
private fun DrawScope.drawCover(k: Float) {
    drawCircle(
        Brush.radialGradient(
            listOf(Snow, Snow, SnowShade, SnowDeep),
            center = center + Offset(-size.width * 0.15f, -size.height * 0.2f),
            radius = size.minDimension * 0.75f,
        ),
        alpha = k,
    )
    val r = Random(3)
    repeat(26) {
        val a = r.nextFloat() * 2 * PI
        val d = size.minDimension * 0.45f * sqrt(r.nextFloat())
        drawCircle(SnowDeep.copy(alpha = 0.3f * k), size.minDimension * (0.015f + r.nextFloat() * 0.025f), center + Offset(cos(a).toFloat() * d, sin(a).toFloat() * d))
    }
}

/** Loose snow: a fleck, or a clump, falling. */
private fun DrawScope.drawFlake(f: Flake, now: Long) {
    val t = (now - f.at) / 1000f
    if (t < 0f) return
    val w = size.width
    val p = Offset(
        (f.x + f.vx * t) * w,
        (f.y + f.vy * t + 1.8f * t * t) * size.height,
    )
    val fade = 1f - ((now - f.at).toFloat() / f.life).coerceIn(0f, 1f)
    val radius = f.r * w
    if (f.clump) {
        drawCircle(SnowShade.copy(alpha = fade), radius, p + Offset(radius * 0.2f, radius * 0.25f))
        drawCircle(Snow.copy(alpha = fade), radius * 0.85f, p)
    } else {
        drawCircle(Snow.copy(alpha = 0.95f * fade), radius, p)
    }
}
