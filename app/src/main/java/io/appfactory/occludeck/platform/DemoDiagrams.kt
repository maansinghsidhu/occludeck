package io.appfactory.occludeck.platform

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import androidx.annotation.StringRes
import io.appfactory.occludeck.R
import io.appfactory.occludeck.domain.model.OcrWord

data class DemoLabel(val text: String, val rightSide: Boolean, val y: Float, val anchorX: Float, val anchorY: Float)

data class DemoDiagram(val id: String, val title: String, val blurb: String, val labels: List<DemoLabel>) {
    @get:StringRes
    val titleRes: Int
        get() =
            when (id) {
                "anatomy" -> R.string.demo_anatomy_title
                "circuit" -> R.string.demo_circuit_title
                else -> R.string.demo_map_title
            }

    @get:StringRes
    val blurbRes: Int
        get() =
            when (id) {
                "anatomy" -> R.string.demo_anatomy_blurb
                "circuit" -> R.string.demo_circuit_blurb
                else -> R.string.demo_map_blurb
            }
}

/**
 * Procedurally drawn demo diagrams so the editor, Pro auto-occlusion and the widget are fully
 * testable without a camera or any bundled bitmap assets.
 */
object DemoDiagrams {
    const val WIDTH = 1200
    const val HEIGHT = 900

    val anatomy =
        DemoDiagram(
            "anatomy",
            "Heart anatomy",
            "10 labelled structures",
            listOf(
                DemoLabel("Superior vena cava", false, 0.14f, 0.44f, 0.24f),
                DemoLabel("Right atrium", false, 0.31f, 0.43f, 0.42f),
                DemoLabel("Tricuspid valve", false, 0.49f, 0.46f, 0.52f),
                DemoLabel("Right ventricle", false, 0.67f, 0.43f, 0.66f),
                DemoLabel("Inferior vena cava", false, 0.85f, 0.45f, 0.82f),
                DemoLabel("Aorta", true, 0.14f, 0.57f, 0.22f),
                DemoLabel("Pulmonary artery", true, 0.31f, 0.62f, 0.30f),
                DemoLabel("Left atrium", true, 0.49f, 0.60f, 0.44f),
                DemoLabel("Mitral valve", true, 0.67f, 0.57f, 0.54f),
                DemoLabel("Left ventricle", true, 0.85f, 0.58f, 0.70f),
            ),
        )

    val circuit =
        DemoDiagram(
            "circuit",
            "RLC circuit",
            "8 labelled components",
            listOf(
                DemoLabel("Battery 9V", false, 0.18f, 0.30f, 0.50f),
                DemoLabel("Switch S1", false, 0.40f, 0.40f, 0.22f),
                DemoLabel("Resistor R1", false, 0.62f, 0.50f, 0.22f),
                DemoLabel("Ground", false, 0.84f, 0.50f, 0.80f),
                DemoLabel("Inductor L1", true, 0.18f, 0.66f, 0.22f),
                DemoLabel("Capacitor C1", true, 0.40f, 0.70f, 0.50f),
                DemoLabel("LED D1", true, 0.62f, 0.70f, 0.80f),
                DemoLabel("Current I", true, 0.84f, 0.60f, 0.80f),
            ),
        )

    val map =
        DemoDiagram(
            "map",
            "Island map",
            "8 labelled places",
            listOf(
                DemoLabel("North Pass", false, 0.14f, 0.45f, 0.24f),
                DemoLabel("Mount Aldor", false, 0.32f, 0.40f, 0.34f),
                DemoLabel("Whisper Forest", false, 0.52f, 0.38f, 0.52f),
                DemoLabel("Harbor Bay", false, 0.72f, 0.40f, 0.72f),
                DemoLabel("Capital City", true, 0.18f, 0.60f, 0.40f),
                DemoLabel("River Sera", true, 0.40f, 0.55f, 0.52f),
                DemoLabel("Lake Ember", true, 0.62f, 0.60f, 0.62f),
                DemoLabel("Sunscar Desert", true, 0.84f, 0.58f, 0.78f),
            ),
        )

    val all: List<DemoDiagram> = listOf(anatomy, circuit, map)

    fun byId(id: String): DemoDiagram? = all.firstOrNull { it.id == id }

    /** Renders the diagram and returns it with the ground-truth label boxes (normalised). */
    fun render(diagram: DemoDiagram): Pair<Bitmap, List<OcrWord>> {
        val bmp = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.WHITE)
        val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#33425B")
            style = Paint.Style.STROKE
            strokeWidth = 5f
        }
        drawShapes(diagram.id, c)
        val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 40f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val truth = mutableListOf<OcrWord>()
        diagram.labels.forEachIndexed { index, label ->
            val cx = (if (label.rightSide) 0.83f else 0.17f) * WIDTH
            val cy = label.y * HEIGHT
            val tw = text.measureText(label.text).coerceAtLeast(label.text.length * 18f)
            val th = 44f
            val edgeX = if (label.rightSide) cx - tw / 2 - 10 else cx + tw / 2 + 10
            c.drawLine(edgeX, cy, label.anchorX * WIDTH, label.anchorY * HEIGHT, line)
            val dotPaint = Paint(line).apply { style = Paint.Style.FILL }
            c.drawCircle(label.anchorX * WIDTH, label.anchorY * HEIGHT, 7f, dotPaint)
            c.drawText(label.text, cx, cy + th * 0.32f, text)
            truth +=
                OcrWord(
                    text = label.text,
                    left = (cx - tw / 2) / WIDTH,
                    top = (cy - th / 2) / HEIGHT,
                    width = tw / WIDTH,
                    height = th / HEIGHT,
                    confidence = 1f,
                    lineIndex = index,
                )
        }
        return bmp to truth
    }

    private fun drawShapes(id: String, c: Canvas) {
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = Color.parseColor("#E9C9CB")
        }
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 8f
            color = Color.parseColor("#7A2430")
        }
        when (id) {
            "anatomy" -> drawAnatomyShapes(c, fill, stroke)
            "circuit" -> drawCircuitShapes(c, fill, stroke)
            else -> drawIslandShapes(c, fill, stroke)
        }
    }

    private fun drawAnatomyShapes(c: Canvas, fill: Paint, stroke: Paint) {
        val w = WIDTH.toFloat()
        val h = HEIGHT.toFloat()
        val p = Path().apply {
            moveTo(0.50f * w, 0.88f * h)
            cubicTo(0.30f * w, 0.70f * h, 0.34f * w, 0.28f * h, 0.50f * w, 0.36f * h)
            cubicTo(0.66f * w, 0.28f * h, 0.74f * w, 0.70f * h, 0.50f * w, 0.88f * h)
            close()
        }
        c.drawPath(p, fill)
        c.drawPath(p, stroke)
        c.drawLine(0.50f * w, 0.38f * h, 0.50f * w, 0.84f * h, stroke)
        c.drawLine(0.38f * w, 0.55f * h, 0.62f * w, 0.55f * h, stroke)
    }

    private fun drawCircuitShapes(c: Canvas, fill: Paint, stroke: Paint) {
        val w = WIDTH.toFloat()
        val h = HEIGHT.toFloat()
        val wire = Paint(stroke).apply { color = Color.parseColor("#1E3A5F") }
        val cell = Paint(fill).apply { color = Color.parseColor("#F6D88E") }
        c.drawRect(0.30f * w, 0.22f * h, 0.70f * w, 0.80f * h, wire)
        c.drawRect(0.45f * w, 0.18f * h, 0.55f * w, 0.26f * h, cell)
        c.drawCircle(0.30f * w, 0.50f * h, 36f, Paint(fill).apply { color = Color.parseColor("#BFD3EE") })
        c.drawCircle(0.70f * w, 0.50f * h, 30f, Paint(fill).apply { color = Color.parseColor("#C8E6C9") })
    }

    private fun drawIslandShapes(c: Canvas, fill: Paint, stroke: Paint) {
        val w = WIDTH.toFloat()
        val h = HEIGHT.toFloat()
        val island = Path().apply {
            moveTo(0.34f * w, 0.20f * h)
            cubicTo(0.60f * w, 0.12f * h, 0.78f * w, 0.40f * h, 0.66f * w, 0.62f * h)
            cubicTo(0.62f * w, 0.84f * h, 0.38f * w, 0.84f * h, 0.30f * w, 0.62f * h)
            cubicTo(0.24f * w, 0.42f * h, 0.28f * w, 0.28f * h, 0.34f * w, 0.20f * h)
            close()
        }
        c.drawPath(island, Paint(fill).apply { color = Color.parseColor("#DDE8C8") })
        c.drawPath(island, Paint(stroke).apply { color = Color.parseColor("#4F6B3A") })
        val river = Paint(stroke).apply { color = Color.parseColor("#3B82C4") }
        c.drawLine(0.46f * w, 0.30f * h, 0.52f * w, 0.52f * h, river)
    }
}
