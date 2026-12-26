package ru.zifra42.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import ru.zifra42.app.feature.widget.ZifraScheduleWidgetProvider
import ru.zifra42.app.ui.ZifraApp

internal val ALLOWED_LAUNCH_TARGETS: Set<String> = setOf("today", "week", "bells", "eios", "profile", "update")

/**
 * Единственная Activity приложения.
 *
 * Включает edge-to-edge, берет долгоживущий [AppContainer] из процесса,
 * пробрасывает deep-link callback от Telegram-бота и ярлыки/виджет в Compose.
 */
class MainActivity : ComponentActivity() {
    private val launchTarget = MutableStateFlow<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as ZifraApplication).container
        if (savedInstanceState == null) {
            handleIntent(intent, container)
        }
        setContent {
            val pendingTarget by launchTarget.collectAsState()
            ZifraApp(
                container = container,
                launchTarget = pendingTarget,
                onLaunchTargetConsumed = { launchTarget.value = null },
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val container = (application as ZifraApplication).container
        handleIntent(intent, container)
    }

    private fun handleIntent(intent: Intent?, container: AppContainer) {
        val rawTarget = intent?.getStringExtra(ZifraScheduleWidgetProvider.EXTRA_TARGET)
        if (rawTarget != null) {
            val normalized = rawTarget.trim().lowercase()
            if (normalized in ALLOWED_LAUNCH_TARGETS) {
                launchTarget.value = normalized
            }
            intent.removeExtra(ZifraScheduleWidgetProvider.EXTRA_TARGET)
        }
        val data = intent?.data ?: return
        intent.data = null
        lifecycleScope.launch {
            container.authRepository.handleDeepLink(data)
        }
    }
}
