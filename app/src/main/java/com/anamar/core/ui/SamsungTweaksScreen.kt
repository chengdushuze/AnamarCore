package com.anamar.core.ui

import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.anamar.core.data.PrefsRepository
import com.anamar.core.data.TweaksState
import com.anamar.core.engine.ShizukuEngine
import com.anamar.core.ui.theme.AmberWarn
import com.anamar.core.ui.theme.BgObsidian
import com.anamar.core.ui.theme.BorderSubtle
import com.anamar.core.ui.theme.CyanNeon
import com.anamar.core.ui.theme.SurfaceCard
import com.anamar.core.ui.theme.TextPrimary
import com.anamar.core.ui.theme.TextSecondary
import kotlinx.coroutines.launch

@Composable
fun SamsungTweaksScreen(
    prefs: PrefsRepository,
    onStateChanged: (TweaksState) -> Unit,
    onRequireShizuku: (String) -> Boolean,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var state by remember { mutableStateOf(prefs.getTweaksState()) }
    val isSamsung = remember {
        Build.MANUFACTURER.contains("samsung", ignoreCase = true) ||
            Build.BRAND.contains("samsung", ignoreCase = true)
    }

    fun update(next: TweaksState) {
        state = next
        prefs.saveTweaksState(next)
        onStateChanged(next)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgObsidian)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp)
    ) {
        Spacer(modifier = Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
            }
            Text("Samsung One UI", color = TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.height(10.dp))

        if (!isSamsung) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(SurfaceCard)
                    .border(1.dp, AmberWarn.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Info, contentDescription = null, tint = AmberWarn, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    "Detected ${Build.MANUFACTURER} ${Build.MODEL}. These package tweaks are tailored for Samsung Galaxy One UI devices and may have no effect here.",
                    color = TextSecondary,
                    fontSize = 12.sp
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
        }

        // One UI Max Boost Hero Action
        Button(
            onClick = {
                if (!onRequireShizuku("Samsung Max Boost")) return@Button
                scope.launch {
                    val res = ShizukuEngine.samsungMaxBoost()
                    update(state.copy(fixedPerfMode = true, thermalOverride = true, disableWindowBlurs = true, focusModeHeadsUpOff = true))
                    Toast.makeText(context, res.userMessage, Toast.LENGTH_SHORT).show()
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(containerColor = CyanNeon, contentColor = Color(0xFF041016))
        ) {
            Icon(Icons.Default.Bolt, contentDescription = null, modifier = Modifier.size(19.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("One UI Max Boost", fontSize = 15.sp, fontWeight = FontWeight.Bold)
        }

        Spacer(modifier = Modifier.height(18.dp))
        Text("Game & Memory Services", color = TextSecondary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        Spacer(modifier = Modifier.height(8.dp))

        TweakCardContainer {
            TweakSwitchRow(
                icon = Icons.Default.SportsEsports,
                title = "Disable GOS",
                subtitle = "Disables com.samsung.android.game.gos",
                checked = state.samsungGosDisabled,
                requiresShizuku = true,
                onCheckedChange = { disable ->
                    if (!onRequireShizuku("Disable GOS")) return@TweakSwitchRow
                    scope.launch {
                        val res = ShizukuEngine.samsungSetGosDisabled(disable)
                        if (res.ok) update(state.copy(samsungGosDisabled = disable))
                        Toast.makeText(context, res.userMessage, Toast.LENGTH_SHORT).show()
                    }
                }
            )
            TweakSwitchRow(
                icon = Icons.Default.Memory,
                title = "Disable RAM Plus",
                subtitle = "Sets ram_expand_size to 0 (reboot)",
                checked = state.samsungRamPlusOff,
                requiresShizuku = true,
                onCheckedChange = { disable ->
                    if (!onRequireShizuku("Disable RAM Plus")) return@TweakSwitchRow
                    scope.launch {
                        val res = ShizukuEngine.samsungDisableRamPlus(disable)
                        if (res.ok) update(state.copy(samsungRamPlusOff = disable))
                        Toast.makeText(context, res.userMessage, Toast.LENGTH_SHORT).show()
                    }
                }
            )
        }

        Spacer(modifier = Modifier.height(18.dp))
        Text("Background Daemons & Bloat", color = TextSecondary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        Spacer(modifier = Modifier.height(8.dp))

        TweakCardContainer {
            TweakSwitchRow(
                icon = Icons.Default.VisibilityOff,
                title = "Freeze Logging Daemons",
                subtitle = "diagmonagent, dqagent, soagent",
                checked = state.samsungLoggingFrozen,
                requiresShizuku = true,
                onCheckedChange = { freeze ->
                    if (!onRequireShizuku("Freeze Logging Daemons")) return@TweakSwitchRow
                    scope.launch {
                        val res = ShizukuEngine.samsungFreezeLogging(freeze)
                        if (res.ok) update(state.copy(samsungLoggingFrozen = freeze))
                        Toast.makeText(context, res.userMessage, Toast.LENGTH_SHORT).show()
                    }
                }
            )
            TweakSwitchRow(
                icon = Icons.Default.Security,
                title = "Freeze Device Security",
                subtitle = "Stops background security scanner",
                checked = state.samsungSecurityFrozen,
                requiresShizuku = true,
                onCheckedChange = { freeze ->
                    if (!onRequireShizuku("Freeze Device Security")) return@TweakSwitchRow
                    scope.launch {
                        val res = ShizukuEngine.samsungFreezeSecurity(freeze)
                        if (res.ok) update(state.copy(samsungSecurityFrozen = freeze))
                        Toast.makeText(context, res.userMessage, Toast.LENGTH_SHORT).show()
                    }
                }
            )
            TweakSwitchRow(
                icon = Icons.Default.CleaningServices,
                title = "Freeze Samsung Bloatware",
                subtitle = "Bixby, Tips, Game Home, AR Zone",
                checked = state.samsungBloatFrozen,
                requiresShizuku = true,
                onCheckedChange = { freeze ->
                    if (!onRequireShizuku("Freeze Samsung Bloatware")) return@TweakSwitchRow
                    scope.launch {
                        val res = ShizukuEngine.samsungFreezeBloatware(freeze)
                        if (res.ok) update(state.copy(samsungBloatFrozen = freeze))
                        Toast.makeText(context, res.userMessage, Toast.LENGTH_SHORT).show()
                    }
                }
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        OutlinedButton(
            onClick = {
                if (!onRequireShizuku("Restore Samsung Defaults")) return@OutlinedButton
                scope.launch {
                    val res = ShizukuEngine.samsungRestoreDefaults()
                    update(
                        state.copy(
                            samsungGosDisabled = false,
                            samsungRamPlusOff = false,
                            samsungLoggingFrozen = false,
                            samsungSecurityFrozen = false,
                            samsungBloatFrozen = false,
                            fixedPerfMode = false,
                            thermalOverride = false,
                            focusModeHeadsUpOff = false,
                            disableWindowBlurs = false
                        )
                    )
                    Toast.makeText(context, res.userMessage, Toast.LENGTH_SHORT).show()
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = CircleShape
        ) {
            Icon(Icons.Default.Restore, contentDescription = null, tint = CyanNeon, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Restore All Samsung Defaults", color = CyanNeon, fontWeight = FontWeight.SemiBold)
        }

        Spacer(modifier = Modifier.height(110.dp))
    }
}
