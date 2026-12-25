package com.anamar.core.ui

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.offset
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.DoubleArrow
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.anamar.core.R
import com.anamar.core.data.GameItem
import com.anamar.core.data.GameModeOption
import com.anamar.core.data.LightTexturePreset
import com.anamar.core.data.PrefsRepository
import com.anamar.core.data.SystemStats
import com.anamar.core.engine.ShizukuEngine
import com.anamar.core.service.GameOverlayService
import com.anamar.core.ui.theme.AmberWarn
import com.anamar.core.ui.theme.BgObsidian
import com.anamar.core.ui.theme.BorderSubtle
import com.anamar.core.ui.theme.CyanNeon
import com.anamar.core.ui.theme.SurfaceCard
import com.anamar.core.ui.theme.SurfaceElevated
import com.anamar.core.ui.theme.TextPrimary
import com.anamar.core.ui.theme.TextSecondary
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GamesScreen(
    games: List<GameItem>,
    stats: SystemStats,
    spaceActive: Boolean,
    onToggleSpace: () -> Unit,
    onRefreshGames: () -> Unit,
    onOpenTweaks: () -> Unit,
    prefs: PrefsRepository
) {
    val s = appStrings()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedGame by remember { mutableStateOf<GameItem?>(null) }
    var preLaunchGame by remember { mutableStateOf<GameItem?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    if (selectedGame != null) {
        GameDetailScreen(
            game = selectedGame!!,
            prefs = prefs,
            onBack = {
                selectedGame = null
                onRefreshGames()
            },
            onRemoved = {
                prefs.removeGamePackage(selectedGame!!.packageName)
                selectedGame = null
                onRefreshGames()
            },
            onLaunch = { pkg ->
                launchGame(context, prefs, pkg)
            }
        )
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgObsidian)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp)
    ) {
        Spacer(modifier = Modifier.height(16.dp))
        // Top Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(id = R.drawable.logo_anamar_clean),
                contentDescription = "Anamar Core",
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(8.dp))
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = s.gamesTitle,
                color = TextPrimary,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            // Space Pill
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (spaceActive) CyanNeon.copy(alpha = 0.16f) else SurfaceCard)
                    .border(1.dp, if (spaceActive) CyanNeon else BorderSubtle, CircleShape)
                    .clickable(onClick = onToggleSpace)
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.SportsEsports,
                    contentDescription = null,
                    tint = if (spaceActive) CyanNeon else TextSecondary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Space",
                    color = TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            // Battery / Temp Pill
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(SurfaceCard)
                    .border(1.dp, BorderSubtle, CircleShape)
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Bolt,
                    contentDescription = null,
                    tint = CyanNeon,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "${stats.batteryPercent}/100",
                    color = TextPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            // Add button
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(SurfaceCard)
                    .border(1.dp, BorderSubtle, CircleShape)
                    .clickable { showAddDialog = true },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Add game",
                    tint = CyanNeon,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // v1.0.1 Turbo Optimizer Card
        val ramPct = if (stats.ramTotalMb > 0) ((stats.ramUsedMb * 100) / stats.ramTotalMb).coerceIn(0, 100) else 0
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(SurfaceCard)
                .border(1.dp, CyanNeon.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Bolt, contentDescription = null, tint = CyanNeon, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Turbo Optimizer", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
                Text(
                    "${"%.0f".format(stats.batteryTempC)}°C • ${stats.batteryPercent}%",
                    color = if (stats.batteryTempC >= 42f) AmberWarn else CyanNeon,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("RAM ${stats.ramUsedMb} / ${stats.ramTotalMb} MB", color = TextSecondary, fontSize = 11.sp)
                Text("$ramPct%", color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(SurfaceElevated)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction = (ramPct / 100f).coerceIn(0.05f, 1f))
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(if (ramPct > 80) AmberWarn else CyanNeon)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Boost", "Cache", "fstrim", "HW HUD").forEach { chipLabel ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .background(SurfaceElevated)
                            .border(1.dp, BorderSubtle, CircleShape)
                            .clickable {
                                scope.launch {
                                    when (chipLabel) {
                                        "Boost" -> {
                                            val r = ShizukuEngine.gameBoost(games.firstOrNull()?.packageName)
                                            Toast.makeText(context, r.userMessage, Toast.LENGTH_SHORT).show()
                                        }
                                        "Cache" -> {
                                            val r = ShizukuEngine.cleanCache()
                                            Toast.makeText(context, r.userMessage, Toast.LENGTH_SHORT).show()
                                        }
                                        "fstrim" -> {
                                            val r = ShizukuEngine.runFstrim()
                                            Toast.makeText(context, r.userMessage, Toast.LENGTH_SHORT).show()
                                        }
                                        "HW HUD" -> {
                                            val st = prefs.getTweaksState()
                                            prefs.saveTweaksState(st.copy(fpsMonitorEnabled = !st.fpsMonitorEnabled))
                                            GameOverlayService.sync(context)
                                            Toast.makeText(
                                                context,
                                                if (!st.fpsMonitorEnabled) "HW Monitor ON" else "HW Monitor OFF",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    }
                                }
                            }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(chipLabel, color = CyanNeon, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        val featured = games.firstOrNull()
        if (featured != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(SurfaceCard)
                    .border(1.dp, BorderSubtle, RoundedCornerShape(22.dp))
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(SurfaceElevated)
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        Text(s.continuePlaying, color = TextSecondary, fontSize = 12.sp)
                    }
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(SurfaceElevated)
                            .clickable { selectedGame = featured },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = "Configure",
                            tint = TextPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    AppPackageIcon(packageName = featured.packageName, size = 56.dp, cornerRadius = 14.dp)
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text(
                            text = featured.name,
                            color = TextPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        val modeLabel = buildString {
                            append(featured.profile.gameMode.label)
                            if (featured.profile.downscalePercent < 100) {
                                append(" • ${featured.profile.downscalePercent}%")
                            }
                            if (featured.profile.fpsLimit > 0) {
                                append(" • ${featured.profile.fpsLimit} FPS")
                            }
                        }
                        Text(
                            text = modeLabel,
                            color = CyanNeon,
                            fontSize = 13.sp
                        )
                        if (featured.playTimeMinutes > 0) {
                            Text(
                                text = "${featured.playTimeMinutes / 60}h ${featured.playTimeMinutes % 60}m played",
                                color = TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = { preLaunchGame = featured },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = Color(0xFF0A0D12)
                    )
                ) {
                    Text(s.play, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(SurfaceCard)
                    .border(1.dp, BorderSubtle, RoundedCornerShape(22.dp))
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Default.SportsEsports,
                    contentDescription = null,
                    tint = CyanNeon,
                    modifier = Modifier.size(40.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text("No games added yet", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Tap + above to add any installed game to Anamar Core.",
                    color = TextSecondary,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = s.yourGames,
                color = TextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = s.tapGameToTweak,
                color = TextSecondary,
                fontSize = 12.sp
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(end = 16.dp)
        ) {
            items(games, key = { it.packageName }) { game ->
                Column(
                    modifier = Modifier
                        .width(76.dp)
                        .clickable { selectedGame = game },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    AppPackageIcon(packageName = game.packageName, size = 64.dp, cornerRadius = 16.dp)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = game.name,
                        color = TextPrimary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Spacer(modifier = Modifier.height(20.dp))

        // Quick Chipset & Tweaks Banner
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(SurfaceCard)
                .border(1.dp, BorderSubtle, RoundedCornerShape(16.dp))
                .clickable(onClick = onOpenTweaks)
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(s.unlockSystemTweaks, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    "Shizuku • ${stats.chipsetName} • ${stats.maxRefreshRateHz} Hz",
                    color = TextSecondary,
                    fontSize = 11.sp
                )
            }
            Text("Open →", color = CyanNeon, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
    }

    if (preLaunchGame != null) {
        val g = preLaunchGame!!
        var gProfile by remember(g.packageName) { mutableStateOf(prefs.getGameProfile(g.packageName)) }
        var tweaksSt by remember { mutableStateOf(prefs.getTweaksState()) }
        var slideOffsetPx by remember { mutableStateOf(0f) }
        var trackWidthPx by remember { mutableIntStateOf(1) }

        ModalBottomSheet(
            onDismissRequest = { preLaunchGame = null },
            containerColor = SurfaceCard
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            preLaunchGame = null
                            selectedGame = g
                        },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppPackageIcon(packageName = g.packageName, size = 54.dp, cornerRadius = 14.dp)
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(g.name, color = TextPrimary, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                        Text(
                            if (gProfile.gameMode == GameModeOption.STANDARD && gProfile.downscalePercent == 100 && gProfile.fpsLimit == 0)
                                "Default settings"
                            else
                                "${gProfile.gameMode.label} • ${if (gProfile.downscalePercent < 100) "${gProfile.downscalePercent}% • " else ""}${if (gProfile.fpsLimit > 0) "${gProfile.fpsLimit} FPS" else "Max FPS"}",
                            color = TextSecondary,
                            fontSize = 13.sp
                        )
                    }
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = TextSecondary)
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Battery | Standard | Performance segmented selector
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(SurfaceElevated)
                        .padding(4.dp)
                ) {
                    listOf(GameModeOption.BATTERY, GameModeOption.STANDARD, GameModeOption.PERFORMANCE).forEach { opt ->
                        val active = gProfile.gameMode == opt
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (active) Color(0xFF2B4C59) else Color.Transparent)
                                .clickable {
                                    gProfile = gProfile.copy(gameMode = opt)
                                    prefs.saveGameProfile(gProfile)
                                    scope.launch { ShizukuEngine.applyGameMode(g.packageName, opt) }
                                    onRefreshGames()
                                }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                opt.label,
                                color = if (active) Color.White else TextSecondary,
                                fontSize = 13.sp,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Panel | FPS | Tune quick tiles
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PreLaunchTile(
                        icon = Icons.Default.SportsEsports,
                        label = "Panel",
                        active = tweaksSt.inGamePanelEnabled,
                        modifier = Modifier.weight(1f)
                    ) {
                        tweaksSt = tweaksSt.copy(inGamePanelEnabled = !tweaksSt.inGamePanelEnabled)
                        prefs.saveTweaksState(tweaksSt)
                        GameOverlayService.sync(context)
                    }
                    PreLaunchTile(
                        icon = Icons.Default.MonitorHeart,
                        label = "FPS",
                        active = tweaksSt.fpsMonitorEnabled,
                        modifier = Modifier.weight(1f)
                    ) {
                        tweaksSt = tweaksSt.copy(fpsMonitorEnabled = !tweaksSt.fpsMonitorEnabled)
                        prefs.saveTweaksState(tweaksSt)
                        GameOverlayService.sync(context)
                    }
                    PreLaunchTile(
                        icon = Icons.Default.Tune,
                        label = "Tune",
                        active = false,
                        modifier = Modifier.weight(1f)
                    ) {
                        preLaunchGame = null
                        selectedGame = g
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Interactive Slide to Play bar
                val thumbSizePx = with(androidx.compose.ui.platform.LocalDensity.current) { 52.dp.toPx() }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color(0xFF0E131B))
                        .border(1.dp, BorderSubtle, RoundedCornerShape(18.dp))
                        .onSizeChanged { trackWidthPx = it.width }
                        .padding(4.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text(
                        text = s.slideToPlay,
                        color = TextSecondary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.align(Alignment.Center)
                    )
                    val maxDrag = (trackWidthPx - thumbSizePx - 8f).coerceAtLeast(1f)
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(slideOffsetPx.roundToInt(), 0) }
                            .size(52.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White)
                            .pointerInput(g.packageName, maxDrag) {
                                detectHorizontalDragGestures(
                                    onDragEnd = {
                                        if (slideOffsetPx >= maxDrag * 0.7f) {
                                            preLaunchGame = null
                                            launchGame(context, prefs, g.packageName)
                                        }
                                        slideOffsetPx = 0f
                                    },
                                    onDragCancel = { slideOffsetPx = 0f }
                                ) { _, dragAmount ->
                                    slideOffsetPx = (slideOffsetPx + dragAmount).coerceIn(0f, maxDrag)
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.DoubleArrow,
                            contentDescription = "Slide to play",
                            tint = Color(0xFF0A0D12),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))

        Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }

    if (showAddDialog) {
        AddGameDialog(
            prefs = prefs,
            alreadyAdded = games.map { it.packageName }.toSet(),
            onDismiss = { showAddDialog = false },
            onAdd = { pkg ->
                prefs.addGamePackage(pkg)
                showAddDialog = false
                onRefreshGames()
            }
        )
    }
}

@Composable
private fun PreLaunchTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (active) Color(0xFF1A3A47) else SurfaceElevated)
            .border(
                width = 1.dp,
                color = if (active) CyanNeon.copy(alpha = 0.6f) else BorderSubtle,
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) CyanNeon else TextPrimary,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(label, color = if (active) CyanNeon else TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
    }
}

private fun launchGame(context: android.content.Context, prefs: PrefsRepository, pkg: String) {
    prefs.recordGameLaunch(pkg)
    val profile = prefs.getGameProfile(pkg)
    if (ShizukuEngine.status.value == com.anamar.core.engine.ShizukuStatus.READY) {
        Thread {
            try {
                kotlinx.coroutines.runBlocking {
                    ShizukuEngine.applyGameMode(pkg, profile.gameMode)
                    if (profile.downscalePercent < 100) {
                        ShizukuEngine.applyDownscale(pkg, profile.downscalePercent)
                    }
                    if (profile.fpsLimit > 0) {
                        ShizukuEngine.applyFpsLimit(pkg, profile.fpsLimit)
                    }
                    ShizukuEngine.gameBoost(pkg)
                }
            } catch (_: Exception) {}
        }.start()
    }
    GameOverlayService.sync(context)
    val intent = context.packageManager.getLaunchIntentForPackage(pkg)
    if (intent != null) {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    } else {
        Toast.makeText(context, "Unable to launch $pkg", Toast.LENGTH_SHORT).show()
    }
}

@Composable
private fun AddGameDialog(
    prefs: PrefsRepository,
    alreadyAdded: Set<String>,
    onDismiss: () -> Unit,
    onAdd: (String) -> Unit
) {
    val allApps = remember { prefs.getAllLaunchableApps().filter { !alreadyAdded.contains(it.first) } }
    var query by remember { mutableStateOf("") }
    val filtered = remember(query, allApps) {
        if (query.isBlank()) allApps
        else allApps.filter {
            it.second.contains(query, ignoreCase = true) || it.first.contains(query, ignoreCase = true)
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(480.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(SurfaceCard)
                .border(1.dp, BorderSubtle, RoundedCornerShape(22.dp))
                .padding(16.dp)
        ) {
            Text("Add Game to Space", color = TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search apps...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(10.dp))
            LazyColumn(modifier = Modifier.weight(1f)) {
                items(filtered, key = { it.first }) { (pkg, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onAdd(pkg) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AppPackageIcon(packageName = pkg, size = 38.dp, cornerRadius = 10.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(label, color = TextPrimary, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(pkg, color = TextSecondary, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
            TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) {
                Text("Close", color = CyanNeon)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GameDetailScreen(
    game: GameItem,
    prefs: PrefsRepository,
    onBack: () -> Unit,
    onRemoved: () -> Unit,
    onLaunch: (String) -> Unit
) {
    val s = appStrings()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var profile by remember { mutableStateOf(game.profile) }
    var subScreen by remember { mutableStateOf<String?>(null) }
    var showModeSheet by remember { mutableStateOf(false) }

    when (subScreen) {
        "downscale" -> {
            DownscalePickerScreen(
                currentPercent = profile.downscalePercent,
                onBack = { subScreen = null },
                onApply = { pct ->
                    profile = profile.copy(downscalePercent = pct)
                    prefs.saveGameProfile(profile)
                    scope.launch {
                        ShizukuEngine.applyDownscale(game.packageName, pct)
                        Toast.makeText(context, "Downscale set to ${if (pct == 100) "Off" else "$pct%"}", Toast.LENGTH_SHORT).show()
                    }
                    subScreen = null
                }
            )
            return
        }
        "fps" -> {
            FpsLimitPickerScreen(
                currentFps = profile.fpsLimit,
                onBack = { subScreen = null },
                onApply = { fps ->
                    profile = profile.copy(fpsLimit = fps)
                    prefs.saveGameProfile(profile)
                    scope.launch {
                        ShizukuEngine.applyFpsLimit(game.packageName, fps)
                        Toast.makeText(context, "FPS limit set to ${if (fps == 0) "Off" else "$fps FPS"}", Toast.LENGTH_SHORT).show()
                    }
                    subScreen = null
                }
            )
            return
        }
        "texture" -> {
            LightTexturePickerScreen(
                currentProfile = profile,
                onBack = { subScreen = null },
                onApply = { updated ->
                    profile = updated
                    prefs.saveGameProfile(updated)
                    scope.launch {
                        ShizukuEngine.applyLightTexture(
                            pkg = game.packageName,
                            preset = updated.lightTexture,
                            customScalePercent = updated.customTextureScale,
                            useAngleDriver = updated.useAngleDriver,
                            mipmapLevel = updated.textureMipmapLevel,
                            lodBias = updated.textureLodBias,
                            filterMode = updated.textureFilterMode,
                            disablePostProcess = updated.disablePostProcess,
                            forceLowShadow = updated.forceLowShadow
                        )
                        val extra = if (updated.useAngleDriver && updated.lightTexture != LightTexturePreset.OFF) " • ANGLE" else ""
                        Toast.makeText(context, "Light Texture: ${updated.lightTexture.label}$extra", Toast.LENGTH_SHORT).show()
                    }
                    subScreen = null
                }
            )
            return
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgObsidian)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
            }
            Text(game.name, color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(SurfaceCard)
                .border(1.dp, BorderSubtle, RoundedCornerShape(18.dp))
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppPackageIcon(packageName = game.packageName, size = 50.dp, cornerRadius = 12.dp)
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(game.name, color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Text(game.packageName, color = TextSecondary, fontSize = 12.sp)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        TweakCardContainer {
            TweakNavRow(
                icon = Icons.Default.BlurOn,
                title = "Light Texture",
                subtitle = profile.lightTexture.label,
                requiresShizuku = true,
                onClick = { subScreen = "texture" }
            )
            TweakNavRow(
                icon = Icons.Default.Bolt,
                title = "Game mode",
                subtitle = profile.gameMode.label,
                accentIcon = true,
                requiresShizuku = true,
                onClick = { showModeSheet = true }
            )
            TweakNavRow(
                icon = Icons.Default.AspectRatio,
                title = "Downscale",
                subtitle = if (profile.downscalePercent >= 100) "Off" else "${profile.downscalePercent}%",
                requiresShizuku = true,
                onClick = { subScreen = "downscale" }
            )
            TweakNavRow(
                icon = Icons.Default.Speed,
                title = "FPS limit",
                subtitle = if (profile.fpsLimit == 0) "Off" else "${profile.fpsLimit} FPS",
                requiresShizuku = true,
                onClick = { subScreen = "fps" }
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(SurfaceElevated),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Code, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(20.dp))
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Compile", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                        ShizukuBadge()
                    }
                    Text(
                        if (profile.isCompiled) "Compiled (speed-profile)" else "Not compiled",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                }
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            ShizukuEngine.compilePackage(game.packageName)
                            profile = profile.copy(isCompiled = true)
                            prefs.saveGameProfile(profile)
                            Toast.makeText(context, "Compiled ${game.name}", Toast.LENGTH_SHORT).show()
                        }
                    },
                    shape = CircleShape
                ) {
                    Text("Compile", color = TextPrimary, fontSize = 12.sp)
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Spacer(modifier = Modifier.height(20.dp))

        Button(
            onClick = { onLaunch(game.packageName) },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFF0A0D12))
        ) {
            Text("Play", fontSize = 15.sp, fontWeight = FontWeight.Bold)
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = {
                    profile = com.anamar.core.data.GameProfile(game.packageName)
                    prefs.saveGameProfile(profile)
                    scope.launch {
                        ShizukuEngine.resetGameProfile(game.packageName)
                        Toast.makeText(context, "${game.name} profile reset", Toast.LENGTH_SHORT).show()
                    }
                },
                shape = CircleShape,
                modifier = Modifier.weight(1f).height(44.dp)
            ) {
                Text("Reset profile", color = CyanNeon, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
            OutlinedButton(
                onClick = {
                    profile = profile.copy(
                        lightTexture = LightTexturePreset.OFF,
                        useAngleDriver = false,
                        textureMipmapLevel = 0,
                        textureLodBias = 0f,
                        textureFilterMode = "DEFAULT",
                        disablePostProcess = false,
                        forceLowShadow = false
                    )
                    prefs.saveGameProfile(profile)
                    scope.launch {
                        ShizukuEngine.resetGraphics()
                        Toast.makeText(context, "Graphics & ANGLE reset", Toast.LENGTH_SHORT).show()
                    }
                },
                shape = CircleShape,
                modifier = Modifier.weight(1f).height(44.dp)
            ) {
                Text("Reset graphics", color = AmberWarn, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        TextButton(
            onClick = onRemoved,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        ) {
            Text("Remove from Anamar", color = TextSecondary, fontSize = 13.sp)
        }
    }

    if (showModeSheet) {
        ModalBottomSheet(
            onDismissRequest = { showModeSheet = false },
            containerColor = SurfaceCard
        ) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)) {
                Text("Game mode", color = TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(12.dp))
                GameModeOption.entries.forEach { option ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                profile = profile.copy(gameMode = option)
                                prefs.saveGameProfile(profile)
                                scope.launch {
                                    ShizukuEngine.applyGameMode(game.packageName, option)
                                }
                                showModeSheet = false
                            }
                            .padding(vertical = 12.dp, horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = null,
                            tint = if (profile.gameMode == option) CyanNeon else TextSecondary
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(option.label, color = TextPrimary, fontSize = 15.sp, modifier = Modifier.weight(1f))
                        if (profile.gameMode == option) {
                            Text("✓", color = CyanNeon, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun DownscalePickerScreen(
    currentPercent: Int,
    onBack: () -> Unit,
    onApply: (Int) -> Unit
) {
    var selected by remember { mutableIntStateOf(currentPercent) }
    val options = listOf(
        100 to ("Off" to "Full resolution"),
        90 to ("90%" to "Barely softer"),
        80 to ("80%" to "Slightly softer, lighter"),
        70 to ("70%" to "Softer, noticeably lighter"),
        60 to ("60%" to "Blurry, much lighter"),
        50 to ("50%" to "Very blurry, lightest"),
        40 to ("40%" to "Heavily pixelated"),
        30 to ("30%" to "Small text is hard to read")
    )
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgObsidian)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
            }
            Text("Downscale", color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(SurfaceCard)
                .border(1.dp, BorderSubtle, RoundedCornerShape(16.dp))
                .padding(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(Icons.Default.Warning, contentDescription = null, tint = AmberWarn, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                "A blurrier picture does not guarantee a smoother game. If swipes feel sticky, set Downscale back to Off.",
                color = TextSecondary,
                fontSize = 12.sp
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
        TweakCardContainer {
            options.forEach { (pct, labels) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selected = pct }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(labels.first, color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                        Text(labels.second, color = TextSecondary, fontSize = 12.sp)
                    }
                    RadioButton(
                        selected = selected == pct,
                        onClick = { selected = pct },
                        colors = RadioButtonDefaults.colors(selectedColor = CyanNeon)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        Button(
            onClick = { onApply(selected) },
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(containerColor = CyanNeon, contentColor = Color(0xFF041016))
        ) {
            Text("Apply", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun FpsLimitPickerScreen(
    currentFps: Int,
    onBack: () -> Unit,
    onApply: (Int) -> Unit
) {
    var selected by remember { mutableIntStateOf(currentFps) }
    val options = listOf(
        0 to ("Off" to "As fast as the game runs"),
        120 to ("120 FPS" to "Smooth, high battery use"),
        90 to ("90 FPS" to "Smooth"),
        60 to ("60 FPS" to "Standard"),
        45 to ("45 FPS" to "Cooler, saves battery"),
        30 to ("30 FPS" to "Coolest, most battery saved")
    )
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgObsidian)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
            }
            Text("FPS limit", color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.height(10.dp))
        TweakCardContainer {
            options.forEach { (fps, labels) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selected = fps }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(labels.first, color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                        Text(labels.second, color = TextSecondary, fontSize = 12.sp)
                    }
                    RadioButton(
                        selected = selected == fps,
                        onClick = { selected = fps },
                        colors = RadioButtonDefaults.colors(selectedColor = CyanNeon)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        Button(
            onClick = { onApply(selected) },
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(containerColor = CyanNeon, contentColor = Color(0xFF041016))
        ) {
            Text("Apply", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun LightTexturePickerScreen(
    currentProfile: com.anamar.core.data.GameProfile,
    onBack: () -> Unit,
    onApply: (com.anamar.core.data.GameProfile) -> Unit
) {
    var selected by remember { mutableStateOf(currentProfile.lightTexture) }
    var customScale by remember { mutableIntStateOf(currentProfile.customTextureScale) }
    var useAngle by remember { mutableStateOf(currentProfile.useAngleDriver) }
    var mipmapLevel by remember { mutableIntStateOf(currentProfile.textureMipmapLevel) }
    var lodBias by remember { mutableStateOf(currentProfile.textureLodBias) }
    var filterMode by remember { mutableStateOf(currentProfile.textureFilterMode) }
    var disablePost by remember { mutableStateOf(currentProfile.disablePostProcess) }
    var lowShadow by remember { mutableStateOf(currentProfile.forceLowShadow) }
    var anglePkg by remember { mutableStateOf<String?>(null) }

    androidx.compose.runtime.LaunchedEffect(Unit) {
        anglePkg = ShizukuEngine.checkAnglePackage()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgObsidian)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
            }
            Text("Light Texture", color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.height(10.dp))

        // Side-by-side procedural Before / After preview cards
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TextureScenePreviewCard(
                label = "Original",
                preset = LightTexturePreset.OFF,
                customScale = 100,
                mipmapLevel = 0,
                modifier = Modifier.weight(1f)
            )
            TextureScenePreviewCard(
                label = selected.label,
                preset = selected,
                customScale = customScale,
                mipmapLevel = mipmapLevel,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))
        TweakCardContainer {
            LightTexturePreset.entries.forEach { preset ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selected = preset }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(preset.label, color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                        Text(preset.description, color = TextSecondary, fontSize = 12.sp)
                    }
                    RadioButton(
                        selected = selected == preset,
                        onClick = { selected = preset },
                        colors = RadioButtonDefaults.colors(selectedColor = CyanNeon)
                    )
                }
            }
        }

        if (selected == LightTexturePreset.CUSTOM) {
            Spacer(modifier = Modifier.height(12.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(SurfaceCard)
                    .border(1.dp, BorderSubtle, RoundedCornerShape(18.dp))
                    .padding(14.dp)
            ) {
                Text("Per-Part Custom Controls", color = CyanNeon, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                Text("Texture Scale: $customScale%", color = TextPrimary, fontSize = 13.sp)
                androidx.compose.material3.Slider(
                    value = customScale.toFloat(),
                    onValueChange = { customScale = it.toInt() },
                    valueRange = 30f..100f,
                    colors = androidx.compose.material3.SliderDefaults.colors(thumbColor = CyanNeon, activeTrackColor = CyanNeon)
                )
                Text("Mipmap Reduction Level: $mipmapLevel / 4", color = TextPrimary, fontSize = 13.sp)
                androidx.compose.material3.Slider(
                    value = mipmapLevel.toFloat(),
                    onValueChange = { mipmapLevel = it.toInt() },
                    valueRange = 0f..4f,
                    steps = 3,
                    colors = androidx.compose.material3.SliderDefaults.colors(thumbColor = CyanNeon, activeTrackColor = CyanNeon)
                )
                Text("LOD Bias: ${"%.1f".format(lodBias)}", color = TextPrimary, fontSize = 13.sp)
                androidx.compose.material3.Slider(
                    value = lodBias,
                    onValueChange = { lodBias = it },
                    valueRange = 0f..4f,
                    colors = androidx.compose.material3.SliderDefaults.colors(thumbColor = CyanNeon, activeTrackColor = CyanNeon)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text("Texture Filter Mode", color = TextSecondary, fontSize = 12.sp)
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("DEFAULT", "NEAREST", "BILINEAR", "TRILINEAR").forEach { mode ->
                        val active = filterMode == mode
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (active) CyanNeon else SurfaceElevated)
                                .clickable { filterMode = mode }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                mode.lowercase().replaceFirstChar { it.uppercase() },
                                color = if (active) Color(0xFF041016) else TextPrimary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                TweakSwitchRow(
                    icon = Icons.Default.BlurOn,
                    title = "Disable Post-Process / AA",
                    subtitle = "Reduces blur and anti-aliasing overhead",
                    checked = disablePost,
                    onCheckedChange = { disablePost = it }
                )
                TweakSwitchRow(
                    icon = Icons.Default.Speed,
                    title = "Low Shadow / Effect Budget",
                    subtitle = "Disables deferred draw overhead",
                    checked = lowShadow,
                    onCheckedChange = { lowShadow = it }
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        TweakCardContainer {
            TweakSwitchRow(
                icon = Icons.Default.BlurOn,
                title = "ANGLE GL Driver (Shizuku)",
                subtitle = if (anglePkg != null) "Detected: $anglePkg" else "ANGLE driver package not detected (will still save)",
                checked = useAngle,
                onCheckedChange = { useAngle = it }
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
        Button(
            onClick = {
                onApply(
                    currentProfile.copy(
                        lightTexture = selected,
                        customTextureScale = customScale,
                        useAngleDriver = useAngle,
                        textureMipmapLevel = mipmapLevel,
                        textureLodBias = lodBias,
                        textureFilterMode = filterMode,
                        disablePostProcess = disablePost,
                        forceLowShadow = lowShadow
                    )
                )
            },
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(containerColor = CyanNeon, contentColor = Color(0xFF041016))
        ) {
            Text("Apply", fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedButton(
            onClick = {
                selected = LightTexturePreset.OFF
                customScale = 100
                useAngle = false
                mipmapLevel = 0
                lodBias = 0f
                filterMode = "DEFAULT"
                disablePost = false
                lowShadow = false
                onApply(
                    currentProfile.copy(
                        lightTexture = LightTexturePreset.OFF,
                        customTextureScale = 100,
                        useAngleDriver = false,
                        textureMipmapLevel = 0,
                        textureLodBias = 0f,
                        textureFilterMode = "DEFAULT",
                        disablePostProcess = false,
                        forceLowShadow = false
                    )
                )
            },
            modifier = Modifier.fillMaxWidth().height(44.dp),
            shape = CircleShape
        ) {
            Text("Reset Graphics", color = AmberWarn, fontWeight = FontWeight.SemiBold)
        }
        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun TextureScenePreviewCard(
    label: String,
    preset: LightTexturePreset,
    customScale: Int,
    mipmapLevel: Int = 0,
    modifier: Modifier = Modifier
) {
    val blockSizeDp = when (preset) {
        LightTexturePreset.OFF -> 2f
        LightTexturePreset.SOFT -> 5f
        LightTexturePreset.PIXEL -> 10f
        LightTexturePreset.FLAT -> 14f
        LightTexturePreset.FLAT_PLAIN -> 20f
        LightTexturePreset.RETRO -> 24f
        LightTexturePreset.CUSTOM -> (26f - (customScale / 100f) * 22f + mipmapLevel * 3f).coerceIn(3f, 28f)
    }
    val showBrickLines = preset == LightTexturePreset.OFF || preset == LightTexturePreset.SOFT ||
        (preset == LightTexturePreset.CUSTOM && customScale >= 75)
    val simplifyColors = preset == LightTexturePreset.FLAT || preset == LightTexturePreset.FLAT_PLAIN || preset == LightTexturePreset.RETRO

    Box(
        modifier = modifier
            .height(104.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF132238))
            .border(1.dp, BorderSubtle, RoundedCornerShape(16.dp))
    ) {
        androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            // Sky gradient
            drawRect(
                color = if (simplifyColors) Color(0xFF1B3554) else Color(0xFF172C47),
                size = androidx.compose.ui.geometry.Size(w, h * 0.62f)
            )
            // Mountain silhouettes
            val m1 = androidx.compose.ui.graphics.Path().apply {
                moveTo(0f, h * 0.62f)
                lineTo(w * 0.25f, h * 0.28f)
                lineTo(w * 0.52f, h * 0.62f)
                close()
            }
            val m2 = androidx.compose.ui.graphics.Path().apply {
                moveTo(w * 0.35f, h * 0.62f)
                lineTo(w * 0.68f, h * 0.22f)
                lineTo(w, h * 0.62f)
                close()
            }
            drawPath(m1, color = Color(0xFF28435F))
            drawPath(m2, color = Color(0xFF335273))

            // Trees strip
            val treeStep = (blockSizeDp * 1.8f).coerceAtLeast(14f)
            var tx = 0f
            while (tx < w) {
                val treeColor = if (simplifyColors) Color(0xFF1F6A4A) else Color(0xFF1A5A3E)
                val tree = androidx.compose.ui.graphics.Path().apply {
                    moveTo(tx, h * 0.64f)
                    lineTo(tx + treeStep * 0.5f, h * 0.42f)
                    lineTo(tx + treeStep, h * 0.64f)
                    close()
                }
                drawPath(tree, color = treeColor)
                tx += treeStep * 0.85f
            }

            // Grass line
            drawRect(
                color = if (preset == LightTexturePreset.RETRO) Color(0xFF2EA043) else Color(0xFF3B8D52),
                topLeft = androidx.compose.ui.geometry.Offset(0f, h * 0.62f),
                size = androidx.compose.ui.geometry.Size(w, h * 0.10f)
            )

            // Stone/brick wall foreground
            drawRect(
                color = if (preset == LightTexturePreset.FLAT_PLAIN) Color(0xFF5D6B7A) else Color(0xFF4D5866),
                topLeft = androidx.compose.ui.geometry.Offset(0f, h * 0.72f),
                size = androidx.compose.ui.geometry.Size(w, h * 0.28f)
            )
            if (showBrickLines) {
                val rows = 3
                val rowH = (h * 0.28f) / rows
                for (r in 0..rows) {
                    val y = h * 0.72f + r * rowH
                    drawLine(
                        color = Color(0xFF2E3742),
                        start = androidx.compose.ui.geometry.Offset(0f, y),
                        end = androidx.compose.ui.geometry.Offset(w, y),
                        strokeWidth = 2f
                    )
                }
                var bx = 0f
                val brickW = (blockSizeDp * 2.5f).coerceAtLeast(22f)
                while (bx < w) {
                    drawLine(
                        color = Color(0xFF2E3742),
                        start = androidx.compose.ui.geometry.Offset(bx, h * 0.72f),
                        end = androidx.compose.ui.geometry.Offset(bx, h),
                        strokeWidth = 2f
                    )
                    bx += brickW
                }
            }
            if (preset == LightTexturePreset.PIXEL || preset == LightTexturePreset.RETRO) {
                val grid = blockSizeDp.dp.toPx().coerceAtLeast(8f)
                var gx = 0f
                while (gx < w) {
                    drawLine(
                        color = Color(0x28000000),
                        start = androidx.compose.ui.geometry.Offset(gx, 0f),
                        end = androidx.compose.ui.geometry.Offset(gx, h),
                        strokeWidth = 1f
                    )
                    gx += grid
                }
                var gy = 0f
                while (gy < h) {
                    drawLine(
                        color = Color(0x28000000),
                        start = androidx.compose.ui.geometry.Offset(0f, gy),
                        end = androidx.compose.ui.geometry.Offset(w, gy),
                        strokeWidth = 1f
                    )
                    gy += grid
                }
            }
        }
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(8.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xC00A0D12))
                .padding(horizontal = 8.dp, vertical = 3.dp)
        ) {
            Text(label, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}
