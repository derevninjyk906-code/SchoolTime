package org.roto.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.roto.data.RotoJsonParser

class MenuRotationTest {
    private val timetableJson = """
        {
          "schema_version": "1.0",
          "school_name": "SchoolTime Test",
          "days": {
            "monday": {
              "slots": [
                { "label": "1", "subject": "Maths", "start_time": "08:30", "end_time": "09:15", "room": "12" },
                { "label": "2", "subject": "History", "start_time": "09:25", "end_time": "10:10" }
              ]
            },
            "tuesday": { "slots": [] },
            "wednesday": { "slots": [{ "label": "1", "subject": "Physics", "start_time": "10:00", "end_time": "10:45" }] },
            "thursday": { "slots": [] },
            "friday": { "slots": [{ "label": "1", "subject": "English", "start_time": "08:30", "end_time": "09:15" }] }
          }
        }
    """.trimIndent()

    @Test
    fun `returns fixed Monday lessons without looking at calendar week`() {
        val data = RotoJsonParser.parse(timetableJson)
        val first = getMenuForDate(data, LocalDate.parse("2026-01-05"))
        val later = getMenuForDate(data, LocalDate.parse("2032-04-19"))

        assertNotNull(first)
        assertNotNull(later)
        assertEquals("Maths", first!!.slots.first().text)
        assertEquals(first.slots.first().text, later!!.slots.first().text)
        assertEquals("08:30", first.slots.first().startTime)
        assertEquals("09:15", first.slots.first().endTime)
        assertNull(first.weekId)
        assertEquals(DayDataSource.WEEKLY, first.source)
    }

    @Test
    fun `returns empty configured day and does not rotate to another subject`() {
        val data = RotoJsonParser.parse(timetableJson)
        val result = getMenuForDate(data, LocalDate.parse("2026-01-06"))

        assertNotNull(result)
        assertEquals(0, result!!.slots.size)
    }

    @Test
    fun `returns null for weekend`() {
        val data = RotoJsonParser.parse(timetableJson)
        assertNull(getMenuForDate(data, LocalDate.parse("2026-01-10")))
    }
}
