package app.stringer.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import app.stringer.domain.Editor
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.random.Random

/** Everything that changes the paper: telegrams sent and swapped, frames filed, moved and binned. */
class Newsroom(private val context: Context, private val db: StringerDatabase, private val settings: SettingsStore, val catalogue: Catalogue) {
    private val dao get() = db.shots()

    /** "I'm going out": the editor sends a telegram for the weather reported. */
    suspend fun telegram(weather: Weather?, at: LocalDateTime = LocalDateTime.now(), random: Random = Random.Default): Assignment? {
        val s = settings.now()
        val a = Editor.pick(catalogue, dao.all(), s.skipped, weather, at, s.daily, random) ?: return null
        settings.update { it.copy(telegram = Telegram(a.id, System.currentTimeMillis(), weather?.code.orEmpty(), 0)) }
        return a
    }

    /**
     * An urgent flash for the evening light, once a day at most. It comes on top of the walk's own
     * telegram, in a hand of its own, so neither takes the other's place (#11).
     */
    suspend fun flash(at: LocalDateTime = LocalDateTime.now(), random: Random = Random.Default): Assignment? {
        val s = settings.now()
        val day = LocalDate.now().toEpochDay()
        if (s.flashDay == day) return null
        val skipped = s.skipped + s.telegram.id
        val a = Editor.pick(catalogue, dao.all(), skipped, Weather.code(s.telegram.weather), at, s.daily, random, eveningOnly = true) ?: return null
        settings.update { it.copy(flashTg = Telegram(a.id, System.currentTimeMillis(), it.telegram.weather, 0, flash = true), flashDay = day) }
        return a
    }

    private fun Settings.hand(flash: Boolean) = if (flash) flashTg else telegram
    private fun Settings.hand(flash: Boolean, t: Telegram) = if (flash) copy(flashTg = t) else copy(telegram = t)

    /** One swap per telegram: the editor grumbles and sends another. [flash] for the evening's. */
    suspend fun swap(flash: Boolean = false, at: LocalDateTime = LocalDateTime.now(), random: Random = Random.Default): Assignment? {
        val s = settings.now()
        val t = s.hand(flash)
        if (!t.open || t.swaps >= SWAPS) return null
        val skipped = s.skipped + t.id
        val other = s.hand(!flash).id
        val a = Editor.pick(catalogue, dao.all(), skipped + other, Weather.code(t.weather), at, s.daily, random, eveningOnly = t.flash) ?: return null
        settings.update { it.hand(flash, t.copy(id = a.id, swaps = t.swaps + 1)).copy(skipped = skipped) }
        return a
    }

    /** Back home without a frame: the telegram is put away, no harm done. */
    suspend fun dismiss(flash: Boolean = false) = settings.update { it.hand(flash, Telegram(flash = flash)) }

    /** A frame for the telegram in hand goes to the paper, and the telegram is closed. */
    suspend fun file(photo: String, caption: String, fallback: Boolean, flash: Boolean = false): Long {
        val s = settings.now()
        val t = s.hand(flash)
        val a = catalogue[t.id]
        val id = dao.insert(
            Shot(
                assignment = a?.id.orEmpty(), rubric = (a?.rubric ?: Rubric.READERS).name, photo = photo,
                caption = caption.trim(), fallback = fallback, weather = t.weather,
            ),
        )
        settings.update { it.hand(flash, Telegram(flash = flash)) }
        return id
    }

    /** The frame moved to another rubric, when the editor's didn't fit what was shot (#18). */
    suspend fun rubric(id: Long, r: Rubric) {
        val s = dao.get(id) ?: return
        dao.update(s.copy(rubric = r.name))
    }

    /** A letter to the editor: any frame, no telegram needed. */
    suspend fun letter(photo: String, caption: String): Long = dao.insert(Shot(rubric = Rubric.READERS.name, photo = photo, caption = caption.trim()))

    /**
     * The correspondent's own article: a headline, the text, and a photo if there is one. With [id]
     * the article is rewritten in place; a photo it no longer uses goes to the bin.
     */
    suspend fun article(id: Long?, headline: String, body: String, photo: String): Long {
        val old = id?.let { dao.get(it) }
        if (old == null) return dao.insert(Shot(rubric = Rubric.READERS.name, photo = photo, caption = headline.trim(), body = body.trim()))
        dao.update(old.copy(photo = photo, caption = headline.trim(), body = body.trim()))
        if (old.photo != photo) Photos.delete(context, old.photo)
        return old.id
    }

    /** A frame for an investigation's slot; a frame already there is replaced. */
    suspend fun fileCase(case: String, slot: String, photo: String, caption: String): Long {
        dao.all().filter { it.case == case && it.slot == slot }.forEach { bin(it.id) }
        return dao.insert(Shot(case = case, slot = slot, photo = photo, caption = caption.trim()))
    }

    suspend fun caption(id: Long, caption: String) {
        val s = dao.get(id) ?: return
        dao.update(s.copy(caption = caption.trim()))
    }

    /** This one frame goes in without the screen, or back under it. */
    suspend fun plain(id: Long, on: Boolean) {
        val s = dao.get(id) ?: return
        dao.update(s.copy(plain = on))
    }

    /** Onto the front page of its week, taking the place of whatever was there. */
    suspend fun front(id: Long) {
        val s = dao.get(id) ?: return
        val week = Editor.week(s.at)
        dao.clearFront(Editor.weekStart(week), Editor.weekEnd(week))
        dao.update(s.copy(front = true))
    }

    /** Into the bin, with its photo. */
    suspend fun bin(id: Long) {
        val s = dao.get(id) ?: return
        dao.delete(id)
        Photos.delete(context, s.photo)
    }

    companion object {
        const val SWAPS = 1
    }
}

object Photos {
    fun dir(context: Context) = File(context.filesDir, "photos").apply { mkdirs() }
    fun file(context: Context, name: String) = File(dir(context), name)
    fun fresh(context: Context, prefix: String = "s"): File = file(context, "$prefix-${System.currentTimeMillis()}.jpg")

    /** A frame cropped by the correspondent (#12): the paper prints it in its own shape, not cut again. */
    fun cropped(name: String) = name.startsWith("c-")

    /** The frame a photo shows in: [own] for the place, or the photo's own shape when it was cropped (#12). */
    fun frame(context: Context, name: String, own: Float): Float =
        if (cropped(name)) aspect(context, name)?.coerceIn(0.6f, 1.8f) ?: own else own

    private val aspects = java.util.concurrent.ConcurrentHashMap<String, Float>()

    /** Width over height of a photo, read from its header once; null when it can't be read. */
    fun aspect(context: Context, name: String): Float? = aspects[name] ?: runCatching {
        val o = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
        android.graphics.BitmapFactory.decodeFile(file(context, name).path, o)
        (o.outWidth.toFloat() / o.outHeight).takeIf { o.outWidth > 0 && o.outHeight > 0 }
    }.getOrNull()?.also { aspects[name] = it }

    /**
     * A photo picked from the phone's gallery, copied into the photos folder: upright, no more than
     * [MAX] on its long side, saved afresh as a JPEG. The original's metadata (the place it was taken
     * among it) stays behind. Null if it can't be read.
     */
    fun import(context: Context, uri: Uri): String? = runCatching {
        val r = context.contentResolver
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        // Bounds only: decodeStream returns null here by design, the size lands in [o].
        (r.openInputStream(uri) ?: return null).use { BitmapFactory.decodeStream(it, null, o) }
        if (o.outWidth <= 0 || o.outHeight <= 0) return null
        var s = 1
        while (maxOf(o.outWidth, o.outHeight) / (s * 2) >= MAX) s *= 2
        val b = r.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = s }) } ?: return null
        val turn = runCatching {
            r.openInputStream(uri)?.use {
                when (ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            }
        }.getOrNull() ?: 0f
        val long = maxOf(b.width, b.height)
        val k = if (long > MAX) MAX.toFloat() / long else 1f
        val m = Matrix().apply { postScale(k, k); postRotate(turn) }
        val upright = if (turn == 0f && k == 1f) b else Bitmap.createBitmap(b, 0, 0, b.width, b.height, m, true)
        val f = fresh(context)
        f.outputStream().use { upright.compress(Bitmap.CompressFormat.JPEG, 92, it) }
        f.name
    }.getOrNull()

    private const val MAX = 2000

    /**
     * The part of [b] inside a crop frame of [ratio] (width / height), saved as a new photo (#7). The
     * photo covers the frame at [zoom] 1 and is shifted by [dx], [dy], both as parts of the frame's width.
     */
    fun crop(context: Context, b: Bitmap, ratio: Float, zoom: Float, dx: Float, dy: Float): String? = runCatching {
        val h = 1f / ratio
        val s = maxOf(1f / b.width, h / b.height) * zoom
        val left = ((b.width * s / 2 - 0.5f - dx) / s).toInt().coerceIn(0, b.width - 1)
        val top = ((b.height * s / 2 - h / 2 - dy) / s).toInt().coerceIn(0, b.height - 1)
        val w = (1f / s).toInt().coerceIn(1, b.width - left)
        val hh = (h / s).toInt().coerceIn(1, b.height - top)
        val out = Bitmap.createBitmap(b, left, top, w, hh)
        val f = fresh(context, "c")
        f.outputStream().use { out.compress(Bitmap.CompressFormat.JPEG, 92, it) }
        f.name
    }.getOrNull()

    fun delete(context: Context, name: String?) {
        if (name.isNullOrBlank()) return
        file(context, name).delete()
        File(context.cacheDir, "halftone").listFiles { f -> f.name.startsWith(name) }?.forEach { it.delete() }
    }
}

/** For tests and the demo: a wall-clock moment in the phone's zone. */
fun LocalDateTime.millis(zone: ZoneId = ZoneId.systemDefault()): Long = atZone(zone).toInstant().toEpochMilli()
