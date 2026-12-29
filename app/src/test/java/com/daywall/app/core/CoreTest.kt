package com.daywall.app.core

import java.time.DayOfWeek
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CoreTest {
    private val sat = LocalDate.of(2027, 1, 2)
    private val oneLine = LineCounter { _, _, _ -> 1 }
    private fun many(n: Int) = (1..n).map { Task(it.toLong(), "مهمة $it", ONCE, if (it % 2 == 0) sat.toEpochDay() else null) }

    @Test fun addTrimsAndIgnoresBlank() {
        val list = emptyList<Task>().add("  قراءة \n كتاب ").add("   ")
        assertEquals(listOf(Task(1, "قراءة كتاب")), list)
    }

    @Test fun toggleTwiceRestores() {
        val list = many(2)
        assertTrue(list.toggle(1, sat)[0].isDone(sat))
        assertEquals(list, list.toggle(1, sat).toggle(1, sat))
    }

    @Test fun oneOffStaysDoneButRepeatingReopens() {
        val list = emptyList<Task>().add("a").add("b", EVERY_DAY).toggle(1, sat).toggle(2, sat)
        val tomorrow = sat.plusDays(1)
        assertTrue(list[0].isDone(tomorrow))
        assertTrue(list[1].isDone(sat))
        assertFalse(list[1].isDone(tomorrow))
    }

    @Test fun repeatingShowsOnlyOnItsDays() {
        val list = emptyList<Task>().add("a", dayBit(DayOfWeek.SATURDAY)).add("b")
        assertEquals(2, list.dueOn(sat).size)
        assertEquals(listOf("b"), list.dueOn(sat.plusDays(1)).map { it.title })
        assertEquals(2, list.dueOn(sat.plusDays(7)).size)
    }

    @Test fun editKeepsStateAndRejectsBlank() {
        val list = many(2)
        assertEquals(list[1].copy(title = "جديد", days = EVERY_DAY), list.edit(2, "جديد", EVERY_DAY)[1])
        assertEquals(list, list.edit(2, " ", ONCE))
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
        val list = many(3) + Task(9, "Buy milk | \\ 🥛", EVERY_DAY, 20000L)
        assertEquals(list, TaskCodec.decode(TaskCodec.encode(list)))
        assertEquals(emptyList<Task>(), TaskCodec.decode(""))
        assertEquals(emptyList<Task>(), TaskCodec.decode("garbage"))
    }

    @Test fun shortListFitsAtFullSize() {
        val layout = layoutWallpaper(many(4), 1080, 2400, lines = oneLine)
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

    @Test fun homeListRisesAfterFiveTasks() {
        fun top(n: Int) = layoutWallpaper(many(n), 1080, 2340, home = true, lines = oneLine).titleBaseline
        assertEquals(top(1), top(5), 0.01f)
        assertTrue(top(6) < top(5))
        assertTrue(top(7) < top(6))
        assertEquals(2340 * 0.14f, top(30), 0.01f)
    }

    @Test fun homeListStaysAboveSearchBarAndLockStaysBelowClock() {
        for (n in 0..40) {
            val home = layoutWallpaper(many(n), 1080, 2340, home = true, lines = oneLine)
            home.rows.forEach { assertTrue(it.textTop + it.height <= 2340 * HOME_BOTTOM) }
            assertEquals(2340 * 0.29f, layoutWallpaper(many(n), 1080, 2340, lines = oneLine).titleBaseline, 0.01f)
        }
        assertEquals(0, layoutWallpaper(many(13), 1080, 2340, home = true, lines = oneLine).hidden)
    }
}
