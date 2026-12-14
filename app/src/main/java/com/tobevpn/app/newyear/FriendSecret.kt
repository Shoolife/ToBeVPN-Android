package com.tobevpn.app.newyear

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.layout
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tobevpn.app.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

/**
 * A secret for our own: the "ToBeVPN" title on Home, tapped on one of these
 * accounts (by Telegram ID), opens a little greeting meant for them alone, a
 * few scenes one after another. Everyone else's title is just a title.
 */
data class FriendSecret(
    val telegramId: Long,
    val scenes: List<Scene>,
) {
    /** One scene of the greeting. */
    sealed interface Scene {
        /** [question], Да goes on, Нет closes. */
        data class Ask(val question: String) : Scene

        /** [question] with [answers], any of them goes on. */
        data class AskAny(val question: String, val answers: List<String>) : Scene

        /** [question], Да / Нет: Нет turns over into Да, and either goes on. */
        data class AskNoTurnsYes(val question: String) : Scene

        /** Cards saying [fronts]; one tapped, all turn over to [back]; then [cheer] and [wish] spring in. */
        data class TurnCards(
            val question: String,
            val fronts: List<String>,
            val back: String,
            val cheer: String? = null,
            val wish: String? = null,
        ) : Scene

        /** Every answer the same [answer]; tapped, [wish] springs in. */
        data class SameAnswers(val question: String, val answer: String, val wish: String) : Scene

        /** Words drawn out slowly, as a sigh, then on. */
        data class Sigh(val text: String) : Scene

        /** Words springing in, held a moment, then on. */
        data class Say(val text: String) : Scene

        /** Big gold words springing in (as the last scene, they stay). */
        data class Cheer(val text: String) : Scene

        /** A photo card dropping in; on after [holdMs] (or a tap), or it stays if null. */
        data class Photo(val card: PhotoCard, val holdMs: Long? = null) : Scene
    }

    /** A white card with a photo and its caption, as the pages it came from. */
    data class PhotoCard(
        @DrawableRes val photo: Int,
        /** The photo's width / height. */
        val aspect: Float,
        /** A red "breaking news" line over the photo, if any. */
        val alert: String? = null,
        val captionTop: String? = null,
        val captionBig: String,
        val captionBigSize: Int,
        /** The end of [captionBig] shining gold, if any. */
        val shine: String? = null,
        /** The card's lean once it lands (degrees; it drops in from further). */
        val lean: Float,
        /** The big caption tips over and settles crooked (else it just rises in). */
        val flop: Boolean = false,
        /** Where glasses clink in the photo (fractions of it): rays and «дзынь!» there. */
        val clink: Offset? = null,
        /** The photo slowly leaning in to the viewer and back, as if peering. */
        val peer: Boolean = false,
        /** The end of [captionBig] in orange, rocking (a «?»). */
        val rockingTail: String? = null,
        /** The end of [captionTop] paler (an aside). */
        val captionTopAside: String? = null,
        /** A label stuck on the photo, an arrow from it. */
        val tag: Tag? = null,
    )

    /**
     * A label on the photo: its bottom right corner just left of [at]
     * (fractions of the photo); the arrow (fractions too) a curve from
     * [arrow] 0 through 1, 2 to 3, its head 4–5–6.
     */
    data class Tag(val text: String, val small: String?, val at: Offset, val arrow: List<Offset>)

    companion object {
        /**
         * Whose greetings there are: [FriendSecrets] (app/src/friends, kept out
         * of the public repository: their photos, names and Telegram IDs; the
         * CI build decrypts it from secrets/friends.tar.gz.gpg). Without it, a
         * stub with none: the title just sends up the fireworks.
         */
        private val ALL: List<FriendSecret> get() = FriendSecrets.ALL

        /** The arrow in its page's own units (a 100 × 133.3 box), as fractions. */
        internal fun pageArrow(vararg xy: Float): List<Offset> = xy.toList().chunked(2).map { (x, y) -> Offset(x / 100f, y / 133.3f) }

        /** Whether the title opens anything for this account (any, in a debug build). */
        fun has(telegramId: Long?): Boolean =
            telegramId != null && (com.tobevpn.app.BuildConfig.DEBUG || ALL.any { it.telegramId == telegramId })

        private var debugTurn = 0

        /**
         * The one to open: theirs, or none (fireworks instead). A debug build,
         * for anyone else, goes round them all and then the fireworks.
         */
        fun forOpening(telegramId: Long?): FriendSecret? =
            ALL.firstOrNull { it.telegramId == telegramId }
                ?: if (com.tobevpn.app.BuildConfig.DEBUG && telegramId != null) ALL.getOrNull(debugTurn++ % (ALL.size + 1)) else null
    }
}

/** The greeting over the whole screen: fades in, Back or the cross closes it. */
@Composable
fun FriendSecretOverlay(friend: FriendSecret?, visible: Boolean, onDismiss: () -> Unit) {
    androidx.activity.compose.BackHandler(enabled = visible, onBack = onDismiss)
    AnimatedVisibility(
        visible = visible && friend != null,
        enter = fadeIn(tween(350)) + scaleIn(tween(400, easing = FastOutSlowInEasing), initialScale = 0.96f),
        exit = fadeOut(tween(300)) + scaleOut(tween(300, easing = FastOutSlowInEasing), targetScale = 0.97f),
    ) {
        val closing = transition.targetState != androidx.compose.animation.EnterExitState.Visible
        if (friend != null) FriendSecretContent(friend, closing, onDismiss)
    }
}

private val Gold = Color(0xFFF2C14E)

@Composable
private fun FriendSecretContent(friend: FriendSecret, closing: Boolean, onDismiss: () -> Unit) {
    com.tobevpn.app.presentation.theme.OverDarkBars()
    // Merry music under it all (our own «We Wish You a Merry Christmas»),
    // muted by the button beside the cross, fading as it closes.
    val music = rememberSummaryMusic(R.raw.friend_secret_music)
    LaunchedEffect(closing) { if (closing) music?.fadeOut() }
    var index by remember { mutableIntStateOf(0) }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF1B2A44), Color(0xFF0D1526), Color(0xFF070B14))))
            // Taps here do not reach the screen under it.
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {},
        contentAlignment = Alignment.Center,
    ) {
        FallingSnow(Modifier.fillMaxSize())
        val largeTablet = com.tobevpn.app.presentation.theme.isLargeTabletLayout()
        Crossfade(targetState = index, animationSpec = tween(500), label = "friendScene") { i ->
            val next = { if (index == i && i < friend.scenes.lastIndex) index = i + 1 }
            Box(Modifier.fillMaxSize().padding(horizontal = 24.dp), contentAlignment = Alignment.Center) {
                val scene = friend.scenes[i]
                // Large tablets: the questions, answers and cards drawn larger
                // (the photo cards have their own size limits and stay as they are).
                val base = androidx.compose.ui.platform.LocalDensity.current
                val grow = if (largeTablet && scene !is FriendSecret.Scene.Photo) TABLET_SCENE_SCALE else 1f
                androidx.compose.runtime.CompositionLocalProvider(
                    androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(base.density * grow, base.fontScale),
                ) {
                when (val s = scene) {
                    is FriendSecret.Scene.Ask -> AskScene(s.question, onYes = next, onNo = onDismiss)
                    is FriendSecret.Scene.AskAny -> AskAnyScene(s, onDone = next)
                    is FriendSecret.Scene.Say -> SayScene(s.text, onDone = next)
                    is FriendSecret.Scene.AskNoTurnsYes -> NoTurnsYesScene(s.question, onDone = next)
                    is FriendSecret.Scene.TurnCards -> TurnCardsScene(s, onDone = next)
                    is FriendSecret.Scene.SameAnswers -> SameAnswersScene(s, onDone = next)
                    is FriendSecret.Scene.Sigh -> SighScene(s.text, onDone = next)
                    is FriendSecret.Scene.Cheer -> CheerScene(s.text)
                    is FriendSecret.Scene.Photo -> PhotoScene(s, onDone = next)
                }
                }
            }
        }
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(8.dp),
        ) {
            if (music != null) {
                IconButton(onClick = { music.toggle() }) {
                    Icon(
                        if (music.muted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.8f),
                    )
                }
            }
            IconButton(onClick = onDismiss) {
                Icon(Icons.Filled.Close, contentDescription = null, tint = Color.White.copy(alpha = 0.8f))
            }
        }
    }
}

/** How much larger the question scenes are on a large tablet. */
private const val TABLET_SCENE_SCALE = 1.45f

/** Time from the first frame, in seconds (not the frame clock, which starts anywhere). */
@Composable
private fun rememberSeconds(): () -> Float {
    var t by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        val start = withFrameMillis { it }
        while (true) withFrameMillis { t = (it - start) / 1000f }
    }
    return { t }
}

@Composable
private fun Question(text: String) {
    Text(text, color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, lineHeight = 36.sp)
}

@Composable
private fun AskScene(question: String, onYes: () -> Unit, onNo: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Question(question)
        Spacer(Modifier.height(32.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            SecretButton("Да", primary = true, onClick = onYes)
            SecretButton("Нет", primary = false, onClick = onNo)
        }
    }
}

@Composable
private fun SecretButton(text: String, primary: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .width(120.dp)
            .height(50.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (primary) Color(0xFF26C6DA) else Color.White.copy(alpha = 0.12f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = if (primary) Color(0xFF06222A) else Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun AskAnyScene(s: FriendSecret.Scene.AskAny, onDone: () -> Unit) {
    var answered by remember { mutableStateOf(false) }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Question(s.question)
        Spacer(Modifier.height(32.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            s.answers.forEachIndexed { i, a ->
                SecretButton(a, primary = i == 0) {
                    if (answered) return@SecretButton
                    answered = true
                    onDone()
                }
            }
        }
    }
}

/** Words springing in, a beat, then on. */
@Composable
private fun SayScene(text: String, onDone: () -> Unit) {
    val k = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(200)
        k.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessLow))
        delay(1_300)
        onDone()
    }
    SpringWords(text, k.value, size = 40)
}

/** Gold words springing in, tilted a little. */
@Composable
private fun SpringWords(text: String, k: Float, size: Int = 34) {
    Text(
        text,
        color = Gold,
        fontSize = size.sp,
        fontWeight = FontWeight.Black,
        textAlign = TextAlign.Center,
        modifier = Modifier.graphicsLayer {
            alpha = k.coerceIn(0f, 1f)
            scaleX = 0.4f + 0.6f * k
            scaleY = 0.4f + 0.6f * k
            rotationZ = -4f * k
        },
    )
}

/** Cards saying the fronts; one tapped, all turn over to the name. */
@Composable
private fun TurnCardsScene(s: FriendSecret.Scene.TurnCards, onDone: () -> Unit) {
    val scope = rememberCoroutineScope()
    val flips = remember { List(s.fronts.size) { Animatable(0f) } }
    val cheer = remember { Animatable(0f) }
    val wish = remember { Animatable(0f) }
    var turned by remember { mutableStateOf(false) }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Question(s.question)
        Spacer(Modifier.height(32.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            s.fronts.forEachIndexed { i, front ->
                FlipCard(
                    front = front,
                    back = s.back,
                    turn = flips[i].value,
                    onClick = {
                        if (turned) return@FlipCard
                        turned = true
                        scope.launch {
                            // The tapped one first, the others just after.
                            launch { flips[i].animateTo(1f, tween(650, easing = FastOutSlowInEasing)) }
                            for (j in flips.indices) if (j != i) {
                                delay(180)
                                launch { flips[j].animateTo(1f, tween(650, easing = FastOutSlowInEasing)) }
                            }
                            delay(700)
                            if (s.cheer != null) cheer.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessLow))
                            if (s.wish != null) {
                                delay(250)
                                wish.animateTo(1f, tween(600))
                            }
                            delay(if (s.cheer != null || s.wish != null) 1_800 else 1_300)
                            onDone()
                        }
                    },
                )
            }
        }
        if (s.cheer != null || s.wish != null) {
            Spacer(Modifier.height(36.dp))
            Box(Modifier.height(110.dp), contentAlignment = Alignment.TopCenter) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (s.cheer != null) SpringWords(s.cheer, cheer.value)
                    Spacer(Modifier.height(10.dp))
                    if (s.wish != null) {
                        Text(
                            s.wish,
                            color = Color.White,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.graphicsLayer {
                                alpha = wish.value
                                translationY = (1f - wish.value) * 24f * density
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FlipCard(front: String, back: String, turn: Float, onClick: () -> Unit) {
    val showBack = turn >= 0.5f
    Box(
        modifier = Modifier
            .width(140.dp)
            .height(180.dp)
            .graphicsLayer {
                rotationY = turn * 180f
                cameraDistance = 14f * density
            }
            .shadow(10.dp, RoundedCornerShape(18.dp))
            .clip(RoundedCornerShape(18.dp))
            .background(
                if (showBack) Brush.linearGradient(listOf(Color(0xFFFFE08A), Gold, Color(0xFFD9A030)))
                else Brush.linearGradient(listOf(Color(0xFF2A4A7A), Color(0xFF16305A))),
            )
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            if (showBack) back else front,
            color = if (showBack) Color(0xFF3A2405) else Color.White,
            fontSize = if ((if (showBack) back else front).length > 6) 20.sp else 26.sp,
            fontWeight = FontWeight.Black,
            maxLines = 1,
            // The back is seen through the turn: unmirrored.
            modifier = Modifier.graphicsLayer { if (showBack) scaleX = -1f },
        )
    }
}

/** Да / Нет: Нет turns over, and on its back is Да too; either goes on. */
@Composable
private fun NoTurnsYesScene(question: String, onDone: () -> Unit) {
    val scope = rememberCoroutineScope()
    val turn = remember { Animatable(0f) }
    var answered by remember { mutableStateOf(false) }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Question(question)
        Spacer(Modifier.height(32.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            SecretButton("Да", primary = true) {
                if (answered) return@SecretButton
                answered = true
                onDone()
            }
            val back = turn.value >= 0.5f
            Box(Modifier.graphicsLayer {
                rotationY = turn.value * 180f
                cameraDistance = 14f * density
            }) {
                Box(Modifier.graphicsLayer { if (back) scaleX = -1f }) {
                    SecretButton(if (back) "Да" else "Нет", primary = back) {
                        if (answered) return@SecretButton
                        answered = true
                        scope.launch {
                            turn.animateTo(1f, tween(600, easing = FastOutSlowInEasing))
                            delay(500)
                            onDone()
                        }
                    }
                }
            }
        }
    }
}

/** Every answer the same; tapped, they bounce and the wish springs in. */
@Composable
private fun SameAnswersScene(s: FriendSecret.Scene.SameAnswers, onDone: () -> Unit) {
    val scope = rememberCoroutineScope()
    val wish = remember { Animatable(0f) }
    val bounce = remember { Animatable(1f) }
    var answered by remember { mutableStateOf(false) }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Question(s.question)
        Spacer(Modifier.height(32.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.graphicsLayer { scaleX = bounce.value; scaleY = bounce.value },
        ) {
            repeat(2) {
                SecretButton(s.answer, primary = true) {
                    if (answered) return@SecretButton
                    answered = true
                    scope.launch {
                        launch {
                            bounce.animateTo(1.12f, tween(140))
                            bounce.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessMediumLow))
                        }
                        delay(200)
                        wish.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessLow))
                        delay(1_800)
                        onDone()
                    }
                }
            }
        }
        Spacer(Modifier.height(36.dp))
        Box(Modifier.height(80.dp), contentAlignment = Alignment.TopCenter) {
            SpringWords(s.wish, wish.value)
        }
    }
}

/**
 * «Ладноо…»: the letters come one by one, the drawn-out ones slower, the dots
 * slowest; the word sinking a little as it goes (a sigh); then on.
 */
@Composable
private fun SighScene(text: String, onDone: () -> Unit) {
    var shown by remember { mutableIntStateOf(0) }
    val sink = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(250)
        for (i in text.indices) {
            // The same letter again, or a dot, takes longer.
            val slow = i > 0 && (text[i] == text[i - 1] || text[i] == '…' || text[i] == '.')
            delay(if (slow) 380 else 110)
            shown = i + 1
        }
        launch { sink.animateTo(1f, tween(900, easing = FastOutSlowInEasing)) }
        delay(1_300)
        onDone()
    }
    Text(
        buildAnnotatedString {
            append(text.take(shown))
            // The rest kept in place, unseen, so the word does not shift as it grows.
            withStyle(SpanStyle(color = Color.Transparent)) { append(text.drop(shown)) }
        },
        color = Color.White,
        fontSize = 46.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.graphicsLayer {
            translationY = sink.value * 10f * density
            alpha = 1f - 0.25f * sink.value
            rotationZ = -2f * sink.value
        },
    )
}

/** The last words, springing in and staying, a soft glow breathing behind them. */
@Composable
private fun CheerScene(text: String) {
    val k = remember { Animatable(0f) }
    val t = rememberSeconds()
    LaunchedEffect(Unit) {
        delay(150)
        k.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessLow))
    }
    Box(contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(320.dp)) {
            val breathe = 0.85f + 0.15f * kotlin.math.sin(t() * 2f)
            drawCircle(
                Brush.radialGradient(listOf(Gold.copy(alpha = 0.28f * k.value.coerceIn(0f, 1f)), Color.Transparent)),
                radius = size.minDimension / 2 * breathe,
            )
        }
        SpringWords(text, k.value, size = 42)
    }
}

/** The photo as a card dropping in, its caption coming after; on after a while or a tap. */
@Composable
private fun PhotoScene(s: FriendSecret.Scene.Photo, onDone: () -> Unit) {
    val card = s.card
    val drop = remember { Animatable(0f) }
    val caption = remember { Animatable(0f) }
    val t = rememberSeconds()
    LaunchedEffect(Unit) {
        launch { drop.animateTo(1f, tween(900, easing = CubicBezierEasing(0.2f, 0.9f, 0.25f, 1.15f))) }
        delay(900)
        caption.animateTo(1f, tween(if (card.flop) 1100 else 1000, easing = LinearOutSlowInEasing))
        if (s.holdMs != null) {
            delay((s.holdMs - 1_900).coerceAtLeast(0))
            onDone()
        }
    }
    val d = drop.value
    Column(
        modifier = Modifier
            .widthIn(max = if (card.aspect > 1f) 620.dp else 460.dp)
            .fillMaxWidth()
            .graphicsLayer {
                alpha = d.coerceIn(0f, 1f)
                translationY = (1f - d) * -30f * density
                val from = 5f * kotlin.math.sign(card.lean)
                rotationZ = from + (card.lean - from) * d
            }
            .shadow(24.dp, RoundedCornerShape(22.dp))
            .clip(RoundedCornerShape(22.dp))
            .background(Color.White)
            .then(
                if (s.holdMs != null) {
                    Modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                        if (caption.value >= 1f) onDone()
                    }
                } else {
                    Modifier
                },
            )
            .padding(start = 12.dp, end = 12.dp, top = if (card.alert != null) 16.dp else 12.dp, bottom = 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (card.alert != null) {
            AlertLine(card.alert, t)
            Spacer(Modifier.height(12.dp))
        }
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(card.aspect),
        ) {
            Image(
                painter = painterResource(card.photo),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .matchParentSize()
                    .clip(RoundedCornerShape(14.dp))
                    .then(
                        if (card.peer) {
                            Modifier.graphicsLayer {
                                // 7 s each way, eased, from a second in.
                                val c = ((t() - 1f).coerceAtLeast(0f) / 7f)
                                val leg = c % 1f
                                val x = if (c.toInt() % 2 == 0) leg else 1f - leg
                                val e = x * x * (3f - 2f * x)
                                scaleX = 1f + 0.09f * e
                                scaleY = 1f + 0.09f * e
                                transformOrigin = TransformOrigin(0.52f, 0.45f)
                            }
                        } else {
                            Modifier
                        },
                    ),
            )
            if (card.tag != null) PhotoTag(card.tag, t, Modifier.matchParentSize())
            if (card.clink != null) Clink(card.clink, t, Modifier.matchParentSize())
        }
        Spacer(Modifier.height(if (card.captionTop != null) 16.dp else 18.dp))
        if (card.captionTop != null) {
            val aside = card.captionTopAside?.takeIf { card.captionTop.endsWith(it) }
            Text(
                buildAnnotatedString {
                    if (aside == null) {
                        append(card.captionTop)
                    } else {
                        append(card.captionTop.dropLast(aside.length))
                        withStyle(SpanStyle(color = Color(0xFF8A93A6))) { append(aside) }
                    }
                },
                color = Color(0xFF4A5468),
                fontSize = if (card.flop) 22.sp else 19.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                lineHeight = 24.sp,
            )
            Spacer(Modifier.height(4.dp))
        }
        val f = caption.value
        if (card.flop) {
            // «Я всё.»: in, tipping over and settling crooked.
            val tilt = when {
                f < 0.55f -> -7f * (f / 0.55f)
                f < 0.75f -> -7f + 3f * ((f - 0.55f) / 0.2f)
                else -> -4f - 1f * ((f - 0.75f) / 0.25f)
            }
            Text(
                card.captionBig,
                color = Color(0xFF121826),
                fontSize = card.captionBigSize.sp,
                fontWeight = FontWeight.Black,
                modifier = Modifier.graphicsLayer {
                    alpha = (f / 0.55f).coerceIn(0f, 1f)
                    rotationZ = tilt
                    translationY = if (f < 0.55f) (1f - f / 0.55f) * -8f * density else 0f
                    transformOrigin = TransformOrigin(0.5f, 0.85f)
                },
            )
        } else {
            val shine = card.shine?.takeIf { card.captionBig.endsWith(it) }
            val rocking = card.rockingTail?.takeIf { card.captionBig.endsWith(it) }
            val inline = if (rocking == null) emptyMap() else mapOf(
                "tail" to androidx.compose.foundation.text.InlineTextContent(
                    androidx.compose.ui.text.Placeholder(
                        width = (card.captionBigSize * 0.6f * rocking.length).sp,
                        height = (card.captionBigSize * 1.08f).sp,
                        placeholderVerticalAlign = androidx.compose.ui.text.PlaceholderVerticalAlign.TextCenter,
                    ),
                ) {
                    Text(
                        rocking,
                        color = Color(0xFFE8742C),
                        fontSize = card.captionBigSize.sp,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier.graphicsLayer {
                            // A puzzled rock every 2.4 s, from 1.8 s in.
                            val k = ((t() - 1.8f).coerceAtLeast(0f) % 2.4f) / 2.4f
                            rotationZ = when {
                                t() < 1.8f -> 0f
                                k < 0.25f -> 14f * (k / 0.25f)
                                k < 0.5f -> 14f - 22f * ((k - 0.25f) / 0.25f)
                                k < 0.7f -> -8f + 8f * ((k - 0.5f) / 0.2f)
                                else -> 0f
                            }
                            transformOrigin = TransformOrigin(0.5f, 0.9f)
                        },
                    )
                },
            )
            Text(
                buildAnnotatedString {
                    if (rocking != null) {
                        append(card.captionBig.dropLast(rocking.length))
                        appendInlineContent("tail", rocking)
                    } else if (shine == null) {
                        append(card.captionBig)
                    } else {
                        append(card.captionBig.dropLast(shine.length))
                        // Gold, a light running over it every few seconds.
                        val cycle = ((t() - 1.6f).coerceAtLeast(0f) % 3.2f) / 3.2f
                        val run = (cycle / 0.6f).coerceIn(0f, 1f)
                        val w = 600f
                        val x = w * (1f - 2f * run)
                        withStyle(
                            SpanStyle(
                                brush = Brush.linearGradient(
                                    0f to Color(0xFFB8860B),
                                    0.3f to Color(0xFFE6B422),
                                    0.45f to Color(0xFFFFF3B0),
                                    0.6f to Color(0xFFE6B422),
                                    1f to Color(0xFFB8860B),
                                    start = Offset(x, 0f),
                                    end = Offset(x + w, 0f),
                                ),
                            ),
                        ) { append(shine) }
                    }
                },
                color = Color(0xFF121826),
                fontSize = card.captionBigSize.sp,
                lineHeight = (card.captionBigSize * 1.08f).sp,
                fontWeight = FontWeight.Black,
                textAlign = TextAlign.Center,
                inlineContent = inline,
                modifier = Modifier.graphicsLayer {
                    alpha = f
                    translationY = (1f - f) * 10f * density
                },
            )
        }
    }
}

/** Light rays and «дзынь!» where the glasses meet, every 1.6 s. */
@Composable
private fun Clink(at: Offset, t: () -> Float, modifier: Modifier) {
    val now = t()
    val k = ((now - 1f).coerceAtLeast(0f) % 1.6f) / 1.6f
    val on = now >= 1f
    val rays = if (!on) 0f else when {
        k < 0.12f -> k / 0.12f
        k < 0.45f -> 1f - (k - 0.12f) / 0.33f
        else -> 0f
    }
    val word = if (!on) 0f else when {
        k < 0.12f -> k / 0.12f
        k < 0.45f -> 1f
        k < 0.65f -> 1f - (k - 0.45f) / 0.2f
        else -> 0f
    }
    BoxWithConstraints(modifier) {
        Canvas(Modifier.matchParentSize()) {
            if (rays <= 0f) return@Canvas
            val p = Offset(size.width * at.x, size.height * at.y)
            for (a in floatArrayOf(-60f, -20f, 20f, 60f)) {
                rotate(a, pivot = p) {
                    val top = p + Offset(-2f * density, -26f * density)
                    drawRoundRect(
                        Color(0xFFFFE68C).copy(alpha = 0.45f * rays),
                        topLeft = top - Offset(3f * density, 3f * density),
                        size = Size(10f * density, 18f * density),
                        cornerRadius = CornerRadius(5f * density),
                    )
                    drawRoundRect(
                        Color(0xFFFFF6C8).copy(alpha = rays),
                        topLeft = top,
                        size = Size(4f * density, 12f * density),
                        cornerRadius = CornerRadius(2f * density),
                    )
                }
            }
        }
        if (word > 0f) {
            val s = if (k < 0.12f) 0.8f + 0.25f * (k / 0.12f) else if (k < 0.45f) 1.05f - 0.05f * ((k - 0.12f) / 0.33f) else 1f
            val lift = if (k < 0.12f) 4f * (1f - k / 0.12f) else -3f * ((k - 0.12f) / 0.33f).coerceIn(0f, 1f)
            Text(
                "дзынь!",
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
                style = TextStyle(shadow = Shadow(Color.Black.copy(alpha = 0.6f), Offset(0f, 2f), 6f)),
                modifier = Modifier
                    .padding(start = maxWidth * at.x + 10.dp, top = (maxHeight * at.y - 46.dp).coerceAtLeast(0.dp))
                    .graphicsLayer {
                        alpha = word
                        scaleX = s
                        scaleY = s
                        translationY = lift * density
                    },
            )
        }
    }
}

/** A white label on the photo popping in and swaying, a white arrow from it. */
@Composable
private fun PhotoTag(tag: FriendSecret.Tag, t: () -> Float, modifier: Modifier) {
    val now = t()
    val pop = ((now - 1.1f) / 0.5f).coerceIn(0f, 1f)
    val arrow = ((now - 1.4f) / 0.4f).coerceIn(0f, 1f)
    Box(modifier) {
        Canvas(Modifier.matchParentSize()) {
            if (arrow <= 0f) return@Canvas
            fun at(i: Int) = Offset(tag.arrow[i].x * size.width, tag.arrow[i].y * size.height)
            val line = androidx.compose.ui.graphics.Path().apply {
                moveTo(at(0).x, at(0).y)
                cubicTo(at(1).x, at(1).y, at(2).x, at(2).y, at(3).x, at(3).y)
            }
            val head = androidx.compose.ui.graphics.Path().apply {
                moveTo(at(4).x, at(4).y)
                lineTo(at(5).x, at(5).y)
                lineTo(at(6).x, at(6).y)
            }
            val stroke = androidx.compose.ui.graphics.drawscope.Stroke(
                3f * density,
                cap = androidx.compose.ui.graphics.StrokeCap.Round,
                join = androidx.compose.ui.graphics.StrokeJoin.Round,
            )
            val shade = androidx.compose.ui.graphics.drawscope.Stroke(
                5f * density,
                cap = androidx.compose.ui.graphics.StrokeCap.Round,
                join = androidx.compose.ui.graphics.StrokeJoin.Round,
            )
            for (path in listOf(line, head)) {
                translate(0f, 1f * density) { drawPath(path, Color.Black.copy(alpha = 0.3f * arrow), style = shade) }
                drawPath(path, Color.White.copy(alpha = arrow), style = stroke)
            }
        }
        if (pop > 0f) {
            // Popping in with an overshoot, then swaying -6°..-2°.
            val over = 1f + 0.12f * kotlin.math.sin(pop * Math.PI.toFloat()) * (1f - pop * 0.3f)
            val sway = if (now < 1.8f) -6f else -4f - 2f * kotlin.math.cos(((now - 1.8f) / 2.8f) * 2f * Math.PI.toFloat())
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .layout { m, c ->
                        val p = m.measure(c.copy(minWidth = 0, minHeight = 0))
                        layout(c.maxWidth, c.maxHeight) {
                            p.place(
                                (c.maxWidth * tag.at.x - p.width * 0.88f).toInt(),
                                (c.maxHeight * tag.at.y - p.height).toInt(),
                            )
                        }
                    }
                    .graphicsLayer {
                        alpha = pop
                        scaleX = (0.4f + 0.6f * pop) * over
                        scaleY = (0.4f + 0.6f * pop) * over
                        rotationZ = sway
                        transformOrigin = TransformOrigin(0.5f, 1f)
                    }
                    .shadow(6.dp, RoundedCornerShape(10.dp))
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.White)
                    .padding(start = 10.dp, end = 10.dp, top = 5.dp, bottom = 6.dp),
            ) {
                Text(tag.text, color = Color(0xFF121826), fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 19.sp)
                if (tag.small != null) {
                    Text(tag.small, color = Color(0xFF6B7487), fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, lineHeight = 13.sp)
                }
            }
        }
    }
}

/** The red "breaking news" line, its dot pulsing. */
@Composable
private fun AlertLine(text: String, t: () -> Float) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFFFDECEC))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(Modifier.size(22.dp)) {
            val dot = 5.5f * density
            // The ring widening and fading, as the page's pulse.
            val k = ((t() % 1.2f) / 1.2f / 0.7f).coerceIn(0f, 1f)
            drawCircle(Color(0xFFE5352B).copy(alpha = 0.6f * (1f - k)), dot + 10f * density * k)
            drawCircle(Color(0xFFE5352B), dot)
        }
        Spacer(Modifier.width(6.dp))
        Text(text, color = Color(0xFFB3261E), fontSize = 18.sp, fontWeight = FontWeight.Bold, lineHeight = 22.sp)
    }
}

/** Light snow falling over the background. */
@Composable
private fun FallingSnow(modifier: Modifier) {
    val t = rememberSeconds()
    val flakes = remember {
        val r = Random(5)
        List(90) { floatArrayOf(r.nextFloat(), r.nextFloat(), 0.6f + r.nextFloat() * 2f, 0.03f + r.nextFloat() * 0.06f, r.nextFloat() * 6.28f, 0.35f + r.nextFloat() * 0.55f) }
    }
    Canvas(modifier) {
        val now = t()
        val margin = 8f * density
        val span = size.height + margin * 2
        for (f in flakes) {
            // Wraps above the top, out of sight, so none pops in or out.
            val y = ((f[1] + f[3] * now) % 1f) * span - margin
            val x = f[0] * size.width + kotlin.math.sin(f[4] + now * 0.7f) * 10f * density
            drawCircle(Color.White.copy(alpha = f[5]), f[2] * density, Offset(x, y))
        }
    }
}
