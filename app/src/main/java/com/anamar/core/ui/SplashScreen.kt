package com.anamar.core.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anamar.core.R
import com.anamar.core.ui.theme.BgObsidian
import com.anamar.core.ui.theme.CyanNeon
import com.anamar.core.ui.theme.PurpleNeon
import com.anamar.core.ui.theme.TextPrimary
import com.anamar.core.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SplashScreen(onFinished: () -> Unit) {
    val progress = remember { Animatable(0f) }
    val emblemScale = remember { Animatable(0.55f) }
    val emblemAlpha = remember { Animatable(0f) }
    val titleAlpha = remember { Animatable(0f) }
    val titleOffset = remember { Animatable(24f) }
    var statusText by remember { mutableStateOf("INITIALIZING GAME ENGINE...") }

    val infiniteTransition = rememberInfiniteTransition(label = "splash_fx")
    val ringRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Restart),
        label = "ring_rot"
    )
    val innerRingRotation by infiniteTransition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(tween(6000, easing = LinearEasing), RepeatMode.Restart),
        label = "inner_ring_rot"
    )
    val glowPulse by infiniteTransition.animateFloat(
        initialValue = 0.72f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(tween(1400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "glow_pulse"
    )
    val heartScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.24f,
        animationSpec = infiniteRepeatable(tween(650, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "heart_pulse"
    )

    LaunchedEffect(Unit) {
        launch {
            emblemAlpha.animateTo(1f, tween(550))
        }
        launch {
            emblemScale.animateTo(1f, spring(dampingRatio = 0.62f, stiffness = 220f))
        }
        launch {
            delay(220)
            titleAlpha.animateTo(1f, tween(550))
        }
        launch {
            delay(220)
            titleOffset.animateTo(0f, tween(550, easing = FastOutSlowInEasing))
        }
        launch {
            progress.animateTo(0.35f, tween(650, easing = FastOutSlowInEasing))
            statusText = "DETECTING CHIPSET & SENSORS..."
            progress.animateTo(0.72f, tween(700, easing = FastOutSlowInEasing))
            statusText = "LINKING SHIZUKU & HUD ENGINE..."
            progress.animateTo(1f, tween(600, easing = FastOutSlowInEasing))
            statusText = "READY"
            delay(320)
            onFinished()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF06090F), BgObsidian, Color(0xFF070B14))
                )
            )
    ) {
        // Cyber grid & circuit trace background canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val step = 64.dp.toPx()

            // Subtle tactical grid
            val gridColor = Color(0x1400E5FF)
            var x = 0f
            while (x <= w) {
                drawLine(gridColor, Offset(x, 0f), Offset(x, h), strokeWidth = 1f)
                x += step
            }
            var y = 0f
            while (y <= h) {
                drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 1f)
                y += step
            }

            // Corner circuit accents
            val circuitColor = CyanNeon.copy(alpha = 0.25f)
            drawLine(circuitColor, Offset(0f, h * 0.14f), Offset(w * 0.18f, h * 0.14f), strokeWidth = 2f)
            drawLine(circuitColor, Offset(w * 0.18f, h * 0.14f), Offset(w * 0.24f, h * 0.18f), strokeWidth = 2f)
            drawCircle(CyanNeon.copy(alpha = 0.55f), radius = 4f, center = Offset(w * 0.24f, h * 0.18f))

            drawLine(circuitColor, Offset(w, h * 0.19f), Offset(w * 0.80f, h * 0.19f), strokeWidth = 2f)
            drawLine(circuitColor, Offset(w * 0.80f, h * 0.19f), Offset(w * 0.74f, h * 0.23f), strokeWidth = 2f)
            drawCircle(PurpleNeon.copy(alpha = 0.6f), radius = 4f, center = Offset(w * 0.74f, h * 0.23f))

            drawLine(circuitColor, Offset(0f, h * 0.82f), Offset(w * 0.20f, h * 0.82f), strokeWidth = 2f)
            drawCircle(CyanNeon.copy(alpha = 0.45f), radius = 4f, center = Offset(w * 0.20f, h * 0.82f))

            drawLine(circuitColor, Offset(w, h * 0.78f), Offset(w * 0.78f, h * 0.78f), strokeWidth = 2f)
            drawCircle(PurpleNeon.copy(alpha = 0.5f), radius = 4f, center = Offset(w * 0.78f, h * 0.78f))

            // Ambient radial glow behind emblem
            val center = Offset(w / 2f, h * 0.40f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        CyanNeon.copy(alpha = 0.22f * glowPulse),
                        PurpleNeon.copy(alpha = 0.10f * glowPulse),
                        Color.Transparent
                    ),
                    center = center,
                    radius = (180.dp.toPx()) * glowPulse
                ),
                radius = (180.dp.toPx()) * glowPulse,
                center = center
            )

            // Rotating HUD reticle rings
            val outerR = 112.dp.toPx()
            val innerR = 92.dp.toPx()

            rotate(degrees = ringRotation, pivot = center) {
                drawArc(
                    brush = Brush.sweepGradient(listOf(CyanNeon, Color.Transparent, PurpleNeon, Color.Transparent)),
                    startAngle = 0f,
                    sweepAngle = 260f,
                    useCenter = false,
                    topLeft = Offset(center.x - outerR, center.y - outerR),
                    size = androidx.compose.ui.geometry.Size(outerR * 2, outerR * 2),
                    style = Stroke(width = 3.5f, cap = StrokeCap.Round)
                )
            }
            rotate(degrees = innerRingRotation, pivot = center) {
                drawArc(
                    color = CyanNeon.copy(alpha = 0.4f),
                    startAngle = 20f,
                    sweepAngle = 70f,
                    useCenter = false,
                    topLeft = Offset(center.x - innerR, center.y - innerR),
                    size = androidx.compose.ui.geometry.Size(innerR * 2, innerR * 2),
                    style = Stroke(width = 2.5f, cap = StrokeCap.Round)
                )
                drawArc(
                    color = PurpleNeon.copy(alpha = 0.5f),
                    startAngle = 200f,
                    sweepAngle = 70f,
                    useCenter = false,
                    topLeft = Offset(center.x - innerR, center.y - innerR),
                    size = androidx.compose.ui.geometry.Size(innerR * 2, innerR * 2),
                    style = Stroke(width = 2.5f, cap = StrokeCap.Round)
                )
            }
        }

        // Centered Emblem + Title
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = (-42).dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(146.dp)
                    .scale(emblemScale.value)
                    .alpha(emblemAlpha.value)
                    .clip(CircleShape)
                    .border(
                        width = 2.dp,
                        brush = Brush.linearGradient(listOf(CyanNeon, PurpleNeon)),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.logo_anamar_circle),
                    contentDescription = "Anamar Core Emblem",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Spacer(modifier = Modifier.height(26.dp))

            Column(
                modifier = Modifier
                    .alpha(titleAlpha.value)
                    .offset(y = titleOffset.value.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "ANAMAR",
                    color = TextPrimary,
                    fontSize = 36.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 6.sp
                )
                Text(
                    text = "C O R E",
                    color = CyanNeon,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 7.sp
                )
                Spacer(modifier = Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color(0xFF111926))
                        .border(1.dp, CyanNeon.copy(alpha = 0.35f), CircleShape)
                        .padding(horizontal = 14.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "GAME SPACE • HUD OPTIMIZER",
                        color = TextSecondary,
                        fontSize = 10.sp,
                        letterSpacing = 1.8.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // Bottom Progress + Credit
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 32.dp, vertical = 34.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Bottom
        ) {
            Box(
                modifier = Modifier
                    .width(236.dp)
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFF121A26))
                    .border(1.dp, CyanNeon.copy(alpha = 0.4f), RoundedCornerShape(4.dp))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(progress.value)
                        .background(Brush.horizontalGradient(listOf(CyanNeon, PurpleNeon)))
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = statusText,
                color = CyanNeon.copy(alpha = 0.88f),
                fontSize = 11.sp,
                letterSpacing = 1.5.sp,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(26.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Created with ",
                    color = TextSecondary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = "❤️",
                    fontSize = 14.sp,
                    modifier = Modifier.scale(heartScale)
                )
                Text(
                    text = " by AnamarAPK",
                    color = TextPrimary.copy(alpha = 0.9f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
