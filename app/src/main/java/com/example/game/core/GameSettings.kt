package com.example.game.core

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.Immutable

enum class AppScreen {
    INTRO,
    MAIN_MENU,
    CHARACTER_SELECT,
    PLAY_MENU,
    RACE_SETUP,
    TRAINING_SETUP,
    TRAINING,
    TOURNAMENT_BRACKET,
    SETTINGS,
    SKINS,
    RACING
}

enum class GraphicsQuality(
    val gridHalf: Int,
    val sprayBudget: Int,
    val waterDetailScale: Float,
    val fogDensity: Float
) {
    VERY_LOW(gridHalf = 28, sprayBudget = 70, waterDetailScale = 0.25f, fogDensity = 0.0027f),
    LOW(gridHalf = 38, sprayBudget = 120, waterDetailScale = 0.50f, fogDensity = 0.0023f),
    MEDIUM(gridHalf = 48, sprayBudget = 180, waterDetailScale = 0.78f, fogDensity = 0.0020f),
    HIGH(gridHalf = 62, sprayBudget = 240, waterDetailScale = 1.0f, fogDensity = 0.0018f),
    EXTRA(gridHalf = 74, sprayBudget = 320, waterDetailScale = 1.25f, fogDensity = 0.0015f)
}

enum class AppLanguage(val code: String, val nativeLabel: String, val isRtl: Boolean) {
    ENGLISH("en", "English", false),
    FRENCH("fr", "Français", false),
    ARABIC("ar", "العربية", true)
}

enum class RaceDifficulty {
    EASY,
    NORMAL,
    HARD,
    PRO
}

enum class TimeOfDay {
    DAY,
    SUNSET,
    NIGHT;

    /**
     * Returns a non-mutating lighting/sky/water/fog configuration adapted to this time of day.
     * Kept readable across all 10 tracks without introducing pitch-black shadows.
     */
    fun applyTo(base: BiomeVisualConfig): BiomeVisualConfig {
        fun normalize3(x: Float, y: Float, z: Float): FloatArray {
            val len = kotlin.math.sqrt(x * x + y * y + z * z).coerceAtLeast(1e-4f)
            return floatArrayOf(x / len, y / len, z / len)
        }
        fun scale3(v: FloatArray, r: Float, g: Float, b: Float): FloatArray =
            floatArrayOf(v[0] * r, v[1] * g, v[2] * b)
        fun mix3(a: FloatArray, b: FloatArray, t: Float): FloatArray = floatArrayOf(
            a[0] + (b[0] - a[0]) * t,
            a[1] + (b[1] - a[1]) * t,
            a[2] + (b[2] - a[2]) * t
        )

        val sx = base.sunDir.getOrElse(0) { 0.45f }
        val sy = base.sunDir.getOrElse(1) { 0.50f }
        val sz = base.sunDir.getOrElse(2) { -0.70f }
        val xzLen = kotlin.math.sqrt(sx * sx + sz * sz).coerceAtLeast(1e-4f)

        return when (this) {
            DAY -> base.copy(
                exposure = (base.exposure * 1.04f).coerceIn(0.96f, 1.12f),
                sunDir = normalize3(sx, sy.coerceAtLeast(0.56f), sz),
                sunColor = floatArrayOf(
                    (base.sunColor[0] * 0.94f).coerceIn(1.75f, 2.20f),
                    (base.sunColor[1] * 1.03f).coerceIn(1.70f, 2.15f),
                    (base.sunColor[2] * 1.16f).coerceIn(1.55f, 2.05f)
                ),
                fogColor = mix3(base.fogColor, floatArrayOf(0.58f, 0.70f, 0.84f), 0.24f),
                fogDensityMult = (base.fogDensityMult * 0.94f).coerceAtLeast(0.75f),
                horizonMist = base.horizonMist.coerceIn(0.45f, 0.65f),
                waterDeep = base.waterDeep.copyOf(),
                waterMid = base.waterMid.copyOf(),
                waterShallow = base.waterShallow.copyOf(),
                foamTint = base.foamTint.copyOf()
            )

            SUNSET -> {
                val targetY = 0.20f
                val targetXz = kotlin.math.sqrt((1f - targetY * targetY).coerceAtLeast(0.01f))
                base.copy(
                    exposure = (base.exposure * 0.90f).coerceIn(0.78f, 0.95f),
                    sunDir = normalize3(sx / xzLen * targetXz, targetY, sz / xzLen * targetXz),
                    sunColor = floatArrayOf(2.38f, 1.24f, 0.56f),
                    fogColor = mix3(base.fogColor, floatArrayOf(0.78f, 0.40f, 0.26f), 0.62f),
                    fogDensityMult = (base.fogDensityMult * 1.14f).coerceAtMost(1.45f),
                    horizonMist = maxOf(base.horizonMist, 0.78f),
                    waterDeep = mix3(scale3(base.waterDeep, 0.88f, 0.72f, 0.82f), floatArrayOf(0.04f, 0.025f, 0.055f), 0.35f),
                    waterMid = mix3(scale3(base.waterMid, 1.05f, 0.78f, 0.68f), floatArrayOf(0.18f, 0.09f, 0.08f), 0.28f),
                    waterShallow = mix3(scale3(base.waterShallow, 1.15f, 0.86f, 0.66f), floatArrayOf(0.32f, 0.16f, 0.10f), 0.24f),
                    foamTint = mix3(base.foamTint, floatArrayOf(0.96f, 0.74f, 0.58f), 0.48f)
                )
            }

            NIGHT -> {
                val targetY = 0.50f
                val targetXz = kotlin.math.sqrt((1f - targetY * targetY).coerceAtLeast(0.01f))
                base.copy(
                    exposure = (base.exposure * 0.31f).coerceIn(0.24f, 0.34f),
                    sunDir = normalize3(-sx / xzLen * targetXz, targetY, -sz / xzLen * targetXz),
                    sunColor = floatArrayOf(0.44f, 0.60f, 0.94f),
                    fogColor = mix3(scale3(base.fogColor, 0.16f, 0.22f, 0.36f), floatArrayOf(0.035f, 0.062f, 0.125f), 0.72f),
                    fogDensityMult = (base.fogDensityMult * 1.18f).coerceAtMost(1.50f),
                    horizonMist = maxOf(base.horizonMist, 0.82f),
                    waterDeep = mix3(scale3(base.waterDeep, 0.38f, 0.48f, 0.72f), floatArrayOf(0.008f, 0.018f, 0.045f), 0.55f),
                    waterMid = mix3(scale3(base.waterMid, 0.42f, 0.54f, 0.80f), floatArrayOf(0.016f, 0.048f, 0.105f), 0.45f),
                    waterShallow = mix3(scale3(base.waterShallow, 0.46f, 0.58f, 0.82f), floatArrayOf(0.032f, 0.095f, 0.165f), 0.38f),
                    foamTint = mix3(scale3(base.foamTint, 0.66f, 0.74f, 0.92f), floatArrayOf(0.56f, 0.66f, 0.86f), 0.35f)
                )
            }
        }
    }
}

@Immutable
data class TrackOption(
    val id: Int,
    val key: String,
    val playable: Boolean
)

val ALL_TRACKS = listOf(
    TrackOption(1, "amazon", true),
    TrackOption(2, "nile", true),
    TrackOption(3, "asia", true),
    TrackOption(4, "fjord", true),
    TrackOption(5, "canyon", true),
    TrackOption(6, "canada", true),
    TrackOption(7, "greenland", true),
    TrackOption(8, "japan", true),
    TrackOption(9, "venice", true),
    TrackOption(10, "seasons", true)
)

@Immutable
data class RaceConfig(
    val trackId: Int = 1, // Amazon Rainforest River
    val difficulty: RaceDifficulty = RaceDifficulty.NORMAL,
    val opponents: Int = 3,
    val laps: Int = 3,
    val timeOfDay: TimeOfDay = TimeOfDay.DAY,
    val tournamentTeammateName: String? = null
)

@Immutable
data class GameSettings(
    val graphicsQuality: GraphicsQuality = GraphicsQuality.HIGH,
    val language: AppLanguage = AppLanguage.ENGLISH,
    val musicVolume: Float = 0.75f,
    val sfxVolume: Float = 0.85f,
    val isMuted: Boolean = false,
    val musicUri: String? = null,
    val musicTitle: String? = null
)

class SettingsStore(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("lagoon_apex_prefs", Context.MODE_PRIVATE)

    fun load(): GameSettings {
        val gfxName = prefs.getString("graphics_quality", GraphicsQuality.HIGH.name)
        val langName = prefs.getString("language", AppLanguage.ENGLISH.name)
        return GameSettings(
            graphicsQuality = GraphicsQuality.entries.firstOrNull { it.name == gfxName } ?: GraphicsQuality.HIGH,
            language = AppLanguage.entries.firstOrNull { it.name == langName } ?: AppLanguage.ENGLISH,
            musicVolume = prefs.getFloat("music_volume", 0.75f).coerceIn(0f, 1f),
            sfxVolume = prefs.getFloat("sfx_volume", 0.85f).coerceIn(0f, 1f),
            isMuted = prefs.getBoolean("is_muted", false),
            musicUri = prefs.getString("music_uri", null),
            musicTitle = prefs.getString("music_title", null)
        )
    }

    fun save(settings: GameSettings) {
        prefs.edit()
            .putString("graphics_quality", settings.graphicsQuality.name)
            .putString("language", settings.language.name)
            .putFloat("music_volume", settings.musicVolume)
            .putFloat("sfx_volume", settings.sfxVolume)
            .putBoolean("is_muted", settings.isMuted)
            .putString("music_uri", settings.musicUri)
            .putString("music_title", settings.musicTitle)
            .apply()
    }
}
