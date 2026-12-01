package com.tobevpn.app.newyear

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.tobevpn.app.R
import java.util.Calendar
import kotlinx.coroutines.delay

private const val THIEF_NOTE_SHOWN_MS = 9_000L

/**
 * Santa's workshop, opened from the New Year countdown: the animated scene,
 * how far along the presents for ToBeVPN users are (by the day of
 * December), a hint at a surprise, the note about the thief once he has
 * been scared off, and the live countdown.
 */
@Composable
fun SantaWorkshopDialog(onDismiss: () -> Unit) {
    var noteShownAt by remember { mutableLongStateOf(0L) }
    var noteOpen by remember { mutableStateOf(false) }
    var scaredCount by remember { mutableIntStateOf(0) }
    val scene = remember { WorkshopScene(onScared = { scaredCount += 1 }) }
    LaunchedEffect(scaredCount) {
        if (scaredCount == 0) return@LaunchedEffect
        noteOpen = true
        noteShownAt = System.currentTimeMillis()
        delay(THIEF_NOTE_SHOWN_MS)
        noteOpen = false
    }
    var frame by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        while (true) {
            withFrameNanos { now ->
                scene.step(now / 1e6)
                frame = now
            }
        }
    }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            now = System.currentTimeMillis()
        }
    }
    val target = NewYear.nextNewYear()
    val left = maxOf(0L, (target - now) / 1000)
    val days = (left / 86400).toInt()
    val clock = "%02d:%02d:%02d".format((left % 86400) / 3600, (left % 3600) / 60, left % 60)
    val start = Calendar.getInstance().apply {
        clear()
        timeInMillis = target
        add(Calendar.MONTH, -1)
    }.timeInMillis
    val ready = (((now - start).toDouble() / (target - start)) * 100).toInt().coerceIn(3, 99)

    // The app's dialog frame (as AppConfirmDialog): own scrim, fade and a
    // slight zoom in; the content laid out as on the desktop.
    val shown = remember { androidx.compose.animation.core.MutableTransitionState(false) }
    shown.targetState = true
    Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        com.tobevpn.app.presentation.theme.AppScaledContent {
            val dialogWindow = (androidx.compose.ui.platform.LocalView.current.parent as? androidx.compose.ui.window.DialogWindowProvider)?.window
            androidx.compose.runtime.SideEffect { dialogWindow?.setDimAmount(0f) }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                AnimatedVisibility(visibleState = shown, enter = fadeIn(tween(180)), exit = fadeOut(tween(180))) {
                    Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.32f)))
                }
                AnimatedVisibility(
                    visibleState = shown,
                    enter = fadeIn(tween(180)) + androidx.compose.animation.scaleIn(tween(180), initialScale = 0.9f),
                    exit = fadeOut(tween(180)) + androidx.compose.animation.scaleOut(tween(180), targetScale = 0.9f),
                ) {
                    Surface(
                        modifier = Modifier
                            .padding(horizontal = 24.dp)
                            .widthIn(min = 280.dp, max = 420.dp)
                            .fillMaxWidth()
                            .clickable(
                                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                                indication = null,
                                onClick = {},
                            ),
                        shape = RoundedCornerShape(28.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        tonalElevation = 6.dp,
                    ) {
                        // Frosted like the app's other cards and windows, so it
                        // stands out from Home behind it (under its content).
                        Box(Modifier.newYearFrost(RoundedCornerShape(28.dp), 2812, frostDark())) {
                        WorkshopContent(
                            scene = scene,
                            frame = { frame },
                            ready = ready,
                            noteOpen = noteOpen,
                            days = days,
                            clock = clock,
                            onClose = onDismiss,
                        )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WorkshopContent(
    scene: WorkshopScene,
    frame: () -> Long,
    ready: Int,
    noteOpen: Boolean,
    days: Int,
    clock: String,
    onClose: () -> Unit,
) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val dark = androidx.compose.foundation.isSystemInDarkTheme()
    Column(
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Canvas(
            modifier = Modifier
                .widthIn(max = 340.dp)
                .fillMaxWidth()
                .aspectRatio((WORKSHOP_W / WORKSHOP_H).toFloat())
                .clip(RoundedCornerShape(14.dp))
                .graphicsLayer()
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull() ?: continue
                            scene.pointerX = change.position.x / size.width * WORKSHOP_W
                            scene.pointerY = change.position.y / size.height * WORKSHOP_H
                            scene.pointerActive = change.pressed
                        }
                    }
                },
        ) {
            frame()
            drawIntoCanvas { canvas ->
                val native = canvas.nativeCanvas
                native.save()
                native.scale((size.width / WORKSHOP_W).toFloat(), (size.height / WORKSHOP_H).toFloat())
                scene.draw(Ctx(native))
                native.restore()
            }
        }
        Spacer(Modifier.height(14.dp))
        Text(
            stringResource(R.string.santa_workshop_title),
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(10.dp))
        // Thin, red to gold, as on the desktop.
        Box(
            modifier = Modifier
                .widthIn(max = 300.dp)
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(50))
                // The track: visible on the light dialog too.
                .background(
                    if (dark) MaterialTheme.colorScheme.surfaceVariant
                    else androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.08f),
                ),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(ready / 100f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(50))
                    .background(
                        androidx.compose.ui.graphics.Brush.horizontalGradient(
                            listOf(androidx.compose.ui.graphics.Color(0xFFD7263D), androidx.compose.ui.graphics.Color(0xFFFFB000)),
                        ),
                    ),
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.santa_workshop_ready, ready),
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.santa_workshop_text),
            fontSize = 14.sp,
            lineHeight = 19.6.sp,
            color = muted,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 320.dp),
        )
        AnimatedVisibility(
            visible = noteOpen,
            enter = expandVertically(tween(520)) + fadeIn(tween(380, delayMillis = 320)),
            exit = fadeOut(tween(280)) + shrinkVertically(tween(520, delayMillis = 220)),
        ) {
            Row(
                modifier = Modifier
                    .padding(top = 10.dp)
                    .widthIn(max = 340.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(androidx.compose.ui.graphics.Color(0x1A4CAF50))
                    .border(1.dp, androidx.compose.ui.graphics.Color(0x384CAF50), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("👀", fontSize = 13.sp)
                Text(
                    stringResource(R.string.santa_workshop_thief),
                    fontSize = 13.sp,
                    lineHeight = 18.2.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            val tabular = androidx.compose.ui.text.TextStyle(fontFeatureSettings = "tnum")
            Text(
                pluralStringResource(R.plurals.newyear_days, days, days),
                style = tabular,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                clock,
                style = tabular,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = muted,
            )
        }
        Spacer(Modifier.height(18.dp))
        // As the app's other dialogs: on the light theme a dark button.
        androidx.compose.material3.Button(
            onClick = onClose,
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp),
            shape = RoundedCornerShape(14.dp),
            colors = if (dark) {
                androidx.compose.material3.ButtonDefaults.buttonColors()
            } else {
                androidx.compose.material3.ButtonDefaults.buttonColors(
                    containerColor = androidx.compose.ui.graphics.Color(0xFF3F3F3F),
                    contentColor = androidx.compose.ui.graphics.Color.White,
                )
            },
        ) {
            Text(stringResource(R.string.santa_workshop_close), style = MaterialTheme.typography.labelLarge)
        }
    }
}
