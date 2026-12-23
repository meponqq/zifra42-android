package ru.zifra42.app.core.security

import android.content.Context
import android.content.pm.PackageManager
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyPermanentlyInvalidatedException
import android.security.keystore.KeyProperties
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

/**
 * Нативная блокировка приложения по сильной биометрии с привязкой к
 * криптографическому ключу в AndroidKeyStore (защита от обхода CWE-287).
 * Работает на системных API Android без дополнительных зависимостей.
 */
object BiometricGate {
    private const val KEY_ALIAS = "zifra42_biometric_gate_key"
    private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
    private const val TRANSFORMATION =
        "${KeyProperties.KEY_ALGORITHM_AES}/${KeyProperties.BLOCK_MODE_GCM}/${KeyProperties.ENCRYPTION_PADDING_NONE}"
    private val CHALLENGE_BYTES = "zifra42-biometric-gate-v1".toByteArray(Charsets.UTF_8)

    fun isDeviceAuthAvailable(context: Context): Boolean = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> {
            val manager = context.getSystemService(BiometricManager::class.java)
            manager?.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG) ==
                BiometricManager.BIOMETRIC_SUCCESS
        }
        Build.VERSION.SDK_INT == Build.VERSION_CODES.Q -> {
            val manager = context.getSystemService(BiometricManager::class.java)
            @Suppress("DEPRECATION")
            manager?.canAuthenticate() == BiometricManager.BIOMETRIC_SUCCESS
        }
        Build.VERSION.SDK_INT == Build.VERSION_CODES.P -> {
            context.packageManager.hasSystemFeature(PackageManager.FEATURE_FINGERPRINT)
        }
        else -> false
    }

    private fun getOrCreateSecretKey(recreate: Boolean): SecretKey {
        val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        if (!recreate) {
            val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
            if (existing != null) return existing
        } else if (keyStore.containsAlias(KEY_ALIAS)) {
            keyStore.deleteEntry(KEY_ALIAS)
        }
        val specBuilder = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setUserAuthenticationRequired(true)
            .setInvalidatedByBiometricEnrollment(true)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            specBuilder.setUserAuthenticationParameters(0, KeyProperties.AUTH_BIOMETRIC_STRONG)
        } else {
            @Suppress("DEPRECATION")
            specBuilder.setUserAuthenticationValidityDurationSeconds(-1)
        }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
        generator.init(specBuilder.build())
        return generator.generateKey()
    }

    private fun createInitializedCipher(): Cipher {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        return try {
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey(recreate = false))
            cipher
        } catch (_: KeyPermanentlyInvalidatedException) {
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey(recreate = true))
            cipher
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
            onError("Биометрическая защита доступна на Android 9 и выше")
            return
        }
        try {
            val cryptoObject = BiometricPrompt.CryptoObject(createInitializedCipher())
            val builder = BiometricPrompt.Builder(context)
                .setTitle(title)
                .setSubtitle(subtitle)
                .setNegativeButton("Отмена", context.mainExecutor) { _, _ ->
                    onError("Подтверждение отменено")
                }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                builder.setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
            }
            val prompt = builder.build()
            val signal = CancellationSignal()
            val callback = object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                    val verified = runCatching {
                        val cipher = result?.cryptoObject?.cipher ?: return@runCatching false
                        cipher.doFinal(CHALLENGE_BYTES).isNotEmpty()
                    }.getOrDefault(false)
                    if (verified) {
                        onSuccess()
                    } else {
                        onError("Не удалось подтвердить криптографический ключ")
                    }
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                    onError(errString?.toString().orEmpty().ifBlank { "Не удалось подтвердить личность" })
                }
            }
            prompt.authenticate(cryptoObject, signal, context.mainExecutor, callback)
        } catch (_: Throwable) {
            onError("Не удалось открыть биометрическую проверку личности")
        }
    }
}
