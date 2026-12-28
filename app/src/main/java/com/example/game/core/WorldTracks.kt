package com.example.game.core

/**
 * All 8 additional unique Wave Kings tracks alongside Amazon (#1) and Venice (#9).
 * Each track defines its own Catmull-Rom river/bay/harbor loop, shortcut fork, ramps,
 * obstacles, and photorealistic PBR water/sun/fog/wave/weather lighting configuration.
 */
object WorldTracks {

    // ─── #2 NILE RIVER (Africa — warm golden sunset, sandy banks, temples, palms, hippos) ──
    val NileTrack: RaceTrack = ProceduralRaceTrack(
        id = 2,
        key = "nile",
        displayTitle = "NILE RIVER",
        forkBannerLabel = "TEMPLE CHANNEL",
        biome = BiomeVisualConfig(
            hdriAsset = "hdri/venice.hdr",
            exposure = 0.96f,
            sunDir = floatArrayOf(-0.68f, 0.34f, -0.65f),
            sunColor = floatArrayOf(2.25f, 1.52f, 0.92f), // Warm golden sunset
            fogColor = floatArrayOf(0.68f, 0.54f, 0.38f),
            fogDensityMult = 1.05f,
            horizonMist = 0.65f,
            waterDeep = floatArrayOf(0.032f, 0.048f, 0.056f),
            waterMid = floatArrayOf(0.068f, 0.105f, 0.095f),
            waterShallow = floatArrayOf(0.18f, 0.17f, 0.11f),
            foamTint = floatArrayOf(0.86f, 0.80f, 0.68f),
            waveScale = 0.65f,
            rainIntensity = 0f,
            rainWetness = 0.0f,
            wetLine = 1.2f
        ),
        mainCtrl = listOf(
            Triple(0f, 44f, 23.0f),
            Triple(18f, -40f, 23.0f),
            Triple(68f, -118f, 22.0f),
            Triple(36f, -198f, 23.5f),
            Triple(-52f, -224f, 22.0f),
            Triple(-138f, -184f, 23.0f),
            Triple(-162f, -92f, 22.0f),
            Triple(-118f, -14f, 22.5f),
            Triple(-144f, 76f, 22.0f),
            Triple(-76f, 132f, 23.5f),
            Triple(6f, 108f, 23.0f)
        ),
        forkCtrl = listOf(
            Triple(48f, -96f, 13.5f),
            Triple(16f, -118f, 13.5f),
            Triple(-32f, -138f, 13.5f),
            Triple(-88f, -124f, 13.5f),
            Triple(-128f, -86f, 14.0f),
            Triple(-136f, -42f, 14.0f)
        ),
        obstacleKind = ObstacleKind.BUOY_GOLD
    )

    // ─── #3 ASIA LIMESTONE ISLANDS BAY (Emerald lagoon, towering karst spires, caves, boats) ─
    val AsiaTrack: RaceTrack = ProceduralRaceTrack(
        id = 3,
        key = "asia",
        displayTitle = "LIMESTONE BAY",
        forkBannerLabel = "SEA CAVE ARCH",
        biome = BiomeVisualConfig(
            hdriAsset = "hdri/venice.hdr",
            exposure = 0.92f,
            sunDir = floatArrayOf(0.50f, 0.62f, -0.60f),
            sunColor = floatArrayOf(1.92f, 1.88f, 1.72f),
            fogColor = floatArrayOf(0.46f, 0.56f, 0.55f),
            fogDensityMult = 1.05f,
            horizonMist = 0.60f,
            waterDeep = floatArrayOf(0.015f, 0.068f, 0.062f),
            waterMid = floatArrayOf(0.032f, 0.145f, 0.125f),
            waterShallow = floatArrayOf(0.095f, 0.255f, 0.210f),
            foamTint = floatArrayOf(0.84f, 0.90f, 0.88f),
            waveScale = 0.78f,
            rainIntensity = 0f,
            rainWetness = 0.15f,
            wetLine = 1.8f
        ),
        mainCtrl = listOf(
            Triple(0f, 38f, 22.0f),
            Triple(-38f, -34f, 21.5f),
            Triple(-104f, -78f, 22.5f),
            Triple(-156f, -148f, 21.5f),
            Triple(-92f, -214f, 22.0f),
            Triple(-2f, -196f, 22.5f),
            Triple(78f, -158f, 22.0f),
            Triple(116f, -76f, 22.5f),
            Triple(86f, 16f, 21.5f),
            Triple(44f, 92f, 22.0f),
            Triple(-14f, 98f, 22.0f)
        ),
        forkCtrl = listOf(
            Triple(-82f, -64f, 13.5f),
            Triple(-72f, -108f, 13.0f),
            Triple(-44f, -148f, 13.0f),
            Triple(6f, -156f, 13.0f),
            Triple(56f, -138f, 13.5f),
            Triple(88f, -104f, 13.5f)
        ),
        obstacleKind = ObstacleKind.BUOY_RED
    )

    // ─── #4 NORWEGIAN FJORD (Sheer dark cliffs, waterfalls, cool fog, jumping whales) ─────
    val FjordTrack: RaceTrack = ProceduralRaceTrack(
        id = 4,
        key = "fjord",
        displayTitle = "NORWEGIAN FJORD",
        forkBannerLabel = "WATERFALL COVE",
        biome = BiomeVisualConfig(
            hdriAsset = "hdri/amazon.hdr",
            exposure = 0.86f,
            sunDir = floatArrayOf(0.32f, 0.44f, -0.84f),
            sunColor = floatArrayOf(1.52f, 1.62f, 1.78f),
            fogColor = floatArrayOf(0.42f, 0.48f, 0.54f),
            fogDensityMult = 1.12f,
            horizonMist = 0.64f,
            waterDeep = floatArrayOf(0.014f, 0.032f, 0.058f),
            waterMid = floatArrayOf(0.028f, 0.068f, 0.105f),
            waterShallow = floatArrayOf(0.088f, 0.148f, 0.185f),
            foamTint = floatArrayOf(0.86f, 0.90f, 0.95f),
            waveScale = 0.96f,
            rainIntensity = 0.35f,
            rainWetness = 0.72f,
            wetLine = 2.2f
        ),
        mainCtrl = listOf(
            Triple(0f, 48f, 22.5f),
            Triple(6f, -48f, 21.5f),
            Triple(-28f, -138f, 22.0f),
            Triple(-108f, -206f, 23.0f),
            Triple(-194f, -182f, 22.5f),
            Triple(-224f, -94f, 22.0f),
            Triple(-168f, -24f, 21.5f),
            Triple(-148f, 64f, 22.0f),
            Triple(-82f, 128f, 23.0f),
            Triple(-12f, 114f, 22.5f)
        ),
        forkCtrl = listOf(
            Triple(-18f, -112f, 13.5f),
            Triple(-64f, -124f, 13.5f),
            Triple(-112f, -108f, 13.5f),
            Triple(-154f, -74f, 13.5f),
            Triple(-178f, -38f, 13.5f),
            Triple(-166f, 4f, 13.5f)
        ),
        obstacleKind = ObstacleKind.BUOY_GOLD
    )

    // ─── #5 USA WATERFRONT CITY (Skyscrapers, suspension bridges, harbor seawalls) ────────
    val UsaCityTrack: RaceTrack = ProceduralRaceTrack(
        id = 5,
        key = "canyon", // matches existing img_track_canyon key cleanly
        displayTitle = "USA HARBOR CITY",
        forkBannerLabel = "DOWNTOWN PIER",
        biome = BiomeVisualConfig(
            hdriAsset = "hdri/venice.hdr",
            exposure = 0.94f,
            sunDir = floatArrayOf(-0.48f, 0.42f, -0.77f),
            sunColor = floatArrayOf(2.05f, 1.82f, 1.48f),
            fogColor = floatArrayOf(0.42f, 0.48f, 0.56f),
            fogDensityMult = 0.92f,
            horizonMist = 0.55f,
            waterDeep = floatArrayOf(0.018f, 0.038f, 0.068f),
            waterMid = floatArrayOf(0.038f, 0.088f, 0.132f),
            waterShallow = floatArrayOf(0.115f, 0.185f, 0.220f),
            foamTint = floatArrayOf(0.88f, 0.91f, 0.94f),
            waveScale = 0.85f,
            rainIntensity = 0f,
            rainWetness = 0.10f,
            wetLine = 1.6f
        ),
        mainCtrl = listOf(
            Triple(0f, 52f, 24.0f),
            Triple(0f, -48f, 24.0f),
            Triple(48f, -138f, 23.0f),
            Triple(138f, -162f, 24.0f),
            Triple(206f, -92f, 23.5f),
            Triple(192f, 16f, 23.5f),
            Triple(128f, 96f, 24.0f),
            Triple(44f, 118f, 24.0f)
        ),
        forkCtrl = listOf(
            Triple(22f, -108f, 14.0f),
            Triple(64f, -94f, 14.0f),
            Triple(116f, -72f, 14.0f),
            Triple(154f, -32f, 14.0f),
            Triple(164f, 22f, 14.0f),
            Triple(140f, 66f, 14.0f)
        ),
        obstacleKind = ObstacleKind.BUOY_RED
    )

    // ─── #6 CANADA AUTUMN FOREST LAKE (Crimson/gold maples, floating logs, bears) ────────
    val CanadaTrack: RaceTrack = ProceduralRaceTrack(
        id = 6,
        key = "canada",
        displayTitle = "AUTUMN LAKE",
        forkBannerLabel = "TIMBER COVE",
        biome = BiomeVisualConfig(
            hdriAsset = "hdri/venice.hdr",
            exposure = 0.90f,
            sunDir = floatArrayOf(0.58f, 0.44f, -0.68f),
            sunColor = floatArrayOf(2.10f, 1.72f, 1.24f),
            fogColor = floatArrayOf(0.54f, 0.48f, 0.40f),
            fogDensityMult = 1.15f,
            horizonMist = 0.62f,
            waterDeep = floatArrayOf(0.022f, 0.038f, 0.046f),
            waterMid = floatArrayOf(0.048f, 0.078f, 0.082f),
            waterShallow = floatArrayOf(0.140f, 0.145f, 0.105f),
            foamTint = floatArrayOf(0.86f, 0.84f, 0.78f),
            waveScale = 0.68f,
            rainIntensity = 0f,
            rainWetness = 0.12f,
            wetLine = 1.4f
        ),
        mainCtrl = listOf(
            Triple(0f, 44f, 23.5f),
            Triple(-52f, -18f, 22.5f),
            Triple(-128f, -72f, 24.0f),
            Triple(-142f, -162f, 23.0f),
            Triple(-64f, -214f, 24.0f),
            Triple(36f, -186f, 23.5f),
            Triple(86f, -96f, 22.5f),
            Triple(68f, 12f, 23.5f),
            Triple(36f, 92f, 23.5f)
        ),
        forkCtrl = listOf(
            Triple(-98f, -54f, 13.5f),
            Triple(-72f, -98f, 13.5f),
            Triple(-32f, -138f, 13.5f),
            Triple(22f, -142f, 13.5f),
            Triple(60f, -112f, 13.5f),
            Triple(72f, -64f, 13.5f)
        ),
        obstacleKind = ObstacleKind.FALLEN_LOG
    )

    // ─── #7 GREENLAND ICEBERGS (Snow, moving icebergs, arctic water, seals, orcas) ───────
    val GreenlandTrack: RaceTrack = ProceduralRaceTrack(
        id = 7,
        key = "greenland",
        displayTitle = "GREENLAND ICE",
        forkBannerLabel = "GLACIER RIFT",
        biome = BiomeVisualConfig(
            hdriAsset = "hdri/amazon.hdr",
            exposure = 1.02f,
            sunDir = floatArrayOf(0.42f, 0.36f, -0.83f),
            sunColor = floatArrayOf(1.78f, 1.90f, 2.08f),
            fogColor = floatArrayOf(0.68f, 0.76f, 0.84f),
            fogDensityMult = 0.96f,
            horizonMist = 0.60f,
            waterDeep = floatArrayOf(0.012f, 0.036f, 0.072f),
            waterMid = floatArrayOf(0.028f, 0.088f, 0.145f),
            waterShallow = floatArrayOf(0.115f, 0.215f, 0.270f),
            foamTint = floatArrayOf(0.92f, 0.96f, 1.0f),
            waveScale = 0.92f,
            rainIntensity = 0.28f, // Light sleet / snow shimmer
            rainWetness = 0.35f,
            wetLine = 1.9f
        ),
        mainCtrl = listOf(
            Triple(0f, 42f, 24.5f),
            Triple(-26f, -44f, 24.0f),
            Triple(-92f, -118f, 24.5f),
            Triple(-176f, -126f, 24.0f),
            Triple(-218f, -48f, 24.5f),
            Triple(-184f, 44f, 24.0f),
            Triple(-108f, 108f, 24.5f),
            Triple(-24f, 118f, 24.5f)
        ),
        forkCtrl = listOf(
            Triple(-72f, -96f, 14.0f),
            Triple(-118f, -72f, 14.0f),
            Triple(-148f, -24f, 14.0f),
            Triple(-146f, 34f, 14.0f),
            Triple(-114f, 76f, 14.0f),
            Triple(-68f, 94f, 14.0f)
        ),
        obstacleKind = ObstacleKind.BUOY_GOLD
    )

    // ─── #8 JAPAN CHERRY BLOSSOMS (Sakura, vermilion Torii gates, temples, dusk lanterns) ──
    val JapanTrack: RaceTrack = ProceduralRaceTrack(
        id = 8,
        key = "japan",
        displayTitle = "SAKURA CANAL",
        forkBannerLabel = "SHRINE GARDEN",
        biome = BiomeVisualConfig(
            hdriAsset = "hdri/venice.hdr",
            exposure = 0.88f,
            sunDir = floatArrayOf(-0.60f, 0.30f, -0.74f),
            sunColor = floatArrayOf(2.15f, 1.48f, 1.38f), // Soft sakura dusk glow
            fogColor = floatArrayOf(0.56f, 0.44f, 0.50f),
            fogDensityMult = 1.12f,
            horizonMist = 0.66f,
            waterDeep = floatArrayOf(0.022f, 0.032f, 0.052f),
            waterMid = floatArrayOf(0.055f, 0.072f, 0.105f),
            waterShallow = floatArrayOf(0.165f, 0.145f, 0.175f),
            foamTint = floatArrayOf(0.92f, 0.84f, 0.88f),
            waveScale = 0.60f,
            rainIntensity = 0f,
            rainWetness = 0.15f,
            wetLine = 1.3f
        ),
        mainCtrl = listOf(
            Triple(0f, 44f, 21.5f),
            Triple(-22f, -34f, 21.0f),
            Triple(18f, -112f, 21.5f),
            Triple(-24f, -188f, 22.0f),
            Triple(-108f, -204f, 21.5f),
            Triple(-168f, -138f, 22.0f),
            Triple(-152f, -44f, 21.5f),
            Triple(-102f, 38f, 21.5f),
            Triple(-38f, 106f, 22.0f)
        ),
        forkCtrl = listOf(
            Triple(-8f, -92f, 13.0f),
            Triple(-52f, -118f, 13.0f),
            Triple(-98f, -124f, 13.0f),
            Triple(-134f, -96f, 13.0f),
            Triple(-138f, -52f, 13.0f),
            Triple(-112f, -8f, 13.0f)
        ),
        obstacleKind = ObstacleKind.BUOY_RED
    )

    // ─── #10 FOUR SEASONS (Shifts lighting & foliage biome every lap!) ────────────────────
    val seasonBiomes: List<BiomeVisualConfig> = listOf(
        // Lap 1: Spring (fresh green + cherry blossoms)
        BiomeVisualConfig(
            hdriAsset = "hdri/venice.hdr", exposure = 0.94f,
            sunDir = floatArrayOf(0.45f, 0.62f, -0.64f),
            sunColor = floatArrayOf(1.95f, 1.90f, 1.78f),
            fogColor = floatArrayOf(0.58f, 0.66f, 0.68f),
            fogDensityMult = 0.98f, horizonMist = 0.58f,
            waterDeep = floatArrayOf(0.018f, 0.056f, 0.072f),
            waterMid = floatArrayOf(0.042f, 0.132f, 0.150f),
            waterShallow = floatArrayOf(0.120f, 0.240f, 0.230f),
            foamTint = floatArrayOf(0.90f, 0.92f, 0.92f),
            waveScale = 0.72f, rainIntensity = 0f, rainWetness = 0.08f, wetLine = 1.3f
        ),
        // Lap 2: Summer (deep sun, rich turquoise water)
        BiomeVisualConfig(
            hdriAsset = "hdri/venice.hdr", exposure = 1.00f,
            sunDir = floatArrayOf(0.25f, 0.80f, -0.54f),
            sunColor = floatArrayOf(2.20f, 2.08f, 1.76f),
            fogColor = floatArrayOf(0.52f, 0.66f, 0.74f),
            fogDensityMult = 0.84f, horizonMist = 0.48f,
            waterDeep = floatArrayOf(0.010f, 0.062f, 0.095f),
            waterMid = floatArrayOf(0.024f, 0.152f, 0.185f),
            waterShallow = floatArrayOf(0.095f, 0.290f, 0.290f),
            foamTint = floatArrayOf(0.94f, 0.97f, 0.98f),
            waveScale = 0.80f, rainIntensity = 0f, rainWetness = 0.0f, wetLine = 1.1f
        ),
        // Lap 3: Autumn (golden amber sunset, crimson mist)
        BiomeVisualConfig(
            hdriAsset = "hdri/venice.hdr", exposure = 0.90f,
            sunDir = floatArrayOf(-0.62f, 0.36f, -0.69f),
            sunColor = floatArrayOf(2.15f, 1.56f, 1.02f),
            fogColor = floatArrayOf(0.60f, 0.48f, 0.38f),
            fogDensityMult = 1.20f, horizonMist = 0.68f,
            waterDeep = floatArrayOf(0.028f, 0.042f, 0.044f),
            waterMid = floatArrayOf(0.068f, 0.088f, 0.082f),
            waterShallow = floatArrayOf(0.165f, 0.150f, 0.095f),
            foamTint = floatArrayOf(0.88f, 0.82f, 0.74f),
            waveScale = 0.76f, rainIntensity = 0.15f, rainWetness = 0.25f, wetLine = 1.5f
        ),
        // Lap 4+: Winter (crisp icy blue light & snow flurries)
        BiomeVisualConfig(
            hdriAsset = "hdri/amazon.hdr", exposure = 1.02f,
            sunDir = floatArrayOf(0.38f, 0.40f, -0.84f),
            sunColor = floatArrayOf(1.75f, 1.88f, 2.08f),
            fogColor = floatArrayOf(0.70f, 0.77f, 0.86f),
            fogDensityMult = 1.04f, horizonMist = 0.62f,
            waterDeep = floatArrayOf(0.016f, 0.036f, 0.068f),
            waterMid = floatArrayOf(0.036f, 0.086f, 0.138f),
            waterShallow = floatArrayOf(0.130f, 0.215f, 0.265f),
            foamTint = floatArrayOf(0.94f, 0.97f, 1.0f),
            waveScale = 0.88f, rainIntensity = 0.45f, rainWetness = 0.50f, wetLine = 1.8f
        )
    )

    val seasonNames: List<String> = listOf("SPRING", "SUMMER", "AUTUMN", "WINTER")

    fun seasonIndexForLap(lap: Int): Int = ((lap - 1).coerceAtLeast(0)) % seasonBiomes.size
    fun seasonBiomeForLap(lap: Int): BiomeVisualConfig = seasonBiomes[seasonIndexForLap(lap)]

    val FourSeasonsTrack: RaceTrack = ProceduralRaceTrack(
        id = 10,
        key = "seasons",
        displayTitle = "FOUR SEASONS",
        forkBannerLabel = "SEASONAL CHANNEL",
        biome = seasonBiomes[0],
        mainCtrl = listOf(
            Triple(0f, 44f, 22.5f),
            Triple(36f, -34f, 22.5f),
            Triple(88f, -108f, 23.0f),
            Triple(44f, -192f, 22.5f),
            Triple(-58f, -210f, 23.0f),
            Triple(-138f, -148f, 22.5f),
            Triple(-128f, -44f, 22.0f),
            Triple(-86f, 52f, 22.5f),
            Triple(-32f, 114f, 23.0f)
        ),
        forkCtrl = listOf(
            Triple(56f, -92f, 13.5f),
            Triple(18f, -124f, 13.5f),
            Triple(-38f, -138f, 13.5f),
            Triple(-88f, -112f, 13.5f),
            Triple(-112f, -64f, 13.5f),
            Triple(-98f, -12f, 13.5f)
        ),
        obstacleKind = ObstacleKind.BUOY_GOLD
    )
}
