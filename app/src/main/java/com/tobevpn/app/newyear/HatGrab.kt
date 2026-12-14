package com.tobevpn.app.newyear

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.tobevpn.app.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

// The logo in About, the New Year hat on it. Pull the hat off and a hand
// reaches out from behind the logo, grabs it and puts it back; the first
// time, the achievement "Hat thief". Only a press on the logo itself (not
// on the hat) holds for the diagnostics.

private val LOGO = 88.dp
private val BOX_W = 120.dp
private val ROOM_ABOVE = 24.dp

// The hat on the logo, in the logo's widths (as before: tilted 8°).
private const val HAT_W = 0.94f
private const val HAT_LEFT = 0.255f
private const val HAT_TOP = -0.22f

/** Where the hand grips the hat (by its brim), in the logo's widths. */
private const val GRIP_X = 0.70f
private const val GRIP_Y = 0.42f

/** The arm comes out from behind the logo's middle. */
private const val ARM_X = 0.5f
private const val ARM_Y = 0.58f

@Composable
fun AboutLogo(
    hatOn: Boolean,
    onLongPress: () -> Unit,
    onHatAchievement: () -> Unit,
    holdMillis: Long,
) {
    val longPress by rememberUpdatedState(onLongPress)
    val earned by rememberUpdatedState(onHatAchievement)
    if (!hatOn) {
        Image(
            painter = painterResource(R.drawable.onboarding_logo),
            contentDescription = null,
            modifier = Modifier
                .size(LOGO)
                .pointerInput(Unit) { holdForDiagnostics(holdMillis) { longPress() } },
        )
        return
    }
    val hat = ImageBitmap.imageResource(R.drawable.ny_furhat)
    val scope = rememberCoroutineScope()
    val slop = LocalViewConfiguration.current.touchSlop
    // The hat pulled off its place by (px); the hand: how far out (0 behind
    // the logo, 1 at the hat), its grip (0 open, 1 closed).
    var hatShift by remember { mutableStateOf(Offset.Zero) }
    val reach = remember { Animatable(0f) }
    val grip = remember { Animatable(0f) }
    var busy by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .width(BOX_W)
            .height(ROOM_ABOVE + LOGO)
            .drawBehind {
                // The hand: behind the logo, so it comes out from behind it.
                if (reach.value <= 0f) return@drawBehind
                val w = LOGO.toPx()
                val o = Offset((size.width - w) / 2, ROOM_ABOVE.toPx())
                val from = o + Offset(ARM_X * w, ARM_Y * w)
                val to = o + Offset(GRIP_X * w, GRIP_Y * w) + hatShift
                drawHand(from, from + (to - from) * reach.value, grip.value, w)
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val w = LOGO.toPx()
                    val o = Offset((size.width - w) / 2, ROOM_ABOVE.toPx())
                    val p = down.position - o
                    val onHat = !busy &&
                        p.x in HAT_LEFT * w..(HAT_LEFT + HAT_W) * w &&
                        p.y in HAT_TOP * w..(HAT_TOP + HAT_W * 0.78f) * w
                    if (!onHat) {
                        // The logo itself: held long, the diagnostics.
                        val onLogo = p.x in 0f..w && p.y in 0f..w
                        if (!onLogo) return@awaitEachGesture
                        val up = withTimeoutOrNull(holdMillis) {
                            while (true) {
                                val e = awaitPointerEvent()
                                if (e.changes.all { !it.pressed }) break
                                if (e.changes.any { it.isConsumed }) break
                            }
                            true
                        }
                        if (up == null) longPress()
                        return@awaitEachGesture
                    }
                    // The hat: pulled along with the finger.
                    var dragging = false
                    var moved = Offset.Zero
                    while (true) {
                        val e = awaitPointerEvent()
                        val change = e.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        val d = change.positionChange()
                        moved += d
                        if (!dragging && moved.getDistance() > slop) dragging = true
                        if (dragging) {
                            change.consume()
                            val next = hatShift + d
                            // Not further than a couple of logos away.
                            val limit = w * 1.8f
                            val len = next.getDistance()
                            hatShift = if (len > limit) next * (limit / len) else next
                        }
                    }
                    if (!dragging || hatShift.getDistance() < w * 0.08f) {
                        // Let go almost in place: it settles back.
                        val start = hatShift
                        scope.launch {
                            val back = Animatable(1f)
                            back.animateTo(0f, tween(200)) { hatShift = start * value }
                        }
                        return@awaitEachGesture
                    }
                    busy = true
                    scope.launch {
                        // Out from behind the logo, to the hat; grip it; put it
                        // back on; let go; back behind the logo.
                        grip.snapTo(0f)
                        reach.snapTo(0.001f)
                        reach.animateTo(1f, tween(380, easing = FastOutSlowInEasing))
                        grip.animateTo(1f, tween(140))
                        delay(120)
                        val start = hatShift
                        val back = Animatable(1f)
                        back.animateTo(0f, tween(650, easing = FastOutSlowInEasing)) { hatShift = start * value }
                        hatShift = Offset.Zero
                        delay(80)
                        grip.animateTo(0f, tween(140))
                        reach.animateTo(0f, tween(320, easing = LinearOutSlowInEasing))
                        busy = false
                        if (NewYear.unlockHatAchievement()) {
                            delay(200)
                            earned()
                        }
                    }
                }
            },
    ) {
        Image(
            painter = painterResource(R.drawable.onboarding_logo),
            contentDescription = null,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .size(LOGO)
                .drawWithContent {
                    drawContent()
                    val w = size.width * HAT_W
                    val left = size.width * HAT_LEFT + hatShift.x
                    val top = size.height * HAT_TOP + hatShift.y
                    val pivot = Offset(left + w / 2, top + w / 2)
                    val bitmap = hat.asAndroidBitmap()
                    val dst = android.graphics.RectF(left, top, left + w, top + w)
                    // Its shadow falls only on the shield it is worn on:
                    // drawn in a layer, then kept only where the logo is.
                    drawIntoCanvas { canvas ->
                        val native = canvas.nativeCanvas
                        native.saveLayer(0f, 0f, size.width, size.height, null)
                        rotate(8f, pivot = pivot) {
                            drawIntoCanvas { rotated ->
                                SpriteShadow.draw(
                                    rotated.nativeCanvas, bitmap, dst,
                                    -1.dp.toPx(), 4.dp.toPx(), 4.dp.toPx(), 0.5f,
                                )
                            }
                        }
                        val mask = android.graphics.Paint().apply {
                            xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.DST_IN)
                        }
                        native.saveLayer(0f, 0f, size.width, size.height, mask)
                        drawContent()
                        native.restore()
                        native.restore()
                    }
                    rotate(8f, pivot = pivot) {
                        drawIntoCanvas { canvas ->
                            val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG or android.graphics.Paint.FILTER_BITMAP_FLAG)
                            canvas.nativeCanvas.drawBitmap(bitmap, null, dst, paint)
                        }
                    }
                },
        )
    }
}

private suspend fun androidx.compose.ui.input.pointer.PointerInputScope.holdForDiagnostics(holdMillis: Long, onHold: () -> Unit) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false)
        val up = withTimeoutOrNull(holdMillis) {
            while (true) {
                val e = awaitPointerEvent()
                if (e.changes.all { !it.pressed }) break
            }
            true
        }
        if (up == null) onHold()
    }
}

private val SLEEVE = Color(0xFFD7263D)
private val SLEEVE_DARK = Color(0xFFA81B2E)
private val CUFF = Color(0xFFFFFFFF)
private val SKIN = Color(0xFFF6C9A5)
private val SKIN_LINE = Color(0xFFD9A07C)

/** Santa's arm (a red sleeve, a white fur cuff) and hand, from [from] to [hand]. */
internal fun DrawScope.drawHand(from: Offset, hand: Offset, grip: Float, w: Float) {
    val dx = hand.x - from.x
    val dy = hand.y - from.y
    val len = hypot(dx, dy)
    val angle = if (len < 0.5f) -Math.PI.toFloat() / 4 else atan2(dy, dx)
    val dir = Offset(cos(angle), sin(angle))
    val side = Offset(-dir.y, dir.x)
    val wrist = hand - dir * (w * 0.07f)
    // The sleeve.
    drawLine(SLEEVE_DARK, from, wrist, strokeWidth = w * 0.15f, cap = StrokeCap.Round)
    drawLine(SLEEVE, from, wrist, strokeWidth = w * 0.12f, cap = StrokeCap.Round)
    // The cuff.
    drawCircle(CUFF, radius = w * 0.085f, center = wrist)
    // The palm and fingers (curling in as it grips), the thumb on one side.
    val curl = 1f - grip * 0.45f
    for (i in -1..1) {
        val tip = hand + dir * (w * 0.065f * curl) + side * (w * 0.032f * i)
        drawCircle(SKIN_LINE, radius = w * 0.03f, center = tip)
        drawCircle(SKIN, radius = w * 0.026f, center = tip)
    }
    drawCircle(SKIN, radius = w * 0.062f, center = hand)
    val thumb = hand + side * (w * 0.06f * (1f - grip * 0.3f)) + dir * (w * 0.02f)
    drawCircle(SKIN_LINE, radius = w * 0.028f, center = thumb)
    drawCircle(SKIN, radius = w * 0.024f, center = thumb)
}
