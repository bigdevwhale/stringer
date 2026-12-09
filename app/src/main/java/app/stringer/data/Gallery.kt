package app.stringer.data

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.File

/**
 * The phone's gallery, for what the correspondent wants to keep outside the paper: frames taken through
 * the app (#9) and the issue's pages (#10). They go into Pictures/Stringer. Android 9 needs the storage
 * permission for it; later ones don't.
 */
object Gallery {
    const val FOLDER = "Stringer"

    /** Android 9 asks for the storage permission before anything goes into the gallery. */
    val needsPermission: Boolean get() = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q

    /** A copy of [file] in the gallery as [name] (a JPEG); false if it couldn't be written. */
    fun save(context: Context, file: File, name: String): Boolean = runCatching {
        val r = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, name)
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/$FOLDER")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            } else {
                @Suppress("DEPRECATION")
                val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), FOLDER).apply { mkdirs() }
                @Suppress("DEPRECATION")
                put(MediaStore.Images.Media.DATA, File(dir, name).path)
            }
        }
        val uri = r.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return false
        try {
            (r.openOutputStream(uri) ?: error("no stream")).use { out -> file.inputStream().use { it.copyTo(out) } }
        } catch (e: Exception) {
            r.delete(uri, null, null)
            throw e
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) r.update(uri, ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }, null, null)
        true
    }.getOrDefault(false)
}
