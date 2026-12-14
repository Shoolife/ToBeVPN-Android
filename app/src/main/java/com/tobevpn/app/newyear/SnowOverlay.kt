package com.tobevpn.app.newyear

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.tappableElement
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.ui.draw.clipToBounds

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import kotlinx.coroutines.launch
import androidx.compose.runtime.mutableStateOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect as ComposeRect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import com.tobevpn.app.R
import kotlin.random.Random

/*
 * Snow over the Home screen, as on the desktop app (Snowfall.tsx): flakes
 * in three depths, drifts on the cards and the power button and along the
 * bottom, avalanches, and the snow loader that clears the bottom. The
 * physics is the desktop's Rust code (SnowNative); this draws what it
 * returns. Units are dp throughout, so the physics behaves as on the PC.
 */

/** Where the cards and the power button are, for the snow to lie on. */
class SnowSurfaces {
    /**
     * The drifts on the cards and the button are drawn by SnowPilesLayer,
     * inside Home's scrolling content, so Android's stretch (pulling past
     * the end) stretches them with the cards. Set by the overlay.
     */
    internal var drawInnerPiles: ((Ctx) -> Unit)? = null
    internal var innerAttached = false
    internal val frame = androidx.compose.runtime.mutableLongStateOf(0L)
    internal var overlayOriginX = 0f
    internal var overlayOriginY = 0f
    internal var density = 1f

    internal val ledges = sortedMapOf<Int, Pair<ComposeRect, Float>>() // order -> bounds (root px), corner radius (px)
    internal var dome: ComposeRect? = null
    /** The button's own scale now (it shrinks when pressed and connecting). */
    internal var domeScale: () -> Float = { 1f }
    internal var buttonBounds: ComposeRect? = null
}

val LocalSnowSurfaces = staticCompositionLocalOf<SnowSurfaces?> { null }

/** A card (its top) that collects snow; `order` keeps its snow its own. */
fun Modifier.snowLedge(order: Int, cornerRadiusPx: Float = 0f, insetXPx: Float = 0f): Modifier = composed {
    val surfaces = LocalSnowSurfaces.current ?: return@composed this
    DisposableEffect(order) { onDispose { surfaces.ledges.remove(order) } }
    onGloballyPositioned {
        val b = it.boundsInRoot()
        // The card itself, inside the wrapper's side padding.
        surfaces.ledges[order] = ComposeRect(b.left + insetXPx, b.top, b.right - insetXPx, b.bottom) to cornerRadiusPx
    }
}

/** The round power button: its dome collects snow and wears the outfit. */
fun Modifier.snowDome(scale: () -> Float = { 1f }): Modifier = composed {
    val surfaces = LocalSnowSurfaces.current ?: return@composed this
    surfaces.domeScale = scale
    DisposableEffect(Unit) { onDispose { surfaces.dome = null } }
    onGloballyPositioned { surfaces.dome = it.boundsInRoot() }
}

/** How far Home has been pulled past its end (px) since the last frame: its snow crumbles. */
object SnowPull {
    @Volatile internal var pending = 0f
}

/**
 * The platform's overscroll (Android's stretch), as is, telling the snow
 * how hard it is being pulled.
 */
class SnowAwareOverscroll(private val inner: androidx.compose.foundation.OverscrollEffect) :
    androidx.compose.foundation.OverscrollEffect {
    override fun applyToScroll(
        delta: Offset,
        source: androidx.compose.ui.input.nestedscroll.NestedScrollSource,
        performScroll: (Offset) -> Offset,
    ): Offset = inner.applyToScroll(delta, source) { wanted ->
        val done = performScroll(wanted)
        // Only pulled down past the top (the finger moving down): the cards
        // drop and their snow crumbles; pulling up past the bottom does not.
        val left = wanted.y - done.y
        if (source == androidx.compose.ui.input.nestedscroll.NestedScrollSource.UserInput && left > 0f) {
            SnowPull.pending += left
        }
        done
    }

    override suspend fun applyToFling(velocity: androidx.compose.ui.unit.Velocity, performFling: suspend (androidx.compose.ui.unit.Velocity) -> androidx.compose.ui.unit.Velocity) =
        inner.applyToFling(velocity, performFling)

    override val isInProgress: Boolean get() = inner.isInProgress
    override val node: androidx.compose.ui.node.DelegatableNode get() = inner.node
}

@Composable
fun rememberSnowAwareOverscroll(): androidx.compose.foundation.OverscrollEffect? {
    val inner = androidx.compose.foundation.rememberOverscrollEffect() ?: return null
    return remember(inner) { SnowAwareOverscroll(inner) }
}

/**
 * The drifts on Home's cards and button, drawn inside its scrolling content
 * (over it, on its own layer): stretched with the cards when the page is
 * pulled past its end.
 */
@Composable
fun SnowPilesLayer(modifier: Modifier = Modifier) {
    val surfaces = LocalSnowSurfaces.current ?: return
    DisposableEffect(surfaces) {
        surfaces.innerAttached = true
        onDispose { surfaces.innerAttached = false }
    }
    var origin by remember { androidx.compose.runtime.mutableStateOf(Offset.Zero) }
    Canvas(
        modifier = modifier
            .graphicsLayer()
            .onGloballyPositioned { origin = it.positionInRoot() },
    ) {
        surfaces.frame.longValue
        val draw = surfaces.drawInnerPiles ?: return@Canvas
        drawIntoCanvas { canvas ->
            val native = canvas.nativeCanvas
            native.save()
            native.translate(surfaces.overlayOriginX - origin.x, surfaces.overlayOriginY - origin.y)
            native.scale(surfaces.density, surfaces.density)
            draw(Ctx(native))
            native.restore()
        }
    }
}

/** The power button was pressed: its snow cap is shaken off (next frame). */
object SnowJolt {
    @Volatile internal var pending = false

    fun button() {
        pending = true
    }
}

/** The finger on the screen (root px), for the snow to react to. */
internal object SnowPointer {
    var x = 0f
    var y = 0f
    var vx = 0f
    var vy = 0f
    var active = false
    var at = 0L
}

/** Follows the finger without taking the touch from anything. */
fun Modifier.snowPointer(): Modifier = pointerInput(Unit) {
    awaitPointerEventScope {
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            val change = event.changes.firstOrNull() ?: continue
            val now = System.nanoTime()
            val p = change.position
            if (change.pressed) {
                val dt = ((now - SnowPointer.at) / 1e9f).coerceAtLeast(0.008f)
                if (SnowPointer.active) {
                    SnowPointer.vx = SnowPointer.vx * 0.6f + (p.x - SnowPointer.x) / dt * 0.4f
                    SnowPointer.vy = SnowPointer.vy * 0.6f + (p.y - SnowPointer.y) / dt * 0.4f
                } else {
                    SnowPointer.vx = 0f
                    SnowPointer.vy = 0f
                }
                SnowPointer.x = p.x
                SnowPointer.y = p.y
                SnowPointer.at = now
                SnowPointer.active = true
            } else {
                SnowPointer.active = false
            }
        }
    }
}

internal enum class PileSet { ALL, FLOOR, RAISED }

/** The running simulation, shared across visits to Home. */
private object SnowHost {
    var started = false
    var leftAt = 0L
    var freshSeen = -1
}

private const val AREA_PER_FLAKE = 2400f
private const val MIN_FLAKES = 50
private const val MAX_FLAKES = 280
private const val CATCH_UP_LIMIT = 90f
private const val APPEAR_MS = 1500

@Composable
fun NewYearSnowOverlay(surfaces: SnowSurfaces, dark: Boolean, state: NewYear.State, modifier: Modifier = Modifier) {
    if (!SnowNative.available) return
    val density = LocalDensity.current.density
    val context = LocalContext.current
    var frame by remember { mutableLongStateOf(0L) }
    val holder = remember { OverlayHolder() }
    // Light theme: white flakes with a soft blue rim (plain white vanishes
    // on light grey, and grey-blue flakes looked like dust).
    val sprite = remember(dark) { if (dark) makeSprite(intArrayOf(255, 255, 255)) else makeLightSprite() }
    holder.dark = dark
    val fresh by NewYear.freshSnow.collectAsState()
    // Nothing heavy while the startup splash plays: the snow starts after it.
    val splashDone by com.tobevpn.app.presentation.StartupSplashState.done.collectAsState()

    DisposableEffect(Unit) {
        onDispose { SnowHost.leftAt = System.currentTimeMillis() }
    }
    // The phone's tilt: snow falls towards the real ground and slides off
    // tilted cards. The gravity sensor (accelerometer fused with the
    // gyroscope), else the accelerometer, smoothed.
    DisposableEffect(state.snow) {
        if (!state.snow) return@DisposableEffect onDispose { }
        val listener = SnowTilt(context)
        listener.start()
        onDispose { listener.stop() }
    }
    // The snow fades in when it starts (after the splash, or the decor just
    // turned on), never pops up; back on Home it is simply there.
    val appear = remember { Animatable(1f) }
    val splashExiting by com.tobevpn.app.presentation.StartupSplashState.exiting.collectAsState()

    LaunchedEffect(state.snow, fresh, splashDone) {
        holder.ready = false
        if (!state.snow) {
            appear.snapTo(1f)
            return@LaunchedEffect
        }
        if (!splashDone) return@LaunchedEffect
        if (!SnowHost.started || SnowHost.freshSeen != fresh) appear.snapTo(0f)
        // Wait for the overlay's size.
        while (holder.widthDp <= 0f || holder.heightDp <= 0f) withFrameNanos { }
        val w0 = holder.widthDp
        val h0 = holder.heightDp
        // Starting (or coming back) is cheap and done here; catching up on
        // the snow that fell meanwhile is up to thousands of physics steps:
        // on a worker thread. The frame loop below touches the physics only
        // once that is done.
        var catchUpSeconds = 0f
        val starting = !SnowHost.started || SnowHost.freshSeen != fresh
        if (starting) {
            // A new start (the app launched, or the decor turned on): bare
            // ground. Snow is not kept from one launch to the next.
            SnowNative.init(w0, h0, Random.nextInt())
            SnowHost.started = true
            SnowHost.freshSeen = fresh
            holder.resize(w0, h0)
            holder.feed(surfaces, density)
        } else {
            // Back on Home: carry the snow, then let fall what fell meanwhile.
            holder.resize(w0, h0)
            SnowNative.calm(1.2f)
            holder.feed(surfaces, density)
            if (SnowHost.leftAt > 0) catchUpSeconds = (System.currentTimeMillis() - SnowHost.leftAt) / 1000f
        }
        withContext(Dispatchers.Default) {
            val steps = (minOf(CATCH_UP_LIMIT, catchUpSeconds) * 30).toInt()
            for (i in 0 until steps) {
                if (i % 64 == 0) ensureActive()
                SnowNative.step(1f / 30f)
            }
        }
        holder.ready = true
        surfaces.drawInnerPiles = { c -> if (holder.ready) holder.drawPiles(c, sprite, PileSet.RAISED) }
        if (starting) {
            launch { appear.animateTo(1f, tween(APPEAR_MS, easing = LinearOutSlowInEasing)) }
        }
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                val w = holder.widthDp
                val h = holder.heightDp
                if (w <= 0f || h <= 0f) return@withFrameNanos
                holder.resize(w, h)
                val dt = if (last == 0L) 1f / 60f else ((now - last) / 1e9f).coerceIn(0f, 0.05f)
                last = now
                // The finger, in dp from the overlay's corner.
                val since = (System.nanoTime() - SnowPointer.at) / 1e6f
                if (since > 120) {
                    SnowPointer.vx = 0f
                    SnowPointer.vy = 0f
                }
                SnowNative.pointer(
                    (SnowPointer.x - holder.originX) / density,
                    (SnowPointer.y - holder.originY) / density,
                    SnowPointer.vx / density,
                    SnowPointer.vy / density,
                    if (SnowPointer.active) 1 else 0,
                )
                holder.domeTakesSnow = !state.outfit || state.wear == NewYear.Wear.SCARF
                holder.feed(surfaces, density)
                SnowNative.tilt(SnowTilt.across, SnowTilt.down, SnowTilt.face)
                if (SnowJolt.pending) {
                    SnowJolt.pending = false
                    SnowNative.shake(0, 0.9f)
                }
                // Pulled past its end (Android's stretch): the cards' and the
                // button's snow crumbles, the more the harder it is pulled.
                val pulled = SnowPull.pending / density
                SnowPull.pending = 0f
                if (pulled > 0.2f) {
                    val share = minOf(0.25f, pulled / 250f)
                    for (slot in 0 until holder.surfaceCount) if (slot != 1) SnowNative.crumble(slot, share)
                }
                if (state.snow) SnowNative.step(dt)
                holder.read()
                holder.checkSweep(now)
                holder.frameDt = dt
                surfaces.overlayOriginX = holder.originX
                surfaces.overlayOriginY = holder.originY
                surfaces.density = density
                surfaces.frame.longValue = now
                frame = now
            }
        }
    }

    // The snow: its own layer (redrawing it each frame must not redraw the
    // whole screen under it), fading in when it starts.
    Canvas(
        modifier = modifier
            // Three-button navigation: the ground is just above the buttons
            // (the snow lies, the convoy drives there), not behind them.
            // With gestures (nothing to tap there) it is the screen's bottom.
            .windowInsetsPadding(WindowInsets.tappableElement.only(WindowInsetsSides.Bottom))
            .fillMaxSize()
            .clipToBounds()
            .graphicsLayer { alpha = appear.value }
            .onGloballyPositioned {
                val o: Offset = it.positionInRoot()
                holder.originX = o.x
                holder.originY = o.y
                holder.widthDp = it.size.width / density
                holder.heightDp = it.size.height / density
            },
    ) {
        frame // redraw each frame
        drawIntoCanvas { canvas ->
            val native = canvas.nativeCanvas
            native.save()
            native.scale(density, density)
            val c = Ctx(native)
            if (state.snow && holder.ready) {
                // The cards' and the button's drifts: in Home's content when
                // it hosts them (they stretch with it); the bottom one here.
                holder.drawPiles(c, sprite, if (surfaces.innerAttached) PileSet.FLOOR else PileSet.ALL)
                holder.drawFlakes(native, sprite)
                holder.drawConvoy(c)
            } else if (state.snow && !splashDone && !splashExiting) {
                // While the splash still covers the screen: everything the
                // snow draws, drawn once under it, so the GPU has its shaders
                // and textures ready (the first sight of the snow used to
                // stall a frame by a quarter of a second).
                holder.drawWarmUp(c, native, sprite)
            }
            native.restore()
        }
    }
}

/** A soft round flake (the only shape drawn), 64 px. */
private fun makeSprite(rgb: IntArray): Bitmap {
    val size = 64
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bitmap)
    val c = size / 2f
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    fun col(a: Float) = (((a * 255).toInt()) shl 24) or (rgb[0] shl 16) or (rgb[1] shl 8) or rgb[2]
    paint.shader = RadialGradient(
        c, c, c,
        intArrayOf(col(1f), col(0.85f), col(0.18f), col(0f)),
        floatArrayOf(0f, 0.35f, 0.7f, 1f),
        Shader.TileMode.CLAMP,
    )
    canvas.drawCircle(c, c, c, paint)
    return bitmap
}

/** A flake for the light theme: a white core, a cool blue rim, soft edge. */
private fun makeLightSprite(): Bitmap {
    val size = 64
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bitmap)
    val c = size / 2f
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    paint.shader = RadialGradient(
        c, c, c,
        intArrayOf(0xFFFFFFFF.toInt(), 0xF2FFFFFF.toInt(), 0xB08FB4DC.toInt(), 0x408FB4DC, 0x008FB4DC),
        floatArrayOf(0f, 0.32f, 0.5f, 0.72f, 1f),
        Shader.TileMode.CLAMP,
    )
    canvas.drawCircle(c, c, c, paint)
    return bitmap
}

/** What the overlay keeps between frames: sizes, buffers, smoke, outfit. */
/** How often the "Snow clearer" check reads the drifts. */
private const val SWEEP_CHECK_NS = 300_000_000L
/** At least this many blocks on screen (the button and the cards). */
private const val SWEEP_MIN_BLOCKS = 3
/** The snow on all the blocks together (mean depths, dp) that makes it worth sweeping:
 *  a few minutes of snowfall on Home. */
private const val SWEEP_LOADED_DP = 3f
/** Swept: at most this share of the most snow is left on them all together... */
private const val SWEEP_CLEAN_SHARE = 0.25f
/** ... and each block has lost at least half of its own (none skipped)... */
private const val SWEEP_BLOCK_LEFT_SHARE = 0.5f
/** ... unless it only ever held a dusting (dp). */
private const val SWEEP_BLOCK_FRESH_DP = 0.3f

private class OverlayHolder {
    /** The theme: the light one draws snow with blue shading instead of black. */
    var dark = true
    /** Where each card's top was last frame (dp): it moved, it was scrolled. */
    private val lastTops = HashMap<Int, Float>()
    /** The raised surfaces (the button's dome, the cards) on screen this frame. */
    private val shownRaised = mutableListOf<Int>()

    // "Snow clearer": the blocks on screen had a fair fall of snow, then
    // most of it was swept off all of them (finger, tilt, pull, the button).
    // Fresh flakes keep landing, so "clean" is relative to what lay there.
    private var sweepDone = NewYear.hasSweepAchievement()
    private var sweepPeak = 0f
    /** Each block's most snow since counting began (dp). */
    private val sweepBlockPeak = HashMap<Int, Float>()
    private var sweepBlocks = emptyList<Int>()
    private var sweepCheckedAt = 0L
    private var cells = FloatArray(256)

    private fun meanSnow(slot: Int): Float {
        val n = SnowNative.surfaceLen(slot)
        if (n <= 0) return 0f
        if (cells.size < n) cells = FloatArray(n + 64)
        val got = SnowNative.heights(slot, cells)
        if (got <= 0) return 0f
        var sum = 0f
        for (i in 0 until got) sum += cells[i]
        return sum / got
    }

    /** A few times a second: the snow on the blocks reached [SWEEP_LOADED_DP] in all,
     *  then fell to [SWEEP_CLEAN_SHARE] of its most, every block swept at least by half. */
    fun checkSweep(now: Long) {
        if (sweepDone || now - sweepCheckedAt < SWEEP_CHECK_NS) return
        sweepCheckedAt = now
        if (shownRaised.size < SWEEP_MIN_BLOCKS) return
        // Other blocks on screen (scrolled, another layout): counted afresh.
        if (shownRaised != sweepBlocks) {
            sweepBlocks = shownRaised.toList()
            sweepPeak = 0f
            sweepBlockPeak.clear()
        }
        var total = 0f
        // Every block swept at least by half (none skipped), not to bare.
        var everyTouched = true
        for (slot in shownRaised) {
            val mean = meanSnow(slot)
            total += mean
            val peak = maxOf(sweepBlockPeak[slot] ?: 0f, mean)
            sweepBlockPeak[slot] = peak
            if (mean > peak * SWEEP_BLOCK_LEFT_SHARE && mean > SWEEP_BLOCK_FRESH_DP) everyTouched = false
        }
        sweepPeak = maxOf(sweepPeak, total)
        if (sweepPeak >= SWEEP_LOADED_DP && total <= sweepPeak * SWEEP_CLEAN_SHARE && everyTouched) {
            sweepDone = true
            NewYear.unlockSweepAchievement()
        }
    }

    /** Whether the power button's top is bare (no hat on it) for snow to lie on. */
    @Volatile var domeTakesSnow = true
    /** The physics is set up and caught up: the frame loop and drawing may use it. */
    @Volatile var ready = false
    var originX = 0f
    var originY = 0f
    var widthDp = 0f
    var heightDp = 0f
    var frameDt = 0f
    private var simW = 0f
    private var simH = 0f
    private var densitySet = 0
    var surfaceCount = 0
    var particles = FloatArray(7 * 400)
    var particleCount = 0
    val piles = mutableMapOf<Int, FloatArray>()
    val pileCounts = mutableMapOf<Int, Int>()
    val truck = FloatArray(15)
    private val smoke = mutableListOf<FloatArray>() // x, y, vx, vy, age, life, dark
    private var smokeDue = 0.0
    private var shownBoxSnow = 0.0
    private var shownCabSnow = 0.0
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val dst = RectF()
    private val spriteSrc = Rect()
    private fun spriteRect(sprite: Bitmap): Rect = spriteSrc.apply { set(0, 0, sprite.width, sprite.height) }
    private val driftPath = android.graphics.Path()
    private val driftCrest = android.graphics.Path()
    private val driftMatrix = android.graphics.Matrix()
    private val driftShader = android.graphics.LinearGradient(
        0f, 0f, 0f, 1f,
        intArrayOf(0xFFFFFFFF.toInt(), 0xFFF1F6FC.toInt(), 0xFFC3D2E4.toInt()),
        floatArrayOf(0f, 0.55f, 1f),
        Shader.TileMode.CLAMP,
    )
    private val driftShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    // Light theme: cold white to pale blue, a soft blue shadow and a thin
    // blue edge under the white crest, so the drift reads as snow on a
    // light card rather than a grey line.
    private val driftShaderLight = android.graphics.LinearGradient(
        0f, 0f, 0f, 1f,
        intArrayOf(0xFFF6FAFE.toInt(), 0xFFE9F1FA.toInt(), 0xFFD3E3F4.toInt()),
        floatArrayOf(0f, 0.5f, 1f),
        Shader.TileMode.CLAMP,
    )
    private val driftFillPaintLight = Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = driftShaderLight }
    private val driftEdgePaintLight = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1f
        color = 0xB38FB4DC.toInt()
    }
    private val driftFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = driftShader }
    private val driftCrestPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 0.8f
        color = 0xE6FFFFFF.toInt()
    }
    private val time0 = System.nanoTime()

    fun resize(w: Float, h: Float) {
        if (w == simW && h == simH) return
        simW = w
        simH = h
        SnowNative.resize(w, h)
        val wanted = ((w * h) / AREA_PER_FLAKE).toInt().coerceIn(MIN_FLAKES, MAX_FLAKES)
        if (densitySet != wanted) {
            densitySet = wanted
            SnowNative.density(wanted)
        }
    }

    /** Slots: 0 the power button, 1 the screen's bottom, 2… the cards in order. */
    fun feed(surfaces: SnowSurfaces, density: Float) {
        val ox = originX
        val oy = originY
        // The power button's dome takes a snow cap, unless a hat sits there;
        // it shrinks with the button when pressed.
        val dome = surfaces.dome
        shownRaised.clear()
        if (domeTakesSnow && dome != null && dome.width > 0) {
            shownRaised += 0
            val k = surfaces.domeScale()
            SnowNative.surface(0, 1, (dome.center.x - ox) / density, (dome.center.y - oy) / density, dome.width / 2 / density * k, 9f * k, 0f)
        } else {
            SnowNative.surfaceHide(0)
        }
        SnowNative.surface(1, 2, 0f, simH, simW, 22f, 0f)
        var slot = 2
        var scrolled = false
        for ((_, entry) in surfaces.ledges) {
            val (r, radius) = entry
            val top = (r.top - oy) / density
            if (r.width <= 0 || top < 0 || top > simH) {
                SnowNative.surfaceHide(slot)
            } else {
                // Scrolled (the card moved, nothing pulled past the end): the
                // snow rides along, none shaken off.
                val was = lastTops[slot]
                if (was != null && kotlin.math.abs(top - was) > 0.1f) scrolled = true
                lastTops[slot] = top
                shownRaised += slot
                SnowNative.surface(slot, 0, (r.left - ox) / density, top, r.width / density, 12f, radius / density)
            }
            slot += 1
        }
        if (scrolled) SnowNative.calm(0.25f)
        surfaceCount = slot
        SnowNative.surfaceCount(slot)
    }

    fun read() {
        particleCount = SnowNative.particleCount()
        if (particles.size < particleCount * 7) particles = FloatArray(particleCount * 7 + 700)
        SnowNative.particles(particles)
        for (s in 0 until surfaceCount) {
            val n = SnowNative.pileCount(s)
            pileCounts[s] = n
            if (n <= 0) continue
            var buf = piles[s]
            if (buf == null || buf.size < n * 3) {
                buf = FloatArray(n * 3 + 60)
                piles[s] = buf
            }
            SnowNative.pile(s, buf)
        }
        SnowNative.truck(truck)
    }

    fun drawFlakes(canvas: android.graphics.Canvas, sprite: Bitmap) {
        val src = spriteRect(sprite)
        for (i in 0 until particleCount) {
            val o = i * 7
            val x = particles[o]
            val y = particles[o + 1]
            val size = particles[o + 2]
            val alpha = particles[o + 3]
            if (alpha <= 0.01f || y < -20 || y > simH + 20 || x < -20 || x > simW + 20) continue
            // The far layer is fainter: it passes "behind" the cards.
            val layerAlpha = if (particles[o + 6] == 0f) 0.55f else 1f
            paint.alpha = (alpha * layerAlpha * 255).toInt().coerceIn(0, 255)
            val d = size * 2.6f
            dst.set(x - d / 2, y - d / 2, x + d / 2, y + d / 2)
            canvas.drawBitmap(sprite, src, dst, paint)
        }
        paint.alpha = 255
    }

    /** A drift, flakes, the convoy and its smoke, mid-screen: see the caller. */
    fun drawWarmUp(c: Ctx, canvas: android.graphics.Canvas, sprite: Bitmap) {
        val w = if (widthDp > 0f) widthDp else 360f
        val h = if (heightDp > 0f) heightDp else 640f
        val cells = FloatArray(8 * 3)
        for (i in 0 until 8) {
            cells[i * 3] = w / 2 - 20 + i * 5f
            cells[i * 3 + 1] = h / 2 - 3f - (if (i in 2..5) 2f else 0f)
            cells[i * 3 + 2] = h / 2
        }
        drawDrift(c, cells, 0, 7, sprite)
        paint.alpha = 255
        dst.set(w / 2 - 3, h / 2 - 20, w / 2 + 3, h / 2 - 14)
        canvas.drawBitmap(sprite, spriteRect(sprite), dst, paint)
        val g = c.createRadialGradient(w / 2, h / 2, 0, w / 2, h / 2, 6)
        g.addColorStop(0, "rgba(150, 150, 154, 0.3)")
        g.addColorStop(1, "rgba(150, 150, 154, 0)")
        c.fillStyle = g
        c.beginPath()
        c.arc(w / 2, h / 2, 6, 0, PI * 2)
        c.fill()
        c.save()
        c.translate(w / 2, h / 2)
        drawConvoy(c, TruckState(0.0, 0.5, 0.3, 0.0, 0.0, 0.5, 0.5, 0.0, 0.5), 0.0)
        c.restore()
    }

    fun drawPiles(c: Ctx, sprite: Bitmap, set: PileSet = PileSet.ALL) {
        for (s in 0 until surfaceCount) {
            if (set == PileSet.FLOOR && s != 1) continue
            if (set == PileSet.RAISED && s == 1) continue
            val count = pileCounts[s] ?: 0
            if (count < 2) continue
            val cells = piles[s] ?: continue
            var start = -1
            for (i in 0..count) {
                val deep = i < count && cells[i * 3 + 2] - cells[i * 3 + 1] > 0.06f
                if (deep && start < 0) start = i
                if (!deep && start >= 0) {
                    if (i - start >= 3) drawDrift(c, cells, start, i - 1, sprite)
                    start = -1
                }
            }
        }
    }

    private fun drawDrift(c: Ctx, cells: FloatArray, from: Int, to: Int, sprite: Bitmap) {
        fun x(i: Int) = cells[i * 3].toDouble()
        // Light theme: the snow sits on the card's border, never over it
        // (its outline stays whole, round the corners too).
        // (Up to the border's outer edge: the frost rim is 1 dp, centred.)
        val lift = if (dark) 0.0 else 0.5
        fun base(i: Int) = cells[i * 3 + 2].toDouble() - lift
        fun top(i: Int) = minOf(cells[i * 3 + 1].toDouble(), base(i))
        var highest = Double.MAX_VALUE
        var lowest = -Double.MAX_VALUE
        for (i in from..to) {
            highest = minOf(highest, top(i))
            lowest = maxOf(lowest, base(i))
        }
        val path = driftPath
        path.reset()
        path.moveTo((x(from) - 1).toFloat(), base(from).toFloat())
        for (i in from until to) {
            path.quadTo(x(i).toFloat(), top(i).toFloat(), ((x(i) + x(i + 1)) / 2).toFloat(), ((top(i) + top(i + 1)) / 2).toFloat())
        }
        path.lineTo((x(to) + 1).toFloat(), base(to).toFloat())
        val under = if (dark) 0.6 else 0.0
        for (i in to downTo from) path.lineTo(x(i).toFloat(), (base(i) + under).toFloat())
        path.close()
        val canvas = c.canvas
        if (dark) {
            // Its shadow, a little below.
            canvas.save()
            canvas.translate(0f, 1.6f)
            driftShadowPaint.color = 0x38000000
            canvas.drawPath(path, driftShadowPaint)
            canvas.restore()
        }
        // White at its top to blue-grey at its base: one shader (0 → 1
        // down), placed on the drift by its matrix.
        driftMatrix.setScale(1f, (lowest + 1 - highest).toFloat())
        driftMatrix.postTranslate(0f, highest.toFloat())
        driftShader.setLocalMatrix(driftMatrix)
        driftShaderLight.setLocalMatrix(driftMatrix)
        canvas.drawPath(path, if (dark) driftFillPaint else driftFillPaintLight)
        val crest = driftCrest
        crest.reset()
        if (dark) {
            // The bright crest.
            crest.moveTo(x(from).toFloat(), top(from).toFloat())
            for (i in from until to) {
                crest.quadTo(x(i).toFloat(), top(i).toFloat(), ((x(i) + x(i + 1)) / 2).toFloat(), ((top(i) + top(i + 1)) / 2).toFloat())
            }
            canvas.drawPath(crest, driftCrestPaint)
        } else {
            // Its outline, only where it lies as a layer: where it thins
            // out (the ends, the corners' slopes) no second line runs along
            // the card's border. Then a white glint just inside.
            // Each stretch of outline comes down to the card at both ends,
            // so the drift's ends touch it instead of hanging over it.
            var open = false
            for (i in from until to) {
                val deep = base(i) - top(i) > 0.7 && base(i + 1) - top(i + 1) > 0.7
                if (deep) {
                    if (!open) {
                        crest.moveTo((x(i) - 2.5).toFloat(), base(i).toFloat())
                        crest.quadTo((x(i) - 0.5).toFloat(), base(i).toFloat(), x(i).toFloat(), top(i).toFloat())
                        open = true
                    }
                    crest.quadTo(x(i).toFloat(), top(i).toFloat(), ((x(i) + x(i + 1)) / 2).toFloat(), ((top(i) + top(i + 1)) / 2).toFloat())
                } else if (open) {
                    crest.quadTo((x(i) + 0.5).toFloat(), base(i).toFloat(), (x(i) + 2.5).toFloat(), base(i).toFloat())
                    open = false
                }
            }
            if (open) crest.quadTo((x(to) + 0.5).toFloat(), base(to).toFloat(), (x(to) + 2.5).toFloat(), base(to).toFloat())
            canvas.drawPath(crest, driftEdgePaintLight)
            canvas.save()
            canvas.translate(0f, 0.9f)
            canvas.drawPath(crest, driftCrestPaint)
            canvas.restore()
        }
        // Glints: here and there a crystal catches the light.
        val now = (System.nanoTime() - time0) / 1e9
        val src = spriteRect(sprite)
        for (i in (from + 2) until (to - 1)) {
            val hash = ((Math.round(x(i)) * 2654435761L) and 0xFFFFFFFFL) % 1000
            if (hash > 70 || base(i) - top(i) < 1.6) continue
            val shine = kotlin.math.sin(now * (1.2 + hash / 90.0) + hash)
            if (shine < 0.6) continue
            val strength = (shine - 0.6) / 0.4
            paint.alpha = (strength * 0.9 * 255).toInt().coerceIn(0, 255)
            val d = (2.4 + strength * 2.2).toFloat()
            val cx = x(i).toFloat()
            val cy = (top(i) + 1.2).toFloat()
            dst.set(cx - d / 2, cy - d / 2, cx + d / 2, cy + d / 2)
            c.canvas.drawBitmap(sprite, src, dst, paint)
        }
        paint.alpha = 255
    }

    fun drawConvoy(c: Ctx) {
        val dt = frameDt.toDouble()
        val now = (System.nanoTime() - time0) / 1e9
        val active = truck[0] != 0f
        if (active) {
            val tx = truck[1]
            val floorY = truck[2]
            val dir = truck[3]
            smokeDue += dt * (5 + truck[11] * 16)
            while (smokeDue >= 1) {
                smokeDue -= 1
                val fromTruck = Random.nextFloat() < 0.5f
                smoke += floatArrayOf(
                    tx + dir * (if (fromTruck) -95f - 3f else -9.75f),
                    floorY - (if (fromTruck) 54f else 37f) - truck[9],
                    -dir * (6 + Random.nextFloat() * 8),
                    -(14 + truck[11] * 22 + Random.nextFloat() * 6),
                    0f,
                    1.2f + Random.nextFloat() * 0.8f,
                    truck[11],
                )
            }
        }
        for (puff in smoke) {
            puff[4] += dt.toFloat()
            puff[0] += puff[2] * dt.toFloat()
            puff[1] += puff[3] * dt.toFloat()
            puff[3] *= (1 - 0.8f * dt.toFloat())
        }
        smoke.removeAll { it[4] >= it[5] }
        for (puff in smoke) {
            val t = puff[4] / puff[5]
            val radius = 2 + t * 9
            val shade = Math.round(150 - puff[6] * 60)
            val g = c.createRadialGradient(puff[0], puff[1], 0, puff[0], puff[1], radius)
            g.addColorStop(0, "rgba($shade, $shade, ${shade + 4}, ${(1 - t) * (0.18 + puff[6] * 0.22)})")
            g.addColorStop(1, "rgba($shade, $shade, ${shade + 4}, 0)")
            c.fillStyle = g
            c.beginPath()
            c.arc(puff[0], puff[1], radius, 0, PI * 2)
            c.fill()
        }
        if (!active) return
        val ease = 1 - kotlin.math.exp(-dt * 4)
        shownBoxSnow += (truck[6] - shownBoxSnow) * ease
        shownCabSnow += (truck[7] - shownCabSnow) * ease
        c.save()
        c.translate(truck[1], truck[2])
        c.scale(truck[3], 1)
        drawConvoy(
            c,
            TruckState(
                wheel = truck[5].toDouble(),
                boxSnow = shownBoxSnow,
                cabSnow = shownCabSnow,
                pitch = truck[8].toDouble(),
                lift = truck[9].toDouble(),
                throttle = truck[11].toDouble(),
                bodyFill = truck[12].toDouble(),
                belt = truck[13].toDouble(),
                hopper = truck[14].toDouble(),
            ),
            now,
        )
        c.restore()
    }
}


/** The outfits' pictures, decoded once, with their shadows made ready. */
internal object OutfitCache {
    @Volatile var loaded: Map<NewYear.Wear, Bitmap>? = null

    fun load(context: android.content.Context): Map<NewYear.Wear, Bitmap> {
        loaded?.let { return it }
        val res = context.resources
        val map = mapOf(
            NewYear.Wear.SCARF to BitmapFactory.decodeResource(res, R.drawable.ny_scarf),
            NewYear.Wear.HAT to BitmapFactory.decodeResource(res, R.drawable.ny_hat),
            NewYear.Wear.FURHAT to BitmapFactory.decodeResource(res, R.drawable.ny_furhat),
        )
        // Shadow blur per picture width, as newYearOutfit asks for it.
        for ((wear, bitmap) in map) {
            val g = outfitGeometry(wear)
            SpriteShadow.prepare(bitmap, g[6] * 2 / g[2])
        }
        loaded = map
        return map
    }
}

/** Where each outfit sits on the button, in its radii (as the desktop's GARMENTS). */
internal fun outfitGeometry(wear: NewYear.Wear): FloatArray = when (wear) {
    NewYear.Wear.SCARF -> floatArrayOf(-0.93f, 0.4836f, 1.8715f, 0.8748f, 0f, 0.024f, 0.024f, 0.45f)
    NewYear.Wear.HAT -> floatArrayOf(-0.1247f, -1.6145f, 1.8802f, 1.3627f, -0.008f, 0.024f, 0.024f, 0.4f)
    NewYear.Wear.FURHAT -> floatArrayOf(-0.6440f, -1.6690f, 2.3700f, 1.9206f, -0.008f, 0.0323f, 0.0282f, 0.45f)
}

/**
 * The outfit on the round power button, drawn as part of the button itself
 * (after its own drawing, not clipped by its circle): always exactly where
 * the button is and shrinking with it, from the very first frame. Placed in
 * the button's modifiers after its scale and before its clip.
 */
fun Modifier.newYearOutfit(): Modifier = composed {
    val state by NewYear.state.collectAsState()
    if (!state.active || !state.outfit) return@composed this
    val context = LocalContext.current
    // Decoded and their shadows made off the main thread.
    var outfits by remember { mutableStateOf(OutfitCache.loaded) }
    LaunchedEffect(Unit) {
        if (outfits == null) outfits = withContext(Dispatchers.Default) { OutfitCache.load(context) }
    }
    val paint = remember { Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG) }
    val dst = remember { RectF() }
    drawWithContent {
        drawContent()
        val bitmap = outfits?.get(state.wear) ?: return@drawWithContent
        val g = outfitGeometry(state.wear)
        val r = size.width / 2
        val cx = size.width / 2
        val cy = size.height / 2
        dst.set(cx + r * g[0], cy + r * g[1], cx + r * (g[0] + g[2]), cy + r * (g[1] + g[3]))
        drawIntoCanvas { canvas ->
            val native = canvas.nativeCanvas
            // The shadow falls only on the button it is worn on, not on the
            // background round it (on a light theme it showed as a grey
            // halo all round the outline).
            native.save()
            native.clipPath(android.graphics.Path().apply { addCircle(cx, cy, r, android.graphics.Path.Direction.CW) })
            SpriteShadow.draw(native, bitmap, dst, r * g[4], r * g[5], r * g[6] * 2, g[7])
            native.restore()
            native.drawBitmap(bitmap, null, dst, paint)
        }
    }
}

/** Reads which way "down" is on the screen (portrait), for the snow. */
private class SnowTilt(context: android.content.Context) : android.hardware.SensorEventListener {
    companion object {
        @Volatile var across = 0f
        @Volatile var down = 1f
        @Volatile var face = 0f
    }

    private val manager = context.getSystemService(android.content.Context.SENSOR_SERVICE) as android.hardware.SensorManager
    private val gravity = manager.getDefaultSensor(android.hardware.Sensor.TYPE_GRAVITY)
    private val sensor = gravity ?: manager.getDefaultSensor(android.hardware.Sensor.TYPE_ACCELEROMETER)
    private val smooth = if (gravity != null) 0.35f else 0.1f

    fun start() {
        sensor?.let { manager.registerListener(this, it, android.hardware.SensorManager.SENSOR_DELAY_GAME) }
    }

    fun stop() {
        manager.unregisterListener(this)
        across = 0f
        down = 1f
        face = 0f
    }

    override fun onSensorChanged(event: android.hardware.SensorEvent) {
        val x = event.values[0]
        val y = event.values[1]
        val z = event.values[2]
        val g = kotlin.math.sqrt(x * x + y * y + z * z).takeIf { it > 1f } ?: return
        // The sensor reports "up" in the device's axes (x right, y to its
        // top); down on the screen is the opposite, with screen y downwards.
        val a = -x / g
        val d = y / g
        across += (a - across) * smooth
        down += (d - down) * smooth
        // Out of the screen is the device's z: positive lying face up.
        face += (z / g - face) * smooth
    }

    override fun onAccuracyChanged(sensor: android.hardware.Sensor?, accuracy: Int) = Unit
}
