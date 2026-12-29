package org.roto.data

import org.junit.Assert.assertTrue
import org.junit.Test

class RotoValidatorTest {
    private val weekdays = listOf("monday", "tuesday", "wednesday", "thursday", "friday")

    private fun data(
        start: String = "08:30",
        end: String = "09:15",
        day: String = "monday"
    ): RotoData {
        val days = weekdays.associateWith { DayDefinition(slots = emptyList()) }.toMutableMap()
        days[day] = DayDefinition(
            slots = listOf(
                SlotItem(label = "1", text = "Maths", startTime = start, endTime = end)
            )
        )
        return RotoData(schemaVersion = "1.0", rotaName = "Test School", days = days)
    }

    @Test
    fun `accepts a valid five day school timetable`() {
        assertTrue(RotoValidator.validate(data()).isEmpty())
    }

    @Test
    fun `rejects invalid time format`() {
        assertTrue(RotoValidator.validate(data(start = "8:30")).any { it.contains("invalid start_time") })
    }

    @Test
    fun `rejects time values with seconds`() {
        assertTrue(RotoValidator.validate(data(start = "08:30:00")).any { it.contains("invalid start_time") })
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
    fun `rejects missing weekdays`() {
        val incomplete = RotoData(
            schemaVersion = "1.0",
            rotaName = "Test School",
            days = mapOf("monday" to DayDefinition())
        )
        assertTrue(RotoValidator.validate(incomplete).any { it.contains("Missing school day") })
    }

    @Test
    fun `rejects case insensitive duplicate weekdays`() {
        val duplicate = data().copy(
            days = data().days + ("Monday" to DayDefinition())
        )
        assertTrue(RotoValidator.validate(duplicate).any { it.contains("defined more than once") })
    }

    @Test
    fun `rejects overlapping lessons`() {
        val overlapping = data().copy(
            days = data().days + ("monday" to DayDefinition(
                slots = listOf(
                    SlotItem("1", "Maths", "08:30", "09:15"),
                    SlotItem("2", "Physics", "09:00", "09:45")
                )
            ))
        )
        assertTrue(RotoValidator.validate(overlapping).any { it.contains("overlapping lessons") })
    }

    @Test
    fun `accepts an empty weekday when all weekdays are present`() {
        val emptyDays = weekdays.associateWith { DayDefinition(slots = emptyList()) }
        assertTrue(RotoValidator.validate(
            RotoData(schemaVersion = "1.0", rotaName = "Test School", days = emptyDays)
        ).isEmpty())
    }
}
