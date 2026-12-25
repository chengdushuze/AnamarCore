package com.anamar.core

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.anamar.core.data.PrefsRepository
import com.anamar.core.engine.ShizukuEngine
import com.anamar.core.engine.SystemMonitor
import com.anamar.core.service.GameOverlayService
import com.anamar.core.ui.AnimatedStatusPopup
import com.anamar.core.ui.FloatingPillBottomBar
import com.anamar.core.ui.GamesScreen
import com.anamar.core.ui.LocalAppStrings
import com.anamar.core.ui.PermissionsSetupScreen
import com.anamar.core.ui.ProfileScreen
import com.anamar.core.ui.SpecsScreen
import com.anamar.core.ui.SplashScreen
import com.anamar.core.ui.TutorialScreen
import com.anamar.core.ui.TweaksScreen
import com.anamar.core.ui.areCorePermissionsGranted
import com.anamar.core.ui.stringsForLanguage
import com.anamar.core.ui.theme.AnamarCoreTheme
import com.anamar.core.ui.theme.BgObsidian
import kotlinx.coroutines.delay

private enum class AppStage {
    SPLASH,
    TUTORIAL,
    PERMISSIONS,
    MAIN
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ShizukuEngine.init()
        val prefs = PrefsRepository(this)
        val monitor = SystemMonitor(this)

        setContent {
            AnamarCoreTheme {
                var stage by remember { mutableStateOf(AppStage.SPLASH) }
                var selectedTab by remember { mutableIntStateOf(0) }
                var games by remember { mutableStateOf(prefs.getLoadedGames()) }
                var stats by remember { mutableStateOf(monitor.readStats(60)) }
                var spaceActive by remember {
                    mutableStateOf(prefs.getTweaksState().inGamePanelEnabled && Settings.canDrawOverlays(this))
                }
                var popupMessage by remember { mutableStateOf<String?>(null) }
                var languageCode by remember { mutableStateOf(prefs.getSelectedLanguage()) }
                val currentStrings = remember(languageCode) { stringsForLanguage(languageCode) }

                LaunchedEffect(Unit) {
                    while (true) {
                        stats = monitor.readStats(stats.fps)
                        delay(2000L)
                    }
                }

                CompositionLocalProvider(LocalAppStrings provides currentStrings) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(BgObsidian)
                ) {
                    AnimatedContent(
                        targetState = stage,
                        transitionSpec = {
                            fadeIn(tween(380)) togetherWith fadeOut(tween(260))
                        },
                        label = "app_stage"
                    ) { currentStage ->
                        when (currentStage) {
                            AppStage.SPLASH -> {
                                SplashScreen(
                                    onFinished = {
                                        stage = when {
                                            !prefs.isTutorialCompleted() -> AppStage.TUTORIAL
                                            !areCorePermissionsGranted(this@MainActivity) -> AppStage.PERMISSIONS
                                            else -> AppStage.MAIN
                                        }
                                    }
                                )
                            }
                            AppStage.TUTORIAL -> {
                                TutorialScreen(
                                    onComplete = {
                                        prefs.setTutorialCompleted(true)
                                        stage = if (areCorePermissionsGranted(this@MainActivity)) {
                                            AppStage.MAIN
                                        } else {
                                            AppStage.PERMISSIONS
                                        }
                                    }
                                )
                            }
                            AppStage.PERMISSIONS -> {
                                PermissionsSetupScreen(
                                    onContinue = {
                                        spaceActive = prefs.getTweaksState().inGamePanelEnabled &&
                                            Settings.canDrawOverlays(this@MainActivity)
                                        GameOverlayService.sync(this@MainActivity)
                                        stage = AppStage.MAIN
                                        popupMessage = "Anamar Core ready!"
                                    }
                                )
                            }
                            AppStage.MAIN -> {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .navigationBarsPadding()
                                ) {
                                    Box(modifier = Modifier.weight(1f)) {
                                        AnimatedContent(
                                            targetState = selectedTab,
                                            transitionSpec = {
                                                val dir = if (targetState > initialState) 1 else -1
                                                (slideInHorizontally(tween(280)) { it / 6 * dir } + fadeIn(tween(260))) togetherWith
                                                    (slideOutHorizontally(tween(220)) { -it / 8 * dir } + fadeOut(tween(200)))
                                            },
                                            label = "main_tabs"
                                        ) { tab ->
                                            when (tab) {
                                                0 -> GamesScreen(
                                                    games = games,
                                                    stats = stats,
                                                    spaceActive = spaceActive,
                                                    onToggleSpace = {
                                                        if (!Settings.canDrawOverlays(this@MainActivity)) {
                                                            requestOverlayPermission()
                                                        } else {
                                                            val st = prefs.getTweaksState()
                                                            val next = !st.inGamePanelEnabled
                                                            prefs.saveTweaksState(st.copy(inGamePanelEnabled = next))
                                                            spaceActive = next
                                                            GameOverlayService.sync(this@MainActivity)
                                                            popupMessage = if (next) "Game Space HUD enabled" else "Game Space HUD paused"
                                                        }
                                                    },
                                                    onRefreshGames = { games = prefs.getLoadedGames() },
                                                    onOpenTweaks = { selectedTab = 1 },
                                                    prefs = prefs
                                                )
                                                1 -> TweaksScreen(
                                                    prefs = prefs,
                                                    onRequestOverlayPermission = { requestOverlayPermission() }
                                                )
                                                2 -> SpecsScreen()
                                                else -> ProfileScreen(
                                                    stats = stats,
                                                    onRequestOverlayPermission = { requestOverlayPermission() },
                                                    onReplayTutorial = { stage = AppStage.TUTORIAL },
                                                    onLanguageChanged = { code ->
                                                        languageCode = code
                                                        popupMessage = "Language updated!"
                                                    }
                                                )
                                            }
                                        }
                                    }

                                    FloatingPillBottomBar(
                                        selectedTab = selectedTab,
                                        onSelectTab = { selectedTab = it }
                                    )
                                }
                            }
                        }
                    }

                    AnimatedStatusPopup(
                        message = popupMessage,
                        onDismiss = { popupMessage = null },
                        modifier = Modifier.align(Alignment.TopCenter)
                    )
                }
                }
            }
        }
    }

    private fun requestOverlayPermission() {
        startActivity(
            Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
        )
    }
}
