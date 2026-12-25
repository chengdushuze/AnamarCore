package com.anamar.core.ui

import android.Manifest
import android.app.AppOpsManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.os.Process
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DoNotDisturbOn
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.QueryStats
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.anamar.core.R
import com.anamar.core.engine.ShizukuEngine
import com.anamar.core.engine.ShizukuStatus
import com.anamar.core.ui.theme.AmberWarn
import com.anamar.core.ui.theme.BgObsidian
import com.anamar.core.ui.theme.BorderSubtle
import com.anamar.core.ui.theme.CyanNeon
import com.anamar.core.ui.theme.GreenReady
import com.anamar.core.ui.theme.PurpleNeon
import com.anamar.core.ui.theme.SurfaceCard
import com.anamar.core.ui.theme.SurfaceElevated
import com.anamar.core.ui.theme.TextPrimary
import com.anamar.core.ui.theme.TextSecondary
import kotlinx.coroutines.delay

fun isIgnoringBatteryOptimizations(context: Context): Boolean {
    val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
    return pm.isIgnoringBatteryOptimizations(context.packageName)
}

fun requestUnrestrictedBattery(context: Context) {
    try {
        context.startActivity(
            Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        )
    } catch (_: Exception) {
        try {
            context.startActivity(
                Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        } catch (_: Exception) {
        }
    }
}

fun areCorePermissionsGranted(context: Context): Boolean {
    val hasBattery = isIgnoringBatteryOptimizations(context)
    val hasOverlay = Settings.canDrawOverlays(context)
    val hasUsage = hasUsageStatsPermissionCheck(context)
    val hasWrite = Settings.System.canWrite(context)
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    val hasDnd = nm.isNotificationPolicyAccessGranted
    val hasNotif = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
    } else true
    return hasBattery && hasOverlay && hasUsage && hasWrite && hasDnd && hasNotif
}

fun hasUsageStatsPermissionCheck(context: Context): Boolean {
    val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
    @Suppress("DEPRECATION")
    val mode = appOps.checkOpNoThrow(
        AppOpsManager.OPSTR_GET_USAGE_STATS,
        Process.myUid(),
        context.packageName
    )
    return mode == AppOpsManager.MODE_ALLOWED
}

@Composable
fun PermissionsSetupScreen(
    onContinue: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val shizukuStatus by ShizukuEngine.status.collectAsState()

    var refreshTick by remember { mutableIntStateOf(0) }
    var visible by remember { mutableStateOf(false) }
    var showShizukuGuide by remember { mutableStateOf(false) }

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { refreshTick++ }

    // Refresh permission statuses whenever returning from Android Settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                ShizukuEngine.refreshStatus()
                refreshTick++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        delay(80)
        visible = true
        // Prompt runtime notification permission automatically on Android 13+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // Recompute states whenever refreshTick changes
    val hasNotif = remember(refreshTick) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        } else true
    }
    val hasBattery = remember(refreshTick) { isIgnoringBatteryOptimizations(context) }
    val hasOverlay = remember(refreshTick) { Settings.canDrawOverlays(context) }
    val hasUsage = remember(refreshTick) { hasUsageStatsPermissionCheck(context) }
    val hasWrite = remember(refreshTick) { Settings.System.canWrite(context) }
    val hasDnd = remember(refreshTick) {
        (context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
            .isNotificationPolicyAccessGranted
    }
    val hasShizuku = shizukuStatus == ShizukuStatus.READY

    val grantedCount = listOf(hasBattery, hasNotif, hasOverlay, hasUsage, hasWrite, hasDnd).count { it }

    fun grantNext() {
        when {
            !hasBattery -> requestUnrestrictedBattery(context)
            !hasNotif && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> {
                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
            !hasOverlay -> {
                context.startActivity(
                    Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}"))
                )
            }
            !hasUsage -> {
                context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
            }
            !hasWrite -> {
                context.startActivity(
                    Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:${context.packageName}"))
                )
            }
            !hasDnd -> {
                context.startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
            }
            !hasShizuku -> {
                ShizukuEngine.refreshStatus()
                if (ShizukuEngine.status.value == ShizukuStatus.NO_PERMISSION) {
                    ShizukuEngine.requestPermission()
                } else {
                    showShizukuGuide = true
                }
            }
            else -> onContinue()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgObsidian)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(10.dp))
        Image(
            painter = painterResource(id = R.drawable.logo_anamar_circle),
            contentDescription = "Anamar Core",
            modifier = Modifier
                .size(68.dp)
                .clip(CircleShape)
                .border(1.5.dp, Brush.linearGradient(listOf(CyanNeon, PurpleNeon)), CircleShape)
        )
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "Permissions Setup",
            color = TextPrimary,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "App permissions: $grantedCount / 6 — allow unrestricted battery so Android does not kill Anamar Core overlays or Footstep Boost mid-game.",
            color = TextSecondary,
            fontSize = 13.sp
        )

        Spacer(modifier = Modifier.height(10.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
                .background(SurfaceElevated)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth((grantedCount / 6f).coerceIn(0f, 1f))
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(CyanNeon)
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(400)) + slideInVertically(tween(400)) { it / 5 }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    SetupPermissionCard(
                        icon = Icons.Default.Settings,
                        title = "Allow Restricted Settings (APK)",
                        subtitle = if (hasUsage) "Allowed (verified via Usage Access)" else "Tap first: App Info → ⋮ (top right) → Allow restricted settings",
                        granted = hasUsage,
                        onClick = { openAppInfoForRestrictedSettings(context) }
                    )
                }
                SetupPermissionCard(
                    icon = Icons.Default.BatteryChargingFull,
                    title = "Unrestricted battery",
                    subtitle = "Keeps HUD, Panel & Footstep Boost running freely",
                    granted = hasBattery,
                    onClick = { requestUnrestrictedBattery(context) }
                )
                SetupPermissionCard(
                    icon = Icons.Default.Notifications,
                    title = "Notifications",
                    subtitle = "Keeps the HUD & Screen Recorder active",
                    granted = hasNotif,
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }
                )
                SetupPermissionCard(
                    icon = Icons.Default.Layers,
                    title = "Display Over Other Apps",
                    subtitle = "Draws FPS HUD, Crosshair & In-Game Panel",
                    granted = hasOverlay,
                    onClick = {
                        context.startActivity(
                            Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}"))
                        )
                    }
                )
                SetupPermissionCard(
                    icon = Icons.Default.QueryStats,
                    title = "Usage Access",
                    subtitle = "Detects when a game is running",
                    granted = hasUsage,
                    onClick = { context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) }
                )
                SetupPermissionCard(
                    icon = Icons.Default.Settings,
                    title = "Modify System Settings",
                    subtitle = "Brightness, rotation lock & animation speed",
                    granted = hasWrite,
                    onClick = {
                        context.startActivity(
                            Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:${context.packageName}"))
                        )
                    }
                )
                SetupPermissionCard(
                    icon = Icons.Default.DoNotDisturbOn,
                    title = "Do Not Disturb Access",
                    subtitle = "Quick DND toggle inside In-Game Panel",
                    granted = hasDnd,
                    onClick = { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)) }
                )
                SetupPermissionCard(
                    icon = Icons.Default.Security,
                    title = "Shizuku (Advanced Tweaks)",
                    subtitle = when (shizukuStatus) {
                        ShizukuStatus.READY -> "Connected • Downscale, FPS Cap & Light Texture active"
                        ShizukuStatus.NO_PERMISSION -> "Tap to grant Shizuku permission"
                        ShizukuStatus.NOT_RUNNING -> "Tap for device-specific Shizuku setup guide"
                    },
                    granted = hasShizuku,
                    onClick = {
                        ShizukuEngine.refreshStatus()
                        if (ShizukuEngine.status.value == ShizukuStatus.NO_PERMISSION) {
                            ShizukuEngine.requestPermission()
                        } else {
                            showShizukuGuide = true
                        }
                    }
                )
            }
        }

        if (showShizukuGuide) {
            ShizukuSetupGuideDialog(
                shizukuStatus = shizukuStatus,
                onDismiss = { showShizukuGuide = false }
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = { grantNext() },
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(containerColor = CyanNeon, contentColor = Color(0xFF041016))
        ) {
            Text(
                text = if (grantedCount >= 6) "Launch Anamar Core" else "Grant Next Permission",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        TextButton(onClick = onContinue) {
            Text(
                text = if (grantedCount >= 5) "Continue to App" else "Skip for now",
                color = TextSecondary,
                fontSize = 13.sp
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun SetupPermissionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    granted: Boolean,
    onClick: () -> Unit
) {
    val borderColor by animateColorAsState(
        targetValue = if (granted) GreenReady.copy(alpha = 0.55f) else BorderSubtle,
        animationSpec = tween(300),
        label = "perm_border"
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(SurfaceCard)
            .border(1.dp, borderColor, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(if (granted) GreenReady.copy(alpha = 0.14f) else SurfaceElevated),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (granted) Icons.Default.CheckCircle else icon,
                contentDescription = null,
                tint = if (granted) GreenReady else CyanNeon,
                modifier = Modifier.size(21.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = TextSecondary, fontSize = 11.sp)
        }
        Text(
            text = if (granted) "Ready" else "Grant",
            color = if (granted) GreenReady else AmberWarn,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
