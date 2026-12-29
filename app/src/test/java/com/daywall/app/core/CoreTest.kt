package com.daywall.app.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CoreTest {
    private val oneLine = LineCounter { _, _, _ -> 1 }
    private fun many(n: Int) = (1..n).map { Task(it.toLong(), "مهمة $it", it % 2 == 0) }

    @Test fun addTrimsAndIgnoresBlank() {
        val list = emptyList<Task>().add("  قراءة \n كتاب ").add("   ")
        assertEquals(listOf(Task(1, "قراءة كتاب")), list)
    }

    @Test fun toggleTwiceRestores() {
        val list = many(2)
        assertTrue(list.toggle(1)[0].done)
        assertEquals(list, list.toggle(1).toggle(1))
    }

    @Test fun renameKeepsStateAndRejectsBlank() {
        val list = many(2)
        assertEquals(Task(2, "جديد", true), list.rename(2, "جديد")[1])
        assertEquals(list, list.rename(2, " "))
    }

    @Test fun deleteThenAddKeepsIdsUnique() {
        val list = many(3).delete(2).add("x")
        assertEquals(listOf(1L, 3L, 4L), list.map { it.id })
    }

    @Test fun headingIsCleanedAndNeverBlank() {
        assertEquals("مهام اليوم", cleanHeading("  مهام \n اليوم "))
        assertEquals(DEFAULT_TITLE, cleanHeading("   "))
        assertTrue(cleanHeading("a".repeat(100)).length == MAX_TITLE)
    }

    @Test fun codecRoundTrip() {
        val list = many(3) + Task(9, "Buy milk | \\ 🥛", true)
        assertEquals(list, TaskCodec.decode(TaskCodec.encode(list)))
        assertEquals(emptyList<Task>(), TaskCodec.decode(""))
        assertEquals(emptyList<Task>(), TaskCodec.decode("garbage"))
    }

    @Test fun shortListFitsAtFullSize() {
        val layout = layoutWallpaper(many(4), 1080, 2400, oneLine)
        assertEquals(4, layout.rows.size)
        assertEquals(0, layout.hidden)
        assertEquals(1080 * 0.058f, layout.textSize, 0.01f)
    }

    @Test fun longListShrinksThenReportsHidden() {
        for ((w, h) in listOf(720 to 1280, 1080 to 2400, 1440 to 3200, 1812 to 2176)) {
            for (n in 0..60) {
                val l = layoutWallpaper(many(n), w, h) { _, _, _ -> if (n % 2 == 0) 1 else 2 }
                assertEquals(n, l.rows.size + l.hidden)
                l.rows.forEach { assertTrue(it.textTop + it.height <= h * 0.86f) }
                if (l.hidden > 0) assertTrue(l.moreTop + l.textSize * LINE_HEIGHT <= h * 0.86f)
            }
        }
    }
}
