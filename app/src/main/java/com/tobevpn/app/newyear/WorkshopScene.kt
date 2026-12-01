package com.tobevpn.app.newyear

/*
 * Santa's workshop scene, as on the desktop app (SantaWorkshop.tsx,
 * runWorkshop): a conveyor brings plain boxes, the press wraps them, they
 * fly into the sack; a full sack is carried off by the sleigh and a new one
 * drops in. A green thief peeks in at the window from outside; a touch on
 * him makes him duck out of sight (then `onScared`). Scene units: 340 × 180.
 */

private const val W = 340.0
private const val H = 180.0
/** One cycle: the belt moves a box on by one place, then stands while the press wraps it. */
private const val MOVE = 1.15
private const val CYCLE = 2.3
private const val PRESS_DOWN = 1.35
private const val PRESS_HIT = 1.55
private const val PRESS_UP = 1.85
private const val SPACING = 64.0
private const val BELT_Y = 128.0
private const val BELT_LEFT = 14.0
private const val BELT_RIGHT = 252.0
private const val STATION_X = 150.0
private const val SACK_X = 292.0
private const val WIN_X = 22.0
private const val WIN_Y = 16.0
private const val WIN_W = 64.0
private const val WIN_H = 54.0
private const val SACK_TOP = 118.0
private const val GRAVITY = 900.0
private const val PICKUP_ARRIVE = 1.4
private const val PICKUP_GRAB = 2.2
private const val PICKUP_LIFT = 3.0
private const val PICKUP_NEW_SACK = 4.6
private const val PICKUP_END = 5.6
private const val ROPE = 46.0
private const val SACK_FULL = 5
private const val BOX_W = 26.0
private const val BOX_H = 22.0
private const val MOUTH_Y = SACK_TOP + 6
private const val REST_FIRST = STATION_X - 2 * SPACING

const val WORKSHOP_W = W
const val WORKSHOP_H = H

private data class Sleigh(val x: Double, val y: Double, val tilt: Double)

private fun sleighAt(time: Double): Sleigh {
    val hoverY = 52.0
    if (time < 0) return Sleigh(W + 90, -40.0, 0.0)
    if (time < PICKUP_ARRIVE) {
        val u = 1 - mPow(1 - time / PICKUP_ARRIVE, 3)
        return Sleigh(
            W + 90 + (SACK_X - W - 90) * u,
            -30 + (hoverY + 30) * u - mSin(u * PI) * 14,
            0.2 * (1 - u),
        )
    }
    if (time < PICKUP_LIFT) {
        return Sleigh(SACK_X, hoverY + mSin((time - PICKUP_ARRIVE) * 5) * 2, mSin((time - PICKUP_ARRIVE) * 3) * 0.03)
    }
    val u = (time - PICKUP_LIFT) / (PICKUP_NEW_SACK - PICKUP_LIFT)
    val e = u * u
    return Sleigh(SACK_X + (-140 - SACK_X) * e, hoverY - 120 * e * e + mSin(u * PI) * 6, -0.28 * mMin(1, u * 2))
}

private fun bounce(u: Double): Double {
    if (u < 0.55) return mPow(u / 0.55, 2)
    if (u < 0.8) {
        val v = (u - 0.675) / 0.125
        return 1 - 0.12 * (1 - v * v)
    }
    val v = (u - 0.9) / 0.1
    return 1 - 0.03 * (1 - v * v)
}

private class Slot(val x: Double, val y: Double, val angle: Double, val scale: Double)

private val PILE_SLOTS = listOf(
    Slot(0.0, 10.0, 0.06, 0.8),
    Slot(-12.0, 12.0, -0.24, 0.72),
    Slot(12.0, 12.0, 0.28, 0.72),
    Slot(-6.0, 0.0, -0.14, 0.66),
    Slot(7.0, -1.0, 0.2, 0.64),
)

private val PAPERS = listOf("#d7263d", "#1f8a45", "#2f6fdb", "#e5a000", "#8e44ad")
private fun paperOf(id: Int) = PAPERS[((id % PAPERS.size) + PAPERS.size) % PAPERS.size]

private class Faller(
    val id: Int,
    val paper: String,
    var x: Double,
    var y: Double,
    var vx: Double,
    var vy: Double,
    var angle: Double,
    val spin: Double,
    var inside: Boolean,
)

private class Spark(var x: Double, var y: Double, var vx: Double, var vy: Double, var life: Double, val color: String)

private class OnBelt(val id: Int, val x: Double, val wrapped: Boolean, val alpha: Double)

private class PileItem(val dx: Double, val angle: Double, val paper: String)

private fun ease(t: Double): Double = if (t < 0) 0.0 else if (t > 1) 1.0 else t * t * (3 - 2 * t)

/** A colour darkened to `factor` of itself. */
private fun shade(hex: String, factor: Double): String {
    val n = hex.substring(1).toInt(16)
    val r = mRound(((n shr 16) and 255) * factor).toInt()
    val g = mRound(((n shr 8) and 255) * factor).toInt()
    val b = mRound((n and 255) * factor).toInt()
    return "rgb($r, $g, $b)"
}

private enum class Thief { HIDDEN, RISING, PEEKING, LEAVING, DUCKING }

class WorkshopScene(private val onScared: () -> Unit) {
    /** The finger over the scene, in scene units (null when away). */
    var pointerX = 0.0
    var pointerY = 0.0
    var pointerActive = false

    private val fallers = mutableListOf<Faller>()
    private val launched = HashSet<Int>()
    private val sparked = HashSet<Int>()
    private val sparks = mutableListOf<Spark>()
    private var fill = 0
    private val pile = mutableListOf<PileItem>()
    private var thief = Thief.HIDDEN
    private var thiefSince = 0.0
    private var thiefWait = 2.5
    private var thiefRise = 0.0
    private var duckFrom = 0.0
    private var thiefStretch = 1.0
    private var thiefShift = 0.0
    private var thiefStartled = 0.0
    private var beltTime = 0.0
    private var pickupAt = -1.0
    private var sackSquash = 0.0
    private class Flake(var x: Double, var y: Double, val v: Double)
    private val flakes = List(14) { k -> Flake(26.0 + ((k * 37) % 60), 18.0 + ((k * 23) % 50), 8.0 + (k % 5) * 3) }
    private var last = -1.0
    private var t0 = 0.0

    private var t = 0.0
    private var phase = 0.0
    private var belt = 0.0
    private var onBelt = listOf<OnBelt>()

    private fun heapTop(): Double {
        val slot = PILE_SLOTS[minOf(pile.size, PILE_SLOTS.size - 1)]
        return SACK_TOP + 2 + (slot.y - 22 * slot.scale)
    }

    /** Advances the scene to `nowMs` (a monotonic clock in ms). */
    fun step(nowMs: Double) {
        if (last < 0) {
            last = nowMs
            t0 = nowMs
        }
        if (nowMs - last > 250) t0 += nowMs - last - 16
        val dt = minOf(0.05, (nowMs - last) / 1000)
        last = nowMs
        t = (nowMs - t0) / 1000
        if (!(pickupAt >= 0 && t - pickupAt < PICKUP_END)) beltTime += dt
        val n = mFloor(beltTime / CYCLE).toInt()
        phase = beltTime - n * CYCLE
        val move = ease(phase / MOVE)

        val belts = mutableListOf<OnBelt>()
        for (place in -1..4) {
            val id = n - place
            val x = REST_FIRST + (place - 1 + move) * SPACING
            if (x > BELT_RIGHT - 2) {
                if (launched.add(id)) {
                    val speed = ((ease((phase + 0.01) / MOVE) - ease((phase - 0.01) / MOVE)) / 0.02) * SPACING
                    val vy = -30.0
                    val drop = MOUTH_Y - BELT_Y
                    val time = (-vy + mSqrt(vy * vy + 2 * GRAVITY * drop)) / GRAVITY
                    fallers += Faller(id, paperOf(id), x, BELT_Y, maxOf(speed * 0.6, (SACK_X - x) / time), vy, 0.0, 2.6, false)
                }
                continue
            }
            if (x < BELT_LEFT - 4) continue
            val wrapped = place > 2 || (place == 2 && phase >= PRESS_HIT)
            if (place == 2 && phase >= PRESS_HIT && sparked.add(id)) {
                for (k in 0 until 16) {
                    val a = (k / 16.0) * PI * 2
                    sparks += Spark(
                        STATION_X + mCos(a) * 10,
                        BELT_Y - BOX_H / 2 + mSin(a) * 8,
                        mCos(a) * (45 + (k % 3) * 25),
                        mSin(a) * (35 + (k % 4) * 15) - 25,
                        0.55 + (k % 3) * 0.12,
                        listOf("#ffd23a", "#ffffff", "#ff9ec0", "#9fe7ff")[k % 4],
                    )
                }
            }
            val alpha = if (place == 0) minOf(1.0, move * 3 + (if (phase > MOVE) 1 else 0)) else if (place < 0) 0.0 else 1.0
            belts += OnBelt(id, x, wrapped, alpha)
        }
        onBelt = belts
        // Keep the sets small: ids far behind are done with.
        if (launched.size > 64) launched.removeAll { it < n - 10 }
        if (sparked.size > 64) sparked.removeAll { it < n - 10 }

        for (f in fallers) {
            f.vy += GRAVITY * dt
            f.x += f.vx * dt
            f.y += f.vy * dt
            f.angle += f.spin * dt
            if (!f.inside && f.y > MOUTH_Y - 6) f.inside = true
        }
        val it = fallers.iterator()
        while (it.hasNext()) {
            val f = it.next()
            if (f.inside && f.y >= heapTop()) {
                pile += PileItem(f.x - SACK_X, f.angle % (PI / 2), f.paper)
                it.remove()
                sackSquash = 1.0
                fill += 1
                if (fill >= SACK_FULL && pickupAt < 0) pickupAt = t
            }
        }
        for (s in sparks) {
            s.vy += 140 * dt
            s.x += s.vx * dt
            s.y += s.vy * dt
            s.life -= dt
        }
        sparks.removeAll { it.life <= 0 }
        sackSquash = maxOf(0.0, sackSquash - dt * 3.5)
        for (fl in flakes) {
            fl.y += fl.v * dt
            fl.x += mSin(t * 1.3 + fl.v) * 4 * dt
            if (fl.y > 70) fl.y = 16.0
        }

        // The thief.
        val near = pointerActive && pointerX > WIN_X - 14 && pointerX < WIN_X + WIN_W + 14 &&
            pointerY > WIN_Y - 14 && pointerY < WIN_Y + WIN_H + 30
        fun setThief(state: Thief) {
            if (state == Thief.DUCKING) duckFrom = thiefRise
            thief = state
            thiefSince = t
        }
        if ((thief == Thief.RISING || thief == Thief.PEEKING || thief == Thief.LEAVING) && near) setThief(Thief.DUCKING)
        if (thief == Thief.RISING || thief == Thief.PEEKING) thiefShift = 0.0
        if (thief == Thief.HIDDEN && t - thiefSince > thiefWait && !near) setThief(Thief.RISING)
        val since = t - thiefSince
        if (thief == Thief.RISING) {
            thiefStartled = 0.0
            if (since < 0.5) {
                thiefRise = 0.3 * ease(since / 0.5)
                thiefStretch = 1.0
            } else if (since < 0.9) {
                thiefRise = 0.3 + mSin((since - 0.5) * 18) * 0.015
                thiefStretch = 1.0
            } else if (since < 1.45) {
                val u = (since - 0.9) / 0.55
                thiefRise = 0.3 + 0.82 * ease(u)
                thiefStretch = 1 + 0.18 * mSin(u * PI)
            } else if (since < 1.75) {
                val u = (since - 1.45) / 0.3
                thiefRise = 1.12 - 0.12 * ease(u)
                thiefStretch = 1 - 0.12 * mSin(u * PI)
            } else {
                thiefRise = 1.0
                thiefStretch = 1.0
                setThief(Thief.PEEKING)
            }
        }
        if (thief == Thief.PEEKING) {
            thiefRise = 1 + mSin(since * 2.2) * 0.03
            thiefStretch = 1.0
        }
        if (thief == Thief.PEEKING && since > 4 + (n % 3)) {
            duckFrom = thiefRise
            setThief(Thief.LEAVING)
        }
        if (thief == Thief.LEAVING) {
            val s = t - thiefSince
            val look = 0.35
            val crouch = 0.2
            val go = 0.9
            thiefRise = duckFrom
            if (s < look) {
                thiefShift = 0.0
                thiefStretch = 1.0
            } else if (s < look + crouch) {
                val u = (s - look) / crouch
                thiefShift = -3 * mSin(u * PI * 0.5)
                thiefStretch = 1 - 0.14 * mSin(u * PI * 0.5)
            } else {
                val u = minOf(1.0, (s - look - crouch) / go)
                thiefShift = -3 + 70 * u * u
                thiefStretch = 1 + 0.08 * mAbs(mSin(u * PI * 3))
                thiefRise = duckFrom + 0.12 * mAbs(mSin(u * PI * 3))
                if (u >= 1) {
                    thiefRise = 0.0
                    thiefShift = 0.0
                    setThief(Thief.HIDDEN)
                    thiefWait = 2.5 + ((n * 7) % 5)
                }
            }
        }
        if (thief == Thief.DUCKING) {
            val s = t - thiefSince
            val jump = 0.22
            val drop = 0.6
            if (s < jump) {
                val u = s / jump
                thiefRise = duckFrom + mSin(u * PI * 0.5) * 0.18
                thiefStretch = 1 - 0.18 * mSin(u * PI)
                thiefStartled = 1.0
            } else if (s < jump + drop) {
                val u = (s - jump) / drop
                thiefRise = (duckFrom + 0.18) * (1 - u * u)
                thiefStretch = 1 + 0.35 * mSin(u * PI)
                thiefStartled = 1.0
            } else {
                thiefRise = 0.0
            }
            if (s >= jump + drop) {
                onScared()
                setThief(Thief.HIDDEN)
                thiefWait = 2.5 + ((n * 7) % 5)
            }
        }

        if (pickupAt >= 0 && t - pickupAt > PICKUP_NEW_SACK && fill >= SACK_FULL) {
            fill = 0
            pile.clear()
        }
        if (pickupAt >= 0 && t - pickupAt > PICKUP_END) pickupAt = -1.0
        belt = n * SPACING + move * SPACING
    }

    private fun drawBox(c: Ctx, x: Double, y: Double, angle: Double, wrapped: Boolean, paperColor: String, alpha: Double, shadow: Boolean, scale: Double = 1.0) {
        val w = BOX_W
        val h = BOX_H
        c.save()
        c.globalAlpha = alpha
        c.translate(x, y)
        c.rotate(angle)
        c.scale(scale, scale)
        if (shadow) {
            c.fillStyle = "rgba(0, 0, 0, 0.3)"
            c.fillRect(-w / 2 + 2, -1.5, w, 2)
        }
        if (!wrapped) {
            val kraft = c.createLinearGradient(0, -h, 0, 0)
            kraft.addColorStop(0, "#d9b285")
            kraft.addColorStop(1, "#b08455")
            c.fillStyle = kraft
            c.fillRect(-w / 2, -h, w, h)
            c.fillStyle = "rgba(255, 255, 255, 0.3)"
            c.fillRect(-w / 2, -h, w, 3)
            c.fillStyle = "rgba(120, 80, 40, 0.5)"
            c.fillRect(-1.5, -h, 3, h)
        } else {
            val paper = c.createLinearGradient(-w / 2, -h, w / 2, 0)
            paper.addColorStop(0, paperColor)
            paper.addColorStop(1, shade(paperColor, 0.7))
            c.fillStyle = paper
            c.fillRect(-w / 2, -h, w, h)
            c.fillStyle = "rgba(255, 255, 255, 0.3)"
            for (k in 0 until 6) {
                c.beginPath()
                c.arc(-w / 2 + 5 + (k % 3) * 8, -h + 6 + (k / 3) * 10, 1.3, 0, PI * 2)
                c.fill()
            }
            c.fillStyle = "#ffd23a"
            c.fillRect(-2, -h, 4, h)
            c.fillRect(-w / 2, -h / 2 - 2, w, 4)
            c.strokeStyle = "#ffd23a"
            c.lineWidth = 2.6
            c.lineJoin = "round"
            c.beginPath()
            c.moveTo(0, -h)
            c.bezierCurveTo(-9, -h - 9, -12, -h - 1, -1, -h)
            c.moveTo(0, -h)
            c.bezierCurveTo(9, -h - 9, 12, -h - 1, 1, -h)
            c.stroke()
            c.fillStyle = "#ffe48a"
            c.beginPath()
            c.arc(0, -h, 2.2, 0, PI * 2)
            c.fill()
        }
        c.restore()
    }

    private fun sackPath(c: Ctx) {
        c.beginPath()
        c.moveTo(-32, 0)
        c.bezierCurveTo(-40, -24, -30, -40, -20, -44)
        c.lineTo(20, -44)
        c.bezierCurveTo(30, -40, 40, -24, 32, 0)
        c.closePath()
    }

    /** Draws the scene in scene units (the caller scales it to the view). */
    fun draw(c: Ctx) {
        c.save()
        c.beginPath()
        c.rect(0, 0, W, H)
        c.clip()
        val wall = c.createLinearGradient(0, 0, 0, H)
        wall.addColorStop(0, "#3a2418")
        wall.addColorStop(1, "#24160f")
        c.fillStyle = wall
        c.fillRect(0, 0, W, H)
        c.strokeStyle = "rgba(0, 0, 0, 0.18)"
        c.lineWidth = 1
        var y = 22
        while (y < 150) {
            c.beginPath()
            c.moveTo(0, y)
            c.lineTo(W, y)
            c.stroke()
            y += 22
        }
        val lamp = c.createRadialGradient(170, 40, 10, 170, 60, 200)
        lamp.addColorStop(0, "rgba(255, 190, 110, 0.28)")
        lamp.addColorStop(1, "rgba(255, 190, 110, 0)")
        c.fillStyle = lamp
        c.fillRect(0, 0, W, H)

        // Window, night, snow.
        c.fillStyle = "#0c1a2c"
        c.fillRect(22, 16, 64, 54)
        c.save()
        c.beginPath()
        c.rect(22, 16, 64, 54)
        c.clip()
        c.fillStyle = "#e9eef5"
        c.fillRect(22, 62, 64, 8)
        for (fl in flakes) {
            c.globalAlpha = 0.85
            c.beginPath()
            c.arc(fl.x, fl.y, 1.2, 0, PI * 2)
            c.fill()
        }
        c.globalAlpha = 1
        c.restore()
        drawThief(c)
        val glass = c.createLinearGradient(22, 16, 86, 70)
        glass.addColorStop(0, "rgba(255, 255, 255, 0.10)")
        glass.addColorStop(0.45, "rgba(255, 255, 255, 0.02)")
        glass.addColorStop(0.5, "rgba(255, 255, 255, 0.12)")
        glass.addColorStop(0.56, "rgba(255, 255, 255, 0.02)")
        glass.addColorStop(1, "rgba(255, 255, 255, 0.06)")
        c.fillStyle = glass
        c.fillRect(22, 16, 64, 54)
        c.strokeStyle = "#7a5236"
        c.lineWidth = 4
        c.strokeRect(22, 16, 64, 54)
        c.lineWidth = 3
        c.beginPath()
        c.moveTo(54, 16)
        c.lineTo(54, 70)
        c.moveTo(22, 43)
        c.lineTo(86, 43)
        c.stroke()

        // Garland, twinkling.
        c.strokeStyle = "#2d5a38"
        c.lineWidth = 1.4
        c.beginPath()
        var gx = 0
        while (gx <= W) {
            val gy = 8 + mAbs(mSin((gx / W) * PI * 3)) * 10
            if (gx == 0) c.moveTo(gx, gy) else c.lineTo(gx, gy)
            gx += 4
        }
        c.stroke()
        for (k in 0 until 15) {
            val x = 12 + k * 22.5
            val ly = 8 + mAbs(mSin((x / W) * PI * 3)) * 10 + 3
            val color = listOf("#ff5a5f", "#ffc94d", "#46d27a", "#58b6ff")[k % 4]
            val glow = 0.55 + 0.45 * mSin(t * 2.2 + k * 1.7)
            val halo = c.createRadialGradient(x, ly, 0, x, ly, 9)
            halo.addColorStop(0, color + "88")
            halo.addColorStop(1, color + "00")
            c.globalAlpha = glow
            c.fillStyle = halo
            c.beginPath()
            c.arc(x, ly, 9, 0, PI * 2)
            c.fill()
            c.globalAlpha = 1
            c.fillStyle = color
            c.beginPath()
            c.ellipse(x, ly, 2.2, 3, 0, 0, PI * 2)
            c.fill()
        }

        // The press.
        val boxTop = BELT_Y - BOX_H
        val plate = 7.0
        val up = 66.0
        val downY = boxTop - plate
        val down = when {
            phase < PRESS_DOWN -> 0.0
            phase < PRESS_HIT -> ease((phase - PRESS_DOWN) / (PRESS_HIT - PRESS_DOWN))
            phase < PRESS_HIT + 0.1 -> 1.0
            phase < PRESS_UP -> 1 - ease((phase - PRESS_HIT - 0.1) / (PRESS_UP - PRESS_HIT - 0.1))
            else -> 0.0
        }
        val plateY = up + (downY - up) * down
        c.fillStyle = "#5b636c"
        c.fillRect(STATION_X - 3, 60, 6, plateY - 60 + 1)
        val steel = c.createLinearGradient(STATION_X - 16, 0, STATION_X + 16, 0)
        steel.addColorStop(0, "#9aa3ad")
        steel.addColorStop(0.5, "#e3e8ee")
        steel.addColorStop(1, "#8a949f")
        c.fillStyle = steel
        c.fillRect(STATION_X - 16, plateY, 32, plate)
        val body = c.createLinearGradient(0, 30, 0, 64)
        body.addColorStop(0, "#e5404a")
        body.addColorStop(1, "#a3121f")
        c.fillStyle = body
        c.fillRect(STATION_X - 30, 30, 60, 32)
        c.fillStyle = "rgba(255, 255, 255, 0.18)"
        c.fillRect(STATION_X - 30, 30, 60, 7)
        c.fillStyle = "#f6f1e8"
        c.fillRect(STATION_X - 22, 41, 26, 13)
        c.fillStyle = "#c8202f"
        c.font = "700 8px sans-serif"
        c.textAlign = "center"
        c.fillText("VPN", STATION_X - 9, 50.5)
        val lit = phase > PRESS_HIT - 0.05 && phase < PRESS_UP
        val lampGlow = c.createRadialGradient(STATION_X + 16, 47, 0, STATION_X + 16, 47, 14)
        lampGlow.addColorStop(0, if (lit) "rgba(255, 220, 80, 0.9)" else "rgba(255, 220, 80, 0.15)")
        lampGlow.addColorStop(1, "rgba(255, 220, 80, 0)")
        c.fillStyle = lampGlow
        c.beginPath()
        c.arc(STATION_X + 16, 47, 14, 0, PI * 2)
        c.fill()
        c.fillStyle = if (lit) "#ffe066" else "#8a6a1a"
        c.beginPath()
        c.arc(STATION_X + 16, 47, 4, 0, PI * 2)
        c.fill()

        // Belt, treads moving with it, rollers turning.
        c.fillStyle = "#2b2f35"
        c.fillRect(BELT_LEFT - 8, BELT_Y, BELT_RIGHT - BELT_LEFT + 16, 10)
        c.strokeStyle = "rgba(255, 255, 255, 0.12)"
        c.lineWidth = 1.5
        var tx = BELT_LEFT - 8 + (belt % 10)
        while (tx < BELT_RIGHT + 8) {
            c.beginPath()
            c.moveTo(tx, BELT_Y + 1.5)
            c.lineTo(tx, BELT_Y + 8.5)
            c.stroke()
            tx += 10
        }
        for (rx in listOf(BELT_LEFT - 1, BELT_RIGHT + 1)) {
            c.fillStyle = "#1c1f23"
            c.beginPath()
            c.arc(rx, BELT_Y + 5, 6.5, 0, PI * 2)
            c.fill()
            c.strokeStyle = "#7d8792"
            c.lineWidth = 1.4
            val a = belt / 6.5
            c.beginPath()
            c.moveTo(rx - mCos(a) * 4.5, BELT_Y + 5 - mSin(a) * 4.5)
            c.lineTo(rx + mCos(a) * 4.5, BELT_Y + 5 + mSin(a) * 4.5)
            c.stroke()
        }
        c.fillStyle = "#4a3022"
        c.fillRect(BELT_LEFT + 10, BELT_Y + 10, 6, 40)
        c.fillRect(BELT_RIGHT - 16, BELT_Y + 10, 6, 40)
        c.fillStyle = "#1c120c"
        c.fillRect(0, 160, W, 20)

        for (box in onBelt) drawBox(c, box.x, BELT_Y, 0.0, box.wrapped, paperOf(box.id), box.alpha, true)

        // The sack.
        val visit = if (pickupAt >= 0) t - pickupAt else -1.0
        val sleigh = sleighAt(visit)
        var sackX = SACK_X
        var sackY = 162.0
        var sackSwing = 0.0
        if (visit >= PICKUP_GRAB && visit < PICKUP_NEW_SACK) {
            val lift = ease((visit - PICKUP_GRAB) / (PICKUP_LIFT - PICKUP_GRAB))
            val hangY = sleigh.y + ROPE + 44
            sackX = SACK_X + (sleigh.x - SACK_X) * lift
            sackY = 162 + (hangY - 162) * lift
            val swingT = visit - PICKUP_GRAB
            sackSwing = mSin(swingT * 4.2) * 0.22 * mExp(-swingT * 0.6) * lift
        } else if (visit >= PICKUP_NEW_SACK) {
            val u = minOf(1.0, (visit - PICKUP_NEW_SACK) / (PICKUP_END - PICKUP_NEW_SACK))
            sackY = 162 - (1 - bounce(u)) * 130
        }
        val bulge = 1 + minOf(fill, SACK_FULL) * 0.05
        val squash = mSin(sackSquash * PI) * 0.06
        fun sackShape(front: Boolean) {
            c.save()
            c.translate(sackX, sackY - 44 * bulge)
            c.rotate(sackSwing)
            c.translate(0, 44 * bulge)
            c.scale(bulge * (1 + squash), bulge * (1 - squash))
            if (!front) {
                c.fillStyle = "#6e0b17"
                c.beginPath()
                c.ellipse(0, -44, 21, 6, 0, 0, PI * 2)
                c.fill()
                c.fillStyle = "#2a0509"
                c.beginPath()
                c.ellipse(0, -44, 17, 4, 0, 0, PI * 2)
                c.fill()
            } else {
                val sack = c.createRadialGradient(-8, -30, 4, 0, -20, 46)
                sack.addColorStop(0, "#e2434f")
                sack.addColorStop(1, "#7d0d1a")
                c.fillStyle = sack
                sackPath(c)
                c.fill()
                c.strokeStyle = "rgba(0, 0, 0, 0.25)"
                c.lineWidth = 1.2
                c.beginPath()
                c.moveTo(-10, -40)
                c.quadraticCurveTo(-16, -20, -12, 0)
                c.moveTo(12, -40)
                c.quadraticCurveTo(18, -22, 14, 0)
                c.stroke()
                c.strokeStyle = "#f6f1e8"
                c.lineWidth = 2.6
                c.beginPath()
                c.moveTo(-18, -38)
                c.quadraticCurveTo(0, -32, 18, -38)
                c.stroke()
            }
            c.restore()
        }
        if (visit > PICKUP_ARRIVE && visit < PICKUP_NEW_SACK) {
            val d = minOf(1.0, (visit - PICKUP_ARRIVE) / (PICKUP_GRAB - PICKUP_ARRIVE))
            val neckX = sackX
            val neckY = sackY - 44 * bulge
            val endY = if (visit < PICKUP_GRAB) sleigh.y + 6 + (neckY - sleigh.y - 6) * ease(d) else neckY
            val endX = if (visit < PICKUP_GRAB) sleigh.x + (neckX - sleigh.x) * ease(d) else neckX
            val slack = if (visit < PICKUP_GRAB) 6 * (1 - d) else if (visit < PICKUP_LIFT) 3 * (1 - (visit - PICKUP_GRAB) / (PICKUP_LIFT - PICKUP_GRAB)) else 0.0
            c.strokeStyle = "#c49a6c"
            c.lineWidth = 1.6
            c.beginPath()
            c.moveTo(sleigh.x, sleigh.y + 6)
            c.quadraticCurveTo((sleigh.x + endX) / 2 + slack, (sleigh.y + 6 + endY) / 2, endX, endY)
            c.stroke()
        }
        sackShape(false)
        c.save()
        c.translate(sackX, sackY - 44 * bulge)
        c.rotate(sackSwing)
        pile.forEachIndexed { k, item ->
            val slot = PILE_SLOTS[k % PILE_SLOTS.size]
            drawBox(c, slot.x, slot.y, slot.angle, true, item.paper, 1.0, false, slot.scale)
        }
        c.restore()
        for (f in fallers) drawBox(c, f.x, f.y, f.angle, true, f.paper, 1.0, false)
        sackShape(true)
        if (visit >= 0 && visit < PICKUP_END) drawSleigh(c, sleigh.x, sleigh.y, sleigh.tilt)

        for (s in sparks) {
            c.globalAlpha = minOf(1.0, s.life * 2)
            c.fillStyle = s.color
            val r = 1.8
            c.beginPath()
            c.moveTo(s.x, s.y - r * 2)
            c.lineTo(s.x + r * 0.6, s.y - r * 0.6)
            c.lineTo(s.x + r * 2, s.y)
            c.lineTo(s.x + r * 0.6, s.y + r * 0.6)
            c.lineTo(s.x, s.y + r * 2)
            c.lineTo(s.x - r * 0.6, s.y + r * 0.6)
            c.lineTo(s.x - r * 2, s.y)
            c.lineTo(s.x - r * 0.6, s.y - r * 0.6)
            c.closePath()
            c.fill()
        }
        c.globalAlpha = 1
        c.restore()
    }

    /** The green thief (our own little imp), peeking in over the sill from outside. */
    private fun drawThief(c: Ctx) {
        if (thiefRise <= 0) return
        val cx = WIN_X + WIN_W / 2 + thiefShift
        val sill = WIN_Y + WIN_H
        val headY = sill + 18 - thiefRise * 30
        c.save()
        c.beginPath()
        c.rect(WIN_X, WIN_Y, WIN_W, WIN_H)
        c.clip()
        c.translate(cx, headY + 15)
        c.scale(1 / mSqrt(thiefStretch), thiefStretch)
        c.translate(-cx, -(headY + 15))
        c.fillStyle = "#3f9b3a"
        c.beginPath()
        c.moveTo(cx - 14, headY - 4)
        c.lineTo(cx - 24, headY - 16)
        c.lineTo(cx - 10, headY - 11)
        c.closePath()
        c.moveTo(cx + 14, headY - 4)
        c.lineTo(cx + 24, headY - 16)
        c.lineTo(cx + 10, headY - 11)
        c.closePath()
        c.fill()
        val fur = c.createRadialGradient(cx - 4, headY - 6, 2, cx, headY, 17)
        fur.addColorStop(0, "#6ccf5a")
        fur.addColorStop(1, "#2f7d2c")
        c.fillStyle = fur
        c.beginPath()
        for (k in 0..20) {
            val a = (k / 20.0) * PI * 2
            val r = 15 + (k % 2) * 1.6
            val px = cx + mCos(a) * r
            val py = headY + mSin(a) * r * 0.92
            if (k == 0) c.moveTo(px, py) else c.lineTo(px, py)
        }
        c.fill()
        val target = onBelt.fold(cx + 40) { best, b -> if (mAbs(b.x - cx) < mAbs(best - cx)) b.x else best }
        val look = if (thief == Thief.LEAVING) 1.8 else maxOf(-1.6, minOf(1.6, (target - cx) / 30))
        val blink = if (thiefStartled > 0) 1.0 else if (t % 3.1 < 0.12) 0.2 else 1.0
        val wide = 1 + thiefStartled * 0.45
        for (ex in listOf(-6.0, 6.0)) {
            c.fillStyle = "#ffe14d"
            c.beginPath()
            c.ellipse(cx + ex, headY - 3, 4.2 * wide, 3.4 * blink * wide, if (ex < 0) 0.25 else -0.25, 0, PI * 2)
            c.fill()
            c.fillStyle = "#2a1a05"
            c.beginPath()
            c.arc(cx + ex + look, headY - 2.5, 1.5 * blink, 0, PI * 2)
            c.fill()
        }
        c.strokeStyle = "#1f4f1c"
        c.lineWidth = 1.4
        c.beginPath()
        c.moveTo(cx - 10, headY - 9)
        c.lineTo(cx - 3, headY - 6.5)
        c.moveTo(cx + 10, headY - 9)
        c.lineTo(cx + 3, headY - 6.5)
        c.stroke()
        c.strokeStyle = "#173d15"
        c.lineWidth = 1.3
        c.beginPath()
        c.moveTo(cx - 8, headY + 4)
        c.quadraticCurveTo(cx, headY + 10, cx + 9, headY + 3)
        c.stroke()
        c.fillStyle = "#f6f1e8"
        c.fillRect(cx - 3, headY + 6, 2, 2)
        c.fillRect(cx + 2, headY + 6, 2, 2)
        c.restore()
    }

    /** Santa's sleigh with a reindeer in front, facing left. */
    private fun drawSleigh(c: Ctx, x: Double, y: Double, tilt: Double) {
        c.save()
        c.translate(x, y)
        c.rotate(tilt)
        c.strokeStyle = "#c49a6c"
        c.lineWidth = 1
        c.beginPath()
        c.moveTo(-14, -4)
        c.lineTo(-36, -8)
        c.stroke()
        val run = mSin(t * 14) * 3
        c.fillStyle = "#8a5a36"
        c.beginPath()
        c.ellipse(-44, -8, 11, 6, 0, 0, PI * 2)
        c.fill()
        c.strokeStyle = "#8a5a36"
        c.lineWidth = 2.2
        c.beginPath()
        c.moveTo(-50, -4)
        c.lineTo(-53, 3 + run)
        c.moveTo(-38, -4)
        c.lineTo(-35, 3 - run)
        c.stroke()
        c.beginPath()
        c.ellipse(-56, -15, 5, 4, -0.3, 0, PI * 2)
        c.fill()
        c.strokeStyle = "#5a3a20"
        c.lineWidth = 1.2
        c.beginPath()
        c.moveTo(-55, -19)
        c.lineTo(-52, -26)
        c.lineTo(-49, -27)
        c.moveTo(-53, -23)
        c.lineTo(-56, -26)
        c.stroke()
        val nose = c.createRadialGradient(-61, -14, 0, -61, -14, 7)
        nose.addColorStop(0, "rgba(255, 70, 70, 0.9)")
        nose.addColorStop(1, "rgba(255, 70, 70, 0)")
        c.fillStyle = nose
        c.beginPath()
        c.arc(-61, -14, 7, 0, PI * 2)
        c.fill()
        c.fillStyle = "#ff3b3b"
        c.beginPath()
        c.arc(-61, -14, 1.8, 0, PI * 2)
        c.fill()
        c.fillStyle = "#c8202f"
        c.beginPath()
        c.moveTo(-16, -12)
        c.lineTo(16, -14)
        c.quadraticCurveTo(22, -14, 20, -4)
        c.lineTo(-12, 0)
        c.quadraticCurveTo(-18, -2, -16, -12)
        c.fill()
        c.strokeStyle = "#ffd23a"
        c.lineWidth = 1.6
        c.beginPath()
        c.moveTo(-18, 4)
        c.lineTo(18, 2)
        c.quadraticCurveTo(26, 1, 24, -6)
        c.stroke()
        c.fillStyle = "#d7263d"
        c.beginPath()
        c.ellipse(4, -18, 7, 8, 0, 0, PI * 2)
        c.fill()
        c.fillStyle = "#f3d1b5"
        c.beginPath()
        c.arc(2, -28, 4, 0, PI * 2)
        c.fill()
        c.fillStyle = "#ffffff"
        c.beginPath()
        c.ellipse(1, -25, 4.5, 3.5, 0, 0, PI)
        c.fill()
        c.fillStyle = "#d7263d"
        c.beginPath()
        c.moveTo(-2, -31)
        c.quadraticCurveTo(4, -40, 10, -33)
        c.lineTo(6, -30)
        c.closePath()
        c.fill()
        c.fillStyle = "#ffffff"
        c.fillRect(-2.5, -32, 9, 2.2)
        c.beginPath()
        c.arc(10.5, -33, 1.6, 0, PI * 2)
        c.fill()
        c.restore()
        for (k in 0 until 6) {
            c.globalAlpha = 0.6 - k * 0.09
            c.fillStyle = "#ffe48a"
            c.beginPath()
            c.arc(x + 26 + k * 9, y + 2 + mSin(t * 6 + k) * 2, 1.4, 0, PI * 2)
            c.fill()
        }
        c.globalAlpha = 1
    }
}
