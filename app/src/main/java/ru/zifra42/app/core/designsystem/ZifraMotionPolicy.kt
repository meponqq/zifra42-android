package ru.zifra42.app.core.designsystem

import android.app.ActivityManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

/**
 * Adaptive rendering tier calibrated to device capabilities, battery saver,
 * and system reduce-motion settings.
 */
enum class PerformanceTier { HIGH, BALANCED, LOW_POWER }

@Immutable
data class ZifraPerformanceProfile(
    val animationsEnabled: Boolean,
    val tier: PerformanceTier,
    val allow3dScreenTransitions: Boolean,
    val allowTiltSensor: Boolean,
    val phoneTextureScale: Float,
    val targetScreenFps: Int,
)

/**
 * Pure JVM-testable policy resolving effective motion and 3D rendering quality.
 */
fun resolvePerformanceProfile(
    userAnimationsEnabled: Boolean,
    animatorDurationScale: Float,
    isPowerSaveMode: Boolean,
    isLowRamDevice: Boolean,
    cpuCores: Int,
): ZifraPerformanceProfile {
    if (!userAnimationsEnabled || animatorDurationScale <= 0f) {
        return ZifraPerformanceProfile(
            animationsEnabled = false,
            tier = PerformanceTier.LOW_POWER,
            allow3dScreenTransitions = false,
            allowTiltSensor = false,
            phoneTextureScale = 1.25f,
            targetScreenFps = 30,
        )
    }
    if (isPowerSaveMode || isLowRamDevice || cpuCores <= 4) {
        return ZifraPerformanceProfile(
            animationsEnabled = true,
            tier = PerformanceTier.LOW_POWER,
            allow3dScreenTransitions = true,
            allowTiltSensor = false,
            phoneTextureScale = 1.25f,
            targetScreenFps = 30,
        )
    }
    if (cpuCores <= 6) {
        return ZifraPerformanceProfile(
            animationsEnabled = true,
            tier = PerformanceTier.BALANCED,
            allow3dScreenTransitions = true,
            allowTiltSensor = true,
            phoneTextureScale = 1.5f,
            targetScreenFps = 45,
        )
    }
    return ZifraPerformanceProfile(
        animationsEnabled = true,
        tier = PerformanceTier.HIGH,
        allow3dScreenTransitions = true,
        allowTiltSensor = true,
        phoneTextureScale = 2.0f,
        targetScreenFps = 60,
    )
}

val LocalZifraPerformanceProfile = staticCompositionLocalOf {
    resolvePerformanceProfile(
        userAnimationsEnabled = true,
        animatorDurationScale = 1f,
        isPowerSaveMode = false,
        isLowRamDevice = false,
        cpuCores = 8,
    )
}

@Composable
fun rememberZifraPerformanceProfile(userAnimationsEnabled: Boolean): ZifraPerformanceProfile {
    val inspection = LocalInspectionMode.current
    if (inspection) {
        return remember(userAnimationsEnabled) {
            resolvePerformanceProfile(
                userAnimationsEnabled = userAnimationsEnabled,
                animatorDurationScale = 1f,
                isPowerSaveMode = false,
                isLowRamDevice = false,
                cpuCores = 8,
            )
        }
    }
    val context = LocalContext.current
    val appContext = remember(context) { context.applicationContext }
    val cpuCores = remember { Runtime.getRuntime().availableProcessors().coerceAtLeast(1) }
    val isLowRam = remember(appContext) {
        runCatching {
            (appContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager)?.isLowRamDevice == true
        }.getOrDefault(false)
    }
    var isPowerSave by remember(appContext) {
        mutableStateOf(
            runCatching {
                (appContext.getSystemService(Context.POWER_SERVICE) as? PowerManager)?.isPowerSaveMode == true
            }.getOrDefault(false),
        )
    }
    var animatorScale by remember(appContext) {
        mutableFloatStateOf(readAnimatorDurationScale(appContext))
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(appContext, lifecycleOwner) {
        val powerManager = appContext.getSystemService(Context.POWER_SERVICE) as? PowerManager
        fun refresh() {
            isPowerSave = runCatching { powerManager?.isPowerSaveMode == true }.getOrDefault(false)
            animatorScale = readAnimatorDurationScale(appContext)
        }
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                refresh()
            }
        }
        val filter = IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
        runCatching {
            ContextCompat.registerReceiver(appContext, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        }
        val lifecycleObserver = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refresh()
        }
        lifecycleOwner.lifecycle.addObserver(lifecycleObserver)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
            runCatching { appContext.unregisterReceiver(receiver) }
        }
    }

    return remember(userAnimationsEnabled, animatorScale, isPowerSave, isLowRam, cpuCores) {
        resolvePerformanceProfile(
            userAnimationsEnabled = userAnimationsEnabled,
            animatorDurationScale = animatorScale,
            isPowerSaveMode = isPowerSave,
            isLowRamDevice = isLowRam,
            cpuCores = cpuCores,
        )
    }
}

private fun readAnimatorDurationScale(context: Context): Float =
    runCatching {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
    }.getOrDefault(1f)
