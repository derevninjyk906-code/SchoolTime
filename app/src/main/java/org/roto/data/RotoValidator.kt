package org.roto.data

import java.time.LocalTime
import java.time.format.DateTimeParseException
import java.util.Locale

object RotoValidator {
    private val weekdays = listOf("monday", "tuesday", "wednesday", "thursday", "friday")

    fun validate(data: RotoData): List<String> {
        val issues = mutableListOf<String>()
        if (data.rotaName.isBlank()) issues += "school_name is missing or blank."
        if (data.days.isEmpty()) issues += "Add at least one school day (monday to friday)."

        data.days.forEach { (day, definition) ->
            val key = day.lowercase(Locale.ROOT)
            if (key !in weekdays) {
                issues += "Unknown day '$day'. Use monday, tuesday, wednesday, thursday or friday."
            }
            definition.slots.forEachIndexed { index, lesson ->
                val label = "$day lesson ${index + 1}"
                if (lesson.label.isBlank()) issues += "$label is missing its lesson number."
                if (lesson.text.isBlank()) issues += "$label is missing its subject."
                val start = parseTime(lesson.startTime)
                val end = parseTime(lesson.endTime)
                if (start == null) issues += "$label has invalid start_time. Use HH:mm."
                if (end == null) issues += "$label has invalid end_time. Use HH:mm."
                if (start != null && end != null && !end.isAfter(start)) {
                    issues += "$label end_time must be later than start_time."
                }
            }
            val ordered = definition.slots.mapNotNull { parseTime(it.startTime) }
            if (ordered.zipWithNext().any { (a, b) -> b.isBefore(a) }) {
                issues += "$day lessons must be ordered by start_time."
            }
        }
        return issues
    }

    private fun parseTime(value: String) = try {
        LocalTime.parse(value)
    } catch (_: DateTimeParseException) {
        null
    }
}
