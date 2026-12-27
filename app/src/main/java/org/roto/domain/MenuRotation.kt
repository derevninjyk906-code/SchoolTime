package org.roto.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import org.roto.data.RotoData

data class SlotEntry(
    val label: String,
    val text: String,
    val tags: List<String>,
    val startTime: String = "",
    val endTime: String = "",
    val room: String? = null,
    val teacher: String? = null
)

enum class DayDataSource { WEEKLY }

data class DayResult(
    val date: LocalDate,
    val dayOfWeek: DayOfWeek,
    val formattedDate: String,
    val slots: List<SlotEntry>,
    val notes: List<String>,
    val specialEvents: List<String>,
    val globalNotes: List<String>,
    val isClosed: Boolean,
    val closedReason: String?,
    val weekId: String?,
    val weekCommencing: LocalDate?,
    val source: DayDataSource
)

private val displayFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("EEEE d MMM yyyy", Locale.ROOT)

/** Resolves a fixed Monday-Friday school timetable. There is no rotation or date-based cycle. */
fun getMenuForDate(data: RotoData, targetDate: LocalDate): DayResult? {
    val dayKey = targetDate.dayOfWeek.name.lowercase(Locale.ROOT)
    val definition = data.days.entries.firstOrNull {
        it.key.equals(dayKey, ignoreCase = true)
    }?.value ?: return null

    return DayResult(
        date = targetDate,
        dayOfWeek = targetDate.dayOfWeek,
        formattedDate = displayFormatter.withLocale(Locale.getDefault()).format(targetDate),
        slots = definition.slots.map { lesson ->
            SlotEntry(
                label = lesson.label,
                text = lesson.text,
                tags = emptyList(),
                startTime = lesson.startTime,
                endTime = lesson.endTime,
                room = lesson.room,
                teacher = lesson.teacher
            )
        },
        notes = definition.notes,
        specialEvents = emptyList(),
        globalNotes = data.notes,
        isClosed = false,
        closedReason = null,
        weekId = null,
        weekCommencing = null,
        source = DayDataSource.WEEKLY
    )
}
