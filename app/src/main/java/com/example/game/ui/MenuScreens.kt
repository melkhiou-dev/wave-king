package com.example.game.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.core.ALL_TRACKS
import com.example.game.core.AppLanguage
import com.example.game.core.GameSettings
import com.example.game.core.GraphicsQuality
import com.example.game.core.LocalizedStrings
import com.example.game.core.RaceConfig
import com.example.game.core.RaceDifficulty
import com.example.game.core.TimeOfDay
import com.example.ui.theme.AdriaticCyan
import com.example.ui.theme.LagoonBorder
import com.example.ui.theme.LagoonDeep
import com.example.ui.theme.LagoonGlass
import com.example.ui.theme.LagoonSurface
import com.example.ui.theme.MarbleIvory
import com.example.ui.theme.MutedMist
import com.example.ui.theme.VenetianCrimson
import com.example.ui.theme.VenetianGold

// ─── MAIN MENU (LIVE 3D STANDING ARMS-CROSSED RIDER BACKGROUND) ───────────────
@Composable
fun MainMenuOverlay(
    strings: LocalizedStrings,
    coins: Int,
    winStreak: Int,
    onPlay: () -> Unit,
    onCharacters: () -> Unit,
    onSkins: () -> Unit,
    onSettings: () -> Unit,
    onSupport: () -> Unit
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.horizontalGradient(
                    colors = listOf(Color(0xAA061A26), Color(0x28061A26), Color(0x12061A26))
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 20.dp, vertical = 18.dp)
    ) {
        val isWide = maxWidth > maxHeight

        // Brand emblem pinned top-start so the standing rider shines unobstructed!
        Column(modifier = Modifier.align(Alignment.TopStart)) {
            Text(
                text = "WAVE KINGS",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontSize = 36.sp,
                    letterSpacing = 3.5.sp
                ),
                color = MarbleIvory
            )
            Text(
                text = "VENICE · GRAND CANAL",
                style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 2.6.sp),
                color = VenetianGold
            )
        }

        // Coin balance & win streak pinned top-end
        Column(
            modifier = Modifier.align(Alignment.TopEnd),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CoinBalancePill(coins = coins, label = strings.coinsLabel)
            if (winStreak > 0) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xCC1E1608),
                    border = BorderStroke(1.dp, VenetianGold.copy(alpha = 0.65f))
                ) {
                    Text(
                        text = "${strings.rewardStreak} x$winStreak",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = VenetianGold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // Primary AAA navigation stack anchored on the left in landscape!
        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .widthIn(max = 274.dp)
                .fillMaxWidth()
                .padding(top = 42.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MenuActionButton(
                label = strings.play,
                icon = Icons.Rounded.PlayArrow,
                primary = true,
                testTag = "menu_play_button",
                onClick = onPlay
            )
            MenuActionButton(
                label = strings.characters,
                icon = Icons.Rounded.Person,
                primary = false,
                accentColor = AdriaticCyan,
                testTag = "menu_characters_button",
                onClick = onCharacters
            )
            MenuActionButton(
                label = strings.skins,
                icon = Icons.Rounded.Palette,
                primary = false,
                testTag = "menu_skins_button",
                onClick = onSkins
            )
            MenuActionButton(
                label = strings.settings,
                icon = Icons.Rounded.Settings,
                primary = false,
                testTag = "menu_settings_button",
                onClick = onSettings
            )
            MenuActionButton(
                label = strings.supportRating,
                icon = Icons.Rounded.Favorite,
                primary = false,
                accentColor = VenetianGold,
                testTag = "menu_support_button",
                onClick = onSupport
            )
        }
    }
}

@Composable
private fun MenuActionButton(
    label: String,
    icon: ImageVector,
    primary: Boolean,
    testTag: String,
    accentColor: Color = AdriaticCyan,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (primary) AdriaticCyan else LagoonSurface,
        border = BorderStroke(
            width = if (primary) 0.dp else 1.dp,
            color = if (primary) Color.Transparent else LagoonBorder
        ),
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (primary) LagoonDeep else accentColor,
                modifier = Modifier.size(24.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.8.sp
                ),
                color = if (primary) LagoonDeep else MarbleIvory
            )
        }
    }
}

// ─── PLAY MODES (RACE / TRAINING / TOURNAMENT / ONLINE) ────────────────────────
@Composable
fun PlayModesOverlay(
    strings: LocalizedStrings,
    onBack: () -> Unit,
    onSelectRace: () -> Unit,
    onSelectTraining: () -> Unit,
    onSelectTournament: () -> Unit,
    onComingSoon: (String) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xAA061A26))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(20.dp)
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .widthIn(max = 540.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PanelHeader(title = strings.selectMode, backDesc = strings.back, onBack = onBack)

            ModeCard(
                title = strings.modeRace,
                subtitle = strings.modeRaceDesc,
                icon = Icons.Rounded.Flag,
                badge = strings.playableNow,
                enabledAccent = AdriaticCyan,
                isComingSoon = false,
                testTag = "mode_race_button",
                onClick = onSelectRace
            )
            ModeCard(
                title = strings.modeTraining,
                subtitle = strings.modeTrainingDesc,
                icon = Icons.Rounded.School,
                badge = strings.playableNow,
                enabledAccent = VenetianGold,
                isComingSoon = false,
                testTag = "mode_training_button",
                onClick = onSelectTraining
            )
            ModeCard(
                title = strings.modeTournament,
                subtitle = strings.modeTournamentDesc,
                icon = Icons.Rounded.EmojiEvents,
                badge = strings.playableNow,
                enabledAccent = VenetianGold,
                isComingSoon = false,
                testTag = "mode_tournament_button",
                onClick = onSelectTournament
            )
            ModeCard(
                title = strings.modeOnline,
                subtitle = strings.modeOnlineDesc,
                icon = Icons.Rounded.Public,
                badge = strings.comingSoon,
                enabledAccent = VenetianGold,
                isComingSoon = true,
                testTag = "mode_online_button",
                onClick = { onComingSoon(strings.modeOnline) }
            )
        }
    }
}

@Composable
private fun ModeCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    badge: String,
    enabledAccent: Color,
    isComingSoon: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (isComingSoon) Color(0xAA0A202D) else LagoonSurface,
        border = BorderStroke(
            width = if (isComingSoon) 1.dp else 1.5.dp,
            color = if (isComingSoon) LagoonBorder else AdriaticCyan.copy(alpha = 0.85f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(enabledAccent.copy(alpha = if (isComingSoon) 0.14f else 0.24f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = enabledAccent,
                    modifier = Modifier.size(26.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 20.sp),
                    color = MarbleIvory
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedMist
                )
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = if (isComingSoon) Color(0x33E6B65A) else AdriaticCyan.copy(alpha = 0.22f)
            ) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isComingSoon) VenetianGold else AdriaticCyan,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
    }
}

// ─── RACE SETUP (TRACK / DIFFICULTY / OPPONENTS / LAPS) ───────────────────────
@Composable
fun RaceSetupOverlay(
    strings: LocalizedStrings,
    config: RaceConfig,
    onConfigChange: (RaceConfig) -> Unit,
    onBack: () -> Unit,
    onComingSoon: (String) -> Unit,
    onStartRace: () -> Unit
) {
    val selectedTrack = ALL_TRACKS.firstOrNull { it.id == config.trackId } ?: ALL_TRACKS[8]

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
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .fillMaxHeight(0.95f)
        ) {
            PanelHeader(title = strings.raceSetup, backDesc = strings.back, onBack = onBack)
            Spacer(modifier = Modifier.height(10.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Difficulty selector
                SectionLabel(strings.difficultyLabel)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RaceDifficulty.entries.forEach { diff ->
                        val active = config.difficulty == diff
                        ChoicePill(
                            text = strings.difficultyName(diff),
                            selected = active,
                            modifier = Modifier.weight(1f),
                            testTag = "diff_${diff.name.lowercase()}",
                            onClick = { onConfigChange(config.copy(difficulty = diff)) }
                        )
                    }
                }

                // Time of Day selector (Day / Sunset / Night)
                SectionLabel(strings.timeOfDayLabel)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TimeOfDay.entries.forEach { tod ->
                        val active = config.timeOfDay == tod
                        ChoicePill(
                            text = strings.timeOfDayName(tod),
                            selected = active,
                            modifier = Modifier.weight(1f),
                            testTag = "time_${tod.name.lowercase()}",
                            onClick = { onConfigChange(config.copy(timeOfDay = tod)) }
                        )
                    }
                }

                // Opponents & Laps steppers
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StepperCard(
                        label = strings.opponentsLabel,
                        value = config.opponents,
                        onDecrement = { onConfigChange(config.copy(opponents = (config.opponents - 1).coerceAtLeast(0))) },
                        onIncrement = { onConfigChange(config.copy(opponents = (config.opponents + 1).coerceAtMost(7))) },
                        modifier = Modifier.weight(1f),
                        testTagPrefix = "opponents"
                    )
                    StepperCard(
                        label = strings.lapsLabel,
                        value = config.laps,
                        onDecrement = { onConfigChange(config.copy(laps = (config.laps - 1).coerceAtLeast(1))) },
                        onIncrement = { onConfigChange(config.copy(laps = (config.laps + 1).coerceAtMost(5))) },
                        modifier = Modifier.weight(1f),
                        testTagPrefix = "laps"
                    )
                }

                Text(
                    text = strings.soloNote,
                    style = MaterialTheme.typography.labelSmall,
                    color = VenetianGold
                )

                // All 10 Tracks selector (Venice playable now; others clearly marked Coming soon!)
                SectionLabel(strings.trackLabel)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ALL_TRACKS.forEach { track ->
                        val isSelected = config.trackId == track.id
                        val trackName = strings.trackNames[track.key] ?: track.key
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = when {
                                isSelected && track.playable -> AdriaticCyan.copy(alpha = 0.22f)
                                isSelected -> Color(0x33E6B65A)
                                else -> LagoonGlass
                            },
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = when {
                                    isSelected && track.playable -> AdriaticCyan
                                    isSelected -> VenetianGold
                                    else -> LagoonBorder
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    if (track.playable) {
                                        onConfigChange(config.copy(trackId = track.id))
                                    } else {
                                        onComingSoon(trackName)
                                    }
                                }
                                .testTag("track_${track.key}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = trackName,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (track.playable) MarbleIvory else MutedMist
                                )
                                Text(
                                    text = if (track.playable) strings.playableNow else strings.comingSoon,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (track.playable) AdriaticCyan else VenetianGold
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = {
                    if (selectedTrack.playable) onStartRace()
                    else onComingSoon(strings.trackNames[selectedTrack.key] ?: selectedTrack.key)
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = AdriaticCyan,
                    contentColor = LagoonDeep
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("start_race_button")
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = strings.startRace,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}

// ─── SETTINGS (GRAPHICS / LANGUAGE / VOLUME / MUSIC PICKER) ──────────────────
@Composable
fun SettingsOverlay(
    strings: LocalizedStrings,
    settings: GameSettings,
    onSettingsChange: (GameSettings) -> Unit,
    onPickMusic: () -> Unit,
    onClearMusic: () -> Unit,
    onBack: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xBC061A26))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(18.dp)
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .fillMaxHeight(0.95f)
        ) {
            PanelHeader(title = strings.settingsTitle, backDesc = strings.back, onBack = onBack)
            Spacer(modifier = Modifier.height(10.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Graphics Quality: Very Low, Low, Medium, High, Extra
                SectionLabel(strings.graphicsLabel)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    GraphicsQuality.entries.forEach { q ->
                        ChoicePill(
                            text = strings.graphicsName(q),
                            selected = settings.graphicsQuality == q,
                            modifier = Modifier.weight(1f),
                            testTag = "gfx_${q.name.lowercase()}",
                            onClick = { onSettingsChange(settings.copy(graphicsQuality = q)) }
                        )
                    }
                }

                // Language: English, French, Arabic (switches RTL live!)
                SectionLabel(strings.languageLabel)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppLanguage.entries.forEach { lang ->
                        ChoicePill(
                            text = lang.nativeLabel,
                            selected = settings.language == lang,
                            modifier = Modifier.weight(1f),
                            testTag = "lang_${lang.code}",
                            onClick = { onSettingsChange(settings.copy(language = lang)) }
                        )
                    }
                }

                // Volume & Mute card
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = LagoonSurface,
                    border = BorderStroke(1.dp, LagoonBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = if (settings.isMuted) Icons.AutoMirrored.Rounded.VolumeOff
                                    else Icons.AutoMirrored.Rounded.VolumeUp,
                                    contentDescription = null,
                                    tint = AdriaticCyan
                                )
                                Text(
                                    text = strings.muteLabel,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MarbleIvory
                                )
                            }
                            Switch(
                                checked = settings.isMuted,
                                onCheckedChange = { onSettingsChange(settings.copy(isMuted = it)) },
                                colors = SwitchDefaults.colors(checkedThumbColor = LagoonDeep, checkedTrackColor = VenetianCrimson),
                                modifier = Modifier.testTag("settings_mute_switch")
                            )
                        }

                        Text(
                            text = "${strings.musicVolumeLabel} · ${(settings.musicVolume * 100).toInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = MutedMist
                        )
                        Slider(
                            value = settings.musicVolume,
                            onValueChange = { onSettingsChange(settings.copy(musicVolume = it)) },
                            colors = SliderDefaults.colors(thumbColor = AdriaticCyan, activeTrackColor = AdriaticCyan)
                        )

                        Text(
                            text = "${strings.sfxVolumeLabel} · ${(settings.sfxVolume * 100).toInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = MutedMist
                        )
                        Slider(
                            value = settings.sfxVolume,
                            onValueChange = { onSettingsChange(settings.copy(sfxVolume = it)) },
                            colors = SliderDefaults.colors(thumbColor = VenetianGold, activeTrackColor = VenetianGold)
                        )
                    }
                }

                // Custom Music File Picker (zero-permission SAF OpenDocument!)
                SectionLabel(strings.musicFileLabel)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = LagoonSurface,
                    border = BorderStroke(1.dp, LagoonBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = VenetianGold)
                            Text(
                                text = settings.musicTitle ?: strings.noMusicSelected,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (settings.musicTitle != null) MarbleIvory else MutedMist
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = onPickMusic,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AdriaticCyan,
                                    contentColor = LagoonDeep
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("pick_music_button")
                            ) {
                                Text(strings.pickMusic, style = MaterialTheme.typography.labelMedium)
                            }
                            if (settings.musicUri != null) {
                                OutlinedButton(
                                    onClick = onClearMusic,
                                    border = BorderStroke(1.dp, LagoonBorder),
                                    modifier = Modifier.testTag("clear_music_button")
                                ) {
                                    Text(strings.clearMusic, color = MarbleIvory)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ─── SUPPORT & RATING DIALOG ──────────────────────────────────────────────────
@Composable
fun SupportRatingDialog(
    strings: LocalizedStrings,
    onOpenInstagram: () -> Unit,
    onDismiss: () -> Unit
) {
    var selectedStars by remember { mutableIntStateOf(0) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = LagoonSurface,
        title = {
            Text(
                text = strings.supportTitle,
                style = MaterialTheme.typography.titleMedium,
                color = MarbleIvory
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    text = strings.supportDesc,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedMist
                )
                Button(
                    onClick = onOpenInstagram,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AdriaticCyan,
                        contentColor = LagoonDeep
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("instagram_link_button")
                ) {
                    Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.openInstagram, style = MaterialTheme.typography.labelMedium)
                }
                Text(
                    text = if (selectedStars > 0) strings.thanksRating else strings.ratePrompt,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (selectedStars > 0) VenetianGold else MutedMist
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    for (star in 1..5) {
                        IconButton(onClick = { selectedStars = star }) {
                            Icon(
                                imageVector = if (star <= selectedStars) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                contentDescription = "$star",
                                tint = if (star <= selectedStars) VenetianGold else MutedMist,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.close, color = AdriaticCyan)
            }
        }
    )
}

@Composable
fun ComingSoonDialog(
    featureTitle: String,
    strings: LocalizedStrings,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = LagoonSurface,
        title = {
            Text(
                text = featureTitle,
                style = MaterialTheme.typography.titleMedium,
                color = MarbleIvory
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = strings.comingSoon,
                    style = MaterialTheme.typography.headlineMedium,
                    color = VenetianGold
                )
                Text(
                    text = strings.comingSoonDetail,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedMist
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.ok, color = AdriaticCyan)
            }
        }
    )
}

// ─── Reusable Components ──────────────────────────────────────────────────────
@Composable
internal fun PanelHeader(
    title: String,
    backDesc: String,
    onBack: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = LagoonGlass,
            border = BorderStroke(1.dp, LagoonBorder)
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("panel_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = backDesc,
                    tint = MarbleIvory
                )
            }
        }
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium.copy(letterSpacing = 2.sp),
            color = MarbleIvory
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.8.sp),
        color = AdriaticCyan
    )
}

@Composable
private fun ChoicePill(
    text: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    testTag: String,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) AdriaticCyan else LagoonGlass)
            .border(
                width = 1.dp,
                color = if (selected) AdriaticCyan else LagoonBorder,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                letterSpacing = 0.6.sp
            ),
            color = if (selected) LagoonDeep else MarbleIvory,
            maxLines = 1
        )
    }
}

@Composable
private fun StepperCard(
    label: String,
    value: Int,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    modifier: Modifier = Modifier,
    testTagPrefix: String
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = LagoonSurface,
        border = BorderStroke(1.dp, LagoonBorder),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = MutedMist)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(
                    onClick = onDecrement,
                    modifier = Modifier.testTag("${testTagPrefix}_dec")
                ) {
                    Icon(Icons.Rounded.Remove, contentDescription = "-", tint = MarbleIvory)
                }
                Text(
                    text = value.toString(),
                    style = MaterialTheme.typography.headlineMedium,
                    color = VenetianGold
                )
                IconButton(
                    onClick = onIncrement,
                    modifier = Modifier.testTag("${testTagPrefix}_inc")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "+", tint = MarbleIvory)
                }
            }
        }
    }
}
