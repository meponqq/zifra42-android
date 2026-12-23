package ru.zifra42.app.core.designsystem

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.zifra42.app.feature.onboarding.PhoneScreenCanvas

class ZifraMotionPolicyTest {

    @Test
    fun flagshipDeviceGetsFullHighTierProfile() {
        val profile = resolvePerformanceProfile(
            userAnimationsEnabled = true,
            animatorDurationScale = 1f,
            isPowerSaveMode = false,
            isLowRamDevice = false,
            cpuCores = 8,
        )
        assertTrue(profile.animationsEnabled)
        assertEquals(PerformanceTier.HIGH, profile.tier)
        assertTrue(profile.allow3dScreenTransitions)
        assertTrue(profile.allowTiltSensor)
        assertEquals(2.0f, profile.phoneTextureScale, 0.001f)
        assertEquals(60, profile.targetScreenFps)
    }

    @Test
    fun midRangeDeviceGetsBalancedProfile() {
        val profile = resolvePerformanceProfile(
            userAnimationsEnabled = true,
            animatorDurationScale = 1f,
            isPowerSaveMode = false,
            isLowRamDevice = false,
            cpuCores = 6,
        )
        assertTrue(profile.animationsEnabled)
        assertEquals(PerformanceTier.BALANCED, profile.tier)
        assertTrue(profile.allow3dScreenTransitions)
        assertTrue(profile.allowTiltSensor)
        assertEquals(1.5f, profile.phoneTextureScale, 0.001f)
        assertEquals(45, profile.targetScreenFps)
    }

    @Test
    fun lowRamAndPowerSaveDisableTiltAndLowerTexture() {
        val powerSave = resolvePerformanceProfile(
            userAnimationsEnabled = true,
            animatorDurationScale = 1f,
            isPowerSaveMode = true,
            isLowRamDevice = false,
            cpuCores = 8,
        )
        val lowRam = resolvePerformanceProfile(
            userAnimationsEnabled = true,
            animatorDurationScale = 1f,
            isPowerSaveMode = false,
            isLowRamDevice = true,
            cpuCores = 8,
        )
        val quadCore = resolvePerformanceProfile(
            userAnimationsEnabled = true,
            animatorDurationScale = 1f,
            isPowerSaveMode = false,
            isLowRamDevice = false,
            cpuCores = 4,
        )
        for (p in listOf(powerSave, lowRam, quadCore)) {
            assertTrue(p.animationsEnabled)
            assertEquals(PerformanceTier.LOW_POWER, p.tier)
            assertFalse(p.allowTiltSensor)
            assertEquals(1.25f, p.phoneTextureScale, 0.001f)
            assertEquals(30, p.targetScreenFps)
        }
    }

    @Test
    fun systemReduceMotionOrUserDisabledTurnsOffAnimations() {
        val systemOff = resolvePerformanceProfile(
            userAnimationsEnabled = true,
            animatorDurationScale = 0f,
            isPowerSaveMode = false,
            isLowRamDevice = false,
            cpuCores = 8,
        )
        val userOff = resolvePerformanceProfile(
            userAnimationsEnabled = false,
            animatorDurationScale = 1f,
            isPowerSaveMode = false,
            isLowRamDevice = false,
            cpuCores = 8,
        )
        for (p in listOf(systemOff, userOff)) {
            assertFalse(p.animationsEnabled)
            assertEquals(PerformanceTier.LOW_POWER, p.tier)
            assertFalse(p.allow3dScreenTransitions)
            assertFalse(p.allowTiltSensor)
        }
    }

    @Test
    fun phoneBitmapDimensionsClampAndRoundEven() {
        assertEquals(786 to 1572, PhoneScreenCanvas.bitmapDimensions(2.0f))
        assertEquals(786 to 1572, PhoneScreenCanvas.bitmapDimensions(3.5f))
        assertEquals(590 to 1180, PhoneScreenCanvas.bitmapDimensions(1.5f))
        assertEquals(492 to 982, PhoneScreenCanvas.bitmapDimensions(1.25f))
        assertEquals(394 to 786, PhoneScreenCanvas.bitmapDimensions(0.5f))
    }
}
