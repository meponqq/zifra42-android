package ru.zifra42.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import ru.zifra42.app.ui.ZifraApp

/**
 * Единственная Activity приложения.
 *
 * Включает edge-to-edge, берет долгоживущий [AppContainer] из процесса и
 * передает управление Compose. Бизнес-логику и сетевые вызовы сюда не класть:
 * ими управляют ViewModel и Repository.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Рисуем под системными панелями, а отступы учитывают Scaffold/экраны.
        enableEdgeToEdge()
        val container = (application as ZifraApplication).container
        setContent {
            ZifraApp(container)
        }
    }
}
