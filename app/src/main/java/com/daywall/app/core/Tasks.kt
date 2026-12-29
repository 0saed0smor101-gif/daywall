package com.daywall.app.core

data class Task(val id: Long, val title: String, val done: Boolean = false)

private fun clean(title: String) = title.replace(Regex("\\s+"), " ").trim()

fun List<Task>.add(title: String): List<Task> {
    val t = clean(title)
    if (t.isEmpty()) return this
    return this + Task((maxOfOrNull { it.id } ?: 0L) + 1, t)
}

fun List<Task>.rename(id: Long, title: String): List<Task> {
    val t = clean(title)
    if (t.isEmpty()) return this
    return map { if (it.id == id) it.copy(title = t) else it }
}

fun List<Task>.toggle(id: Long): List<Task> = map { if (it.id == id) it.copy(done = !it.done) else it }

fun List<Task>.delete(id: Long): List<Task> = filterNot { it.id == id }

const val DEFAULT_TITLE = "MY DAILY TASKS"
const val MAX_TITLE = 30

/** The wallpaper heading; a blank entry brings back the default. */
fun cleanHeading(title: String): String = clean(title).take(MAX_TITLE).trim().ifEmpty { DEFAULT_TITLE }

/** One task per line: id, done flag, title. Titles never contain newlines (see [clean]). */
object TaskCodec {
    fun encode(tasks: List<Task>): String =
        tasks.joinToString("\n") { "${it.id}\t${if (it.done) 1 else 0}\t${it.title}" }

    fun decode(text: String): List<Task> = text.lineSequence().mapNotNull { line ->
        val parts = line.split('\t', limit = 3)
        val id = parts[0].toLongOrNull()
        if (parts.size == 3 && id != null) Task(id, parts[2], parts[1] == "1") else null
    }.toList()
}
