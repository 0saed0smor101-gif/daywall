package com.daywall.app.data

import android.content.Context
import com.daywall.app.core.DEFAULT_TITLE
import com.daywall.app.core.ONCE
import com.daywall.app.core.Task
import com.daywall.app.core.TaskCodec
import com.daywall.app.core.cleanHeading
import com.daywall.app.wallpaper.WallpaperSync
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Single source of truth: the app and the wallpaper worker both read from here. */
class TaskStore private constructor(private val context: Context) {
    private val prefs = context.getSharedPreferences("daywall", Context.MODE_PRIVATE)
    private val state = MutableStateFlow(TaskCodec.decode(prefs.getString(KEY, "").orEmpty()))
    val tasks: StateFlow<List<Task>> = state

    private val heading = MutableStateFlow(prefs.getString(TITLE_KEY, null) ?: DEFAULT_TITLE)
    val title: StateFlow<String> = heading

    private val day = MutableStateFlow(LocalDate.now())
    val today: StateFlow<LocalDate> = day

    /** Epoch day the wallpaper was last drawn for. */
    var drawnDay: Long
        get() = prefs.getLong(DRAWN_KEY, -1)
        set(value) = prefs.edit().putLong(DRAWN_KEY, value).apply()

    /** Called when the app comes to the front: redraws if the midnight update was missed. */
    fun refreshDay() {
        day.value = LocalDate.now()
        val repeats = state.value.any { it.days != ONCE }
        if (repeats && drawnDay != day.value.toEpochDay()) WallpaperSync.request(context)
    }

    @Synchronized
    fun setTitle(value: String) {
        val next = cleanHeading(value)
        if (next == heading.value) return
        prefs.edit().putString(TITLE_KEY, next).apply()
        heading.value = next
        WallpaperSync.request(context)
    }

    @Synchronized
    fun update(change: (List<Task>) -> List<Task>) {
        val next = change(state.value)
        if (next == state.value) return
        prefs.edit().putString(KEY, TaskCodec.encode(next)).apply()
        state.value = next
        WallpaperSync.request(context)
    }

    companion object {
        private const val KEY = "tasks"
        private const val TITLE_KEY = "title"
        private const val DRAWN_KEY = "drawnDay"

        @Volatile
        private var instance: TaskStore? = null

        fun get(context: Context): TaskStore = instance ?: synchronized(this) {
            instance ?: TaskStore(context.applicationContext).also { instance = it }
        }
    }
}
