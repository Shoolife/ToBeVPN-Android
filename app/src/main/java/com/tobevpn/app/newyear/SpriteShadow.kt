package com.tobevpn.app.newyear

import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * A dark drop shadow under a picture (the outfits, the About hat), as the
 * desktop's canvas shadow / CSS drop-shadow draws it. Not Paint's shadow
 * layer: for bitmaps Android draws a blurred copy of the picture itself
 * (white fur gives a light glow). The shadow is the picture's silhouette,
 * blurred once in software and kept.
 */
object SpriteShadow {
    private val cache = HashMap<String, Pair<Bitmap, Int>>()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    /** Makes the shadow ahead (off the main thread): blur as a share of the picture's width. */
    fun prepare(bitmap: Bitmap, blurPerWidth: Float) {
        shadowOf(bitmap, max(1, (blurPerWidth * bitmap.width).roundToInt()))
    }

    private fun shadowOf(bitmap: Bitmap, blurSrc: Int): Pair<Bitmap, Int> = synchronized(cache) {
        val key = "${System.identityHashCode(bitmap)}:$blurSrc"
        cache.getOrPut(key) {
            if (cache.size > 12) cache.clear()
            val pad = blurSrc * 2
            val out = Bitmap.createBitmap(bitmap.width + pad * 2, bitmap.height + pad * 2, Bitmap.Config.ARGB_8888)
            val mask = bitmap.extractAlpha()
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.BLACK
                maskFilter = BlurMaskFilter(blurSrc.toFloat(), BlurMaskFilter.Blur.NORMAL)
            }
            Canvas(out).drawBitmap(mask, pad.toFloat(), pad.toFloat(), p)
            mask.recycle()
            out to pad
        }
    }

    /** Draws the shadow of `bitmap` (placed at `dst`): offset, blur (in `dst` units), opacity. */
    fun draw(canvas: Canvas, bitmap: Bitmap, dst: RectF, dx: Float, dy: Float, blur: Float, alpha: Float) {
        if (dst.width() <= 0f) return
        val scale = bitmap.width / dst.width()
        val (shadow, pad) = shadowOf(bitmap, max(1, (blur * scale).roundToInt()))
        val padDst = pad / scale
        paint.alpha = (alpha.coerceIn(0f, 1f) * 255).roundToInt()
        canvas.drawBitmap(
            shadow,
            null,
            RectF(dst.left - padDst + dx, dst.top - padDst + dy, dst.right + padDst + dx, dst.bottom + padDst + dy),
            paint,
        )
    }
}
