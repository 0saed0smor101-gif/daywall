package com.daywall.app.core

import java.time.DayOfWeek
import java.time.LocalDate

/** Bit mask of weekdays, bit 0 = Monday ... bit 6 = Sunday. */
const val ONCE = 0
const val EVERY_DAY = 0b1111111

fun dayBit(day: DayOfWeek): Int = 1 shl (day.value - 1)

/** [doneOn] is the epoch day of completion, so a repeating task is open again the next day. */
data class Task(val id: Long, val title: String, val days: Int = ONCE, val doneOn: Long? = null) {
    fun isDone(today: LocalDate): Boolean = if (days == ONCE) doneOn != null else doneOn == today.toEpochDay()

    /** One-off tasks always show; repeating ones only on their days. */
    fun isDue(today: LocalDate): Boolean = days == ONCE || days and dayBit(today.dayOfWeek) != 0
}

fun List<Task>.dueOn(today: LocalDate): List<Task> = filter { it.isDue(today) }

private fun clean(title: String) = title.replace(Regex("\\s+"), " ").trim()

fun List<Task>.add(title: String, days: Int = ONCE): List<Task> {
    val t = clean(title)
    if (t.isEmpty()) return this
    return this + Task((maxOfOrNull { it.id } ?: 0L) + 1, t, days)
}

fun List<Task>.edit(id: Long, title: String, days: Int): List<Task> {
    val t = clean(title)
    if (t.isEmpty()) return this
    return map { if (it.id == id) it.copy(title = t, days = days) else it }
}

fun List<Task>.toggle(id: Long, today: LocalDate): List<Task> = map {
    if (it.id == id) it.copy(doneOn = if (it.isDone(today)) null else today.toEpochDay()) else it
}

fun List<Task>.delete(id: Long): List<Task> = filterNot { it.id == id }

const val DEFAULT_TITLE = "MY DAILY TASKS"
const val MAX_TITLE = 30

/** The wallpaper heading; a blank entry brings back the default. */
fun cleanHeading(title: String): String = clean(title).take(MAX_TITLE).trim().ifEmpty { DEFAULT_TITLE }

/** One task per line: id, done day, weekday mask, title. Titles never contain newlines (see [clean]). */
object TaskCodec {
    fun encode(tasks: List<Task>): String =
        tasks.joinToString("\n") { "${it.id}\t${it.doneOn ?: ""}\t${it.days}\t${it.title}" }

    fun decode(text: String): List<Task> = text.lineSequence().mapNotNull { line ->
        val parts = line.split('\t', limit = 4)
        val id = parts[0].toLongOrNull()
        val days = parts.getOrNull(2)?.toIntOrNull()
        if (parts.size == 4 && id != null && days != null) {
            Task(id, parts[3], days, parts[1].toLongOrNull())
        } else {
            null
        }
    }.toList()
}
