package com.example.game.core

import androidx.compose.runtime.Immutable
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/**
 * Combat weapons & rare power-ups granted by the 5 item-box zones per lap.
 */
enum class CombatItem(
    val id: String,
    val rarityWeight: Int,
    val colorRgb: Int,
    val tintR: Float,
    val tintG: Float,
    val tintB: Float
) {
    STICK_MELEE("stick_melee", 30, 0xFFF59E38.toInt(), 0.96f, 0.64f, 0.24f),         // Common: melee stick swing
    PUSH_BLAST("push_blast", 27, 0xFF31D5DE.toInt(), 0.25f, 0.90f, 1.00f),           // Common: radial knockback wave
    SHIELD("shield", 21, 0xFF38E8C6.toInt(), 0.26f, 0.96f, 0.80f),                   // Uncommon: 6s protective bubble
    HOMING_MISSILE("homing_missile", 15, 0xFF2FA8FF.toInt(), 0.22f, 0.72f, 1.00f),   // Rare: homing water missile
    ARENA_DOMAIN("arena_domain", 5, 0xFFAD5CEB.toInt(), 0.78f, 0.36f, 1.00f),        // Very Rare: warning + dome toss
    SEA_GUARDIAN("sea_guardian", 2, 0xFF2EF2B8.toInt(), 0.18f, 0.96f, 0.78f)         // Legendary (rarest): giant serpent ride
}

data class ItemBox(
    val id: Int,
    val zoneIndex: Int,
    val x: Float,
    val z: Float,
    var respawnTimer: Float = 0f
) {
    val active: Boolean get() = respawnTimer <= 0f
}

data class CombatProjectile(
    val id: Int,
    var x: Float,
    var y: Float,
    var z: Float,
    var vx: Float,
    var vz: Float,
    var yawRad: Float = 0f,
    var targetRivalId: Int = -1,
    var lifeSec: Float = 6f,
    var trailTimer: Float = 0f
)

data class CombatShockwave(
    val x: Float,
    val y: Float,
    val z: Float,
    var radius: Float,
    val maxRadius: Float,
    var lifeSec: Float,
    val maxLifeSec: Float,
    val r: Float,
    val g: Float,
    val b: Float
)

@Immutable
data class CombatSnapshot(
    val heldItem: CombatItem? = null,
    val shieldTimeLeft: Float = 0f,
    val meleeActive: Boolean = false,
    val domainWarningLeft: Float = 0f,
    val domeTimeLeft: Float = 0f,
    val domainX: Float = 0f,
    val domainZ: Float = 0f,
    val domainRadius: Float = CombatManager.DOMAIN_RADIUS,
    val seaGuardianTimeLeft: Float = 0f,
    val activeBoxes: Int = 0
)

/**
 * Pure-Kotlin combat orchestrator:
 * - Places 5 item-box zones per lap (2 glowing floating crates per zone = 10 boxes) on any RaceTrack
 * - Weighted pickups: Stick Melee (30%), Push Blast (28%), Shield (22%), Homing Water Missile (15%),
 *   Domain Power (5%)
 * - Domain Power operates in two phases inside a clearly marked fixed-world circle:
 *   1. Warning telegraph (1.4s): pulsing ground boundary + countdown warning
 *   2. Dome eruption (2.8s): cinematic hemisphere dome; ONLY rivals inside DOMAIN_RADIUS are thrown
 *      airborne into the water; rivals outside are completely untouched.
 */
class CombatManager(
    private val onPickup: (CombatItem) -> Unit = {},
    private val onItemUsed: (CombatItem) -> Unit = {},
    private val onRivalHit: (rivalName: String, item: CombatItem) -> Unit = { _, _ -> },
    private val onSplash: (x: Float, y: Float, z: Float, intensity: Float) -> Unit = { _, _, _, _ -> },
    private val onDomainWarning: (warningSec: Float) -> Unit = {},
    private val onDomainErupt: () -> Unit = {},
    private val onSeaGuardianRise: () -> Unit = {}
) {
    companion object {
        const val DOMAIN_RADIUS = 13.5f
        const val DOMAIN_WARNING_SEC = 1.4f
        const val DOMAIN_ACTIVE_SEC = 2.8f
        const val SEA_GUARDIAN_SEC = 5.5f
    }

    val boxes: MutableList<ItemBox> = mutableListOf()
    val projectiles: MutableList<CombatProjectile> = mutableListOf()
    val shockwaves: MutableList<CombatShockwave> = mutableListOf()

    var heldItem: CombatItem? = null
        private set

    // Stick melee swing animation timer (0.45s sweep around player)
    var meleeSwingTimer: Float = 0f
        private set
    val meleeSwingDuration: Float = 0.45f
    val meleeActive: Boolean get() = meleeSwingTimer > 0f

    // Dedicated protective Shield bubble timer (6.0s)
    var shieldTimer: Float = 0f
        private set
    val shieldActive: Boolean get() = shieldTimer > 0f

    // Very rare Domain Power two-phase state (fixed-world limited circle)
    var domainWarningTimer: Float = 0f
        private set
    var arenaDomeTimer: Float = 0f
        private set
    var domainX: Float = 0f
        private set
    var domainZ: Float = 0f
        private set
    val domainWarningActive: Boolean get() = domainWarningTimer > 0f
    val arenaDomeActive: Boolean get() = arenaDomeTimer > 0f
    private val domainLaunchedRivalIds: MutableSet<Int> = mutableSetOf()

    // Legendary rarest surprise: Sea Guardian giant water serpent ride
    var seaGuardianTimer: Float = 0f
        private set
    val seaGuardianActive: Boolean get() = seaGuardianTimer > 0f
    private var guardianWakeTimer: Float = 0f

    private var nextProjectileId = 1
    private val rng = Random(2026)

    fun resetForTrack(track: RaceTrack) {
        boxes.clear()
        projectiles.clear()
        shockwaves.clear()
        heldItem = null
        meleeSwingTimer = 0f
        shieldTimer = 0f
        domainWarningTimer = 0f
        arenaDomeTimer = 0f
        domainLaunchedRivalIds.clear()
        seaGuardianTimer = 0f
        guardianWakeTimer = 0f

        val zoneFractions = floatArrayOf(0.14f, 0.32f, 0.50f, 0.68f, 0.86f)
        var id = 0
        for ((zIdx, frac) in zoneFractions.withIndex()) {
            val targetDist = frac * track.mainLength
            val sample = track.mainSamples.minByOrNull { abs(it.dist - targetDist) } ?: continue
            val latSpan = (sample.halfWidth * 0.42f).coerceIn(3.8f, 9.0f)
            for (side in floatArrayOf(-1f, 1f)) {
                boxes.add(
                    ItemBox(
                        id = id++,
                        zoneIndex = zIdx,
                        x = sample.x + sample.nx * side * latSpan,
                        z = sample.z + sample.nz * side * latSpan
                    )
                )
            }
        }
    }

    fun rollItem(rngOverride: Random = rng): CombatItem {
        val totalWeight = CombatItem.entries.sumOf { it.rarityWeight }
        var pick = rngOverride.nextInt(totalWeight)
        for (item in CombatItem.entries) {
            pick -= item.rarityWeight
            if (pick < 0) return item
        }
        return CombatItem.PUSH_BLAST
    }

    fun grantItem(item: CombatItem) {
        heldItem = item
        onPickup(item)
    }

    fun useHeldItem(playerSki: JetSkiPhysics, raceManager: RaceManager): CombatItem? {
        val item = heldItem ?: return null
        heldItem = null
        val fx = sin(playerSki.yawRad)
        val fz = kotlin.math.cos(playerSki.yawRad)

        when (item) {
            CombatItem.STICK_MELEE -> {
                meleeSwingTimer = meleeSwingDuration
                onSplash(playerSki.x + fx * 2.5f, playerSki.y + 0.3f, playerSki.z + fz * 2.5f, 1.0f)
                shockwaves.add(
                    CombatShockwave(
                        x = playerSki.x, y = playerSki.y + 0.55f, z = playerSki.z,
                        radius = 1.2f, maxRadius = 8.5f, lifeSec = 0.34f, maxLifeSec = 0.34f,
                        r = item.tintR, g = item.tintG, b = item.tintB
                    )
                )
                for (r in raceManager.rivals) {
                    val dx = r.x - playerSki.x
                    val dz = r.z - playerSki.z
                    val d = hypot(dx, dz)
                    if (d in 0.01f..8.5f) {
                        val dotFwd = (dx * fx + dz * fz) / d
                        if (dotFwd > -0.35f || d < 4.0f) {
                            val nx = dx / d
                            val nz = dz / d
                            r.x += nx * 4.4f
                            r.z += nz * 4.4f
                            r.speed *= 0.42f
                            r.vy = 5.6f
                            r.isAirborne = true
                            r.rollDeg = if (nx >= 0f) 42f else -42f
                            raceManager.recordCombatKnockout()
                            onSplash(r.x, r.y, r.z, 1.2f)
                            onRivalHit(r.name, item)
                        }
                    }
                }
            }
            CombatItem.PUSH_BLAST -> {
                shockwaves.add(
                    CombatShockwave(
                        x = playerSki.x, y = playerSki.y + 0.5f, z = playerSki.z,
                        radius = 1.6f, maxRadius = 15.0f, lifeSec = 0.55f, maxLifeSec = 0.55f,
                        r = item.tintR, g = item.tintG, b = item.tintB
                    )
                )
                onSplash(playerSki.x, playerSki.y, playerSki.z, 1.3f)
                for (r in raceManager.rivals) {
                    val dx = r.x - playerSki.x
                    val dz = r.z - playerSki.z
                    val d = hypot(dx, dz)
                    if (d in 0.01f..15.0f) {
                        val nx = dx / d
                        val nz = dz / d
                        r.x += nx * 5.6f
                        r.z += nz * 5.6f
                        r.speed *= 0.45f
                        r.vy = 5.8f
                        r.isAirborne = true
                        r.rollDeg = if (nx >= 0f) 34f else -34f
                        raceManager.recordCombatKnockout()
                        onRivalHit(r.name, item)
                    }
                }
            }
            CombatItem.SHIELD -> {
                shieldTimer = 6.0f
                shockwaves.add(
                    CombatShockwave(
                        x = playerSki.x, y = playerSki.y + 0.6f, z = playerSki.z,
                        radius = 1.2f, maxRadius = 4.6f, lifeSec = 0.40f, maxLifeSec = 0.40f,
                        r = item.tintR, g = item.tintG, b = item.tintB
                    )
                )
                onSplash(playerSki.x, playerSki.y, playerSki.z, 0.9f)
            }
            CombatItem.HOMING_MISSILE -> {
                val ahead = raceManager.rivals.filter { r ->
                    val dx = r.x - playerSki.x
                    val dz = r.z - playerSki.z
                    dx * fx + dz * fz > 0f
                }
                val target = (ahead.ifEmpty { raceManager.rivals }).minByOrNull { r ->
                    hypot(r.x - playerSki.x, r.z - playerSki.z)
                }
                val shotSpd = 56.0f
                projectiles.add(
                    CombatProjectile(
                        id = nextProjectileId++,
                        x = playerSki.x + fx * 2.8f,
                        y = playerSki.y + 0.85f,
                        z = playerSki.z + fz * 2.8f,
                        vx = fx * shotSpd,
                        vz = fz * shotSpd,
                        yawRad = playerSki.yawRad,
                        targetRivalId = target?.id ?: -1,
                        lifeSec = 5.5f
                    )
                )
                onSplash(playerSki.x + fx * 2.4f, playerSki.y + 0.3f, playerSki.z + fz * 2.4f, 0.95f)
            }
            CombatItem.ARENA_DOMAIN -> {
                // Phase 1: Anchor fixed-world circle of limited radius and trigger WARNING telegraph!
                domainX = playerSki.x
                domainZ = playerSki.z
                domainWarningTimer = DOMAIN_WARNING_SEC
                arenaDomeTimer = 0f
                domainLaunchedRivalIds.clear()
                shockwaves.add(
                    CombatShockwave(
                        x = domainX, y = 0.45f, z = domainZ,
                        radius = DOMAIN_RADIUS, maxRadius = DOMAIN_RADIUS * 1.05f,
                        lifeSec = DOMAIN_WARNING_SEC, maxLifeSec = DOMAIN_WARNING_SEC,
                        r = 1.0f, g = 0.24f, b = 0.44f
                    )
                )
                onDomainWarning(DOMAIN_WARNING_SEC)
            }
            CombatItem.SEA_GUARDIAN -> {
                seaGuardianTimer = SEA_GUARDIAN_SEC
                guardianWakeTimer = 0f
                playerSki.cameraShake = maxOf(playerSki.cameraShake, 0.85f)
                shockwaves.add(
                    CombatShockwave(
                        x = playerSki.x, y = 0.55f, z = playerSki.z,
                        radius = 2.0f, maxRadius = 18.0f,
                        lifeSec = 0.85f, maxLifeSec = 0.85f,
                        r = 0.20f, g = 0.98f, b = 0.80f
                    )
                )
                onSplash(playerSki.x, 0.5f, playerSki.z, 2.0f)
                onSeaGuardianRise()
            }
        }
        onItemUsed(item)
        return item
    }

    fun step(dt: Float, playerSki: JetSkiPhysics, raceManager: RaceManager, isRacing: Boolean) {
        if (!isRacing) return

        if (meleeSwingTimer > 0f) {
            meleeSwingTimer = (meleeSwingTimer - dt).coerceAtLeast(0f)
        }

        // 1. Respawn & collect floating item boxes
        for (b in boxes) {
            if (b.respawnTimer > 0f) {
                b.respawnTimer = (b.respawnTimer - dt).coerceAtLeast(0f)
                continue
            }
            if (heldItem == null) {
                val d = hypot(playerSki.x - b.x, playerSki.z - b.z)
                if (d < 3.6f) {
                    b.respawnTimer = 6.0f
                    val rolled = rollItem()
                    heldItem = rolled
                    onPickup(rolled)
                    onSplash(b.x, 0.4f, b.z, 0.8f)
                }
            }
        }

        // 2. Protective Shield deflects ramming rivals on close contact
        if (shieldTimer > 0f) {
            shieldTimer = (shieldTimer - dt).coerceAtLeast(0f)
            val shieldRadius = 3.2f
            for (r in raceManager.rivals) {
                val dx = r.x - playerSki.x
                val dz = r.z - playerSki.z
                val d = hypot(dx, dz)
                if (d in 0.01f..shieldRadius) {
                    val nx = dx / d
                    val nz = dz / d
                    r.x = playerSki.x + nx * (shieldRadius + 1.8f)
                    r.z = playerSki.z + nz * (shieldRadius + 1.8f)
                    r.speed *= 0.55f
                    r.vy = 4.2f
                    r.isAirborne = true
                    onSplash(r.x, r.y, r.z, 1.0f)
                    onRivalHit(r.name, CombatItem.SHIELD)
                }
            }
        }

        // 3. Domain Power Phase A (Warning countdown) -> Phase B (Cinematic Dome eruption)
        if (domainWarningTimer > 0f) {
            domainWarningTimer = (domainWarningTimer - dt).coerceAtLeast(0f)
            if (domainWarningTimer <= 0f) {
                // Erupt! Open cinematic dome over (domainX, domainZ)
                arenaDomeTimer = DOMAIN_ACTIVE_SEC
                domainLaunchedRivalIds.clear()
                playerSki.cameraShake = maxOf(playerSki.cameraShake, 0.75f)
                shockwaves.add(
                    CombatShockwave(
                        x = domainX, y = 0.75f, z = domainZ,
                        radius = 2.0f, maxRadius = DOMAIN_RADIUS * 1.15f,
                        lifeSec = 0.75f, maxLifeSec = 0.75f,
                        r = 0.82f, g = 0.34f, b = 1.0f
                    )
                )
                onSplash(domainX, 0.6f, domainZ, 1.8f)
                onDomainErupt()
                launchRivalsInsideDomain(raceManager)
            }
        } else if (arenaDomeTimer > 0f) {
            arenaDomeTimer = (arenaDomeTimer - dt).coerceAtLeast(0f)
            launchRivalsInsideDomain(raceManager)
        }

        // 3b. Legendary Sea Guardian serpent carry & rival knock-aside + giant wake bursts
        if (seaGuardianTimer > 0f) {
            seaGuardianTimer = (seaGuardianTimer - dt).coerceAtLeast(0f)
            guardianWakeTimer -= dt
            if (guardianWakeTimer <= 0f) {
                guardianWakeTimer = 0.11f
                onSplash(playerSki.x, 0.4f, playerSki.z, 1.15f)
            }
            val serpentClearRadius = 6.5f
            for (r in raceManager.rivals) {
                val dx = r.x - playerSki.x
                val dz = r.z - playerSki.z
                val d = hypot(dx, dz)
                if (d in 0.01f..serpentClearRadius) {
                    val nx = dx / d
                    val nz = dz / d
                    r.x = playerSki.x + nx * (serpentClearRadius + 2.4f)
                    r.z = playerSki.z + nz * (serpentClearRadius + 2.4f)
                    r.speed *= 0.35f
                    r.vy = 8.4f
                    r.isAirborne = true
                    r.rollDeg = if (nx >= 0f) 48f else -48f
                    raceManager.recordCombatKnockout()
                    onSplash(r.x, r.y, r.z, 1.6f)
                    onRivalHit(r.name, CombatItem.SEA_GUARDIAN)
                }
            }
        }

        // 4. Step homing water missiles with splash wake pulses
        val pIter = projectiles.iterator()
        while (pIter.hasNext()) {
            val pr = pIter.next()
            pr.lifeSec -= dt
            if (pr.lifeSec <= 0f) {
                pIter.remove()
                continue
            }
            val target = raceManager.rivals.firstOrNull { it.id == pr.targetRivalId }
                ?: raceManager.rivals.minByOrNull { hypot(it.x - pr.x, it.z - pr.z) }
            if (target != null) {
                val dx = target.x - pr.x
                val dz = target.z - pr.z
                val d = hypot(dx, dz).coerceAtLeast(0.01f)
                val desiredSpeed = 56.0f
                val tx = (dx / d) * desiredSpeed
                val tz = (dz / d) * desiredSpeed
                pr.vx += (tx - pr.vx) * (dt * 8.5f).coerceAtMost(1f)
                pr.vz += (tz - pr.vz) * (dt * 8.5f).coerceAtMost(1f)
            }
            pr.x += pr.vx * dt
            pr.z += pr.vz * dt
            pr.yawRad = atan2(pr.vx, pr.vz)
            pr.y = 0.85f + sin(pr.lifeSec * 13f) * 0.14f
            pr.trailTimer -= dt
            if (pr.trailTimer <= 0f) {
                pr.trailTimer = 0.08f
                onSplash(pr.x, 0.25f, pr.z, 0.35f)
            }

            var consumed = false
            for (r in raceManager.rivals) {
                val d = hypot(r.x - pr.x, r.z - pr.z)
                if (d < 3.4f) {
                    consumed = true
                    r.speed *= 0.28f
                    r.vy = 7.2f
                    r.isAirborne = true
                    r.rollDeg = 40f
                    raceManager.recordCombatKnockout()
                    shockwaves.add(
                        CombatShockwave(r.x, r.y + 0.6f, r.z, 1.0f, 8.8f, 0.45f, 0.45f, 0.24f, 0.78f, 1.0f)
                    )
                    onSplash(r.x, r.y, r.z, 1.5f)
                    onRivalHit(r.name, CombatItem.HOMING_MISSILE)
                    break
                }
            }
            if (consumed) pIter.remove()
        }

        // 5. Expand & fade visual shockwave rings
        val sIter = shockwaves.iterator()
        while (sIter.hasNext()) {
            val sw = sIter.next()
            sw.lifeSec -= dt
            if (sw.lifeSec <= 0f) {
                sIter.remove()
                continue
            }
            val frac = 1f - (sw.lifeSec / sw.maxLifeSec)
            sw.radius = if (sw.maxRadius <= sw.radius) sw.maxRadius else 1.0f + (sw.maxRadius - 1.0f) * frac
        }
    }

    /** Throws ONLY rivals strictly inside the fixed-world Domain circle up into the air & water! */
    private fun launchRivalsInsideDomain(raceManager: RaceManager) {
        for (r in raceManager.rivals) {
            if (r.id in domainLaunchedRivalIds) continue
            val dx = r.x - domainX
            val dz = r.z - domainZ
            val d = hypot(dx, dz)
            if (d <= DOMAIN_RADIUS) {
                domainLaunchedRivalIds.add(r.id)
                val nx = if (d > 0.01f) dx / d else 1f
                val nz = if (d > 0.01f) dz / d else 0f
                // Thrown off their spot toward the dome edge, straight up into air, then splashing into water
                r.x = domainX + nx * (DOMAIN_RADIUS + 2.2f)
                r.z = domainZ + nz * (DOMAIN_RADIUS + 2.2f)
                r.speed *= 0.25f
                r.vy = 10.6f
                r.isAirborne = true
                r.rollDeg = if (nx >= 0f) 56f else -56f
                r.pitchDeg = 28f
                raceManager.recordCombatKnockout()
                onSplash(r.x, 0.5f, r.z, 1.8f)
                onRivalHit(r.name, CombatItem.ARENA_DOMAIN)
            }
        }
    }

    fun snapshot(): CombatSnapshot = CombatSnapshot(
        heldItem = heldItem,
        shieldTimeLeft = shieldTimer,
        meleeActive = meleeActive,
        domainWarningLeft = domainWarningTimer,
        domeTimeLeft = arenaDomeTimer,
        domainX = domainX,
        domainZ = domainZ,
        domainRadius = DOMAIN_RADIUS,
        seaGuardianTimeLeft = seaGuardianTimer,
        activeBoxes = boxes.count { it.active }
    )
}
