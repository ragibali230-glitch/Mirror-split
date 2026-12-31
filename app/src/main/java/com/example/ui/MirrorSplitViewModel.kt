package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.HapticEngine
import com.example.audio.SoundEngine
import com.example.data.ActiveAdPrompt
import com.example.data.AdManager
import com.example.data.AdSlotType
import com.example.data.DailyChallenge
import com.example.data.DailyGoalType
import com.example.data.GameMode
import com.example.data.GameStorage
import com.example.data.OrbShape
import com.example.data.PlayerProgress
import com.example.data.PowerUpType
import com.example.data.ScreenState
import com.example.data.TrailStyle
import com.example.data.WorldTheme
import com.example.game.GameCallbacks
import com.example.game.GameEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HudSnapshot(
    val mode: GameMode = GameMode.LEVELS,
    val level: Int = 1,
    val tierLabel: String = "Warm-Up",
    val theme: WorldTheme = WorldTheme.DAYLIGHT,
    val progressRatio: Float = 0f,
    val score: Int = 0,
    val distanceMeters: Int = 0,
    val runCoins: Int = 0,
    val runNearMisses: Int = 0,
    val combo: Int = 1,
    val hasShield: Boolean = false,
    val slowMoRatio: Float = 0f,
    val magnetRatio: Float = 0f,
    val isPolaritySwapped: Boolean = false,
    val showTutorialHint: Boolean = false,
    val isNewHighScore: Boolean = false,
    val canRevive: Boolean = true
)

data class MirrorSplitUiState(
    val screen: ScreenState = ScreenState.HOME,
    val progress: PlayerProgress = PlayerProgress(),
    val dailyChallenge: DailyChallenge = DailyChallenge.forToday(),
    val hud: HudSnapshot = HudSnapshot(),
    val showLevelPicker: Boolean = false,
    val showShop: Boolean = false,
    val showDaily: Boolean = false,
    val showSettings: Boolean = false,
    val activeAdPrompt: ActiveAdPrompt? = null,
    val pendingReviveEarned: Boolean = false
) {
    val isDailyRewardReady: Boolean
        get() = !progress.dailyClaimed && progress.dailyProgress >= dailyChallenge.target
}

class MirrorSplitViewModel(application: Application) : AndroidViewModel(application) {
    private val storage = GameStorage(application)
    val soundEngine = SoundEngine()
    val hapticEngine = HapticEngine(application)
    private val adManager = AdManager()

    private var runStartHighScore: Int = 0
    private var usedReviveInRun: Boolean = false

    private val _uiState = MutableStateFlow(
        MirrorSplitUiState(
            progress = storage.load(),
            dailyChallenge = DailyChallenge.forToday()
        )
    )
    val uiState: StateFlow<MirrorSplitUiState> = _uiState.asStateFlow()

    val engine: GameEngine = GameEngine(
        callbacks = object : GameCallbacks {
            override fun onSwap() {
                soundEngine.playSwap()
                hapticEngine.tickSwap()
            }

            override fun onCoin(combo: Int) {
                soundEngine.playCoin()
            }

            override fun onNearMiss(combo: Int) {
                soundEngine.playNearMiss(combo)
                hapticEngine.microNearMiss()
            }

            override fun onPowerUp(type: PowerUpType) {
                soundEngine.playPowerUp(type)
                hapticEngine.pickupPowerUp()
            }

            override fun onShieldBreak() {
                soundEngine.playShieldBreak()
                hapticEngine.shieldBreak()
            }

            override fun onGatePass() {
                soundEngine.playGatePass()
            }

            override fun onShatter() {
                soundEngine.playShatter()
                hapticEngine.shatter()
            }

            override fun onLevelComplete(coinsEarned: Int, score: Int, nearMisses: Int) {
                handleLevelComplete(coinsEarned, score, nearMisses)
            }

            override fun onGameOver(coinsEarned: Int, score: Int, distanceMeters: Int, nearMisses: Int) {
                handleGameOver(coinsEarned, score, distanceMeters, nearMisses)
            }
        }
    )

    init {
        val loaded = _uiState.value.progress
        soundEngine.enabled = loaded.soundEnabled
        hapticEngine.enabled = loaded.vibrationEnabled
        engine.startAmbientHome()
    }

    fun startLevelsMode(level: Int = _uiState.value.progress.unlockedLevel) {
        soundEngine.playButton()
        usedReviveInRun = false
        runStartHighScore = _uiState.value.progress.highScore
        engine.startRun(GameMode.LEVELS, level)
        syncHudNow()
        _uiState.update {
            it.copy(
                screen = ScreenState.PLAYING,
                showLevelPicker = false,
                showShop = false,
                showDaily = false,
                showSettings = false
            )
        }
    }

    fun startEndlessMode() {
        soundEngine.playButton()
        usedReviveInRun = false
        runStartHighScore = _uiState.value.progress.highScore
        engine.startRun(GameMode.ENDLESS, 1)
        syncHudNow()
        _uiState.update {
            it.copy(
                screen = ScreenState.PLAYING,
                showLevelPicker = false,
                showShop = false,
                showDaily = false,
                showSettings = false
            )
        }
    }

    fun nextLevel() {
        val nextLvl = engine.currentLevel + 1
        startLevelsMode(nextLvl)
    }

    fun restartCurrentRun() {
        if (engine.mode == GameMode.LEVELS) {
            startLevelsMode(engine.currentLevel)
        } else {
            startEndlessMode()
        }
    }

    fun goHome() {
        soundEngine.playButton()
        engine.startAmbientHome()
        soundEngine.pitchScale = 1.0f
        _uiState.update {
            it.copy(
                screen = ScreenState.HOME,
                showLevelPicker = false,
                showShop = false,
                showDaily = false,
                showSettings = false
            )
        }
    }

    fun pauseGame() {
        if (_uiState.value.screen == ScreenState.PLAYING) {
            soundEngine.playButton()
            engine.pause()
            _uiState.update { it.copy(screen = ScreenState.PAUSED) }
        }
    }

    fun resumeGame() {
        if (_uiState.value.screen == ScreenState.PAUSED) {
            soundEngine.playButton()
            engine.resume()
            _uiState.update { it.copy(screen = ScreenState.PLAYING) }
        }
    }

    fun triggerSwap() {
        if (_uiState.value.screen == ScreenState.PLAYING) {
            engine.swapPolarity()
        }
    }

    fun onGameTick(dt: Float, halfWidthToHeightRatio: Float) {
        engine.step(dt, halfWidthToHeightRatio)
        soundEngine.pitchScale = if (engine.slowMoTimer > 0f) 0.78f else 1.0f
        if (_uiState.value.screen == ScreenState.PLAYING) {
            syncHudNow()
        }
    }

    private fun syncHudNow() {
        _uiState.update { state ->
            state.copy(
                hud = HudSnapshot(
                    mode = engine.mode,
                    level = engine.currentLevel,
                    tierLabel = engine.spec.label,
                    theme = engine.theme,
                    progressRatio = engine.progressRatio,
                    score = engine.score,
                    distanceMeters = engine.distanceMeters,
                    runCoins = engine.runCoins,
                    runNearMisses = engine.runNearMisses,
                    combo = engine.nearMissCombo,
                    hasShield = engine.hasShield,
                    slowMoRatio = (engine.slowMoTimer / PowerUpType.SLOW_MO.durationSec).coerceIn(0f, 1f),
                    magnetRatio = (engine.magnetTimer / PowerUpType.MAGNET.durationSec).coerceIn(0f, 1f),
                    isPolaritySwapped = engine.isPolaritySwapped,
                    showTutorialHint = engine.tutorialHintTimer > 0f,
                    isNewHighScore = engine.score > runStartHighScore && engine.score > 0,
                    canRevive = !usedReviveInRun
                )
            )
        }
    }

    private fun handleLevelComplete(coinsEarned: Int, score: Int, nearMisses: Int) {
        soundEngine.playLevelClear()
        hapticEngine.levelClear()
        soundEngine.pitchScale = 1.0f

        val nextUnlocked = maxOf(_uiState.value.progress.unlockedLevel, engine.currentLevel + 1)
        val newCompletedRuns = _uiState.value.progress.completedRuns + 1
        updateProgress { p ->
            val daily = updateDailyProgress(p, nextUnlocked, coinsEarned, nearMisses)
            p.copy(
                unlockedLevel = nextUnlocked,
                coins = p.coins + coinsEarned,
                highScore = maxOf(p.highScore, score),
                completedRuns = newCompletedRuns,
                dailyProgress = daily,
                totalNearMisses = p.totalNearMisses + nearMisses
            )
        }

        val showInterstitial = adManager.shouldShowInterstitial(newCompletedRuns)
        syncHudNow()
        _uiState.update {
            it.copy(
                screen = ScreenState.LEVEL_COMPLETE,
                activeAdPrompt = if (showInterstitial) adManager.createInterstitialPrompt() else null
            )
        }
    }

    private fun handleGameOver(coinsEarned: Int, score: Int, distanceMeters: Int, nearMisses: Int) {
        soundEngine.pitchScale = 1.0f
        val newCompletedRuns = _uiState.value.progress.completedRuns + 1
        updateProgress { p ->
            val daily = updateDailyProgress(p, p.unlockedLevel, coinsEarned, nearMisses)
            p.copy(
                coins = p.coins + coinsEarned,
                highScore = maxOf(p.highScore, score),
                completedRuns = newCompletedRuns,
                dailyProgress = daily,
                totalNearMisses = p.totalNearMisses + nearMisses
            )
        }

        val showInterstitial = adManager.shouldShowInterstitial(newCompletedRuns) && usedReviveInRun
        syncHudNow()
        _uiState.update {
            it.copy(
                screen = ScreenState.GAME_OVER,
                activeAdPrompt = if (showInterstitial) adManager.createInterstitialPrompt() else null
            )
        }
    }

    private fun updateDailyProgress(
        p: PlayerProgress,
        reachedLevel: Int,
        coinsInRun: Int,
        nearMissesInRun: Int
    ): Int {
        val goal = _uiState.value.dailyChallenge
        if (p.dailyClaimed) return p.dailyProgress
        return when (goal.type) {
            DailyGoalType.REACH_LEVEL -> maxOf(p.dailyProgress, reachedLevel)
            DailyGoalType.NEAR_MISSES -> p.dailyProgress + nearMissesInRun
            DailyGoalType.COINS_IN_RUN -> maxOf(p.dailyProgress, coinsInRun)
        }.coerceAtMost(goal.target)
    }

    fun requestRewardedRevive() {
        if (usedReviveInRun) return
        soundEngine.playButton()
        _uiState.update {
            it.copy(
                activeAdPrompt = adManager.createRewardedRevivePrompt(),
                pendingReviveEarned = true
            )
        }
    }

    fun finishActiveAd() {
        val ad = _uiState.value.activeAdPrompt
        val grantRevive = ad?.type == AdSlotType.REWARDED_REVIVE && _uiState.value.pendingReviveEarned
        _uiState.update { it.copy(activeAdPrompt = null, pendingReviveEarned = false) }
        if (grantRevive) {
            usedReviveInRun = true
            engine.reviveWithShield()
            syncHudNow()
            _uiState.update { it.copy(screen = ScreenState.PLAYING) }
        }
    }

    fun claimDailyReward() {
        val state = _uiState.value
        if (!state.isDailyRewardReady) return
        soundEngine.playLevelClear()
        hapticEngine.levelClear()
        updateProgress { p ->
            p.copy(
                coins = p.coins + state.dailyChallenge.rewardCoins,
                dailyClaimed = true
            )
        }
    }

    fun buyOrEquipShape(shape: OrbShape) {
        val p = _uiState.value.progress
        if (p.ownedShapes.contains(shape.id)) {
            soundEngine.playButton()
            updateProgress { it.copy(equippedShape = shape) }
        } else if (p.coins >= shape.cost) {
            soundEngine.playPowerUp(PowerUpType.MAGNET)
            hapticEngine.pickupPowerUp()
            updateProgress {
                it.copy(
                    coins = it.coins - shape.cost,
                    ownedShapes = it.ownedShapes + shape.id,
                    equippedShape = shape
                )
            }
        }
    }

    fun buyOrEquipTrail(trail: TrailStyle) {
        val p = _uiState.value.progress
        if (p.ownedTrails.contains(trail.id)) {
            soundEngine.playButton()
            updateProgress { it.copy(equippedTrail = trail) }
        } else if (p.coins >= trail.cost) {
            soundEngine.playPowerUp(PowerUpType.MAGNET)
            hapticEngine.pickupPowerUp()
            updateProgress {
                it.copy(
                    coins = it.coins - trail.cost,
                    ownedTrails = it.ownedTrails + trail.id,
                    equippedTrail = trail
                )
            }
        }
    }

    fun toggleSound(enabled: Boolean) {
        soundEngine.enabled = enabled
        if (enabled) soundEngine.playButton()
        updateProgress { it.copy(soundEnabled = enabled) }
    }

    fun toggleVibration(enabled: Boolean) {
        hapticEngine.enabled = enabled
        if (enabled) hapticEngine.tickSwap()
        updateProgress { it.copy(vibrationEnabled = enabled) }
    }

    fun resetProgress() {
        soundEngine.playButton()
        val fresh = storage.reset()
        soundEngine.enabled = fresh.soundEnabled
        hapticEngine.enabled = fresh.vibrationEnabled
        _uiState.update { it.copy(progress = fresh, showSettings = false) }
    }

    fun setShowLevelPicker(show: Boolean) {
        if (show) soundEngine.playButton()
        _uiState.update { it.copy(showLevelPicker = show) }
    }

    fun setShowShop(show: Boolean) {
        if (show) soundEngine.playButton()
        _uiState.update { it.copy(showShop = show) }
    }

    fun setShowDaily(show: Boolean) {
        if (show) soundEngine.playButton()
        _uiState.update { it.copy(showDaily = show) }
    }

    fun setShowSettings(show: Boolean) {
        if (show) soundEngine.playButton()
        _uiState.update { it.copy(showSettings = show) }
    }

    private fun updateProgress(transform: (PlayerProgress) -> PlayerProgress) {
        viewModelScope.launch {
            _uiState.update { state ->
                val updated = transform(state.progress)
                storage.save(updated)
                state.copy(progress = updated)
            }
        }
    }
}
