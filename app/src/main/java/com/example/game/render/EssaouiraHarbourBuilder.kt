package com.example.game.render

import com.example.game.core.TrackSample
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/**
 * Pure geometry counts & helper builders for the Essaouira-inspired Atlantic fishing harbour
 * (track #5):
 * - Clusters of vibrant cobalt-blue wooden fishing boats moored together along both quays
 * - Warm honey-ochre stone ramparts with stepped crenellations, bastion towers & arched sea-gate
 * - Flat cobblestone harbour quay with iron mooring bollards, slack hemp lines & stacked fish crates
 * - Draped fishing nets on quay walls/racks & piled net mounds dotted with cork float buoys
 * - Whitewashed Moroccan medina houses with signature Essaouira blue shutters rising behind the walls
 *
 * Counts & placement metadata are returned via [HarbourSummary] so JVM tests can verify richness
 * and keep boats clear of the racing lane.
 */
object EssaouiraHarbourBuilder {

    data class HarbourSummary(
        val mooredBoats: Int,
        val rampartSegments: Int,
        val bastionTowers: Int,
        val netPlacements: Int,
        val quayProps: Int
    )

    /** Adds a single iconic Essaouira cobalt-blue wooden fishing boat (flouka / chalutier). */
    fun addBlueFishingBoat(
        woodMb: MeshBuilder,
        rockMb: MeshBuilder,
        cx: Float,
        cz: Float,
        yawRad: Float,
        length: Float,
        beam: Float,
        hasWheelhouse: Boolean,
        blueVariant: Float
    ) {
        val fx = sin(yawRad); val fz = cos(yawRad)
        val rx = cos(yawRad); val rz = -sin(yawRad)

        // Signature Essaouira Moroccan Atlantic cobalt-blue hull palette with crisp red/white rubrail
        val hullR = 0.08f + blueVariant * 0.07f
        val hullG = 0.34f + blueVariant * 0.14f
        val hullB = 0.88f + blueVariant * 0.24f
        val trimR = 1.48f; val trimG = 1.46f; val trimB = 1.40f
        val accentR = 0.92f; val accentG = 0.20f; val accentB = 0.16f
        val deckR = 0.62f; val deckG = 0.44f; val deckB = 0.28f

        // Lower hull resting cleanly in the water (-0.18m to +0.58m)
        BiomeMeshPrimitives.addBox(woodMb, cx, -0.18f, cz, beam, 0.76f, length * 0.74f, yawRad, hullR, hullG, hullB, 0.56f)
        // Tapered pointed wooden bow prow facing +forward
        val bowX = cx + fx * (length * 0.46f)
        val bowZ = cz + fz * (length * 0.46f)
        BiomeMeshPrimitives.addTaperedColumn(woodMb, bowX, -0.14f, bowZ, beam * 0.46f, 0.12f, 0.98f, 4, hullR * 1.05f, hullG * 1.05f, hullB * 1.05f, 0.54f)
        // Elevated gunwale stem post (distinctive curved Moroccan fishing boat tip)
        BiomeMeshPrimitives.addBox(woodMb, cx + fx * (length * 0.54f), 0.72f, cz + fz * (length * 0.54f), 0.18f, 0.44f, 0.22f, yawRad, accentR, accentG, accentB, 0.52f)
        // Flat transom stern board
        BiomeMeshPrimitives.addBox(woodMb, cx - fx * (length * 0.38f), 0.08f, cz - fz * (length * 0.38f), beam * 0.92f, 0.62f, 0.22f, yawRad, hullR * 0.88f, hullG * 0.88f, hullB * 0.88f, 0.60f)

        // Crisp white & red gunwale trim stripes running along both sides
        for (s in floatArrayOf(-1f, 1f)) {
            val sx = cx + rx * (s * (beam * 0.50f))
            val sz = cz + rz * (s * (beam * 0.50f))
            BiomeMeshPrimitives.addBox(woodMb, sx, 0.52f, sz, 0.12f, 0.16f, length * 0.74f, yawRad, trimR, trimG, trimB, 0.52f)
            BiomeMeshPrimitives.addBox(woodMb, sx, 0.40f, sz, 0.10f, 0.09f, length * 0.70f, yawRad, accentR, accentG, accentB, 0.58f)
        }

        // Weathered timber inner deck & cross bench thwarts
        BiomeMeshPrimitives.addBox(woodMb, cx, 0.42f, cz, beam * 0.80f, 0.10f, length * 0.68f, yawRad, deckR, deckG, deckB, 0.82f)
        for (off in floatArrayOf(-0.18f, 0.12f)) {
            BiomeMeshPrimitives.addBox(woodMb, cx + fx * (length * off), 0.52f, cz + fz * (length * off), beam * 0.78f, 0.12f, 0.34f, yawRad, deckR * 0.9f, deckG * 0.88f, deckB * 0.82f, 0.84f)
        }

        if (hasWheelhouse) {
            // Larger chalutier blue-and-white wooden wheelhouse cabin + tall mast & derrick boom
            val cabX = cx - fx * (length * 0.10f)
            val cabZ = cz - fz * (length * 0.10f)
            BiomeMeshPrimitives.addBox(woodMb, cabX, 0.52f, cabZ, beam * 0.64f, 1.48f, length * 0.30f, yawRad, trimR, trimG, trimB, 0.66f)
            // Bright blue wheelhouse roof overhang
            BiomeMeshPrimitives.addBox(woodMb, cabX, 1.98f, cabZ, beam * 0.72f, 0.18f, length * 0.34f, yawRad, hullR * 1.1f, hullG * 1.1f, hullB * 1.05f, 0.58f)
            // Dark recessed wheelhouse front window band
            BiomeMeshPrimitives.addBox(rockMb, cabX + fx * (length * 0.155f), 1.32f, cabZ + fz * (length * 0.155f), beam * 0.52f, 0.44f, 0.08f, yawRad, 0.10f, 0.16f, 0.24f, 0.22f)
            // Tall wooden mast & cross spar
            val mastX = cx + fx * (length * 0.12f)
            val mastZ = cz + fz * (length * 0.12f)
            BiomeMeshPrimitives.addTaperedColumn(woodMb, mastX, 0.52f, mastZ, 0.11f, 0.06f, 4.6f, 5, 0.54f, 0.38f, 0.24f, 0.84f)
            BiomeMeshPrimitives.addBox(woodMb, mastX, 3.8f, mastZ, 2.1f, 0.10f, 0.10f, yawRad, 0.56f, 0.40f, 0.26f, 0.84f)
        } else {
            // Smaller open wooden flouka with short bow mast & folded net bundle
            BiomeMeshPrimitives.addTaperedColumn(woodMb, cx + fx * (length * 0.20f), 0.52f, cz + fz * (length * 0.20f), 0.08f, 0.05f, 2.8f, 4, 0.58f, 0.42f, 0.26f, 0.84f)
        }

        // Folded green/teal fishing net mound resting on deck with orange cork buoys
        val netX = cx + fx * (length * 0.06f)
        val netZ = cz + fz * (length * 0.06f)
        BiomeMeshPrimitives.addBox(rockMb, netX, 0.52f, netZ, beam * 0.52f, 0.28f, 0.85f, yawRad + 0.2f, 0.18f, 0.42f, 0.36f, 0.94f)
        BiomeMeshPrimitives.addBox(woodMb, netX + rx * 0.22f, 0.78f, netZ + rz * 0.22f, 0.16f, 0.12f, 0.16f, yawRad, 1.48f, 0.58f, 0.16f, 0.72f)
    }

    /** Adds a warm honey-ochre stone rampart wall segment with stepped Essaouira crenellations/merlons. */
    fun addRampartWall(
        rockMb: MeshBuilder,
        cx: Float,
        cz: Float,
        groundY: Float,
        yawRad: Float,
        lenAlongTrack: Float,
        wallHeight: Float
    ) {
        val fx = sin(yawRad); val fz = cos(yawRad)
        val ochR = 1.16f; val ochG = 0.96f; val ochB = 0.68f
        val darkR = 0.76f; val darkG = 0.62f; val darkB = 0.44f
        val thick = 2.6f

        // Deep stone footing reaching firmly below waterline
        BiomeMeshPrimitives.addBox(rockMb, cx, -2.0f, cz, thick + 0.5f, groundY + 2.0f, lenAlongTrack, yawRad, darkR, darkG, darkB, 0.88f)
        // Main weathered sandstone rampart curtain wall
        BiomeMeshPrimitives.addBox(rockMb, cx, groundY, cz, thick, wallHeight, lenAlongTrack, yawRad, ochR, ochG, ochB, 0.86f)
        // Projecting cornice stringcourse ledge along the top
        BiomeMeshPrimitives.addBox(rockMb, cx, groundY + wallHeight - 0.15f, cz, thick + 0.42f, 0.36f, lenAlongTrack, yawRad, ochR * 1.06f, ochG * 1.04f, ochB * 1.0f, 0.84f)

        // Stepped Moroccan crenellated merlons (battlements) along the parapet
        val merlonCount = (lenAlongTrack / 2.2f).toInt().coerceAtLeast(3)
        val step = lenAlongTrack / merlonCount
        for (m in 0 until merlonCount) {
            val off = -lenAlongTrack * 0.5f + (m + 0.5f) * step
            val mx = cx + fx * off
            val mz = cz + fz * off
            BiomeMeshPrimitives.addBox(rockMb, mx, groundY + wallHeight + 0.20f, mz, 1.05f, 1.15f, 1.18f, yawRad, ochR, ochG, ochB, 0.86f)
            // Tapered pyramidal cap atop each merlon
            BiomeMeshPrimitives.addBox(rockMb, mx, groundY + wallHeight + 1.35f, mz, 1.12f, 0.28f, 1.24f, yawRad, darkR * 1.12f, darkG * 1.08f, darkB * 1.04f, 0.88f)
        }
    }

    /** Adds a square/octagonal Sqala corner bastion watchtower with arched embrasures & stepped battlements. */
    fun addBastionTower(
        rockMb: MeshBuilder,
        woodMb: MeshBuilder,
        cx: Float,
        cz: Float,
        groundY: Float,
        yawRad: Float,
        inX: Float,
        inZ: Float,
        height: Float
    ) {
        val ochR = 1.20f; val ochG = 0.99f; val ochB = 0.70f
        val trimR = 0.78f; val trimG = 0.62f; val trimB = 0.44f
        val size = 6.2f

        BiomeMeshPrimitives.addBox(rockMb, cx, -2.0f, cz, size + 0.8f, groundY + 2.0f, size + 0.8f, yawRad, trimR, trimG, trimB, 0.88f)
        BiomeMeshPrimitives.addBox(rockMb, cx, groundY, cz, size, height, size, yawRad, ochR, ochG, ochB, 0.85f)
        // Upper machicolation cornice band
        BiomeMeshPrimitives.addBox(rockMb, cx, groundY + height - 0.3f, cz, size + 0.75f, 0.65f, size + 0.75f, yawRad, trimR * 1.15f, trimG * 1.1f, trimB * 1.05f, 0.84f)
        // Dark cannon embrasure slit facing the harbour
        BiomeMeshPrimitives.addBox(rockMb, cx + inX * (size * 0.51f), groundY + height * 0.56f, cz + inZ * (size * 0.51f), 0.18f, 1.65f, 1.25f, yawRad, 0.12f, 0.10f, 0.08f, 0.92f)
        // Classic blue wooden harbour shutter hatch below embrasure
        BiomeMeshPrimitives.addBox(woodMb, cx + inX * (size * 0.52f), groundY + height * 0.28f, cz + inZ * (size * 0.52f), 0.16f, 1.55f, 1.18f, yawRad, 0.12f, 0.42f, 0.96f, 0.62f)
        // 4 corner turret crenellations
        val fx = sin(yawRad); val fz = cos(yawRad)
        val rx = cos(yawRad); val rz = -sin(yawRad)
        for (sx in floatArrayOf(-1f, 1f)) {
            for (sz in floatArrayOf(-1f, 1f)) {
                BiomeMeshPrimitives.addBox(
                    rockMb,
                    cx + rx * (sx * size * 0.40f) + fx * (sz * size * 0.40f),
                    groundY + height + 0.35f,
                    cz + rz * (sx * size * 0.40f) + fz * (sz * size * 0.40f),
                    1.35f, 1.35f, 1.35f, yawRad, ochR, ochG, ochB, 0.86f
                )
            }
        }
        // Small circular dome cupola hint (Sqala/Essaouira coastal minaret feel)
        BiomeMeshPrimitives.addTaperedColumn(rockMb, cx, groundY + height + 0.3f, cz, 1.8f, 1.1f, 1.6f, 8, 1.32f, 1.24f, 1.08f, 0.82f)
    }

    /** Adds a whitewashed Essaouira medina house with signature vibrant blue shutters & rooftop terrace. */
    fun addMedinaHouse(
        facadeMb: MeshBuilder,
        rockMb: MeshBuilder,
        woodMb: MeshBuilder,
        cx: Float,
        cz: Float,
        groundY: Float,
        yawRad: Float,
        inX: Float,
        inZ: Float,
        w: Float,
        h: Float,
        d: Float
    ) {
        // Whitewashed lime plaster walls
        BiomeMeshPrimitives.addDetailedBuilding(
            facadeMb, rockMb, woodMb, cx, groundY, cz, w, h, d, yawRad, inX, inZ,
            1.42f, 1.38f, 1.30f, 0.14f, 0.44f, 0.94f
        )
        // Bright blue painted wooden window shutters on upper front facade
        val rx = cos(yawRad); val rz = -sin(yawRad)
        for (offset in floatArrayOf(-w * 0.24f, w * 0.24f)) {
            BiomeMeshPrimitives.addBox(
                woodMb,
                cx + inX * (d * 0.52f) + rx * offset,
                groundY + h * 0.55f,
                cz + inZ * (d * 0.52f) + rz * offset,
                1.05f, 1.55f, 0.18f,
                yawRad, 0.12f, 0.44f, 0.98f, 0.58f
            )
        }
        // Terracotta roof parapet lip
        BiomeMeshPrimitives.addBox(rockMb, cx, groundY + h, cz, w + 0.35f, 0.65f, d + 0.35f, yawRad, 1.28f, 1.12f, 0.88f, 0.86f)
    }

    /** Adds drying fishing nets draped across wooden racks and coiled net mounds dotted with cork floats. */
    fun addFishingNetStation(
        woodMb: MeshBuilder,
        rockMb: MeshBuilder,
        cx: Float,
        cz: Float,
        groundY: Float,
        yawRad: Float
    ) {
        val fx = sin(yawRad); val fz = cos(yawRad)
        // Two weathered timber A-frame drying posts
        for (s in floatArrayOf(-1.65f, 1.65f)) {
            BiomeMeshPrimitives.addBox(woodMb, cx + fx * s, groundY, cz + fz * s, 0.20f, 2.15f, 0.20f, yawRad, 0.52f, 0.36f, 0.22f, 0.86f)
        }
        // Horizontal drying pole
        BiomeMeshPrimitives.addBox(woodMb, cx, groundY + 1.98f, cz, 0.16f, 0.16f, 3.65f, yawRad, 0.56f, 0.40f, 0.24f, 0.86f)
        // Hanging draped fishing net panel (sage/sea-green woven mesh look)
        BiomeMeshPrimitives.addBox(rockMb, cx, groundY + 0.32f, cz, 0.14f, 1.68f, 3.25f, yawRad, 0.22f, 0.48f, 0.42f, 0.95f)
        // Row of bright orange cork float buoys across top & bottom net edge
        for (k in -2..2) {
            BiomeMeshPrimitives.addBox(woodMb, cx + fx * (k * 0.68f), groundY + 1.88f, cz + fz * (k * 0.68f), 0.20f, 0.16f, 0.20f, yawRad, 1.52f, 0.56f, 0.16f, 0.72f)
        }
        // Secondary piled net heap right beside the rack
        BiomeMeshPrimitives.addBox(rockMb, cx + fx * 2.2f, groundY, cz + fz * 2.2f, 1.65f, 0.52f, 1.45f, yawRad + 0.4f, 0.18f, 0.44f, 0.38f, 0.96f)
    }

    /** Adds quay mooring bollards, stacked blue/orange fish crates, and slack hemp rope lines toward the boats. */
    fun addQuayGearCluster(
        woodMb: MeshBuilder,
        rockMb: MeshBuilder,
        qx: Float,
        qz: Float,
        groundY: Float,
        yawRad: Float,
        inX: Float,
        inZ: Float
    ) {
        val fx = sin(yawRad); val fz = cos(yawRad)
        // Heavy iron quay mooring bollard
        BiomeMeshPrimitives.addTaperedColumn(rockMb, qx, groundY, qz, 0.30f, 0.24f, 0.86f, 6, 0.18f, 0.18f, 0.20f, 0.55f)
        BiomeMeshPrimitives.addBox(rockMb, qx, groundY + 0.72f, qz, 0.62f, 0.16f, 0.30f, yawRad, 0.16f, 0.16f, 0.18f, 0.52f)
        // Slack hemp mooring line angling out toward the moored blue boat tier
        val ropeMidX = qx + inX * 1.45f
        val ropeMidZ = qz + inZ * 1.45f
        BiomeMeshPrimitives.addBox(woodMb, ropeMidX, groundY * 0.46f, ropeMidZ, 2.8f, 0.08f, 0.09f, yawRad + 0.15f, 0.84f, 0.68f, 0.44f, 0.92f)
        // Stacked wooden fish crates (cobalt blue + warm pine)
        BiomeMeshPrimitives.addBox(woodMb, qx + fx * 1.15f, groundY, qz + fz * 1.15f, 0.92f, 0.52f, 0.66f, yawRad, 0.12f, 0.46f, 0.96f, 0.68f)
        BiomeMeshPrimitives.addBox(woodMb, qx + fx * 1.18f, groundY + 0.52f, qz + fz * 1.18f, 0.88f, 0.48f, 0.62f, yawRad + 0.25f, 0.82f, 0.62f, 0.36f, 0.82f)
        BiomeMeshPrimitives.addBox(woodMb, qx - fx * 0.95f, groundY, qz - fz * 0.95f, 0.86f, 0.48f, 0.64f, yawRad - 0.18f, 1.38f, 0.58f, 0.20f, 0.76f)
    }

    /**
     * Populates a full spline pass (`mainSamples` or `forkSamples`) with authentic Essaouira
     * harbour architecture, rafted blue fishing boats, quay gear, nets, and medina skyline.
     */
    fun populateHarbourPass(
        samples: List<TrackSample>,
        otherSamples: List<TrackSample>,
        bankProfile: BiomeMeshPrimitives.BankProfile,
        rockMb: MeshBuilder,
        woodMb: MeshBuilder,
        townFacadeMb: MeshBuilder,
        lampsMut: MutableList<ModelPlacement>,
        rng: Random,
        isFork: Boolean
    ): HarbourSummary {
        var boatCount = 0
        var rampartCount = 0
        var bastionCount = 0
        var netCount = 0
        var gearCount = 0
        val step = if (isFork) 6 else 4

        for (i in 0 until samples.size step step) {
            val s = samples[i]
            val yaw = atan2(s.tx, s.tz)
            val prevIdx = (i - 1 + samples.size) % samples.size
            val nextIdx = (i + 1) % samples.size
            val segLen = hypot(samples[nextIdx].x - samples[prevIdx].x, samples[nextIdx].z - samples[prevIdx].z) * 0.5f * step + 1.8f

            for (side in floatArrayOf(-1f, 1f)) {
                val skipWall = if (side < 0f) s.skipLeftWall else s.skipRightWall
                if (skipWall) continue
                val inX = -s.nx * side
                val inZ = -s.nz * side
                val faceYaw = atan2(inX, inZ)

                // Flat stone quay deck height right beside the water
                val quayOff = 2.6f
                val quayX = s.x + s.nx * side * (s.halfWidth + quayOff)
                val quayZ = s.z + s.nz * side * (s.halfWidth + quayOff)
                if (isInsideOtherWater(quayX, quayZ, otherSamples, 3.4f)) continue
                val quayY = BiomeMeshPrimitives.sampleBankHeight(quayOff, bankProfile) - 0.08f

                // 1. Rafted cobalt-blue wooden fishing boats moored together along the quay!
                // Place 2 snug rows on the wide main basin (leaving ~34m clear racing corridor!)
                val tierLimit = if (isFork) 1 else if (i % 8 == 0) 2 else 1
                for (tier in 0 until tierLimit) {
                    val distFromCenter = s.halfWidth - 1.55f - tier * 2.55f
                    if (distFromCenter < 7.5f) continue // never encroach on central racing lane
                    val bx = s.x + s.nx * side * distFromCenter
                    val bz = s.z + s.nz * side * distFromCenter
                    if (isInsideOtherWater(bx, bz, otherSamples, 2.2f)) continue
                    val boatLen = 4.9f + rng.nextFloat() * 1.9f
                    val boatBeam = 1.78f + rng.nextFloat() * 0.42f
                    val boatYaw = yaw + (rng.nextFloat() - 0.5f) * 0.14f + (if (rng.nextBoolean()) 0f else PI.toFloat())
                    val hasCabin = tier == 0 && (i % 12 == 0)
                    addBlueFishingBoat(woodMb, rockMb, bx, bz, boatYaw, boatLen, boatBeam, hasCabin, rng.nextFloat())
                    boatCount++
                }

                // 2. Quay mooring bollards, hemp lines & fish crates
                if (i % 8 == 0) {
                    addQuayGearCluster(woodMb, rockMb, quayX, quayZ, quayY, yaw, inX, inZ)
                    gearCount++
                }

                // 3. Harbour street lamps grounded on the stone quay
                if (i % 16 == 0) {
                    lampsMut.add(ModelPlacement(quayX, quayY - 0.04f, quayZ, faceYaw * 180f / PI.toFloat(), 1.32f))
                    BiomeMeshPrimitives.addBox(woodMb, quayX, quayY + 4.82f, quayZ, 0.38f, 0.38f, 0.38f, yaw, 2.2f, 1.85f, 1.15f, 0.2f)
                }

                // 4. Draped & piled fishing nets along the stone quay edge
                if (i % 12 == 4) {
                    val nOff = 4.4f
                    val nx = s.x + s.nx * side * (s.halfWidth + nOff)
                    val nz = s.z + s.nz * side * (s.halfWidth + nOff)
                    if (!isInsideOtherWater(nx, nz, otherSamples, 3.6f)) {
                        addFishingNetStation(woodMb, rockMb, nx, nz, quayY, yaw)
                        netCount++
                    }
                }

                // 5. Iconic Essaouira warm ochre stone ramparts lining the harbour behind the quay
                val wallOff = 9.4f
                val wx = s.x + s.nx * side * (s.halfWidth + wallOff)
                val wz = s.z + s.nz * side * (s.halfWidth + wallOff)
                if (!isInsideOtherWater(wx, wz, otherSamples, 4.4f)) {
                    val wallY = BiomeMeshPrimitives.sampleBankHeight(wallOff, bankProfile) - 0.25f
                    if (i % 24 == 0 && !isFork) {
                        addBastionTower(rockMb, woodMb, wx, wz, wallY, yaw, inX, inZ, height = 10.5f + rng.nextFloat() * 2.5f)
                        bastionCount++
                    } else {
                        addRampartWall(rockMb, wx, wz, wallY, yaw, segLen.coerceIn(7f, 19f), wallHeight = 6.2f)
                        rampartCount++
                    }
                }

                // 6. Whitewashed medina houses with Essaouira blue shutters rising behind the ramparts
                if (i % 8 == 0 && !isFork) {
                    val mOff = 19.5f + rng.nextFloat() * 6.5f
                    val mx = s.x + s.nx * side * (s.halfWidth + mOff)
                    val mz = s.z + s.nz * side * (s.halfWidth + mOff)
                    if (!isInsideOtherWater(mx, mz, otherSamples, 5.2f)) {
                        val my = BiomeMeshPrimitives.sampleBankHeight(mOff, bankProfile) - 0.25f
                        addMedinaHouse(
                            townFacadeMb, rockMb, woodMb, mx, mz, my, faceYaw, inX, inZ,
                            w = 8.4f + rng.nextFloat() * 4.4f,
                            h = 8.8f + rng.nextFloat() * 8.5f,
                            d = 7.6f + rng.nextFloat() * 3.8f
                        )
                    }
                }
            }
        }
        return HarbourSummary(boatCount, rampartCount, bastionCount, netCount, gearCount)
    }

    /** Adds an authentic arched stone Porte de la Marine harbour sea-gate spanning across Track #5. */
    fun addHarbourSeaGate(samples: List<TrackSample>, rockMb: MeshBuilder, woodMb: MeshBuilder) {
        if (samples.size < 10) return
        val ochR = 1.20f; val ochG = 0.99f; val ochB = 0.70f
        for (idx in listOf(samples.size / 5, (samples.size * 7) / 10)) {
            val s = samples[idx]
            val yaw = atan2(s.tx, s.tz)
            val span = s.halfWidth + 8.5f
            for (side in floatArrayOf(-1f, 1f)) {
                val tx = s.x + s.nx * side * span
                val tz = s.z + s.nz * side * span
                BiomeMeshPrimitives.addBox(rockMb, tx, -2.0f, tz, 6.2f, 20.5f, 6.6f, yaw, ochR, ochG, ochB, 0.85f)
                BiomeMeshPrimitives.addBox(woodMb, tx - s.nx * side * 3.12f, 7.2f, tz - s.nz * side * 3.12f, 0.22f, 2.6f, 2.0f, yaw, 0.12f, 0.44f, 0.98f, 0.58f)
            }
            // Overhead carved stone arch span with battlements
            BiomeMeshPrimitives.addArchSpan(rockMb, s.x, s.z, s.nx, s.nz, span, 14.2f, 2.8f, 6.4f, ochR, ochG, ochB, 0.84f)
            BiomeMeshPrimitives.addArchSpan(rockMb, s.x, s.z, s.nx, s.nz, span, 17.2f, 1.0f, 3.2f, ochR * 0.92f, ochG * 0.90f, ochB * 0.86f, 0.88f)
        }
    }

    private fun isInsideOtherWater(x: Float, z: Float, other: List<TrackSample>, pad: Float): Boolean {
        for (o in other) {
            if (hypot(x - o.x, z - o.z) < o.halfWidth + pad) return true
        }
        return false
    }
}
