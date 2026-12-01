package io.appfactory.occludeck.platform

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import io.appfactory.occludeck.domain.model.OcclusionMask
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.max

/** Stores diagram / photo images in app-private storage (never touches the gallery). */
class ImageStore(private val context: Context) {
    private val dir: File get() = File(context.filesDir, "diagrams").apply { mkdirs() }

    fun saveBitmap(bitmap: Bitmap): String {
        val file = File(dir, "${UUID.randomUUID()}.jpg")
        FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, it) }
        return file.absolutePath
    }

    suspend fun importUri(uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            val sample = sampleSize(bounds.outWidth, bounds.outHeight, MAX_DIM)
            val options = BitmapFactory.Options().apply { inSampleSize = sample }
            val decoded =
                context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
                    ?: return@runCatching null
            val rotation =
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    exifDegrees(ExifInterface(stream))
                } ?: 0f
            persistUpright(decoded, rotation)
        }.getOrNull()
    }

    fun importFile(file: File): String? = runCatching {
        val bmp = load(file.absolutePath, MAX_DIM) ?: return@runCatching null
        val rotation = runCatching { exifDegrees(ExifInterface(file.absolutePath)) }.getOrDefault(0f)
        persistUpright(bmp, rotation)
    }.getOrNull()

    fun load(path: String?, maxDim: Int = MAX_DIM): Bitmap? {
        val file = path?.takeIf { it.isNotBlank() }?.let(::File)?.takeIf { it.exists() } ?: return null
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            val sample = sampleSize(bounds.outWidth, bounds.outHeight, maxDim)
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            BitmapFactory.decodeFile(file.absolutePath, opts)
        }.getOrNull()
    }

    fun delete(path: String?) {
        if (!path.isNullOrBlank()) runCatching { File(path).delete() }
    }

    private fun persistUpright(decoded: Bitmap, rotation: Float): String {
        val upright =
            if (rotation == 0f) {
                decoded
            } else {
                val m = Matrix().apply { postRotate(rotation) }
                Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, m, true)
            }
        return try {
            saveBitmap(upright)
        } finally {
            if (upright !== decoded) decoded.recycle()
            upright.recycle()
        }
    }

    private fun exifDegrees(exif: ExifInterface): Float =
        when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, 1)) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }

    private fun sampleSize(w: Int, h: Int, maxDim: Int): Int {
        var sample = 1
        val longest = max(w, h)
        while (longest / sample > maxDim) {
            sample *= 2
        }
        return sample
    }

    companion object {
        const val MAX_DIM = 2048
        private const val JPEG_QUALITY = 90
    }
}

/** Configuration for rendering occlusion masks over a diagram bitmap. */
data class OcclusionRenderOptions(
    val activeId: Int,
    val reveal: Boolean,
    val maxDim: Int = 1400,
    val hideAll: Boolean = false,
)

/** Draws occlusion masks on top of a diagram (used by widget previews and `.apkg` export). */
object OcclusionRenderer {
    private val crimson = Color.parseColor("#C81E3A")
    private val ink = Color.parseColor("#1E3A5F")

    fun render(base: Bitmap, masks: List<OcclusionMask>, options: OcclusionRenderOptions): Bitmap {
        val activeId = options.activeId
        val reveal = options.reveal
        val maxDim = options.maxDim
        val hideAll = options.hideAll
        val scale = if (max(base.width, base.height) > maxDim) maxDim.toFloat() / max(base.width, base.height) else 1f
        val w = (base.width * scale).toInt().coerceAtLeast(1)
        val h = (base.height * scale).toInt().coerceAtLeast(1)
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawBitmap(base, null, RectF(0f, 0f, w.toFloat(), h.toFloat()), Paint(Paint.FILTER_BITMAP_FLAG))
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val stroke =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = max(2f, w / 360f)
            }
        val text =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textAlign = Paint.Align.CENTER
                isFakeBoldText = true
            }
        for (mask in masks) {
            val r = RectF(mask.left * w, mask.top * h, mask.right * w, mask.bottom * h)
            if (mask.id == activeId) {
                if (reveal) {
                    stroke.color = crimson
                    stroke.strokeWidth = max(3f, w / 240f)
                    canvas.drawRoundRect(r, 6f, 6f, stroke)
                } else {
                    fill.color = crimson
                    canvas.drawRoundRect(r, 6f, 6f, fill)
                    text.textSize = (r.height() * 0.7f).coerceAtMost(r.width())
                    canvas.drawText("?", r.centerX(), r.centerY() + text.textSize * 0.35f, text)
                }
            } else if (hideAll) {
                fill.color = ink
                canvas.drawRoundRect(r, 6f, 6f, fill)
            } else {
                stroke.color = ink
                stroke.alpha = 90
                stroke.strokeWidth = max(2f, w / 360f)
                canvas.drawRoundRect(r, 6f, 6f, stroke)
            }
        }
        return out
    }
}
