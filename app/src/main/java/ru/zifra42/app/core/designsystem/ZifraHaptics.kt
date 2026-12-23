package ru.zifra42.app.core.designsystem

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalView

/** Global user setting controlling native Android haptic cues. */
val LocalZifraHapticsEnabled = staticCompositionLocalOf { true }

/**
 * Native Android tactile engine wrapping [HapticFeedbackConstants].
 * Uses crisp system-calibrated waveforms instead of raw vibrator durations.
 */
@Immutable
class ZifraHaptics(
    private val view: View,
    private val enabled: Boolean,
) {
    /** Subtle detent tick for crossing swipe thresholds, cycling tabs, pairs, or swatches. */
    fun tick() {
        if (!enabled) return
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
    }

    /** Crisp tactile tap for direct hits on cards, buttons, and 3D phone screen targets. */
    fun click() {
        if (!enabled) return
        view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
    }

    /** Celebratory confirmation pulse for group lock, bells toggle, 360 spin, or finishing onboarding. */
    fun confirm() {
        if (!enabled) return
        val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.CONFIRM
        } else {
            HapticFeedbackConstants.CONTEXT_CLICK
        }
        view.performHapticFeedback(constant)
    }

    /** Light engagement feedback when grabbing the 3D handset for rotation. */
    fun gestureStart() {
        if (!enabled) return
        val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.GESTURE_START
        } else {
            HapticFeedbackConstants.CLOCK_TICK
        }
        view.performHapticFeedback(constant)
    }
}

@Composable
fun rememberZifraHaptics(): ZifraHaptics {
    val view = LocalView.current
    val enabled = LocalZifraHapticsEnabled.current
    return remember(view, enabled) { ZifraHaptics(view, enabled) }
}
