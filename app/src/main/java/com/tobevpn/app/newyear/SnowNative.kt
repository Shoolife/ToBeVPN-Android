package com.tobevpn.app.newyear

/**
 * The snow physics (snow/ — the same Rust code as the desktop app's,
 * built to libtobevpn_snow.so by scripts/build-snow-android.sh).
 */
object SnowNative {
    val available: Boolean = runCatching { System.loadLibrary("tobevpn_snow") }.isSuccess

    @JvmStatic external fun init(width: Float, height: Float, seed: Int)
    @JvmStatic external fun resize(width: Float, height: Float)
    @JvmStatic external fun density(count: Int)
    @JvmStatic external fun surface(index: Int, shape: Int, a: Float, b: Float, c: Float, maxHeight: Float, radius: Float)
    @JvmStatic external fun surfaceHide(index: Int)
    @JvmStatic external fun surfaceCount(count: Int)
    @JvmStatic external fun pointer(x: Float, y: Float, vx: Float, vy: Float, active: Int)
    @JvmStatic external fun step(dt: Float)
    @JvmStatic external fun calm(seconds: Float)
    /** Where "down" is on the screen: across and down, each about −1…1; face: 1 face up, −1 face down. */
    @JvmStatic external fun tilt(across: Float, down: Float, face: Float)
    /** Someone blowing: from (x, y) in screen units (may be off screen), strength 0…1. */
    /** A surface shaken gently: `share` (0…1) of its snow crumbles off its front and falls. */
    @JvmStatic external fun crumble(index: Int, share: Float)
    /** A surface jolted: `share` (0…1) of its snow jumps off. */
    @JvmStatic external fun shake(index: Int, share: Float)
    @JvmStatic external fun blow(x: Float, y: Float, strength: Float)
    @JvmStatic external fun callTruck()
    @JvmStatic external fun particleCount(): Int
    @JvmStatic external fun particles(out: FloatArray): Int
    @JvmStatic external fun pileCount(index: Int): Int
    @JvmStatic external fun pile(index: Int, out: FloatArray): Int
    @JvmStatic external fun truck(out: FloatArray): Int
    @JvmStatic external fun surfaceLen(index: Int): Int
    @JvmStatic external fun surfaceShape(index: Int): Int
    @JvmStatic external fun heights(index: Int, out: FloatArray): Int
    @JvmStatic external fun load(index: Int, cells: FloatArray)
}
