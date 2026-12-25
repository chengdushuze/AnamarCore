package com.anamar.core.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anamar.core.data.PanelStyle
import com.anamar.core.data.TweaksState
import com.anamar.core.ui.theme.BgObsidian
import com.anamar.core.ui.theme.BorderSubtle
import com.anamar.core.ui.theme.CyanNeon
import com.anamar.core.ui.theme.SurfaceCard
import com.anamar.core.ui.theme.SurfaceElevated
import com.anamar.core.ui.theme.TextPrimary
import com.anamar.core.ui.theme.TextSecondary

@Composable
fun InGamePanelSettingsScreen(
    state: TweaksState,
    onUpdate: (TweaksState) -> Unit,
    onBack: () -> Unit
) {
    val c1 by animateColorAsState(Color(state.panelColor1Hex), tween(220), label = "c1")
    val c2 by animateColorAsState(Color(state.panelColor2Hex), tween(220), label = "c2")
    val presets = listOf(
        0xFF3E86F5L to 0xFF26D9D0L,
        0xFFA855F7L to 0xFF00E5FFL,
        0xFFEF4444L to 0xFFF97316L,
        0xFFF59E0BL to 0xFFEC4899L,
        0xFF22C55EL to 0xFF06B6D4L,
        0xFF00E5FFL to 0xFF3B82F6L,
        0xFFE2E8F0L to 0xFF64748BL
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
            Text("In-game panel", color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Live Panel Preview Card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(146.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF0D1829), Color(0xFF070B12))))
                .border(1.dp, BorderSubtle, RoundedCornerShape(22.dp))
                .padding(12.dp)
        ) {
            val previewBrush = if (state.panelStyle == PanelStyle.CORE) {
                Brush.linearGradient(listOf(Color(0xFF2E3746), Color(0xFF1F2633)))
            } else {
                Brush.linearGradient(listOf(c1, c2))
            }
            val borderWidth = if (state.panelGlowEnabled && state.panelStyle != PanelStyle.CORE) 2.dp else 1.dp

            when (state.panelStyle) {
                PanelStyle.CORE, PanelStyle.SIDE_RAIL -> {
                    Column(
                        modifier = Modifier
                            .width(86.dp)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF0E141F).copy(alpha = state.panelOpacity))
                            .border(borderWidth, previewBrush, RoundedCornerShape(14.dp))
                            .padding(8.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("60 FPS", color = if (state.panelStyle == PanelStyle.CORE) TextPrimary else c1, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            repeat(3) {
                                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Box(Modifier.weight(1f).height(18.dp).clip(RoundedCornerShape(6.dp)).background(Color(0xFF1E283A)))
                                    Box(Modifier.weight(1f).height(18.dp).clip(RoundedCornerShape(6.dp)).background(Color(0xFF1E283A)))
                                }
                            }
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(previewBrush)
                        )
                    }
                }
                PanelStyle.COCKPIT -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(82.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF0E141F).copy(alpha = state.panelOpacity))
                            .border(borderWidth, previewBrush, RoundedCornerShape(16.dp))
                            .padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("ANAMAR CORE • COCKPIT", color = c1, fontSize = 10.sp, letterSpacing = 1.2.sp, fontWeight = FontWeight.Bold)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            repeat(4) {
                                Box(Modifier.weight(1f).height(26.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFF1E283A)))
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        TweakCardContainer {
            TweakSwitchRow(
                icon = Icons.Default.SportsEsports,
                title = "Show in games",
                subtitle = "Quick controls & telemetry",
                checked = state.inGamePanelEnabled,
                accentIcon = true,
                onCheckedChange = { onUpdate(state.copy(inGamePanelEnabled = it)) }
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
        Text("Panel style", color = TextSecondary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        Spacer(modifier = Modifier.height(8.dp))

        // Segmented style selector
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(SurfaceCard)
                .border(1.dp, BorderSubtle, RoundedCornerShape(16.dp))
                .padding(4.dp)
        ) {
            PanelStyle.entries.forEach { style ->
                val selected = state.panelStyle == style
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selected) Color(0xFFE5E7EB) else Color.Transparent)
                        .clickable { onUpdate(state.copy(panelStyle = style)) }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        style.label,
                        color = if (selected) Color(0xFF0A0D12) else TextSecondary,
                        fontSize = 13.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }

        if (state.panelStyle == PanelStyle.CORE) {
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                "Core uses a fixed obsidian look. Pick Cockpit or Side Rail to customize colors and glow effects.",
                color = TextSecondary,
                fontSize = 12.sp
            )
        } else {
            Spacer(modifier = Modifier.height(18.dp))
            Text("Panel colors", color = TextSecondary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Spacer(modifier = Modifier.height(8.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(SurfaceCard)
                    .border(1.dp, BorderSubtle, RoundedCornerShape(20.dp))
                    .padding(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(Brush.horizontalGradient(listOf(c1, c2)))
                )
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    presets.forEach { (p1, p2) ->
                        val active = state.panelColor1Hex == p1 && state.panelColor2Hex == p2
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(Color(p1), Color(p2))))
                                .border(
                                    width = if (active) 2.dp else 0.dp,
                                    color = if (active) Color.White else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable { onUpdate(state.copy(panelColor1Hex = p1, panelColor2Hex = p2)) },
                            contentAlignment = Alignment.Center
                        ) {
                            if (active) Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            TweakCardContainer {
                TweakSwitchRow(
                    icon = Icons.Default.AutoAwesome,
                    title = "Neon glow",
                    subtitle = "Soft glowing border when panel opens",
                    checked = state.panelGlowEnabled,
                    onCheckedChange = { onUpdate(state.copy(panelGlowEnabled = it)) }
                )
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Opacity", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        Text("${(state.panelOpacity * 100).toInt()}%", color = CyanNeon, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Slider(
                        value = state.panelOpacity,
                        onValueChange = { onUpdate(state.copy(panelOpacity = it)) },
                        valueRange = 0.50f..1.0f,
                        colors = SliderDefaults.colors(thumbColor = CyanNeon, activeTrackColor = CyanNeon)
                    )
                }
                TweakSwitchRow(
                    icon = Icons.Default.Tune,
                    title = "Quick sliders",
                    subtitle = "Brightness & volume sliders",
                    checked = state.panelQuickSliders,
                    onCheckedChange = { onUpdate(state.copy(panelQuickSliders = it)) }
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Text(
            "Tap the floating edge bubble in a game to open the panel. Changes apply live.",
            color = TextSecondary,
            fontSize = 12.sp
        )
        Spacer(modifier = Modifier.height(110.dp))
    }
}
