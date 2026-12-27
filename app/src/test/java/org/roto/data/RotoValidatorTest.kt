package org.roto.data

import org.junit.Assert.assertTrue
import org.junit.Assert.assertFalse
import org.junit.Test

class RotoValidatorTest {
    private fun data(
        start: String = "08:30",
        end: String = "09:15",
        day: String = "monday"
    ) = RotoData(
        schemaVersion = "1.0",
        rotaName = "Test School",
        days = mapOf(
            day to DayDefinition(
                slots = listOf(
                    SlotItem(label = "1", text = "Maths", startTime = start, endTime = end)
                )
            )
        )
    )

    @Test
    fun `accepts a valid school timetable`() {
        assertTrue(RotoValidator.validate(data()).isEmpty())
    }

    @Test
    fun `rejects invalid time format`() {
        assertTrue(RotoValidator.validate(data(start = "8:30")).any { it.contains("invalid start_time") })
    }

    @Test
    fun `rejects lesson ending before it starts`() {
        assertTrue(RotoValidator.validate(data(start = "10:00", end = "09:15")).any { it.contains("end_time must be later") })
    }

    @Test
    fun `rejects non weekday keys`() {
        assertTrue(RotoValidator.validate(data(day = "saturday")).any { it.contains("Unknown day") })
    }

    @Test
    fun `accepts an empty school day`() {
        val emptyDay = RotoData(
            schemaVersion = "1.0",
            rotaName = "Test School",
            days = mapOf("monday" to DayDefinition(slots = emptyList()))
        )
        assertFalse(RotoValidator.validate(emptyDay).any { it.contains("no slots") })
    }
}
