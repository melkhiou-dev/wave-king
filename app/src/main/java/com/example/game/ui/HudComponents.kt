package com.example.game.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SportsMma
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.core.CombatItem
import com.example.game.core.HudSnapshot
import com.example.game.core.LocalizedStrings
import com.example.game.core.OpponentMiniDot
import com.example.game.core.RaceRewardBreakdown
import com.example.game.core.TrackRegistry
import com.example.game.core.TrainingMode
import com.example.game.render.LagoonRenderer
import com.example.ui.theme.AdriaticCyan
import com.example.ui.theme.BoostAmber
import com.example.ui.theme.LagoonBorder
import com.example.ui.theme.LagoonDeep
import com.example.ui.theme.LagoonGlass
import com.example.ui.theme.LagoonSurface
import com.example.ui.theme.MarbleIvory
import com.example.ui.theme.MutedMist
import com.example.ui.theme.VenetianCrimson
import com.example.ui.theme.VenetianGold
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun IntroOverlay(
    strings: LocalizedStrings,
    onStart: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pulse by rememberInfiniteTransition(label = "pulse").animateFloat(
        initialValue = 0.55f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(950, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "alpha"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF061A26))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onStart
            )
            .testTag("intro_start_overlay"),
        contentAlignment = Alignment.Center
    ) {
        // Layer 1: Full-bleed blurred coastal backdrop so landscape sides fill naturally with zero black bars
        Image(
            painter = painterResource(id = R.drawable.wave_kings_intro),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .blur(28.dp)
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(Color(0x88061A26), Color(0x14061A26), Color(0x14061A26), Color(0x88061A26))
                    )
                )
        )

        // Layer 2: Unstretched, uncropped full key art keeping the entire WAVE KINGS title & riders intact!
        Image(
            painter = painterResource(id = R.drawable.wave_kings_intro),
            contentDescription = "Wave Kings",
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize()
        )

        // Subtle lower vignette so "Press anything to start" stays crisp over bright white water spray
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color.Transparent,
                            0.62f to Color.Transparent,
                            1.0f to Color(0xCC04131D)
                        )
                    )
                )
        )

        // Keep "Press anything to start" anchored cleanly at the bottom
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = Color(0xB8082230),
                border = BorderStroke(1.2.dp, AdriaticCyan.copy(alpha = 0.8f)),
                modifier = Modifier.alpha(pulse)
            ) {
                Text(
                    text = strings.pressToStart,
                    style = MaterialTheme.typography.titleMedium.copy(letterSpacing = 2.0.sp),
                    color = MarbleIvory,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = strings.controlsHint,
                style = MaterialTheme.typography.labelSmall,
                color = MutedMist
            )
        }
    }
}

@Composable
private fun ClassicGamepadEmblem(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawCircle(
            color = AdriaticCyan.copy(alpha = 0.16f),
            radius = w * 0.48f,
            center = Offset(w * 0.5f, h * 0.52f)
        )
        drawRoundRect(
            color = Color(0xFFE8E4DC),
            topLeft = Offset(w * 0.10f, h * 0.30f),
            size = Size(w * 0.80f, h * 0.42f),
            cornerRadius = CornerRadius(h * 0.21f, h * 0.21f)
        )
        drawRoundRect(
            color = Color(0xFF283540),
            topLeft = Offset(w * 0.15f, h * 0.35f),
            size = Size(w * 0.70f, h * 0.32f),
            cornerRadius = CornerRadius(h * 0.16f, h * 0.16f)
        )
        val cx = w * 0.31f
        val cy = h * 0.51f
        drawRect(Color(0xFF101820), Offset(cx - w * 0.08f, cy - h * 0.03f), Size(w * 0.16f, h * 0.06f))
        drawRect(Color(0xFF101820), Offset(cx - w * 0.03f, cy - h * 0.08f), Size(w * 0.06f, h * 0.16f))
        val bx = w * 0.69f
        val by = h * 0.51f
        val r = w * 0.042f
        drawCircle(VenetianGold, r, Offset(bx, by - h * 0.08f))
        drawCircle(Color(0xFF39B54A), r, Offset(bx, by + h * 0.08f))
        drawCircle(VenetianCrimson, r, Offset(bx + w * 0.075f, by))
        drawCircle(AdriaticCyan, r, Offset(bx - w * 0.075f, by))
    }
}

@Composable
fun ActiveRacingHud(
    hud: HudSnapshot,
    strings: LocalizedStrings,
    reward: RaceRewardBreakdown?,
    totalCoins: Int,
    onSteerChange: (Float) -> Unit,
    onThrottleChange: (Float) -> Unit,
    onBrakeChange: (Float) -> Unit,
    onNitroChange: (Boolean) -> Unit,
    onKick: () -> Unit,
    onUseItem: () -> Unit,
    onCycleCamera: () -> Unit,
    onReset: () -> Unit,
    onToggleMute: () -> Unit,
    onOpenMenu: () -> Unit,
    onRaceAgain: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize()) {
        // ─── Cinematic Radial Speed Motion Blur Lines during Nitro Boost! ───────
        if (hud.motionBlurIntensity > 0.04f) {
            SpeedMotionBlurOverlay(intensity = hud.motionBlurIntensity)
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            // ─── TOP ROW: Speed + Position/Lap + Mini-map & Action Icons ─────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                // Left: Speedometer + Nitro Gauge + Venice/Amazon Mini-map (with rival dots or active yellow ring!)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SpeedCluster(hud, strings.nitroLabel)
                    VeniceMiniMap(
                        playerX = hud.playerX,
                        playerZ = hud.playerZ,
                        playerYaw = hud.playerYaw,
                        opponentDots = hud.opponentDots,
                        activeRingPos = if (hud.training.isActive && hud.training.mode == TrainingMode.TUTORIAL && !hud.training.completed) {
                            Pair(hud.training.activeRingX, hud.training.activeRingZ)
                        } else null,
                        modifier = Modifier.size(92.dp)
                    )
                }

                // Center: Position/Lap chip during Race (+ Arena Domain shield timer), or Training chip
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (hud.training.isActive) {
                        TrainingTopChip(hud = hud, strings = strings)
                    } else {
                        PositionLapChip(hud, strings.posLabel)
                    }
                    if (hud.combat.shieldTimeLeft > 0f) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color(0xCC0A2E2B),
                            border = BorderStroke(1.dp, Color(0xFF38E8C6))
                        ) {
                            Text(
                                text = "SHIELD · ${String.format("%.1fs", hud.combat.shieldTimeLeft)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFFA8FFF0),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                    }
                    if (hud.combat.domainWarningLeft > 0f) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color(0xDD460A1E),
                            border = BorderStroke(1.5.dp, Color(0xFFFF4D7E))
                        ) {
                            Text(
                                text = "⚠ DOMAIN WARNING · ${String.format("%.1fs", hud.combat.domainWarningLeft)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color(0xFFFFD0DC),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                    }
                    if (hud.combat.domeTimeLeft > 0f) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color(0xCC24103B),
                            border = BorderStroke(1.dp, Color(0xFFCC7AFF))
                        ) {
                            Text(
                                text = "DOMAIN · ${String.format("%.1fs", hud.combat.domeTimeLeft)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFFE6C2FF),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                    }
                    if (hud.combat.seaGuardianTimeLeft > 0f) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color(0xDD062C28),
                            border = BorderStroke(1.5.dp, Color(0xFF2EF2B8))
                        ) {
                            Text(
                                text = "★ SEA GUARDIAN · ${String.format("%.1fs", hud.combat.seaGuardianTimeLeft)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color(0xFFB6FFE9),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                // Right: Compact 48dp accessible controls
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HudIconButton(
                        icon = Icons.Rounded.Videocam,
                        contentDesc = stringResource(R.string.camera_toggle),
                        testTag = "camera_button",
                        onClick = onCycleCamera
                    )
                    HudIconButton(
                        icon = Icons.Rounded.Refresh,
                        contentDesc = stringResource(R.string.reset_position),
                        testTag = "reset_button",
                        onClick = onReset
                    )
                    HudIconButton(
                        icon = if (hud.isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDesc = stringResource(R.string.audio_toggle),
                        testTag = "mute_button",
                        onClick = onToggleMute
                    )
                    HudIconButton(
                        icon = Icons.Rounded.Home,
                        contentDesc = strings.menu,
                        testTag = "hud_menu_button",
                        onClick = onOpenMenu
                    )
                }
            }

            // ─── FORMULA 1 STYLE 5-LIGHT START GANTRY ────────────────────────────
            AnimatedVisibility(
                visible = hud.isCountdown || hud.goFlash,
                enter = fadeIn(tween(150)),
                exit = fadeOut(tween(280)),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(bottom = 120.dp)
            ) {
                F1StartLightsBar(
                    redLightsLit = hud.redLightsLit,
                    isGo = hud.goFlash,
                    goLabel = strings.goLabel
                )
            }

            // ─── CENTER BANNER TOAST (Air Time, Drift/Near Miss Nitro, Lap, Ring Alert) ──────
            val showMissedAlert = hud.training.isActive &&
                hud.training.mode == TrainingMode.TUTORIAL &&
                !hud.training.completed &&
                hud.training.missedWarning
            AnimatedVisibility(
                visible = (hud.bannerMessage != null || showMissedAlert) && !hud.isCountdown && !hud.raceFinished && !hud.training.completed,
                enter = fadeIn(tween(160)) + slideInVertically { -it / 2 },
                exit = fadeOut(tween(240)) + slideOutVertically { -it / 2 },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 64.dp)
            ) {
                val accent = when {
                    showMissedAlert -> VenetianCrimson
                    hud.bannerAccentGold -> VenetianGold
                    else -> AdriaticCyan
                }
                val text = when {
                    showMissedAlert && hud.training.wrongOrderWarning ->
                        "${strings.wrongOrderGoBack} ${hud.training.currentRingIndex + 1}"
                    showMissedAlert -> strings.missedRingGoBack
                    else -> hud.bannerMessage.orEmpty()
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (showMissedAlert) Color(0xDD2E0C0A) else Color(0xBB071F2C),
                    border = BorderStroke(1.5.dp, accent.copy(alpha = 0.90f))
                ) {
                    Text(
                        text = text,
                        style = MaterialTheme.typography.titleMedium.copy(letterSpacing = 1.6.sp, fontWeight = FontWeight.Bold),
                        color = accent,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 7.dp)
                    )
                }
            }

            // ─── STEP-BY-STEP TUTORIAL INSTRUCTION PILL ───────────────────────────
            if (hud.training.isActive && hud.training.mode == TrainingMode.TUTORIAL && !hud.training.completed) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xCC061A26),
                    border = BorderStroke(1.dp, VenetianGold.copy(alpha = 0.72f)),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 12.dp)
                        .widthIn(max = 380.dp)
                ) {
                    Text(
                        text = strings.tutorialLessonText(hud.training.activeLesson),
                        style = MaterialTheme.typography.labelLarge,
                        color = MarbleIvory,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }

            // ─── TWO-THUMB LANDSCAPE CONTROLS: Left=Steering · Right=Gas/Brake/Nitro/Kick/Item ──
            if (!hud.raceFinished && !hud.training.completed) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    // Left thumb: ergonomic steering pad
                    TouchSteeringPad(
                        steerValue = hud.steerValue,
                        onSteerChange = onSteerChange
                    )

                    // Right thumb: upper combat arc (Item, Kick, Nitro) + lower pedals (Brake, Gas)
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Item slot (Combat Stage 2 live weapon pickup & trigger!)
                            val held = hud.combat.heldItem
                            val itemIcon = when (held) {
                                CombatItem.STICK_MELEE -> Icons.Rounded.SportsMma
                                CombatItem.PUSH_BLAST -> Icons.Rounded.Waves
                                CombatItem.SHIELD -> Icons.Rounded.Shield
                                CombatItem.HOMING_MISSILE -> Icons.Rounded.GpsFixed
                                CombatItem.ARENA_DOMAIN -> Icons.Rounded.Shield
                                CombatItem.SEA_GUARDIAN -> Icons.Rounded.Waves
                                null -> Icons.Rounded.Inventory2
                            }
                            CompactActionCircle(
                                icon = itemIcon,
                                label = if (held != null) strings.itemName(held) else strings.itemLabel,
                                active = held != null,
                                accent = if (held != null) Color(held.colorRgb) else MutedMist,
                                contentDesc = if (held != null) strings.itemName(held) else strings.itemLabel,
                                testTag = "item_button",
                                onClick = onUseItem
                            )
                            // Kick button (knocks nearby rival sideways!)
                            CompactActionCircle(
                                icon = Icons.Rounded.SportsMma,
                                label = strings.kickLabel,
                                active = hud.canKickTarget,
                                accent = if (hud.canKickTarget) VenetianCrimson else VenetianGold,
                                contentDesc = strings.kickLabel,
                                testTag = "kick_button",
                                onClick = onKick
                            )
                            // Nitro button
                            NitroButton(
                                level = hud.nitroLevel,
                                active = hud.nitroActive,
                                label = strings.nitroLabel,
                                onPressedChange = onNitroChange
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            TouchPedalButton(
                                icon = Icons.Rounded.KeyboardArrowDown,
                                label = "BRK",
                                active = hud.brakeActive,
                                accent = VenetianCrimson,
                                contentDesc = stringResource(R.string.brake_label),
                                testTag = "brake_button",
                                sizeDp = 58,
                                onPressedChange = { onBrakeChange(if (it) 1f else 0f) }
                            )
                            TouchPedalButton(
                                icon = Icons.Rounded.KeyboardArrowUp,
                                label = "GAS",
                                active = hud.throttleActive,
                                accent = AdriaticCyan,
                                contentDesc = stringResource(R.string.throttle_label),
                                testTag = "throttle_button",
                                sizeDp = 76,
                                onPressedChange = { onThrottleChange(if (it) 1f else 0f) }
                            )
                        }
                    }
                }
            }
        }

        // ─── RACE FINISH OVERLAY ─────────────────────────────────────────────────
        AnimatedVisibility(
            visible = hud.raceFinished && !hud.training.isActive,
            enter = fadeIn(tween(300)),
            exit = fadeOut(tween(200))
        ) {
            RaceFinishOverlay(
                hud = hud,
                strings = strings,
                reward = reward,
                totalCoins = totalCoins,
                onRaceAgain = onRaceAgain,
                onMainMenu = onOpenMenu
            )
        }
    }
}

@Composable
private fun SpeedMotionBlurOverlay(intensity: Float) {
    val phase by rememberInfiniteTransition(label = "blur").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(240)),
        label = "jitter"
    )
    Canvas(modifier = Modifier.fillMaxSize()) {
        val cx = size.width * 0.5f
        val cy = size.height * 0.48f
        val outerR = maxOf(size.width, size.height) * 0.72f
        val innerR = minOf(size.width, size.height) * (0.44f - intensity * 0.08f)
        val count = 28
        for (i in 0 until count) {
            val a = (i.toFloat() / count) * 2f * Math.PI.toFloat() + phase * 0.14f
            val rStart = innerR + ((i * 37) % 100) * 0.45f
            val sx = cx + cos(a) * rStart
            val sy = cy + sin(a) * rStart
            val ex = cx + cos(a) * outerR
            val ey = cy + sin(a) * outerR
            val col = if (i % 3 == 0) AdriaticCyan else MarbleIvory
            drawLine(
                color = col.copy(alpha = (0.14f + (i % 4) * 0.06f) * intensity),
                start = Offset(sx, sy),
                end = Offset(ex, ey),
                strokeWidth = 2.5f + (i % 3) * 1.4f,
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
private fun F1StartLightsBar(
    redLightsLit: Int,
    isGo: Boolean,
    goLabel: String
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color(0xDD0A1016),
        border = BorderStroke(2.dp, if (isGo) Color(0xFF2ECC70) else Color(0xFF4A5864)),
        modifier = Modifier.testTag("f1_start_lights")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                for (i in 1..5) {
                    val lit = !isGo && i <= redLightsLit
                    val lampColor = when {
                        isGo -> Color(0xFF2ECC70)
                        lit -> Color(0xFFFF2E2E)
                        else -> Color(0xFF222A32)
                    }
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(lampColor)
                            .border(
                                width = 2.dp,
                                color = if (lit || isGo) Color.White.copy(alpha = 0.6f) else Color(0xFF3E4A56),
                                shape = CircleShape
                            )
                    )
                }
            }
            if (isGo) {
                Text(
                    text = goLabel,
                    style = MaterialTheme.typography.headlineMedium.copy(letterSpacing = 3.sp),
                    color = Color(0xFF2ECC70)
                )
            }
        }
    }
}

@Composable
private fun SpeedCluster(hud: HudSnapshot, nitroLabel: String) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = LagoonGlass,
        border = BorderStroke(1.dp, if (hud.nitroActive) BoostAmber else LagoonBorder)
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = hud.speedKmh.toString(),
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontSize = 34.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = when {
                        hud.nitroActive -> BoostAmber
                        hud.isAirborne -> VenetianGold
                        else -> MarbleIvory
                    }
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = stringResource(R.string.speed_unit),
                    style = MaterialTheme.typography.labelSmall,
                    color = AdriaticCyan,
                    modifier = Modifier.padding(bottom = 5.dp)
                )
            }
            // Speed bar
            Box(
                modifier = Modifier
                    .width(92.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color(0x44FFFFFF))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(hud.normalizedSpeed.coerceIn(0f, 1f))
                        .height(4.dp)
                        .background(Brush.horizontalGradient(listOf(AdriaticCyan, VenetianGold)))
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            // Nitro bar!
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Bolt,
                    contentDescription = nitroLabel,
                    tint = if (hud.nitroLevel > 0.1f) BoostAmber else MutedMist,
                    modifier = Modifier.size(13.dp)
                )
                Box(
                    modifier = Modifier
                        .width(74.dp)
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color(0x44000000))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(hud.nitroLevel.coerceIn(0f, 1f))
                            .height(6.dp)
                            .background(
                                Brush.horizontalGradient(
                                    if (hud.nitroActive) listOf(BoostAmber, MarbleIvory)
                                    else listOf(AdriaticCyan, BoostAmber)
                                )
                            )
                    )
                }
            }
        }
    }
}

@Composable
private fun PositionLapChip(hud: HudSnapshot, posLabel: String) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = LagoonGlass,
        border = BorderStroke(1.dp, LagoonBorder)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$posLabel ${hud.position}/${hud.totalRacers}",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (hud.position == 1) VenetianGold else AdriaticCyan
                )
                Text(
                    text = "${stringResource(R.string.lap_label)} ${hud.lap}/${hud.totalLaps}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MarbleIvory
                )
            }
            Text(
                text = LagoonRenderer.formatTime(hud.totalRaceTimeMs),
                style = MaterialTheme.typography.bodyMedium,
                color = MutedMist
            )
        }
    }
}

@Composable
private fun TrainingTopChip(hud: HudSnapshot, strings: LocalizedStrings) {
    val tr = hud.training
    val isTutorial = tr.mode == TrainingMode.TUTORIAL
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = LagoonGlass,
        border = BorderStroke(1.dp, if (tr.missedWarning) VenetianCrimson else VenetianGold.copy(alpha = 0.75f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isTutorial) {
                        "${strings.ringLabel} ${minOf(tr.currentRingIndex + 1, tr.totalRings)}/${tr.totalRings}"
                    } else {
                        strings.trainingFreeRide
                    },
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (tr.missedWarning) VenetianCrimson else VenetianGold
                )
                if (isTutorial && !tr.completed) {
                    Text(
                        text = "${tr.distanceToRingMeters}m",
                        style = MaterialTheme.typography.labelMedium,
                        color = AdriaticCyan
                    )
                }
            }
            Text(
                text = LagoonRenderer.formatTime(tr.elapsedMs),
                style = MaterialTheme.typography.bodyMedium,
                color = MutedMist
            )
        }
    }
}

@Composable
fun TrainingCompleteOverlay(
    hud: HudSnapshot,
    strings: LocalizedStrings,
    onRetry: () -> Unit,
    onMenu: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xAA061A26))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = LagoonSurface,
            border = BorderStroke(1.5.dp, VenetianGold.copy(alpha = 0.85f)),
            modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.EmojiEvents,
                    contentDescription = strings.trainingCompleteTitle,
                    tint = VenetianGold,
                    modifier = Modifier.size(48.dp)
                )
                Text(
                    text = strings.trainingCompleteTitle,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.6.sp),
                    color = MarbleIvory
                )
                Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(strings.totalTimeLabel, style = MaterialTheme.typography.labelSmall, color = MutedMist)
                        Text(LagoonRenderer.formatTime(hud.training.elapsedMs), style = MaterialTheme.typography.titleMedium, color = AdriaticCyan)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(strings.ringLabel, style = MaterialTheme.typography.labelSmall, color = MutedMist)
                        Text("${hud.training.totalRings}/${hud.training.totalRings}", style = MaterialTheme.typography.titleMedium, color = VenetianGold)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(strings.trainingMissedCount, style = MaterialTheme.typography.labelSmall, color = MutedMist)
                        Text(hud.training.missedCount.toString(), style = MaterialTheme.typography.titleMedium, color = MarbleIvory)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onMenu,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("training_complete_menu")
                    ) {
                        Text(strings.menu, color = MarbleIvory)
                    }
                    Button(
                        onClick = onRetry,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = VenetianGold, contentColor = LagoonDeep),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("training_complete_retry")
                    ) {
                        Text(strings.trainingRetry, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun NitroButton(
    level: Float,
    active: Boolean,
    label: String,
    onPressedChange: (Boolean) -> Unit
) {
    val ready = level > 0.08f
    val accent = if (active) MarbleIvory else BoostAmber
    Box(
        modifier = Modifier
            .size(64.dp)
            .clip(CircleShape)
            .background(
                when {
                    active -> BoostAmber.copy(alpha = 0.55f)
                    ready -> Color(0x991E1608)
                    else -> LagoonGlass
                }
            )
            .border(
                width = if (active || ready) 2.dp else 1.dp,
                color = if (active || ready) accent else LagoonBorder,
                shape = CircleShape
            )
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    onPressedChange(true)
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id }
                        if (change == null || !change.pressed) {
                            onPressedChange(false)
                            break
                        }
                        change.consume()
                    }
                }
            }
            .testTag("nitro_button"),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Rounded.Bolt,
                contentDescription = label,
                tint = if (ready) accent else MutedMist,
                modifier = Modifier.size(26.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (ready) MarbleIvory else MutedMist
            )
        }
    }
}

@Composable
private fun CompactActionCircle(
    icon: ImageVector,
    label: String,
    active: Boolean,
    accent: Color,
    contentDesc: String,
    testTag: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(54.dp)
            .clip(CircleShape)
            .background(if (active) accent.copy(alpha = 0.36f) else LagoonGlass)
            .border(
                width = if (active) 2.dp else 1.dp,
                color = if (active) accent else LagoonBorder,
                shape = CircleShape
            )
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = icon,
                contentDescription = contentDesc,
                tint = if (active) MarbleIvory else accent,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = if (active) MarbleIvory else MutedMist,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun RaceFinishOverlay(
    hud: HudSnapshot,
    strings: LocalizedStrings,
    reward: RaceRewardBreakdown?,
    totalCoins: Int,
    onRaceAgain: () -> Unit,
    onMainMenu: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xCC061A26))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(20.dp)
            .testTag("finish_screen"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = LagoonSurface,
            border = BorderStroke(1.5.dp, VenetianGold.copy(alpha = 0.75f)),
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .padding(22.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.EmojiEvents,
                    contentDescription = null,
                    tint = if (hud.position == 1) VenetianGold else AdriaticCyan,
                    modifier = Modifier.size(48.dp)
                )
                Text(
                    text = strings.finishTitle,
                    style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 2.6.sp),
                    color = MutedMist
                )
                Text(
                    text = "P${hud.position} / ${hud.totalRacers}",
                    style = MaterialTheme.typography.displayLarge.copy(fontSize = 46.sp),
                    color = if (hud.position == 1) VenetianGold else MarbleIvory
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(strings.totalTimeLabel, style = MaterialTheme.typography.labelSmall, color = MutedMist)
                        Text(
                            LagoonRenderer.formatTime(hud.totalRaceTimeMs),
                            style = MaterialTheme.typography.titleMedium,
                            color = MarbleIvory
                        )
                    }
                    if (hud.bestLapMs > 0L) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(stringResource(R.string.best_label), style = MaterialTheme.typography.labelSmall, color = MutedMist)
                            Text(
                                LagoonRenderer.formatTime(hud.bestLapMs),
                                style = MaterialTheme.typography.titleMedium,
                                color = AdriaticCyan
                            )
                        }
                    }
                }

                // Coins Earned Reward Breakdown Card
                if (reward != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xAA161E14),
                        border = BorderStroke(1.dp, VenetianGold.copy(alpha = 0.72f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("finish_reward_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = strings.rewardBase,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MutedMist
                                )
                                Text(
                                    text = "+${reward.baseCoins}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MarbleIvory
                                )
                            }
                            if (reward.difficultyMult > 1.0f) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${strings.rewardDiff} (x${reward.difficultyMult})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MutedMist
                                    )
                                    Text(
                                        text = "+${reward.difficultyBonus}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = AdriaticCyan
                                    )
                                }
                            }
                            if (reward.streakBonus > 0) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${strings.rewardStreak} (x${reward.winStreakAfter})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MutedMist
                                    )
                                    Text(
                                        text = "+${reward.streakBonus}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = VenetianGold
                                    )
                                }
                            }
                            if (reward.stuntBonus > 0) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${strings.rewardStunts} (${reward.stuntCount})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MutedMist
                                    )
                                    Text(
                                        text = "+${reward.stuntBonus}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = AdriaticCyan
                                    )
                                }
                            }
                            if (reward.knockoutBonus > 0) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${strings.rewardKo} (${reward.knockoutCount})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MutedMist
                                    )
                                    Text(
                                        text = "+${reward.knockoutBonus}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = VenetianGold
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(1.dp)
                                    .background(VenetianGold.copy(alpha = 0.3f))
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = strings.rewardTotal,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = VenetianGold
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "+${reward.totalCoins}",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = VenetianGold
                                    )
                                    CoinBalancePill(coins = totalCoins, label = strings.coinsLabel)
                                }
                            }
                        }
                    }
                }

                // Standings leaderboard
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    hud.standings.forEach { s ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (s.isPlayer) AdriaticCyan.copy(alpha = 0.22f) else LagoonGlass,
                            border = BorderStroke(1.dp, if (s.isPlayer) AdriaticCyan else LagoonBorder)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = "#${s.position}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (s.position == 1) VenetianGold else MarbleIvory
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(Color(s.colorRgb))
                                    )
                                    Text(
                                        text = s.name,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = if (s.isPlayer) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = MarbleIvory
                                    )
                                }
                                Text(
                                    text = if (s.finished && s.finishTimeMs > 0L)
                                        LagoonRenderer.formatTime(s.finishTimeMs)
                                    else "L${s.lap} · ${s.distanceMeters.toInt().coerceAtLeast(0)}m",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MutedMist
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onMainMenu,
                        border = BorderStroke(1.dp, LagoonBorder),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("finish_menu_button")
                    ) {
                        Text(strings.menu, color = MarbleIvory)
                    }
                    Button(
                        onClick = onRaceAgain,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AdriaticCyan,
                            contentColor = LagoonDeep
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("finish_race_again_button")
                    ) {
                        Text(strings.raceAgain, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun HudIconButton(
    icon: ImageVector,
    contentDesc: String,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = LagoonGlass,
        border = BorderStroke(1.dp, LagoonBorder)
    ) {
        IconButton(
            onClick = onClick,
            modifier = Modifier.testTag(testTag)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDesc,
                tint = MarbleIvory,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun VeniceMiniMap(
    playerX: Float,
    playerZ: Float,
    playerYaw: Float,
    opponentDots: List<OpponentMiniDot>,
    activeRingPos: Pair<Float, Float>? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0x88061A26),
        border = BorderStroke(1.dp, LagoonBorder),
        modifier = modifier
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp)
        ) {
            val w = size.width
            val h = size.height

            fun drawLoop(pts: List<Pair<Float, Float>>, closed: Boolean, color: Color, strokeW: Float) {
                if (pts.size < 2) return
                val path = Path()
                path.moveTo(pts[0].first * w, pts[0].second * h)
                for (i in 1 until pts.size) {
                    path.lineTo(pts[i].first * w, pts[i].second * h)
                }
                if (closed) path.close()
                drawPath(
                    path = path,
                    color = color,
                    style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }

            val track = TrackRegistry.activeTrack
            drawLoop(track.miniMapMain, closed = true, color = Color(0xAA8EC8D8), strokeW = 5.5f)
            drawLoop(track.miniMapFork, closed = false, color = VenetianGold.copy(alpha = 0.85f), strokeW = 3.8f)

            val sx = ((track.startSample.x - track.mapMinX) / track.mapSpanX) * w
            val sz = ((track.startSample.z - track.mapMinZ) / track.mapSpanZ) * h
            drawCircle(VenetianCrimson, radius = 3.2f, center = Offset(sx, sz))

            // Active yellow tutorial ring target marker
            if (activeRingPos != null) {
                val rx = ((activeRingPos.first - track.mapMinX) / track.mapSpanX).coerceIn(0f, 1f) * w
                val rz = ((activeRingPos.second - track.mapMinZ) / track.mapSpanZ).coerceIn(0f, 1f) * h
                drawCircle(VenetianGold, radius = 5.8f, center = Offset(rx, rz), style = Stroke(width = 2.4f))
                drawCircle(VenetianGold, radius = 2.4f, center = Offset(rx, rz))
            }

            // Live colored dots for every AI rival!
            for (dot in opponentDots) {
                val ox = ((dot.x - track.mapMinX) / track.mapSpanX).coerceIn(0f, 1f) * w
                val oz = ((dot.z - track.mapMinZ) / track.mapSpanZ).coerceIn(0f, 1f) * h
                drawCircle(Color(dot.colorRgb), radius = 3.4f, center = Offset(ox, oz))
            }

            // Player directional chevron
            val px = ((playerX - track.mapMinX) / track.mapSpanX).coerceIn(0f, 1f) * w
            val pz = ((playerZ - track.mapMinZ) / track.mapSpanZ).coerceIn(0f, 1f) * h
            val fx = sin(playerYaw)
            val fz = cos(playerYaw)
            val rx = -fz
            val rz = fx
            val tip = Offset(px + fx * 7f, pz + fz * 7f)
            val lPt = Offset(px - fx * 4.5f - rx * 4.5f, pz - fz * 4.5f - rz * 4.5f)
            val rPt = Offset(px - fx * 4.5f + rx * 4.5f, pz - fz * 4.5f + rz * 4.5f)
            val arrow = Path().apply {
                moveTo(tip.x, tip.y)
                lineTo(lPt.x, lPt.y)
                lineTo(rPt.x, rPt.y)
                close()
            }
            drawPath(arrow, color = AdriaticCyan)
        }
    }
}

@Composable
private fun TouchSteeringPad(
    steerValue: Float,
    onSteerChange: (Float) -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(22.dp))
            .background(LagoonGlass)
            .border(1.dp, LagoonBorder, RoundedCornerShape(22.dp))
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    fun updateSteer(x: Float) {
                        val norm = ((x / size.width.coerceAtLeast(1)) * 2f - 1f).coerceIn(-1f, 1f)
                        val snapped = when {
                            norm < -0.16f -> -(((-norm - 0.16f) / 0.84f).coerceIn(0.45f, 1f))
                            norm > 0.16f -> (((norm - 0.16f) / 0.84f).coerceIn(0.45f, 1f))
                            else -> 0f
                        }
                        onSteerChange(snapped)
                    }
                    updateSteer(down.position.x)
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id }
                        if (change == null || !change.pressed) {
                            onSteerChange(0f)
                            break
                        }
                        updateSteer(change.position.x)
                        change.consume()
                    }
                }
            }
            .testTag("steering_pad"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val leftActive = steerValue < -0.2f
        val rightActive = steerValue > 0.2f
        Box(
            modifier = Modifier
                .size(width = 70.dp, height = 70.dp)
                .background(if (leftActive) AdriaticCyan.copy(alpha = 0.28f) else Color.Transparent),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.steer_left),
                tint = if (leftActive) AdriaticCyan else MarbleIvory.copy(alpha = 0.8f),
                modifier = Modifier.size(28.dp)
            )
        }
        Box(
            modifier = Modifier
                .width(1.dp)
                .height(40.dp)
                .background(LagoonBorder)
        )
        Box(
            modifier = Modifier
                .size(width = 70.dp, height = 70.dp)
                .background(if (rightActive) AdriaticCyan.copy(alpha = 0.28f) else Color.Transparent),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = stringResource(R.string.steer_right),
                tint = if (rightActive) AdriaticCyan else MarbleIvory.copy(alpha = 0.8f),
                modifier = Modifier.size(28.dp)
            )
        }
    }
}

@Composable
private fun TouchPedalButton(
    icon: ImageVector,
    label: String,
    active: Boolean,
    accent: Color,
    contentDesc: String,
    testTag: String,
    sizeDp: Int,
    onPressedChange: (Boolean) -> Unit
) {
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(if (active) accent.copy(alpha = 0.34f) else LagoonGlass)
            .border(
                width = if (active) 2.dp else 1.dp,
                color = if (active) accent else LagoonBorder,
                shape = CircleShape
            )
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    onPressedChange(true)
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id }
                        if (change == null || !change.pressed) {
                            onPressedChange(false)
                            break
                        }
                        change.consume()
                    }
                }
            }
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = icon,
                contentDescription = contentDesc,
                tint = if (active) accent else MarbleIvory,
                modifier = Modifier.size(if (sizeDp > 70) 30.dp else 22.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (active) MarbleIvory else MutedMist
            )
        }
    }
}
