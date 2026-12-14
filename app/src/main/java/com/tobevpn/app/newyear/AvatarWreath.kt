package com.tobevpn.app.newyear

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tobevpn.app.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * The New Year wreaths for one's own avatar, opened by the snowball
 * achievement. Measured in the wreath's ring (its outer edge, the "box"):
 * [ball] the avatar's diameter (the ring's inner edge); [top], [right],
 * [bottom], [left] where the picture's edges lie off the box's, in its
 * widths (negative: outside it, for antlers, a hat, a greeting, a head).
 */
enum class AvatarWreath(
    val key: String,
    @DrawableRes val image: Int,
    @StringRes val title: Int,
    val ball: Float,
    val top: Float = 0f,
    val right: Float = 0f,
    val bottom: Float = 0f,
    val left: Float = 0f,
) {
    PINE("pine", R.drawable.ny_wreath_pine, R.string.avatar_wreath_pine, 0.596f),
    LIGHTS("lights", R.drawable.ny_wreath_lights, R.string.avatar_wreath_lights, 0.745f),
    FROST("frost", R.drawable.ny_wreath_frost, R.string.avatar_wreath_frost, 0.668f),
    RIBBON("ribbon", R.drawable.ny_wreath_ribbon, R.string.avatar_wreath_ribbon, 0.637f),
    REINDEER("reindeer", R.drawable.ny_wreath_reindeer, R.string.avatar_wreath_reindeer, 0.751f, -0.2232f, -0.1141f, -0.0537f, -0.1042f),
    TANGERINE("tangerine", R.drawable.ny_wreath_tangerine, R.string.avatar_wreath_tangerine, 0.626f, -0.0773f, -0.0282f, 0.0233f, -0.0305f),
    ELF("elf", R.drawable.ny_wreath_elf, R.string.avatar_wreath_elf, 0.774f, -0.2465f, -0.101f, -0.0076f, -0.0982f),
    SNOWMAN("snowman", R.drawable.ny_wreath_snowman, R.string.avatar_wreath_snowman, 0.712f, -0.3427f, -0.0759f, 0.0277f, -0.0445f),
    ;

    companion object {
        fun of(key: String?) = entries.firstOrNull { it.key == key }

        /** Set when the achievement is earned: the picker opens (after its card). */
        val openPicker = mutableStateOf(false)

        /** The picker is open (it is drawn by [WreathPickerHost], over the whole screen). */
        val pickerShown = mutableStateOf(false)
    }
}

/** The photo in a wreath, in its usual width: hardly smaller. */
private const val PHOTO_SCALE = 0.95f

/**
 * The wreath's width (in the avatar's) so that the middle of its ring lies
 * on the photo's edge: half of the ring over the photo, half outside it.
 */
private fun wreathSize(w: AvatarWreath) = 2f * PHOTO_SCALE / (1f + w.ball)

/** The avatar in its wreath (if one is chosen); a tap picks the wreath. */
@Composable
internal fun WreathedAvatar(size: Dp, content: @Composable () -> Unit) {
    val wreath = AvatarWreath.of(NewYear.avatarWreath.collectAsStateWithLifecycle().value)
    val autoOpen by AvatarWreath.openPicker
    LaunchedEffect(autoOpen) {
        if (autoOpen) {
            // The achievement's card first.
            delay(1_800)
            AvatarWreath.openPicker.value = false
            AvatarWreath.pickerShown.value = true
        }
    }
    // Room above and below for what the wreath has past the avatar (antlers,
    // a hat, a head): the block grows to hold it, smoothly as wreaths change.
    val (above, below) = wreathOverhang(size, wreath)
    val roomAbove by androidx.compose.animation.core.animateDpAsState(above, androidx.compose.animation.core.tween(350), label = "wreathAbove")
    val roomBelow by androidx.compose.animation.core.animateDpAsState(below, androidx.compose.animation.core.tween(350), label = "wreathBelow")
    Box(
        modifier = Modifier
            .padding(top = roomAbove, bottom = roomBelow)
            .size(size)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { AvatarWreath.pickerShown.value = true },
        contentAlignment = Alignment.Center,
    ) {
        WreathFrame(size, wreath, content)
    }
}

/** How far [wreath]'s picture reaches above and below the avatar [size] across. */
private fun wreathOverhang(size: Dp, wreath: AvatarWreath?): Pair<Dp, Dp> {
    if (wreath == null) return 0.dp to 0.dp
    val box = size * wreathSize(wreath)
    val top = box / 2 - box * wreath.top // above the avatar's middle
    val bottom = box / 2 - box * wreath.bottom // below it
    return maxOf(0.dp, top - size / 2) to maxOf(0.dp, bottom - size / 2)
}

/** [content] (drawn [size] across) shrunk into [wreath]'s ring, the wreath over it; as is without one. */
@Composable
private fun WreathFrame(size: Dp, wreath: AvatarWreath?, content: @Composable () -> Unit) {
    if (wreath == null) {
        content()
        return
    }
    // The ring's box round the photo; the picture placed off it as measured.
    val box = size * wreathSize(wreath)
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Box(Modifier.size(size).graphicsLayer { scaleX = PHOTO_SCALE; scaleY = PHOTO_SCALE }, contentAlignment = Alignment.Center) {
            content()
        }
        Image(
            painter = painterResource(wreath.image),
            contentDescription = null,
            contentScale = androidx.compose.ui.layout.ContentScale.FillBounds,
            modifier = Modifier
                .requiredSize(
                    width = box * (1f - wreath.left - wreath.right),
                    height = box * (1f - wreath.top - wreath.bottom),
                )
                .offset(
                    x = box * (wreath.left - wreath.right) / 2f,
                    y = box * (wreath.top - wreath.bottom) / 2f,
                ),
        )
    }
}

/**
 * The wreath picker, over the whole screen it is placed in (Settings): the
 * same sheet as the subscription's on Home, drawn in the screen, sliding in
 * and out slowly and evenly over a fading scrim. A pick keeps it open (to try
 * them on); the cross, a swipe down, the scrim or Back slides it away.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun WreathPickerHost() {
    val shown by AvatarWreath.pickerShown
    if (!shown) return
    val current = AvatarWreath.of(NewYear.avatarWreath.collectAsStateWithLifecycle().value)
    val sheetState = com.tobevpn.app.presentation.components.rememberInLayoutSheetState()
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val onDismiss = { AvatarWreath.pickerShown.value = false }
    com.tobevpn.app.presentation.components.InLayoutBottomSheet(
        state = sheetState,
        onDismiss = onDismiss,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        containerColor = if (com.tobevpn.app.presentation.theme.LocalAppDarkTheme.current) {
            androidx.compose.material3.BottomSheetDefaults.ContainerColor
        } else {
            Color.White
        },
    ) {
        Box(Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(start = 16.dp, end = 16.dp, top = 22.dp, bottom = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    stringResource(R.string.avatar_wreath_title),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(18.dp))
                // None, then the wreaths: five to a row.
                val options = listOf<AvatarWreath?>(null) + AvatarWreath.entries
                for (row in options.chunked(5)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        for (w in row) {
                            WreathTile(w?.title ?: R.string.avatar_wreath_none, selected = current == w, onClick = { NewYear.setAvatarWreath(w?.key) }) {
                                if (w == null) {
                                    Icon(
                                        Icons.Filled.Block,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(26.dp),
                                    )
                                } else {
                                    WreathFrame(30.dp, w) {
                                        Box(
                                            Modifier
                                                .size(30.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f)),
                                        )
                                    }
                                }
                            }
                        }
                        // Keep the last row's tiles in the same columns.
                        repeat(5 - row.size) { Spacer(Modifier.size(62.dp)) }
                    }
                }
            }
            androidx.compose.material3.IconButton(
                onClick = { scope.launch { sheetState.hide(); onDismiss() } },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 6.dp, end = 6.dp),
            ) {
                Icon(
                    Icons.Filled.Close,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun WreathTile(@StringRes title: Int, selected: Boolean, onClick: () -> Unit, preview: @Composable () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(62.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = if (selected) 0.12f else 0.04f))
                .border(
                    if (selected) 2.dp else 1.dp,
                    if (selected) Color(0xFF26C6DA) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f),
                    RoundedCornerShape(16.dp),
                )
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            preview()
        }
        Spacer(Modifier.height(6.dp))
        Text(
            stringResource(title),
            fontSize = 12.sp,
            color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}
