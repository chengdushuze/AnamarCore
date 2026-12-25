package com.anamar.core.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.anamar.core.engine.ShizukuEngine
import com.anamar.core.engine.ShizukuStatus
import com.anamar.core.ui.theme.AmberWarn
import com.anamar.core.ui.theme.BgObsidian
import com.anamar.core.ui.theme.BorderSubtle
import com.anamar.core.ui.theme.CyanNeon
import com.anamar.core.ui.theme.GreenReady
import com.anamar.core.ui.theme.SurfaceCard
import com.anamar.core.ui.theme.SurfaceElevated
import com.anamar.core.ui.theme.TextPrimary
import com.anamar.core.ui.theme.TextSecondary

@Composable
fun ActivateTweaksScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val shizukuStatus by ShizukuEngine.status.collectAsState()
    var refreshTick by remember { mutableIntStateOf(0) }
    var useComputerMethod by remember { mutableStateOf(false) }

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

    val installed = remember(refreshTick) { isShizukuInstalled(context) }
    val running = shizukuStatus != ShizukuStatus.NOT_RUNNING
    val granted = shizukuStatus == ShizukuStatus.READY

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgObsidian)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp)
    ) {
        // Header
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
            }
            Text(
                text = "Activate tweaks",
                color = TextPrimary,
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Status Banner
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(SurfaceCard)
                .border(1.dp, if (granted) GreenReady.copy(alpha = 0.55f) else BorderSubtle, RoundedCornerShape(16.dp))
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (granted) Icons.Default.CheckCircle else Icons.Default.Warning,
                contentDescription = null,
                tint = if (granted) GreenReady else AmberWarn,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = if (granted) "System tweaks are active and ready!" else "System tweaks are not active yet.",
                color = if (granted) GreenReady else TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
        }

        Spacer(modifier = Modifier.height(20.dp))
        Text("Method", color = TextSecondary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        Spacer(modifier = Modifier.height(8.dp))

        // Method Selector Card
        TweakCardContainer {
            MethodRow(
                title = "This phone",
                subtitle = "No computer needed",
                selected = !useComputerMethod,
                onClick = { useComputerMethod = false }
            )
            MethodRow(
                title = "Computer",
                subtitle = "With a USB cable",
                selected = useComputerMethod,
                onClick = { useComputerMethod = true }
            )
        }

        Spacer(modifier = Modifier.height(20.dp))
        Text("Steps", color = TextSecondary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        Spacer(modifier = Modifier.height(8.dp))

        // Numbered Steps Card
        TweakCardContainer {
            ActivateStepRow(
                number = 1,
                title = "Install Shizuku",
                subtitle = if (installed) "Installed on this device" else "Free on Play Store",
                done = installed
            )
            if (!useComputerMethod) {
                ActivateStepRow(
                    number = 2,
                    title = "Start via Wireless debugging",
                    subtitle = if (running) "Shizuku service is running" else "Open Shizuku and follow its pairing steps",
                    done = running
                )
            } else {
                val adbCmd = "adb shell sh /sdcard/Android/data/moe.shizuku.privileged.api/start.sh"
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("Shizuku ADB Command", adbCmd))
                            Toast.makeText(context, "ADB command copied!", Toast.LENGTH_SHORT).show()
                        }
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        StepNumberBadge(number = 2, done = running)
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Start with USB ADB", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                            Text("Tap to copy the ADB command", color = CyanNeon, fontSize = 12.sp)
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = adbCmd,
                        color = TextSecondary,
                        fontSize = 11.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(SurfaceElevated)
                            .padding(10.dp)
                    )
                }
            }
            ActivateStepRow(
                number = 3,
                title = "Allow Anamar Core",
                subtitle = if (granted) "Permission granted" else "Only used when you change a tweak",
                done = granted
            )
        }

        Spacer(modifier = Modifier.height(22.dp))

        // Smart Primary Action Button
        val buttonLabel = when {
            !installed -> "Get Shizuku"
            !running -> "Open Shizuku"
            !granted -> "Allow Anamar Core"
            else -> "Done"
        }

        Button(
            onClick = {
                when {
                    !installed -> {
                        try {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$SHIZUKU_PKG")).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                            )
                        } catch (_: Exception) {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse("https://shizuku.rikka.app/")).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                            )
                        }
                    }
                    !running -> openShizukuApp(context)
                    !granted -> ShizukuEngine.requestPermission()
                    else -> onBack()
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = if (granted) CyanNeon else Color(0xFFE5E7EB),
                contentColor = Color(0xFF0A0D12)
            )
        ) {
            Text(buttonLabel, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        }

        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "Shizuku usually stops after the phone restarts. Start it again when that happens.",
            color = TextSecondary,
            fontSize = 12.sp,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        Spacer(modifier = Modifier.height(110.dp))
    }
}

@Composable
private fun MethodRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, color = TextSecondary, fontSize = 12.sp)
        }
        RadioButton(
            selected = selected,
            onClick = onClick,
            colors = RadioButtonDefaults.colors(selectedColor = CyanNeon)
        )
    }
}

@Composable
private fun ActivateStepRow(
    number: Int,
    title: String,
    subtitle: String,
    done: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        StepNumberBadge(number = number, done = done)
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, color = if (done) GreenReady else TextSecondary, fontSize = 12.sp)
        }
    }
}

@Composable
private fun StepNumberBadge(number: Int, done: Boolean) {
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(if (done) GreenReady.copy(alpha = 0.2f) else SurfaceElevated)
            .border(1.dp, if (done) GreenReady else BorderSubtle, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (done) {
            Icon(Icons.Default.Check, contentDescription = null, tint = GreenReady, modifier = Modifier.size(16.dp))
        } else {
            Text(number.toString(), color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShizukuRequiredBottomSheet(
    featureTitle: String = "System tweaks",
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val shizukuStatus by ShizukuEngine.status.collectAsState()
    val installed = isShizukuInstalled(context)
    val running = shizukuStatus != ShizukuStatus.NOT_RUNNING
    val granted = shizukuStatus == ShizukuStatus.READY

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SurfaceCard
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(SurfaceElevated),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Extension, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(24.dp))
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(featureTitle, color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text("Shizuku", color = TextSecondary, fontSize = 13.sp)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                "Install Shizuku first, then start it via Wireless debugging.",
                color = TextSecondary,
                fontSize = 13.sp
            )
            Spacer(modifier = Modifier.height(14.dp))

            TweakCardContainer {
                ActivateStepRow(1, "Install Shizuku", "Free on Play Store", installed)
                ActivateStepRow(2, "Start via Wireless debugging", "No PC or root required on Android 11+", running)
                ActivateStepRow(3, "Allow Anamar Core", "Only used when you change a tweak", granted)
            }

            Spacer(modifier = Modifier.height(18.dp))

            val btnLabel = when {
                !installed -> "Get Shizuku"
                !running -> "Open Shizuku"
                !granted -> "Allow Anamar Core"
                else -> "Done"
            }
            Button(
                onClick = {
                    when {
                        !installed -> {
                            try {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$SHIZUKU_PKG")).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                )
                            } catch (_: Exception) {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse("https://shizuku.rikka.app/")).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                )
                            }
                        }
                        !running -> openShizukuApp(context)
                        !granted -> ShizukuEngine.requestPermission()
                        else -> onDismiss()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFE5E7EB),
                    contentColor = Color(0xFF0A0D12)
                )
            ) {
                Text(btnLabel, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}
