package app.skindiary.data.record

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject

/** 拍好還沒儲存的放 cacheDir，儲存後移到 filesDir/photos/（不備份） */
class PhotoStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val pendingDir get() = File(context.cacheDir, "pending")
    private val photoDir get() = File(context.filesDir, "photos")

    fun newPendingFile(): File {
        pendingDir.mkdirs()
        return File(pendingDir, "${System.currentTimeMillis()}-${System.nanoTime()}.jpg")
    }

    fun photo(name: String): File = File(photoDir, name)

    fun keep(pending: File): String {
        photoDir.mkdirs()
        val target = photo(pending.name)
        pending.copyTo(target, overwrite = true)
        pending.delete()
        return target.name
    }

    fun delete(name: String) {
        photo(name).delete()
    }
}
