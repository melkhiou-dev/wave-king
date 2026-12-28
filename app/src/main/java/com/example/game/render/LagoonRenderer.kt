package com.example.game.render

import android.content.Context
import android.opengl.GLES30
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.game.core.CameraMode
import com.example.game.core.CharacterCatalog
import com.example.game.core.CombatItem
import com.example.game.core.CombatManager
import com.example.game.core.CombatSnapshot
import com.example.game.core.ControlInput
import com.example.game.core.GraphicsQuality
import com.example.game.core.HudSnapshot
import com.example.game.core.JetSkiPhysics
import com.example.game.core.RaceManager
import com.example.game.core.RacePhase
import com.example.game.core.SkinCatalog
import com.example.game.core.TimeOfDay
import com.example.game.core.TrackRegistry
import com.example.game.core.TrainingManager
import com.example.game.core.TrainingMode
import com.example.game.core.TrainingSnapshot
import com.example.game.core.WaterAudioEngine
import com.example.game.core.WavePhysics
import com.example.game.core.WorldTracks
import java.util.Locale
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

class LagoonRenderer(
    private val context: Context,
    private val input: ControlInput,
    private val audio: WaterAudioEngine,
    private val onHudUpdate: (HudSnapshot) -> Unit
) : GLSurfaceView.Renderer {

    private var shadowProg: ShaderProgram? = null
    private var skyProg: ShaderProgram? = null
    private var waterProg: ShaderProgram? = null
    private var worldProg: ShaderProgram? = null
    private var pbrWorldProg: ShaderProgram? = null
    private var vehicleProg: ShaderProgram? = null
    private var wakeProg: ShaderProgram? = null
    private var shoreFoamProg: ShaderProgram? = null
    private var particleProg: ShaderProgram? = null
    private var energyShieldProg: ShaderProgram? = null
    private var floodlightLampProg: ShaderProgram? = null
    private var floodlightBeamProg: ShaderProgram? = null

    private var shadowMap: ShadowMap? = null
    private var planarReflection: PlanarReflectionPass? = null
    private var textures: TextureBundle? = null
    private var amazonHdriTex: Int = 0
    private var veniceHdriTex: Int = 0
    private var fabricMat: PbrMaterialTex? = null
    private var facadeTex: FacadePbrTextures? = null

    private var skyMesh: GpuMesh? = null
    private var waterMesh: GpuMesh? = null
    private var veniceMeshes: VeniceSceneMeshes? = null
    private var amazonMeshes: AmazonSceneMeshes? = null
    private var activeBiomeScene: BiomeSceneMeshes? = null
    private var jetSkiMeshes: JetSkiMeshes? = null
    private var extraJetSkiMeshes: ExtraDetailJetSkiMeshes? = null
    private var proRiderMeshes: ProRiderMeshes? = null
    private var warriorMeshes: WarriorMeshes? = null
    private var trainingRingMesh: TrainingRingMesh? = null
    private var combatMeshes: CombatMeshBundle? = null
    private var seaGuardianMesh: SeaGuardianMesh? = null
    private var wakeRibbon: WakeRibbon? = null
    private val rivalWakeRibbons = mutableListOf<WakeRibbon>()
    private var shoreFoam: ShoreAndRockFoam? = null
    private var shoreFoamTrackId = -1
    private var stadiumFloodlights: StadiumFloodlightSystem? = null
    private var floodlightsTrackId = -1
    private var spraySystem: SprayParticleSystem? = null
    private var rainMistSystem: RainMistSystem? = null

    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val viewProjMatrix = FloatArray(16)
    private val viewRotOnly = FloatArray(16)
    private val viewProjRot = FloatArray(16)
    private val savedViewProj = FloatArray(16)
    private val savedViewProjRot = FloatArray(16)
    private var clipBelowY = -999f
    private val modelMatrix = FloatArray(16)
    private val childMatrix = FloatArray(16)
    private val barModelMatrix = FloatArray(16)
    private val riderModelMatrix = FloatArray(16)
    private val armSegMatrix = FloatArray(16)
    private val armWorldMatrix = FloatArray(16)
    private val identityMatrix = FloatArray(16)
    private val playerWaveAbsorber = RiderRigMath.WaveAbsorber()

    private var viewportW = 1280
    private var viewportH = 720
    private var started = false
    private var appliedQuality = GraphicsQuality.HIGH
    private var appliedTrackId = 1
    private var cameraMode = CameraMode.CHASE_CLOSE
    private var bannerText: String? = null
    private var bannerGold = false
    private var bannerTimer = 0f
    private var bannerId = 0

    // Spring-damped camera state
    private var camX = 4.5f
    private var camY = 3.2f
    private var camZ = 14.0f
    private var lookX = 0f
    private var lookY = 1.1f
    private var lookZ = 4.0f
    private var aspect = 16f / 9f
    private var currentFov = 62f

    private var lastFrameNs = 0L
    private var elapsedSec = 0f
    private var hudAccum = 0f
    private var fpsFrames = 0
    private var fpsTimer = 0f
    private var currentFps = 60
    private var shopOrbitAngle = 0f
    private var previewNitroTimer = 0f
    private var prevSkiVy = 0f
    private var waveHitCooldown = 0f

    val physics: JetSkiPhysics = JetSkiPhysics(
        onSplashdown = { intensity, airTime ->
            audio.playSplash(intensity)
            spraySystem?.emitSplashBurst(physicsX(), physicsY(), physicsZ(), intensity, physics.normalizedSpeed)
            if (airTime >= 0.45f) {
                showBanner(String.format(Locale.US, "AIR %.1fs", airTime), gold = true)
            }
        },
        onBump = { intensity ->
            audio.playBump(intensity)
        },
        onLapComplete = { completedLap, lapMs ->
            showBanner(String.format(Locale.US, "LAP %d · %s", completedLap, formatTime(lapMs)), gold = true)
        },
        onForkEnter = {
            showBanner(TrackRegistry.activeTrack.forkBannerLabel, gold = false)
        },
        onObstacleSmash = { sx, sy, sz ->
            audio.playSplash(1.0f)
            audio.playBump(0.82f)
            spraySystem?.emitSplashBurst(sx, sy, sz, 1.8f)
            showBanner("SEA GUARDIAN SMASH!", gold = true)
        }
    )

    private fun physicsX(): Float = physics.x
    private fun physicsY(): Float = physics.y
    private fun physicsZ(): Float = physics.z

    private val raceManager: RaceManager = RaceManager(
        onStartBeep = { isGo ->
            audio.playStartBeep(isGo)
            if (isGo) showBanner("GO!", gold = true)
        },
        onNitroEvent = { label ->
            showBanner("$label · NITRO +", gold = false)
        },
        onRaceFinished = { pos ->
            audio.playStartBeep(true)
            showBanner("FINISH · P$pos", gold = true)
        }
    )

    private val trainingManager: TrainingManager = TrainingManager(
        onRingPassed = { passed, total ->
            audio.playStartBeep(passed == total)
            spraySystem?.emitSplashBurst(physicsX(), physicsY(), physicsZ(), 0.9f)
            if (passed == total) {
                showBanner("TRAINING COMPLETE!", gold = true)
            } else {
                showBanner("RING $passed / $total", gold = true)
            }
        },
        onRingMissed = { ringNum, wrongOrder ->
            audio.playBump(0.65f)
            if (wrongOrder) {
                showBanner("WRONG ORDER · RING $ringNum", gold = true)
            } else {
                showBanner("MISSED · GO BACK", gold = true)
            }
        },
        onTutorialComplete = { _, _ ->
            audio.playStartBeep(true)
        }
    )
    private var latestTrainingSnap: TrainingSnapshot = TrainingSnapshot()

    private val combatManager: CombatManager = CombatManager(
        onPickup = { item ->
            audio.playTick()
            val banner = when (item) {
                CombatItem.STICK_MELEE -> "ITEM · STICK MELEE"
                CombatItem.PUSH_BLAST -> "ITEM · PUSH BLAST"
                CombatItem.SHIELD -> "ITEM · SHIELD"
                CombatItem.HOMING_MISSILE -> "RARE · WATER MISSILE!"
                CombatItem.ARENA_DOMAIN -> "VERY RARE · DOMAIN POWER!"
                CombatItem.SEA_GUARDIAN -> "★ LEGENDARY · SEA GUARDIAN!"
            }
            showBanner(
                banner,
                gold = item == CombatItem.HOMING_MISSILE || item == CombatItem.ARENA_DOMAIN || item == CombatItem.SEA_GUARDIAN
            )
        },
        onItemUsed = { item ->
            audio.playBump(if (item == CombatItem.ARENA_DOMAIN || item == CombatItem.SEA_GUARDIAN) 0.96f else 0.78f)
            when (item) {
                CombatItem.STICK_MELEE -> showBanner("STICK STRIKE!", gold = false)
                CombatItem.SHIELD -> showBanner("SHIELD ACTIVE!", gold = false)
                CombatItem.ARENA_DOMAIN -> {}
                CombatItem.SEA_GUARDIAN -> {}
                else -> {}
            }
        },
        onRivalHit = { name, item ->
            audio.playBump(0.95f)
            showBanner("${item.name.replace('_', ' ')}! ${name.uppercase()}", gold = true)
        },
        onSplash = { x, y, z, intensity ->
            audio.playSplash(intensity.coerceAtMost(1f))
            spraySystem?.emitSplashBurst(x, y, z, intensity)
        },
        onDomainWarning = { _ ->
            audio.playStartBeep(false)
            showBanner("⚠ DOMAIN WARNING · CLEAR ZONE!", gold = true)
        },
        onDomainErupt = {
            audio.playStartBeep(true)
            audio.playBump(1.0f)
            showBanner("DOMAIN POWER · LAUNCHED!", gold = true)
        },
        onSeaGuardianRise = {
            audio.playStartBeep(true)
            audio.playSplash(1.0f)
            showBanner("★ SEA GUARDIAN RISES!", gold = true)
        }
    )

    private fun showBanner(msg: String, gold: Boolean) {
        bannerText = msg
        bannerGold = gold
        bannerTimer = 2.6f
        bannerId++
    }

    private fun shadowResolutionFor(quality: GraphicsQuality): Int = when (quality) {
        GraphicsQuality.VERY_LOW -> 0
        GraphicsQuality.LOW -> 512
        GraphicsQuality.MEDIUM -> 1024
        GraphicsQuality.HIGH -> 1024
        GraphicsQuality.EXTRA -> 2048
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES30.glEnable(GLES30.GL_DEPTH_TEST)
        GLES30.glEnable(GLES30.GL_CULL_FACE)
        GLES30.glCullFace(GLES30.GL_BACK)
        GLES30.glClearColor(0.08f, 0.11f, 0.09f, 1f)

        Matrix.setIdentityM(identityMatrix, 0)

        shadowProg = ShaderProgram(Shaders.SHADOW_VS, Shaders.SHADOW_FS, "Shadow")
        skyProg = ShaderProgram(Shaders.SKY_VS, Shaders.SKY_FS, "Sky")
        waterProg = ShaderProgram(Shaders.WATER_VS, Shaders.WATER_FS, "Water")
        worldProg = ShaderProgram(Shaders.WORLD_VS, Shaders.WORLD_FS, "World")
        pbrWorldProg = ShaderProgram(Shaders.PBR_WORLD_VS, Shaders.PBR_WORLD_FS, "PbrWorld")
        vehicleProg = ShaderProgram(Shaders.VEHICLE_VS, Shaders.VEHICLE_FS, "Vehicle")
        wakeProg = ShaderProgram(Shaders.WAKE_VS, Shaders.WAKE_FS, "Wake")
        shoreFoamProg = ShaderProgram(Shaders.SHORE_FOAM_VS, Shaders.SHORE_FOAM_FS, "ShoreFoam")
        particleProg = ShaderProgram(Shaders.PARTICLE_VS, Shaders.PARTICLE_FS, "Particle")
        energyShieldProg = ShaderProgram(Shaders.ENERGY_SHIELD_VS, Shaders.ENERGY_SHIELD_FS, "EnergyShield")
        floodlightLampProg = ShaderProgram(Shaders.FLOODLIGHT_LAMP_VS, Shaders.FLOODLIGHT_LAMP_FS, "FloodlightLamp")
        floodlightBeamProg = ShaderProgram(Shaders.FLOODLIGHT_BEAM_VS, Shaders.FLOODLIGHT_BEAM_FS, "FloodlightBeam")

        appliedQuality = input.graphicsQuality
        val isExtraInit = appliedQuality == GraphicsQuality.EXTRA
        SceneryLod.extraDetailMode = isExtraInit
        AssetLoader.extraTexturesEnabled = isExtraInit
        shadowMap = ShadowMap(shadowResolutionFor(appliedQuality))
        planarReflection = PlanarReflectionPass()

        // Real CC0 Poly Haven HDRI skies & fabric PBR photo maps
        amazonHdriTex = AssetLoader.loadHdrRgbm(context, "hdri/amazon.hdr")
        veniceHdriTex = AssetLoader.loadHdrRgbm(context, "hdri/venice.hdr")
        fabricMat = AssetLoader.loadPbrSet(
            context, "pbr/fabric_diff.jpg", "pbr/fabric_nor.jpg", "pbr/fabric_rough.jpg"
        )
        facadeTex = FacadePbrTextures()

        val tex = TextureBundle(highRes = isExtraInit)
        textures = tex
        skyMesh = buildSkyCube()
        waterMesh = buildNonLinearWaterGrid(gridHalf = appliedQuality.gridHalf)

        // Default showcase track matches raceConfig (supports all 10 tracks!)
        appliedTrackId = input.raceConfig.trackId.coerceIn(1, 10)
        TrackRegistry.setActive(appliedTrackId)
        amazonMeshes = AmazonSceneMeshes(context)
        veniceMeshes = VeniceSceneMeshes(tex)
        shoreFoam = null
        shoreFoamTrackId = -1
        stadiumFloodlights = null
        floodlightsTrackId = -1
        ensureBiomeSceneLoaded(appliedTrackId)

        jetSkiMeshes = JetSkiMeshes()
        extraJetSkiMeshes = ExtraDetailJetSkiMeshes()
        proRiderMeshes = ProRiderMeshes()
        warriorMeshes = WarriorMeshes()
        trainingRingMesh = TrainingRingMesh()
        combatMeshes = CombatMeshBundle()
        seaGuardianMesh = SeaGuardianMesh()
        combatManager.resetForTrack(TrackRegistry.activeTrack)
        wakeRibbon = WakeRibbon(76)
        rivalWakeRibbons.forEach { it.release() }
        rivalWakeRibbons.clear()
        repeat(7) { rivalWakeRibbons.add(WakeRibbon(48)) }
        spraySystem = SprayParticleSystem(340)
        rainMistSystem = RainMistSystem(240, 34)
        physics.resetToStart()
        playerWaveAbsorber.reset()

        lastFrameNs = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        viewportW = width.coerceAtLeast(1)
        viewportH = height.coerceAtLeast(1)
        GLES30.glViewport(0, 0, viewportW, viewportH)
        aspect = viewportW.toFloat() / viewportH.toFloat()
        currentFov = if (aspect < 1.0f) 74f else 62f
        Matrix.perspectiveM(projMatrix, 0, currentFov, aspect, 0.25f, 1050f)
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val rawDt = if (lastFrameNs == 0L) 0.016f else (now - lastFrameNs) / 1_000_000_000f
        lastFrameNs = now
        val dt = rawDt.coerceIn(0.001f, 0.05f)
        elapsedSec += dt

        fpsFrames++
        fpsTimer += dt
        if (fpsTimer >= 0.5f) {
            currentFps = (fpsFrames / fpsTimer).toInt().coerceIn(1, 120)
            fpsFrames = 0
            fpsTimer = 0f
        }

        // Track switch from Track Select / Training Setup screen (even while browsing menu!)
        val requestedTrackId = when {
            input.isTraining -> if (input.trainingConfig.trackId == 9) 9 else 1
            else -> input.raceConfig.trackId.coerceIn(1, 10)
        }
        if (requestedTrackId != appliedTrackId) {
            appliedTrackId = requestedTrackId
            TrackRegistry.setActive(appliedTrackId)
            ensureBiomeSceneLoaded(appliedTrackId)
            physics.resetToStart()
            wakeRibbon?.reset()
            rivalWakeRibbons.forEach { it.reset() }
            playerWaveAbsorber.reset()
        }

        if (input.pendingStart) {
            input.pendingStart = false
            audio.playTick()
        }
        if (input.pendingStartTraining) {
            input.pendingStartTraining = false
            appliedTrackId = if (input.trainingConfig.trackId == 9) 9 else 1
            TrackRegistry.setActive(appliedTrackId)
            ensureBiomeSceneLoaded(appliedTrackId)
            trainingManager.start(input.trainingConfig, TrackRegistry.activeTrack, physics)
            latestTrainingSnap = trainingManager.snapshot(physics)
            wakeRibbon?.reset()
            rivalWakeRibbons.forEach { it.reset() }
            playerWaveAbsorber.reset()
            audio.playStartBeep(true)
            showBanner(
                if (input.trainingConfig.mode == TrainingMode.TUTORIAL) "CROSS YELLOW RINGS IN ORDER"
                else "FREE RIDE · ${TrackRegistry.activeTrack.displayTitle}",
                gold = true
            )
        }
        if (input.pendingResetToStart) {
            input.pendingResetToStart = false
            appliedTrackId = input.raceConfig.trackId.coerceIn(1, 10)
            TrackRegistry.setActive(appliedTrackId)
            ensureBiomeSceneLoaded(appliedTrackId)
            raceManager.startNewRace(input.raceConfig, physics)
            combatManager.resetForTrack(TrackRegistry.activeTrack)
            wakeRibbon?.reset()
            rivalWakeRibbons.forEach { it.reset() }
            playerWaveAbsorber.reset()
            showBanner(TrackRegistry.activeTrack.displayTitle, gold = false)
        }
        if (input.pendingReset) {
            input.pendingReset = false
            physics.resetToCanalCenter()
            wakeRibbon?.reset()
            rivalWakeRibbons.forEach { it.reset() }
            playerWaveAbsorber.reset()
            showBanner("RESET TO RIVER", gold = false)
        }
        if (input.pendingCameraCycle) {
            input.pendingCameraCycle = false
            cameraMode = cameraMode.next()
            audio.playTick()
            showBanner("CAM · ${cameraMode.labelKey}", gold = false)
        }
        if (input.pendingKick) {
            input.pendingKick = false
            if (input.isRacing) {
                val hit = raceManager.attemptKick(physics)
                if (hit != null) {
                    audio.playBump(1.0f)
                    spraySystem?.emitSplashBurst(hit.x, hit.y, hit.z, 1.15f)
                    showBanner("KICK! ${hit.name.uppercase()}", gold = true)
                } else {
                    audio.playTick()
                    showBanner("RIVAL TOO FAR", gold = false)
                }
            }
        }
        if (input.pendingUseItem) {
            input.pendingUseItem = false
            if (input.isRacing) {
                val used = combatManager.useHeldItem(physics, raceManager)
                if (used == null) audio.playTick()
            }
        }

        val targetQuality = input.graphicsQuality
        if (targetQuality != appliedQuality) {
            val wasExtra = appliedQuality == GraphicsQuality.EXTRA
            val nowExtra = targetQuality == GraphicsQuality.EXTRA
            appliedQuality = targetQuality
            SceneryLod.extraDetailMode = nowExtra
            AssetLoader.extraTexturesEnabled = nowExtra
            waterMesh?.release()
            waterMesh = buildNonLinearWaterGrid(gridHalf = targetQuality.gridHalf)
            shadowMap?.resizeIfNeeded(shadowResolutionFor(targetQuality))
            if (wasExtra != nowExtra) {
                veniceMeshes?.release()
                textures?.release()
                val newTex = TextureBundle(highRes = nowExtra)
                textures = newTex
                veniceMeshes = VeniceSceneMeshes(newTex)
            }
        }

        val activeRace = input.isRacing
        val activeTraining = input.isTraining
        val isDriving = activeRace || activeTraining
        started = isDriving
        val track = TrackRegistry.activeTrack
        val seasonIdx = if (appliedTrackId == 10) WorldTracks.seasonIndexForLap(if (activeRace) physics.lap else 1) else 0
        val baseBiome = if (appliedTrackId == 10) WorldTracks.seasonBiomeForLap(if (activeRace) physics.lap else 1) else track.biome
        val biome = input.raceConfig.timeOfDay.applyTo(baseBiome)
        val activeHdriTex = if (biome.hdriAsset.contains("amazon")) amazonHdriTex else veniceHdriTex
        val effectiveFogDensity = appliedQuality.fogDensity * biome.fogDensityMult

        if (activeRace) {
            raceManager.step(dt, elapsedSec, physics, input.combinedNitro())
            combatManager.step(dt, physics, raceManager, isRacing = raceManager.canMove())
        }

        val allowMove = when {
            activeTraining -> !trainingManager.completed
            activeRace -> raceManager.canMove()
            else -> false
        }
        val isNitroNow = when {
            activeTraining -> input.combinedNitro() && !trainingManager.completed
            activeRace -> raceManager.nitroActive || combatManager.arenaDomeActive
            else -> false
        }

        physics.step(
            dt = dt,
            timeSec = elapsedSec,
            input = input,
            active = isDriving,
            allowMove = allowMove,
            nitroBoostActive = isNitroNow,
            seaGuardianActive = activeRace && combatManager.seaGuardianActive
        )
        playerWaveAbsorber.update(dt, physics.vy, physics.isAirborne)

        if (activeTraining) {
            latestTrainingSnap = trainingManager.step(dt, physics, input.combinedNitro())
        }

        // Update animated Amazon wildlife (hanging/swimming snakes, caimans, macaws)
        if (appliedTrackId == 1) {
            val isProtected = combatManager.shieldActive || combatManager.seaGuardianActive
            amazonMeshes?.wildlife?.update(
                dt = dt,
                timeSec = elapsedSec,
                playerSki = physics,
                isRacing = activeRace && !isProtected,
                onWarning = { warn -> showBanner(warn, gold = true) },
                onHit = { hitMsg ->
                    audio.playSplash(0.85f)
                    spraySystem?.emitSplashBurst(physics.x, physics.y, physics.z, 0.9f)
                    showBanner(hitMsg, gold = true)
                }
            )
        }

        audio.updateTelemetry(
            throttle = physics.currentThrottle,
            speedNorm = physics.normalizedSpeed,
            carveNorm = (abs(physics.lateralSlip) / 10f).coerceIn(0f, 1f),
            isAirborne = physics.isAirborne,
            isPlaying = activeRace,
            isNitro = isNitroNow
        )

        if (bannerTimer > 0f) {
            bannerTimer -= dt
            if (bannerTimer <= 0f) bannerText = null
        }

        updateCamera(dt)

        val activeLoadout = input.previewLoadout ?: input.activeLoadout
        val nitroSkin = SkinCatalog.byId(activeLoadout.nitroId)
        wakeRibbon?.update(dt, elapsedSec, physics)
        if (activeRace) {
            for (i in raceManager.rivals.indices) {
                if (i >= rivalWakeRibbons.size) break
                val r = raceManager.rivals[i]
                rivalWakeRibbons[i].updatePose(
                    dt = dt,
                    timeSec = elapsedSec,
                    x = r.x,
                    z = r.z,
                    yawRad = r.yawRad,
                    speed = r.speed,
                    normalizedSpeed = (r.speed / 30f).coerceIn(0f, 1f),
                    isAirborne = r.isAirborne,
                    lateralSlip = r.rollDeg * 0.22f
                )
            }
        }
        // Wave-hit bow spray (droplets + translucent mist) when waves slam the moving hull
        if (waveHitCooldown > 0f) waveHitCooldown -= dt
        val vyImpulse = physics.vy - prevSkiVy
        prevSkiVy = physics.vy
        if (!physics.isAirborne && physics.speed > 5.0f && waveHitCooldown <= 0f) {
            val fx = sin(physics.yawRad)
            val fz = cos(physics.yawRad)
            val bowWaveH = WavePhysics.sampleHeight(physics.x + fx * 1.45f, physics.z + fz * 1.45f, elapsedSec)
            val sternWaveH = WavePhysics.sampleHeight(physics.x - fx * 1.15f, physics.z - fz * 1.15f, elapsedSec)
            val crestDelta = (bowWaveH - sternWaveH) * biome.waveScale
            if (vyImpulse > 0.35f || crestDelta > 0.14f) {
                val slamPower = ((vyImpulse * 1.35f) + crestDelta * 3.0f).coerceIn(0.45f, 1.55f)
                spraySystem?.emitWaveHitSpray(
                    physics.x, physics.y, physics.z, physics.yawRad,
                    physics.normalizedSpeed, slamPower
                )
                waveHitCooldown = 0.16f + (1f - physics.normalizedSpeed) * 0.12f
            }
        }
        if (isNitroNow) {
            spraySystem?.emitNitroJet(
                physics.x, physics.y, physics.z, physics.yawRad,
                nitroSkin.colorR, nitroSkin.colorG, nitroSkin.colorB
            )
        } else if (input.isShopPreview && input.previewNitro) {
            previewNitroTimer += dt
            if (previewNitroTimer >= 0.045f) {
                previewNitroTimer = 0f
                spraySystem?.emitNitroJet(
                    physics.x, physics.y, physics.z, physics.yawRad,
                    nitroSkin.colorR, nitroSkin.colorG, nitroSkin.colorB
                )
            }
        }
        val camRightX = viewMatrix[0]; val camRightY = viewMatrix[4]; val camRightZ = viewMatrix[8]
        val camUpX = viewMatrix[1]; val camUpY = viewMatrix[5]; val camUpZ = viewMatrix[9]
        spraySystem?.update(dt, physics, camRightX, camRightY, camRightZ, camUpX, camUpY, camUpZ)
        rainMistSystem?.update(
            dt = dt,
            centerX = physics.x, centerZ = physics.z,
            camRightX = camRightX, camRightY = camRightY, camRightZ = camRightZ,
            intensity = biome.rainIntensity,
            qualityScale = appliedQuality.waterDetailScale
        )

        // Update directional soft shadow map pass around player
        val sm = shadowMap
        if (sm != null && sm.enabled) {
            sm.updateLightMatrix(physics.x, physics.z, biome.sunDir, radius = 52f)
            renderShadowPass(sm)
        }

        // Camera projection with subtle nitro FOV surge
        val baseFov = if (aspect < 1.0f) 74f else 62f
        val nitroZoom = if (isNitroNow) 11.5f else 0f
        val targetFov = baseFov + physics.normalizedSpeed * 8.5f + nitroZoom + (if (physics.isAirborne) 3.5f else 0f)
        currentFov += (targetFov - currentFov) * (dt * 6f).coerceAtMost(1f)
        Matrix.perspectiveM(projMatrix, 0, currentFov, aspect, 0.25f, 1050f)
        Matrix.multiplyMM(viewProjMatrix, 0, projMatrix, 0, viewMatrix, 0)

        System.arraycopy(viewMatrix, 0, viewRotOnly, 0, 16)
        viewRotOnly[12] = 0f; viewRotOnly[13] = 0f; viewRotOnly[14] = 0f
        Matrix.multiplyMM(viewProjRot, 0, projMatrix, 0, viewRotOnly, 0)

        GLES30.glClearColor(biome.fogColor[0], biome.fogColor[1], biome.fogColor[2], 1f)
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT)

        val shadowTex = sm?.depthTex ?: 0
        val useShadow = if (sm != null && sm.enabled) 1f else 0f
        val shadowTexel = sm?.texelSize() ?: 0.001f

        val isNight = input.raceConfig.timeOfDay == TimeOfDay.NIGHT
        if (isNight) {
            stadiumFloodlights?.updateNearestLights(physics.x, physics.z)
        }

        // Extra tier: render real mirrored 3D planar reflection pass before main frame
        val isExtraWaterRt = appliedQuality == GraphicsQuality.EXTRA
        val refl = planarReflection
        if (isExtraWaterRt && refl != null) {
            refl.ensureSize(viewportW, viewportH)
            refl.updateMirroredCamera(camX, camY, camZ, lookX, lookY, lookZ, projMatrix)
            System.arraycopy(viewProjMatrix, 0, savedViewProj, 0, 16)
            System.arraycopy(viewProjRot, 0, savedViewProjRot, 0, 16)
            val origCamY = camY
            System.arraycopy(refl.reflViewProjMatrix, 0, viewProjMatrix, 0, 16)
            System.arraycopy(refl.reflViewProjRot, 0, viewProjRot, 0, 16)
            camY = -origCamY
            clipBelowY = -0.05f
            refl.beginPass(biome.fogColor[0], biome.fogColor[1], biome.fogColor[2])
            when (appliedTrackId) {
                1 -> drawAmazonWorld(biome, activeHdriTex, effectiveFogDensity, sm?.lightViewProj ?: identityMatrix, shadowTex, useShadow, shadowTexel)
                9 -> drawVeniceWorld(biome, activeHdriTex, effectiveFogDensity, sm?.lightViewProj ?: identityMatrix, shadowTex, useShadow, shadowTexel)
                else -> drawCustomBiomeWorld(biome, activeHdriTex, effectiveFogDensity, sm?.lightViewProj ?: identityMatrix, shadowTex, useShadow, shadowTexel, seasonIdx)
            }
            if (isNight) {
                drawStadiumFloodlightTowers(biome, activeHdriTex, effectiveFogDensity, sm?.lightViewProj ?: identityMatrix, shadowTex, useShadow, shadowTexel)
            }
            drawJetSkiAndRider(biome, activeHdriTex, effectiveFogDensity, sm?.lightViewProj ?: identityMatrix, shadowTex, useShadow, shadowTexel)
            drawSkyDome(biome, activeHdriTex)
            if (isNight) {
                drawStadiumFloodlightLampsAndBeams(biome, effectiveFogDensity)
            }
            refl.endPass(viewportW, viewportH)
            System.arraycopy(savedViewProj, 0, viewProjMatrix, 0, 16)
            System.arraycopy(savedViewProjRot, 0, viewProjRot, 0, 16)
            camY = origCamY
            clipBelowY = -999f
            GLES30.glClearColor(biome.fogColor[0], biome.fogColor[1], biome.fogColor[2], 1f)
            GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT)
        }

        when (appliedTrackId) {
            1 -> drawAmazonWorld(biome, activeHdriTex, effectiveFogDensity, sm?.lightViewProj ?: identityMatrix, shadowTex, useShadow, shadowTexel)
            9 -> drawVeniceWorld(biome, activeHdriTex, effectiveFogDensity, sm?.lightViewProj ?: identityMatrix, shadowTex, useShadow, shadowTexel)
            else -> drawCustomBiomeWorld(biome, activeHdriTex, effectiveFogDensity, sm?.lightViewProj ?: identityMatrix, shadowTex, useShadow, shadowTexel, seasonIdx)
        }
        if (isNight) {
            drawStadiumFloodlightTowers(biome, activeHdriTex, effectiveFogDensity, sm?.lightViewProj ?: identityMatrix, shadowTex, useShadow, shadowTexel)
        }
        drawJetSkiAndRider(biome, activeHdriTex, effectiveFogDensity, sm?.lightViewProj ?: identityMatrix, shadowTex, useShadow, shadowTexel)
        if (activeTraining && trainingManager.mode == TrainingMode.TUTORIAL) {
            drawTutorialRings(biome, activeHdriTex, effectiveFogDensity, sm?.lightViewProj ?: identityMatrix, shadowTex, useShadow, shadowTexel)
        }
        if (activeRace) {
            drawCombatEntities(biome, activeHdriTex, effectiveFogDensity, sm?.lightViewProj ?: identityMatrix, shadowTex, useShadow, shadowTexel)
        }
        drawGerstnerWater(biome, activeHdriTex, effectiveFogDensity, sm?.lightViewProj ?: identityMatrix, shadowTex, useShadow, shadowTexel, isNight)
        drawSkyDome(biome, activeHdriTex)
        if (isNight) {
            drawStadiumFloodlightLampsAndBeams(biome, effectiveFogDensity)
        }
        drawWakeSprayAndRain(biome)

        hudAccum += dt
        if (hudAccum >= 0.05f) {
            hudAccum = 0f
            val standings = if (activeRace) raceManager.buildStandings(physics) else emptyList()
            onHudUpdate(
                HudSnapshot(
                    started = started,
                    speedKmh = physics.speedKmh,
                    normalizedSpeed = physics.normalizedSpeed,
                    lap = physics.lap.coerceAtMost(raceManager.configuredLaps),
                    totalLaps = raceManager.configuredLaps,
                    lapTimeMs = physics.lapTimeMs,
                    totalRaceTimeMs = raceManager.totalRaceTimeMs,
                    bestLapMs = physics.bestLapMs,
                    position = raceManager.playerPosition,
                    totalRacers = raceManager.totalRacers,
                    redLightsLit = raceManager.redLightsLit,
                    isCountdown = activeRace && raceManager.phase == RacePhase.COUNTDOWN,
                    goFlash = activeRace && raceManager.goFlashTimer > 0f,
                    raceFinished = activeRace && raceManager.playerFinished,
                    standings = standings,
                    opponentDots = if (activeRace) raceManager.opponentDots() else emptyList(),
                    nitroLevel = if (activeTraining) 1.0f else raceManager.nitroLevel,
                    nitroActive = isNitroNow,
                    motionBlurIntensity = if (activeTraining && isNitroNow) 0.45f else raceManager.motionBlurIntensity,
                    playerX = physics.x,
                    playerZ = physics.z,
                    playerYaw = physics.yawRad,
                    isAirborne = physics.isAirborne,
                    isInFork = physics.inFork,
                    throttleActive = physics.currentThrottle > 0.1f,
                    brakeActive = physics.currentBrake > 0.1f,
                    steerValue = physics.steerVisual,
                    cameraMode = cameraMode,
                    isMuted = audio.isMuted(),
                    bannerMessage = bannerText,
                    bannerAccentGold = bannerGold,
                    bannerId = bannerId,
                    stuntCount = raceManager.stuntCount,
                    knockoutCount = raceManager.knockoutCount,
                    canKickTarget = activeRace && raceManager.hasKickTarget(physics),
                    training = if (activeTraining) latestTrainingSnap else TrainingSnapshot(),
                    combat = if (activeRace) combatManager.snapshot() else CombatSnapshot(),
                    fps = currentFps
                )
            )
        }
    }

    private fun renderShadowPass(sm: ShadowMap) {
        val sp = shadowProg ?: return
        sm.beginPass()
        sp.use()
        val lvpLoc = sp.loc("uLightViewProj")
        val modelLoc = sp.loc("uModel")
        GLES30.glUniformMatrix4fv(lvpLoc, 1, false, sm.lightViewProj, 0)
        GLES30.glUniformMatrix4fv(modelLoc, 1, false, identityMatrix, 0)

        GLES30.glDisable(GLES30.GL_CULL_FACE)
        when (appliedTrackId) {
            1 -> amazonMeshes?.batches?.forEach { it.mesh.draw() }
            9 -> veniceMeshes?.batches?.forEach { it.mesh.draw() }
            else -> activeBiomeScene?.batches?.forEach { it.mesh.draw() }
        }
        // Cast shadow from player jet ski
        val yawDeg = physics.yawRad * 180f / PI.toFloat()
        Math3D.buildTransform(modelMatrix, physics.x, physics.y, physics.z, yawDeg, -physics.pitchDeg, physics.rollDeg)
        GLES30.glUniformMatrix4fv(modelLoc, 1, false, modelMatrix, 0)
        val shadowHull = if (appliedQuality == GraphicsQuality.EXTRA) extraJetSkiMeshes?.hullExtraMesh else jetSkiMeshes?.hullMesh
        shadowHull?.draw()
        GLES30.glEnable(GLES30.GL_CULL_FACE)
        sm.endPass(viewportW, viewportH)
    }

    private fun updateCamera(dt: Float) {
        val fx = sin(physics.yawRad)
        val fz = cos(physics.yawRad)
        val rx = -fz
        val rz = fx

        val targetCamX: Float
        val targetCamY: Float
        val targetCamZ: Float
        val targetLookX: Float
        val targetLookY: Float
        val targetLookZ: Float

        if (!started) {
            if (input.isShopPreview || input.isCharacterSelect) {
                val baseAngle = if (input.previewNitro) {
                    PI.toFloat() * 0.72f + input.previewYawOffset
                } else if (input.showWeaponPreview) {
                    PI.toFloat() * 0.58f + input.previewYawOffset
                } else {
                    shopOrbitAngle += dt * 0.14f
                    if (input.isCharacterSelect) 0.18f + input.previewYawOffset else shopOrbitAngle + input.previewYawOffset
                }
                val isChar = input.isCharacterSelect
                val dist = if (isChar) 4.4f else 5.0f
                targetCamX = physics.x + sin(physics.yawRad + baseAngle) * dist
                targetCamZ = physics.z + cos(physics.yawRad + baseAngle) * dist
                targetCamY = physics.y + (if (isChar) 2.10f else 2.02f) + sin(elapsedSec * 0.8f) * 0.06f
                targetLookX = physics.x - rx * (if (isChar) 0.55f else 0.75f)
                targetLookY = physics.y + (if (isChar) 1.56f else 1.25f)
                targetLookZ = physics.z - rz * (if (isChar) 0.55f else 0.75f)
            } else {
                val menuAngle = if (input.isMenuShowcase) {
                    sin(elapsedSec * 0.22f) * 0.28f - 0.58f
                } else {
                    sin(elapsedSec * 0.26f) * 0.60f + 0.35f
                }
                val dist = if (input.isMenuShowcase) 5.8f else 6.8f
                targetCamX = physics.x + sin(physics.yawRad + menuAngle) * dist
                targetCamZ = physics.z + cos(physics.yawRad + menuAngle) * dist
                targetCamY = physics.y + (if (input.isMenuShowcase) 2.25f else 2.45f) + sin(elapsedSec * 0.45f) * 0.14f
                targetLookX = physics.x - rx * (if (input.isMenuShowcase) 0.55f else 0f)
                targetLookY = physics.y + (if (input.isMenuShowcase) 1.52f else 1.25f)
                targetLookZ = physics.z - rz * (if (input.isMenuShowcase) 0.55f else 0f)
            }
        } else {
            when (cameraMode) {
                CameraMode.CHASE_CLOSE -> {
                    val distBack = 6.2f + physics.normalizedSpeed * 1.6f + (if (physics.isAirborne) 1.2f else 0f)
                    val height = 2.65f + (if (physics.isAirborne) 0.8f else 0f)
                    val sway = physics.steerVisual * 0.95f
                    targetCamX = physics.x - fx * distBack + rx * sway
                    targetCamZ = physics.z - fz * distBack + rz * sway
                    targetCamY = maxOf(0.85f, physics.y + height)
                    targetLookX = physics.x + fx * 6.5f
                    targetLookY = physics.y + 0.85f
                    targetLookZ = physics.z + fz * 6.5f
                }
                CameraMode.CHASE_WIDE -> {
                    val distBack = 10.6f + physics.normalizedSpeed * 2.4f
                    targetCamX = physics.x - fx * distBack + rx * (physics.steerVisual * 1.3f)
                    targetCamZ = physics.z - fz * distBack + rz * (physics.steerVisual * 1.3f)
                    targetCamY = maxOf(1.5f, physics.y + 4.4f)
                    targetLookX = physics.x + fx * 8.5f
                    targetLookY = physics.y + 0.6f
                    targetLookZ = physics.z + fz * 8.5f
                }
                CameraMode.ACTION_SIDE -> {
                    targetCamX = physics.x + rx * 5.8f - fx * 2.4f
                    targetCamZ = physics.z + rz * 5.8f - fz * 2.4f
                    targetCamY = maxOf(0.95f, physics.y + 2.0f)
                    targetLookX = physics.x + fx * 2.8f
                    targetLookY = physics.y + 0.9f
                    targetLookZ = physics.z + fz * 2.8f
                }
            }
        }

        val follow = (dt * (if (started) 7.2f else 3.2f)).coerceAtMost(1f)
        camX += (targetCamX - camX) * follow
        camY += (targetCamY - camY) * follow
        camZ += (targetCamZ - camZ) * follow
        lookX += (targetLookX - lookX) * (follow * 1.35f).coerceAtMost(1f)
        lookY += (targetLookY - lookY) * (follow * 1.35f).coerceAtMost(1f)
        lookZ += (targetLookZ - lookZ) * (follow * 1.35f).coerceAtMost(1f)

        val shake = physics.cameraShake * 0.28f
        val sx = if (shake > 0.01f) sin(elapsedSec * 57f) * shake else 0f
        val sy = if (shake > 0.01f) cos(elapsedSec * 63f) * shake else 0f

        Matrix.setLookAtM(viewMatrix, 0, camX + sx, camY + sy, camZ, lookX, lookY, lookZ, 0f, 1f, 0f)
    }

    private fun drawSkyDome(biome: com.example.game.core.BiomeVisualConfig, hdriTex: Int) {
        val p = skyProg ?: return
        val m = skyMesh ?: return
        GLES30.glDepthFunc(GLES30.GL_LEQUAL)
        GLES30.glCullFace(GLES30.GL_FRONT)
        p.use()
        GLES30.glUniformMatrix4fv(p.loc("uViewProjRot"), 1, false, viewProjRot, 0)
        GLES30.glUniform1f(p.loc("uExposure"), biome.exposure)
        GLES30.glUniform3fv(p.loc("uFogColor"), 1, biome.fogColor, 0)
        GLES30.glUniform1f(p.loc("uHorizonMist"), biome.horizonMist)
        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, hdriTex)
        GLES30.glUniform1i(p.loc("uHdriTex"), 0)
        m.draw()
        GLES30.glCullFace(GLES30.GL_BACK)
        GLES30.glDepthFunc(GLES30.GL_LESS)
    }

    private fun drawAmazonWorld(
        biome: com.example.game.core.BiomeVisualConfig,
        hdriTex: Int,
        fogDensity: Float,
        lightVp: FloatArray,
        shadowTex: Int,
        useShadow: Float,
        shadowTexel: Float
    ) {
        val p = pbrWorldProg ?: return
        val scene = amazonMeshes ?: return
        p.use()
        GLES30.glUniformMatrix4fv(p.loc("uViewProj"), 1, false, viewProjMatrix, 0)
        GLES30.glUniformMatrix4fv(p.loc("uLightViewProj"), 1, false, lightVp, 0)
        GLES30.glUniform3f(p.loc("uCamPos"), camX, camY, camZ)
        GLES30.glUniform3fv(p.loc("uSunDir"), 1, biome.sunDir, 0)
        GLES30.glUniform3fv(p.loc("uSunColor"), 1, biome.sunColor, 0)
        GLES30.glUniform1f(p.loc("uFogDensity"), fogDensity)
        GLES30.glUniform3fv(p.loc("uFogColor"), 1, biome.fogColor, 0)
        GLES30.glUniform1f(p.loc("uExposure"), biome.exposure)
        GLES30.glUniform1f(p.loc("uWetLine"), biome.wetLine)
        GLES30.glUniform1f(p.loc("uRainWetness"), biome.rainWetness)
        GLES30.glUniform1f(p.loc("uUseShadow"), useShadow)
        GLES30.glUniform1f(p.loc("uShadowTexel"), shadowTexel)
        GLES30.glUniform1f(p.loc("uExtraTextures"), if (appliedQuality == GraphicsQuality.EXTRA) 1f else 0f)
        bindExtraGi(p, biome, includeTime = true)

        GLES30.glActiveTexture(GLES30.GL_TEXTURE3)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, hdriTex)
        GLES30.glUniform1i(p.loc("uHdriTex"), 3)

        GLES30.glActiveTexture(GLES30.GL_TEXTURE4)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, shadowTex)
        GLES30.glUniform1i(p.loc("uShadowTex"), 4)

        scene.draw(p, elapsedSec, camX, camZ)
    }

    private fun ensureBiomeSceneLoaded(trackId: Int) {
        if (shoreFoamTrackId != trackId) {
            shoreFoam?.release()
            shoreFoam = ShoreAndRockFoam(TrackRegistry.byId(trackId))
            shoreFoamTrackId = trackId
        }
        if (floodlightsTrackId != trackId) {
            stadiumFloodlights?.release()
            stadiumFloodlights = StadiumFloodlightSystem(TrackRegistry.byId(trackId))
            floodlightsTrackId = trackId
        }
        if (trackId == 1 || trackId == 9) {
            if (activeBiomeScene != null) {
                activeBiomeScene?.release()
                activeBiomeScene = null
            }
            return
        }
        if (activeBiomeScene?.trackId == trackId) return
        activeBiomeScene?.release()
        val am = amazonMeshes ?: return
        val ft = facadeTex ?: return
        activeBiomeScene = BiomeSceneMeshes(
            trackId = trackId,
            track = TrackRegistry.byId(trackId),
            mudMat = am.mudMat,
            barkMat = am.barkMat,
            woodMat = am.woodMat,
            rockMat = am.rockMat,
            leavesMat = am.leavesMat,
            facadeTex = ft,
            rockGltfMesh = am.rockGltfMesh,
            rockGltfMat = am.rockGltfMat,
            fernGltfMesh = am.fernGltfMesh,
            fernGltfMat = am.fernGltfMat,
            shrubGltfMesh = am.shrubGltfMesh,
            shrubGltfMat = am.shrubGltfMat,
            lampGltfMesh = am.lampGltfMesh,
            lampGltfMat = am.lampGltfMat
        )
    }

    private fun drawCustomBiomeWorld(
        biome: com.example.game.core.BiomeVisualConfig,
        hdriTex: Int,
        fogDensity: Float,
        lightVp: FloatArray,
        shadowTex: Int,
        useShadow: Float,
        shadowTexel: Float,
        seasonIdx: Int
    ) {
        val p = pbrWorldProg ?: return
        val scene = activeBiomeScene ?: return
        p.use()
        GLES30.glUniformMatrix4fv(p.loc("uViewProj"), 1, false, viewProjMatrix, 0)
        GLES30.glUniformMatrix4fv(p.loc("uLightViewProj"), 1, false, lightVp, 0)
        GLES30.glUniform3f(p.loc("uCamPos"), camX, camY, camZ)
        GLES30.glUniform3fv(p.loc("uSunDir"), 1, biome.sunDir, 0)
        GLES30.glUniform3fv(p.loc("uSunColor"), 1, biome.sunColor, 0)
        GLES30.glUniform1f(p.loc("uFogDensity"), fogDensity)
        GLES30.glUniform3fv(p.loc("uFogColor"), 1, biome.fogColor, 0)
        GLES30.glUniform1f(p.loc("uExposure"), biome.exposure)
        GLES30.glUniform1f(p.loc("uWetLine"), biome.wetLine)
        GLES30.glUniform1f(p.loc("uRainWetness"), biome.rainWetness)
        GLES30.glUniform1f(p.loc("uUseShadow"), useShadow)
        GLES30.glUniform1f(p.loc("uShadowTexel"), shadowTexel)
        GLES30.glUniform1f(p.loc("uExtraTextures"), if (appliedQuality == GraphicsQuality.EXTRA) 1f else 0f)
        bindExtraGi(p, biome, includeTime = true)

        GLES30.glActiveTexture(GLES30.GL_TEXTURE3)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, hdriTex)
        GLES30.glUniform1i(p.loc("uHdriTex"), 3)

        GLES30.glActiveTexture(GLES30.GL_TEXTURE4)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, shadowTex)
        GLES30.glUniform1i(p.loc("uShadowTex"), 4)

        scene.draw(p, elapsedSec, seasonIdx, camX, camZ)
    }

    private fun drawVeniceWorld(
        biome: com.example.game.core.BiomeVisualConfig,
        hdriTex: Int,
        fogDensity: Float,
        lightVp: FloatArray,
        shadowTex: Int,
        useShadow: Float,
        shadowTexel: Float
    ) {
        val p = worldProg ?: return
        val scene = veniceMeshes ?: return
        p.use()
        GLES30.glDisable(GLES30.GL_CULL_FACE)
        GLES30.glUniformMatrix4fv(p.loc("uViewProj"), 1, false, viewProjMatrix, 0)
        GLES30.glUniformMatrix4fv(p.loc("uLightViewProj"), 1, false, lightVp, 0)
        GLES30.glUniformMatrix4fv(p.loc("uModel"), 1, false, identityMatrix, 0)
        GLES30.glUniform3f(p.loc("uCamPos"), camX, camY, camZ)
        GLES30.glUniform3fv(p.loc("uSunDir"), 1, biome.sunDir, 0)
        GLES30.glUniform3fv(p.loc("uSunColor"), 1, biome.sunColor, 0)
        GLES30.glUniform1f(p.loc("uFogDensity"), fogDensity)
        GLES30.glUniform3fv(p.loc("uFogColor"), 1, biome.fogColor, 0)
        GLES30.glUniform1f(p.loc("uExposure"), biome.exposure)
        GLES30.glUniform1f(p.loc("uUseShadow"), useShadow)
        GLES30.glUniform1f(p.loc("uShadowTexel"), shadowTexel)
        GLES30.glUniform1f(p.loc("uExtraTextures"), if (appliedQuality == GraphicsQuality.EXTRA) 1f else 0f)
        bindExtraGi(p, biome, includeTime = true)

        GLES30.glActiveTexture(GLES30.GL_TEXTURE1)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, hdriTex)
        GLES30.glUniform1i(p.loc("uHdriTex"), 1)

        GLES30.glActiveTexture(GLES30.GL_TEXTURE2)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, shadowTex)
        GLES30.glUniform1i(p.loc("uShadowTex"), 2)

        GLES30.glUniform1i(p.loc("uAlbedoTex"), 0)
        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        for (batch in scene.batches) {
            GLES30.glUniform1f(p.loc("uUseTexture"), if (batch.useTexture) 1f else 0f)
            GLES30.glUniform1f(p.loc("uMetallic"), batch.metallic)
            if (batch.useTexture) GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, batch.textureId)
            batch.mesh.draw()
        }
        GLES30.glEnable(GLES30.GL_CULL_FACE)
    }

    private fun drawStadiumFloodlightTowers(
        biome: com.example.game.core.BiomeVisualConfig,
        hdriTex: Int,
        fogDensity: Float,
        lightVp: FloatArray,
        shadowTex: Int,
        useShadow: Float,
        shadowTexel: Float
    ) {
        val p = pbrWorldProg ?: return
        val system = stadiumFloodlights ?: return
        val mat = amazonMeshes?.rockMat ?: return
        p.use()
        GLES30.glDisable(GLES30.GL_CULL_FACE)
        GLES30.glUniformMatrix4fv(p.loc("uViewProj"), 1, false, viewProjMatrix, 0)
        GLES30.glUniformMatrix4fv(p.loc("uLightViewProj"), 1, false, lightVp, 0)
        GLES30.glUniformMatrix4fv(p.loc("uModel"), 1, false, identityMatrix, 0)
        GLES30.glUniform3f(p.loc("uCamPos"), camX, camY, camZ)
        GLES30.glUniform3fv(p.loc("uSunDir"), 1, biome.sunDir, 0)
        GLES30.glUniform3fv(p.loc("uSunColor"), 1, biome.sunColor, 0)
        GLES30.glUniform1f(p.loc("uFogDensity"), fogDensity)
        GLES30.glUniform3fv(p.loc("uFogColor"), 1, biome.fogColor, 0)
        GLES30.glUniform1f(p.loc("uExposure"), biome.exposure)
        GLES30.glUniform1f(p.loc("uWetLine"), biome.wetLine)
        GLES30.glUniform1f(p.loc("uRainWetness"), biome.rainWetness)
        GLES30.glUniform1f(p.loc("uUseShadow"), useShadow)
        GLES30.glUniform1f(p.loc("uShadowTexel"), shadowTexel)
        GLES30.glUniform1f(p.loc("uExtraTextures"), if (appliedQuality == GraphicsQuality.EXTRA) 1f else 0f)
        bindExtraGi(p, biome, includeTime = true)
        GLES30.glUniform1f(p.loc("uUseNormalMap"), 0f)
        GLES30.glUniform1f(p.loc("uUseRoughMap"), 0f)
        GLES30.glUniform1f(p.loc("uAlphaCutout"), 0f)
        GLES30.glUniform1f(p.loc("uMetallic"), 0.55f)
        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, mat.albedo)
        GLES30.glUniform1i(p.loc("uAlbedoTex"), 0)
        GLES30.glActiveTexture(GLES30.GL_TEXTURE1)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, mat.normal)
        GLES30.glUniform1i(p.loc("uNormalTex"), 1)
        GLES30.glActiveTexture(GLES30.GL_TEXTURE2)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, mat.roughness)
        GLES30.glUniform1i(p.loc("uRoughTex"), 2)
        GLES30.glActiveTexture(GLES30.GL_TEXTURE3)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, hdriTex)
        GLES30.glUniform1i(p.loc("uHdriTex"), 3)
        GLES30.glActiveTexture(GLES30.GL_TEXTURE4)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, shadowTex)
        GLES30.glUniform1i(p.loc("uShadowTex"), 4)
        system.drawTowerBodies()
        GLES30.glEnable(GLES30.GL_CULL_FACE)
    }

    private fun drawStadiumFloodlightLampsAndBeams(
        biome: com.example.game.core.BiomeVisualConfig,
        fogDensity: Float
    ) {
        val system = stadiumFloodlights ?: return
        // 1. Crisp multi-bulb stadium lamp banks (depth-tested, opaque)
        floodlightLampProg?.let { lp ->
            lp.use()
            GLES30.glDisable(GLES30.GL_CULL_FACE)
            GLES30.glUniformMatrix4fv(lp.loc("uViewProj"), 1, false, viewProjMatrix, 0)
            GLES30.glUniform3f(lp.loc("uCamPos"), camX, camY, camZ)
            GLES30.glUniform1f(lp.loc("uFogDensity"), fogDensity)
            GLES30.glUniform3fv(lp.loc("uFogColor"), 1, biome.fogColor, 0)
            system.drawLampBanks()
        }
        // 2. Soft volumetric light shafts (capped additive blend so rider colors never wash out!)
        floodlightBeamProg?.let { bp ->
            bp.use()
            GLES30.glDisable(GLES30.GL_CULL_FACE)
            GLES30.glEnable(GLES30.GL_BLEND)
            GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE)
            GLES30.glDepthMask(false)
            GLES30.glUniformMatrix4fv(bp.loc("uViewProj"), 1, false, viewProjMatrix, 0)
            GLES30.glUniform3f(bp.loc("uCamPos"), camX, camY, camZ)
            GLES30.glUniform1f(bp.loc("uFogDensity"), fogDensity)
            GLES30.glUniform1f(bp.loc("uTime"), elapsedSec)
            system.drawBeams()
            GLES30.glDepthMask(true)
            GLES30.glDisable(GLES30.GL_BLEND)
            GLES30.glEnable(GLES30.GL_CULL_FACE)
        }
    }

    private fun drawGerstnerWater(
        biome: com.example.game.core.BiomeVisualConfig,
        hdriTex: Int,
        fogDensity: Float,
        lightVp: FloatArray,
        shadowTex: Int,
        useShadow: Float,
        shadowTexel: Float,
        isNight: Boolean
    ) {
        val p = waterProg ?: return
        val m = waterMesh ?: return
        val tex = textures ?: return
        p.use()
        GLES30.glDisable(GLES30.GL_CULL_FACE)
        GLES30.glUniformMatrix4fv(p.loc("uViewProj"), 1, false, viewProjMatrix, 0)
        GLES30.glUniformMatrix4fv(p.loc("uLightViewProj"), 1, false, lightVp, 0)
        val snapX = (kotlin.math.floor(physics.x / 4f) * 4f)
        val snapZ = (kotlin.math.floor(physics.z / 4f) * 4f)
        GLES30.glUniform2f(p.loc("uCenterXZ"), snapX, snapZ)
        GLES30.glUniform1f(p.loc("uTime"), elapsedSec)
        GLES30.glUniform1f(p.loc("uGridScale"), 1f)
        GLES30.glUniform1f(p.loc("uWaveScale"), biome.waveScale)
        GLES30.glUniform1f(p.loc("uQuality"), appliedQuality.waterDetailScale)
        GLES30.glUniform1f(p.loc("uFogDensity"), fogDensity)
        GLES30.glUniform3fv(p.loc("uFogColor"), 1, biome.fogColor, 0)
        GLES30.glUniform3fv(p.loc("uWaterDeep"), 1, biome.waterDeep, 0)
        GLES30.glUniform3fv(p.loc("uWaterMid"), 1, biome.waterMid, 0)
        GLES30.glUniform3fv(p.loc("uWaterShallow"), 1, biome.waterShallow, 0)
        GLES30.glUniform3fv(p.loc("uFoamTint"), 1, biome.foamTint, 0)
        GLES30.glUniform1f(p.loc("uRainRipples"), biome.rainIntensity)
        GLES30.glUniform1f(p.loc("uExposure"), biome.exposure)
        GLES30.glUniform1f(p.loc("uUseShadow"), useShadow)
        GLES30.glUniform1f(p.loc("uShadowTexel"), shadowTexel)
        GLES30.glUniform3f(p.loc("uCamPos"), camX, camY, camZ)
        GLES30.glUniform3fv(p.loc("uSunDir"), 1, biome.sunDir, 0)
        GLES30.glUniform3fv(p.loc("uSunColor"), 1, biome.sunColor, 0)
        GLES30.glUniform4f(p.loc("uPlayerPosYaw"), physics.x, physics.y, physics.z, physics.normalizedSpeed)

        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, tex.foamTex)
        GLES30.glUniform1i(p.loc("uFoamTex"), 0)

        GLES30.glActiveTexture(GLES30.GL_TEXTURE1)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, tex.waterNormalTex)
        GLES30.glUniform1i(p.loc("uNormalTex"), 1)

        GLES30.glActiveTexture(GLES30.GL_TEXTURE2)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, hdriTex)
        GLES30.glUniform1i(p.loc("uHdriTex"), 2)

        GLES30.glActiveTexture(GLES30.GL_TEXTURE3)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, shadowTex)
        GLES30.glUniform1i(p.loc("uShadowTex"), 3)

        val reflTex = planarReflection?.colorTex ?: 0
        val useExtraRt = (appliedQuality == GraphicsQuality.EXTRA && reflTex != 0)
        GLES30.glUniform1f(p.loc("uExtraWaterRt"), if (useExtraRt) 1f else 0f)
        GLES30.glActiveTexture(GLES30.GL_TEXTURE4)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, if (useExtraRt) reflTex else shadowTex)
        GLES30.glUniform1i(p.loc("uPlanarReflTex"), 4)

        StadiumFloodlightSystem.bindWaterUniforms(p, if (isNight) 1f else 0f, stadiumFloodlights)

        m.draw()
        GLES30.glEnable(GLES30.GL_CULL_FACE)
    }

    private fun bindExtraGi(
        p: ShaderProgram,
        biome: com.example.game.core.BiomeVisualConfig,
        includeTime: Boolean
    ) {
        val gi = GiBounceParams.fromBiome(biome, isExtra = appliedQuality == GraphicsQuality.EXTRA)
        GLES30.glUniform1f(p.loc("uExtraGi"), gi.strength)
        if (includeTime) {
            GLES30.glUniform1f(p.loc("uGiTime"), elapsedSec)
        }
        GLES30.glUniform3fv(p.loc("uGiWaterBounce"), 1, gi.waterBounce, 0)
        GLES30.glUniform3fv(p.loc("uGiGroundBounce"), 1, gi.groundBounce, 0)
        GLES30.glUniform1f(p.loc("uClipBelowY"), clipBelowY)
    }

    private fun drawJetSkiAndRider(
        biome: com.example.game.core.BiomeVisualConfig,
        hdriTex: Int,
        fogDensity: Float,
        lightVp: FloatArray,
        shadowTex: Int,
        useShadow: Float,
        shadowTexel: Float
    ) {
        val p = vehicleProg ?: return
        val ski = jetSkiMeshes ?: return
        val fab = fabricMat ?: return

        GLES30.glDisable(GLES30.GL_BLEND)
        GLES30.glDepthMask(true)
        GLES30.glEnable(GLES30.GL_DEPTH_TEST)
        GLES30.glEnable(GLES30.GL_CULL_FACE)
        GLES30.glCullFace(GLES30.GL_BACK)

        p.use()
        GLES30.glUniformMatrix4fv(p.loc("uViewProj"), 1, false, viewProjMatrix, 0)
        GLES30.glUniformMatrix4fv(p.loc("uLightViewProj"), 1, false, lightVp, 0)
        GLES30.glUniform3f(p.loc("uCamPos"), camX, camY, camZ)
        GLES30.glUniform3fv(p.loc("uSunDir"), 1, biome.sunDir, 0)
        GLES30.glUniform3fv(p.loc("uSunColor"), 1, biome.sunColor, 0)
        GLES30.glUniform1f(p.loc("uTime"), elapsedSec)
        GLES30.glUniform1f(p.loc("uExposure"), biome.exposure)
        GLES30.glUniform1f(p.loc("uFogDensity"), fogDensity)
        GLES30.glUniform3fv(p.loc("uFogColor"), 1, biome.fogColor, 0)
        GLES30.glUniform1f(p.loc("uUseShadow"), useShadow)
        GLES30.glUniform1f(p.loc("uShadowTexel"), shadowTexel)
        bindExtraGi(p, biome, includeTime = false)

        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, fab.albedo)
        GLES30.glUniform1i(p.loc("uDetailTex"), 0)

        GLES30.glActiveTexture(GLES30.GL_TEXTURE1)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, fab.normal)
        GLES30.glUniform1i(p.loc("uFabricNorTex"), 1)

        GLES30.glActiveTexture(GLES30.GL_TEXTURE2)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, fab.roughness)
        GLES30.glUniform1i(p.loc("uFabricRoughTex"), 2)

        GLES30.glActiveTexture(GLES30.GL_TEXTURE3)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, hdriTex)
        GLES30.glUniform1i(p.loc("uHdriTex"), 3)

        GLES30.glActiveTexture(GLES30.GL_TEXTURE4)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, shadowTex)
        GLES30.glUniform1i(p.loc("uShadowTex"), 4)

        val loadout = input.previewLoadout ?: input.activeLoadout
        val hullSkin = SkinCatalog.byId(loadout.jetSkiId)
        val outfitSkin = SkinCatalog.byId(loadout.outfitId)
        val helmetSkin = SkinCatalog.byId(loadout.helmetId)
        val weaponSkin = SkinCatalog.byId(loadout.weaponId)
        val warrior = CharacterCatalog.byId(loadout.characterId)
        val isProRider = warrior.archetype == com.example.game.core.CharacterArchetype.PRO_RIDER
        val isFemalePro = warrior.id == "chr_pro_maya"
        val isFemale = warrior.archetype == com.example.game.core.CharacterArchetype.DESERT || isFemalePro
        val hasCustomOutfit = loadout.outfitId != "out_adriatic_slate"
        val useExactAlexVest = isProRider && !isFemalePro && !hasCustomOutfit
        val armourR = when {
            useExactAlexVest -> 1f
            hasCustomOutfit -> outfitSkin.colorR * 0.85f + warrior.armourR * 0.15f
            else -> warrior.armourR
        }
        val armourG = when {
            useExactAlexVest -> 1f
            hasCustomOutfit -> outfitSkin.colorG * 0.85f + warrior.armourG * 0.15f
            else -> warrior.armourG
        }
        val armourB = when {
            useExactAlexVest -> 1f
            hasCustomOutfit -> outfitSkin.colorB * 0.85f + warrior.armourB * 0.15f
            else -> warrior.armourB
        }
        val hasCustomHelmet = loadout.helmetId != "hlm_apex_white"
        val useExactAlexHelmet = isProRider && !isFemalePro && !hasCustomHelmet
        val proHelmetR = when {
            useExactAlexHelmet -> 1f
            hasCustomHelmet -> helmetSkin.colorR
            else -> warrior.metalR
        }
        val proHelmetG = when {
            useExactAlexHelmet -> 1f
            hasCustomHelmet -> helmetSkin.colorG
            else -> warrior.metalG
        }
        val proHelmetB = when {
            useExactAlexHelmet -> 1f
            hasCustomHelmet -> helmetSkin.colorB
            else -> warrior.metalB
        }
        val wm = warriorMeshes
        val pm = proRiderMeshes

        val tintLoc = p.loc("uTintColor")
        val modelLoc = p.loc("uModel")

        val useExtra = appliedQuality == GraphicsQuality.EXTRA
        val activeHullMesh = if (useExtra) (extraJetSkiMeshes?.hullExtraMesh ?: ski.hullMesh) else ski.hullMesh
        val activeBarMesh = if (useExtra) (extraJetSkiMeshes?.handlebarExtraMesh ?: ski.handlebarMesh) else ski.handlebarMesh

        val yawDeg = physics.yawRad * 180f / PI.toFloat()
        Math3D.buildTransform(modelMatrix, physics.x, physics.y, physics.z, yawDeg, -physics.pitchDeg, physics.rollDeg)
        GLES30.glUniform3f(tintLoc, hullSkin.colorR, hullSkin.colorG, hullSkin.colorB)
        GLES30.glUniformMatrix4fv(modelLoc, 1, false, modelMatrix, 0)
        activeHullMesh.draw()

        if (input.isShopPreview && input.showWeaponPreview) {
            GLES30.glUniform3f(tintLoc, weaponSkin.colorR, weaponSkin.colorG, weaponSkin.colorB)
            GLES30.glUniformMatrix4fv(modelLoc, 1, false, modelMatrix, 0)
            ski.weaponPreviewMesh.draw()
        }

        // Steering handlebar rotated around pivot (0, 0, BAR_PIVOT_Z)
        GLES30.glUniform3f(tintLoc, 1f, 1f, 1f)
        Matrix.setIdentityM(childMatrix, 0)
        Matrix.translateM(childMatrix, 0, 0f, 0f, RiderRigMath.BAR_PIVOT_Z)
        Matrix.rotateM(childMatrix, 0, -physics.steerVisual * RiderRigMath.MAX_STEER_DEG, 0f, 1f, 0f)
        Matrix.translateM(childMatrix, 0, 0f, 0f, -RiderRigMath.BAR_PIVOT_Z)
        Matrix.multiplyMM(barModelMatrix, 0, modelMatrix, 0, childMatrix, 0)
        GLES30.glUniformMatrix4fv(modelLoc, 1, false, barModelMatrix, 0)
        activeBarMesh.draw()

        if (!started) {
            val anim = com.example.game.core.CharacterAnimRig.standingPose(warrior.archetype, elapsedSec)
            Matrix.setIdentityM(childMatrix, 0)
            Matrix.translateM(childMatrix, 0, 0f, anim.bobY, 0f)
            Matrix.rotateM(childMatrix, 0, anim.rollDeg, 0f, 0f, 1f)
            Matrix.rotateM(childMatrix, 0, anim.pitchDeg, 1f, 0f, 0f)
            Matrix.rotateM(childMatrix, 0, anim.yawDeg, 0f, 1f, 0f)
            Matrix.multiplyMM(riderModelMatrix, 0, modelMatrix, 0, childMatrix, 0)
            GLES30.glUniformMatrix4fv(modelLoc, 1, false, riderModelMatrix, 0)

            if (isProRider && pm != null) {
                GLES30.glUniform3f(tintLoc, 1f, 1f, 1f)
                (if (isFemalePro) pm.standWetsuitFemale else pm.standWetsuitMale).draw()
                pm.standGear.draw()
                pm.standFace.draw()
                GLES30.glUniform3f(tintLoc, armourR, armourG, armourB)
                pm.standVest.draw()
                // Bright un-tinted retro-reflective safety strip catches crisp sun/HDRI light
                GLES30.glUniform3f(tintLoc, 1f, 1f, 1f)
                pm.standVestReflective.draw()
                GLES30.glUniform3f(tintLoc, proHelmetR, proHelmetG, proHelmetB)
                pm.standHelmet.draw()
                GLES30.glUniform3f(tintLoc, 1f, 1f, 1f)
                pm.standVisor.draw()
            } else if (wm != null) {
                val pose = wm.standing[warrior.archetype]
                if (pose != null) {
                    GLES30.glUniform3f(tintLoc, warrior.skinR, warrior.skinG, warrior.skinB)
                    pose.skin.draw()
                    GLES30.glUniform3f(tintLoc, armourR, armourG, armourB)
                    pose.armour.draw()
                    GLES30.glUniform3f(tintLoc, warrior.clothR, warrior.clothG, warrior.clothB)
                    pose.cloth.draw()
                    GLES30.glUniform3f(tintLoc, warrior.metalR, warrior.metalG, warrior.metalB)
                    pose.metal.draw()
                    if (input.isShopPreview && input.showHelmetPreview) {
                        GLES30.glUniform3f(tintLoc, helmetSkin.colorR, helmetSkin.colorG, helmetSkin.colorB)
                        ski.standingHelmetMesh.draw()
                    } else {
                        GLES30.glUniform3f(tintLoc, warrior.hairR, warrior.hairG, warrior.hairB)
                        pose.hair.draw()
                    }
                    pose.swingCloth?.let { swing ->
                        Matrix.setIdentityM(childMatrix, 0)
                        Matrix.translateM(childMatrix, 0, pose.swingPivotX, pose.swingPivotY, pose.swingPivotZ)
                        Matrix.rotateM(childMatrix, 0, anim.swingPitchDeg, 1f, 0f, 0f)
                        Matrix.rotateM(childMatrix, 0, anim.swingYawDeg, 0f, 1f, 0f)
                        Matrix.multiplyMM(barModelMatrix, 0, riderModelMatrix, 0, childMatrix, 0)
                        GLES30.glUniformMatrix4fv(modelLoc, 1, false, barModelMatrix, 0)
                        val isHairSwing = warrior.archetype == com.example.game.core.CharacterArchetype.STREET_RACER
                        if (isHairSwing) {
                            GLES30.glUniform3f(tintLoc, warrior.hairR, warrior.hairG, warrior.hairB)
                        } else {
                            GLES30.glUniform3f(tintLoc, warrior.clothR, warrior.clothG, warrior.clothB)
                        }
                        swing.draw()
                    }
                }
            }
        } else {
            val waveCompress = playerWaveAbsorber.compression
            val anim = com.example.game.core.CharacterAnimRig.ridingPose(
                warrior.archetype, elapsedSec, physics.normalizedSpeed, physics.riderLean, waveCompress
            )

            if (isProRider && pm != null) {
                drawProRiderRiding(
                    pm = pm,
                    skiModel = modelMatrix,
                    steerVisual = physics.steerVisual,
                    riderLean = physics.riderLean,
                    speedNorm = physics.normalizedSpeed,
                    waveCompress = -anim.bobY,
                    isFemale = isFemalePro,
                    vestR = armourR, vestG = armourG, vestB = armourB,
                    helmetR = proHelmetR, helmetG = proHelmetG, helmetB = proHelmetB,
                    modelLoc = modelLoc,
                    tintLoc = tintLoc
                )
            } else if (wm != null) {
                val pose = wm.riding[warrior.archetype]
                if (pose != null) {
                    Matrix.setIdentityM(childMatrix, 0)
                    Matrix.translateM(childMatrix, 0, 0f, anim.bobY, 0f)
                    Matrix.rotateM(childMatrix, 0, anim.rollDeg, 0f, 0f, 1f)
                    Matrix.rotateM(childMatrix, 0, anim.pitchDeg, 1f, 0f, 0f)
                    Matrix.rotateM(childMatrix, 0, anim.yawDeg, 0f, 1f, 0f)
                    Matrix.multiplyMM(riderModelMatrix, 0, modelMatrix, 0, childMatrix, 0)
                    GLES30.glUniformMatrix4fv(modelLoc, 1, false, riderModelMatrix, 0)

                    GLES30.glUniform3f(tintLoc, warrior.skinR, warrior.skinG, warrior.skinB)
                    pose.skin.draw()
                    GLES30.glUniform3f(tintLoc, armourR, armourG, armourB)
                    pose.armour.draw()
                    GLES30.glUniform3f(tintLoc, warrior.clothR, warrior.clothG, warrior.clothB)
                    pose.cloth.draw()
                    GLES30.glUniform3f(tintLoc, warrior.metalR, warrior.metalG, warrior.metalB)
                    pose.metal.draw()
                    GLES30.glUniform3f(tintLoc, warrior.hairR, warrior.hairG, warrior.hairB)
                    pose.hair.draw()

                    pose.swingCloth?.let { swing ->
                        Matrix.setIdentityM(childMatrix, 0)
                        Matrix.translateM(childMatrix, 0, pose.swingPivotX, pose.swingPivotY, pose.swingPivotZ)
                        Matrix.rotateM(childMatrix, 0, anim.swingPitchDeg, 1f, 0f, 0f)
                        Matrix.rotateM(childMatrix, 0, anim.swingYawDeg, 0f, 1f, 0f)
                        Matrix.multiplyMM(barModelMatrix, 0, riderModelMatrix, 0, childMatrix, 0)
                        GLES30.glUniformMatrix4fv(modelLoc, 1, false, barModelMatrix, 0)
                        val isHairSwing = warrior.archetype == com.example.game.core.CharacterArchetype.STREET_RACER
                        if (isHairSwing) {
                            GLES30.glUniform3f(tintLoc, warrior.hairR, warrior.hairG, warrior.hairB)
                        } else {
                            GLES30.glUniform3f(tintLoc, warrior.clothR, warrior.clothG, warrior.clothB)
                        }
                        swing.draw()
                    }
                }
            }

            // AI rivals only appear during Race mode (clean empty river for Training!)
            if (input.isRacing) {
            for (r in raceManager.rivals) {
                val rYawDeg = r.yawRad * 180f / PI.toFloat()
                Math3D.buildTransform(modelMatrix, r.x, r.y, r.z, rYawDeg, -r.pitchDeg, r.rollDeg)
                GLES30.glUniformMatrix4fv(modelLoc, 1, false, modelMatrix, 0)
                GLES30.glUniform3f(tintLoc, r.colorR, r.colorG, r.colorB)
                activeHullMesh.draw()

                val rSteer = (-r.rollDeg / 22f).coerceIn(-1f, 1f)
                val rLean = (r.rollDeg / 26f).coerceIn(-1f, 1f)
                val rSpeedNorm = (r.speed / 30f).coerceIn(0f, 1f)
                val rCompress = (if (r.isAirborne) 0.025f else (sin(elapsedSec * 4.6f + r.id * 1.7f) * 0.015f + 0.015f))

                GLES30.glUniform3f(tintLoc, 1f, 1f, 1f)
                Matrix.setIdentityM(childMatrix, 0)
                Matrix.translateM(childMatrix, 0, 0f, 0f, RiderRigMath.BAR_PIVOT_Z)
                Matrix.rotateM(childMatrix, 0, -rSteer * RiderRigMath.MAX_STEER_DEG, 0f, 1f, 0f)
                Matrix.translateM(childMatrix, 0, 0f, 0f, -RiderRigMath.BAR_PIVOT_Z)
                Matrix.multiplyMM(barModelMatrix, 0, modelMatrix, 0, childMatrix, 0)
                GLES30.glUniformMatrix4fv(modelLoc, 1, false, barModelMatrix, 0)
                activeBarMesh.draw()

                if (pm != null) {
                    drawProRiderRiding(
                        pm = pm,
                        skiModel = modelMatrix,
                        steerVisual = rSteer,
                        riderLean = rLean,
                        speedNorm = rSpeedNorm,
                        waveCompress = rCompress,
                        isFemale = r.id % 2 == 1,
                        vestR = r.colorR * 0.65f + 0.12f,
                        vestG = r.colorG * 0.65f + 0.12f,
                        vestB = r.colorB * 0.65f + 0.12f,
                        helmetR = r.colorR * 0.85f + 0.12f,
                        helmetG = r.colorG * 0.85f + 0.12f,
                        helmetB = r.colorB * 0.85f + 0.12f,
                        modelLoc = modelLoc,
                        tintLoc = tintLoc
                    )
                } else {
                    GLES30.glUniformMatrix4fv(modelLoc, 1, false, modelMatrix, 0)
                    ski.riderSuitMesh.draw()
                    ski.riderHelmetMesh.draw()
                    GLES30.glUniform3f(tintLoc, 1f, 1f, 1f)
                    ski.riderFaceMesh.draw()
                }
            }
            }
        }
    }

    /**
     * Draws sculpted 3D floating yellow tutorial rings along the active track spline.
     * - Active next ring: vivid safety yellow (pulses amber-orange if player missed it!)
     * - Upcoming rings (next 2): warm muted yellow
     * - Already passed rings: hidden so the river stays crisp & uncluttered
     */
    private fun drawTutorialRings(
        biome: com.example.game.core.BiomeVisualConfig,
        hdriTex: Int,
        fogDensity: Float,
        lightVp: FloatArray,
        shadowTex: Int,
        useShadow: Float,
        shadowTexel: Float
    ) {
        val p = vehicleProg ?: return
        val mesh = trainingRingMesh ?: return
        val fab = fabricMat ?: return
        val rings = trainingManager.rings
        if (rings.isEmpty()) return

        p.use()
        GLES30.glUniformMatrix4fv(p.loc("uViewProj"), 1, false, viewProjMatrix, 0)
        GLES30.glUniformMatrix4fv(p.loc("uLightViewProj"), 1, false, lightVp, 0)
        GLES30.glUniform3f(p.loc("uCamPos"), camX, camY, camZ)
        GLES30.glUniform3fv(p.loc("uSunDir"), 1, biome.sunDir, 0)
        GLES30.glUniform3fv(p.loc("uSunColor"), 1, biome.sunColor, 0)
        GLES30.glUniform1f(p.loc("uTime"), elapsedSec)
        GLES30.glUniform1f(p.loc("uExposure"), biome.exposure)
        GLES30.glUniform1f(p.loc("uFogDensity"), fogDensity)
        GLES30.glUniform3fv(p.loc("uFogColor"), 1, biome.fogColor, 0)
        GLES30.glUniform1f(p.loc("uUseShadow"), useShadow)
        GLES30.glUniform1f(p.loc("uShadowTexel"), shadowTexel)

        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, fab.albedo)
        GLES30.glUniform1i(p.loc("uDetailTex"), 0)
        GLES30.glActiveTexture(GLES30.GL_TEXTURE1)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, fab.normal)
        GLES30.glUniform1i(p.loc("uFabricNorTex"), 1)
        GLES30.glActiveTexture(GLES30.GL_TEXTURE2)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, fab.roughness)
        GLES30.glUniform1i(p.loc("uFabricRoughTex"), 2)
        GLES30.glActiveTexture(GLES30.GL_TEXTURE3)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, hdriTex)
        GLES30.glUniform1i(p.loc("uHdriTex"), 3)
        GLES30.glActiveTexture(GLES30.GL_TEXTURE4)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, shadowTex)
        GLES30.glUniform1i(p.loc("uShadowTex"), 4)

        val tintLoc = p.loc("uTintColor")
        val modelLoc = p.loc("uModel")
        val activeIdx = trainingManager.currentRingIndex
        val missed = trainingManager.missedWarning

        for (i in activeIdx until minOf(activeIdx + 3, rings.size)) {
            val ring = rings[i]
            val isTarget = i == activeIdx
            val bobY = sin(elapsedSec * (if (isTarget) 3.4f else 1.8f) + i * 0.9f) * (if (isTarget) 0.16f else 0.08f)
            val pulse = if (isTarget) 1.0f + sin(elapsedSec * (if (missed) 9.0f else 3.8f)) * (if (missed) 0.08f else 0.03f) else 0.94f
            val yawDeg = ring.yawRad * 180f / PI.toFloat()

            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, ring.x, bobY, ring.z)
            Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
            Matrix.scaleM(modelMatrix, 0, pulse, pulse, 1f)
            GLES30.glUniformMatrix4fv(modelLoc, 1, false, modelMatrix, 0)

            // Active target ring glows vivid yellow (or amber-orange alert when missed so go-back is obvious!)
            if (isTarget && missed) {
                val blink = 0.5f + 0.5f * sin(elapsedSec * 10f)
                GLES30.glUniform3f(tintLoc, 1.0f, 0.34f + blink * 0.45f, 0.08f)
            } else if (isTarget) {
                GLES30.glUniform3f(tintLoc, 1.0f, 0.86f, 0.12f)
            } else {
                GLES30.glUniform3f(tintLoc, 0.78f, 0.66f, 0.22f)
            }
            mesh.ringTorusMesh.draw()

            GLES30.glUniform3f(tintLoc, 1f, 1f, 1f)
            mesh.pontoonMesh.draw()
        }
    }

    /**
     * Draws Stage 2 Combat 3D objects: spinning floating item boxes (5 zones/lap),
     * homing shot plasma bolts, stick traps, expanding shockwaves, and the Arena Domain dome.
     */
    private fun drawCombatEntities(
        biome: com.example.game.core.BiomeVisualConfig,
        hdriTex: Int,
        fogDensity: Float,
        lightVp: FloatArray,
        shadowTex: Int,
        useShadow: Float,
        shadowTexel: Float
    ) {
        val p = vehicleProg ?: return
        val mesh = combatMeshes ?: return
        val fab = fabricMat ?: return
        p.use()
        GLES30.glUniformMatrix4fv(p.loc("uViewProj"), 1, false, viewProjMatrix, 0)
        GLES30.glUniformMatrix4fv(p.loc("uLightViewProj"), 1, false, lightVp, 0)
        GLES30.glUniform3f(p.loc("uCamPos"), camX, camY, camZ)
        GLES30.glUniform3fv(p.loc("uSunDir"), 1, biome.sunDir, 0)
        GLES30.glUniform3fv(p.loc("uSunColor"), 1, biome.sunColor, 0)
        GLES30.glUniform1f(p.loc("uTime"), elapsedSec)
        GLES30.glUniform1f(p.loc("uExposure"), biome.exposure)
        GLES30.glUniform1f(p.loc("uFogDensity"), fogDensity)
        GLES30.glUniform3fv(p.loc("uFogColor"), 1, biome.fogColor, 0)
        GLES30.glUniform1f(p.loc("uUseShadow"), useShadow)
        GLES30.glUniform1f(p.loc("uShadowTexel"), shadowTexel)

        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, fab.albedo)
        GLES30.glUniform1i(p.loc("uDetailTex"), 0)
        GLES30.glActiveTexture(GLES30.GL_TEXTURE1)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, fab.normal)
        GLES30.glUniform1i(p.loc("uFabricNorTex"), 1)
        GLES30.glActiveTexture(GLES30.GL_TEXTURE2)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, fab.roughness)
        GLES30.glUniform1i(p.loc("uFabricRoughTex"), 2)
        GLES30.glActiveTexture(GLES30.GL_TEXTURE3)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, hdriTex)
        GLES30.glUniform1i(p.loc("uHdriTex"), 3)
        GLES30.glActiveTexture(GLES30.GL_TEXTURE4)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, shadowTex)
        GLES30.glUniform1i(p.loc("uShadowTex"), 4)

        val tintLoc = p.loc("uTintColor")
        val modelLoc = p.loc("uModel")

        // 1. Floating rotating golden-cyan item crates (5 zones x 2 crates per lap)
        for (b in combatManager.boxes) {
            if (!b.active) continue
            val bobY = 1.45f + sin(elapsedSec * 2.8f + b.id * 1.1f) * 0.28f
            val spin = (elapsedSec * 75f + b.id * 35f) % 360f
            val pulse = 0.88f + sin(elapsedSec * 4.2f + b.id) * 0.12f
            Math3D.buildTransform(modelMatrix, b.x, bobY, b.z, spin, 22f, 22f)
            GLES30.glUniformMatrix4fv(modelLoc, 1, false, modelMatrix, 0)
            GLES30.glUniform3f(tintLoc, 0.95f * pulse, 0.85f + 0.15f * pulse, 0.28f + 0.45f * (1f - pulse))
            mesh.itemBoxMesh.draw()
        }

        // 2. Active projectiles (Homing Water Missile aligned along flight direction!)
        for (pr in combatManager.projectiles) {
            val yawDeg = pr.yawRad * 180f / PI.toFloat()
            Math3D.buildTransform(modelMatrix, pr.x, pr.y, pr.z, yawDeg, 0f, elapsedSec * 240f)
            GLES30.glUniformMatrix4fv(modelLoc, 1, false, modelMatrix, 0)
            GLES30.glUniform3f(tintLoc, 0.28f, 0.84f, 1.0f)
            mesh.missileMesh.draw()
        }

        // 2b. Animated 3D Stick Melee sweeping arc around the player!
        if (combatManager.meleeActive) {
            val frac = 1f - (combatManager.meleeSwingTimer / combatManager.meleeSwingDuration).coerceIn(0f, 1f)
            val baseYaw = physics.yawRad * 180f / PI.toFloat()
            val swingYaw = baseYaw - 115f + frac * 230f
            Math3D.buildTransform(modelMatrix, physics.x, physics.y + 1.05f, physics.z, swingYaw, 6f, 0f)
            GLES30.glUniformMatrix4fv(modelLoc, 1, false, modelMatrix, 0)
            GLES30.glUniform3f(tintLoc, 1.0f, 0.90f, 0.62f)
            mesh.stickMesh.draw()
        }

        // 3. Expanding Push Blast, melee, shield & explosion shockwave rings
        for (sw in combatManager.shockwaves) {
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, sw.x, sw.y, sw.z)
            Matrix.scaleM(modelMatrix, 0, sw.radius, 1.0f, sw.radius)
            GLES30.glUniformMatrix4fv(modelLoc, 1, false, modelMatrix, 0)
            GLES30.glUniform3f(tintLoc, sw.r, sw.g, sw.b)
            mesh.shockRingMesh.draw()
        }

        // 4. Translucent Fresnel Shield bubble (thin rim glow, clear center — NEVER hides rider!)
        val shieldShader = energyShieldProg
        if (combatManager.shieldActive && shieldShader != null) {
            shieldShader.use()
            GLES30.glEnable(GLES30.GL_BLEND)
            GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)
            GLES30.glDepthMask(false)
            GLES30.glEnable(GLES30.GL_CULL_FACE)
            GLES30.glCullFace(GLES30.GL_BACK)
            val pulse = 0.97f + sin(elapsedSec * 7.5f) * 0.03f
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, physics.x, physics.y + 0.95f, physics.z)
            Matrix.scaleM(modelMatrix, 0, pulse, pulse * 0.85f, pulse)
            GLES30.glUniformMatrix4fv(shieldShader.loc("uViewProj"), 1, false, viewProjMatrix, 0)
            GLES30.glUniformMatrix4fv(shieldShader.loc("uModel"), 1, false, modelMatrix, 0)
            GLES30.glUniform3f(shieldShader.loc("uCamPos"), camX, camY, camZ)
            GLES30.glUniform3f(shieldShader.loc("uColor"), 0.16f, 0.86f, 0.92f)
            GLES30.glUniform1f(shieldShader.loc("uOpacity"), 0.48f)
            GLES30.glUniform1f(shieldShader.loc("uTime"), elapsedSec)
            GLES30.glUniform1f(shieldShader.loc("uRimPower"), 3.0f)
            mesh.shieldMesh.draw()
            GLES30.glDepthMask(true)
            GLES30.glDisable(GLES30.GL_BLEND)
            p.use()
        }

        // 5. Fixed-world Domain Power limited circle: Warning telegraph ring -> Cinematic translucent dome
        if ((combatManager.domainWarningActive || combatManager.arenaDomeActive) && shieldShader != null) {
            val dX = combatManager.domainX
            val dZ = combatManager.domainZ
            val dR = CombatManager.DOMAIN_RADIUS
            GLES30.glEnable(GLES30.GL_BLEND)
            GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)
            GLES30.glDepthMask(false)
            GLES30.glEnable(GLES30.GL_CULL_FACE)
            GLES30.glCullFace(GLES30.GL_BACK)

            shieldShader.use()
            GLES30.glUniformMatrix4fv(shieldShader.loc("uViewProj"), 1, false, viewProjMatrix, 0)
            GLES30.glUniform3f(shieldShader.loc("uCamPos"), camX, camY, camZ)
            GLES30.glUniform1f(shieldShader.loc("uTime"), elapsedSec)

            // Crisp fixed-world perimeter ring on the water surface marking exact limited radius
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, dX, 0.34f, dZ)
            Matrix.scaleM(modelMatrix, 0, dR, 2.2f, dR)
            GLES30.glUniformMatrix4fv(shieldShader.loc("uModel"), 1, false, modelMatrix, 0)
            val pulseWarn = 0.72f + 0.28f * sin(elapsedSec * 18f)
            if (combatManager.domainWarningActive) {
                GLES30.glUniform3f(shieldShader.loc("uColor"), 1.0f, 0.24f * pulseWarn, 0.32f * pulseWarn)
                GLES30.glUniform1f(shieldShader.loc("uOpacity"), 0.85f)
            } else {
                GLES30.glUniform3f(shieldShader.loc("uColor"), 0.78f, 0.32f, 1.0f)
                GLES30.glUniform1f(shieldShader.loc("uOpacity"), 0.82f)
            }
            GLES30.glUniform1f(shieldShader.loc("uRimPower"), 0.8f)
            mesh.shockRingMesh.draw()

            if (combatManager.domainWarningActive) {
                val frac = (combatManager.domainWarningTimer / CombatManager.DOMAIN_WARNING_SEC).coerceIn(0f, 1f)
                val innerR = dR * frac
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, dX, 0.42f, dZ)
                Matrix.scaleM(modelMatrix, 0, innerR, 1.8f, innerR)
                GLES30.glUniformMatrix4fv(shieldShader.loc("uModel"), 1, false, modelMatrix, 0)
                GLES30.glUniform3f(shieldShader.loc("uColor"), 1.0f, 0.56f, 0.18f)
                GLES30.glUniform1f(shieldShader.loc("uOpacity"), 0.75f)
                mesh.shockRingMesh.draw()

                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, dX, 0.0f, dZ)
                Matrix.scaleM(modelMatrix, 0, dR, dR * 0.45f * (1f - frac * 0.6f), dR)
                GLES30.glUniformMatrix4fv(shieldShader.loc("uModel"), 1, false, modelMatrix, 0)
                GLES30.glUniform3f(shieldShader.loc("uColor"), 0.90f, 0.22f, 0.48f)
                GLES30.glUniform1f(shieldShader.loc("uOpacity"), 0.36f)
                GLES30.glUniform1f(shieldShader.loc("uRimPower"), 2.4f)
                mesh.domeMesh.draw()
            } else {
                val elapsedActive = CombatManager.DOMAIN_ACTIVE_SEC - combatManager.arenaDomeTimer
                val rise = (elapsedActive / 0.35f).coerceIn(0f, 1f)
                val pulse = 0.97f + sin(elapsedSec * 10f) * 0.03f
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, dX, -0.2f, dZ)
                Matrix.scaleM(modelMatrix, 0, dR * pulse, dR * 0.92f * rise * pulse, dR * pulse)
                GLES30.glUniformMatrix4fv(shieldShader.loc("uModel"), 1, false, modelMatrix, 0)
                GLES30.glUniform3f(shieldShader.loc("uColor"), 0.72f, 0.28f, 1.0f)
                GLES30.glUniform1f(shieldShader.loc("uOpacity"), 0.48f)
                GLES30.glUniform1f(shieldShader.loc("uRimPower"), 2.6f)
                mesh.domeMesh.draw()

                val crownH = ((elapsedActive * 5.2f) % (dR * 0.68f)) + 0.6f
                val crownR = (dR * kotlin.math.sqrt((1f - (crownH / dR) * (crownH / dR)).coerceAtLeast(0.08f)))
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, dX, crownH, dZ)
                Matrix.scaleM(modelMatrix, 0, crownR, 1.4f, crownR)
                GLES30.glUniformMatrix4fv(shieldShader.loc("uModel"), 1, false, modelMatrix, 0)
                GLES30.glUniform3f(shieldShader.loc("uColor"), 0.92f, 0.62f, 1.0f)
                GLES30.glUniform1f(shieldShader.loc("uOpacity"), 0.65f)
                GLES30.glUniform1f(shieldShader.loc("uRimPower"), 1.0f)
                mesh.shockRingMesh.draw()
            }

            GLES30.glDepthMask(true)
            GLES30.glDisable(GLES30.GL_BLEND)
            p.use()
        }

        // 6. Legendary Sea Guardian: giant articulated water serpent carrying the player forward!
        val serpent = seaGuardianMesh
        if (combatManager.seaGuardianActive && serpent != null) {
            val left = combatManager.seaGuardianTimer
            val elapsedS = CombatManager.SEA_GUARDIAN_SEC - left
            val riseFrac = (elapsedS / 0.65f).coerceIn(0f, 1f)
            val diveFrac = (left / 0.65f).coerceIn(0f, 1f)
            val emerge = minOf(riseFrac, diveFrac)
            val baseYawRad = physics.yawRad
            val baseYawDeg = baseYawRad * 180f / PI.toFloat()
            val fx = sin(baseYawRad)
            val fz = cos(baseYawRad)
            val rx = -fz
            val rz = fx

            // Lead dragon-serpent head surging ahead of the jet ski bow
            val headWaveY = sin(elapsedSec * 5.2f) * 0.45f
            val headX = physics.x + fx * 4.4f
            val headZ = physics.z + fz * 4.4f
            val headY = (-2.6f + emerge * 4.1f) + headWaveY
            GLES30.glUniform3f(tintLoc, 0.92f, 1.0f, 0.98f)
            Math3D.buildTransform(modelMatrix, headX, headY, headZ, baseYawDeg + sin(elapsedSec * 4.2f) * 6f, -8f - headWaveY * 14f, sin(elapsedSec * 4.2f) * 7f)
            GLES30.glUniformMatrix4fv(modelLoc, 1, false, modelMatrix, 0)
            serpent.headMesh.draw()

            // 8 undulating muscular body segments curving beneath the player & trailing behind
            val segCount = 8
            for (i in 0 until segCount) {
                val distBack = 2.0f - i * 2.15f
                val phase = elapsedSec * 6.0f - i * 0.72f
                val sway = sin(phase) * (0.45f + i * 0.14f)
                val archY = (-2.8f + emerge * (3.95f - i * 0.08f)) + sin(phase * 0.85f) * 0.78f
                val sx = physics.x + fx * distBack + rx * sway
                val sz = physics.z + fz * distBack + rz * sway
                val taper = (1.0f - i * 0.065f).coerceAtLeast(0.45f)
                val segYaw = baseYawDeg + cos(phase) * 14f
                val segPitch = -cos(phase * 0.85f) * 14f
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, sx, archY, sz)
                Matrix.rotateM(modelMatrix, 0, segYaw, 0f, 1f, 0f)
                Matrix.rotateM(modelMatrix, 0, segPitch, 1f, 0f, 0f)
                Matrix.scaleM(modelMatrix, 0, taper, taper, taper)
                GLES30.glUniformMatrix4fv(modelLoc, 1, false, modelMatrix, 0)
                GLES30.glUniform3f(tintLoc, 0.88f, 1.0f, 0.96f)
                serpent.bodyMesh.draw()
            }

            // Sweeping wide forked fluke tail splashing far behind the jet ski
            val tailDist = 2.0f - segCount * 2.15f
            val tailPhase = elapsedSec * 6.0f - segCount * 0.72f
            val tailX = physics.x + fx * tailDist + rx * sin(tailPhase) * 1.55f
            val tailZ = physics.z + fz * tailDist + rz * sin(tailPhase) * 1.55f
            val tailY = (-2.4f + emerge * 3.1f) + sin(tailPhase * 0.85f) * 0.85f
            Math3D.buildTransform(modelMatrix, tailX, tailY, tailZ, baseYawDeg + cos(tailPhase) * 20f, sin(tailPhase) * 18f, sin(tailPhase * 1.4f) * 22f)
            GLES30.glUniformMatrix4fv(modelLoc, 1, false, modelMatrix, 0)
            GLES30.glUniform3f(tintLoc, 0.90f, 1.0f, 0.98f)
            serpent.tailMesh.draw()
        }
    }

    /**
     * Renders an adult Pro Rider leaning into turns, absorbing waves via knee/hip crouch,
     * and keeping both gloved hands physically locked onto the steering handlebar grips via 2-bone IK.
     */
    private fun drawProRiderRiding(
        pm: ProRiderMeshes,
        skiModel: FloatArray,
        steerVisual: Float,
        riderLean: Float,
        speedNorm: Float,
        waveCompress: Float,
        isFemale: Boolean,
        vestR: Float, vestG: Float, vestB: Float,
        helmetR: Float, helmetG: Float, helmetB: Float,
        modelLoc: Int,
        tintLoc: Int
    ) {
        // Pivot upper torso & head around hip/saddle point (0, 0.78, -0.22) so boots stay grounded
        Matrix.setIdentityM(childMatrix, 0)
        Matrix.translateM(childMatrix, 0, 0f, 0.78f - waveCompress, -0.22f)
        Matrix.rotateM(childMatrix, 0, riderLean * 14f, 0f, 0f, 1f)
        Matrix.rotateM(childMatrix, 0, speedNorm * 10f + waveCompress * 48f, 1f, 0f, 0f)
        Matrix.translateM(childMatrix, 0, 0f, -0.78f, 0.22f)
        Matrix.multiplyMM(riderModelMatrix, 0, skiModel, 0, childMatrix, 0)
        GLES30.glUniformMatrix4fv(modelLoc, 1, false, riderModelMatrix, 0)

        GLES30.glUniform3f(tintLoc, 1f, 1f, 1f)
        (if (isFemale) pm.rideWetsuitFemale else pm.rideWetsuitMale).draw()
        pm.rideGear.draw()
        pm.rideFace.draw()
        GLES30.glUniform3f(tintLoc, vestR, vestG, vestB)
        pm.rideVest.draw()
        GLES30.glUniform3f(tintLoc, 1f, 1f, 1f)
        pm.rideVestReflective.draw()
        GLES30.glUniform3f(tintLoc, helmetR, helmetG, helmetB)
        pm.rideHelmet.draw()
        GLES30.glUniform3f(tintLoc, 1f, 1f, 1f)
        pm.rideVisor.draw()

        // Solve & render left and right 2-bone IK arms locked onto the exact steering grip anchors
        val radScale = if (isFemale) 0.88f else 1.0f
        for (side in floatArrayOf(-1f, 1f)) {
            val shoulder = RiderRigMath.shoulderLocal(side, riderLean, speedNorm, waveCompress, isFemale)
            val grip = RiderRigMath.handlebarGripLocal(side, steerVisual)
            val ik = RiderRigMath.solveTwoBoneArm(shoulder, grip, side)

            // Upper arm: shoulder -> elbow
            RiderRigMath.writeSegmentMatrix(armSegMatrix, ik.shoulder, ik.elbow, radScale)
            Matrix.multiplyMM(armWorldMatrix, 0, skiModel, 0, armSegMatrix, 0)
            GLES30.glUniformMatrix4fv(modelLoc, 1, false, armWorldMatrix, 0)
            pm.upperArmUnitMesh.draw()

            // Forearm: elbow -> handlebar grip
            RiderRigMath.writeSegmentMatrix(armSegMatrix, ik.elbow, ik.hand, radScale)
            Matrix.multiplyMM(armWorldMatrix, 0, skiModel, 0, armSegMatrix, 0)
            GLES30.glUniformMatrix4fv(modelLoc, 1, false, armWorldMatrix, 0)
            pm.forearmUnitMesh.draw()

            // Gripping glove wrapped snugly right on the rotating handlebar grip
            RiderRigMath.writeGripGloveMatrix(armSegMatrix, grip, steerVisual, side)
            Matrix.multiplyMM(armWorldMatrix, 0, skiModel, 0, armSegMatrix, 0)
            GLES30.glUniformMatrix4fv(modelLoc, 1, false, armWorldMatrix, 0)
            pm.gripGloveMesh.draw()
        }
    }

    private fun drawWakeSprayAndRain(biome: com.example.game.core.BiomeVisualConfig) {
        val tex = textures ?: return
        GLES30.glEnable(GLES30.GL_BLEND)
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)
        GLES30.glDepthMask(false)
        GLES30.glDisable(GLES30.GL_CULL_FACE)

        shoreFoamProg?.let { p ->
            shoreFoam?.let { sf ->
                p.use()
                GLES30.glUniformMatrix4fv(p.loc("uViewProj"), 1, false, viewProjMatrix, 0)
                GLES30.glUniform3fv(p.loc("uFoamTint"), 1, biome.foamTint, 0)
                GLES30.glUniform1f(p.loc("uTime"), elapsedSec)
                GLES30.glUniform1f(p.loc("uWaveScale"), biome.waveScale)
                GLES30.glUniform3f(p.loc("uCamPos"), camX, camY, camZ)
                GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
                GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, tex.foamTex)
                GLES30.glUniform1i(p.loc("uFoamTex"), 0)
                sf.draw()
            }
        }

        wakeProg?.let { p ->
            p.use()
            GLES30.glUniformMatrix4fv(p.loc("uViewProj"), 1, false, viewProjMatrix, 0)
            GLES30.glUniform3fv(p.loc("uFoamTint"), 1, biome.foamTint, 0)
            GLES30.glUniform1f(p.loc("uTime"), elapsedSec)
            GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, tex.foamTex)
            GLES30.glUniform1i(p.loc("uFoamTex"), 0)
            wakeRibbon?.draw()
            if (input.isRacing) {
                for (i in raceManager.rivals.indices) {
                    if (i < rivalWakeRibbons.size) rivalWakeRibbons[i].draw()
                }
            }
        }

        particleProg?.let { p ->
            p.use()
            GLES30.glUniformMatrix4fv(p.loc("uViewProj"), 1, false, viewProjMatrix, 0)
            GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, tex.spraySpriteTex)
            GLES30.glUniform1i(p.loc("uSpriteTex"), 0)
            spraySystem?.draw()
            rainMistSystem?.draw()
        }

        GLES30.glEnable(GLES30.GL_CULL_FACE)
        GLES30.glDepthMask(true)
        GLES30.glDisable(GLES30.GL_BLEND)
    }

    private fun buildNonLinearWaterGrid(gridHalf: Int): GpuMesh {
        val mb = MeshBuilder(gridHalf * gridHalf * 8, gridHalf * gridHalf * 24)
        val dim = gridHalf * 2 + 1
        for (iz in -gridHalf..gridHalf) {
            for (ix in -gridHalf..gridHalf) {
                val ux = ix.toFloat() / gridHalf
                val uz = iz.toFloat() / gridHalf
                val wx = kotlin.math.sign(ux) * (abs(ux) * 48f + ux * ux * 310f)
                val wz = kotlin.math.sign(uz) * (abs(uz) * 48f + uz * uz * 310f)
                mb.addFloats(wx, wz)
            }
        }
        for (iz in 0 until dim - 1) {
            for (ix in 0 until dim - 1) {
                val a = iz * dim + ix
                val b = a + 1
                val c = a + dim + 1
                val d = a + dim
                mb.addQuad(a, b, c, d)
            }
        }
        return mb.build(intArrayOf(2))
    }

    private fun buildSkyCube(): GpuMesh {
        val mb = MeshBuilder(64, 48)
        val s = 1f
        val verts = floatArrayOf(
            -s, -s,  s,   s, -s,  s,   s,  s,  s,  -s,  s,  s,
            -s, -s, -s,   s, -s, -s,   s,  s, -s,  -s,  s, -s
        )
        mb.addFloats(*verts)
        mb.addQuad(0, 1, 2, 3)
        mb.addQuad(5, 4, 7, 6)
        mb.addQuad(4, 0, 3, 7)
        mb.addQuad(1, 5, 6, 2)
        mb.addQuad(3, 2, 6, 7)
        mb.addQuad(4, 5, 1, 0)
        return mb.build(intArrayOf(3))
    }

    fun release() {
        shadowProg?.release()
        skyProg?.release()
        waterProg?.release()
        worldProg?.release()
        pbrWorldProg?.release()
        vehicleProg?.release()
        wakeProg?.release()
        shoreFoamProg?.release()
        particleProg?.release()
        energyShieldProg?.release()
        floodlightLampProg?.release()
        floodlightBeamProg?.release()
        shadowMap?.release()
        planarReflection?.release()
        planarReflection = null
        textures?.release()
        fabricMat?.release()
        facadeTex?.release()
        if (amazonHdriTex != 0) GLES30.glDeleteTextures(1, intArrayOf(amazonHdriTex), 0)
        if (veniceHdriTex != 0) GLES30.glDeleteTextures(1, intArrayOf(veniceHdriTex), 0)
        skyMesh?.release()
        waterMesh?.release()
        veniceMeshes?.release()
        amazonMeshes?.release()
        activeBiomeScene?.release()
        activeBiomeScene = null
        jetSkiMeshes?.release()
        extraJetSkiMeshes?.release()
        extraJetSkiMeshes = null
        proRiderMeshes?.release()
        warriorMeshes?.release()
        trainingRingMesh?.release()
        combatMeshes?.release()
        seaGuardianMesh?.release()
        wakeRibbon?.release()
        rivalWakeRibbons.forEach { it.release() }
        rivalWakeRibbons.clear()
        shoreFoam?.release()
        shoreFoam = null
        shoreFoamTrackId = -1
        stadiumFloodlights?.release()
        stadiumFloodlights = null
        floodlightsTrackId = -1
        spraySystem?.release()
        rainMistSystem?.release()
    }

    companion object {
        fun formatTime(ms: Long): String {
            val totalSec = ms / 1000L
            val min = totalSec / 60L
            val sec = totalSec % 60L
            val hundredths = (ms % 1000L) / 10L
            return String.format(Locale.US, "%d:%02d.%02d", min, sec, hundredths)
        }
    }
}
