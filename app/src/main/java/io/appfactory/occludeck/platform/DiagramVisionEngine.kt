package io.appfactory.occludeck.platform

import android.graphics.Bitmap
import io.appfactory.occludeck.domain.model.OcrWord

enum class VisionMode { DIAGRAM, NOTES }

data class VisionResult(val engineName: String, val fullText: String, val words: List<OcrWord>)

/**
 * On-device OCR + text-box detection. `foss` = Tesseract (Apache-2.0) + pure-Kotlin box detector,
 * `play` = bundled Google ML Kit Text Recognition v2. Nothing ever leaves the device.
 */
interface DiagramVisionEngine {
    val engineName: String

    suspend fun analyze(bitmap: Bitmap, mode: VisionMode = VisionMode.DIAGRAM): VisionResult

    fun close() = Unit
}

/** Engine that detects nothing; used when OCR is unavailable so the app still runs. */
class NoOpVisionEngine : DiagramVisionEngine {
    override val engineName: String = "Unavailable"

    override suspend fun analyze(bitmap: Bitmap, mode: VisionMode): VisionResult =
        VisionResult(engineName, "", emptyList())
}
