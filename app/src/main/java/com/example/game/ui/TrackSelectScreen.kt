package com.example.game.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.game.core.ALL_TRACKS
import com.example.game.core.LocalizedStrings
import com.example.game.core.RaceConfig
import com.example.game.core.RaceDifficulty
import com.example.game.core.TimeOfDay
import com.example.game.core.TrackOption
import com.example.ui.theme.AdriaticCyan
import com.example.ui.theme.LagoonDeep
import com.example.ui.theme.MarbleIvory
import com.example.ui.theme.MutedMist
import com.example.ui.theme.VenetianGold

internal fun trackPreviewDrawable(key: String): Int = when (key) {
    "amazon" -> R.drawable.img_track_amazon
    "nile" -> R.drawable.img_track_nile
    "asia" -> R.drawable.img_track_asia
    "fjord" -> R.drawable.img_track_fjord
    "canyon" -> R.drawable.img_track_canyon
    "canada" -> R.drawable.img_track_canada
    "greenland" -> R.drawable.img_track_greenland
    "japan" -> R.drawable.img_track_japan
    "venice" -> R.drawable.img_track_venice
    "seasons" -> R.drawable.img_track_seasons
    else -> R.drawable.img_track_amazon
}

private fun trackSubtitle(key: String): String = when (key) {
    "amazon" -> "Rain · Snakes · Caimans · Mist"
    "nile" -> "Sunset · Temples · Hippos"
    "asia" -> "Limestone Bays · Caves"
    "fjord" -> "Waterfalls · Fog · Whales"
    "canyon" -> "Skyscrapers · Bridges · Harbor"
    "canada" -> "Autumn Maples · Logs · Bears"
    "greenland" -> "Icebergs · Snow · Orcas"
    "japan" -> "Sakura · Torii · Dusk"
    "venice" -> "Grand Canal · Gondolas"
    "seasons" -> "Changing Seasons Per Lap"
    else -> ""
}

/**
 * Full landscape Track Selection screen shown before every race with photorealistic
 * preview photographs for ALL 10 playable tracks, plus compact Difficulty / Opponents / Laps panel.
 */
@Composable
fun TrackSelectScreen(
    strings: LocalizedStrings,
    config: RaceConfig,
    onConfigChange: (RaceConfig) -> Unit,
    onBack: () -> Unit,
    onComingSoon: (String) -> Unit,
    onStartRace: () -> Unit
) {
    val selectedTrack = ALL_TRACKS.firstOrNull { it.id == config.trackId } ?: ALL_TRACKS.first()
    val selectedName = strings.trackNames[selectedTrack.key] ?: selectedTrack.key

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xD8081112))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Compact header bar
            PanelHeader(title = strings.trackLabel.uppercase(), backDesc = strings.back, onBack = onBack)
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // LEFT: 10-track photorealistic card grid (scrollable 2-column landscape grid)
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 168.dp),
                    modifier = Modifier
                        .weight(1.65f)
                        .fillMaxHeight()
                        .testTag("track_grid"),
                    contentPadding = PaddingValues(bottom = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(ALL_TRACKS, key = { it.id }) { track ->
                        TrackPreviewCard(
                            track = track,
                            title = strings.trackNames[track.key] ?: track.key,
                            subtitle = trackSubtitle(track.key),
                            selected = config.trackId == track.id,
                            readyLabel = strings.playableNow,
                            soonLabel = strings.comingSoon,
                            onClick = {
                                if (track.playable) {
                                    onConfigChange(config.copy(trackId = track.id))
                                } else {
                                    onComingSoon(strings.trackNames[track.key] ?: track.key)
                                }
                            }
                        )
                    }
                }

                // RIGHT: Compact race parameters + selected track hero launch card
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xCC0D1819),
                    border = BorderStroke(1.dp, Color(0x33C8D4CC)),
                    modifier = Modifier
                        .weight(0.95f)
                        .fillMaxHeight()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Selected Track large thumbnail preview
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(90.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            ) {
                                val previewPainter = if (LocalInspectionMode.current) {
                                    painterResource(trackPreviewDrawable(selectedTrack.key))
                                } else null
                                AsyncImage(
                                    model = trackPreviewDrawable(selectedTrack.key),
                                    contentDescription = selectedName,
                                    placeholder = previewPainter,
                                    error = previewPainter,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                0.45f to Color.Transparent,
                                                1f to Color(0xCC070D0E)
                                            )
                                        )
                                )
                                Text(
                                    text = selectedName,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MarbleIvory,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(10.dp)
                                )
                            }

                            // Difficulty chips
                            Text(
                                text = strings.difficultyLabel.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedMist
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                RaceDifficulty.entries.forEach { diff ->
                                    val active = config.difficulty == diff
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (active) AdriaticCyan.copy(alpha = 0.24f) else Color(0x22FFFFFF),
                                        border = BorderStroke(
                                            1.dp,
                                            if (active) AdriaticCyan else Color(0x22FFFFFF)
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { onConfigChange(config.copy(difficulty = diff)) }
                                            .testTag("diff_${diff.name.lowercase()}")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = strings.difficultyName(diff),
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                color = if (active) MarbleIvory else MutedMist,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }

                            // Time of Day selector (Day / Sunset / Night)
                            Text(
                                text = strings.timeOfDayLabel.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedMist
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                TimeOfDay.entries.forEach { tod ->
                                    val active = config.timeOfDay == tod
                                    val accent = when (tod) {
                                        TimeOfDay.DAY -> VenetianGold
                                        TimeOfDay.SUNSET -> Color(0xFFFF8A4C)
                                        TimeOfDay.NIGHT -> AdriaticCyan
                                    }
                                    val icon = when (tod) {
                                        TimeOfDay.DAY -> Icons.Rounded.WbSunny
                                        TimeOfDay.SUNSET -> Icons.Rounded.WbTwilight
                                        TimeOfDay.NIGHT -> Icons.Rounded.NightsStay
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (active) accent.copy(alpha = 0.24f) else Color(0x22FFFFFF),
                                        border = BorderStroke(
                                            1.dp,
                                            if (active) accent else Color(0x22FFFFFF)
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { onConfigChange(config.copy(timeOfDay = tod)) }
                                            .testTag("time_${tod.name.lowercase()}")
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 4.dp)
                                        ) {
                                            Icon(
                                                imageVector = icon,
                                                contentDescription = strings.timeOfDayName(tod),
                                                tint = if (active) accent else MutedMist,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = strings.timeOfDayName(tod),
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                color = if (active) MarbleIvory else MutedMist,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }

                            // Compact Opponents & Laps row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CompactStepper(
                                    label = strings.opponentsLabel,
                                    value = config.opponents,
                                    onDec = { onConfigChange(config.copy(opponents = (config.opponents - 1).coerceAtLeast(0))) },
                                    onInc = { onConfigChange(config.copy(opponents = (config.opponents + 1).coerceAtMost(7))) },
                                    modifier = Modifier.weight(1f),
                                    testTagPrefix = "opponents"
                                )
                                CompactStepper(
                                    label = strings.lapsLabel,
                                    value = config.laps,
                                    onDec = { onConfigChange(config.copy(laps = (config.laps - 1).coerceAtLeast(1))) },
                                    onInc = { onConfigChange(config.copy(laps = (config.laps + 1).coerceAtMost(5))) },
                                    modifier = Modifier.weight(1f),
                                    testTagPrefix = "laps"
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Primary launch button (fixed at bottom)
                        Button(
                            onClick = onStartRace,
                            enabled = selectedTrack.playable,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = VenetianGold,
                                contentColor = LagoonDeep
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("start_race_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = strings.startRace,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = strings.startRace.uppercase(),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TrackPreviewCard(
    track: TrackOption,
    title: String,
    subtitle: String,
    selected: Boolean,
    readyLabel: String,
    soonLabel: String,
    onClick: () -> Unit
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(trackPreviewDrawable(track.key))
    } else null

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF10181A),
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = when {
                selected -> VenetianGold
                track.playable -> Color(0x5584A98C)
                else -> Color(0x28FFFFFF)
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag("track_${track.key}")
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
            ) {
                AsyncImage(
                    model = trackPreviewDrawable(track.key),
                    contentDescription = title,
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                if (!track.playable) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0x88080D10))
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.50f to Color.Transparent,
                                1f to Color(0xD80A1214)
                            )
                        )
                )
                // Honest status badge
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (track.playable) Color(0xCC2A5D44) else Color(0xCC2A241A),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        if (!track.playable) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = soonLabel,
                                tint = VenetianGold,
                                modifier = Modifier.size(11.dp)
                            )
                        }
                        Text(
                            text = if (track.playable) readyLabel else soonLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                            color = if (track.playable) MarbleIvory else VenetianGold
                        )
                    }
                }
                // Track number index
                Text(
                    text = String.format("%02d", track.id),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 11.sp),
                    color = MarbleIvory.copy(alpha = 0.85f),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(7.dp)
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, fontSize = 13.sp),
                        color = MarbleIvory,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = MutedMist,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactStepper(
    label: String,
    value: Int,
    onDec: () -> Unit,
    onInc: () -> Unit,
    modifier: Modifier = Modifier,
    testTagPrefix: String
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color(0x22FFFFFF),
        border = BorderStroke(1.dp, Color(0x22FFFFFF)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = MutedMist,
                maxLines = 1
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(
                    onClick = onDec,
                    modifier = Modifier.testTag("${testTagPrefix}_dec")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Remove,
                        contentDescription = "Decrease $label",
                        tint = MarbleIvory,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = value.toString(),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = VenetianGold
                )
                IconButton(
                    onClick = onInc,
                    modifier = Modifier.testTag("${testTagPrefix}_inc")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Increase $label",
                        tint = MarbleIvory,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
