package io.appfactory.occludeck.domain.vision

import io.appfactory.occludeck.domain.model.OcclusionMask
import io.appfactory.occludeck.domain.model.OcrWord
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/** Turns raw OCR words / boxes into clean, de-duplicated occlusion masks (pure Kotlin). */
object LabelMerger {
    const val MAX_MASKS = 60
    private const val MIN_CONFIDENCE = 0.35f
    private const val PAD = 0.004f

    /** Merge words on the same visual line that sit close together into one label. */
    fun mergeWords(words: List<OcrWord>): List<OcrWord> {
        val usable = words.filter { it.width > 0f && it.height > 0f && it.confidence >= MIN_CONFIDENCE }
        val sorted = usable.sortedWith(compareBy({ it.top + it.height / 2 }, { it.left }))
        val merged = mutableListOf<OcrWord>()
        for (word in sorted) {
            val target =
                merged.lastOrNull { prev ->
                    val prevMid = prev.top + prev.height / 2
                    val wordMid = word.top + word.height / 2
                    val sameLine = abs(prevMid - wordMid) < max(prev.height, word.height) * 0.6f
                    val gap = word.left - (prev.left + prev.width)
                    sameLine && gap >= -0.01f && gap < max(prev.height, word.height) * 1.1f
                }
            if (target == null) {
                merged += word
            } else {
                val idx = merged.indexOf(target)
                val left = min(target.left, word.left)
                val top = min(target.top, word.top)
                val right = max(target.left + target.width, word.left + word.width)
                val bottom = max(target.top + target.height, word.top + word.height)
                merged[idx] =
                    target.copy(
                        text = (target.text + " " + word.text).trim(),
                        left = left,
                        top = top,
                        width = right - left,
                        height = bottom - top,
                        confidence = min(target.confidence, word.confidence),
                    )
            }
        }
        return merged
    }

    fun toMasks(words: List<OcrWord>, merge: Boolean = true): List<OcclusionMask> {
        val labels = (if (merge) mergeWords(words) else words)
            .filter { it.text.any { ch -> ch.isLetterOrDigit() } || it.text.isBlank() }
            .filter { it.width >= 0.01f && it.height >= 0.008f }
        val kept = mutableListOf<OcrWord>()
        for (label in labels.sortedWith(compareBy({ it.top }, { it.left }))) {
            if (kept.none { iou(it, label) > 0.5f }) kept += label
        }
        return kept.take(MAX_MASKS).mapIndexed { index, w ->
            OcclusionMask(
                id = index + 1,
                left = w.left - PAD,
                top = w.top - PAD,
                width = w.width + 2 * PAD,
                height = w.height + 2 * PAD,
                label = w.text,
            ).clamped()
        }
    }

    fun iou(a: OcrWord, b: OcrWord): Float {
        val x1 = max(a.left, b.left)
        val y1 = max(a.top, b.top)
        val x2 = min(a.left + a.width, b.left + b.width)
        val y2 = min(a.top + a.height, b.top + b.height)
        val inter = max(0f, x2 - x1) * max(0f, y2 - y1)
        val union = a.width * a.height + b.width * b.height - inter
        return if (union <= 0f) 0f else inter / union
    }
}

/**
 * Pure-Kotlin text-region detector used as the FOSS fallback when the OCR language model is
 * unavailable: binarises the image, dilates horizontally, and returns the bounding boxes of
 * text-like connected components (labels without transcription).
 */
object TextRegionDetector {
    fun detect(luma: IntArray, width: Int, height: Int): List<OcrWord> {
        if (width <= 0 || height <= 0 || luma.size < width * height) return emptyList()
        val threshold = otsu(luma, width * height)
        val dilated = dilateHorizontally(luma, width, height, threshold)
        val visited = BooleanArray(width * height)
        val out = mutableListOf<OcrWord>()
        val stack = IntArray(width * height)
        for (start in dilated.indices) {
            if (dilated[start] && !visited[start]) {
                floodComponent(start, width, height, dilated, visited, stack)?.let { out += it }
            }
        }
        return out
    }

    private fun dilateHorizontally(luma: IntArray, width: Int, height: Int, threshold: Int): BooleanArray {
        val gap = max(3, width / 90)
        val dilated = BooleanArray(width * height)
        for (y in 0 until height) {
            var lastInk = -1_000
            for (x in 0 until width) {
                if (luma[y * width + x] < threshold) lastInk = x
                if (x - lastInk <= gap) dilated[y * width + x] = true
            }
            var next = Int.MAX_VALUE / 2
            for (x in width - 1 downTo 0) {
                if (luma[y * width + x] < threshold) next = x
                if (next - x <= gap) dilated[y * width + x] = true
            }
        }
        return dilated
    }

    @Suppress("LongParameterList")
    private fun floodComponent(
        start: Int,
        width: Int,
        height: Int,
        dilated: BooleanArray,
        visited: BooleanArray,
        stack: IntArray,
    ): OcrWord? {
        var sp = 0
        stack[sp++] = start
        visited[start] = true
        var minX = width
        var maxX = 0
        var minY = height
        var maxY = 0
        var area = 0
        while (sp > 0) {
            val p = stack[--sp]
            val x = p % width
            val y = p / width
            area++
            minX = min(minX, x)
            maxX = max(maxX, x)
            minY = min(minY, y)
            maxY = max(maxY, y)
            sp = pushNeighbors(p, x, y, width, height, dilated, visited, stack, sp)
        }
        val w = maxX - minX + 1
        val h = maxY - minY + 1
        val looksLikeText = h in 6..(height / 6) && w >= h && area >= w * h / 4 - 1 && w < width * 0.6f
        return if (looksLikeText) {
            OcrWord(
                text = "",
                left = minX.toFloat() / width,
                top = minY.toFloat() / height,
                width = w.toFloat() / width,
                height = h.toFloat() / height,
                confidence = 0.5f,
            )
        } else {
            null
        }
    }

    @Suppress("LongParameterList")
    private fun pushNeighbors(
        p: Int,
        x: Int,
        y: Int,
        width: Int,
        height: Int,
        dilated: BooleanArray,
        visited: BooleanArray,
        stack: IntArray,
        initialSp: Int,
    ): Int {
        var sp = initialSp
        if (x > 0 && dilated[p - 1] && !visited[p - 1]) {
            visited[p - 1] = true
            stack[sp++] = p - 1
        }
        if (x < width - 1 && dilated[p + 1] && !visited[p + 1]) {
            visited[p + 1] = true
            stack[sp++] = p + 1
        }
        if (y > 0 && dilated[p - width] && !visited[p - width]) {
            visited[p - width] = true
            stack[sp++] = p - width
        }
        if (y < height - 1 && dilated[p + width] && !visited[p + width]) {
            visited[p + width] = true
            stack[sp++] = p + width
        }
        return sp
    }

    private fun otsu(luma: IntArray, n: Int): Int {
        val hist = IntArray(256)
        for (i in 0 until n) hist[luma[i].coerceIn(0, 255)]++
        var sum = 0L
        for (t in 0..255) sum += t.toLong() * hist[t]
        var sumB = 0L
        var wB = 0
        var firstBest = 128
        var lastBest = 128
        var maxVar = -1.0
        for (t in 0..255) {
            wB += hist[t]
            val wF = n - wB
            if (wB > 0 && wF > 0) {
                sumB += t.toLong() * hist[t]
                val mB = sumB.toDouble() / wB
                val mF = (sum - sumB).toDouble() / wF
                val v = wB.toDouble() * wF * (mB - mF) * (mB - mF)
                if (v > maxVar + 1e-6) {
                    maxVar = v
                    firstBest = t
                    lastBest = t
                } else if (kotlin.math.abs(v - maxVar) <= 1e-6) {
                    lastBest = t
                }
            }
        }
        return (firstBest + lastBest) / 2
    }
}
