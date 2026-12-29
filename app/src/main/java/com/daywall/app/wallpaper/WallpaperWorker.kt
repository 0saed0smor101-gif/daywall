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
import com.daywall.app.data.TaskStore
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
        val bitmap = WallpaperRenderer.render(store.title.value, store.tasks.value, width, height)
        try {
            manager.setBitmap(
                bitmap,
                Rect(0, 0, width, height),
                true,
                WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK,
            )
        } finally {
            bitmap.recycle()
        }
    }

    private companion object {
        val lock = Mutex()
    }
}
