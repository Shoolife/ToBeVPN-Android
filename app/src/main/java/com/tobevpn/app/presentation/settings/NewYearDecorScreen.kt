package com.tobevpn.app.presentation.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tobevpn.app.R
import com.tobevpn.app.newyear.NewYear
import com.tobevpn.app.newyear.frostDark
import com.tobevpn.app.newyear.newYearFrost
import com.tobevpn.app.presentation.components.fixedLayoutTextStyle

/**
 * Personalization → New Year decor: the whole decor on or off, then each
 * part on its own (snow, the garland on the name, the button's outfit and
 * the logo's hat, the frost, the countdown, the splash's snow globe) and
 * what the button wears.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NewYearDecorScreen(onBack: () -> Unit) {
    val state by NewYear.state.collectAsStateWithLifecycle()
    val earned by NewYear.achievements.collectAsStateWithLifecycle()
    fun had(id: String) = earned.any { it.id == id }
    val groupColor = if (isSystemInDarkTheme()) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f) else Color(0xFFF4F4F6)
    val dividerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.09f)
    val dark = frostDark()

    val largeTablet = com.tobevpn.app.presentation.theme.isLargeTabletLayout()
    androidx.compose.foundation.layout.Box(modifier = Modifier.fillMaxSize()) {
    Scaffold(
        topBar = {
            // A large tablet: the title alone in the middle (back is a tab at the side).
            if (largeTablet) {
                androidx.compose.material3.CenterAlignedTopAppBar(
                    title = {
                        Text(
                            text = stringResource(R.string.newyear_decor_title),
                            style = fixedLayoutTextStyle(MaterialTheme.typography.titleLarge.copy(fontSize = 28.sp)),
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                )
            } else
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.newyear_decor_title),
                        style = fixedLayoutTextStyle(MaterialTheme.typography.titleLarge),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
            )
        },
    ) { padding ->
        // No press ripple on the rows and switches (as on Display & text).
        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.material3.LocalRippleConfiguration provides null,
        ) {
        val master: @Composable () -> Unit = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(groupColor)
                    .newYearFrost(18.dp, 1301, dark),
            ) {
                TextStyleToggleRow(
                    title = stringResource(R.string.newyear_decor_title),
                    description = stringResource(R.string.newyear_decor_description),
                    checked = state.enabled,
                    onCheckedChange = { NewYear.setEnabled(it) },
                )
            }
        }
        val parts: @Composable () -> Unit = {
            SectionTitle(stringResource(R.string.newyear_parts_title))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(groupColor)
                    .newYearFrost(18.dp, 1302, dark),
            ) {
                TextStyleToggleRow(
                    title = stringResource(R.string.newyear_part_snow),
                    description = stringResource(R.string.newyear_part_snow_description),
                    checked = state.snow,
                    onCheckedChange = { NewYear.setPart(NewYear.Part.SNOW, it) },
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = dividerColor)
                TextStyleToggleRow(
                    title = stringResource(R.string.newyear_part_logo),
                    description = stringResource(R.string.newyear_part_logo_description),
                    checked = state.logo,
                    onCheckedChange = { NewYear.setPart(NewYear.Part.LOGO, it) },
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = dividerColor)
                TextStyleToggleRow(
                    title = stringResource(R.string.newyear_part_outfit),
                    description = stringResource(R.string.newyear_part_outfit_description),
                    checked = state.outfit,
                    onCheckedChange = { NewYear.setPart(NewYear.Part.OUTFIT, it) },
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = dividerColor)
                TextStyleToggleRow(
                    title = stringResource(R.string.newyear_part_frost),
                    description = stringResource(R.string.newyear_part_frost_description),
                    checked = state.frost,
                    onCheckedChange = { NewYear.setPart(NewYear.Part.FROST, it) },
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = dividerColor)
                TextStyleToggleRow(
                    title = stringResource(R.string.newyear_part_countdown),
                    description = stringResource(R.string.newyear_part_countdown_description),
                    checked = state.countdown,
                    onCheckedChange = { NewYear.setPart(NewYear.Part.COUNTDOWN, it) },
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = dividerColor)
                TextStyleToggleRow(
                    title = stringResource(R.string.newyear_part_splash),
                    description = stringResource(R.string.newyear_part_splash_description),
                    checked = state.splash,
                    onCheckedChange = { NewYear.setPart(NewYear.Part.SPLASH, it) },
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = dividerColor)
                TextStyleToggleRow(
                    title = stringResource(R.string.newyear_part_scenes),
                    description = stringResource(R.string.newyear_part_scenes_description),
                    checked = state.scenes,
                    onCheckedChange = { NewYear.setPart(NewYear.Part.SCENES, it) },
                )
                // The secrets, each only once found: nothing here gives away
                // where the rest are hidden.
                val secrets = buildList {
                    if (state.fireworksFound) add(Triple(R.string.newyear_part_fireworks, R.string.newyear_part_fireworks_description, NewYear.Part.FIREWORKS to state.fireworks))
                    if (had(NewYear.ACHIEVEMENT_SNOWBALL)) add(Triple(R.string.newyear_part_snowballs, R.string.newyear_part_snowballs_description, NewYear.Part.SNOWBALLS to state.snowballs))
                    if (had(NewYear.ACHIEVEMENT_YEAR)) add(Triple(R.string.newyear_part_year_flip, R.string.newyear_part_year_flip_description, NewYear.Part.YEAR_FLIP to state.yearFlip))
                    if (had(NewYear.ACHIEVEMENT_HAT)) add(Triple(R.string.newyear_part_about_hat, R.string.newyear_part_about_hat_description, NewYear.Part.ABOUT_HAT to state.aboutHat))
                    if (earned.isNotEmpty()) add(Triple(R.string.newyear_part_achievements, R.string.newyear_part_achievements_description, NewYear.Part.ACHIEVEMENTS to state.achievementsShown))
                }
                for ((title, description, part) in secrets) {
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = dividerColor)
                    TextStyleToggleRow(
                        title = stringResource(title),
                        description = stringResource(description),
                        checked = part.second,
                        onCheckedChange = { NewYear.setPart(part.first, it) },
                    )
                }
            }
        }
        val wear: @Composable () -> Unit = {
            AnimatedVisibility(visible = state.outfit) {
                Column {
                    Spacer(Modifier.height(24.dp))
                    SectionTitle(stringResource(R.string.newyear_wear_title))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(groupColor)
                            .newYearFrost(18.dp, 1303, dark)
                            .padding(16.dp),
                    ) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            val wears = listOf(
                                NewYear.Wear.SCARF to R.string.newyear_wear_scarf,
                                NewYear.Wear.HAT to R.string.newyear_wear_hat,
                                NewYear.Wear.FURHAT to R.string.newyear_wear_furhat,
                            )
                            for ((wear, label) in wears) {
                                FilterChip(
                                    selected = state.wear == wear,
                                    onClick = { NewYear.setWear(wear) },
                                    label = { Text(stringResource(label)) },
                                    // Light theme: the app's dark grey, not
                                    // Material's purple (as its switches).
                                    colors = if (isSystemInDarkTheme()) {
                                        FilterChipDefaults.filterChipColors()
                                    } else {
                                        FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = Color(0xFF3F3F3F),
                                            selectedLabelColor = Color.White,
                                            selectedLeadingIconColor = Color.White,
                                            labelColor = Color(0xFF3F3F3F),
                                        )
                                    },
                                    border = if (isSystemInDarkTheme()) {
                                        FilterChipDefaults.filterChipBorder(enabled = true, selected = state.wear == wear)
                                    } else {
                                        androidx.compose.foundation.BorderStroke(
                                            1.dp,
                                            if (state.wear == wear) Color(0xFF3F3F3F) else Color(0xFFD6D6D6),
                                        )
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
        if (largeTablet) {
            // A large tablet: the switch and what the button wears on the left,
            // the parts on the right, in the middle of the screen.
            androidx.compose.foundation.layout.BoxWithConstraints(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.TopCenter,
            ) {
                val viewportHeight = maxHeight
                Row(
                    modifier = Modifier
                        .widthIn(max = 1040.dp)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .heightIn(min = viewportHeight)
                        .padding(horizontal = 72.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        master()
                        AnimatedVisibility(visible = state.enabled) { Column { wear() } }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        AnimatedVisibility(visible = state.enabled) { Column { parts() } }
                    }
                }
            }
        } else
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            master()
            AnimatedVisibility(visible = state.enabled) {
                Column {
                    Spacer(Modifier.height(24.dp))
                    parts()
                    wear()
                }
            }
            Spacer(Modifier.height(24.dp))
        }
        }
    }
    if (largeTablet) {
        SideEdgeTab(
            fromLeft = true,
            icon = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = stringResource(R.string.back),
            onClick = onBack,
            modifier = Modifier
                .align(Alignment.CenterStart)
                // Where it stands on Settings and About: the middle under the top bar.
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(top = 64.dp),
        )
    }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = fixedLayoutTextStyle(MaterialTheme.typography.titleMedium),
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 4.dp, bottom = 10.dp),
    )
}
