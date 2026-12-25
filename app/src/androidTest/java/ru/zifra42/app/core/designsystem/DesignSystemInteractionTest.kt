package ru.zifra42.app.core.designsystem

import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DesignSystemInteractionTest {
    @get:Rule val ui = createComposeRule()

    @Test
    fun sliderCommitsLastEmittedValueEvenBeforeParentEchoesIt_andNotOnCancel() {
        val changes = mutableListOf<Float>()
        val finishes = mutableListOf<Float>()
        ui.setContent {
            ZifraTheme(animationsEnabled = false, hapticsEnabled = false) {
                // Deliberately do not feed emitted values back into this controlled component.
                ZifraSlider(
                    value = 0.5f,
                    onValueChange = { changes.add(it) },
                    onValueChangeFinished = { finishes.add(it) },
                    valueRange = 0f..1f,
                    modifier = Modifier.width(240.dp).testTag("slider"),
                )
            }
        }
        val slider = ui.onNodeWithTag("slider")
        for ((index, toRight) in listOf(true, false).withIndex()) {
            slider.performTouchInput {
                val left = Offset(width * 0.15f, centerY)
                val right = Offset(width * 0.85f, centerY)
                if (toRight) swipe(left, right, 220) else swipe(right, left, 220)
            }
            ui.runOnIdle {
                assertEquals(index + 1, finishes.size)
                assertEquals(changes.last(), finishes.last(), 0.0001f)
                assertTrue(if (toRight) finishes.last() > 0.7f else finishes.last() < 0.3f)
            }
        }
        slider.performTouchInput {
            down(Offset(width * 0.15f, centerY))
            moveTo(Offset(width * 0.6f, centerY))
            moveTo(Offset(width * 0.8f, centerY))
            cancel()
        }
        ui.runOnIdle { assertEquals("Canceled gesture must not commit", 2, finishes.size) }
    }

    @Test
    fun segmentedThumbIsDrawnUnderSelectedItemInBothLayoutDirections() {
        val direction = mutableStateOf(LayoutDirection.Ltr)
        val selected = mutableStateOf(0)
        ui.setContent {
            ZifraTheme(animationsEnabled = false, hapticsEnabled = false) {
                CompositionLocalProvider(LocalLayoutDirection provides direction.value) {
                    ZifraSegmentedControl(
                        listOf(0, 1, 2), selected.value, label = { "" }, onSelect = {},
                        modifier = Modifier.width(240.dp).testTag("segments"),
                    )
                }
            }
        }
        for (dir in listOf(LayoutDirection.Ltr, LayoutDirection.Rtl)) {
            for (index in 0..2) {
                ui.runOnIdle { direction.value = dir; selected.value = index }
                val pixels = ui.onNodeWithTag("segments").captureToImage().toPixelMap()
                for (column in 0..2) {
                    val x = (2 * column + 1) * pixels.width / 6
                    val selectedColumn = if (dir == LayoutDirection.Ltr) index else 2 - index
                    val expected = if (column == selectedColumn) GraphiteDark.surfaceSelected else GraphiteDark.surfaceElevated
                    assertEquals("direction=$dir selection=$index physical column=$column",
                        expected.toArgb(), pixels[x, pixels.height / 2].toArgb())
                }
            }
        }
    }
}
