package com.tobevpn.app.newyear

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.CardColors
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CardElevation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.currentCompositeKeyHash
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.foundation.background

/*
 * Material's Card, frosted in the New Year decor (as every card on the
 * desktop is): the app's screens import this one instead. Without the
 * decor it is exactly Material's. Each card's frost is its own, seeded by
 * where it is in the interface (in a list, by its item).
 */

/**
 * What a card in a list stands for (a server's key): its frost follows it,
 * always the same, wherever the list puts it. Lists reuse their rows, so a
 * card's place in the interface is not steady there.
 */
val LocalFrostKey = androidx.compose.runtime.staticCompositionLocalOf<Any?> { null }

@Composable
private fun frostSeed(): Int = LocalFrostKey.current?.hashCode() ?: currentCompositeKeyHash

@Composable
fun Card(
    modifier: Modifier = Modifier,
    shape: Shape = CardDefaults.shape,
    colors: CardColors = CardDefaults.cardColors(),
    elevation: CardElevation = CardDefaults.cardElevation(),
    border: BorderStroke? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val pattern = frostSeed()
    androidx.compose.material3.Card(
        modifier = modifier.frostedFace(shape, colors.containerColor, pattern),
        shape = shape,
        colors = colors.copy(containerColor = androidx.compose.ui.graphics.Color.Transparent),
        elevation = elevation,
        border = border,
        content = content,
    )
}

@Composable
fun Card(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = CardDefaults.shape,
    colors: CardColors = CardDefaults.cardColors(),
    elevation: CardElevation = CardDefaults.cardElevation(),
    border: BorderStroke? = null,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val pattern = frostSeed()
    androidx.compose.material3.Card(
        onClick = onClick,
        modifier = modifier.frostedFace(shape, if (enabled) colors.containerColor else colors.disabledContainerColor, pattern),
        enabled = enabled,
        shape = shape,
        colors = colors.copy(
            containerColor = androidx.compose.ui.graphics.Color.Transparent,
            disabledContainerColor = androidx.compose.ui.graphics.Color.Transparent,
        ),
        elevation = elevation,
        border = border,
        interactionSource = interactionSource,
        content = content,
    )
}

/**
 * The card's face drawn here (its colour, then the frost on it), the
 * card itself made see-through over it: the frost lies under the card's
 * content, and the card's size is not touched.
 */
@Composable
private fun Modifier.frostedFace(shape: Shape, color: androidx.compose.ui.graphics.Color, seed: Int): Modifier =
    this
        .background(color, shape)
        .newYearFrost(shape, seed, frostDark())
