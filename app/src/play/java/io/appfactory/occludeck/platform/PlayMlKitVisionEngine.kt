package io.appfactory.occludeck.platform

import android.graphics.Bitmap
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import io.appfactory.occludeck.domain.model.OcrWord
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume

/** Play flavor engine: bundled (on-device) Google ML Kit Text Recognition v2. */
class PlayMlKitVisionEngine : DiagramVisionEngine {
    override val engineName: String = "ML Kit Text Recognition v2 (Play)"

    private val recognizer by lazy { TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS) }

    override suspend fun analyze(bitmap: Bitmap, mode: VisionMode): VisionResult = withContext(Dispatchers.Default) {
        if (bitmap.isRecycled || bitmap.width <= 0 || bitmap.height <= 0) {
            return@withContext VisionResult(engineName, "", emptyList())
        }
        val result =
            recognize(InputImage.fromBitmap(bitmap, 0)) ?: return@withContext VisionResult(engineName, "", emptyList())
        val w = bitmap.width.toFloat()
        val h = bitmap.height.toFloat()
        val words = mutableListOf<OcrWord>()
        var lineIdx = 0
        for (block in result.textBlocks) {
            for (line in block.lines) {
                val elements = line.elements
                if (elements.isEmpty()) {
                    line.boundingBox?.let { r ->
                        words += OcrWord(line.text, r.left / w, r.top / h, r.width() / w, r.height() / h, 0.9f, lineIdx)
                    }
                } else {
                    for (el in elements) {
                        val r = el.boundingBox ?: continue
                        words += OcrWord(el.text, r.left / w, r.top / h, r.width() / w, r.height() / h, 0.9f, lineIdx)
                    }
                }
                lineIdx++
            }
        }
        VisionResult(engineName, result.text.trim(), words.map { clamp(it) })
    }

    private fun clamp(o: OcrWord) = o.copy(
        left = o.left.coerceIn(0f, 1f),
        top = o.top.coerceIn(0f, 1f),
        width = o.width.coerceIn(0f, 1f),
        height = o.height.coerceIn(0f, 1f),
    )

    private suspend fun recognize(image: InputImage): Text? = suspendCancellableCoroutine { cont ->
        recognizer.process(image)
            .addOnSuccessListener { if (cont.isActive) cont.resume(it) }
            .addOnFailureListener { if (cont.isActive) cont.resume(null) }
    }

    override fun close() {
        runCatching { recognizer.close() }
    }
}
