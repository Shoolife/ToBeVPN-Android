package com.tobevpn.app.newyear

import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface

/*
 * A small subset of the browser's CanvasRenderingContext2D over an Android
 * canvas, so the New Year drawings of the desktop app (the snow loader, the
 * workshop, the snow globe) port over line for line and look the same.
 * Numbers are taken as Number (ints and doubles alike), colours as CSS
 * strings ("#rgb", "#rrggbb", "#rrggbbaa", "rgb()", "rgba()").
 */

const val PI = Math.PI
fun mCos(x: Number) = kotlin.math.cos(x.toDouble())
fun mSin(x: Number) = kotlin.math.sin(x.toDouble())
fun mSqrt(x: Number) = kotlin.math.sqrt(x.toDouble())
fun mAbs(x: Number) = kotlin.math.abs(x.toDouble())
fun mExp(x: Number) = kotlin.math.exp(x.toDouble())
fun mPow(x: Number, y: Number) = Math.pow(x.toDouble(), y.toDouble())
fun mFloor(x: Number) = kotlin.math.floor(x.toDouble())
fun mRound(x: Number) = kotlin.math.round(x.toDouble())
fun mHypot(x: Number, y: Number) = kotlin.math.hypot(x.toDouble(), y.toDouble())
fun mAtan2(y: Number, x: Number) = kotlin.math.atan2(y.toDouble(), x.toDouble())
fun mMin(vararg v: Number) = v.minOf { it.toDouble() }
fun mMax(vararg v: Number) = v.maxOf { it.toDouble() }
fun mSign(x: Number) = kotlin.math.sign(x.toDouble())

/** A CSS colour as an Android ARGB int. */
fun cssColor(value: String): Int {
    val s = value.trim()
    if (s.startsWith("#")) {
        val h = s.substring(1)
        return when (h.length) {
            3 -> {
                val r = h[0].digitToInt(16) * 17
                val g = h[1].digitToInt(16) * 17
                val b = h[2].digitToInt(16) * 17
                argb(255, r, g, b)
            }
            6 -> (0xFF000000.toInt()) or h.toLong(16).toInt()
            8 -> {
                val rgb = h.substring(0, 6).toLong(16).toInt()
                val a = h.substring(6, 8).toInt(16)
                (a shl 24) or rgb
            }
            else -> 0
        }
    }
    if (s.startsWith("rgb")) {
        val parts = s.substringAfter("(").substringBefore(")").split(",").map { it.trim().toDouble() }
        val a = if (parts.size > 3) parts[3] else 1.0
        return argb((a.coerceIn(0.0, 1.0) * 255).toInt(), parts[0].toInt(), parts[1].toInt(), parts[2].toInt())
    }
    if (s == "transparent") return 0
    return 0xFF000000.toInt()
}

private fun argb(a: Int, r: Int, g: Int, b: Int) =
    (a.coerceIn(0, 255) shl 24) or (r.coerceIn(0, 255) shl 16) or (g.coerceIn(0, 255) shl 8) or b.coerceIn(0, 255)

/** A gradient being set up (like CanvasGradient): stops, then a shader. */
class Gradient internal constructor(
    private val radial: Boolean,
    private val c: DoubleArray,
) {
    private val stops = mutableListOf<Pair<Float, Int>>()
    fun addColorStop(at: Number, color: String) {
        stops += at.toFloat().coerceIn(0f, 1f) to cssColor(color)
    }

    /**
     * The same gradient (place and stops) gives the same shader: made once
     * and kept, not rebuilt every frame (most are drawn at fixed local
     * coordinates under a transform).
     */
    internal fun shader(): Shader {
        val key = buildString {
            append(if (radial) 'r' else 'l')
            for (v in c) append(',').append(v)
            for ((at, color) in stops) append(';').append(at).append(':').append(color)
        }
        return ShaderCache.get(key) { build() }
    }

    private fun build(): Shader {
        val sorted = stops.sortedBy { it.first }
        val list = if (sorted.size >= 2) sorted else if (sorted.size == 1) listOf(0f to sorted[0].second, 1f to sorted[0].second) else listOf(0f to 0, 1f to 0)
        return if (!radial) {
            LinearGradient(
                c[0].toFloat(), c[1].toFloat(), c[2].toFloat(), c[3].toFloat(),
                list.map { it.second }.toIntArray(), list.map { it.first }.toFloatArray(), Shader.TileMode.CLAMP,
            )
        } else {
            // Android's radial gradient has one circle: the outer one, with
            // the stops pushed out past the inner radius.
            val r0 = c[2].toFloat()
            val r1 = c[5].toFloat().coerceAtLeast(0.001f)
            val inner = (r0 / r1).coerceIn(0f, 1f)
            RadialGradient(
                c[3].toFloat(), c[4].toFloat(), r1,
                list.map { it.second }.toIntArray(),
                list.map { inner + it.first * (1f - inner) }.toFloatArray(),
                Shader.TileMode.CLAMP,
            )
        }
    }
}

class Ctx(val canvas: Canvas) {
    var fillStyle: Any = "#000000"
    var strokeStyle: Any = "#000000"
    var lineWidth: Number = 1.0
    var lineCap: String = "butt"
    var lineJoin: String = "miter"
    var globalAlpha: Number = 1.0
    var font: String = "10px sans-serif"
    var textAlign: String = "start"
    var lineDashOffset: Number = 0.0
    private var dash: FloatArray? = null

    private var path = Path()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val stack = ArrayDeque<Array<Any?>>()

    fun save() {
        canvas.save()
        stack.addLast(arrayOf(fillStyle, strokeStyle, lineWidth, lineCap, lineJoin, globalAlpha, font, textAlign, dash, lineDashOffset))
    }

    fun restore() {
        canvas.restore()
        val s = stack.removeLastOrNull() ?: return
        fillStyle = s[0]!!; strokeStyle = s[1]!!; lineWidth = s[2] as Number; lineCap = s[3] as String
        lineJoin = s[4] as String; globalAlpha = s[5] as Number; font = s[6] as String; textAlign = s[7] as String
        dash = s[8] as FloatArray?; lineDashOffset = s[9] as Number
    }

    fun translate(x: Number, y: Number) = canvas.translate(x.toFloat(), y.toFloat())
    fun rotate(a: Number) = canvas.rotate(Math.toDegrees(a.toDouble()).toFloat())
    fun scale(x: Number, y: Number) = canvas.scale(x.toFloat(), y.toFloat())

    fun createLinearGradient(x0: Number, y0: Number, x1: Number, y1: Number) =
        Gradient(false, doubleArrayOf(x0.toDouble(), y0.toDouble(), x1.toDouble(), y1.toDouble()))

    fun createRadialGradient(x0: Number, y0: Number, r0: Number, x1: Number, y1: Number, r1: Number) =
        Gradient(true, doubleArrayOf(x0.toDouble(), y0.toDouble(), r0.toDouble(), x1.toDouble(), y1.toDouble(), r1.toDouble()))

    fun setLineDash(segments: List<Number>) {
        dash = if (segments.isEmpty()) null else segments.map { it.toFloat() }.toFloatArray()
    }

    fun beginPath() { path = Path() }
    fun closePath() = path.close()
    fun moveTo(x: Number, y: Number) = path.moveTo(x.toFloat(), y.toFloat())
    fun lineTo(x: Number, y: Number) {
        if (path.isEmpty) path.moveTo(x.toFloat(), y.toFloat()) else path.lineTo(x.toFloat(), y.toFloat())
    }
    fun quadraticCurveTo(cx: Number, cy: Number, x: Number, y: Number) =
        path.quadTo(cx.toFloat(), cy.toFloat(), x.toFloat(), y.toFloat())
    fun bezierCurveTo(c1x: Number, c1y: Number, c2x: Number, c2y: Number, x: Number, y: Number) =
        path.cubicTo(c1x.toFloat(), c1y.toFloat(), c2x.toFloat(), c2y.toFloat(), x.toFloat(), y.toFloat())

    fun arc(x: Number, y: Number, r: Number, start: Number, end: Number, ccw: Boolean = false) =
        ellipse(x, y, r, r, 0, start, end, ccw)

    fun ellipse(x: Number, y: Number, rx: Number, ry: Number, rotation: Number, start: Number, end: Number, ccw: Boolean = false) {
        val s = start.toDouble()
        var sweep = end.toDouble() - s
        if (!ccw && sweep < 0) sweep += 2 * PI
        if (ccw && sweep > 0) sweep -= 2 * PI
        val full = kotlin.math.abs(sweep) >= 2 * PI - 1e-6
        val oval = RectF(
            (x.toDouble() - rx.toDouble()).toFloat(), (y.toDouble() - ry.toDouble()).toFloat(),
            (x.toDouble() + rx.toDouble()).toFloat(), (y.toDouble() + ry.toDouble()).toFloat(),
        )
        val part = Path()
        if (full) {
            part.addOval(oval, Path.Direction.CW)
        } else {
            part.arcTo(oval, Math.toDegrees(s).toFloat(), Math.toDegrees(sweep).toFloat(), true)
        }
        if (rotation.toDouble() != 0.0) {
            val m = Matrix()
            m.setRotate(Math.toDegrees(rotation.toDouble()).toFloat(), x.toFloat(), y.toFloat())
            part.transform(m)
        }
        if (full) {
            path.addPath(part)
        } else {
            // Joined to what was drawn before, like the canvas does.
            path.addPath(part)
        }
    }

    fun rect(x: Number, y: Number, w: Number, h: Number) =
        path.addRect(x.toFloat(), y.toFloat(), x.toFloat() + w.toFloat(), y.toFloat() + h.toFloat(), Path.Direction.CW)

    fun roundRect(x: Number, y: Number, w: Number, h: Number, r: Any) {
        val radii = when (r) {
            is Number -> List(4) { r.toFloat() }
            is List<*> -> when (r.size) {
                1 -> List(4) { (r[0] as Number).toFloat() }
                2 -> listOf(r[0], r[1], r[0], r[1]).map { (it as Number).toFloat() }
                4 -> r.map { (it as Number).toFloat() }
                else -> List(4) { 0f }
            }
            else -> List(4) { 0f }
        }
        val arr = floatArrayOf(radii[0], radii[0], radii[1], radii[1], radii[2], radii[2], radii[3], radii[3])
        path.addRoundRect(RectF(x.toFloat(), y.toFloat(), x.toFloat() + w.toFloat(), y.toFloat() + h.toFloat()), arr, Path.Direction.CW)
    }

    private fun prepare(style: Any, stroke: Boolean): Paint {
        paint.reset()
        paint.isAntiAlias = true
        paint.style = if (stroke) Paint.Style.STROKE else Paint.Style.FILL
        when (style) {
            is String -> paint.color = cssColor(style)
            is Gradient -> { paint.color = 0xFFFFFFFF.toInt(); paint.shader = style.shader() }
        }
        val a = globalAlpha.toFloat().coerceIn(0f, 1f)
        if (a < 1f) paint.alpha = (paint.alpha * a).toInt()
        if (stroke) {
            paint.strokeWidth = lineWidth.toFloat()
            paint.strokeCap = when (lineCap) { "round" -> Paint.Cap.ROUND; "square" -> Paint.Cap.SQUARE; else -> Paint.Cap.BUTT }
            paint.strokeJoin = when (lineJoin) { "round" -> Paint.Join.ROUND; "bevel" -> Paint.Join.BEVEL; else -> Paint.Join.MITER }
            dash?.let { paint.pathEffect = DashPathEffect(it, -lineDashOffset.toFloat()) }
        }
        return paint
    }

    fun fill() = canvas.drawPath(path, prepare(fillStyle, false))
    fun fill(p: Path) = canvas.drawPath(p, prepare(fillStyle, false))
    fun stroke() = canvas.drawPath(path, prepare(strokeStyle, true))
    fun clip() { canvas.clipPath(path) }

    fun fillRect(x: Number, y: Number, w: Number, h: Number) =
        canvas.drawRect(x.toFloat(), y.toFloat(), x.toFloat() + w.toFloat(), y.toFloat() + h.toFloat(), prepare(fillStyle, false))

    fun strokeRect(x: Number, y: Number, w: Number, h: Number) =
        canvas.drawRect(x.toFloat(), y.toFloat(), x.toFloat() + w.toFloat(), y.toFloat() + h.toFloat(), prepare(strokeStyle, true))

    fun fillText(text: String, x: Number, y: Number) {
        val p = prepare(fillStyle, false)
        val size = Regex("(\\d+(?:\\.\\d+)?)px").find(font)?.groupValues?.get(1)?.toFloat() ?: 10f
        p.textSize = size
        p.typeface = if (font.contains("700") || font.contains("bold")) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        p.textAlign = when (textAlign) { "center" -> Paint.Align.CENTER; "right", "end" -> Paint.Align.RIGHT; else -> Paint.Align.LEFT }
        canvas.drawText(text, x.toFloat(), y.toFloat(), p)
    }
}

/** Shaders by gradient, the most recently used kept (bounded). */
private object ShaderCache {
    private const val LIMIT = 384
    private val map = object : java.util.LinkedHashMap<String, Shader>(LIMIT, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Shader>?) = size > LIMIT
    }

    fun get(key: String, make: () -> Shader): Shader = synchronized(map) { map.getOrPut(key, make) }
}
