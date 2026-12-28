package com.example.game.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.game.core.ALL_TRACKS
import com.example.game.core.LocalizedStrings
import com.example.game.core.TrainingConfig
import com.example.game.core.TrainingMode
import com.example.ui.theme.AdriaticCyan
import com.example.ui.theme.LagoonBorder
import com.example.ui.theme.LagoonDeep
import com.example.ui.theme.LagoonSurface
import com.example.ui.theme.MarbleIvory
import com.example.ui.theme.MutedMist
import com.example.ui.theme.VenetianGold

/**
 * Clean landscape Training Setup screen matching Wave Kings' existing menu aesthetic:
 * - Choose any of the 10 tracks with real preview images
 * - Choose Mode: Free Ride or Step-by-step Tutorial (8 yellow rings crossed in order)
 */
@Composable
fun TrainingSetupScreen(
    strings: LocalizedStrings,
    config: TrainingConfig,
    onConfigChange: (TrainingConfig) -> Unit,
    onBack: () -> Unit,
    onStartTraining: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xB8061A26))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(18.dp)
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .widthIn(max = 640.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PanelHeader(title = strings.trainingSetupTitle, backDesc = strings.back, onBack = onBack)

            // Track Picker: all 10 tracks with bundled preview photos via Coil
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(ALL_TRACKS, key = { it.id }) { track ->
                    TrainingTrackCard(
                        title = strings.trackNames[track.key] ?: track.key.replaceFirstChar { it.uppercase() },
                        previewRes = trackPreviewDrawable(track.key),
                        selected = config.trackId == track.id,
                        testTag = "training_track_${track.key}",
                        modifier = Modifier.width(196.dp),
                        onClick = { onConfigChange(config.copy(trackId = track.id)) }
                    )
                }
            }

            // Mode Picker: Free Ride vs Tutorial (8 ordered yellow rings)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TrainingModeOption(
                    title = strings.trainingFreeRide,
                    desc = strings.trainingFreeRideDesc,
                    icon = Icons.Rounded.Explore,
                    selected = config.mode == TrainingMode.FREE_RIDE,
                    accent = AdriaticCyan,
                    testTag = "training_mode_freeride",
                    modifier = Modifier.weight(1f),
                    onClick = { onConfigChange(config.copy(mode = TrainingMode.FREE_RIDE)) }
                )
                TrainingModeOption(
                    title = strings.trainingTutorial,
                    desc = strings.trainingTutorialDesc,
                    icon = Icons.Rounded.School,
                    selected = config.mode == TrainingMode.TUTORIAL,
                    accent = VenetianGold,
                    testTag = "training_mode_tutorial",
                    modifier = Modifier.weight(1f),
                    onClick = { onConfigChange(config.copy(mode = TrainingMode.TUTORIAL)) }
                )
            }

            Button(
                onClick = onStartTraining,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AdriaticCyan,
                    contentColor = LagoonDeep
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("start_training_button")
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = strings.startTraining, modifier = Modifier.size(22.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = strings.startTraining,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.6.sp
                    )
                )
            }
        }
    }
}

@Composable
private fun TrainingTrackCard(
    title: String,
    previewRes: Int,
    selected: Boolean,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = LagoonSurface,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) AdriaticCyan else LagoonBorder
        ),
        modifier = modifier
            .aspectRatio(16f / 9f)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AsyncImage(
                model = previewRes,
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color(0xCC061A26))
                        )
                    )
            )
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = title,
                    tint = AdriaticCyan,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .size(22.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = MarbleIvory,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(10.dp)
            )
        }
    }
}

@Composable
private fun TrainingModeOption(
    title: String,
    desc: String,
    icon: ImageVector,
    selected: Boolean,
    accent: Color,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) accent.copy(alpha = 0.16f) else LagoonSurface,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) accent else LagoonBorder
        ),
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (selected) accent else MutedMist,
                modifier = Modifier.size(26.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MarbleIvory,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = desc,
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedMist,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
