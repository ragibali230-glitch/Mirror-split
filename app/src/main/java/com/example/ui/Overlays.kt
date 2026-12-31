package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.ActiveAdPrompt
import com.example.data.DailyChallenge
import com.example.data.OrbShape
import com.example.data.PlayerProgress
import com.example.data.TrailStyle
import com.example.game.LevelGenerator
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.ElevatedSlate
import com.example.ui.theme.IceWhite
import com.example.ui.theme.MidnightSlate
import com.example.ui.theme.MirrorCyan
import com.example.ui.theme.MirrorEmerald
import com.example.ui.theme.MirrorGold
import com.example.ui.theme.MirrorMagenta
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.SoftBorder
import kotlinx.coroutines.delay

@Composable
fun AdBannerBar(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(max = 44.dp),
        color = MidnightSlate.copy(alpha = 0.92f),
        border = BorderStroke(0.5.dp, SoftBorder.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Surface(
                shape = RoundedCornerShape(4.dp),
                color = ElevatedSlate
            ) {
                Text(
                    text = "AD",
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedSlate,
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.ad_banner_label),
                style = MaterialTheme.typography.bodyMedium,
                color = MutedSlate
            )
        }
    }
}

@Composable
fun PauseOverlay(
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onHome: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.62f))
            .clickable(enabled = false) {},
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MidnightSlate,
            border = BorderStroke(1.dp, SoftBorder),
            modifier = Modifier
                .widthIn(max = 320.dp)
                .padding(24.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.paused_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = IceWhite
                )
                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = onResume,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("resume_button"),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.resume), style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = onRestart,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("pause_restart_button"),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, SoftBorder)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, tint = IceWhite)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.restart), color = IceWhite, style = MaterialTheme.typography.labelLarge)
                }
                TextButton(
                    onClick = onHome,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("pause_home_button")
                ) {
                    Text(stringResource(R.string.home), color = MutedSlate)
                }
            }
        }
    }
}

@Composable
fun LevelCompleteOverlay(
    hud: HudSnapshot,
    onNextLevel: () -> Unit,
    onRestart: () -> Unit,
    onHome: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.56f)),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MidnightSlate.copy(alpha = 0.96f),
            border = BorderStroke(1.5.dp, MirrorEmerald.copy(alpha = 0.7f)),
            modifier = Modifier
                .widthIn(max = 340.dp)
                .padding(20.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = CircleShape,
                    color = MirrorEmerald.copy(alpha = 0.16f),
                    modifier = Modifier.size(64.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Rounded.EmojiEvents,
                            contentDescription = null,
                            tint = MirrorEmerald,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "LEVEL ${hud.level} CLEAR",
                    style = MaterialTheme.typography.headlineLarge,
                    color = IceWhite
                )
                Text(
                    text = hud.tierLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MirrorEmerald
                )
                Spacer(Modifier.height(18.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatTile(label = "SCORE", value = "${hud.score}", modifier = Modifier.weight(1f))
                    StatTile(label = "COINS", value = "+${hud.runCoins}", valueColor = MirrorGold, modifier = Modifier.weight(1f))
                    StatTile(label = "CLOSE", value = "${hud.runNearMisses}", valueColor = MirrorCyan, modifier = Modifier.weight(1f))
                }
                Spacer(Modifier.height(20.dp))
                Button(
                    onClick = onNextLevel,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("next_level_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MirrorEmerald, contentColor = DeepNavy)
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.next_level), style = MaterialTheme.typography.labelLarge)
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TextButton(onClick = onRestart, modifier = Modifier.height(48.dp)) {
                        Text(stringResource(R.string.restart), color = MutedSlate)
                    }
                    TextButton(onClick = onHome, modifier = Modifier.height(48.dp)) {
                        Text(stringResource(R.string.home), color = MutedSlate)
                    }
                }
            }
        }
    }
}

@Composable
fun GameOverOverlay(
    hud: HudSnapshot,
    highScore: Int,
    onWatchAdRevive: () -> Unit,
    onPlayAgain: () -> Unit,
    onHome: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.62f)),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MidnightSlate.copy(alpha = 0.96f),
            border = BorderStroke(1.5.dp, MirrorMagenta.copy(alpha = 0.55f)),
            modifier = Modifier
                .widthIn(max = 340.dp)
                .padding(20.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = stringResource(R.string.game_over_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = IceWhite
                )
                if (hud.isNewHighScore) {
                    Spacer(Modifier.height(4.dp))
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MirrorGold.copy(alpha = 0.2f)
                    ) {
                        Text(
                            text = "NEW HIGH SCORE",
                            style = MaterialTheme.typography.labelSmall,
                            color = MirrorGold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatTile(label = "SCORE", value = "${hud.score}", modifier = Modifier.weight(1f))
                    StatTile(label = "BEST", value = "${maxOf(highScore, hud.score)}", valueColor = MirrorCyan, modifier = Modifier.weight(1f))
                    StatTile(label = "COINS", value = "+${hud.runCoins}", valueColor = MirrorGold, modifier = Modifier.weight(1f))
                }
                Spacer(Modifier.height(18.dp))
                if (hud.canRevive) {
                    Button(
                        onClick = onWatchAdRevive,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("revive_ad_button"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF3B82F6), contentColor = IceWhite)
                    ) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.revive_with_ad),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                }
                Button(
                    onClick = onPlayAgain,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("play_again_button"),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.play_again), style = MaterialTheme.typography.labelLarge)
                }
                Spacer(Modifier.height(4.dp))
                TextButton(
                    onClick = onHome,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("gameover_home_button")
                ) {
                    Text(stringResource(R.string.home), color = MutedSlate)
                }
            }
        }
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = IceWhite
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = ElevatedSlate.copy(alpha = 0.72f)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MutedSlate)
            Spacer(Modifier.height(2.dp))
            Text(value, style = MaterialTheme.typography.headlineSmall, color = valueColor)
        }
    }
}

@Composable
fun LevelPickerDialog(
    unlockedLevel: Int,
    onSelectLevel: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val maxDisplay = maxOf(LevelGenerator.PRESET_LEVEL_COUNT, unlockedLevel + 4)
    val levels = (1..maxDisplay).toList()
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MidnightSlate,
            border = BorderStroke(1.dp, SoftBorder),
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 480.dp)
                .heightIn(max = 580.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(stringResource(R.string.select_level), style = MaterialTheme.typography.headlineSmall, color = IceWhite)
                        Text("50+ escalating dual-world stages", style = MaterialTheme.typography.bodyMedium, color = MutedSlate)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.close), tint = MutedSlate)
                    }
                }
                Spacer(Modifier.height(14.dp))
                LazyVerticalGrid(
                    columns = GridCells.Fixed(5),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 8.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    items(levels) { lvl ->
                        val unlocked = lvl <= unlockedLevel
                        val tierColor = when {
                            lvl <= 5 -> MirrorEmerald
                            lvl <= 15 -> MirrorCyan
                            lvl <= 30 -> MirrorGold
                            else -> MirrorMagenta
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (unlocked) ElevatedSlate else DeepNavy.copy(alpha = 0.65f),
                            border = BorderStroke(
                                width = if (lvl == unlockedLevel) 2.dp else 1.dp,
                                color = if (lvl == unlockedLevel) tierColor else SoftBorder.copy(alpha = if (unlocked) 0.7f else 0.3f)
                            ),
                            modifier = Modifier
                                .height(54.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(enabled = unlocked) { onSelectLevel(lvl) }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (unlocked) {
                                    Text(
                                        text = "$lvl",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (lvl == unlockedLevel) tierColor else IceWhite
                                    )
                                } else {
                                    Icon(
                                        Icons.Rounded.Lock,
                                        contentDescription = "Locked",
                                        tint = MutedSlate.copy(alpha = 0.45f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SkinsShopDialog(
    progress: PlayerProgress,
    onSelectShape: (OrbShape) -> Unit,
    onSelectTrail: (TrailStyle) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MidnightSlate,
            border = BorderStroke(1.dp, SoftBorder),
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 460.dp)
                .heightIn(max = 640.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(stringResource(R.string.skins_shop), style = MaterialTheme.typography.headlineSmall, color = IceWhite)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CoinPill(coins = progress.coins)
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.close), tint = MutedSlate)
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text("ORB SHAPES", style = MaterialTheme.typography.labelSmall, color = MirrorCyan)
                Spacer(Modifier.height(8.dp))
                OrbShape.entries.forEach { shape ->
                    val owned = progress.ownedShapes.contains(shape.id)
                    val equipped = progress.equippedShape == shape
                    val affordable = progress.coins >= shape.cost
                    ShopRowCard(
                        title = shape.displayName,
                        cost = shape.cost,
                        owned = owned,
                        equipped = equipped,
                        affordable = affordable,
                        preview = {
                            Canvas(modifier = Modifier.size(40.dp)) {
                                drawMirrorOrb(
                                    center = Offset(size.width / 2f, size.height / 2f),
                                    radius = size.minDimension * 0.30f,
                                    fill = MirrorCyan,
                                    glow = MirrorCyan,
                                    shape = shape,
                                    hasShield = false,
                                    hasMagnet = false,
                                    timeSec = 0.2f
                                )
                            }
                        },
                        onClick = { onSelectShape(shape) }
                    )
                    Spacer(Modifier.height(8.dp))
                }

                Spacer(Modifier.height(10.dp))
                Text("GLOW TRAILS", style = MaterialTheme.typography.labelSmall, color = MirrorMagenta)
                Spacer(Modifier.height(8.dp))
                TrailStyle.entries.forEach { trail ->
                    val owned = progress.ownedTrails.contains(trail.id)
                    val equipped = progress.equippedTrail == trail
                    val affordable = progress.coins >= trail.cost
                    ShopRowCard(
                        title = trail.displayName,
                        cost = trail.cost,
                        owned = owned,
                        equipped = equipped,
                        affordable = affordable,
                        preview = {
                            Surface(
                                shape = CircleShape,
                                color = when (trail) {
                                    TrailStyle.SOFT_GLOW -> MirrorCyan.copy(alpha = 0.22f)
                                    TrailStyle.SPARKS -> MirrorGold.copy(alpha = 0.22f)
                                    TrailStyle.PRISM -> MirrorMagenta.copy(alpha = 0.22f)
                                    TrailStyle.RIBBON -> MirrorEmerald.copy(alpha = 0.22f)
                                },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = when (trail) {
                                            TrailStyle.SOFT_GLOW -> MirrorCyan
                                            TrailStyle.SPARKS -> MirrorGold
                                            TrailStyle.PRISM -> MirrorMagenta
                                            TrailStyle.RIBBON -> MirrorEmerald
                                        },
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        },
                        onClick = { onSelectTrail(trail) }
                    )
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }
}

@Composable
private fun ShopRowCard(
    title: String,
    cost: Int,
    owned: Boolean,
    equipped: Boolean,
    affordable: Boolean,
    preview: @Composable () -> Unit,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ElevatedSlate.copy(alpha = if (equipped) 0.95f else 0.65f),
        border = BorderStroke(if (equipped) 1.5.dp else 1.dp, if (equipped) MirrorCyan else SoftBorder.copy(alpha = 0.6f)),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(enabled = owned || affordable, onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            preview()
            Spacer(Modifier.width(12.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, color = IceWhite, modifier = Modifier.weight(1f))
            when {
                equipped -> {
                    Surface(shape = RoundedCornerShape(999.dp), color = MirrorCyan.copy(alpha = 0.2f)) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Check, contentDescription = null, tint = MirrorCyan, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("ON", style = MaterialTheme.typography.labelSmall, color = MirrorCyan)
                        }
                    }
                }
                owned -> {
                    Text("EQUIP", style = MaterialTheme.typography.labelSmall, color = IceWhite)
                }
                else -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.MonetizationOn,
                            contentDescription = null,
                            tint = if (affordable) MirrorGold else MutedSlate,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "$cost",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (affordable) MirrorGold else MutedSlate
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DailyChallengeDialog(
    challenge: DailyChallenge,
    progress: PlayerProgress,
    rewardReady: Boolean,
    onClaim: () -> Unit,
    onDismiss: () -> Unit
) {
    val pct = (progress.dailyProgress.toFloat() / challenge.target.coerceAtLeast(1)).coerceIn(0f, 1f)
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MidnightSlate,
            border = BorderStroke(1.dp, SoftBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Daily Challenge", style = MaterialTheme.typography.headlineSmall, color = IceWhite)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.close), tint = MutedSlate)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = ElevatedSlate.copy(alpha = 0.72f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(challenge.title, style = MaterialTheme.typography.titleMedium, color = MirrorGold)
                        Spacer(Modifier.height(4.dp))
                        Text(challenge.description, style = MaterialTheme.typography.bodyLarge, color = IceWhite)
                        Spacer(Modifier.height(14.dp))
                        LinearProgressIndicator(
                            progress = { pct },
                            color = if (progress.dailyClaimed) MirrorEmerald else MirrorGold,
                            trackColor = DeepNavy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(999.dp))
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "${progress.dailyProgress} / ${challenge.target}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedSlate
                            )
                            Text(
                                "+${challenge.rewardCoins} coins",
                                style = MaterialTheme.typography.labelSmall,
                                color = MirrorGold
                            )
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = onClaim,
                    enabled = rewardReady,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("claim_daily_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MirrorGold,
                        contentColor = DeepNavy
                    )
                ) {
                    Text(
                        text = if (progress.dailyClaimed) stringResource(R.string.claimed) else stringResource(R.string.claim_reward),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
fun SettingsDialog(
    progress: PlayerProgress,
    onToggleSound: (Boolean) -> Unit,
    onToggleVibration: (Boolean) -> Unit,
    onResetProgress: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MidnightSlate,
            border = BorderStroke(1.dp, SoftBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(22.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.settings_title), style = MaterialTheme.typography.headlineSmall, color = IceWhite)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.close), tint = MutedSlate)
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        if (progress.soundEnabled) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                        contentDescription = null,
                        tint = MirrorCyan
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        stringResource(R.string.sound_label),
                        style = MaterialTheme.typography.bodyLarge,
                        color = IceWhite,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = progress.soundEnabled,
                        onCheckedChange = onToggleSound,
                        modifier = Modifier.testTag("sound_toggle")
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Vibration, contentDescription = null, tint = MirrorMagenta)
                    Spacer(Modifier.width(12.dp))
                    Text(
                        stringResource(R.string.vibration_label),
                        style = MaterialTheme.typography.bodyLarge,
                        color = IceWhite,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = progress.vibrationEnabled,
                        onCheckedChange = onToggleVibration,
                        modifier = Modifier.testTag("vibration_toggle")
                    )
                }
                HorizontalDivider(
                    color = SoftBorder.copy(alpha = 0.5f),
                    modifier = Modifier.padding(vertical = 12.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.version_label), style = MaterialTheme.typography.bodyMedium, color = MutedSlate)
                    TextButton(onClick = onResetProgress, modifier = Modifier.height(48.dp)) {
                        Text(stringResource(R.string.reset_progress), color = Color(0xFFFB7185))
                    }
                }
            }
        }
    }
}

@Composable
fun AdPromptDialog(
    prompt: ActiveAdPrompt,
    onComplete: () -> Unit
) {
    var secondsLeft by remember(prompt) { mutableIntStateOf(prompt.durationSec) }
    LaunchedEffect(prompt) {
        while (secondsLeft > 0) {
            delay(1000L)
            secondsLeft--
        }
    }

    Dialog(onDismissRequest = {}, properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MidnightSlate,
            border = BorderStroke(1.dp, MirrorCyan.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    Icons.Rounded.VideoLibrary,
                    contentDescription = null,
                    tint = MirrorCyan,
                    modifier = Modifier.size(36.dp)
                )
                Spacer(Modifier.height(10.dp))
                Text(prompt.title, style = MaterialTheme.typography.headlineSmall, color = IceWhite)
                Spacer(Modifier.height(4.dp))
                Text(
                    prompt.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedSlate,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(18.dp))
                Button(
                    onClick = onComplete,
                    enabled = secondsLeft <= 0,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("ad_continue_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        text = if (secondsLeft > 0) "Continue in ${secondsLeft}s" else "Continue",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
fun CoinPill(coins: Int, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = MidnightSlate.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, MirrorGold.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Rounded.MonetizationOn,
                contentDescription = stringResource(R.string.cd_coin_icon),
                tint = MirrorGold,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = "$coins",
                style = MaterialTheme.typography.labelLarge,
                color = IceWhite
            )
        }
    }
}
