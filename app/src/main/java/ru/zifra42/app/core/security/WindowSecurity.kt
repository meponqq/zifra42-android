package ru.zifra42.app.core.security

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext

tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Управляет FLAG_SECURE на окне приложения для защиты экранов входа,
 * биометрической блокировки и приватного режима от скриншотов и превью в recents.
 */
@Composable
fun SyncWindowSecureFlag(secure: Boolean) {
    val window = LocalContext.current.findActivity()?.window
    DisposableEffect(window, secure) {
        if (window != null) {
            if (secure) {
                window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
            } else {
                window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
        }
        onDispose {
            if (window != null && secure) {
                window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
        }
    }
}
