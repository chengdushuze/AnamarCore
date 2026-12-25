package com.anamar.core.ui

import android.app.AppOpsManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Process
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.anamar.core.data.FootstepBoostLevel
import com.anamar.core.data.PrefsRepository
import com.anamar.core.data.SystemStats
import com.anamar.core.engine.FootstepAudioEngine
import com.anamar.core.engine.ShizukuEngine
import com.anamar.core.engine.ShizukuStatus
import com.anamar.core.service.GameOverlayService
import com.anamar.core.service.ScreenRecorderService
import com.anamar.core.ui.theme.BgObsidian
import com.anamar.core.ui.theme.BorderSubtle
import com.anamar.core.ui.theme.CyanNeon
import com.anamar.core.ui.theme.GreenReady
import com.anamar.core.ui.theme.SurfaceCard
import com.anamar.core.ui.theme.TextPrimary
import com.anamar.core.ui.theme.TextSecondary
import kotlinx.coroutines.launch
import kotlin.system.exitProcess

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    stats: SystemStats,
    onRequestOverlayPermission: () -> Unit,
    onReplayTutorial: () -> Unit = {},
    onLanguageChanged: (String) -> Unit = {}
) {
    val s = appStrings()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val prefs = remember { PrefsRepository(context) }
    val shizukuStatus by ShizukuEngine.status.collectAsState()

    var refreshTick by remember { mutableIntStateOf(0) }
    var showActivateTweaks by remember { mutableStateOf(false) }
    var showPermissionsPage by remember { mutableStateOf(false) }
    var showLanguageSheet by remember { mutableStateOf(false) }
    var showPowerOffDialog by remember { mutableStateOf(false) }
    var selectedLang by remember { mutableStateOf(prefs.getSelectedLanguage()) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                ShizukuEngine.reconnectNow()
                refreshTick++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    if (showActivateTweaks) {
        ActivateTweaksScreen(onBack = { showActivateTweaks = false })
        return
    }
    if (showPermissionsPage) {
        PermissionsSetupScreen(onContinue = {
            showPermissionsPage = false
            refreshTick++
        })
        return
    }

    val languages = remember {
        listOf(
            "system" to "System",
            "en" to "English",
            "in" to "Bahasa Indonesia",
            "pt-BR" to "Português (Brasil)",
            "es" to "Español",
            "vi" to "Tiếng Việt",
            "th" to "ภาษาไทย",
            "ur" to "اردو (Urdu)",
            "hi" to "हिन्दी (Hindi)"
        )
    }

    val grantedCount = remember(refreshTick) {
        val hasBattery = isIgnoringBatteryOptimizations(context)
        val hasOverlay = Settings.canDrawOverlays(context)
        val hasUsage = hasUsageStatsPermission(context)
        val hasWrite = Settings.System.canWrite(context)
        val hasDnd = (context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
            .isNotificationPolicyAccessGranted
        val hasNotif = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS) ==
                android.content.pm.PackageManager.PERMISSION_GRANTED
        } else true
        listOf(hasBattery, hasOverlay, hasUsage, hasWrite, hasDnd, hasNotif).count { it }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgObsidian)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp)
    ) {
        Spacer(modifier = Modifier.height(16.dp))
        Text(s.profileTitle, color = TextPrimary, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(16.dp))

        // Device Identity Card
        TweakCardContainer {
            TweakNavRow(
                icon = Icons.Default.SportsEsports,
                title = Build.MODEL,
                subtitle = "Free • Ad-Free • ${stats.chipsetName}",
                accentIcon = true,
                onClick = {}
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Telegram Channel / Help Card
        TweakCardContainer {
            TweakNavRow(
                icon = Icons.AutoMirrored.Filled.Send,
                title = s.telegramChannel,
                subtitle = s.telegramSubtitle,
                accentIcon = true,
                onClick = {
                    context.startActivity(
                        Intent(Intent.ACTION_VIEW, Uri.parse("https://t.me/muhammad_abdullah_amir"))
                    )
                }
            )
        }

        Spacer(modifier = Modifier.height(20.dp))
        Text(s.connection, color = TextSecondary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        Spacer(modifier = Modifier.height(8.dp))

        TweakCardContainer {
            TweakNavRow(
                icon = Icons.Default.Extension,
                title = s.activateTweaks,
                subtitle = when (shizukuStatus) {
                    ShizukuStatus.READY -> s.active
                    ShizukuStatus.NO_PERMISSION -> s.permissions
                    ShizukuStatus.NOT_RUNNING -> s.notActive
                },
                accentIcon = shizukuStatus == ShizukuStatus.READY,
                onClick = { showActivateTweaks = true }
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            "Anamar Core uses Shizuku only when you change a setting.",
            color = TextSecondary,
            fontSize = 12.sp,
            modifier = Modifier.padding(horizontal = 4.dp)
        )

        Spacer(modifier = Modifier.height(20.dp))
        Text(s.appSection, color = TextSecondary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        Spacer(modifier = Modifier.height(8.dp))

        TweakCardContainer {
            TweakNavRow(
                icon = Icons.Default.Lock,
                title = s.permissions,
                subtitle = "$grantedCount/6 ${s.granted}",
                onClick = { showPermissionsPage = true }
            )
            TweakNavRow(
                icon = Icons.Default.Language,
                title = s.language,
                subtitle = languages.find { it.first == selectedLang }?.second ?: "System",
                onClick = { showLanguageSheet = true }
            )
            TweakNavRow(
                icon = Icons.Default.School,
                title = s.tutorial,
                subtitle = "10 feature cards",
                onClick = onReplayTutorial
            )
        }

        Spacer(modifier = Modifier.height(20.dp))
        Text(s.about, color = TextSecondary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        Spacer(modifier = Modifier.height(8.dp))

        TweakCardContainer {
            TweakNavRow(
                icon = Icons.Default.Android,
                title = s.version,
                subtitle = "1.0.1 • Created with ❤️ by AnamarAPK",
                onClick = {}
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Master Power Off Button
        Button(
            onClick = { showPowerOffDialog = true },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFFDC2626),
                contentColor = Color.White
            )
        ) {
            Icon(Icons.Default.PowerSettingsNew, contentDescription = null, modifier = Modifier.size(19.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(s.powerOff, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        }

        Spacer(modifier = Modifier.height(110.dp))
    }

    if (showLanguageSheet) {
        ModalBottomSheet(
            onDismissRequest = { showLanguageSheet = false },
            containerColor = SurfaceCard
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                Text(
                    "Language",
                    color = TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
                Spacer(modifier = Modifier.height(12.dp))
                languages.forEach { (code, label) ->
                    val active = selectedLang == code
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                selectedLang = code
                                prefs.setSelectedLanguage(code)
                                onLanguageChanged(code)
                                showLanguageSheet = false
                            }
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Language,
                            contentDescription = null,
                            tint = if (active) CyanNeon else TextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(label, color = TextPrimary, fontSize = 15.sp, modifier = Modifier.weight(1f))
                        if (active) {
                            Text("✓", color = GreenReady, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(18.dp))
            }
        }
    }

    if (showPowerOffDialog) {
        AlertDialog(
            onDismissRequest = { showPowerOffDialog = false },
            containerColor = SurfaceCard,
            title = { Text("Power Off Anamar Core?", color = TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Stops the HUD overlay, Crosshair, TouchMapping, In-Game Panel, Screen Recorder, and Footstep EQ so zero app features run.",
                    color = TextSecondary,
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showPowerOffDialog = false
                        scope.launch {
                            val st = prefs.getTweaksState()
                            prefs.saveTweaksState(
                                st.copy(
                                    fpsMonitorEnabled = false,
                                    crosshairEnabled = false,
                                    inGamePanelEnabled = false,
                                    touchMappingEnabled = false,
                                    touchMappingEditMode = false,
                                    footstepBoost = FootstepBoostLevel.OFF
                                )
                            )
                            context.stopService(Intent(context, GameOverlayService::class.java))
                            context.stopService(Intent(context, ScreenRecorderService::class.java))
                            FootstepAudioEngine.release()
                            ShizukuEngine.resetGraphics()
                            ShizukuEngine.setAnimationSpeed(context, 1.0f)
                            ShizukuEngine.setRefreshRate(0)
                            ShizukuEngine.setSmallestWidth(0)
                            ShizukuEngine.setBackgroundScan(false)
                            ShizukuEngine.setNetworkFocus(false)
                            ShizukuEngine.setTouchSensitivity(context, false)
                            ShizukuEngine.setVibrationOff(context, false)
                            (context as? android.app.Activity)?.finishAndRemoveTask()
                            exitProcess(0)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626), contentColor = Color.White),
                    shape = CircleShape
                ) {
                    Text("Reset & Power Off", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showPowerOffDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}

private fun hasUsageStatsPermission(context: Context): Boolean {
    val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
    @Suppress("DEPRECATION")
    val mode = appOps.checkOpNoThrow(
        AppOpsManager.OPSTR_GET_USAGE_STATS,
        Process.myUid(),
        context.packageName
    )
    return mode == AppOpsManager.MODE_ALLOWED
}
