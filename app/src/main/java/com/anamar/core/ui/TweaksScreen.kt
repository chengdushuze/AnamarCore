package com.anamar.core.ui

import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Animation
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.BlurOff
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.DoNotDisturbOn
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SettingsEthernet
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anamar.core.data.CrosshairStyle
import com.anamar.core.data.FootstepBoostLevel
import com.anamar.core.data.PrefsRepository
import com.anamar.core.data.PrivateDnsOption
import com.anamar.core.data.TweaksState
import com.anamar.core.engine.FootstepAudioEngine
import com.anamar.core.engine.ShizukuEngine
import com.anamar.core.service.GameOverlayService
import com.anamar.core.service.ScreenRecordPermissionActivity
import com.anamar.core.service.ScreenRecorderService
import com.anamar.core.ui.theme.BgObsidian
import com.anamar.core.ui.theme.BorderSubtle
import com.anamar.core.ui.theme.CyanNeon
import com.anamar.core.ui.theme.PurpleNeon
import com.anamar.core.ui.theme.SurfaceCard
import com.anamar.core.ui.theme.SurfaceElevated
import com.anamar.core.ui.theme.TextPrimary
import com.anamar.core.ui.theme.TextSecondary
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TweaksScreen(
    prefs: PrefsRepository,
    onRequestOverlayPermission: () -> Unit
) {
    val s = appStrings()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val shizukuStatus by ShizukuEngine.status.collectAsState()
    var state by remember { mutableStateOf(prefs.getTweaksState()) }
    var activeSheet by remember { mutableStateOf<String?>(null) }
    var showActivateTweaks by remember { mutableStateOf(false) }
    var showPanelSettings by remember { mutableStateOf(false) }
    var showSamsungTweaks by remember { mutableStateOf(false) }
    var shizukuSheetFeature by remember { mutableStateOf<String?>(null) }

    fun requireShizuku(featureName: String = "System tweaks"): Boolean {
        return if (shizukuStatus != com.anamar.core.engine.ShizukuStatus.READY) {
            shizukuSheetFeature = featureName
            false
        } else {
            true
        }
    }

    fun updateState(newState: TweaksState) {
        state = newState
        prefs.saveTweaksState(newState)
        if ((newState.fpsMonitorEnabled || newState.crosshairEnabled ||
                newState.inGamePanelEnabled || newState.touchMappingEnabled) &&
            !Settings.canDrawOverlays(context)
        ) {
            onRequestOverlayPermission()
        } else {
            GameOverlayService.sync(context)
        }
    }

    if (showActivateTweaks) {
        ActivateTweaksScreen(onBack = { showActivateTweaks = false })
        return
    }
    if (showPanelSettings) {
        InGamePanelSettingsScreen(
            state = state,
            onUpdate = { updateState(it) },
            onBack = { showPanelSettings = false }
        )
        return
    }
    if (showSamsungTweaks) {
        SamsungTweaksScreen(
            prefs = prefs,
            onStateChanged = { state = it },
            onRequireShizuku = { requireShizuku(it) },
            onBack = { showSamsungTweaks = false }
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
        Text(s.tweaksTitle, color = TextPrimary, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(12.dp))

        if (shizukuStatus != com.anamar.core.engine.ShizukuStatus.READY) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(SurfaceCard)
                    .border(1.dp, CyanNeon.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
                    .clickable { showActivateTweaks = true }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(s.activateTweaks, color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Text(
                        if (!isShizukuInstalled(context)) "Get Shizuku to unlock system tweaks"
                        else "Start Shizuku & allow Anamar Core",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(CyanNeon)
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    Text(s.activate, color = Color(0xFF041016), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        Text(s.overlaySection, color = TextSecondary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        Spacer(modifier = Modifier.height(8.dp))
        TweakCardContainer {
            TweakSwitchRow(
                icon = Icons.Default.MonitorHeart,
                title = "FPS monitor",
                subtitle = if (state.fpsMonitorEnabled) "Live FPS, CPU & Temp HUD" else "Off",
                checked = state.fpsMonitorEnabled,
                onCheckedChange = { updateState(state.copy(fpsMonitorEnabled = it)) }
            )
            TweakNavRow(
                icon = Icons.Default.GpsFixed,
                title = "Crosshair",
                subtitle = if (state.crosshairEnabled) "${state.crosshairStyle.label} • ${state.crosshairSizeDp}dp" else "Off",
                onClick = { activeSheet = "crosshair" }
            )
            TweakNavRow(
                icon = Icons.Default.SportsEsports,
                title = "In-game panel",
                subtitle = if (state.inGamePanelEnabled) state.panelStyle.label else "Off",
                accentIcon = true,
                onClick = { showPanelSettings = true }
            )
            TweakNavRow(
                icon = Icons.Default.Videocam,
                title = "Screen recorder",
                subtitle = if (ScreenRecorderService.isRecording) "Recording... (Tap to stop)" else "${state.screenRecorderResolution} • ${state.screenRecorderBitrateMbps} Mbps",
                onClick = { activeSheet = "recorder" }
            )
        }

        Spacer(modifier = Modifier.height(18.dp))
        Text(s.touchSection, color = TextSecondary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        Spacer(modifier = Modifier.height(8.dp))
        TweakCardContainer {
            TweakSwitchRow(
                icon = Icons.Default.TouchApp,
                title = "Touch sensitivity",
                subtitle = "Tune touch response",
                checked = state.touchSensitivityBoost,
                accentIcon = true,
                requiresShizuku = true,
                onCheckedChange = { enabled ->
                    updateState(state.copy(touchSensitivityBoost = enabled))
                    scope.launch { ShizukuEngine.setTouchSensitivity(context, enabled) }
                }
            )
            TweakNavRow(
                icon = Icons.Default.GpsFixed,
                title = "TouchMapping",
                subtitle = when {
                    !state.touchMappingEnabled -> "Off"
                    state.touchMappingEditMode -> "Edit mode • Drag zones on screen"
                    else -> "Active • Tap to edit & add zones"
                },
                onClick = { activeSheet = "touchmap" }
            )
        }

        Spacer(modifier = Modifier.height(18.dp))
        Text(s.systemTweaksSection, color = TextSecondary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        Spacer(modifier = Modifier.height(8.dp))
        TweakCardContainer {
            TweakNavRow(
                icon = Icons.Default.Animation,
                title = "Animation speed",
                subtitle = when (state.animationSpeed) {
                    0.0f -> "Off (0x)"
                    0.5f -> "Fast (0.5x)"
                    else -> "Normal (1.0x)"
                },
                accentIcon = true,
                requiresShizuku = true,
                onClick = { if (requireShizuku("Animation speed")) activeSheet = "animation" }
            )
            TweakSwitchRow(
                icon = Icons.Default.Security,
                title = "Network focus",
                subtitle = "Blocks background data",
                checked = state.networkFocus,
                requiresShizuku = true,
                onCheckedChange = { enabled ->
                    if (!requireShizuku("Network focus")) return@TweakSwitchRow
                    updateState(state.copy(networkFocus = enabled))
                    scope.launch { ShizukuEngine.setNetworkFocus(enabled) }
                }
            )
            TweakSwitchRow(
                icon = Icons.Default.WifiOff,
                title = "Stop background scan",
                subtitle = "Stops Wi-Fi & BT scan",
                checked = state.stopBackgroundScan,
                requiresShizuku = true,
                onCheckedChange = { enabled ->
                    if (!requireShizuku("Stop background scan")) return@TweakSwitchRow
                    updateState(state.copy(stopBackgroundScan = enabled))
                    scope.launch { ShizukuEngine.setBackgroundScan(enabled) }
                }
            )
            TweakNavRow(
                icon = Icons.Default.Speed,
                title = "Refresh rate",
                subtitle = if (state.refreshRateHz == 0) "Default" else "${state.refreshRateHz} Hz",
                requiresShizuku = true,
                onClick = { if (requireShizuku("Refresh rate")) activeSheet = "refresh" }
            )
            TweakNavRow(
                icon = Icons.Default.SettingsEthernet,
                title = "Smallest width",
                subtitle = if (state.smallestWidthDp == 0) "Factory default" else "${state.smallestWidthDp} dp",
                requiresShizuku = true,
                onClick = { if (requireShizuku("Smallest width")) activeSheet = "dpi" }
            )
            TweakSwitchRow(
                icon = Icons.Default.Vibration,
                title = "Turn off vibration",
                subtitle = "Mutes all device vibration",
                checked = state.turnOffVibration,
                requiresShizuku = true,
                onCheckedChange = { off ->
                    if (!requireShizuku("Turn off vibration")) return@TweakSwitchRow
                    updateState(state.copy(turnOffVibration = off))
                    scope.launch { ShizukuEngine.setVibrationOff(context, off) }
                }
            )
            TweakNavRow(
                icon = Icons.Default.GraphicEq,
                title = "Footstep boost",
                subtitle = state.footstepBoost.label,
                onClick = { activeSheet = "footstep" }
            )
            TweakNavRow(
                icon = Icons.Default.Code,
                title = "Compile",
                subtitle = "Load games faster",
                requiresShizuku = true,
                onClick = {
                    if (!requireShizuku()) return@TweakNavRow
                    scope.launch {
                        val pkgs = prefs.getAddedPackages()
                        ShizukuEngine.compileAllGames(pkgs)
                        Toast.makeText(context, "Compiled ${pkgs.size} games", Toast.LENGTH_SHORT).show()
                    }
                }
            )
            TweakNavRow(
                icon = Icons.Default.Refresh,
                title = "Reset graphics",
                subtitle = "Check & fix stuck Light Texture",
                requiresShizuku = true,
                onClick = {
                    if (!requireShizuku()) return@TweakNavRow
                    scope.launch {
                        ShizukuEngine.resetGraphics()
                        Toast.makeText(context, "Graphics & display defaults restored", Toast.LENGTH_SHORT).show()
                    }
                }
            )
            TweakSwitchRow(
                icon = Icons.Default.Bolt,
                title = "Fixed performance mode",
                subtitle = "Locks CPU/GPU higher clocks",
                checked = state.fixedPerfMode,
                requiresShizuku = true,
                onCheckedChange = { on ->
                    if (!requireShizuku("Fixed performance mode")) return@TweakSwitchRow
                    scope.launch {
                        val res = ShizukuEngine.setFixedPerformanceMode(on)
                        if (res.ok) updateState(state.copy(fixedPerfMode = on))
                        Toast.makeText(context, res.userMessage, Toast.LENGTH_SHORT).show()
                    }
                }
            )
            TweakSwitchRow(
                icon = Icons.Default.Thermostat,
                title = "Thermal override",
                subtitle = "Sets thermalservice status 0",
                checked = state.thermalOverride,
                requiresShizuku = true,
                onCheckedChange = { on ->
                    if (!requireShizuku("Thermal override")) return@TweakSwitchRow
                    scope.launch {
                        val res = ShizukuEngine.setThermalOverride(on)
                        if (res.ok) updateState(state.copy(thermalOverride = on))
                        Toast.makeText(context, res.userMessage, Toast.LENGTH_SHORT).show()
                    }
                }
            )
            TweakSwitchRow(
                icon = Icons.Default.DoNotDisturbOn,
                title = "Focus mode (heads-up off)",
                subtitle = "Mutes floating banner notifications",
                checked = state.focusModeHeadsUpOff,
                requiresShizuku = true,
                onCheckedChange = { on ->
                    if (!requireShizuku("Focus mode")) return@TweakSwitchRow
                    scope.launch {
                        val res = ShizukuEngine.setFocusMode(on)
                        if (res.ok) updateState(state.copy(focusModeHeadsUpOff = on))
                        Toast.makeText(context, res.userMessage, Toast.LENGTH_SHORT).show()
                    }
                }
            )
            TweakSwitchRow(
                icon = Icons.Default.BlurOff,
                title = "Disable window blurs",
                subtitle = "Reduces compositor GPU overhead",
                checked = state.disableWindowBlurs,
                requiresShizuku = true,
                onCheckedChange = { off ->
                    if (!requireShizuku("Disable window blurs")) return@TweakSwitchRow
                    scope.launch {
                        val res = ShizukuEngine.setDisableWindowBlurs(off)
                        if (res.ok) updateState(state.copy(disableWindowBlurs = off))
                        Toast.makeText(context, res.userMessage, Toast.LENGTH_SHORT).show()
                    }
                }
            )
            TweakNavRow(
                icon = Icons.Default.AspectRatio,
                title = "Global resolution scale",
                subtitle = if (state.globalResScalePercent >= 100) "Native (100%)" else "${state.globalResScalePercent}%",
                requiresShizuku = true,
                onClick = { if (requireShizuku("Resolution scale")) activeSheet = "res_scale" }
            )
            TweakNavRow(
                icon = Icons.Default.Dns,
                title = "Private DNS",
                subtitle = if (state.privateDnsOption == PrivateDnsOption.CUSTOM && state.privateDnsCustomHost.isNotBlank()) {
                    state.privateDnsCustomHost
                } else state.privateDnsOption.label,
                requiresShizuku = true,
                onClick = { if (requireShizuku("Private DNS")) activeSheet = "dns" }
            )
            TweakNavRow(
                icon = Icons.Default.Memory,
                title = "RAM booster",
                subtitle = "Kills idle background apps",
                requiresShizuku = true,
                onClick = {
                    if (!requireShizuku("RAM booster")) return@TweakNavRow
                    scope.launch {
                        val res = ShizukuEngine.ramBoost()
                        Toast.makeText(context, res.userMessage, Toast.LENGTH_SHORT).show()
                    }
                }
            )
            TweakNavRow(
                icon = Icons.Default.CleaningServices,
                title = "Cache cleaner",
                subtitle = "Trims cached app data",
                requiresShizuku = true,
                onClick = {
                    if (!requireShizuku("Cache cleaner")) return@TweakNavRow
                    scope.launch {
                        val res = ShizukuEngine.cleanCache()
                        Toast.makeText(context, res.userMessage, Toast.LENGTH_SHORT).show()
                    }
                }
            )
            TweakNavRow(
                icon = Icons.Default.Storage,
                title = "Storage fstrim",
                subtitle = "Optimizes flash write speed",
                requiresShizuku = true,
                onClick = {
                    if (!requireShizuku("Storage fstrim")) return@TweakNavRow
                    scope.launch {
                        val res = ShizukuEngine.runFstrim()
                        Toast.makeText(context, res.userMessage, Toast.LENGTH_SHORT).show()
                    }
                }
            )
            TweakNavRow(
                icon = Icons.Default.AcUnit,
                title = "App freezer",
                subtitle = "${prefs.getFrozenPackages().size} frozen",
                requiresShizuku = true,
                onClick = { if (requireShizuku("App freezer")) activeSheet = "freezer" }
            )
            TweakNavRow(
                icon = Icons.Default.PhoneAndroid,
                title = "Samsung One UI",
                subtitle = "GOS, RAM Plus & daemon tweaks",
                requiresShizuku = true,
                onClick = { showSamsungTweaks = true }
            )
            TweakNavRow(
                icon = Icons.Default.Restore,
                title = "Reset all system tweaks",
                subtitle = "Restores Android defaults safely",
                requiresShizuku = true,
                onClick = {
                    if (!requireShizuku("Reset all tweaks")) return@TweakNavRow
                    scope.launch {
                        val res = ShizukuEngine.resetAllTweaks()
                        updateState(
                            state.copy(
                                fixedPerfMode = false,
                                thermalOverride = false,
                                focusModeHeadsUpOff = false,
                                disableWindowBlurs = false,
                                globalResScalePercent = 100,
                                refreshRateHz = 0,
                                smallestWidthDp = 0,
                                animationSpeed = 1.0f,
                                networkFocus = false,
                                stopBackgroundScan = false
                            )
                        )
                        Toast.makeText(context, res.userMessage, Toast.LENGTH_SHORT).show()
                    }
                }
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        Text(
            "Applies to the whole phone until you turn it off.",
            color = TextSecondary,
            fontSize = 12.sp,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        Spacer(modifier = Modifier.height(110.dp))
    }

    if (shizukuSheetFeature != null) {
        ShizukuRequiredBottomSheet(
            featureTitle = shizukuSheetFeature!!,
            onDismiss = { shizukuSheetFeature = null }
        )
    }

    if (activeSheet != null) {
        ModalBottomSheet(
            onDismissRequest = { activeSheet = null },
            containerColor = SurfaceCard
        ) {
            when (activeSheet) {
                "crosshair" -> {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Custom Crosshair", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            Switch(
                                checked = state.crosshairEnabled,
                                onCheckedChange = { updateState(state.copy(crosshairEnabled = it)) },
                                colors = SwitchDefaults.colors(checkedTrackColor = CyanNeon)
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Style", color = TextSecondary, fontSize = 12.sp)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CrosshairStyle.entries.forEach { st ->
                                val sel = state.crosshairStyle == st
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(if (sel) CyanNeon else SurfaceElevated)
                                        .clickable { updateState(state.copy(crosshairStyle = st)) }
                                        .padding(horizontal = 14.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        st.label,
                                        color = if (sel) Color(0xFF041016) else TextPrimary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Text("Color", color = TextSecondary, fontSize = 12.sp)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            listOf(0xFF00E5FFL, 0xFF22C55EL, 0xFFEF4444L, 0xFFFACC15L, 0xFFA855F7L, 0xFFFFFFFFL).forEach { hex ->
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(Color(hex))
                                        .border(
                                            width = if (state.crosshairColorHex == hex) 2.5.dp else 1.dp,
                                            color = if (state.crosshairColorHex == hex) Color.White else BorderSubtle,
                                            shape = CircleShape
                                        )
                                        .clickable { updateState(state.copy(crosshairColorHex = hex)) }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Text("Size: ${state.crosshairSizeDp} dp", color = TextSecondary, fontSize = 12.sp)
                        Slider(
                            value = state.crosshairSizeDp.toFloat(),
                            onValueChange = { updateState(state.copy(crosshairSizeDp = it.toInt())) },
                            valueRange = 14f..48f,
                            colors = SliderDefaults.colors(thumbColor = CyanNeon, activeTrackColor = CyanNeon)
                        )
                        Text("Thickness: ${state.crosshairThicknessPx} px", color = TextSecondary, fontSize = 12.sp)
                        Slider(
                            value = state.crosshairThicknessPx.toFloat(),
                            onValueChange = { updateState(state.copy(crosshairThicknessPx = it.toInt())) },
                            valueRange = 1f..6f,
                            steps = 4,
                            colors = SliderDefaults.colors(thumbColor = CyanNeon, activeTrackColor = CyanNeon)
                        )
                        Text("Opacity: ${(state.crosshairOpacity * 100).toInt()}%", color = TextSecondary, fontSize = 12.sp)
                        Slider(
                            value = state.crosshairOpacity,
                            onValueChange = { updateState(state.copy(crosshairOpacity = it)) },
                            valueRange = 0.25f..1.0f,
                            colors = SliderDefaults.colors(thumbColor = CyanNeon, activeTrackColor = CyanNeon)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Outline", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                Text("Dark edge for bright backgrounds", color = TextSecondary, fontSize = 11.sp)
                            }
                            Switch(
                                checked = state.crosshairOutline,
                                onCheckedChange = { updateState(state.copy(crosshairOutline = it)) },
                                colors = SwitchDefaults.colors(checkedTrackColor = CyanNeon)
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }
                "recorder" -> {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text("Screen recorder", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Resolution", color = TextSecondary, fontSize = 12.sp)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Auto", "720p", "1080p").forEach { res ->
                                val sel = state.screenRecorderResolution == res
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(CircleShape)
                                        .background(if (sel) Color(0xFFE5E7EB) else SurfaceElevated)
                                        .clickable { updateState(state.copy(screenRecorderResolution = res)) }
                                        .padding(vertical = 9.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(res, color = if (sel) Color(0xFF0A0D12) else TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Bitrate", color = TextSecondary, fontSize = 12.sp)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(4, 8, 12).forEach { mbps ->
                                val sel = state.screenRecorderBitrateMbps == mbps
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(CircleShape)
                                        .background(if (sel) Color(0xFFE5E7EB) else SurfaceElevated)
                                        .clickable { updateState(state.copy(screenRecorderBitrateMbps = mbps)) }
                                        .padding(vertical = 9.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("$mbps Mbps", color = if (sel) Color(0xFF0A0D12) else TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Audio", color = TextSecondary, fontSize = 12.sp)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Game audio", "Mic", "No audio").forEach { aud ->
                                val sel = state.screenRecorderAudio == aud
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(CircleShape)
                                        .background(if (sel) Color(0xFFE5E7EB) else SurfaceElevated)
                                        .clickable { updateState(state.copy(screenRecorderAudio = aud)) }
                                        .padding(vertical = 9.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(aud, color = if (sel) Color(0xFF0A0D12) else TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Saves MP4 to Movies/AnamarCore in your Gallery.", color = TextSecondary, fontSize = 11.sp)
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(
                            onClick = {
                                activeSheet = null
                                context.startActivity(Intent(context, ScreenRecordPermissionActivity::class.java))
                            },
                            modifier = Modifier.fillMaxWidth().height(46.dp),
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = CyanNeon, contentColor = Color(0xFF041016))
                        ) {
                            Text(
                                if (ScreenRecorderService.isRecording) "Stop Recording" else "Start Recording",
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }
                "animation" -> {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text("Animation speed", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(10.dp))
                        listOf(0.0f to "Off (0x)", 0.5f to "Fast (0.5x)", 1.0f to "Normal (1.0x)").forEach { (scale, label) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        updateState(state.copy(animationSpeed = scale))
                                        scope.launch { ShizukuEngine.setAnimationSpeed(context, scale) }
                                        activeSheet = null
                                    }
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(label, color = TextPrimary, fontSize = 15.sp)
                                if (state.animationSpeed == scale) Text("✓", color = CyanNeon, fontWeight = FontWeight.Bold)
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }
                "refresh" -> {
                    Column(
                        modifier = Modifier
                            .padding(20.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        Text("Refresh rate", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(10.dp))
                        listOf(
                            0 to "Default", 240 to "240 Hz", 165 to "165 Hz",
                            144 to "144 Hz", 120 to "120 Hz", 90 to "90 Hz",
                            60 to "60 Hz", 50 to "50 Hz", 48 to "48 Hz",
                            45 to "45 Hz", 40 to "40 Hz", 30 to "30 Hz"
                        ).forEach { (hz, label) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        updateState(state.copy(refreshRateHz = hz))
                                        scope.launch { ShizukuEngine.setRefreshRate(hz) }
                                        activeSheet = null
                                    }
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(label, color = TextPrimary, fontSize = 15.sp)
                                if (state.refreshRateHz == hz) Text("✓", color = CyanNeon, fontWeight = FontWeight.Bold)
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }
                "dpi" -> {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text("Smallest width", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(10.dp))
                        listOf(
                            0 to "Factory default",
                            360 to "360 dp",
                            400 to "400 dp",
                            440 to "440 dp",
                            480 to "480 dp",
                            520 to "520 dp"
                        ).forEach { (dp, label) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        updateState(state.copy(smallestWidthDp = dp))
                                        scope.launch { ShizukuEngine.setSmallestWidth(dp) }
                                        activeSheet = null
                                    }
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(label, color = TextPrimary, fontSize = 15.sp)
                                if (state.smallestWidthDp == dp) Text("✓", color = CyanNeon, fontWeight = FontWeight.Bold)
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            "Capped at 520 dp so the phone stays safe and never bootloops. Choose Factory default to reset.",
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }
                "footstep" -> {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text("Footstep boost (2–6 kHz EQ)", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(10.dp))
                        FootstepBoostLevel.entries.forEach { lvl ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        updateState(state.copy(footstepBoost = lvl))
                                        FootstepAudioEngine.apply(lvl)
                                        activeSheet = null
                                    }
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(lvl.label, color = TextPrimary, fontSize = 15.sp)
                                if (state.footstepBoost == lvl) Text("✓", color = CyanNeon, fontWeight = FontWeight.Bold)
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }
                "res_scale" -> {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text("Global Resolution Scale", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(10.dp))
                        listOf(100, 85, 75, 60, 50).forEach { pct ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        scope.launch {
                                            val res = ShizukuEngine.setGlobalResolutionScale(pct)
                                            if (res.ok) updateState(state.copy(globalResScalePercent = pct))
                                            Toast.makeText(context, res.userMessage, Toast.LENGTH_SHORT).show()
                                        }
                                        activeSheet = null
                                    }
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(if (pct == 100) "100% (Native)" else "$pct%", color = TextPrimary, fontSize = 15.sp)
                                if (state.globalResScalePercent == pct) Text("✓", color = CyanNeon, fontWeight = FontWeight.Bold)
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }
                "dns" -> {
                    var customHost by remember { mutableStateOf(state.privateDnsCustomHost) }
                    Column(
                        modifier = Modifier
                            .padding(20.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        Text("Private DNS", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(10.dp))
                        PrivateDnsOption.entries.forEach { opt ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        if (opt != PrivateDnsOption.CUSTOM) {
                                            scope.launch {
                                                val res = ShizukuEngine.setPrivateDns(opt)
                                                if (res.ok) updateState(state.copy(privateDnsOption = opt))
                                                Toast.makeText(context, res.userMessage, Toast.LENGTH_SHORT).show()
                                            }
                                            activeSheet = null
                                        } else {
                                            updateState(state.copy(privateDnsOption = opt))
                                        }
                                    }
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(opt.label, color = TextPrimary, fontSize = 15.sp)
                                    if (opt.host.isNotBlank()) Text(opt.host, color = TextSecondary, fontSize = 11.sp)
                                }
                                if (state.privateDnsOption == opt) Text("✓", color = CyanNeon, fontWeight = FontWeight.Bold)
                            }
                        }
                        if (state.privateDnsOption == PrivateDnsOption.CUSTOM) {
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = customHost,
                                onValueChange = { customHost = it },
                                label = { Text("Custom hostname (e.g. dns.example.com)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(
                                onClick = {
                                    scope.launch {
                                        val res = ShizukuEngine.setPrivateDns(PrivateDnsOption.CUSTOM, customHost)
                                        if (res.ok) updateState(state.copy(privateDnsOption = PrivateDnsOption.CUSTOM, privateDnsCustomHost = customHost.trim()))
                                        Toast.makeText(context, res.userMessage, Toast.LENGTH_SHORT).show()
                                    }
                                    activeSheet = null
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(containerColor = CyanNeon, contentColor = Color(0xFF041016))
                            ) {
                                Text("Apply Custom DNS", fontWeight = FontWeight.Bold)
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }
                "freezer" -> {
                    val allApps = remember { prefs.getAllLaunchableApps() }
                    var query by remember { mutableStateOf("") }
                    var frozen by remember { mutableStateOf(prefs.getFrozenPackages()) }
                    val filtered = remember(query, allApps) {
                        if (query.isBlank()) allApps else allApps.filter {
                            it.second.contains(query, ignoreCase = true) || it.first.contains(query, ignoreCase = true)
                        }
                    }
                    Column(
                        modifier = Modifier
                            .padding(horizontal = 20.dp, vertical = 12.dp)
                            .height(440.dp)
                    ) {
                        Text("App Freezer", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            placeholder = { Text("Search apps…") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState())
                        ) {
                            filtered.take(60).forEach { (pkg, label) ->
                                val isFrz = frozen.contains(pkg)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            val nextFreeze = !isFrz
                                            scope.launch {
                                                val res = ShizukuEngine.setAppFrozen(pkg, nextFreeze)
                                                if (res.ok) {
                                                    val updated = if (nextFreeze) frozen + pkg else frozen - pkg
                                                    frozen = updated
                                                    prefs.saveFrozenPackages(updated)
                                                }
                                                Toast.makeText(context, res.userMessage, Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                        .padding(vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(label, color = TextPrimary, fontSize = 14.sp)
                                        Text(pkg, color = TextSecondary, fontSize = 10.sp)
                                    }
                                    Text(
                                        if (isFrz) "Frozen" else "Active",
                                        color = if (isFrz) CyanNeon else TextSecondary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
                "touchmap" -> {
                    val addedGames = remember { prefs.getLoadedGames() }
                    var selectedPkg by remember { mutableStateOf(prefs.getSelectedTouchMapGame()) }
                    var zones by remember(selectedPkg) { mutableStateOf(prefs.getTouchZones(selectedPkg)) }
                    Column(
                        modifier = Modifier
                            .padding(horizontal = 20.dp, vertical = 12.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("TouchMapping Zones", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            Switch(
                                checked = state.touchMappingEnabled,
                                onCheckedChange = { updateState(state.copy(touchMappingEnabled = it)) },
                                colors = SwitchDefaults.colors(checkedTrackColor = CyanNeon)
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("Game Layout Profile", color = TextSecondary, fontSize = 12.sp)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            val options = listOf<Pair<String?, String>>(null to "Global") +
                                addedGames.take(4).map { it.packageName to it.name.take(12) }
                            options.forEach { (pkg, label) ->
                                val active = selectedPkg == pkg
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(if (active) CyanNeon else SurfaceElevated)
                                        .clickable {
                                            selectedPkg = pkg
                                            prefs.setSelectedTouchMapGame(pkg)
                                            zones = prefs.getTouchZones(pkg)
                                            GameOverlayService.sync(context)
                                        }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        label,
                                        color = if (active) Color(0xFF041016) else TextPrimary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(SurfaceElevated)
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Edit Mode (Drag Zones)", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                Text("Turn on to drag zones anywhere on screen", color = TextSecondary, fontSize = 11.sp)
                            }
                            Switch(
                                checked = state.touchMappingEditMode,
                                onCheckedChange = { edit ->
                                    updateState(state.copy(touchMappingEnabled = true, touchMappingEditMode = edit))
                                },
                                colors = SwitchDefaults.colors(checkedTrackColor = PurpleNeon)
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("Zone Opacity: ${(state.zoneOpacity * 100).toInt()}%", color = TextSecondary, fontSize = 12.sp)
                        Slider(
                            value = state.zoneOpacity,
                            onValueChange = { updateState(state.copy(zoneOpacity = it)) },
                            valueRange = 0.2f..1.0f,
                            colors = SliderDefaults.colors(thumbColor = CyanNeon, activeTrackColor = CyanNeon)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Show Zone Labels", color = TextPrimary, fontSize = 13.sp)
                            Switch(
                                checked = state.zoneShowLabels,
                                onCheckedChange = { updateState(state.copy(zoneShowLabels = it)) },
                                colors = SwitchDefaults.colors(checkedTrackColor = CyanNeon)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Show Zone Outlines", color = TextPrimary, fontSize = 13.sp)
                            Switch(
                                checked = state.zoneShowOutlines,
                                onCheckedChange = { updateState(state.copy(zoneShowOutlines = it)) },
                                colors = SwitchDefaults.colors(checkedTrackColor = CyanNeon)
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Quick Add Zone", color = TextSecondary, fontSize = 12.sp)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("JUMP", "RELOAD", "CROUCH", "GRENADE").forEach { label ->
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(SurfaceElevated)
                                        .border(1.dp, BorderSubtle, CircleShape)
                                        .clickable {
                                            val next = zones + com.anamar.core.data.TouchZone(
                                                id = "${label.lowercase()}_${System.currentTimeMillis()}",
                                                label = label,
                                                xFraction = 0.5f,
                                                yFraction = 0.5f,
                                                sizeDp = 52
                                            )
                                            zones = next
                                            prefs.saveTouchZones(next, selectedPkg)
                                            updateState(state.copy(touchMappingEnabled = true))
                                        }
                                        .padding(horizontal = 12.dp, vertical = 7.dp)
                                ) {
                                    Text("+ $label", color = CyanNeon, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Active Zones (${zones.size}) — tap key pill to bind", color = TextSecondary, fontSize = 12.sp)
                        Spacer(modifier = Modifier.height(6.dp))
                        zones.forEachIndexed { idx, z ->
                            val bindable = com.anamar.core.service.TouchMappingAccessibilityService.BINDABLE_KEYS
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 5.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "${z.label} (${(z.xFraction * 100).toInt()}%,${(z.yFraction * 100).toInt()}%)",
                                    color = TextPrimary,
                                    fontSize = 12.sp,
                                    modifier = Modifier.weight(1f)
                                )
                                // Cycle key binding
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(SurfaceElevated)
                                        .border(1.dp, CyanNeon.copy(alpha = 0.45f), CircleShape)
                                        .clickable {
                                            val curIdx = bindable.indexOf(z.keyCode).coerceAtLeast(0)
                                            val nextKey = bindable[(curIdx + 1) % bindable.size]
                                            val updated = zones.toMutableList()
                                            updated[idx] = z.copy(keyCode = nextKey)
                                            zones = updated
                                            prefs.saveTouchZones(updated, selectedPkg)
                                        }
                                        .padding(horizontal = 9.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        com.anamar.core.service.TouchMappingAccessibilityService.keyLabel(z.keyCode),
                                        color = CyanNeon,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    "Tap",
                                    color = PurpleNeon,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.clickable {
                                        val svc = com.anamar.core.service.TouchMappingAccessibilityService.instance
                                        if (svc != null) {
                                            svc.dispatchZoneTap(z)
                                        } else {
                                            val dm = context.resources.displayMetrics
                                            val x = (z.xFraction * dm.widthPixels).toInt()
                                            val y = (z.yFraction * dm.heightPixels).toInt()
                                            scope.launch { ShizukuEngine.injectTap(x, y) }
                                        }
                                        Toast.makeText(context, "Injected tap at ${z.label}", Toast.LENGTH_SHORT).show()
                                    }
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    "×",
                                    color = Color(0xFFEF4444),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.clickable {
                                        val next = zones.filterNot { it.id == z.id }
                                        zones = next
                                        prefs.saveTouchZones(next, selectedPkg)
                                        GameOverlayService.sync(context)
                                    }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = {
                                prefs.resetTouchZones(selectedPkg)
                                zones = prefs.getTouchZones(selectedPkg)
                                GameOverlayService.sync(context)
                                Toast.makeText(context, "Touch zones reset", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.fillMaxWidth().height(44.dp),
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = SurfaceElevated, contentColor = TextPrimary)
                        ) {
                            Text("Reset Default Zones", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }
            }
        }
    }
}
