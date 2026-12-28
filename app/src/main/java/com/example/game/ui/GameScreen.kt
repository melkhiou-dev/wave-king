package com.example.game.ui

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.opengl.GLSurfaceView
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.game.core.AppScreen
import com.example.game.core.ControlInput
import com.example.game.core.HudSnapshot
import com.example.game.core.MusicPlayer
import com.example.game.core.ProgressionStore
import com.example.game.core.RaceConfig
import com.example.game.core.RaceRewardBreakdown
import com.example.game.core.SettingsStore
import com.example.game.core.SkinCatalog
import com.example.game.core.SkinCategory
import com.example.game.core.TournamentManager
import com.example.game.core.TournamentMatchSummary
import com.example.game.core.TournamentState
import com.example.game.core.TrainingConfig
import com.example.game.core.WaterAudioEngine
import com.example.game.core.stringsFor
import com.example.game.render.LagoonRenderer
import com.example.ui.theme.LagoonDeep
import com.example.ui.theme.MarbleIvory

private const val INSTAGRAM_URL = "https://instagram.com/el.khiou"

@Composable
fun GameScreen(
    input: ControlInput,
    audio: WaterAudioEngine,
    anyKeySeq: Int,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val settingsStore = remember(context) { SettingsStore(context) }
    val progressionStore = remember(context) { ProgressionStore(context) }
    val musicPlayer = remember(context) { MusicPlayer(context) }

    var settings by remember { mutableStateOf(settingsStore.load()) }
    var progression by remember { mutableStateOf(progressionStore.load()) }
    var screen by remember { mutableStateOf(AppScreen.INTRO) }
    var raceConfig by remember { mutableStateOf(RaceConfig()) }
    var trainingConfig by remember { mutableStateOf(TrainingConfig()) }
    var tournamentState by remember { mutableStateOf(TournamentManager.createNewTournament()) }
    var isTournamentRace by remember { mutableStateOf(false) }
    var tournamentMatchSummary by remember { mutableStateOf<TournamentMatchSummary?>(null) }
    var showSupportDialog by remember { mutableStateOf(false) }
    var comingSoonFeature by remember { mutableStateOf<String?>(null) }
    var hud by remember { mutableStateOf(HudSnapshot()) }

    // Skins Shop & Character Select live 3D preview state
    var selectedShopCategory by remember { mutableStateOf(SkinCategory.JET_SKI) }
    var previewSkinId by remember { mutableStateOf(progression.equipped.jetSkiId) }
    var previewCharacterId by remember { mutableStateOf(progression.equipped.characterId) }
    var isFirstTimeStarterFlow by remember { mutableStateOf(false) }

    // One-shot race reward tracking so 20Hz HUD updates never double-pay!
    var lastReward by remember { mutableStateOf<RaceRewardBreakdown?>(null) }
    var rewardAwardedForFinish by remember { mutableStateOf(false) }

    val strings = remember(settings.language) { stringsFor(settings.language) }
    val layoutDir = if (settings.language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    // Persist & apply audio + graphics settings live
    LaunchedEffect(settings) {
        settingsStore.save(settings)
        audio.setMuted(settings.isMuted)
        audio.setSfxVolume(settings.sfxVolume)
        musicPlayer.applySettings(settings)
        input.graphicsQuality = settings.graphicsQuality
    }

    // Persist progression & push active equipped loadout to the GL renderer
    LaunchedEffect(progression) {
        progressionStore.save(progression)
        input.activeLoadout = progression.equipped
    }

    // Sync screen mode & live Skins Shop / Character Select preview into the GL renderer
    LaunchedEffect(
        screen, raceConfig.laps, trainingConfig, selectedShopCategory, previewSkinId,
        previewCharacterId, progression.equipped
    ) {
        input.isRacing = (screen == AppScreen.RACING)
        input.isTraining = (screen == AppScreen.TRAINING)
        input.trainingConfig = trainingConfig
        input.isMenuShowcase = (screen != AppScreen.RACING && screen != AppScreen.TRAINING && screen != AppScreen.INTRO)
        val inShop = (screen == AppScreen.SKINS)
        val inChar = (screen == AppScreen.CHARACTER_SELECT)
        input.isShopPreview = inShop
        input.isCharacterSelect = inChar
        input.showWeaponPreview = inShop && selectedShopCategory == SkinCategory.WEAPON
        input.showHelmetPreview = inShop && selectedShopCategory == SkinCategory.HELMET
        input.previewNitro = inShop && selectedShopCategory == SkinCategory.NITRO
        input.previewLoadout = when {
            inChar -> progression.equipped.copy(characterId = previewCharacterId)
            inShop -> progression.equipped.withEquipped(selectedShopCategory, previewSkinId)
            else -> null
        }
        input.configuredLaps = raceConfig.laps
    }

    // Calculate & award race coins or resolve 1v1 Tournament match exactly once when crossing finish line
    LaunchedEffect(screen, hud.raceFinished) {
        if (screen == AppScreen.RACING && hud.raceFinished && !rewardAwardedForFinish) {
            rewardAwardedForFinish = true
            if (isTournamentRace) {
                val updated = TournamentManager.resolvePlayerMatch(tournamentState, hud.standings)
                tournamentState = updated
                val summary = updated.lastSummary
                tournamentMatchSummary = summary
                if (summary != null) {
                    progression = progression.copy(
                        coins = progression.coins + summary.coinsAwarded,
                        totalWins = progression.totalWins + (if (hud.position == 1) 1 else 0),
                        totalRaces = progression.totalRaces + 1,
                        tournamentsWon = progression.tournamentsWon + (if (summary.championTrophy) 1 else 0)
                    )
                }
            } else {
                val reward = SkinCatalog.calculateRaceReward(
                    position = hud.position,
                    difficulty = raceConfig.difficulty,
                    prevWinStreak = progression.winStreak,
                    stuntCount = hud.stuntCount,
                    knockoutCount = hud.knockoutCount
                )
                lastReward = reward
                progression = progression.copy(
                    coins = progression.coins + reward.totalCoins,
                    winStreak = reward.winStreakAfter,
                    totalWins = progression.totalWins + (if (hud.position == 1) 1 else 0),
                    totalRaces = progression.totalRaces + 1
                )
            }
        }
    }

    // "Press anything to start" from keyboard or gamepad advances INTRO -> MAIN_MENU with tick!
    LaunchedEffect(anyKeySeq) {
        if (anyKeySeq > 0 && screen == AppScreen.INTRO) {
            audio.playTick()
            screen = AppScreen.MAIN_MENU
        }
    }

    // Zero-permission Android SAF Audio Document Picker for user's own music file
    val musicPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: SecurityException) {
                // Non-persistable provider; still plays for the current session
            }
            val title = MusicPlayer.queryDisplayName(context, uri)
            settings = settings.copy(musicUri = uri.toString(), musicTitle = title)
            audio.playTick()
        }
    }

    // Back button navigation for every secondary screen
    BackHandler(enabled = screen != AppScreen.INTRO && screen != AppScreen.MAIN_MENU) {
        audio.playTick()
        if (screen == AppScreen.SKINS || screen == AppScreen.CHARACTER_SELECT) {
            input.previewLoadout = null
            input.isShopPreview = false
            input.isCharacterSelect = false
            input.showWeaponPreview = false
            input.showHelmetPreview = false
            input.previewNitro = false
            input.previewYawOffset = 0f
            isFirstTimeStarterFlow = false
        }
        screen = when (screen) {
            AppScreen.RACE_SETUP, AppScreen.TRAINING_SETUP, AppScreen.TOURNAMENT_BRACKET -> AppScreen.PLAY_MENU
            AppScreen.RACING -> if (isTournamentRace) {
                isTournamentRace = false
                AppScreen.TOURNAMENT_BRACKET
            } else AppScreen.MAIN_MENU
            AppScreen.PLAY_MENU, AppScreen.SETTINGS, AppScreen.SKINS, AppScreen.CHARACTER_SELECT, AppScreen.TRAINING -> AppScreen.MAIN_MENU
            AppScreen.INTRO, AppScreen.MAIN_MENU -> AppScreen.MAIN_MENU
        }
    }

    val supportsEs3 = remember(context) {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        (am?.deviceConfigurationInfo?.reqGlEsVersion ?: 0) >= 0x30000
    }

    if (!supportsEs3) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(LagoonDeep)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(R.string.gles_unavailable),
                style = MaterialTheme.typography.titleMedium,
                color = MarbleIvory
            )
        }
        return
    }

    val glView = remember {
        GLSurfaceView(context).apply {
            setEGLContextClientVersion(3)
            preserveEGLContextOnPause = true
            val renderer = LagoonRenderer(
                context = context.applicationContext,
                input = input,
                audio = audio,
                onHudUpdate = { snapshot ->
                    post { hud = snapshot }
                }
            )
            setRenderer(renderer)
            renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
            keepScreenOn = true
        }
    }

    DisposableEffect(lifecycleOwner, glView) {
        audio.start()
        musicPlayer.onResume()
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    glView.onResume()
                    audio.start()
                    musicPlayer.onResume()
                }
                Lifecycle.Event.ON_PAUSE -> {
                    glView.onPause()
                    audio.stop()
                    musicPlayer.onPause()
                }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            musicPlayer.release()
            audio.stop()
            glView.onPause()
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
        BoxWithConstraints(modifier = modifier.fillMaxSize()) {
            val isPortrait = maxHeight > maxWidth

            // Live 3D Venice lagoon background (always running smoothly beneath menus & racing!)
            AndroidView(
                factory = { glView },
                modifier = Modifier.fillMaxSize()
            )

            AnimatedVisibility(
                visible = screen == AppScreen.INTRO,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                IntroOverlay(
                    strings = strings,
                    onStart = {
                        audio.playTick()
                        screen = AppScreen.MAIN_MENU
                    }
                )
            }

            AnimatedVisibility(
                visible = screen == AppScreen.MAIN_MENU,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                MainMenuOverlay(
                    strings = strings,
                    coins = progression.coins,
                    winStreak = progression.winStreak,
                    onPlay = {
                        audio.playTick()
                        if (!progression.hasChosenStarter) {
                            isFirstTimeStarterFlow = true
                            previewCharacterId = progression.equipped.characterId
                            input.previewYawOffset = 0f
                            screen = AppScreen.CHARACTER_SELECT
                        } else {
                            screen = AppScreen.PLAY_MENU
                        }
                    },
                    onCharacters = {
                        audio.playTick()
                        isFirstTimeStarterFlow = false
                        previewCharacterId = progression.equipped.characterId
                        input.previewYawOffset = 0f
                        screen = AppScreen.CHARACTER_SELECT
                    },
                    onSkins = {
                        audio.playTick()
                        selectedShopCategory = SkinCategory.JET_SKI
                        previewSkinId = progression.equipped.jetSkiId
                        input.previewYawOffset = 0f
                        screen = AppScreen.SKINS
                    },
                    onSettings = {
                        audio.playTick()
                        screen = AppScreen.SETTINGS
                    },
                    onSupport = {
                        audio.playTick()
                        showSupportDialog = true
                    }
                )
            }

            AnimatedVisibility(
                visible = screen == AppScreen.CHARACTER_SELECT,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                CharacterSelectScreen(
                    strings = strings,
                    progression = progression,
                    selectedCharacterId = previewCharacterId,
                    isFirstTimeStarterPick = isFirstTimeStarterFlow,
                    onSelectCharacter = { warrior ->
                        audio.playTick()
                        previewCharacterId = warrior.id
                    },
                    onLockedClick = { title ->
                        audio.playTick()
                        comingSoonFeature = title
                    },
                    onConfirmOrEquip = { warrior ->
                        audio.playStartBeep(true)
                        val wasStarterFlow = isFirstTimeStarterFlow
                        progression = progression.copy(
                            hasChosenStarter = true,
                            equipped = progression.equipped.copy(characterId = warrior.id)
                        )
                        isFirstTimeStarterFlow = false
                        input.previewYawOffset = 0f
                        if (wasStarterFlow) {
                            screen = AppScreen.PLAY_MENU
                        }
                    },
                    onBuyCharacter = { warrior ->
                        if (progression.coins >= warrior.price && warrior.id !in progression.ownedCharacterIds) {
                            audio.playStartBeep(true)
                            progression = progression.copy(
                                coins = progression.coins - warrior.price,
                                ownedCharacterIds = progression.ownedCharacterIds + warrior.id,
                                hasChosenStarter = true,
                                equipped = progression.equipped.copy(characterId = warrior.id)
                            )
                        }
                    },
                    onDragRotate = { delta ->
                        input.previewYawOffset += delta
                    },
                    onBack = {
                        audio.playTick()
                        input.previewLoadout = null
                        input.isCharacterSelect = false
                        input.previewYawOffset = 0f
                        isFirstTimeStarterFlow = false
                        screen = AppScreen.MAIN_MENU
                    }
                )
            }

            AnimatedVisibility(
                visible = screen == AppScreen.PLAY_MENU,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                PlayModesOverlay(
                    strings = strings,
                    onBack = {
                        audio.playTick()
                        screen = AppScreen.MAIN_MENU
                    },
                    onSelectRace = {
                        audio.playTick()
                        screen = AppScreen.RACE_SETUP
                    },
                    onSelectTraining = {
                        audio.playTick()
                        screen = AppScreen.TRAINING_SETUP
                    },
                    onSelectTournament = {
                        audio.playTick()
                        tournamentMatchSummary = null
                        screen = AppScreen.TOURNAMENT_BRACKET
                    },
                    onComingSoon = { feature ->
                        audio.playTick()
                        comingSoonFeature = feature
                    }
                )
            }

            AnimatedVisibility(
                visible = screen == AppScreen.TOURNAMENT_BRACKET,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                TournamentBracketScreen(
                    state = tournamentState,
                    trophiesWon = progression.tournamentsWon,
                    strings = strings,
                    onStartNextMatch = { match ->
                        audio.playStartBeep(true)
                        isTournamentRace = true
                        tournamentMatchSummary = null
                        rewardAwardedForFinish = false
                        lastReward = null
                        val cfg = RaceConfig(
                            trackId = match.trackId,
                            difficulty = raceConfig.difficulty,
                            opponents = 1, // Strict 1v1 knockout match: player vs 1 rival, no teammate
                            laps = match.round.laps,
                            tournamentTeammateName = null
                        )
                        raceConfig = cfg
                        input.raceConfig = cfg
                        input.configuredLaps = cfg.laps
                        input.pendingResetToStart = true
                        screen = AppScreen.RACING
                    },
                    onNewTournament = {
                        audio.playTick()
                        tournamentState = TournamentManager.createNewTournament()
                        tournamentMatchSummary = null
                    },
                    onBack = {
                        audio.playTick()
                        screen = AppScreen.PLAY_MENU
                    }
                )
            }

            AnimatedVisibility(
                visible = screen == AppScreen.TRAINING_SETUP,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                TrainingSetupScreen(
                    strings = strings,
                    config = trainingConfig,
                    onConfigChange = {
                        audio.playTick()
                        trainingConfig = it
                        input.trainingConfig = it
                        input.raceConfig = input.raceConfig.copy(trackId = it.trackId)
                    },
                    onBack = {
                        audio.playTick()
                        screen = AppScreen.PLAY_MENU
                    },
                    onStartTraining = {
                        audio.playTick()
                        input.trainingConfig = trainingConfig
                        input.pendingStartTraining = true
                        screen = AppScreen.TRAINING
                    }
                )
            }

            AnimatedVisibility(
                visible = screen == AppScreen.RACE_SETUP,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                TrackSelectScreen(
                    strings = strings,
                    config = raceConfig,
                    onConfigChange = {
                        audio.playTick()
                        raceConfig = it
                        input.raceConfig = it
                    },
                    onBack = {
                        audio.playTick()
                        screen = AppScreen.PLAY_MENU
                    },
                    onComingSoon = { feature ->
                        audio.playTick()
                        comingSoonFeature = feature
                    },
                    onStartRace = {
                        audio.playTick()
                        isTournamentRace = false
                        tournamentMatchSummary = null
                        rewardAwardedForFinish = false
                        lastReward = null
                        val soloCfg = raceConfig.copy(tournamentTeammateName = null)
                        raceConfig = soloCfg
                        input.raceConfig = soloCfg
                        input.configuredLaps = soloCfg.laps
                        input.pendingResetToStart = true
                        screen = AppScreen.RACING
                    }
                )
            }

            AnimatedVisibility(
                visible = screen == AppScreen.SETTINGS,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                SettingsOverlay(
                    strings = strings,
                    settings = settings,
                    onSettingsChange = { settings = it },
                    onPickMusic = {
                        audio.playTick()
                        musicPickerLauncher.launch(arrayOf("audio/*"))
                    },
                    onClearMusic = {
                        audio.playTick()
                        settings = settings.copy(musicUri = null, musicTitle = null)
                    },
                    onBack = {
                        audio.playTick()
                        screen = AppScreen.MAIN_MENU
                    }
                )
            }

            AnimatedVisibility(
                visible = screen == AppScreen.SKINS,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                SkinsShopScreen(
                    strings = strings,
                    progression = progression,
                    selectedCategory = selectedShopCategory,
                    selectedSkinId = previewSkinId,
                    onSelectCategory = { cat ->
                        audio.playTick()
                        selectedShopCategory = cat
                        previewSkinId = progression.equipped.get(cat)
                    },
                    onSelectSkin = { item ->
                        audio.playTick()
                        previewSkinId = item.id
                    },
                    onBuySkin = { item ->
                        if (progression.coins >= item.price && item.id !in progression.ownedIds) {
                            audio.playStartBeep(true)
                            progression = progression.copy(
                                coins = progression.coins - item.price,
                                ownedIds = progression.ownedIds + item.id,
                                equipped = progression.equipped.withEquipped(item.category, item.id)
                            )
                        }
                    },
                    onEquipSkin = { item ->
                        if (item.id in progression.ownedIds) {
                            audio.playTick()
                            progression = progression.copy(
                                equipped = progression.equipped.withEquipped(item.category, item.id)
                            )
                        }
                    },
                    onDragRotate = { delta ->
                        input.previewYawOffset += delta
                    },
                    onBack = {
                        audio.playTick()
                        input.previewLoadout = null
                        input.isShopPreview = false
                        input.showWeaponPreview = false
                        input.showHelmetPreview = false
                        input.previewNitro = false
                        input.previewYawOffset = 0f
                        screen = AppScreen.MAIN_MENU
                    }
                )
            }

            AnimatedVisibility(
                visible = screen == AppScreen.RACING || screen == AppScreen.TRAINING,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                ActiveRacingHud(
                    hud = hud.copy(isMuted = settings.isMuted),
                    strings = strings,
                    reward = lastReward,
                    totalCoins = progression.coins,
                    onSteerChange = { input.touchSteer = it },
                    onThrottleChange = { input.touchThrottle = it },
                    onBrakeChange = { input.touchBrake = it },
                    onNitroChange = { input.touchNitro = it },
                    onKick = { input.pendingKick = true },
                    onUseItem = { input.pendingUseItem = true },
                    onCycleCamera = { input.pendingCameraCycle = true },
                    onReset = { input.pendingReset = true },
                    onToggleMute = {
                        audio.playTick()
                        settings = settings.copy(isMuted = !settings.isMuted)
                    },
                    onOpenMenu = {
                        audio.playTick()
                        input.touchSteer = 0f
                        input.touchThrottle = 0f
                        input.touchBrake = 0f
                        input.touchNitro = false
                        rewardAwardedForFinish = false
                        lastReward = null
                        screen = AppScreen.MAIN_MENU
                    },
                    onRaceAgain = {
                        audio.playTick()
                        rewardAwardedForFinish = false
                        lastReward = null
                        input.touchNitro = false
                        if (screen == AppScreen.TRAINING) {
                            input.trainingConfig = trainingConfig
                            input.pendingStartTraining = true
                        } else {
                            input.raceConfig = raceConfig
                            input.pendingResetToStart = true
                        }
                    }
                )
            }

            if (screen == AppScreen.TRAINING && hud.training.completed) {
                TrainingCompleteOverlay(
                    hud = hud,
                    strings = strings,
                    onRetry = {
                        audio.playTick()
                        input.touchNitro = false
                        input.trainingConfig = trainingConfig
                        input.pendingStartTraining = true
                    },
                    onMenu = {
                        audio.playTick()
                        input.touchSteer = 0f
                        input.touchThrottle = 0f
                        input.touchBrake = 0f
                        input.touchNitro = false
                        screen = AppScreen.MAIN_MENU
                    }
                )
            }

            if (screen == AppScreen.RACING && isTournamentRace && hud.raceFinished && tournamentMatchSummary != null) {
                TournamentMatchResultOverlay(
                    summary = tournamentMatchSummary!!,
                    strings = strings,
                    onContinueToBracket = {
                        audio.playTick()
                        input.touchSteer = 0f
                        input.touchThrottle = 0f
                        input.touchBrake = 0f
                        input.touchNitro = false
                        isTournamentRace = false
                        tournamentMatchSummary = null
                        rewardAwardedForFinish = false
                        lastReward = null
                        screen = AppScreen.TOURNAMENT_BRACKET
                    },
                    onMenu = {
                        audio.playTick()
                        input.touchSteer = 0f
                        input.touchThrottle = 0f
                        input.touchBrake = 0f
                        input.touchNitro = false
                        isTournamentRace = false
                        tournamentMatchSummary = null
                        rewardAwardedForFinish = false
                        lastReward = null
                        screen = AppScreen.MAIN_MENU
                    }
                )
            }

            if (showSupportDialog) {
                SupportRatingDialog(
                    strings = strings,
                    onOpenInstagram = {
                        audio.playTick()
                        try {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(INSTAGRAM_URL))
                            context.startActivity(intent)
                        } catch (_: Throwable) {}
                    },
                    onDismiss = { showSupportDialog = false }
                )
            }

            comingSoonFeature?.let { title ->
                ComingSoonDialog(
                    featureTitle = title,
                    strings = strings,
                    onDismiss = { comingSoonFeature = null }
                )
            }

            // Landscape-only enforcement overlay shown whenever the window is portrait
            if (isPortrait) {
                RotatePhoneOverlay(strings = strings)
            }
        }
    }
}
