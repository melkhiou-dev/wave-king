package com.example

import com.example.game.core.TrackRegistry
import com.example.game.render.BiomeMeshPrimitives
import com.example.game.render.EssaouiraHarbourBuilder
import com.example.game.render.MeshBuilder
import com.example.game.render.ModelPlacement
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class EssaouiraHarbourTest {

    @Test
    fun harbourGeneratesManyBlueBoatsRampartsQuayGearAndFishingNets() {
        val track = TrackRegistry.byId(5)
        val profile = BiomeMeshPrimitives.BankProfile(
            1.16f, 0.98f, 0.72f, 0.84f,
            floatArrayOf(-1.0f, 0.0f, 2.4f, 11.0f, 42f),
            floatArrayOf(-2.0f, 0.35f, 1.85f, 2.05f, 2.25f),
            0.04f
        )
        val rockMb = MeshBuilder(16384, 16384)
        val woodMb = MeshBuilder(16384, 16384)
        val facadeMb = MeshBuilder(16384, 16384)
        val lamps = mutableListOf<ModelPlacement>()

        val mainSummary = EssaouiraHarbourBuilder.populateHarbourPass(
            track.mainSamples, track.forkSamples, profile,
            rockMb, woodMb, facadeMb, lamps, Random(42), isFork = false
        )
        val forkSummary = EssaouiraHarbourBuilder.populateHarbourPass(
            track.forkSamples, track.mainSamples, profile,
            rockMb, woodMb, facadeMb, lamps, Random(99), isFork = true
        )
        EssaouiraHarbourBuilder.addHarbourSeaGate(track.mainSamples, rockMb, woodMb)

        val totalBoats = mainSummary.mooredBoats + forkSummary.mooredBoats
        val totalRamparts = mainSummary.rampartSegments + forkSummary.rampartSegments
        val totalBastions = mainSummary.bastionTowers + forkSummary.bastionTowers
        val totalNets = mainSummary.netPlacements + forkSummary.netPlacements
        val totalGear = mainSummary.quayProps + forkSummary.quayProps

        assertTrue("expected many moored blue fishing boats, got $totalBoats", totalBoats >= 35)
        assertTrue("expected continuous stone ramparts, got $totalRamparts", totalRamparts >= 25)
        assertTrue("expected corner bastion watchtowers, got $totalBastions", totalBastions >= 4)
        assertTrue("expected fishing net stations, got $totalNets", totalNets >= 8)
        assertTrue("expected quay bollards & crates, got $totalGear", totalGear >= 10)
        assertTrue("expected grounded harbour lamps, got ${lamps.size}", lamps.size >= 6)
    }
}
