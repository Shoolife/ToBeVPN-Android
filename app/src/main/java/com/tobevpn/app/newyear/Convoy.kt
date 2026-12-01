package com.tobevpn.app.newyear

/*
 * The snow loader and its dump truck, ported line for line from the desktop
 * app (src/components/Snowfall.tsx) through the Canvas2D shim.
 */

/** What the snow module reports about the loader each frame. */
data class TruckState(
    val wheel: Double,
    val boxSnow: Double,
    val cabSnow: Double,
    val pitch: Double,
    val lift: Double,
    val throttle: Double,
    val bodyFill: Double,
    val belt: Double,
    val hopper: Double,
)

private const val TRUCK_ORANGE_TOP = "#f58a1f"
private const val TRUCK_ORANGE_BOTTOM = "#c85a08"

/** A drift lying on a flat roof from "left" to "right", "depth" px deep. */
internal fun roofDrift(c: Ctx, leftN: Number, rightN: Number, roofN: Number, depthN: Number) {
  val left = leftN.toDouble(); val right = rightN.toDouble(); val roof = roofN.toDouble(); val depth = depthN.toDouble()
  val snow = c.createLinearGradient(0, roof - depth, 0, roof)
  snow.addColorStop(0, "#ffffff")
  snow.addColorStop(1, "#c9d7e8")
  c.fillStyle = snow
  c.beginPath()
  c.moveTo(left - 0.8, roof + 0.6)
  c.quadraticCurveTo(left, roof - depth * 0.9, left + (right - left) * 0.3, roof - depth)
  c.quadraticCurveTo((left + right) / 2.0, roof - depth * 1.12, left + (right - left) * 0.7, roof - depth)
  c.quadraticCurveTo(right, roof - depth * 0.9, right + 0.8, roof + 0.6)
  c.closePath()
  c.fill()
}

/** A truck wheel at (x, y): tyre with tread, steel rim, nuts; turned by "turn". */
private fun drawWheel(c: Ctx, xN: Number, yN: Number, turnN: Number) {
  val x = xN.toDouble(); val y = yN.toDouble(); val turn = turnN.toDouble()
  val r = 8.5
  val tyre = c.createRadialGradient(x - 2, y - 2, 1, x, y, r)
  tyre.addColorStop(0, "#3a3c3f")
  tyre.addColorStop(0.75, "#1b1c1e")
  tyre.addColorStop(1, "#0e0f10")
  c.fillStyle = tyre
  c.beginPath()
  c.arc(x, y, r, 0, PI * 2)
  c.fill()
  // Tread blocks round the edge.
  c.strokeStyle = "rgba(0, 0, 0, 0.75)"
  c.lineWidth = 1.1
  for (k in 0 until 14) {
    val angle = turn + (k * PI * 2) / 14.0
    c.beginPath()
    c.moveTo(x + mCos(angle) * (r - 1.6), y + mSin(angle) * (r - 1.6))
    c.lineTo(x + mCos(angle) * r, y + mSin(angle) * r)
    c.stroke()
  }
  val rim = c.createLinearGradient(x - 5, y - 5, x + 5, y + 5)
  rim.addColorStop(0, "#c9d0d7")
  rim.addColorStop(1, "#6d757e")
  c.fillStyle = rim
  c.beginPath()
  c.arc(x, y, 4.6, 0, PI * 2)
  c.fill()
  c.fillStyle = "#4b525a"
  c.beginPath()
  c.arc(x, y, 1.7, 0, PI * 2)
  c.fill()
  c.fillStyle = "#2f3439"
  for (k in 0 until 6) {
    val angle = turn + (k * PI) / 3.0
    c.beginPath()
    c.arc(x + mCos(angle) * 3.1, y + mSin(angle) * 3.1, 0.55, 0, PI * 2)
    c.fill()
  }
}

/**
 * The dump truck that takes the snow away, drawn facing right with its
 * wheels on y = 0 (the caller flips it for driving left). The wheels stay on
 * the ground; the body above them rides on its springs (pitch and lift from
 * the snow module, which also reports the snow lying on its roofs). Orange
 * cab and tipper body, black chassis and mudguards, exhaust stack, a steel
 * moldboard on push arms with marker poles, headlight and a yellow rotating
 * beacon, and for
 * New Year a fir tree in the body, a garland and a wreath.
 */
private fun drawDumpTruck(c: Ctx, truck: TruckState, time: Double) {
  val axles = listOf(-33, -15, 21)

  // Shadow on the ground.
  val shadow = c.createRadialGradient(-6, 0, 4, -6, 0, 62)
  shadow.addColorStop(0, "rgba(0, 0, 0, 0.45)")
  shadow.addColorStop(1, "rgba(0, 0, 0, 0)")
  c.fillStyle = shadow
  c.beginPath()
  c.ellipse(-4, -0.5, 60, 3.6, 0, 0, PI * 2)
  c.fill()

  // Everything sprung: rotate about the rear axles, lift on the springs.
  c.save()
  c.translate(-24, -8.5 - truck.lift)
  c.rotate(-truck.pitch)
  c.translate(24, 8.5)

  // Chassis frame and rear spreader.
  c.fillStyle = "#1f2124"
  c.fillRect(-50, -18, 86, 5)
  c.fillStyle = "#2a2d31"
  c.fillRect(-55, -21, 6, 8)

  // Tipper body: orange, ribbed, with a rim.
  val body = c.createLinearGradient(0, -39, 0, -16)
  body.addColorStop(0, TRUCK_ORANGE_TOP)
  body.addColorStop(1, TRUCK_ORANGE_BOTTOM)
  c.fillStyle = body
  c.fillRect(-50, -39, 47, 22)
  c.fillStyle = "rgba(0, 0, 0, 0.18)"
  for (rx in -45 until -4 step 8) {
    c.fillRect(rx, -37, 1.4, 19)
  }
  c.fillStyle = "#ffb35c"
  c.fillRect(-50, -39.5, 47, 1.6)
  c.fillStyle = "rgba(0, 0, 0, 0.25)"
  c.fillRect(-50, -18.5, 47, 1.5)
  // Tail light.
  c.fillStyle = "#d71f2b"
  c.fillRect(-51, -23, 2, 3)

  // The load: snow heaped in the body, higher the fuller it is (and what
  // fell on it from the sky).
  val heap = mMin(20, truck.bodyFill * 18 + mSqrt(mMax(0, truck.boxSnow)) * 0.6)
  roofDrift(c, -50, -3, -39.5, 0.8 + heap)

  // New Year: a small fir tree on the body's back corner.
  c.fillStyle = "#3a3d41"
  c.fillRect(-49.5, -47, 1.4, 9)
  for ((w, top, bottom) in listOf(Triple(6.5, -53.0, -45.5), Triple(5.0, -57.0, -51.0), Triple(3.5, -60.5, -55.0))) {
    c.fillStyle = "#1c6e35"
    c.beginPath()
    c.moveTo(-48.8, top)
    c.lineTo(-48.8 + w, bottom)
    c.lineTo(-48.8 - w, bottom)
    c.closePath()
    c.fill()
  }
  for ((bx, by, color) in listOf(Triple(-51.0, -47.0, "#ff4d55"), Triple(-46.5, -50.0, "#ffc94d"), Triple(-49.5, -54.0, "#4fc3f7"))) {
    c.fillStyle = color
    c.beginPath()
    c.arc(bx, by, 0.9, 0, PI * 2)
    c.fill()
  }
  val starGlow = c.createRadialGradient(-48.8, -62, 0, -48.8, -62, 6)
  starGlow.addColorStop(0, "rgba(255, 214, 90, 0.55)")
  starGlow.addColorStop(1, "rgba(255, 214, 90, 0)")
  c.fillStyle = starGlow
  c.beginPath()
  c.arc(-48.8, -62, 6, 0, PI * 2)
  c.fill()
  c.fillStyle = "#ffd23a"
  c.beginPath()
  for (k in 0 until 10) {
    val radius = if (k % 2 == 0) 2.4 else 1.05
    val angle = -PI / 2.0 + (k * PI) / 5.0
    c.lineTo(-48.8 + mCos(angle) * radius, -62 + mSin(angle) * radius)
  }
  c.closePath()
  c.fill()

  // Exhaust stack behind the cab.
  val chrome = c.createLinearGradient(-4.5, 0, -1.5, 0)
  chrome.addColorStop(0, "#7c858e")
  chrome.addColorStop(0.5, "#e3e8ee")
  chrome.addColorStop(1, "#6a737c")
  c.fillStyle = chrome
  c.fillRect(-4.5, -53, 3, 37)
  c.fillStyle = "#30353a"
  c.fillRect(-5, -54, 4, 1.6)

  // Cab: roof, windscreen, bonnet.
  val cab = c.createLinearGradient(0, -46, 0, -14)
  cab.addColorStop(0, TRUCK_ORANGE_TOP)
  cab.addColorStop(1, TRUCK_ORANGE_BOTTOM)
  c.fillStyle = cab
  c.beginPath()
  c.moveTo(-1.5, -14)
  c.lineTo(-1.5, -43.5)
  c.quadraticCurveTo(-1.5, -46.2, 1.5, -46.2)
  c.lineTo(19, -46.2)
  c.lineTo(27, -31.5)
  c.lineTo(32.5, -30.2)
  c.quadraticCurveTo(35.3, -29.6, 35.3, -26.5)
  c.lineTo(35.3, -15)
  c.closePath()
  c.fill()
  // Shading along the lower edge, highlight along the roof.
  c.fillStyle = "rgba(0, 0, 0, 0.2)"
  c.fillRect(-1.5, -18, 36.8, 4)
  c.fillStyle = "rgba(255, 255, 255, 0.25)"
  c.fillRect(1.5, -46.2, 17, 1)
  // Side window with its frame and a glint.
  c.fillStyle = "#1a2530"
  c.beginPath()
  c.moveTo(3.5, -43.5)
  c.lineTo(18, -43.5)
  c.lineTo(24.5, -32.5)
  c.lineTo(3.5, -32.5)
  c.closePath()
  c.fill()
  c.fillStyle = "rgba(170, 200, 230, 0.22)"
  c.beginPath()
  c.moveTo(7, -43.5)
  c.lineTo(11.5, -43.5)
  c.lineTo(6, -32.5)
  c.lineTo(3.5, -32.5)
  c.lineTo(3.5, -37)
  c.closePath()
  c.fill()
  // Door: seam, handle, step.
  c.strokeStyle = "rgba(0, 0, 0, 0.35)"
  c.lineWidth = 0.7
  c.beginPath()
  c.moveTo(2, -16)
  c.lineTo(2, -44)
  c.moveTo(25.5, -31)
  c.lineTo(25.5, -16)
  c.stroke()
  c.fillStyle = "#3a3d41"
  c.fillRect(16, -29.5, 4, 1.2)
  c.fillStyle = "#26282b"
  c.fillRect(5, -14.5, 10, 2)
  // Wreath on the door.
  c.strokeStyle = "#1c6e35"
  c.lineWidth = 2
  c.beginPath()
  c.arc(11, -24, 3.3, 0, PI * 2)
  c.stroke()
  c.fillStyle = "#d7263d"
  c.beginPath()
  c.ellipse(9.8, -20.8, 1.3, 0.8, -0.4, 0, PI * 2)
  c.ellipse(12.2, -20.8, 1.3, 0.8, 0.4, 0, PI * 2)
  c.fill()
  // Mirror on its arm.
  c.strokeStyle = "#202224"
  c.lineWidth = 1
  c.beginPath()
  c.moveTo(24, -37)
  c.lineTo(28.5, -40)
  c.stroke()
  c.fillStyle = "#202224"
  c.fillRect(28, -45, 2.4, 6.5)
  // Grille and bumper.
  c.fillStyle = "#24272a"
  c.fillRect(33.5, -27, 1.8, 9)
  c.fillStyle = "#3b3f44"
  c.fillRect(32, -17, 6, 4)
  // Snow on the cab roof.
  roofDrift(c, 0, 19, -46.2, mMin(6, 0.8 + mSqrt(mMax(0, truck.cabSnow)) * 0.85))

  // Yellow rotating beacon on the roof: a mirror turns round the lamp, so
  // it flashes in short bright sweeps, its light sweeping over the snow.
  val sweep = (time * 1.6) % 1
  val flash = mPow(mMax(0, mCos(sweep * PI * 2)), 4)
  c.fillStyle = "#2b2d30"
  c.fillRect(6, -48.6, 9, 2.4)
  val lens = c.createLinearGradient(7.5, 0, 13.5, 0)
  lens.addColorStop(0, "rgba(255, 196, 0, ${0.65 + flash * 0.35})")
  lens.addColorStop(mMin(0.95, mMax(0.05, sweep)), "rgba(255, 250, 190, ${0.75 + flash * 0.25})")
  lens.addColorStop(1, "rgba(255, 180, 0, ${0.65 + flash * 0.35})")
  c.fillStyle = lens
  c.beginPath()
  c.roundRect(7.5, -54, 6, 5.6, listOf(2.6, 2.6, 0.6, 0.6))
  c.fill()
  val beacon = c.createRadialGradient(10.5, -51.5, 0, 10.5, -51.5, 26)
  beacon.addColorStop(0, "rgba(255, 205, 40, ${0.15 + 0.5 * flash})")
  beacon.addColorStop(0.4, "rgba(255, 190, 20, ${0.12 * flash})")
  beacon.addColorStop(1, "rgba(255, 190, 20, 0)")
  c.fillStyle = beacon
  c.beginPath()
  c.arc(10.5, -51.5, 26, 0, PI * 2)
  c.fill()

  // Garland along the body's rim and the cab's roof, blinking in turn.
  val bulbs = mutableListOf<Pair<Double, Double>>()
  for (k in 0..9) {
    val t = k / 9.0
    bulbs.add(Pair(-50 + t * 47, -39 + mSin(t * PI) * 2))
  }
  for (k in 0..4) {
    val t = k / 4.0
    bulbs.add(Pair(0 + t * 19, -46 + mSin(t * PI) * 1.5))
  }
  c.strokeStyle = "rgba(20, 20, 20, 0.8)"
  c.lineWidth = 0.5
  c.beginPath()
  bulbs.forEachIndexed { k, (bx, by) -> if (k == 0) c.moveTo(bx, by) else c.lineTo(bx, by) }
  c.stroke()
  val colors = listOf("#ff4d55", "#ffc94d", "#3fd06a", "#4fc3f7")
  bulbs.forEachIndexed { k, (bx, by) ->
    val lit = (mSin(time * 4 + k * 1.3) + 1) / 2.0
    c.fillStyle = colors[k % colors.size]
    c.globalAlpha = 0.4 + lit * 0.6
    c.beginPath()
    c.arc(bx, by + 1.2, 1.2, 0, PI * 2)
    c.fill()
    c.globalAlpha = lit * 0.3
    c.beginPath()
    c.arc(bx, by + 1.2, 3.2, 0, PI * 2)
    c.fill()
  }
  c.globalAlpha = 1

  // Headlight.
  c.fillStyle = "#fff6c8"
  c.fillRect(34, -25, 1.8, 3.4)
  c.restore()

  // Mudguards over the wheels, then the wheels (unsprung, on the ground).
  c.save()
  c.translate(0, -truck.lift * 0.3)
  c.strokeStyle = "#141516"
  c.lineWidth = 2.6
  for ((from, to) in listOf(Pair(-44.0, -4.0), Pair(10.0, 32.0))) {
    c.beginPath()
    c.moveTo(from, -9)
    c.quadraticCurveTo((from + to) / 2.0, -22.5, to, -9)
    c.stroke()
  }
  c.restore()
  for (wx in axles) {
    drawWheel(c, wx, -8.5, truck.wheel)
  }
}

/** Where the dump truck rides behind the loader, and the boom's two ends. */
private const val DUMP_TRUCK_AT = -95
private val BOOM_FOOT = listOf(40.0, -6.0)
private val BOOM_HEAD = listOf(-116.0, -66.0)

/**
 * The gathering-arm snow loader, drawn facing right with its wheels on y = 0:
 * a low orange tractor with a small glazed cab; in front a wide steel feeder
 * apron on the ground with two gathering arms that claw the snow in, turn
 * about; from the apron a long conveyor boom rises back over the loader and
 * past it, dropping the snow into the dump truck following underneath.
 */
private fun drawLoader(c: Ctx, truck: TruckState, time: Double) {
  val (fx, fy) = BOOM_FOOT
  val (hx, hy) = BOOM_HEAD

  // The boom (behind the cab, which sits beside it): a truss with the belt
  // on top and snow riding it.
  c.save()
  c.lineCap = "round"
  val nx = -(hy - fy)
  val ny = hx - fx
  val length = mHypot(nx, ny)
  val ox = (nx / length) * 4
  val oy = (ny / length) * 4
  c.strokeStyle = TRUCK_ORANGE_BOTTOM
  c.lineWidth = 1.6
  c.beginPath()
  c.moveTo(fx, fy)
  c.lineTo(hx, hy)
  c.moveTo(fx - ox, fy - oy)
  c.lineTo(hx - ox, hy - oy)
  c.stroke()
  c.lineWidth = 0.8
  c.beginPath()
  for (k in 0..14) {
    val t = k / 14.0
    val x = fx + (hx - fx) * t
    val y = fy + (hy - fy) * t
    val t2 = mMin(1, (k + 1) / 14.0)
    val x2 = fx + (hx - fx) * t2
    val y2 = fy + (hy - fy) * t2
    c.moveTo(x, y)
    c.lineTo(x - ox, y - oy)
    if (k < 14) c.lineTo(x2, y2)
  }
  c.stroke()
  // Belt along the top chord.
  c.strokeStyle = "#1d1f22"
  c.lineWidth = 2
  c.beginPath()
  c.moveTo(fx + ox * 0.35, fy + oy * 0.35)
  c.lineTo(hx + ox * 0.35, hy + oy * 0.35)
  c.stroke()
  if (truck.belt > 0.3) {
    c.strokeStyle = "#eef3f9"
    c.lineWidth = mMin(3.4, 1 + truck.belt * 0.09)
    c.setLineDash(listOf(5, 1.6, 3, 1.2))
    c.lineDashOffset = -time * 55
    c.beginPath()
    c.moveTo(fx + ox * 0.9, fy + oy * 0.9)
    c.lineTo(hx + ox * 0.9, hy + oy * 0.9)
    c.stroke()
    c.setLineDash(emptyList())
    // Off the head end it pours down into the body.
    for (k in 0 until 6) {
      val fall = (time * 2.4 + k / 6.0) % 1
      c.fillStyle = "rgba(242, 246, 251, ${1 - fall * 0.55})"
      c.beginPath()
      c.arc(hx - 2 - fall * 2 + (k % 2) * 1.5, hy + 3 + fall * 22, 1.7 - fall * 0.6, 0, PI * 2)
      c.fill()
    }
  }
  // Head pulley with its hood, and the props holding the boom up.
  c.fillStyle = "#3b3f44"
  c.beginPath()
  c.arc(hx, hy, 3, 0, PI * 2)
  c.fill()
  c.fillStyle = TRUCK_ORANGE_TOP
  c.beginPath()
  c.moveTo(hx - 5, hy - 1)
  c.quadraticCurveTo(hx, hy - 7, hx + 6, hy - 2)
  c.lineTo(hx + 5, hy + 1)
  c.closePath()
  c.fill()
  c.strokeStyle = "#2a2d31"
  c.lineWidth = 1.6
  c.beginPath()
  c.moveTo(-8, -16)
  c.lineTo(-14, -34)
  c.stroke()
  c.restore()

  // Shadow.
  val shadow = c.createRadialGradient(18, 0, 3, 18, 0, 42)
  shadow.addColorStop(0, "rgba(0, 0, 0, 0.45)")
  shadow.addColorStop(1, "rgba(0, 0, 0, 0)")
  c.fillStyle = shadow
  c.beginPath()
  c.ellipse(20, -0.5, 40, 3, 0, 0, PI * 2)
  c.fill()

  // Sprung part.
  c.save()
  c.translate(8, -7 - truck.lift)
  c.rotate(-truck.pitch)
  c.translate(-8, 7)

  // Low chassis, engine hood at the back with its exhaust.
  val body = c.createLinearGradient(0, -22, 0, -7)
  body.addColorStop(0, TRUCK_ORANGE_TOP)
  body.addColorStop(1, TRUCK_ORANGE_BOTTOM)
  c.fillStyle = body
  c.beginPath()
  c.roundRect(-16, -22, 52, 14, 2.5)
  c.fill()
  c.fillStyle = "rgba(0, 0, 0, 0.22)"
  c.fillRect(-16, -11, 52, 3)
  c.fillStyle = "#26282b"
  run { var gx = -13.0; while (gx < -3) { c.fillRect(gx, -20, 1.2, 7); gx += 2.4 } }
  val chrome = c.createLinearGradient(-11, 0, -8.5, 0)
  chrome.addColorStop(0, "#7c858e")
  chrome.addColorStop(0.5, "#e3e8ee")
  chrome.addColorStop(1, "#6a737c")
  c.fillStyle = chrome
  c.fillRect(-11, -36, 2.5, 14)

  // Glazed cab with a roof, beacon and work lights.
  c.fillStyle = "#2b2e32"
  c.beginPath()
  c.roundRect(4, -44, 20, 23, 2)
  c.fill()
  c.fillStyle = "#1a2530"
  c.fillRect(6, -41.5, 7.5, 18)
  c.fillRect(15, -41.5, 7.5, 18)
  c.fillStyle = "rgba(170, 200, 230, 0.25)"
  c.beginPath()
  c.moveTo(8, -41.5)
  c.lineTo(11, -41.5)
  c.lineTo(7.5, -30)
  c.lineTo(6, -30)
  c.closePath()
  c.fill()
  c.fillStyle = TRUCK_ORANGE_TOP
  c.fillRect(2.5, -46.5, 23, 3)
  roofDrift(c, 3, 25, -46.5, mMin(5, 0.8 + mSqrt(mMax(0, truck.cabSnow)) * 0.8))
  val sweep = (time * 1.6) % 1
  val flash = mPow(mMax(0, mCos(sweep * PI * 2)), 4)
  c.fillStyle = "rgba(255, 196, 0, ${0.65 + flash * 0.35})"
  c.beginPath()
  c.roundRect(12, -51.5, 5, 5, listOf(2.3, 2.3, 0.6, 0.6))
  c.fill()
  val beacon = c.createRadialGradient(14.5, -49, 0, 14.5, -49, 24)
  beacon.addColorStop(0, "rgba(255, 205, 40, ${0.15 + 0.5 * flash})")
  beacon.addColorStop(0.4, "rgba(255, 190, 20, ${0.12 * flash})")
  beacon.addColorStop(1, "rgba(255, 190, 20, 0)")
  c.fillStyle = beacon
  c.beginPath()
  c.arc(14.5, -49, 24, 0, PI * 2)
  c.fill()
  // Garland along the cab roof and a wreath on the hood.
  val colors = listOf("#ff4d55", "#ffc94d", "#3fd06a", "#4fc3f7")
  for (k in 0..6) {
    val lit = (mSin(time * 4 + k * 1.3) + 1) / 2.0
    c.fillStyle = colors[k % colors.size]
    c.globalAlpha = 0.4 + lit * 0.6
    c.beginPath()
    c.arc(3.5 + k * 3.5, -43 + mSin((k / 6.0) * PI) * 1.2, 1, 0, PI * 2)
    c.fill()
  }
  c.globalAlpha = 1
  c.strokeStyle = "#1c6e35"
  c.lineWidth = 1.8
  c.beginPath()
  c.arc(30, -15.5, 3, 0, PI * 2)
  c.stroke()
  c.fillStyle = "#d7263d"
  c.beginPath()
  c.ellipse(29, -12.6, 1.1, 0.7, -0.4, 0, PI * 2)
  c.ellipse(31, -12.6, 1.1, 0.7, 0.4, 0, PI * 2)
  c.fill()
  // Headlight and its beam.
  c.fillStyle = "#fff6c8"
  c.fillRect(35, -20, 1.6, 3)
  val beam = c.createLinearGradient(37, 0, 100, 0)
  beam.addColorStop(0, "rgba(255, 246, 200, 0.26)")
  beam.addColorStop(1, "rgba(255, 246, 200, 0)")
  c.fillStyle = beam
  c.beginPath()
  c.moveTo(37, -19)
  c.lineTo(100, -27)
  c.lineTo(100, -2)
  c.closePath()
  c.fill()
  c.restore()

  // The feeder apron: a wide steel plate sloping to the ground in front,
  // snow lying on it while the conveyor catches up.
  val steel = c.createLinearGradient(34, -12, 54, 0)
  steel.addColorStop(0, "#7f8994")
  steel.addColorStop(0.5, "#dfe5ec")
  steel.addColorStop(1, "#8a949f")
  c.fillStyle = steel
  c.beginPath()
  c.moveTo(33, -12)
  c.lineTo(38, -12)
  c.lineTo(54, 0)
  c.lineTo(33, 0)
  c.closePath()
  c.fill()
  c.fillStyle = "#3a4047"
  c.fillRect(50, -1.4, 4.5, 1.4)
  if (truck.hopper > 0.5) {
    roofDrift(c, 37, 50, -3, mMin(9, 1 + truck.hopper * 0.2))
  }
  // The two gathering arms: each sweeps forward low over the apron, claws
  // the snow back and lifts away, out of step with the other.
  for (k in 0 until 2) {
    val phase = time * 4.2 + k * PI
    val tipX = 46 + mCos(phase) * 6
    val tipY = -6 + mSin(phase) * 3.4
    val elbowX = 40 + mCos(phase) * 2
    val elbowY = -11 + mSin(phase) * 1.2
    c.strokeStyle = if (k == 0) "#ffb000" else "#b57a00"
    c.lineWidth = if (k == 0) 2 else 1.6
    c.lineCap = "round"
    c.beginPath()
    c.moveTo(37, -10)
    c.lineTo(elbowX, elbowY)
    c.lineTo(tipX, tipY)
    c.lineTo(tipX - 1.8, tipY + 2)
    c.stroke()
  }
  c.lineCap = "butt"

  // Wheels.
  for (wx in listOf(-6, 24)) {
    drawWheel(c, wx, -7, truck.wheel * (8.5 / 7.0))
  }
}

/** The pair: the dump truck behind, the loader in front, the boom between. */
fun drawConvoy(c: Ctx, truck: TruckState, time: Double) {
  c.save()
  c.translate(DUMP_TRUCK_AT, 0)
  drawDumpTruck(c, truck.copy(pitch = truck.pitch * 0.4, lift = truck.lift * 0.6), time)
  c.restore()
  drawLoader(c, truck, time)
}


