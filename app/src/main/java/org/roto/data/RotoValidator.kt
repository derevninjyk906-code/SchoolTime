package org.roto.data

import java.time.LocalTime
import java.time.format.DateTimeParseException
import java.util.Locale

object RotoValidator {
    private val weekdays = listOf("monday", "tuesday", "wednesday", "thursday", "friday")

    fun validate(data: RotoData): List<String> {
        val issues = mutableListOf<String>()
        if (data.rotaName.isBlank()) issues += "school_name is missing or blank."
        if (data.days.isEmpty()) issues += "Add all five school days (monday to friday)."

        val normalizedDays = data.days.entries.groupBy { it.key.lowercase(Locale.ROOT) }
        normalizedDays.filterValues { it.size > 1 }.keys.forEach { day ->
            issues += "Day '$day' is defined more than once (day names are case-insensitive)."
        }

        val suppliedDays = normalizedDays.keys
        (weekdays - suppliedDays).forEach { day ->
            issues += "Missing school day '$day'. Add all five weekdays."
        }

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

            val parsedSlots = definition.slots.mapNotNull { lesson ->
                val start = parseTime(lesson.startTime)
                val end = parseTime(lesson.endTime)
                if (start != null && end != null && end.isAfter(start)) start to end else null
            }
            if (parsedSlots.zipWithNext().any { (a, b) -> b.first.isBefore(a.first) }) {
                issues += "$day lessons must be ordered by start_time."
            }
            val chronological = parsedSlots.sortedBy { it.first }
            if (chronological.zipWithNext().any { (a, b) -> b.first.isBefore(a.second) }) {
                issues += "$day contains overlapping lessons."
            }
        }
        return issues
    }

    private fun parseTime(value: String) =
        if (value.matches(Regex("""(?:[01]\\d|2[0-3]):[0-5]\\d"""))) {
            try {
                LocalTime.parse(value)
            } catch (_: DateTimeParseException) {
                null
            }
        } else {
            null
        }
}
