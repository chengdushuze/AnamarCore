package com.anamar.core.ui

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.anamar.core.engine.ShizukuEngine
import com.anamar.core.engine.ShizukuStatus
import com.anamar.core.ui.theme.AmberWarn
import com.anamar.core.ui.theme.BorderSubtle
import com.anamar.core.ui.theme.CyanNeon
import com.anamar.core.ui.theme.GreenReady
import com.anamar.core.ui.theme.PurpleNeon
import com.anamar.core.ui.theme.SurfaceCard
import com.anamar.core.ui.theme.SurfaceElevated
import com.anamar.core.ui.theme.TextPrimary
import com.anamar.core.ui.theme.TextSecondary

const val SHIZUKU_PKG = "moe.shizuku.privileged.api"

fun isShizukuInstalled(context: Context): Boolean {
    return try {
        context.packageManager.getPackageInfo(SHIZUKU_PKG, 0)
        true
    } catch (_: PackageManager.NameNotFoundException) {
        false
    }
}

fun isDeveloperOptionsEnabled(context: Context): Boolean {
    return try {
        Settings.Global.getInt(
            context.contentResolver,
            Settings.Global.DEVELOPMENT_SETTINGS_ENABLED,
            0
        ) == 1
    } catch (_: Exception) {
        false
    }
}

fun openShizukuApp(context: Context) {
    // 1. Standard launch intent
    try {
        val intent = context.packageManager.getLaunchIntentForPackage(SHIZUKU_PKG)
        if (intent != null) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            return
        }
    } catch (_: Exception) {
    }
    // 2. Explicit MainActivity fallback (handles Android 11+ OEM launcher quirks)
    try {
        val explicit = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
            component = ComponentName(SHIZUKU_PKG, "moe.shizuku.manager.MainActivity")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(explicit)
        return
    } catch (_: Exception) {
    }
    // 3. Play Store or official download page
    try {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$SHIZUKU_PKG")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        )
    } catch (_: Exception) {
        try {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse("https://shizuku.rikka.app/")).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        } catch (_: Exception) {
            Toast.makeText(context, "Please install Shizuku from Play Store", Toast.LENGTH_SHORT).show()
        }
    }
}

fun openAppInfoForRestrictedSettings(context: Context) {
    try {
        context.startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        )
    } catch (_: Exception) {
        Toast.makeText(context, "Open Settings → Apps → Anamar Core", Toast.LENGTH_SHORT).show()
    }
}

fun getOemDeveloperPath(): Pair<String, String> {
    val mfr = Build.MANUFACTURER.lowercase()
    return when {
        mfr.contains("samsung") -> "Samsung (One UI)" to
            "Settings → About phone → Software information → Tap Build number 7×"
        mfr.contains("xiaomi") || mfr.contains("redmi") || mfr.contains("poco") -> "Xiaomi / Redmi / POCO" to
            "Settings → About phone → Tap OS/MIUI version 7× (also turn on USB debugging (Security settings))"
        mfr.contains("oppo") || mfr.contains("realme") || mfr.contains("oneplus") -> "OPPO / Realme / OnePlus" to
            "Settings → About device → Version → Tap Build number 7×"
        mfr.contains("vivo") || mfr.contains("iqoo") -> "Vivo / iQOO" to
            "Settings → About phone → Software information → Tap Build number 7×"
        mfr.contains("huawei") || mfr.contains("honor") -> "Huawei / Honor" to
            "Settings → About phone → Tap Build number 7×"
        else -> Build.MANUFACTURER.replaceFirstChar { it.uppercase() } to
            "Settings → About phone → Tap Build number 7×"
    }
}

@Composable
fun ShizukuSetupGuideDialog(
    shizukuStatus: ShizukuStatus,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val installed = isShizukuInstalled(context)
    val devEnabled = isDeveloperOptionsEnabled(context)
    val (oemName, oemPath) = getOemDeveloperPath()
    val isAndroid11Plus = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(SurfaceCard)
                .border(
                    1.2.dp,
                    Brush.linearGradient(listOf(CyanNeon.copy(alpha = 0.7f), PurpleNeon.copy(alpha = 0.6f))),
                    RoundedCornerShape(24.dp)
                )
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Security, contentDescription = null, tint = CyanNeon, modifier = Modifier.size(24.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text("Shizuku Setup Guide", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text("$oemName • Android ${Build.VERSION.RELEASE}", color = TextSecondary, fontSize = 12.sp)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Live Checklist
            GuideCheckRow("Shizuku App Installed", installed)
            GuideCheckRow("Developer Options Enabled", devEnabled)
            GuideCheckRow("Shizuku Service Running", shizukuStatus != ShizukuStatus.NOT_RUNNING)
            GuideCheckRow("Permission Granted to Anamar Core", shizukuStatus == ShizukuStatus.READY)

            Spacer(modifier = Modifier.height(14.dp))

            // Device-specific instructions
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(SurfaceElevated)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "Steps for your $oemName device:",
                    color = CyanNeon,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                Text("1. $oemPath", color = TextPrimary, fontSize = 12.sp)
                if (isAndroid11Plus) {
                    Text(
                        "2. Open Developer Options → turn ON Wireless debugging (connect to Wi-Fi).",
                        color = TextPrimary,
                        fontSize = 12.sp
                    )
                    Text(
                        "3. Open Shizuku → tap Pairing → go back to Wireless debugging → tap 'Pair device with pairing code' and enter the 6-digit code in Shizuku's notification.",
                        color = TextPrimary,
                        fontSize = 12.sp
                    )
                    Text(
                        "4. In Shizuku, tap Start. Then return here and tap 'Grant Permission'.",
                        color = TextPrimary,
                        fontSize = 12.sp
                    )
                } else {
                    Text(
                        "2. On Android ${Build.VERSION.RELEASE} (<11), connect your phone to a PC via USB, enable USB Debugging, and run Shizuku's ADB start command.",
                        color = TextPrimary,
                        fontSize = 12.sp
                    )
                    Text(
                        "3. Return here and tap 'Grant Permission'.",
                        color = TextPrimary,
                        fontSize = 12.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (shizukuStatus == ShizukuStatus.NO_PERMISSION) {
                Button(
                    onClick = {
                        ShizukuEngine.requestPermission()
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth().height(46.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = CyanNeon, contentColor = Color(0xFF041016))
                ) {
                    Text("Grant Shizuku Permission", fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            Button(
                onClick = { openShizukuApp(context) },
                modifier = Modifier.fillMaxWidth().height(44.dp),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (installed) PurpleNeon else CyanNeon,
                    contentColor = if (installed) Color.White else Color(0xFF041016)
                )
            ) {
                Text(if (installed) "Open Shizuku App" else "Install Shizuku", fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedButton(
                onClick = {
                    try {
                        context.startActivity(
                            Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                        )
                    } catch (_: Exception) {
                        context.startActivity(Intent(Settings.ACTION_DEVICE_INFO_SETTINGS))
                    }
                },
                modifier = Modifier.fillMaxWidth().height(44.dp),
                shape = CircleShape
            ) {
                Text(
                    if (devEnabled) "Open Developer Options" else "Open About Phone",
                    color = TextPrimary,
                    fontSize = 13.sp
                )
            }

            TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) {
                Text("Close", color = TextSecondary)
            }
        }
    }
}

@Composable
private fun GuideCheckRow(label: String, ok: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (ok) Icons.Default.CheckCircle else Icons.Default.Warning,
            contentDescription = null,
            tint = if (ok) GreenReady else AmberWarn,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(label, color = if (ok) TextPrimary else TextSecondary, fontSize = 12.sp)
    }
}
