package ru.zifra42.app.core.security

import android.app.KeyguardManager
import android.content.Context
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal

/**
 * Нативная блокировка приложения по биометрии или системному PIN/паролю.
 * Работает на системных API Android без дополнительных зависимостей.
 */
object BiometricGate {
    fun isDeviceAuthAvailable(context: Context): Boolean {
        val keyguard = context.getSystemService(KeyguardManager::class.java)
        val deviceSecure = keyguard?.isDeviceSecure == true
        return when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> {
                val manager = context.getSystemService(BiometricManager::class.java)
                val authenticators = BiometricManager.Authenticators.BIOMETRIC_WEAK or
                    BiometricManager.Authenticators.DEVICE_CREDENTIAL
                manager?.canAuthenticate(authenticators) == BiometricManager.BIOMETRIC_SUCCESS || deviceSecure
            }
            Build.VERSION.SDK_INT == Build.VERSION_CODES.Q -> {
                val manager = context.getSystemService(BiometricManager::class.java)
                @Suppress("DEPRECATION")
                val canBiometric = manager?.canAuthenticate() == BiometricManager.BIOMETRIC_SUCCESS
                canBiometric || deviceSecure
            }
            else -> deviceSecure
        }
    }

    fun requestDeviceAuth(
        context: Context,
        title: String,
        subtitle: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit,
    ) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            onError("Биометрический вход доступен на Android 9 и выше")
            return
        }
        try {
            val builder = BiometricPrompt.Builder(context)
                .setTitle(title)
                .setSubtitle(subtitle)
            when {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> {
                    builder.setAllowedAuthenticators(
                        BiometricManager.Authenticators.BIOMETRIC_WEAK or
                            BiometricManager.Authenticators.DEVICE_CREDENTIAL,
                    )
                }
                Build.VERSION.SDK_INT == Build.VERSION_CODES.Q -> {
                    @Suppress("DEPRECATION")
                    builder.setDeviceCredentialAllowed(true)
                }
                else -> {
                    builder.setNegativeButton("Отмена", context.mainExecutor) { _, _ ->
                        onError("Подтверждение отменено")
                    }
                }
            }
            val prompt = builder.build()
            val signal = CancellationSignal()
            val callback = object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                    onError(errString?.toString().orEmpty().ifBlank { "Не удалось подтвердить личность" })
                }
            }
            prompt.authenticate(signal, context.mainExecutor, callback)
        } catch (_: Throwable) {
            onError("Не удалось открыть системную проверку личности")
        }
    }
}
