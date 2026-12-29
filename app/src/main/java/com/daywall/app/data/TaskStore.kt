package com.daywall.app.data

import android.content.Context
import com.daywall.app.core.Task
import com.daywall.app.core.TaskCodec
import com.daywall.app.wallpaper.WallpaperSync
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Single source of truth: the app and the wallpaper worker both read from here. */
class TaskStore private constructor(private val context: Context) {
    private val prefs = context.getSharedPreferences("daywall", Context.MODE_PRIVATE)
    private val state = MutableStateFlow(TaskCodec.decode(prefs.getString(KEY, "").orEmpty()))
    val tasks: StateFlow<List<Task>> = state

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

        @Volatile
        private var instance: TaskStore? = null

        fun get(context: Context): TaskStore = instance ?: synchronized(this) {
            instance ?: TaskStore(context.applicationContext).also { instance = it }
        }
    }
}
