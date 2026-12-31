package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Attractions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.GameMode
import com.example.data.WorldTheme
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.ElevatedSlate
import com.example.ui.theme.IceWhite
import com.example.ui.theme.MidnightSlate
import com.example.ui.theme.MirrorCyan
import com.example.ui.theme.MirrorGold
import com.example.ui.theme.MirrorMagenta
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.SoftBorder

@Composable
fun HomeOverlay(
    state: MirrorSplitUiState,
    onPlayLevels: () -> Unit,
    onPlayEndless: () -> Unit,
    onOpenLevelPicker: () -> Unit,
    onOpenSkins: () -> Unit,
    onOpenDaily: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Minimal Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            CoinPill(coins = state.progress.coins)
            Surface(
                shape = CircleShape,
                color = MidnightSlate.copy(alpha = 0.78f),
                border = BorderStroke(1.dp, SoftBorder.copy(alpha = 0.8f))
            ) {
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("settings_button")
                ) {
                    Icon(
                        Icons.Rounded.Settings,
                        contentDescription = stringResource(R.string.cd_settings),
                        tint = IceWhite
                    )
                }
            }
        }

        Spacer(Modifier.weight(0.75f))

        // Crisp Title Lockup
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 24.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "MIRROR",
                    style = MaterialTheme.typography.displayLarge,
                    color = IceWhite
                )
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(width = 4.dp, height = 42.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            Brush.verticalGradient(listOf(MirrorCyan, Color.White, MirrorMagenta))
                        )
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "SPLIT",
                    style = MaterialTheme.typography.displayLarge,
                    color = MirrorCyan
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.tagline),
                style = MaterialTheme.typography.bodyLarge,
                color = IceWhite.copy(alpha = 0.78f)
            )
            if (state.progress.highScore > 0) {
                Spacer(Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MidnightSlate.copy(alpha = 0.78f),
                    border = BorderStroke(1.dp, MirrorCyan.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = "BEST  ${state.progress.highScore}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MirrorCyan,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }
        }

        Spacer(Modifier.weight(1.1f))

        // Action Stack
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 360.dp)
                .padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Button(
                onClick = onPlayLevels,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .testTag("play_levels_button"),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MirrorCyan,
                    contentColor = DeepNavy
                ),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 8.dp)
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "${stringResource(R.string.play_levels)}  ·  LVL ${state.progress.unlockedLevel}",
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 15.sp)
                )
            }

            OutlinedButton(
                onClick = onPlayEndless,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("play_endless_button"),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = MidnightSlate.copy(alpha = 0.80f),
                    contentColor = IceWhite
                ),
                border = BorderStroke(1.5.dp, MirrorMagenta.copy(alpha = 0.72f))
            ) {
                Icon(Icons.Rounded.AllInclusive, contentDescription = null, tint = MirrorMagenta, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.endless_rush),
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp)
                )
            }

            Spacer(Modifier.height(2.dp))

            // Compact Levels / Skins / Daily Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CompactMenuTile(
                    icon = Icons.Rounded.GridView,
                    label = "Levels",
                    accent = IceWhite,
                    onClick = onOpenLevelPicker,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("levels_grid_button")
                )
                CompactMenuTile(
                    icon = Icons.Rounded.Palette,
                    label = stringResource(R.string.skins_shop),
                    accent = MirrorCyan,
                    onClick = onOpenSkins,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("skins_button")
                )
                Box(modifier = Modifier.weight(1f)) {
                    CompactMenuTile(
                        icon = Icons.Rounded.CalendarToday,
                        label = stringResource(R.string.daily_challenge),
                        accent = MirrorGold,
                        onClick = onOpenDaily,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("daily_button")
                    )
                    if (state.isDailyRewardReady) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = (-6).dp, y = 6.dp)
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(MirrorGold)
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        AdBannerBar()
    }
}

@Composable
private fun CompactMenuTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(62.dp),
        shape = RoundedCornerShape(16.dp),
        color = MidnightSlate.copy(alpha = 0.84f),
        border = BorderStroke(1.dp, SoftBorder.copy(alpha = 0.8f))
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            Spacer(Modifier.height(3.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = IceWhite)
        }
    }
}

@Composable
fun InGameHudOverlay(
    hud: HudSnapshot,
    onPause: () -> Unit,
    onSwap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isLightLeft = hud.theme == WorldTheme.DAYLIGHT
    val badgeBg = MidnightSlate.copy(alpha = if (isLightLeft) 0.86f else 0.72f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        // Top HUD (Zero Clutter)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = badgeBg,
                    border = BorderStroke(1.dp, hud.theme.hudTint.copy(alpha = 0.55f))
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                        Text(
                            text = if (hud.mode == GameMode.LEVELS) "LVL ${hud.level}" else "${hud.distanceMeters}m",
                            style = MaterialTheme.typography.labelLarge,
                            color = hud.theme.hudTint
                        )
                        Text(
                            text = "${hud.score} pts",
                            style = MaterialTheme.typography.labelSmall,
                            color = IceWhite
                        )
                    }
                }

                // Active Power-Up Indicator Ring(s)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (hud.combo >= 2) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MirrorGold.copy(alpha = 0.9f)
                        ) {
                            Text(
                                text = "x${hud.combo}",
                                style = MaterialTheme.typography.labelLarge,
                                color = DeepNavy,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    if (hud.hasShield) {
                        PowerUpRing(
                            progress = 1f,
                            color = Color(0xFF3B82F6),
                            icon = Icons.Rounded.Shield,
                            contentDesc = stringResource(R.string.cd_shield)
                        )
                    }
                    if (hud.slowMoRatio > 0f) {
                        PowerUpRing(
                            progress = hud.slowMoRatio,
                            color = MirrorCyan,
                            icon = Icons.Rounded.Speed,
                            contentDesc = stringResource(R.string.cd_slowmo)
                        )
                    }
                    if (hud.magnetRatio > 0f) {
                        PowerUpRing(
                            progress = hud.magnetRatio,
                            color = MirrorGold,
                            icon = Icons.Rounded.Attractions,
                            contentDesc = stringResource(R.string.cd_magnet)
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CoinPill(coins = hud.runCoins)
                    Surface(
                        shape = CircleShape,
                        color = badgeBg,
                        border = BorderStroke(1.dp, SoftBorder.copy(alpha = 0.7f))
                    ) {
                        IconButton(
                            onClick = onPause,
                            modifier = Modifier.testTag("pause_button")
                        ) {
                            Icon(
                                Icons.Rounded.Pause,
                                contentDescription = stringResource(R.string.cd_pause),
                                tint = IceWhite
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // Thin Progress Bar
            LinearProgressIndicator(
                progress = { hud.progressRatio },
                color = hud.theme.hudTint,
                trackColor = MidnightSlate.copy(alpha = 0.55f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(999.dp))
            )

            // Gentle first-run tutorial hint
            if (hud.showTutorialHint) {
                Spacer(Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MidnightSlate.copy(alpha = 0.85f),
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text(
                        text = "Drag smoothly to steer both orbs",
                        style = MaterialTheme.typography.bodyMedium,
                        color = IceWhite,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // Bottom SWAP / FLIP button + non-intrusive thin banner
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val swapDesc = stringResource(R.string.cd_swap_polarity)
            Button(
                onClick = onSwap,
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (hud.isPolaritySwapped) MirrorMagenta else MidnightSlate.copy(alpha = 0.92f),
                    contentColor = IceWhite
                ),
                border = BorderStroke(
                    width = 1.5.dp,
                    color = if (hud.isPolaritySwapped) Color.White else hud.theme.dividerColor
                ),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 8.dp),
                modifier = Modifier
                    .padding(bottom = 14.dp)
                    .height(52.dp)
                    .widthIn(min = 168.dp)
                    .semantics { contentDescription = swapDesc }
                    .testTag("swap_flip_button")
            ) {
                Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.swap_flip),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                )
            }

            AdBannerBar()
        }
    }
}

@Composable
private fun PowerUpRing(
    progress: Float,
    color: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDesc: String
) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(MidnightSlate.copy(alpha = 0.84f)),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator(
            progress = { progress },
            color = color,
            trackColor = ElevatedSlate,
            strokeWidth = 3.dp,
            modifier = Modifier.size(34.dp)
        )
        Icon(icon, contentDescription = contentDesc, tint = color, modifier = Modifier.size(16.dp))
    }
}
