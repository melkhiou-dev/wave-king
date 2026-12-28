package com.example.game.core

import androidx.compose.runtime.Immutable

@Immutable
data class BiomeVisualConfig(
    val hdriAsset: String,
    val exposure: Float,
    val sunDir: FloatArray,
    val sunColor: FloatArray,
    val fogColor: FloatArray,
    val fogDensityMult: Float,
    val horizonMist: Float,
    val waterDeep: FloatArray,
    val waterMid: FloatArray,
    val waterShallow: FloatArray,
    val foamTint: FloatArray,
    val waveScale: Float,
    val rainIntensity: Float,
    val rainWetness: Float,
    val wetLine: Float
)

/**
 * Unified track contract implemented by each circuit (Amazon, Venice, and future tracks).
 */
interface RaceTrack {
    val id: Int
    val key: String
    val displayTitle: String
    val biome: BiomeVisualConfig
    val mainSamples: List<TrackSample>
    val forkSamples: List<TrackSample>
    val mainLength: Float
    val ramps: List<RampDef>
    val obstacles: List<ObstacleDef>
    val startSample: TrackSample
    val miniMapMain: List<Pair<Float, Float>>
    val miniMapFork: List<Pair<Float, Float>>
    val mapMinX: Float
    val mapSpanX: Float
    val mapMinZ: Float
    val mapSpanZ: Float
    val forkBannerLabel: String

    fun queryCanal(x: Float, z: Float): CanalQuery
    fun sampleRamp(x: Float, z: Float): VeniceTrack.RampHit?
}

object TrackRegistry {
    val allTracks: List<RaceTrack> = listOf(
        AmazonTrack,
        WorldTracks.NileTrack,
        WorldTracks.AsiaTrack,
        WorldTracks.FjordTrack,
        WorldTracks.UsaCityTrack,
        WorldTracks.CanadaTrack,
        WorldTracks.GreenlandTrack,
        WorldTracks.JapanTrack,
        VeniceTrack,
        WorldTracks.FourSeasonsTrack
    )

    @Volatile
    var activeTrack: RaceTrack = AmazonTrack

    fun byId(trackId: Int): RaceTrack = when (trackId) {
        1 -> AmazonTrack
        2 -> WorldTracks.NileTrack
        3 -> WorldTracks.AsiaTrack
        4 -> WorldTracks.FjordTrack
        5 -> WorldTracks.UsaCityTrack
        6 -> WorldTracks.CanadaTrack
        7 -> WorldTracks.GreenlandTrack
        8 -> WorldTracks.JapanTrack
        9 -> VeniceTrack
        10 -> WorldTracks.FourSeasonsTrack
        else -> AmazonTrack
    }

    fun setActive(trackId: Int): RaceTrack {
        val track = byId(trackId)
        activeTrack = track
        return track
    }
}
