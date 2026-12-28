package com.example.game.core

import androidx.compose.runtime.Immutable

enum class CameraMode(val labelKey: String) {
    CHASE_CLOSE("CHASE"),
    CHASE_WIDE("WIDE"),
    ACTION_SIDE("SIDE");

    fun next(): CameraMode {
        val all = entries
        return all[(ordinal + 1) % all.size]
    }
}

@Immutable
data class HudSnapshot(
    val started: Boolean = false,
    val speedKmh: Int = 0,
    val normalizedSpeed: Float = 0f,
    val lap: Int = 1,
    val totalLaps: Int = 3,
    val lapTimeMs: Long = 0L,
    val totalRaceTimeMs: Long = 0L,
    val bestLapMs: Long = 0L,
    val position: Int = 1,
    val totalRacers: Int = 1,
    val redLightsLit: Int = 0, // 0..5 during countdown
    val isCountdown: Boolean = false,
    val goFlash: Boolean = false,
    val raceFinished: Boolean = false,
    val standings: List<RaceStanding> = emptyList(),
    val opponentDots: List<OpponentMiniDot> = emptyList(),
    val nitroLevel: Float = 0.35f,
    val nitroActive: Boolean = false,
    val motionBlurIntensity: Float = 0f,
    val playerX: Float = 0f,
    val playerZ: Float = 0f,
    val playerYaw: Float = 0f,
    val isAirborne: Boolean = false,
    val isInFork: Boolean = false,
    val throttleActive: Boolean = false,
    val brakeActive: Boolean = false,
    val steerValue: Float = 0f,
    val cameraMode: CameraMode = CameraMode.CHASE_CLOSE,
    val isMuted: Boolean = false,
    val bannerMessage: String? = null,
    val bannerAccentGold: Boolean = false,
    val bannerId: Int = 0,
    val stuntCount: Int = 0,
    val knockoutCount: Int = 0,
    val canKickTarget: Boolean = false,
    val training: TrainingSnapshot = TrainingSnapshot(),
    val combat: CombatSnapshot = CombatSnapshot(),
    val fps: Int = 60
)

/**
 * Thread-safe input state shared between Compose UI / Activity key handlers and the GL thread.
 */
class ControlInput {
    @Volatile var touchSteer: Float = 0f
    @Volatile var touchThrottle: Float = 0f
    @Volatile var touchBrake: Float = 0f
    @Volatile var touchNitro: Boolean = false

    @Volatile var keyLeft: Boolean = false
    @Volatile var keyRight: Boolean = false
    @Volatile var keyThrottle: Boolean = false
    @Volatile var keyBrake: Boolean = false
    @Volatile var keyNitro: Boolean = false

    @Volatile var padSteer: Float = 0f
    @Volatile var padThrottle: Float = 0f
    @Volatile var padBrake: Float = 0f
    @Volatile var padNitro: Boolean = false

    @Volatile var pendingReset: Boolean = false
    @Volatile var pendingResetToStart: Boolean = false
    @Volatile var pendingCameraCycle: Boolean = false
    @Volatile var pendingStart: Boolean = false

    @Volatile var isRacing: Boolean = false
    @Volatile var isTraining: Boolean = false
    @Volatile var trainingConfig: TrainingConfig = TrainingConfig()
    @Volatile var pendingStartTraining: Boolean = false
    @Volatile var isMenuShowcase: Boolean = false
    @Volatile var isShopPreview: Boolean = false
    @Volatile var isCharacterSelect: Boolean = false
    @Volatile var showWeaponPreview: Boolean = false
    @Volatile var showHelmetPreview: Boolean = false
    @Volatile var previewNitro: Boolean = false
    @Volatile var previewYawOffset: Float = 0f
    @Volatile var pendingKick: Boolean = false
    @Volatile var pendingUseItem: Boolean = false
    @Volatile var activeLoadout: ActiveSkinLoadout = ActiveSkinLoadout()
    @Volatile var previewLoadout: ActiveSkinLoadout? = null
    @Volatile var raceConfig: RaceConfig = RaceConfig()
    @Volatile var configuredLaps: Int = 3
    @Volatile var graphicsQuality: GraphicsQuality = GraphicsQuality.HIGH
    @Volatile var anyKeyPressedSeq: Int = 0

    fun combinedSteer(): Float {
        var s = touchSteer + padSteer
        if (keyLeft) s -= 1f
        if (keyRight) s += 1f
        return s.coerceIn(-1f, 1f)
    }

    fun combinedThrottle(): Float {
        var t = maxOf(touchThrottle, padThrottle)
        if (keyThrottle) t = 1f
        return t.coerceIn(0f, 1f)
    }

    fun combinedBrake(): Float {
        var b = maxOf(touchBrake, padBrake)
        if (keyBrake) b = 1f
        return b.coerceIn(0f, 1f)
    }

    fun combinedNitro(): Boolean = touchNitro || keyNitro || padNitro
}
