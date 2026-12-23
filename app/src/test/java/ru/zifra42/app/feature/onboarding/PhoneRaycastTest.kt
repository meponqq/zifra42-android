package ru.zifra42.app.feature.onboarding

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.zifra42.app.core.model.ZifraPalette

class PhoneRaycastTest {
    @Test
    fun centerTapHitsDisplayCenter() {
        val hit = raycastCockpit(
            px = 500f,
            py = 500f,
            width = 1000f,
            height = 1000f,
            rotX = 0f,
            rotY = 0f,
            rotZ = 0f,
            cameraZ = computeCockpitCameraZ(1000f, 1000f, 0f, 0f),
        )
        assertTrue(hit is PhoneHit.Screen)
        val screen = hit as PhoneHit.Screen
        assertEquals(0.5f, screen.u, 0.01f)
        assertEquals(0.5f, screen.v, 0.01f)
    }

    @Test
    fun farCornerTapMissesHandset() {
        val hit = raycastCockpit(
            px = 20f,
            py = 20f,
            width = 1000f,
            height = 1000f,
            rotX = 0f,
            rotY = 0f,
            rotZ = 0f,
            cameraZ = computeCockpitCameraZ(1000f, 1000f, 0f, 0f),
        )
        assertEquals(PhoneHit.Miss, hit)
    }

    @Test
    fun step2EiosTabsMapToIndices0To3() {
        val v = 124f / PhoneScreenCanvas.LOGICAL_H
        for (i in 0..3) {
            val u = (62f + i * 89f) / PhoneScreenCanvas.LOGICAL_W
            val action = resolveScreenAction(step = 2, u = u, v = v, focusedPairIndex = 0, showBells = false)
            assertEquals(PhoneScreenAction.SelectEiosTab(i), action)
        }
    }

    @Test
    fun step3AllSixPaletteCardsMapCorrectly() {
        val expected = listOf(
            ZifraPalette.OBSIDIAN,
            ZifraPalette.SAPPHIRE,
            ZifraPalette.GRAPHITE,
            ZifraPalette.EMERALD,
            ZifraPalette.TERRACOTTA,
            ZifraPalette.RUBY,
        )
        expected.forEachIndexed { idx, palette ->
            val col = idx % 2
            val row = idx / 2
            val u = (14f + col * 188f + 88f) / PhoneScreenCanvas.LOGICAL_W
            val v = (378f + row * 107f + 48f) / PhoneScreenCanvas.LOGICAL_H
            val action = resolveScreenAction(step = 3, u = u, v = v, focusedPairIndex = 0, showBells = false)
            assertEquals(PhoneScreenAction.SelectPalette(palette), action)
        }
    }

    @Test
    fun bottomDockTapsJumpAcrossSteps() {
        val v = 0.94f
        assertEquals(PhoneScreenAction.JumpToStep(0), resolveScreenAction(0, 0.2f, v, 0, false))
        assertEquals(PhoneScreenAction.JumpToStep(2), resolveScreenAction(0, 0.5f, v, 0, false))
        assertEquals(PhoneScreenAction.JumpToStep(3), resolveScreenAction(2, 0.8f, v, 0, false))
    }

    @Test
    fun step1SingleSheetHitZonesMatchBellsAndDetail() {
        val dimTopV = 120f / PhoneScreenCanvas.LOGICAL_H
        assertEquals(PhoneScreenAction.ToggleBells, resolveScreenAction(1, 0.5f, dimTopV, 0, true))
        val closeX = 356f / PhoneScreenCanvas.LOGICAL_W
        val closeV = 248f / PhoneScreenCanvas.LOGICAL_H
        assertEquals(PhoneScreenAction.ToggleBells, resolveScreenAction(1, closeX, closeV, 0, true))
        val ctaV = 684f / PhoneScreenCanvas.LOGICAL_H
        assertEquals(PhoneScreenAction.ToggleBells, resolveScreenAction(1, 0.5f, ctaV, 0, false))
        val pair2V = 415f / PhoneScreenCanvas.LOGICAL_H
        assertEquals(PhoneScreenAction.SelectPair(0), resolveScreenAction(1, 0.5f, pair2V, 0, true))
        val pair3V = 492f / PhoneScreenCanvas.LOGICAL_H
        assertEquals(PhoneScreenAction.SelectPair(1), resolveScreenAction(1, 0.5f, pair3V, 0, true))
        val pair4V = 542f / PhoneScreenCanvas.LOGICAL_H
        assertEquals(PhoneScreenAction.SelectPair(2), resolveScreenAction(1, 0.5f, pair4V, 0, true))
        val pair5V = 592f / PhoneScreenCanvas.LOGICAL_H
        assertEquals(PhoneScreenAction.SelectPair(3), resolveScreenAction(1, 0.5f, pair5V, 0, true))
    }
}
