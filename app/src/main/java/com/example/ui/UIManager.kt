package com.example.ui

import android.app.Application
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.game.model.BattleMapId
import com.example.game.model.Difficulty
import com.example.game.model.GameMode
import com.example.game.model.ScreenRoute
import com.example.game.model.TimeOfDay
import com.example.game.systems.AudioManager
import com.example.game.systems.GameEngine
import com.example.game.systems.LocalOfflineMultiplayerService
import com.example.game.systems.MultiplayerInterface
import com.example.game.systems.ProfileManager
import com.example.game.systems.ProgressionManager
import com.example.game.systems.SettingsManager
import com.example.game.systems.StorageManager
import com.example.ui.screens.CharacterCustomizeScreen
import com.example.ui.screens.CharacterSelectScreen
import com.example.ui.screens.FriendsScreen
import com.example.ui.screens.GameplayHudScreen
import com.example.ui.screens.InventoryScreen
import com.example.ui.screens.LeaderboardScreen
import com.example.ui.screens.LoadingScreen
import com.example.ui.screens.LobbyScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.MapSelectScreen
import com.example.ui.screens.MatchResultsScreen
import com.example.ui.screens.MissionsScreen
import com.example.ui.screens.ModeSelectScreen
import com.example.ui.screens.OutcomeScreen
import com.example.ui.screens.PauseScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.RegisterScreen
import com.example.ui.screens.RewardsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.SquadScreen
import com.example.ui.screens.TrainingHubScreen
import com.example.ui.screens.WelcomeScreen

class UIManagerViewModel(app: Application) : AndroidViewModel(app) {
    val storage = StorageManager(app)
    val progression = ProgressionManager(storage)
    val settingsManager = SettingsManager(storage)
    val profileManager = ProfileManager(storage, progression)
    val audioManager = AudioManager(app, settingsManager)
    val multiplayer: MultiplayerInterface = LocalOfflineMultiplayerService()
    val gameEngine = GameEngine(settingsManager, profileManager, audioManager)

    var selectedMode by mutableStateOf(GameMode.SURVIVAL)
    var selectedMap by mutableStateOf(BattleMapId.DECCAN_ISLAND)
    var selectedDifficulty by mutableStateOf(Difficulty.MEDIUM)
    var timeOfDay by mutableStateOf(TimeOfDay.DAY)
    var botFillEnabled by mutableStateOf(true)
    var friendsRevision by mutableStateOf(0)

    val backStack = mutableStateListOf(ScreenRoute.SPLASH)
    val currentRoute: ScreenRoute get() = backStack.lastOrNull() ?: ScreenRoute.LOBBY

    fun navigate(route: ScreenRoute) {
        audioManager.playClick()
        if (currentRoute == route) return
        backStack.add(route)
    }

    fun replaceRoot(route: ScreenRoute) {
        backStack.clear()
        backStack.add(route)
    }

    fun popBack() {
        audioManager.playClick()
        if (backStack.size > 1) {
            backStack.removeAt(backStack.lastIndex)
            if (currentRoute == ScreenRoute.GAMEPLAY) {
                gameEngine.setPaused(false)
            }
        }
    }

    fun launchSelectedMatch(overrideMode: GameMode? = null) {
        if (overrideMode != null) selectedMode = overrideMode
        multiplayer.requestMatchmaking(selectedMode, selectedMap)
        navigate(ScreenRoute.MATCH_LOADING)
    }

    fun startEngineNow() {
        gameEngine.startMatch(selectedMode, selectedMap, selectedDifficulty, timeOfDay)
        replaceRoot(ScreenRoute.GAMEPLAY)
    }

    fun returnToLobby() {
        audioManager.setGameplayAmbience(false)
        gameEngine.setPaused(true)
        replaceRoot(ScreenRoute.LOBBY)
    }

    override fun onCleared() {
        audioManager.stopAll()
        super.onCleared()
    }
}

@Composable
fun BattlezoneApp(vm: UIManagerViewModel = viewModel()) {
    val profile by vm.profileManager.profile.collectAsStateWithLifecycle()
    val account by vm.profileManager.account.collectAsStateWithLifecycle()
    val settings by vm.settingsManager.settings.collectAsStateWithLifecycle()
    val missions by vm.progression.missions.collectAsStateWithLifecycle()
    val hud by vm.gameEngine.hudState.collectAsStateWithLifecycle()

    val route = vm.currentRoute

    LaunchedEffect(Unit) {
        vm.audioManager.startLobbyMusic()
    }

    // Transition automatically to Victory or Defeat screen when a match finishes
    LaunchedEffect(hud.matchFinished, hud.matchVictory, route) {
        if (hud.matchFinished && route == ScreenRoute.GAMEPLAY) {
            vm.replaceRoot(if (hud.matchVictory) ScreenRoute.VICTORY else ScreenRoute.DEFEAT)
        }
    }

    // Support system back button on all secondary screens
    BackHandler(enabled = vm.backStack.size > 1 && route != ScreenRoute.SPLASH && route != ScreenRoute.LOADING && route != ScreenRoute.MATCH_LOADING) {
        when (route) {
            ScreenRoute.GAMEPLAY -> {
                vm.gameEngine.setPaused(true)
                vm.navigate(ScreenRoute.PAUSE)
            }
            ScreenRoute.PAUSE -> {
                vm.popBack()
            }
            ScreenRoute.INVENTORY -> {
                vm.popBack()
            }
            else -> vm.popBack()
        }
    }

    val canClaimDaily = vm.progression.canClaimDailyLogin(profile)
    val streakCoins = vm.progression.dailyRewardCoinsForDay(
        if (canClaimDaily) (profile.loginStreak % 7) + 1 else profile.loginStreak
    )

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = route,
            transitionSpec = {
                (fadeIn(animationSpec = tween(220)) +
                    slideInHorizontally(animationSpec = tween(220)) { (it * 0.03f).toInt() }) togetherWith
                    (fadeOut(animationSpec = tween(170)) +
                        slideOutHorizontally(animationSpec = tween(170)) { -(it * 0.02f).toInt() })
            },
            label = "screen_transition",
        ) { screen ->
            when (screen) {
                ScreenRoute.SPLASH -> SplashScreen(
                    onFinished = { vm.replaceRoot(ScreenRoute.LOADING) }
                )
                ScreenRoute.LOADING -> LoadingScreen(
                    onFinished = {
                        vm.replaceRoot(if (account.isSignedIn) ScreenRoute.LOBBY else ScreenRoute.WELCOME)
                    }
                )
                ScreenRoute.WELCOME -> WelcomeScreen(
                    onGuestPlay = {
                        vm.profileManager.continueAsGuest()
                        vm.audioManager.playNotification()
                        vm.replaceRoot(ScreenRoute.LOBBY)
                    },
                    onLogin = { vm.navigate(ScreenRoute.LOGIN) },
                    onRegister = { vm.navigate(ScreenRoute.REGISTER) },
                )
                ScreenRoute.LOGIN -> LoginScreen(
                    onBack = { vm.popBack() },
                    onLoginSubmit = { email, pwd -> vm.profileManager.loginLocalAccount(email, pwd) },
                    onGoRegister = { vm.navigate(ScreenRoute.REGISTER) },
                    onSuccess = { vm.replaceRoot(ScreenRoute.LOBBY) },
                )
                ScreenRoute.REGISTER -> RegisterScreen(
                    onBack = { vm.popBack() },
                    onRegisterSubmit = { user, email, pwd -> vm.profileManager.registerLocalAccount(user, email, pwd) },
                    onSuccess = { vm.replaceRoot(ScreenRoute.LOBBY) },
                )
                ScreenRoute.LOBBY -> LobbyScreen(
                    engine = vm.gameEngine,
                    multiplayer = vm.multiplayer,
                    profile = profile,
                    rankTitle = vm.progression.rankForLevel(profile.level),
                    xpNeeded = vm.progression.xpForNextLevel(profile.level),
                    selectedMode = vm.selectedMode,
                    selectedMap = vm.selectedMap,
                    timeOfDay = vm.timeOfDay,
                    hasDailyReward = canClaimDaily,
                    onNavigate = { vm.navigate(it) },
                    onStartGame = { vm.launchSelectedMatch() },
                    onToggleTime = {
                        vm.audioManager.playClick()
                        vm.timeOfDay = if (vm.timeOfDay == TimeOfDay.DAY) TimeOfDay.NIGHT else TimeOfDay.DAY
                    },
                    onSelectMap = { map ->
                        vm.audioManager.playClick()
                        vm.selectedMap = map
                        vm.timeOfDay = map.defaultTime
                    },
                )
                ScreenRoute.CHARACTER_SELECT -> CharacterSelectScreen(
                    engine = vm.gameEngine,
                    profile = profile,
                    onSelectCharacter = { id ->
                        vm.audioManager.playClick()
                        vm.profileManager.updateCustomization { it.copy(characterId = id) }
                    },
                    onOpenCustomize = { vm.navigate(ScreenRoute.CHARACTER_CUSTOMIZE) },
                    onBack = { vm.popBack() },
                )
                ScreenRoute.CHARACTER_CUSTOMIZE -> CharacterCustomizeScreen(
                    engine = vm.gameEngine,
                    profile = profile,
                    onSelectOutfit = { id, cost ->
                        if (vm.profileManager.unlockOutfit(id, cost)) {
                            vm.profileManager.updateCustomization { it.copy(outfitId = id) }
                            vm.audioManager.playPickup()
                        }
                    },
                    onSelectHair = { id ->
                        vm.audioManager.playClick()
                        vm.profileManager.updateCustomization { it.copy(hairStyleId = id) }
                    },
                    onSelectHairColor = { idx ->
                        vm.audioManager.playClick()
                        vm.profileManager.updateCustomization { it.copy(hairColorIndex = idx) }
                    },
                    onSelectAccessory = { id ->
                        vm.audioManager.playClick()
                        vm.profileManager.updateCustomization { it.copy(accessoryId = id) }
                    },
                    onSelectWeapon = { id ->
                        vm.audioManager.playClick()
                        vm.profileManager.updateCustomization { it.copy(equippedWeaponId = id) }
                    },
                    onUpgradeWeapon = { id ->
                        if (vm.profileManager.upgradeWeapon(id)) vm.audioManager.playNotification()
                    },
                    onSelectSkin = { id, cost ->
                        if (vm.profileManager.unlockSkin(id, cost)) {
                            vm.profileManager.updateCustomization { it.copy(weaponSkinId = id) }
                            vm.audioManager.playPickup()
                        }
                    },
                    onBack = { vm.popBack() },
                )
                ScreenRoute.MODE_SELECT -> ModeSelectScreen(
                    selectedMode = vm.selectedMode,
                    difficulty = vm.selectedDifficulty,
                    onSelectMode = { vm.audioManager.playClick(); vm.selectedMode = it },
                    onSelectDifficulty = { vm.audioManager.playClick(); vm.selectedDifficulty = it },
                    onContinueToMap = { vm.navigate(ScreenRoute.MAP_SELECT) },
                    onBack = { vm.popBack() },
                )
                ScreenRoute.MAP_SELECT -> MapSelectScreen(
                    selectedMap = vm.selectedMap,
                    timeOfDay = vm.timeOfDay,
                    onSelectMap = {
                        vm.audioManager.playClick()
                        vm.selectedMap = it
                        vm.timeOfDay = it.defaultTime
                    },
                    onSetTimeOfDay = { vm.audioManager.playClick(); vm.timeOfDay = it },
                    onLaunchMatch = { vm.launchSelectedMatch() },
                    onBack = { vm.popBack() },
                )
                ScreenRoute.MATCH_LOADING -> LoadingScreen(
                    title = "DEPLOYING: ${vm.selectedMap.title.uppercase()}",
                    subtitle = "${vm.selectedMode.title} • ${vm.timeOfDay.label} • Initializing 3D arena...",
                    onFinished = { vm.startEngineNow() },
                )
                ScreenRoute.GAMEPLAY -> GameplayHudScreen(
                    engine = vm.gameEngine,
                    hud = hud,
                    controlLayout = settings.controlLayout,
                    onOpenPause = {
                        vm.gameEngine.setPaused(true)
                        vm.navigate(ScreenRoute.PAUSE)
                    },
                    onOpenInventory = {
                        vm.gameEngine.setPaused(true)
                        vm.navigate(ScreenRoute.INVENTORY)
                    },
                    onFinishTraining = { vm.gameEngine.exitTrainingAndFinish() },
                )
                ScreenRoute.INVENTORY -> InventoryScreen(
                    hud = hud,
                    onEquipWeapon = { wid ->
                        val idx = hud.weaponSlots.indexOfFirst { it.id == wid }
                        if (idx >= 0) vm.gameEngine.switchWeapon(idx)
                        vm.popBack()
                    },
                    onUseMedkit = { vm.gameEngine.useHealKit(); vm.popBack() },
                    onUseShield = { vm.gameEngine.useShieldCell(); vm.popBack() },
                    onUseEnergy = { vm.gameEngine.useEnergyPack(); vm.popBack() },
                    onBack = { vm.popBack() },
                )
                ScreenRoute.PAUSE -> PauseScreen(
                    onResume = { vm.popBack() },
                    onSettings = { vm.navigate(ScreenRoute.SETTINGS) },
                    onRestart = { vm.launchSelectedMatch() },
                    onLobby = { vm.returnToLobby() },
                )
                ScreenRoute.VICTORY -> OutcomeScreen(
                    engine = vm.gameEngine,
                    victory = true,
                    summary = hud.resultSummary,
                    onViewResults = { vm.navigate(ScreenRoute.MATCH_RESULTS) },
                    onRestart = { vm.launchSelectedMatch() },
                    onLobby = { vm.returnToLobby() },
                )
                ScreenRoute.DEFEAT -> OutcomeScreen(
                    engine = vm.gameEngine,
                    victory = false,
                    summary = hud.resultSummary,
                    onViewResults = { vm.navigate(ScreenRoute.MATCH_RESULTS) },
                    onRestart = { vm.launchSelectedMatch() },
                    onLobby = { vm.returnToLobby() },
                )
                ScreenRoute.MATCH_RESULTS -> MatchResultsScreen(
                    summary = hud.resultSummary,
                    onRestart = { vm.launchSelectedMatch() },
                    onLobby = { vm.returnToLobby() },
                )
                ScreenRoute.PROFILE -> ProfileScreen(
                    profile = profile,
                    account = account,
                    rankTitle = vm.progression.rankForLevel(profile.level),
                    xpNeeded = vm.progression.xpForNextLevel(profile.level),
                    achievements = vm.progression.buildAchievements(profile),
                    onSignOut = {
                        vm.profileManager.signOut()
                        vm.replaceRoot(ScreenRoute.WELCOME)
                    },
                    onBack = { vm.popBack() },
                )
                ScreenRoute.LEADERBOARD -> LeaderboardScreen(
                    entries = vm.progression.buildLeaderboard(profile),
                    onBack = { vm.popBack() },
                )
                ScreenRoute.MISSIONS -> MissionsScreen(
                    missions = missions,
                    coins = profile.coins,
                    onClaim = { id ->
                        vm.progression.claimMission(id)?.let { (coins, xp) ->
                            vm.profileManager.grantRewards(coins, xp)
                            vm.audioManager.playNotification()
                        }
                    },
                    onBack = { vm.popBack() },
                )
                ScreenRoute.REWARDS -> RewardsScreen(
                    profile = profile,
                    canClaimDaily = canClaimDaily,
                    streakCoins = streakCoins,
                    onClaimDaily = {
                        if (vm.profileManager.claimDailyLoginReward() != null) {
                            vm.audioManager.playNotification()
                        }
                    },
                    onUnlockOutfit = { id, cost ->
                        if (vm.profileManager.unlockOutfit(id, cost)) {
                            vm.audioManager.playPickup()
                        }
                    },
                    onBack = { vm.popBack() },
                )
                ScreenRoute.FRIENDS -> {
                    val rev = vm.friendsRevision // subscribe to updates
                    val friends = remember(rev) { vm.multiplayer.getFriends() }
                    FriendsScreen(
                        friends = friends,
                        statusNotice = vm.multiplayer.getStatusNotice(),
                        onInvite = { id ->
                            vm.audioManager.playClick()
                            vm.multiplayer.inviteFriend(id)
                            vm.friendsRevision++
                        },
                        onBack = { vm.popBack() },
                    )
                }
                ScreenRoute.SQUAD -> {
                    val squad = remember(vm.botFillEnabled) { vm.multiplayer.getSquadMembers() }
                    SquadScreen(
                        username = profile.username,
                        squad = squad,
                        botFill = vm.botFillEnabled,
                        statusNotice = vm.multiplayer.getStatusNotice(),
                        onToggleBotFill = { enabled ->
                            vm.botFillEnabled = enabled
                            vm.multiplayer.toggleSquadFill(enabled)
                        },
                        onDeploySquad = { vm.launchSelectedMatch(GameMode.TEAM_BATTLE) },
                        onBack = { vm.popBack() },
                    )
                }
                ScreenRoute.TRAINING -> TrainingHubScreen(
                    onStartTraining = { vm.launchSelectedMatch(GameMode.TRAINING) },
                    onBack = { vm.popBack() },
                )
                ScreenRoute.SETTINGS -> SettingsScreen(
                    settings = settings,
                    languages = vm.settingsManager.availableLanguages,
                    onGraphics = vm.settingsManager::setGraphicsQuality,
                    onFps = vm.settingsManager::setTargetFps,
                    onCameraSens = vm.settingsManager::setCameraSensitivity,
                    onAimSens = vm.settingsManager::setAimSensitivity,
                    onMasterVol = vm.settingsManager::setMasterVolume,
                    onMusicVol = vm.settingsManager::setMusicVolume,
                    onSfxVol = vm.settingsManager::setSfxVolume,
                    onLanguage = vm.settingsManager::setLanguage,
                    onVibration = vm.settingsManager::setVibration,
                    onNotifications = vm.settingsManager::setNotifications,
                    onPrivacyShare = vm.settingsManager::setShareMatchStats,
                    onDebugRig = vm.settingsManager::setDebugRigOverlay,
                    onControlScale = { s ->
                        vm.settingsManager.updateControlLayout(settings.controlLayout.copy(buttonScale = s))
                    },
                    onJoystickX = { x ->
                        vm.settingsManager.updateControlLayout(settings.controlLayout.copy(joystickOffsetX = x))
                    },
                    onFireX = { x ->
                        vm.settingsManager.updateControlLayout(settings.controlLayout.copy(fireOffsetX = x))
                    },
                    onReset = {
                        vm.settingsManager.resetSettings()
                        vm.audioManager.playClick()
                    },
                    onBack = { vm.popBack() },
                )
            }
        }
    }
}
