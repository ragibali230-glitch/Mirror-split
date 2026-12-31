package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ScreenState
import com.example.ui.AdPromptDialog
import com.example.ui.DailyChallengeDialog
import com.example.ui.GameOverOverlay
import com.example.ui.HomeOverlay
import com.example.ui.InGameHudOverlay
import com.example.ui.LevelCompleteOverlay
import com.example.ui.LevelPickerDialog
import com.example.ui.MirrorSplitCanvas
import com.example.ui.MirrorSplitViewModel
import com.example.ui.PauseOverlay
import com.example.ui.SettingsDialog
import com.example.ui.SkinsShopDialog
import com.example.ui.theme.MirrorSplitTheme

class MainActivity : ComponentActivity() {
    private val viewModel: MirrorSplitViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MirrorSplitTheme {
                MirrorSplitApp(viewModel = viewModel)
            }
        }
    }

    override fun onPause() {
        super.onPause()
        viewModel.pauseGame()
    }
}

@Composable
fun MirrorSplitApp(viewModel: MirrorSplitViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    // Proper back-button handling for secondary overlays and active gameplay
    BackHandler(
        enabled = state.showLevelPicker || state.showShop || state.showDaily || state.showSettings ||
            state.screen == ScreenState.PLAYING || state.screen == ScreenState.PAUSED ||
            state.screen == ScreenState.GAME_OVER || state.screen == ScreenState.LEVEL_COMPLETE
    ) {
        when {
            state.showLevelPicker -> viewModel.setShowLevelPicker(false)
            state.showShop -> viewModel.setShowShop(false)
            state.showDaily -> viewModel.setShowDaily(false)
            state.showSettings -> viewModel.setShowSettings(false)
            state.screen == ScreenState.PLAYING -> viewModel.pauseGame()
            state.screen == ScreenState.PAUSED -> viewModel.resumeGame()
            state.screen == ScreenState.GAME_OVER || state.screen == ScreenState.LEVEL_COMPLETE -> viewModel.goHome()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown && event.key == Key.Spacebar &&
                    state.screen == ScreenState.PLAYING
                ) {
                    viewModel.triggerSwap()
                    true
                } else {
                    false
                }
            }
    ) {
        // High-DPI live game & ambient background canvas
        MirrorSplitCanvas(
            engine = viewModel.engine,
            equippedShape = state.progress.equippedShape,
            equippedTrail = state.progress.equippedTrail,
            isPlaying = state.screen == ScreenState.PLAYING,
            onTick = viewModel::onGameTick,
            onDoubleTapSwap = viewModel::triggerSwap
        )

        when (state.screen) {
            ScreenState.HOME -> {
                HomeOverlay(
                    state = state,
                    onPlayLevels = { viewModel.startLevelsMode() },
                    onPlayEndless = { viewModel.startEndlessMode() },
                    onOpenLevelPicker = { viewModel.setShowLevelPicker(true) },
                    onOpenSkins = { viewModel.setShowShop(true) },
                    onOpenDaily = { viewModel.setShowDaily(true) },
                    onOpenSettings = { viewModel.setShowSettings(true) }
                )
            }
            ScreenState.PLAYING -> {
                InGameHudOverlay(
                    hud = state.hud,
                    onPause = viewModel::pauseGame,
                    onSwap = viewModel::triggerSwap
                )
            }
            ScreenState.PAUSED -> {
                InGameHudOverlay(
                    hud = state.hud,
                    onPause = viewModel::resumeGame,
                    onSwap = {}
                )
                PauseOverlay(
                    onResume = viewModel::resumeGame,
                    onRestart = viewModel::restartCurrentRun,
                    onHome = viewModel::goHome
                )
            }
            ScreenState.LEVEL_COMPLETE -> {
                LevelCompleteOverlay(
                    hud = state.hud,
                    onNextLevel = viewModel::nextLevel,
                    onRestart = viewModel::restartCurrentRun,
                    onHome = viewModel::goHome
                )
            }
            ScreenState.GAME_OVER -> {
                GameOverOverlay(
                    hud = state.hud,
                    highScore = state.progress.highScore,
                    onWatchAdRevive = viewModel::requestRewardedRevive,
                    onPlayAgain = viewModel::restartCurrentRun,
                    onHome = viewModel::goHome
                )
            }
        }

        // Modal Sheets & Dialogs
        if (state.showLevelPicker) {
            LevelPickerDialog(
                unlockedLevel = state.progress.unlockedLevel,
                onSelectLevel = { level -> viewModel.startLevelsMode(level) },
                onDismiss = { viewModel.setShowLevelPicker(false) }
            )
        }
        if (state.showShop) {
            SkinsShopDialog(
                progress = state.progress,
                onSelectShape = viewModel::buyOrEquipShape,
                onSelectTrail = viewModel::buyOrEquipTrail,
                onDismiss = { viewModel.setShowShop(false) }
            )
        }
        if (state.showDaily) {
            DailyChallengeDialog(
                challenge = state.dailyChallenge,
                progress = state.progress,
                rewardReady = state.isDailyRewardReady,
                onClaim = viewModel::claimDailyReward,
                onDismiss = { viewModel.setShowDaily(false) }
            )
        }
        if (state.showSettings) {
            SettingsDialog(
                progress = state.progress,
                onToggleSound = viewModel::toggleSound,
                onToggleVibration = viewModel::toggleVibration,
                onResetProgress = viewModel::resetProgress,
                onDismiss = { viewModel.setShowSettings(false) }
            )
        }
        state.activeAdPrompt?.let { prompt ->
            AdPromptDialog(
                prompt = prompt,
                onComplete = viewModel::finishActiveAd
            )
        }
    }
}
