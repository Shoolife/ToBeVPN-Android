package com.tobevpn.app.newyear

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val YearGold = Color(0xFFF2C14E)
private val YEAR = Regex("\\d{4}")

/**
 * The copyright line in About («© 2026 ToBeVPN»). During the New Year decor
 * its year turns over at a tap, as on a flip calendar: the digits that
 * change flip one after another to the next year (in gold), stay a moment
 * and flip back. The first time: the «Time traveller» achievement.
 */
@Composable
fun YearFlipCopyright(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    onAchievement: () -> Unit,
) {
    val active = NewYear.state.collectAsStateWithLifecycle().value.let { it.active && it.yearFlip }
    val match = YEAR.find(text)
    if (!active || match == null) {
        Text(text = text, style = style, color = color, maxLines = 1, softWrap = false, modifier = modifier)
        return
    }
    val prefix = text.substring(0, match.range.first)
    val suffix = text.substring(match.range.last + 1)
    val from = match.value
    val to = (from.toInt() + 1).toString().padStart(4, '0')
    // One animation per digit; the ones that do not change never move.
    val flips = remember(from) { List(4) { Animatable(0f) } }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = !busy,
            ) {
                busy = true
                scope.launch {
                    val changed = (0 until 4).filter { from[it] != to[it] }
                    // Right to left, as a counter turns over.
                    for (i in changed.reversed()) {
                        launch { flips[i].animateTo(1f, tween(520, easing = FastOutSlowInEasing)) }
                        delay(140)
                    }
                    delay(520)
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    if (NewYear.unlockYearAchievement()) onAchievement()
                    delay(2_200)
                    for (i in changed) {
                        launch { flips[i].animateTo(0f, tween(420, easing = FastOutSlowInEasing)) }
                        delay(100)
                    }
                    delay(460)
                    busy = false
                }
            },
        ) {
            Text(prefix, style = style, color = color, maxLines = 1, softWrap = false)
            for (i in 0 until 4) {
                FlipDigit(from[i], to[i], flips[i].value, style, color)
            }
            Text(suffix, style = style, color = color, maxLines = 1, softWrap = false)
        }
    }
}

/** A digit on a flip card: [progress] 0 shows [from], 1 shows [to] (gold), turning over the top. */
@Composable
private fun FlipDigit(from: Char, to: Char, progress: Float, style: TextStyle, color: Color) {
    val angle = progress * 180f
    val turned = angle >= 90f
    Box(contentAlignment = Alignment.Center) {
        // The wider of the two keeps the line from shifting while it turns.
        Text(if (from == '1') to.toString() else from.toString(), style = style, color = Color.Transparent)
        Text(
            text = (if (turned) to else from).toString(),
            style = style,
            color = if (turned) YearGold else color,
            fontWeight = if (turned) FontWeight.Bold else null,
            modifier = Modifier.graphicsLayer {
                rotationX = if (turned) angle - 180f else angle
                cameraDistance = 6f * density
            },
        )
    }
}

/** The achievement's badge: a flip card with the next year's last two digits. */
@Composable
internal fun YearFlipBadge(modifier: Modifier = Modifier) {
    val year = java.util.Calendar.getInstance()
        .apply { timeInMillis = NewYear.nowMillis() }
        .let { cal ->
            // December: the coming year; January: the one just come.
            val y = cal.get(java.util.Calendar.YEAR)
            if (cal.get(java.util.Calendar.MONTH) == java.util.Calendar.DECEMBER) y + 1 else y
        }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF1C3554), Color(0xFF0B1A2E)))),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = (year % 100).toString().padStart(2, '0'),
            color = YearGold,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
        )
        // The flip card's fold across the middle.
        Box(
            Modifier
                .fillMaxWidth()
                .height(1.5.dp)
                .background(Color(0xFF06101E)),
        )
    }
}
