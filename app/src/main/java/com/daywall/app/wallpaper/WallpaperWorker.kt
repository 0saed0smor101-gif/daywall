package com.daywall.app.wallpaper

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Rect
import android.hardware.display.DisplayManager
import android.util.DisplayMetrics
import android.util.Log
import android.view.Display
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.daywall.app.core.ONCE
import com.daywall.app.core.dueOn
import com.daywall.app.data.TaskStore
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.TimeUnit
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

object WallpaperSync {
    const val WORK_NAME = "wallpaper-sync"

    fun request(context: Context) {
        WorkManager.getInstance(context).enqueueUniqueWork(
            WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            OneTimeWorkRequestBuilder<WallpaperWorker>().build(),
        )
    }

    /** Redraws just after the next midnight. That run then schedules the following one. */
    fun scheduleMidnight(context: Context, today: LocalDate) {
        val next = today.plusDays(1)
        val at = next.atStartOfDay(ZoneId.systemDefault()).toInstant()
        val delay = Duration.between(Instant.now(), at).plusSeconds(5)
        WorkManager.getInstance(context).enqueueUniqueWork(
            // Named per day, so a run never replaces (and cancels) itself.
            "midnight-${next.toEpochDay()}",
            ExistingWorkPolicy.KEEP,
            OneTimeWorkRequestBuilder<WallpaperWorker>()
                .setInitialDelay(delay.toMillis().coerceAtLeast(0), TimeUnit.MILLISECONDS)
                .build(),
        )
    }
}

/** Redraws the home and lock wallpaper from the latest saved tasks. */
class WallpaperWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.Default) {
        // REPLACE cannot interrupt a running setBitmap call, so writes are serialized here.
        lock.withLock {
            try {
                apply()
                Result.success()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("DAYWALL", "Wallpaper update failed", e)
                Result.failure()
            }
        }
    }

    @Suppress("DEPRECATION") // getRealMetrics: the only size call that works without a window on API 26+.
    private fun apply() {
        val manager = WallpaperManager.getInstance(applicationContext)
        check(manager.isWallpaperSupported && manager.isSetWallpaperAllowed) { "Wallpaper changes not allowed" }

        val metrics = DisplayMetrics()
        applicationContext.getSystemService(DisplayManager::class.java)
            .getDisplay(Display.DEFAULT_DISPLAY)
            .getRealMetrics(metrics)
        val width = minOf(metrics.widthPixels, metrics.heightPixels)
        val height = maxOf(metrics.widthPixels, metrics.heightPixels)

        val store = TaskStore.get(applicationContext)
        val all = store.tasks.value
        val today = LocalDate.now()
        val due = all.dueOn(today)
        // The two screens differ: only the home screen list moves up as it grows.
        for (flag in listOf(WallpaperManager.FLAG_SYSTEM, WallpaperManager.FLAG_LOCK)) {
            val bitmap = WallpaperRenderer.render(
                store.title.value, due, today, width, height,
                home = flag == WallpaperManager.FLAG_SYSTEM,
            )
            try {
                manager.setBitmap(bitmap, Rect(0, 0, width, height), true, flag)
            } finally {
                bitmap.recycle()
            }
        }
        store.drawnDay = today.toEpochDay()
        if (all.any { it.days != ONCE }) WallpaperSync.scheduleMidnight(applicationContext, today)
    }

    private companion object {
        val lock = Mutex()
    }
}
