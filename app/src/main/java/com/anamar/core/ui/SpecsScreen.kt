package com.anamar.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anamar.core.data.PrefsRepository
import com.anamar.core.engine.DeviceSpecsReader
import com.anamar.core.engine.FpsSamplingEngine
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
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

@Composable
fun SpecsScreen() {
    val s = appStrings()
    val context = LocalContext.current
    var refreshTick by remember { mutableIntStateOf(0) }
    val specs = remember(refreshTick) { DeviceSpecsReader.read(context) }

    val verdictColor = when (specs.verdictLevel) {
        2 -> GreenReady
        1 -> AmberWarn
        else -> Color(0xFFEF4444)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgObsidian)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp)
    ) {
        Spacer(modifier = Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(s.specsTitle, color = TextPrimary, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Text("${specs.manufacturer} ${specs.model}", color = TextSecondary, fontSize = 13.sp)
            }
            IconButton(
                onClick = { refreshTick++ },
                modifier = Modifier
                    .clip(CircleShape)
                    .background(SurfaceCard)
                    .border(1.dp, BorderSubtle, CircleShape)
            ) {
                Icon(Icons.Default.Refresh, contentDescription = "Refresh specs", tint = CyanNeon)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Compatibility Verdict Hero Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(SurfaceCard)
                .border(
                    width = 1.4.dp,
                    brush = Brush.horizontalGradient(listOf(verdictColor, CyanNeon.copy(alpha = 0.6f))),
                    shape = RoundedCornerShape(22.dp)
                )
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(verdictColor.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = when (specs.verdictLevel) {
                            2 -> Icons.Default.Verified
                            1 -> Icons.Default.Warning
                            else -> Icons.Default.ErrorOutline
                        },
                        contentDescription = null,
                        tint = verdictColor,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = specs.verdictTitle,
                        color = verdictColor,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = specs.verdictSubtitle,
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            specs.featureChecks.forEach { item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (item.supported) Icons.Default.CheckCircle else Icons.Default.Warning,
                        contentDescription = null,
                        tint = if (item.supported) GreenReady else AmberWarn,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.feature, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        Text(item.detail, color = TextSecondary, fontSize = 11.sp)
                    }
                    Text(
                        text = if (item.supported) "YES" else "NO",
                        color = if (item.supported) GreenReady else AmberWarn,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Quick Stats Strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MiniStatCard("RAM", specs.ramTotalGb, Modifier.weight(1f))
            MiniStatCard("Refresh", "${specs.maxRefreshHz} Hz", Modifier.weight(1f))
            MiniStatCard("Temp", "${"%.1f".format(specs.batteryTempC)}°C", Modifier.weight(1f))
        }

        Spacer(modifier = Modifier.height(18.dp))
        SpecSectionHeader(Icons.Default.Memory, "Processor & Chipset")
        TweakCardContainer {
            SpecRow("SoC / Chipset", specs.socName)
            SpecRow("CPU Cores", "${specs.cpuCores} cores")
            SpecRow("Max Frequency", specs.maxCpuFreqLabel)
            SpecRow("Architecture", if (specs.is64Bit) "64-bit" else "32-bit")
            SpecRow("Supported ABIs", specs.abis)
            SpecRow("Hardware / Board", "${specs.hardware} / ${specs.board}")
        }

        Spacer(modifier = Modifier.height(16.dp))
        SpecSectionHeader(Icons.Default.PhoneAndroid, "Display & Graphics")
        TweakCardContainer {
            SpecRow("Resolution", specs.resolutionPx)
            SpecRow("Density", "${specs.densityDpi} dpi")
            SpecRow("Smallest Width", "${specs.smallestWidthDp} dp")
            SpecRow("Current Refresh Rate", "${specs.currentRefreshHz} Hz")
            SpecRow("Supported Rates", specs.supportedRatesLabel)
            SpecRow("OpenGL ES", specs.glEsVersion)
            SpecRow("Vulkan API", if (specs.hasVulkan) "Supported" else "Not Supported")
        }

        Spacer(modifier = Modifier.height(16.dp))
        SpecSectionHeader(Icons.Default.Storage, "Memory & Storage")
        TweakCardContainer {
            SpecRow("RAM Used / Total", "${specs.ramUsedGb} / ${specs.ramTotalGb}")
            SpecRow("Storage Free / Total", "${specs.storageFreeGb} / ${specs.storageTotalGb}")
        }

        Spacer(modifier = Modifier.height(16.dp))
        SpecSectionHeader(Icons.Default.BatteryChargingFull, "Battery & Thermal")
        TweakCardContainer {
            SpecRow("Level", "${specs.batteryLevel}%")
            SpecRow("Temperature", "${"%.1f".format(specs.batteryTempC)}°C")
            SpecRow("Status", specs.batteryStatus)
            SpecRow("Health", specs.batteryHealth)
            SpecRow("Voltage", "${specs.batteryVoltageMv} mV")
            SpecRow("Technology", specs.batteryTech)
        }

        Spacer(modifier = Modifier.height(16.dp))
        SpecSectionHeader(Icons.Default.Sensors, "OS & Hardware Sensors")
        TweakCardContainer {
            SpecRow("Brand / Device", "${specs.brand} / ${specs.device}")
            SpecRow("Android Version", "Android ${specs.androidVersion} (API ${specs.sdkInt})")
            SpecRow("Security Patch", specs.securityPatch)
            SpecRow("Build Display", specs.buildDisplay)
            SpecRow("Total Sensors", "${specs.sensorCount} detected")
            SpecRow("Gyroscope", if (specs.hasGyroscope) "Present" else "Not found")
            SpecRow("Accelerometer", if (specs.hasAccelerometer) "Present" else "Not found")
            SpecRow("Magnetometer", if (specs.hasMagnetometer) "Present" else "Not found")
        }

        Spacer(modifier = Modifier.height(16.dp))
        SpecSectionHeader(Icons.Default.Memory, "FPS Session Stats & History")
        val prefs = remember { PrefsRepository(context) }
        val summaries = remember(refreshTick) { prefs.getSessionSummaries() }
        val fpsHist = remember(refreshTick) { FpsSamplingEngine.getFpsHistory() }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(SurfaceCard)
                .border(1.dp, BorderSubtle, RoundedCornerShape(18.dp))
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Live Avg: ${FpsSamplingEngine.averageFps().let { if (it > 0) "$it FPS" else "--" }}", color = CyanNeon, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text("1% Low: ${FpsSamplingEngine.low1PercentFps().let { if (it > 0) "$it FPS" else "--" }}", color = AmberWarn, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            if (fpsHist.size >= 2) {
                Spacer(modifier = Modifier.height(8.dp))
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                ) {
                    val maxV = (fpsHist.maxOrNull() ?: 60).coerceAtLeast(60).toFloat()
                    val stepX = size.width / (fpsHist.size - 1).toFloat()
                    val path = Path()
                    fpsHist.forEachIndexed { idx, v ->
                        val x = idx * stepX
                        val y = size.height - 4f - ((v / maxV).coerceIn(0f, 1f) * (size.height - 8f))
                        if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    drawLine(Color.White.copy(alpha = 0.1f), Offset(0f, size.height / 2f), Offset(size.width, size.height / 2f), 1f)
                    drawPath(path, CyanNeon, style = Stroke(width = 3f, cap = StrokeCap.Round))
                }
            }
            if (summaries.isEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text("No game sessions recorded yet. Launch a game with the overlay active to record Avg FPS & 1% Low.", color = TextSecondary, fontSize = 12.sp)
            } else {
                Spacer(modifier = Modifier.height(8.dp))
                summaries.take(5).forEach { sItem ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 5.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(sItem.gameName, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Text("${sItem.durationSec}s • Peak ${"%.0f".format(sItem.peakCpuTempC)}°C", color = TextSecondary, fontSize = 11.sp)
                        }
                        Text("${sItem.avgFps} avg / ${sItem.low1PercentFps} 1%", color = GreenReady, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(110.dp))
    }
}

@Composable
private fun MiniStatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(SurfaceCard)
            .border(1.dp, BorderSubtle, RoundedCornerShape(16.dp))
            .padding(vertical = 12.dp, horizontal = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, color = TextSecondary, fontSize = 11.sp)
        Spacer(modifier = Modifier.height(4.dp))
        Text(value, color = CyanNeon, fontSize = 15.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun SpecSectionHeader(icon: ImageVector, title: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(bottom = 8.dp)
    ) {
        Icon(icon, contentDescription = null, tint = PurpleNeon, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(title, color = TextSecondary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun SpecRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 11.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = TextSecondary, fontSize = 13.sp, modifier = Modifier.weight(0.45f))
        Text(
            value,
            color = TextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(0.55f)
        )
    }
}
