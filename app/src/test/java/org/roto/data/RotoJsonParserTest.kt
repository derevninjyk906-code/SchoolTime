package org.roto.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RotoJsonParserTest {
    private val validJson = """
        {
          "schema_version": "1.0",
          "school_name": "Test School",
          "notes": ["Bring notebook"],
          "days": {
            "monday": {
              "slots": [
                { "label": "1", "subject": "Maths", "start_time": "08:30", "end_time": "09:15", "room": "12" }
              ]
            },
            "tuesday": { "slots": [] },
            "wednesday": { "slots": [] },
            "thursday": { "slots": [] },
            "friday": { "slots": [] }
          }
        }
    """.trimIndent()

    @Test
    fun `parses a fixed weekday timetable`() {
        val data = RotoJsonParser.parse(validJson)
        assertEquals("Test School", data.rotaName)
        assertEquals(5, data.days.size)
        assertEquals("Maths", data.days.getValue("monday").slots.first().text)
        assertEquals("08:30", data.days.getValue("monday").slots.first().startTime)
        assertEquals("12", data.days.getValue("monday").slots.first().room)
    }

    @Test
    fun `rejects old rotating schema`() {
        val oldFormat = """{"schema_version":"0.3","rota_name":"Old","cycle":{"weeks":[]}}"""
        assertTrue(RotoJsonParser.parseOrNull(oldFormat) == null)
    }

    @Test
    fun `rejects unsupported schema version`() {
        val wrongVersion = validJson.replace("\"1.0\"", "\"0.3\"")
        assertTrue(RotoJsonParser.parseOrNull(wrongVersion) == null)
    }
}
