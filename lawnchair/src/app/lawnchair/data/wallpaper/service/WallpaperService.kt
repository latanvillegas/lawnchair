package app.lawnchair.data.wallpaper.service

import android.app.WallpaperManager
import android.content.Context
import android.graphics.drawable.BitmapDrawable
import android.util.Log
import androidx.core.graphics.drawable.toBitmap
import app.lawnchair.data.AppDatabase
import app.lawnchair.data.wallpaper.Wallpaper
import app.lawnchair.util.bitmapToByteArray
import com.android.launcher3.dagger.ApplicationContext
import com.android.launcher3.dagger.LauncherAppComponent
import com.android.launcher3.dagger.LauncherAppSingleton
import com.android.launcher3.util.DaggerSingletonObject
import com.android.launcher3.util.SafeCloseable
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

@LauncherAppSingleton
class WallpaperService @Inject constructor(
    @ApplicationContext private val context: Context,
) : SafeCloseable {

    val dao = AppDatabase.Companion.INSTANCE.get(context).wallpaperDao()

    private val wallpaperMutex = Mutex()

    suspend fun saveWallpaper(wallpaperManager: WallpaperManager, onlyIfEmpty: Boolean = false) {
        try {
            withContext(Dispatchers.IO) {
                wallpaperMutex.withLock {
                    val existingWallpapers = loadTopWallpapersLocked()
                    if (onlyIfEmpty && existingWallpapers.isNotEmpty()) return@withLock

                    val wallpaperDrawable = wallpaperManager.drawable as? BitmapDrawable
                        ?: return@withLock
                    val currentBitmap = wallpaperDrawable.toBitmap()
                    val byteArray = bitmapToByteArray(currentBitmap)
                    saveWallpaperLocked(byteArray, existingWallpapers)
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("WallpaperChange", "Error detecting wallpaper change: ${e.message}")
        }
    }

    private fun calculateChecksum(imageData: ByteArray): String {
        return MessageDigest.getInstance("MD5")
            .digest(imageData)
            .joinToString("") { "%02x".format(it) }
    }

    private suspend fun saveWallpaperLocked(imageData: ByteArray, existingWallpapers: List<Wallpaper>) {
        val timestamp = System.currentTimeMillis()

        val checksum = calculateChecksum(imageData)

        if (existingWallpapers.any { it.checksum == checksum }) {
            Log.d("WallpaperService", "Wallpaper already exists with checksum: $checksum")
            return
        }
        val imagePath = saveImageToAppStorage(imageData)
        if (existingWallpapers.size < 4) {
            val wallpaper = Wallpaper(
                imagePath = imagePath,
                rank = existingWallpapers.size,
                timestamp = timestamp,
                checksum = checksum,
            )
            dao.insert(wallpaper)
        } else {
            val lowestRankedWallpaper = existingWallpapers.minByOrNull { it.timestamp }

            if (lowestRankedWallpaper != null) {
                dao.deleteWallpaper(lowestRankedWallpaper.id)
                deleteWallpaperFile(lowestRankedWallpaper.imagePath)
            }

            for (wallpaper in existingWallpapers) {
                if (wallpaper.rank >= (lowestRankedWallpaper?.rank ?: 0)) {
                    dao.updateRank(wallpaper.rank)
                }
            }

            val wallpaper = Wallpaper(
                imagePath = imagePath,
                rank = 0,
                timestamp = timestamp,
                checksum = checksum,
            )
            dao.insert(wallpaper)
        }
    }

    suspend fun updateWallpaperRank(selectedWallpaper: Wallpaper) = withContext(Dispatchers.IO) {
        wallpaperMutex.withLock {
            val topWallpapers = loadTopWallpapersLocked()
            val currentTime = System.currentTimeMillis()

            dao.updateWallpaper(selectedWallpaper.id, rank = 0, timestamp = currentTime)

            for (wallpaper in topWallpapers) {
                if (wallpaper.id != selectedWallpaper.id) {
                    dao.updateRank(wallpaper.rank)
                }
            }
        }
    }

    suspend fun loadTopWallpapers(): List<Wallpaper> = withContext(Dispatchers.IO) {
        wallpaperMutex.withLock { loadTopWallpapersLocked() }
    }

    /**
     * Returns the most recent wallpapers. Entries whose image can't be read are removed: a backup
     * contains the list but not the images. Called only with wallpaperMutex held, on the IO dispatcher.
     */
    private suspend fun loadTopWallpapersLocked(): List<Wallpaper> {
        val (readable, unreadable) = dao.getTopWallpapers().partition { File(it.imagePath).canRead() }
        unreadable.forEach { dao.deleteWallpaper(it.id) }
        return readable
    }

    private fun deleteWallpaperFile(imagePath: String) {
        val file = File(imagePath)
        if (file.exists()) {
            file.delete()
        }
    }

    private fun saveImageToAppStorage(imageData: ByteArray): String {
        val storageDir = File(context.filesDir, "wallpapers")
        if (!storageDir.exists()) {
            storageDir.mkdirs()
        }

        val imageHash = imageData.hashCode().toString()
        val imageFile = File(storageDir, "wallpaper_$imageHash.jpg")

        if (!imageFile.exists()) {
            FileOutputStream(imageFile).use { fos ->
                fos.write(imageData)
            }
        }

        return imageFile.absolutePath
    }

    override fun close() {
        // The Room database belongs to AppDatabase; this service owns no closeable resources.
    }
    companion object {
        @JvmField
        val INSTANCE = DaggerSingletonObject(LauncherAppComponent::getWallpaperService)
    }
}
