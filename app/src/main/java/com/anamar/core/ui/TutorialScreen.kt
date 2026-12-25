package com.anamar.core.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anamar.core.R
import com.anamar.core.ui.theme.BgObsidian
import com.anamar.core.ui.theme.BorderSubtle
import com.anamar.core.ui.theme.CyanNeon
import com.anamar.core.ui.theme.PurpleNeon
import com.anamar.core.ui.theme.SurfaceCard
import com.anamar.core.ui.theme.SurfaceElevated
import com.anamar.core.ui.theme.TextPrimary
import com.anamar.core.ui.theme.TextSecondary

private data class TutorialCardData(
    val title: String,
    val subtitle: String,
    val tag: String,
    val icon: ImageVector,
    val accent: Color,
    val bullets: List<String>
)

@Composable
fun TutorialScreen(onComplete: () -> Unit) {
    val s = appStrings()
    val cards = remember {
        listOf(
            TutorialCardData(
                title = "Welcome to Anamar Core",
                subtitle = "Your ad-free, 100% local Game Space & performance hub.",
                tag = "OVERVIEW",
                icon = Icons.Default.SportsEsports,
                accent = CyanNeon,
                bullets = listOf(
                    "Zero ads, zero paywalls, zero cloud backend",
                    "Works across Snapdragon, MediaTek, Exynos & Tensor",
                    "Clean 4-tab design: Games, Tweaks, Specs & Profile"
                )
            ),
            TutorialCardData(
                title = "Game Space & Slide to Play",
                subtitle = "Launch every game with its own saved setup.",
                tag = "GAME SPACE",
                icon = Icons.Default.Bolt,
                accent = CyanNeon,
                bullets = listOf(
                    "Auto-detects installed games or tap + to add any app",
                    "Real weekly playtime via UsageStatsManager",
                    "Tap Play → pick mode & drag Slide to play"
                )
            ),
            TutorialCardData(
                title = "Game Mode, Downscale & FPS Cap",
                subtitle = "Tune each game individually without modifying files.",
                tag = "PER-GAME",
                icon = Icons.Default.MonitorHeart,
                accent = PurpleNeon,
                bullets = listOf(
                    "Battery, Standard, or Performance mode (Android 12+)",
                    "Resolution downscale from 90% down to 30%",
                    "FPS cap (30–120 FPS) & ART speed-profile Compile"
                )
            ),
            TutorialCardData(
                title = "Light Texture & Live Previews",
                subtitle = "Reduce GPU load with real-time visual comparisons.",
                tag = "GRAPHICS",
                icon = Icons.Default.BlurOn,
                accent = CyanNeon,
                bullets = listOf(
                    "7 presets: Off, Soft, Pixel, Flat, Flat Plain, Retro, Custom",
                    "Custom sliders: Scale, Mipmap Level, LOD Bias & Filter",
                    "Optional ANGLE GL Driver detection & toggle via Shizuku"
                )
            ),
            TutorialCardData(
                title = "Live FPS HUD & Crosshair",
                subtitle = "Always know your frame rate, thermals, and aim center.",
                tag = "OVERLAYS",
                icon = Icons.Default.GpsFixed,
                accent = Color(0xFF22C55E),
                bullets = listOf(
                    "Compact HUD pill: FPS | CPU | TMP | RAM",
                    "Real SurfaceFlinger & gfxinfo FPS when Shizuku is active",
                    "4 Crosshair styles with custom color, size & opacity"
                )
            ),
            TutorialCardData(
                title = "Side Rail & Cockpit Panels",
                subtitle = "Auto-adapts to your phone's screen orientation.",
                tag = "IN-GAME PANEL",
                icon = Icons.Default.SportsEsports,
                accent = PurpleNeon,
                bullets = listOf(
                    "Portrait screens always use the vertical Side Rail",
                    "Landscape games unlock the angled Cockpit deck",
                    "18 circular vector tiles + colors, glow, opacity & × close"
                )
            ),
            TutorialCardData(
                title = "Screen Recorder & Snap",
                subtitle = "Capture gameplay clips and screenshots effortlessly.",
                tag = "MEDIA",
                icon = Icons.Default.Videocam,
                accent = Color(0xFFEF4444),
                bullets = listOf(
                    "Built-in MP4 recorder (4–16 Mbps) saved to Movies/AnamarCore",
                    "Live red ● RECORDING IN PROGRESS status inside panel",
                    "One-tap Snap screenshot saved directly to Pictures/"
                )
            ),
            TutorialCardData(
                title = "TouchMapping & System Tweaks",
                subtitle = "Per-game button layouts plus global responsiveness tools.",
                tag = "CONTROL",
                icon = Icons.Default.TouchApp,
                accent = CyanNeon,
                bullets = listOf(
                    "Save separate draggable button zones for each game",
                    "Touch sens, Animation speed, Refresh rate & DPI",
                    "Network focus, Scan control, Footstep EQ & Reset graphics"
                )
            ),
            TutorialCardData(
                title = "Specs, Permissions & Shizuku",
                subtitle = "Verify device support and activate advanced tweaks.",
                tag = "SYSTEM",
                icon = Icons.Default.Memory,
                accent = Color(0xFFF59E0B),
                bullets = listOf(
                    "Full SoC, RAM, Storage, Vulkan, OpenGL & Sensors tab",
                    "6 core permissions incl. Unrestricted battery + progress bar",
                    "Activate tweaks flow with one-tap Get Shizuku guide"
                )
            ),
            TutorialCardData(
                title = "Languages, Power Off & Help",
                subtitle = "Full control in your language with zero background drain.",
                tag = "PROFILE",
                icon = Icons.Default.Language,
                accent = CyanNeon,
                bullets = listOf(
                    "9 instant languages (English, Indo, PT-BR, ES, VI, TH, UR, HI)",
                    "Power Off button stops overlays & resets tweaks completely",
                    "Tap Telegram channel in Profile for help & updates"
                )
            )
        )
    }

    var currentIndex by remember { mutableIntStateOf(0) }
    val isLast = currentIndex == cards.lastIndex
    val progressAnim = remember { Animatable(0.1f) }
    LaunchedEffect(currentIndex) {
        progressAnim.animateTo((currentIndex + 1f) / cards.size, tween(320, easing = FastOutSlowInEasing))
    }

    val pulse = rememberInfiniteTransition(label = "tut_pulse")
    val haloScale by pulse.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(1500, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "halo"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgObsidian)
            .padding(horizontal = 20.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Header: logo + step badge + Skip
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(id = R.drawable.logo_anamar_clean),
                    contentDescription = "Anamar Core",
                    modifier = Modifier.size(28.dp).clip(RoundedCornerShape(8.dp))
                )
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(SurfaceCard)
                        .border(1.dp, BorderSubtle, CircleShape)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "${(currentIndex + 1).toString().padStart(2, '0')} / ${cards.size}",
                        color = CyanNeon,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            TextButton(onClick = onComplete) {
                Text(s.skip, color = CyanNeon, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Animated progress bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(CircleShape)
                .background(SurfaceCard)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(progressAnim.value)
                    .background(Brush.horizontalGradient(listOf(CyanNeon, PurpleNeon)))
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Main Animated Tutorial Card
        AnimatedContent(
            targetState = currentIndex,
            transitionSpec = {
                val dir = if (targetState > initialState) 1 else -1
                (slideInHorizontally(tween(300)) { it / 4 * dir } + fadeIn(tween(240))) togetherWith
                    (slideOutHorizontally(tween(220)) { -it / 4 * dir } + fadeOut(tween(180)))
            },
            modifier = Modifier.weight(1f),
            label = "tut_card"
        ) { idx ->
            val card = cards[idx]
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(28.dp))
                    .background(
                        Brush.verticalGradient(listOf(Color(0xFF151C28), SurfaceCard))
                    )
                    .border(
                        width = 1.3.dp,
                        brush = Brush.verticalGradient(listOf(card.accent.copy(alpha = 0.65f), BorderSubtle)),
                        shape = RoundedCornerShape(28.dp)
                    )
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(card.accent.copy(alpha = 0.14f))
                        .border(1.dp, card.accent.copy(alpha = 0.45f), CircleShape)
                        .padding(horizontal = 14.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = card.tag,
                        color = card.accent,
                        fontSize = 10.sp,
                        letterSpacing = 1.6.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(22.dp))

                Box(
                    modifier = Modifier.size(102.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(96.dp)
                            .scale(haloScale)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(listOf(card.accent.copy(alpha = 0.28f), Color.Transparent))
                            )
                    )
                    Box(
                        modifier = Modifier
                            .size(76.dp)
                            .clip(CircleShape)
                            .background(SurfaceElevated)
                            .border(1.5.dp, card.accent, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = card.icon,
                            contentDescription = null,
                            tint = card.accent,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    text = card.title,
                    color = TextPrimary,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = card.subtitle,
                    color = TextSecondary,
                    fontSize = 13.5.sp,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(20.dp))

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    card.bullets.forEach { bullet ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFF0E141E))
                                .border(1.dp, BorderSubtle.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(card.accent)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(text = bullet, color = TextPrimary, fontSize = 12.5.sp, lineHeight = 17.sp)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Indicator dots
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
            cards.indices.forEach { idx ->
                val active = idx == currentIndex
                val w by animateDpAsState(if (active) 20.dp else 6.dp, tween(240), label = "dot_w")
                val c by animateColorAsState(if (active) CyanNeon else BorderSubtle, tween(240), label = "dot_c")
                Box(modifier = Modifier.height(6.dp).width(w).clip(CircleShape).background(c))
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Navigation buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (currentIndex > 0) {
                OutlinedButton(
                    onClick = { currentIndex-- },
                    shape = CircleShape,
                    modifier = Modifier.weight(1f).height(50.dp)
                ) {
                    Text(s.back, color = TextPrimary, fontSize = 15.sp)
                }
            }
            Button(
                onClick = { if (isLast) onComplete() else currentIndex++ },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = CyanNeon, contentColor = Color(0xFF041016)),
                modifier = Modifier.weight(if (currentIndex > 0) 1.5f else 1f).height(50.dp)
            ) {
                Text(
                    text = if (isLast) s.getStarted else s.next,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
