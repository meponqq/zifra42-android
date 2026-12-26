package ru.zifra42.app.feature.tour

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TourStepsTest {
    @Test
    fun `defaultTourSteps defines 5 unique concise steps across valid tabs`() {
        val allowedTabs = setOf("home", "eios", "profile")
        assertEquals(5, defaultTourSteps.size)
        assertEquals(5, defaultTourSteps.map { it.key }.toSet().size)
        defaultTourSteps.forEach { step ->
            assertTrue(step.route.isNotBlank())
            assertTrue(step.title.isNotBlank())
            assertTrue(step.text.isNotBlank())
            assertTrue(step.targetId.isNotBlank())
            assertTrue(step.tabKey in allowedTabs)
        }
        assertTrue(defaultTourSteps.any { it.key == "notify" && it.showPermissionSetup })
        assertTrue(defaultTourSteps.last().showMotionToggle)
    }
}
