package com.rcmiku.music

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.util.UnstableApi
import com.rcmiku.music.constants.dynamicColorKey
import com.rcmiku.music.constants.themeModeKey
import com.rcmiku.music.extensions.init
import com.rcmiku.music.playback.PlayerController
import com.rcmiku.music.playback.PlayerState
import com.rcmiku.music.playback.state
import com.rcmiku.music.ui.components.UpdateDialog
import com.rcmiku.music.ui.screen.MainScreen
import com.rcmiku.music.ui.theme.JetMeloTheme
import com.rcmiku.music.ui.theme.ThemeMode
import com.rcmiku.music.ui.theme.ThemeTransitionHost
import com.rcmiku.music.update.AppUpdateManager
import com.rcmiku.music.utils.rememberEnumPreference
import com.rcmiku.music.utils.rememberPreference
import com.rcmiku.music.utils.setPreference
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.delay

@UnstableApi
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private lateinit var playerController: PlayerController
    private var playerState by mutableStateOf<PlayerState?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        playerController = PlayerController
        playerController.retain()
        AppUpdateManager.init(applicationContext)
        setContent {
            val themeMode by rememberEnumPreference(themeModeKey, ThemeMode.SYSTEM)
            val dynamicColor by rememberPreference(dynamicColorKey, true)
            val updateState by AppUpdateManager.state.collectAsStateWithLifecycle()

            LaunchedEffect(Unit) {
                AppUpdateManager.checkForUpdate(isManual = false)
            }

            val controller = playerController.controller
            var retryTrigger by remember { mutableIntStateOf(0) }

            DisposableEffect(controller) {
                if (controller != null) {
                    playerState = controller.state(applicationContext)
                }
                onDispose {
                    playerState?.dispose()
                    playerState = null
                }
            }

            LaunchedEffect(controller, retryTrigger) {
                if (controller != null) {
                    controller.init(applicationContext)
                } else {
                    PlayerController.init(applicationContext)
                    if (playerController.controller == null && retryTrigger < 3) {
                        delay(1000)
                        retryTrigger++
                    }
                }
            }
            ThemeTransitionHost(
                persistedThemeMode = themeMode,
                onPersistThemeMode = { selectedMode ->
                    applicationContext.setPreference(themeModeKey, selectedMode.name)
                }
            ) { effectiveThemeMode ->
                JetMeloTheme(
                    themeMode = effectiveThemeMode,
                    dynamicColor = dynamicColor
                ) {
                    CompositionLocalProvider(
                        LocalPlayerController provides playerController,
                        LocalPlayerState provides playerState
                    ) {
                        MainScreen()
                        UpdateDialog(
                            state = updateState,
                            onStartDownload = AppUpdateManager::startDownload,
                            onInstallNow = AppUpdateManager::installPendingApk,
                            onDismiss = AppUpdateManager::dismissDialog
                        )
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        playerController.releaseIfIdle(isFinishing)
    }
}

val LocalPlayerController = staticCompositionLocalOf<PlayerController> {
    PlayerController
}

val LocalPlayerState = staticCompositionLocalOf<PlayerState?> {
    null
}