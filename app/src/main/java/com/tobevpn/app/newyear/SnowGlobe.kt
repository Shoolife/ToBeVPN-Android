package com.tobevpn.app.newyear

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import kotlin.random.Random

/*
 * New Year on the startup splash, as on the desktop (SplashScreen.tsx,
 * SnowGlobe / runGlobeSnow / runSplashSnow): the shield in a snow globe —
 * glass with reflections, a red base with gold bands, snow lying inside and
 * swirling round, shaken up as the splash appears and slowly settling — and
 * light snow falling over the whole screen behind it.
 */

/** The globe's own units: 300 × 360; the glass a circle r 126 round (150, 140). */
const val GLOBE_W = 300f
const val GLOBE_H = 360f

private class GlobeFlake(var x: Double, var y: Double, val r: Double, val fall: Double, var phase: Double, val a: Double)

/** The snow in the glass and the glass and base over it (on top of the shield). */
@Composable
fun SnowGlobeOverlay(modifier: Modifier = Modifier, light: Boolean = false) {
    val cx = 150.0
    val cy = 140.0
    val radius = 118.0
    val floor = 226.0
    val flakes = remember {
        List(90) {
            val a = Random.nextDouble() * PI * 2
            val d = mSqrt(Random.nextDouble()) * radius * 0.9
            GlobeFlake(cx + mCos(a) * d, cy + mSin(a) * d, 0.8 + Random.nextDouble() * 1.9, 6 + Random.nextDouble() * 10, Random.nextDouble() * PI * 2, 0.55 + Random.nextDouble() * 0.45)
        }
    }
    var frame by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        var start = -1L
        var last = -1L
        while (true) {
            withFrameNanos { now ->
                if (start < 0) {
                    start = now
                    last = now
                }
                val dt = minOf(0.05, (now - last) / 1e9)
                last = now
                val t = (now - start) / 1e9
                val swirl = 90 * mExp(-t * 0.7)
                for (f in flakes) {
                    val dx = f.x - cx
                    val dy = f.y - cy
                    val d = mHypot(dx, dy).takeIf { it > 0 } ?: 1.0
                    f.phase += dt * 1.3
                    f.x += ((-dy / d) * swirl + mSin(f.phase) * 4) * dt
                    f.y += ((dx / d) * swirl + f.fall * (1 - minOf(1.0, swirl / 60)) - swirl * 0.15) * dt
                    val inside = (f.x - cx) * (f.x - cx) + (f.y - cy) * (f.y - cy) < radius * radius && f.y < floor
                    if (!inside) {
                        val a = -PI / 2 + (Random.nextDouble() - 0.5) * 2.2
                        val dd = Random.nextDouble() * radius * 0.85
                        f.x = cx + mCos(a) * dd
                        f.y = cy + mSin(a) * dd
                    }
                }
                frame = now
            }
        }
    }
    Canvas(modifier.fillMaxSize().graphicsLayer()) {
        frame
        drawIntoCanvas { canvas ->
            val native = canvas.nativeCanvas
            native.save()
            native.scale(size.width / GLOBE_W, size.height / GLOBE_H)
            val c = Ctx(native)
            // The base's opening first: the globe lies over it.
            drawBaseTop(c)
            // Snow swirling in the glass.
            c.save()
            c.beginPath()
            c.arc(cx, cy, radius + 4, 0, PI * 2)
            c.clip()
            for (f in flakes) {
                c.globalAlpha = f.a
                if (light) {
                    // A blue rim, so a white flake shows on the light glass.
                    c.fillStyle = "rgba(120, 165, 215, 0.55)"
                    c.beginPath()
                    c.arc(f.x, f.y, f.r + 0.7, 0, PI * 2)
                    c.fill()
                }
                c.fillStyle = "#ffffff"
                c.beginPath()
                c.arc(f.x, f.y, f.r, 0, PI * 2)
                c.fill()
            }
            c.globalAlpha = 1
            c.restore()
            drawGlass(c, light)
            // The base's front wall last: the sphere's bottom goes down behind it.
            drawBaseBody(c)
            native.restore()
        }
    }
}

/** An SVG arc on the glass's reflection circle (r 104 round 150, 140), clockwise. */
private fun reflection(c: Ctx, x0: Double, y0: Double, x1: Double, y1: Double, width: Double, color: String) {
    val a0 = mAtan2(y0 - 140, x0 - 150)
    val a1 = mAtan2(y1 - 140, x1 - 150)
    c.strokeStyle = color
    c.lineWidth = width
    c.lineCap = "round"
    c.beginPath()
    c.arc(150, 140, 104, a0, a1)
    c.stroke()
}

private fun drawGlass(c: Ctx, light: Boolean) {
    // Snow lying at the bottom inside.
    c.save()
    c.beginPath()
    c.arc(150, 140, 124, 0, PI * 2)
    c.clip()
    if (light) {
        // The light theme: a cool blue in the glass, so it reads as glass
        // (and the snow and the glints show) on a light background.
        val tintGlass = c.createRadialGradient(150, 130, 0, 150, 140, 124)
        tintGlass.addColorStop(0, "rgba(214, 232, 250, 0.30)")
        tintGlass.addColorStop(0.8, "rgba(176, 210, 244, 0.38)")
        tintGlass.addColorStop(1, "rgba(140, 186, 236, 0.55)")
        c.fillStyle = tintGlass
        c.beginPath()
        c.arc(150, 140, 124, 0, PI * 2)
        c.fill()
    }
    val mound = c.createLinearGradient(0, 210, 0, 280)
    mound.addColorStop(0, "#ffffff")
    mound.addColorStop(1, if (light) "#b9cde6" else "#c9d8ea")
    c.fillStyle = mound
    c.beginPath()
    c.moveTo(20, 236)
    c.quadraticCurveTo(70, 214, 120, 222)
    c.quadraticCurveTo(150, 228, 180, 220)
    c.quadraticCurveTo(236, 210, 280, 234)
    c.lineTo(280, 280)
    c.lineTo(20, 280)
    c.closePath()
    c.fill()
    if (light) {
        c.strokeStyle = "rgba(120, 165, 215, 0.6)"
        c.lineWidth = 1.5
        c.beginPath()
        c.moveTo(20, 236)
        c.quadraticCurveTo(70, 214, 120, 222)
        c.quadraticCurveTo(150, 228, 180, 220)
        c.quadraticCurveTo(236, 210, 280, 234)
        c.stroke()
    }
    c.restore()
    // The glass: tint, rim, reflections.
    val gx = 150 - 126 + 0.38 * 252
    val gy = 140 - 126 + 0.32 * 252
    val glass = c.createRadialGradient(gx, gy, 0, gx, gy, 0.75 * 252)
    glass.addColorStop(0, "rgba(255, 255, 255, 0.10)")
    glass.addColorStop(0.6, "rgba(191, 230, 255, 0.04)")
    glass.addColorStop(0.92, "rgba(159, 214, 255, 0.16)")
    glass.addColorStop(1, "rgba(216, 240, 255, 0.45)")
    c.fillStyle = glass
    c.beginPath()
    c.arc(150, 140, 126, 0, PI * 2)
    c.fill()
    c.strokeStyle = if (light) "rgba(110, 158, 212, 0.75)" else "rgba(220, 242, 255, 0.55)"
    c.lineWidth = 2
    c.beginPath()
    c.arc(150, 140, 126, 0, PI * 2)
    c.stroke()
    reflection(c, 58.0, 92.0, 120.0, 32.0, 9.0, "rgba(255, 255, 255, 0.65)")
    reflection(c, 50.0, 122.0, 54.0, 106.0, 7.0, "rgba(255, 255, 255, 0.5)")
    reflection(c, 236.0, 200.0, 206.0, 232.0, 5.0, "rgba(255, 255, 255, 0.22)")
    c.fillStyle = "rgba(255, 255, 255, 0.85)"
    c.beginPath()
    c.ellipse(96, 62, 9, 5, -40 * PI / 180, 0, PI * 2)
    c.fill()
}

/**
 * The base's opening (its dark rim and cream top face), drawn first: the
 * globe lies over it. The opening is as wide as the sphere where it goes in.
 */
private fun drawBaseTop(c: Ctx) {
    c.fillStyle = "#7d0d1a"
    c.beginPath()
    c.ellipse(150, 242, 74.0, 8, 0, 0, PI * 2)
    c.fill()
    c.globalAlpha = 0.9
    c.fillStyle = "#f6f1e8"
    c.beginPath()
    c.ellipse(150, 241, 70.0, 6, 0, 0, PI * 2)
    c.fill()
    c.globalAlpha = 1
}

/**
 * The base's front wall, drawn after the glass: its top edge follows the front
 * of the opening, so the bottom of the sphere goes down into the base, behind it.
 */
private fun drawBaseBody(c: Ctx) {
    c.fillStyle = "rgba(0, 0, 0, 0.4)"
    c.beginPath()
    c.ellipse(150, 332, 112, 10, 0, 0, PI * 2)
    c.fill()
    val base = c.createLinearGradient(0, 242, 0, 338)
    base.addColorStop(0, "#e2434f")
    base.addColorStop(0.55, "#b3162a")
    base.addColorStop(1, "#6e0b17")
    c.fillStyle = base
    c.beginPath()
    // the front half of the opening, left to right through its lowest point
    c.ellipse(150, 242, 74.0, 8, 0, PI, 0, true)
    c.lineTo(262, 328)
    c.quadraticCurveTo(150, 340, 38, 328)
    c.closePath()
    c.fill()
    // the dark lip of the opening's front and its lit edge
    c.strokeStyle = "#7d0d1a"
    c.lineWidth = 2.5
    c.beginPath()
    c.ellipse(150, 242, 73.0, 7.6, 0, PI, 0, true)
    c.stroke()
    c.strokeStyle = "rgba(255, 255, 255, 0.25)"
    c.lineWidth = 1.5
    c.beginPath()
    c.ellipse(150, 244, 72.0, 8, 0, 0.9 * PI, 0.1 * PI, true)
    c.stroke()
    fun gold(x0: Double, x1: Double) = c.createLinearGradient(x0, 0, x1, 0).apply {
        addColorStop(0, "#a8781c")
        addColorStop(0.35, "#ffe08a")
        addColorStop(0.6, "#f2c14e")
        addColorStop(1, "#8a6114")
    }
    c.fillStyle = gold(56.6, 243.4)
    c.beginPath()
    c.moveTo(61.9, 274)
    c.quadraticCurveTo(150, 286, 238.1, 274)
    c.lineTo(243.4, 286)
    c.quadraticCurveTo(150, 298, 56.6, 286)
    c.closePath()
    c.fill()
    c.globalAlpha = 0.9
    c.fillStyle = gold(38.0, 262.0)
    c.beginPath()
    c.moveTo(44.2, 314)
    c.quadraticCurveTo(150, 326, 255.8, 314)
    c.lineTo(262, 328)
    c.quadraticCurveTo(150, 340, 38, 328)
    c.closePath()
    c.fill()
    c.globalAlpha = 1
}

private class ScreenFlake(var x: Double, var y: Double, val r: Double, val v: Double, var sway: Double, val a: Double)

/** Light snow over the whole splash, behind the globe. */
@Composable
fun SplashSnow(modifier: Modifier = Modifier, light: Boolean = false) {
    val flakes = remember {
        List(70) {
            val near = Random.nextDouble() < 0.25
            ScreenFlake(
                Random.nextDouble(), Random.nextDouble(),
                if (near) 1.8 + Random.nextDouble() * 1.6 else 0.7 + Random.nextDouble() * 1.1,
                if (near) 26 + Random.nextDouble() * 18 else 12 + Random.nextDouble() * 12,
                Random.nextDouble() * PI * 2,
                if (near) 0.75 else 0.35 + Random.nextDouble() * 0.3,
            )
        }
    }
    var frame by remember { mutableLongStateOf(0L) }
    var started by remember { mutableLongStateOf(0L) }
    Canvas(modifier.fillMaxSize().graphicsLayer()) {
        frame
        val k = density
        val w = size.width / k
        val h = size.height / k
        drawIntoCanvas { canvas ->
            val native = canvas.nativeCanvas
            native.save()
            native.scale(k, k)
            val c = Ctx(native)
            // Light theme: soft blue flakes (white ones vanish on it).
            c.fillStyle = if (light) "#8fb4dc" else "#ffffff"
            for (f in flakes) {
                // x, y start as fractions of the screen, then dp.
                if (started == 0L) {
                    f.x *= w
                    f.y *= h
                }
                c.globalAlpha = f.a
                c.beginPath()
                c.arc(f.x, f.y, f.r, 0, PI * 2)
                c.fill()
            }
            c.globalAlpha = 1
            native.restore()
        }
        if (started == 0L) started = 1L
        screenSize = w to h
    }
    LaunchedEffect(Unit) {
        var last = -1L
        while (true) {
            withFrameNanos { now ->
                if (last < 0) last = now
                val dt = minOf(0.05, (now - last) / 1e9)
                last = now
                if (started != 0L) {
                    val (w, h) = screenSize
                    for (f in flakes) {
                        f.sway += dt * 0.9
                        f.y += f.v * dt
                        f.x += mSin(f.sway) * 8 * dt
                        if (f.y > h + 4) {
                            f.y = -4.0
                            f.x = Random.nextDouble() * w
                        }
                    }
                }
                frame = now
            }
        }
    }
}

private var screenSize = 400f to 800f
