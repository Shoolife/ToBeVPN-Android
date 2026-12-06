package com.tobevpn.app.newyear

import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tobevpn.app.R
import com.tobevpn.app.presentation.settings.AppConfirmDialog
import kotlinx.coroutines.delay

/*
 * The smaller New Year pieces, as on the desktop app: frost on the cards,
 * the garland over the names, the countdown in the top bar and the offer
 * made on 1 December.
 */

/**
 * Frost on a card, as on a frozen window: blooms creeping in from the
 * edges and corners, a sprinkle of crystals and a thin icy rim. The
 * patterns come with the app (see FrostAtlas); a block shows the one its
 * `seed` (its place in the interface) picks, tinted for the theme, so
 * neighbours differ and nothing is worked out while scrolling. No work at
 * all while the decor is off.
 */
fun Modifier.newYearFrost(
    shape: Shape,
    seed: Int,
    dark: Boolean,
    insetX: Dp = 0.dp,
    /** Under what is drawn after it (a block's content), not over it. */
    behind: Boolean = true,
): Modifier = drawWithCache {
    // Snapshot reads: redrawn when the decor turns on or off, and once the
    // patterns are baked.
    if (!NewYear.decorOn.value) return@drawWithCache onDrawWithContent { drawContent() }
    val textures = FrostAtlas.textures.value
    val inset = insetX.toPx()
    val cardW = size.width - 2 * inset
    if (cardW <= 0f || size.height <= 0f) return@drawWithCache onDrawWithContent { drawContent() }
    val outline = shape.createOutline(Size(cardW, size.height), layoutDirection, this)
    val path = Path().apply {
        addOutline(outline)
        translate(Offset(inset, 0f))
    }
    val texture = textures?.get(Math.floorMod(seed, textures.size))
    // Light theme: white frost, as on frosted glass (blue blooms looked
    // like stains on a light card).
    val tint = ColorFilter.tint(if (dark) Color(220, 240, 255) else Color.White.copy(alpha = 0.95f))
    val rim = if (dark) Color(200, 230, 255).copy(alpha = 0.32f) else Color(150, 190, 232).copy(alpha = 0.55f)
    val rimStroke = Stroke(width = 1f * density)
    // The frost fills the card's outline as a texture (one plain draw, no
    // clip: clipping to a rounded path costs the GPU on every card).
    val frostBrush = texture?.let {
        val bitmap = it.asAndroidBitmap()
        val shader = android.graphics.BitmapShader(bitmap, android.graphics.Shader.TileMode.CLAMP, android.graphics.Shader.TileMode.CLAMP)
        shader.setLocalMatrix(android.graphics.Matrix().apply {
            setScale(cardW / bitmap.width, size.height / bitmap.height)
            postTranslate(inset, 0f)
        })
        androidx.compose.ui.graphics.ShaderBrush(shader)
    }
    onDrawWithContent {
        // Under the content: frost on the glass behind the text and the
        // switches, never washing them out.
        if (!behind) drawContent()
        if (frostBrush != null) drawPath(path, brush = frostBrush, colorFilter = tint)
        drawPath(path, color = rim, style = rimStroke)
        if (behind) drawContent()
    }
}

/**
 * The frost: soft blooms creeping in from the edges and corners with a
 * sprinkle of crystals, made ahead (scripts/make-frost-patterns.py) and
 * shipped with the app,
 * so every user sees the same ones and a block always has its own. Loaded
 * once in the background when the decor is on; kept as coverage only (8
 * bits a pixel), tinted when drawn.
 */
internal object FrostAtlas {
    private val patterns = intArrayOf(
        R.drawable.ny_frost_00, R.drawable.ny_frost_01, R.drawable.ny_frost_02, R.drawable.ny_frost_03,
        R.drawable.ny_frost_04, R.drawable.ny_frost_05, R.drawable.ny_frost_06, R.drawable.ny_frost_07,
        R.drawable.ny_frost_08, R.drawable.ny_frost_09, R.drawable.ny_frost_10, R.drawable.ny_frost_11,
        R.drawable.ny_frost_12, R.drawable.ny_frost_13, R.drawable.ny_frost_14, R.drawable.ny_frost_15,
        R.drawable.ny_frost_16, R.drawable.ny_frost_17, R.drawable.ny_frost_18, R.drawable.ny_frost_19,
    )

    val textures = androidx.compose.runtime.mutableStateOf<List<androidx.compose.ui.graphics.ImageBitmap>?>(null)
    @Volatile private var loading = false

    fun ensure(context: android.content.Context) {
        if (textures.value != null || loading) return
        loading = true
        val res = context.applicationContext.resources
        Thread({
            val loaded = patterns.map { id ->
                val picture = android.graphics.BitmapFactory.decodeResource(res, id)
                val coverage = picture.extractAlpha()
                picture.recycle()
                coverage.asImageBitmap()
            }
            android.os.Handler(android.os.Looper.getMainLooper()).post { textures.value = loaded }
        }, "frost-load").apply { isDaemon = true }.start()
    }
}

/** For blocks that are not cards (a rounded box, a Surface): by their shape. */
fun Modifier.newYearFrost(cornerRadius: Dp, seed: Int, dark: Boolean, insetX: Dp = 0.dp, behind: Boolean = true): Modifier =
    newYearFrost(RoundedCornerShape(cornerRadius), seed, dark, insetX, behind)

/** The app's theme is dark (for the frost's tint). */
@Composable
fun frostDark(): Boolean = MaterialTheme.colorScheme.background.let { (it.red + it.green + it.blue) / 3f < 0.5f }

enum class GarlandPart { TITLE, PARTNER }

/**
 * A string of lights over a name in the top bar, cut from the desktop's
 * picture of exactly this line: sized to the name's width so it hangs on
 * its letters (the title's letters span 527 of its picture's 582 px from
 * x 28; the partner's 558 of 618 from x 30).
 */
fun Modifier.newYearGarland(on: Boolean, part: GarlandPart, dark: Boolean): Modifier = composed {
    if (!on) return@composed this
    val image: ImageBitmap = ImageBitmap.imageResource(
        when (part) {
            GarlandPart.TITLE -> if (dark) R.drawable.ny_garland_title else R.drawable.ny_garland_light_title
            GarlandPart.PARTNER -> if (dark) R.drawable.ny_garland_partner else R.drawable.ny_garland_light_partner
        },
    )
    drawWithContent {
        drawContent()
        val (span, total, from, up) = when (part) {
            GarlandPart.TITLE -> floatArrayOf(527f, 582f, 28f, 0.02f)
            GarlandPart.PARTNER -> floatArrayOf(558f, 618f, 30f, 0.55f)
        }.toList().let { Quad(it[0], it[1], it[2], it[3]) }
        val textLeft = 0f
        val textWidth = size.width - textLeft
        val w = textWidth * total / span
        val h = w * image.height / image.width
        val fontSize = size.height / 1.25f
        drawImage(
            image,
            dstOffset = IntOffset((textLeft - textWidth * from / span).toInt(), (-up * fontSize).toInt()),
            dstSize = IntSize(w.toInt(), h.toInt()),
        )
    }
}

private data class Quad(val a: Float, val b: Float, val c: Float, val d: Float)

/**
 * The countdown in the top bar: days left (counting today) through
 * December, hours:minutes:seconds on the last day; opens Santa's workshop.
 */
@Composable
fun NewYearCountdown(onClick: () -> Unit) {
    var now by remember { mutableLongStateOf(NewYear.nowMillis()) }
    // The midnight it counts to, fixed: past it, it stays at 00:00:00 (the
    // chip is replaced within the second) and never jumps to next year's.
    val target = remember { NewYear.nextNewYear() }
    val left = (target - now).coerceAtLeast(0L)
    val lastDay = left <= 86_400_000L
    LaunchedEffect(lastDay) {
        while (true) {
            delay(if (lastDay) 1000 else 30_000)
            now = NewYear.nowMillis()
        }
    }
    val short = if (lastDay) {
        val s = (left / 1000).coerceAtLeast(0)
        "%02d:%02d:%02d".format(s / 3600, (s % 3600) / 60, s % 60)
    } else {
        val days = NewYear.daysToNewYear(now)
        pluralStringResource(R.plurals.newyear_days, days, days)
    }
    // A large tablet: wider, with words («До Нового года 22 дня»), not taller.
    val big = com.tobevpn.app.presentation.theme.isLargeTabletLayout()
    val label = if (big) stringResource(R.string.newyear_countdown_long, short) else short
    Row(
        modifier = Modifier
            .padding(horizontal = 8.dp)
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onClick)
            .padding(horizontal = if (big) 26.dp else 10.dp, vertical = if (big) 2.dp else 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("🎄", fontSize = 13.sp)
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(start = if (big) 8.dp else 5.dp),
            maxLines = 1,
        )
    }
}

/** From 1 December: «До Нового года … — включить новогоднее настроение?». */
@Composable
fun NewYearOfferDialog(visible: Boolean, onAccept: () -> Unit, onDismiss: () -> Unit) {
    val days = NewYear.daysToNewYear()
    AppConfirmDialog(
        visible = visible,
        title = "🎄 " + pluralStringResource(R.plurals.newyear_offer_title, days, days),
        message = stringResource(R.string.newyear_offer_text),
        confirmText = stringResource(R.string.newyear_offer_accept),
        dismissText = stringResource(R.string.newyear_offer_later),
        onConfirm = onAccept,
        onDismiss = onDismiss,
    )
}

/**
 * The top bar's title with the New Year's chip (if any) centred in the room
 * left between it and the bar's icons. The chip is measured first, so a
 * long title gives way (its partner label shortens), not the chip. The
 * bell's button has ~12 dp of padding round its glyph (and the glyph its
 * own margin): centred between the
 * name and the bell as seen, not the button's edge.
 */
@Composable
fun TitleWithBadge(
    title: @Composable () -> Unit,
    badge: @Composable () -> Unit,
    /** The window x the chip's middle should stand at (a large tablet: over the cards' column); null: between the name and the bell. */
    centerInWindow: Float? = null,
) {
    var selfLeft by remember { mutableFloatStateOf(0f) }
    androidx.compose.ui.layout.Layout(
        contents = listOf(title, badge),
        modifier = Modifier.onGloballyPositioned { selfLeft = it.positionInWindow().x },
    ) { (titles, badges), constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val b = badges.map { it.measure(loose) }
        val badgeW = b.sumOf { it.width }
        val titleMax = (constraints.maxWidth - badgeW).coerceAtLeast(0)
        val tt = titles.map { it.measure(loose.copy(maxWidth = titleMax)) }
        val titleW = tt.maxOfOrNull { it.width } ?: 0
        val height = maxOf(tt.maxOfOrNull { it.height } ?: 0, b.maxOfOrNull { it.height } ?: 0)
        val width = if (b.isEmpty()) titleW else constraints.maxWidth
        layout(width, height) {
            tt.forEach { it.placeRelative(0, (height - it.height) / 2) }
            val inset = 18.dp.roundToPx()
            val between = titleW + (width + inset - titleW - badgeW) / 2
            var x = if (centerInWindow != null) {
                // Never an empty range: with no room left the chip stands right after the name.
                val minX = titleW + 8.dp.roundToPx()
                val maxX = (width - badgeW).coerceAtLeast(minX)
                (centerInWindow - selfLeft - badgeW / 2f).toInt().coerceIn(minX, maxX)
            } else between
            b.forEach {
                it.placeRelative(x, (height - it.height) / 2)
                x += it.width
            }
        }
    }
}
