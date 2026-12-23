package ru.zifra42.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import ru.zifra42.app.ui.ZifraApp

/**
 * Единственная Activity приложения.
 *
 * Включает edge-to-edge, берет долгоживущий [AppContainer] из процесса,
 * пробрасывает deep-link callback от Telegram-бота и передает управление Compose.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as ZifraApplication).container
        handleAuthIntent(intent, container)
        setContent {
            ZifraApp(container)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val container = (application as ZifraApplication).container
        handleAuthIntent(intent, container)
    }

    private fun handleAuthIntent(intent: Intent?, container: AppContainer) {
        val data = intent?.data ?: return
        lifecycleScope.launch {
            container.authRepository.handleDeepLink(data)
        }
    }
}
