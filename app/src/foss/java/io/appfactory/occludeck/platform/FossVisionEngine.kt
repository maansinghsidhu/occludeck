package io.appfactory.occludeck.platform

import android.content.Context
import android.graphics.Bitmap
import com.googlecode.tesseract.android.TessBaseAPI
import io.appfactory.occludeck.domain.model.OcrWord
import io.appfactory.occludeck.domain.vision.TextRegionDetector
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

/**
 * 100% open-source FOSS engine: Apache-2.0 Tesseract4Android with the bundled `eng` model,
 * falling back to a pure-Kotlin text-region box detector when the model cannot load.
 */
class FossVisionEngine(private val context: Context) : DiagramVisionEngine {
    override val engineName: String = "Tesseract 5 + local box detector (FOSS)"

    private val lock = Any()
    private var api: TessBaseAPI? = null
    private var attempted = false

    override suspend fun analyze(bitmap: Bitmap, mode: VisionMode): VisionResult = withContext(Dispatchers.Default) {
        if (bitmap.isRecycled || bitmap.width <= 0 || bitmap.height <= 0) {
            return@withContext VisionResult(engineName, "", emptyList())
        }
        val tess = runTesseract(bitmap, mode)
        if (tess.words.isNotEmpty() || mode == VisionMode.NOTES) return@withContext tess
        VisionResult(engineName, "", detectBoxes(bitmap))
    }

    override fun close() {
        synchronized(lock) {
            runCatching { api?.recycle() }
            api = null
            attempted = false
        }
    }

    private fun detectBoxes(bitmap: Bitmap): List<OcrWord> {
        val scale = (MAX_DETECT_DIM.toFloat() / maxOf(bitmap.width, bitmap.height)).coerceAtMost(1f)
        val scaledW = (bitmap.width * scale).toInt().coerceAtLeast(1)
        val scaledH = (bitmap.height * scale).toInt().coerceAtLeast(1)
        val small =
            if (scale < 1f) {
                Bitmap.createScaledBitmap(bitmap, scaledW, scaledH, true)
            } else {
                bitmap
            }
        return try {
            val w = small.width
            val h = small.height
            val pixels = IntArray(w * h)
            small.getPixels(pixels, 0, w, 0, 0, w, h)
            val luma =
                IntArray(w * h) {
                    val p = pixels[it]
                    ((p shr 16 and 0xFF) * 299 + (p shr 8 and 0xFF) * 587 + (p and 0xFF) * 114) / 1000
                }
            TextRegionDetector.detect(luma, w, h)
        } finally {
            if (small !== bitmap && !small.isRecycled) {
                small.recycle()
            }
        }
    }

    private fun ensureApi(): TessBaseAPI? = synchronized(lock) {
        if (attempted) return api
        attempted = true
        api = loadApi()
        api
    }

    private fun loadApi(): TessBaseAPI? = try {
        val tessDir = File(context.filesDir, "tesseract")
        val dataDir = File(tessDir, "tessdata").apply { mkdirs() }
        val trained = File(dataDir, "eng.traineddata")
        if (!trained.exists() || trained.length() == 0L) {
            context.assets.open("tessdata/eng.traineddata").use { input ->
                FileOutputStream(trained).use { out -> input.copyTo(out) }
            }
        }
        TessBaseAPI().also {
            if (!it.init(tessDir.absolutePath, "eng")) {
                it.recycle()
                return null
            }
        }
    } catch (_: IOException) {
        null
    } catch (_: IllegalStateException) {
        null
    } catch (_: UnsatisfiedLinkError) {
        null
    } catch (_: NoClassDefFoundError) {
        null
    }

    private fun runTesseract(bitmap: Bitmap, mode: VisionMode): VisionResult {
        val tess = ensureApi() ?: return VisionResult(engineName, "", emptyList())
        return try {
            synchronized(lock) {
                tess.pageSegMode =
                    if (mode == VisionMode.DIAGRAM) {
                        TessBaseAPI.PageSegMode.PSM_SPARSE_TEXT
                    } else {
                        TessBaseAPI.PageSegMode.PSM_AUTO
                    }
                tess.setImage(bitmap)
                val text = tess.utF8Text.orEmpty().trim()
                VisionResult(engineName, text, collectWords(tess, bitmap.width, bitmap.height))
            }
        } catch (_: IllegalStateException) {
            VisionResult(engineName, "", emptyList())
        } catch (_: UnsatisfiedLinkError) {
            VisionResult(engineName, "", emptyList())
        }
    }

    private fun collectWords(tess: TessBaseAPI, width: Int, height: Int): List<OcrWord> {
        val iterator = tess.resultIterator ?: return emptyList()
        val out = mutableListOf<OcrWord>()
        try {
            iterator.begin()
            var line = 0
            do {
                val word = iterator.getUTF8Text(TessBaseAPI.PageIteratorLevel.RIL_WORD).orEmpty().trim()
                val r = iterator.getBoundingRect(TessBaseAPI.PageIteratorLevel.RIL_WORD)
                val conf = iterator.confidence(TessBaseAPI.PageIteratorLevel.RIL_WORD) / 100f
                if (word.isNotEmpty() && r != null && r.width() > 0 && r.height() > 0) {
                    out +=
                        OcrWord(
                            text = word,
                            left = (r.left.toFloat() / width).coerceIn(0f, 1f),
                            top = (r.top.toFloat() / height).coerceIn(0f, 1f),
                            width = (r.width().toFloat() / width).coerceIn(0f, 1f),
                            height = (r.height().toFloat() / height).coerceIn(0f, 1f),
                            confidence = conf.coerceIn(0f, 1f),
                            lineIndex = line,
                        )
                }
                if (iterator.isAtFinalElement(
                        TessBaseAPI.PageIteratorLevel.RIL_TEXTLINE,
                        TessBaseAPI.PageIteratorLevel.RIL_WORD,
                    )
                ) {
                    line++
                }
            } while (iterator.next(TessBaseAPI.PageIteratorLevel.RIL_WORD))
        } finally {
            runCatching { iterator.delete() }
        }
        return out
    }

    private companion object {
        const val MAX_DETECT_DIM = 900
    }
}
