package app.lawnchair.data.wallpaper.model

import android.app.Application
import android.app.WallpaperManager
import android.graphics.BitmapFactory
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.lawnchair.data.wallpaper.Wallpaper
import app.lawnchair.util.MainThreadInitializedObject
import app.lawnchair.wallpaper.WallpaperManagerCompat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class WallpaperViewModel private constructor(application: Application) : AndroidViewModel(application) {
    private val wallpaperManagerCompat = WallpaperManagerCompat.INSTANCE.get(application)

    /** The most recently used wallpapers, or null while they are being loaded. */
    val wallpapers: StateFlow<List<Wallpaper>?>
        field = MutableStateFlow<List<Wallpaper>?>(null)

    private val mutex = Mutex()

    private val listener = object : WallpaperManagerCompat.OnColorsChangedListener {
        override fun onColorsChanged() {
            viewModelScope.launch {
                mutex.withLock {
                    saveWallpaper(wallpaperManagerCompat.wallpaperManager)
                }
            }
        }
    }

    init {
        wallpaperManagerCompat.addOnChangeListener(listener)
    }

    private suspend fun saveWallpaper(wallpaperManager: WallpaperManager) {
        wallpaperManagerCompat.service.saveWallpaper(wallpaperManager)
        refreshWallpapers()
    }

    private suspend fun refreshWallpapers() {
        try {
            wallpapers.value = wallpaperManagerCompat.service.loadTopWallpapers()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("WallpaperViewModel", "Unable to load wallpaper history", e)
            if (wallpapers.value == null) wallpapers.value = emptyList()
        }
    }

    fun loadTopWallpapers() {
        viewModelScope.launch {
            mutex.withLock {
                refreshWallpapers()
            }
        }
    }

    // A user-requested wallpaper change can finish even when the popup has been dismissed.
    // The job owns only the wallpaper data; it never keeps a reference to the popup or activity.
    fun applyWallpaper(wallpaper: Wallpaper) = viewModelScope.launch {
        mutex.withLock {
            try {
                withContext(Dispatchers.IO) {
                    val bitmap = BitmapFactory.decodeFile(wallpaper.imagePath) ?: return@withContext
                    try {
                        wallpaperManagerCompat.wallpaperManager.setBitmap(
                            bitmap,
                            null,
                            true,
                            WallpaperManager.FLAG_SYSTEM,
                        )
                    } finally {
                        bitmap.recycle()
                    }
                    wallpaperManagerCompat.service.updateWallpaperRank(wallpaper)
                }
                refreshWallpapers()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("WallpaperViewModel", "Failed to set wallpaper", e)
            }
        }
    }

    override fun onCleared() {
        wallpaperManagerCompat.removeOnChangeListener(listener)
        super.onCleared()
    }

    companion object {
        /** Listens for new wallpapers as long as the process lives, so there is only one. */
        @JvmField
        val INSTANCE = MainThreadInitializedObject {
            WallpaperViewModel(it.applicationContext as Application)
        }
    }
}
