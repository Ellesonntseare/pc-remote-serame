package za.co.pcremote.controller.keyboard

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.view.Gravity
import android.widget.TextView
import androidx.core.graphics.PathParser

// Keep the Everyday typeface on OEM builds that replace the default sans family.
internal val everydayFont:android.graphics.Typeface by lazy {
    runCatching { android.graphics.Typeface.Builder("/system/fonts/Roboto-Regular.ttf").build() }
        .getOrNull() ?: android.graphics.Typeface.SANS_SERIF
}

/** Lucide 0.468.0. Original paths and license in assets/serame-lucide-license.txt. */
private object Glyphs {
    private val cache = mutableMapOf<String,Path>()
    fun path(id:String):Path = cache.getOrPut(id) {
        Path().apply {
            fun svg(d:String) { addPath(requireNotNull(PathParser.createPathFromPathData(d))) }
            when(id) {
                "hash" -> svg("M4 9H20 M4 15H20 M10 3L8 21 M16 3L14 21")
                "sliders-horizontal" -> svg("M21 4H14 M10 4H3 M21 12H12 M8 12H3 M21 20H16 M12 20H3 M14 2V6 M8 10V14 M16 18V22")
                "sun-moon" -> svg("M12 8a2.83 2.83 0 0 0 4 4 4 4 0 1 1-4-4 M12 2v2 M12 20v2 M4.9 4.9l1.4 1.4 M17.7 17.7l1.4 1.4 M2 12h2 M20 12h2 M6.3 17.7l-1.4 1.4 M19.1 4.9l-1.4 1.4")
                "delete" -> { svg("M10 5a2 2 0 0 0-1.344.519l-6.328 5.74a1 1 0 0 0 0 1.481l6.328 5.741A2 2 0 0 0 10 19h10a2 2 0 0 0 2-2V7a2 2 0 0 0-2-2z"); svg("m12 9 6 6"); svg("m18 9-6 6") }
                "arrow-left" -> { svg("m12 19-7-7 7-7"); svg("M19 12H5") }
                "scan-text" -> { svg("M3 7V5a2 2 0 0 1 2-2h2"); svg("M17 3h2a2 2 0 0 1 2 2v2"); svg("M21 17v2a2 2 0 0 1-2 2h-2"); svg("M7 21H5a2 2 0 0 1-2-2v-2"); svg("M7 8h8"); svg("M7 12h10"); svg("M7 16h6") }
                "zap" -> { svg("M4 14a1 1 0 0 1-.78-1.63l9.9-10.2a.5.5 0 0 1 .86.46l-1.92 6.02A1 1 0 0 0 13 10h7a1 1 0 0 1 .78 1.63l-9.9 10.2a.5.5 0 0 1-.86-.46l1.92-6.02A1 1 0 0 0 11 14z") }
                "layout-grid" -> { addRoundRect(3f,3f,10f,10f,1f,1f,Path.Direction.CW); addRoundRect(14f,3f,21f,10f,1f,1f,Path.Direction.CW); addRoundRect(14f,14f,21f,21f,1f,1f,Path.Direction.CW); addRoundRect(3f,14f,10f,21f,1f,1f,Path.Direction.CW) }
                "arrow-big-up" -> { svg("M9 18v-6H5l7-7 7 7h-4v6H9z") }
                "chevron-right" -> { svg("m9 18 6-6-6-6") }
                "clipboard-plus" -> { addRoundRect(8f,2f,16f,6f,1f,1f,Path.Direction.CW); svg("M16 4h2a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2h2"); svg("M9 14h6"); svg("M12 17v-6") }
                "circle-check" -> { addCircle(12f,12f,10f,Path.Direction.CW); svg("m9 12 2 2 4-4") }
                "clipboard" -> { addRoundRect(8f,2f,16f,6f,1f,1f,Path.Direction.CW); svg("M16 4h2a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2h2") }
                "circle" -> { addCircle(12f,12f,10f,Path.Direction.CW) }
                "play" -> { svg("M6 3 20 12 6 21 6 3Z") }
                "copy" -> { addRoundRect(8f,8f,22f,22f,2f,2f,Path.Direction.CW); svg("M4 16c-1.1 0-2-.9-2-2V4c0-1.1.9-2 2-2h10c1.1 0 2 .9 2 2") }
                "settings" -> { svg("M12.22 2h-.44a2 2 0 0 0-2 2v.18a2 2 0 0 1-1 1.73l-.43.25a2 2 0 0 1-2 0l-.15-.08a2 2 0 0 0-2.73.73l-.22.38a2 2 0 0 0 .73 2.73l.15.1a2 2 0 0 1 1 1.72v.51a2 2 0 0 1-1 1.74l-.15.09a2 2 0 0 0-.73 2.73l.22.38a2 2 0 0 0 2.73.73l.15-.08a2 2 0 0 1 2 0l.43.25a2 2 0 0 1 1 1.73V20a2 2 0 0 0 2 2h.44a2 2 0 0 0 2-2v-.18a2 2 0 0 1 1-1.73l.43-.25a2 2 0 0 1 2 0l.15.08a2 2 0 0 0 2.73-.73l.22-.39a2 2 0 0 0-.73-2.73l-.15-.08a2 2 0 0 1-1-1.74v-.5a2 2 0 0 1 1-1.74l.15-.09a2 2 0 0 0 .73-2.73l-.22-.38a2 2 0 0 0-2.73-.73l-.15.08a2 2 0 0 1-2 0l-.43-.25a2 2 0 0 1-1-1.73V4a2 2 0 0 0-2-2z"); addCircle(12f,12f,3f,Path.Direction.CW) }
                "moon" -> { svg("M12 3a6 6 0 0 0 9 9 9 9 0 1 1-9-9Z") }
                "clipboard-paste" -> { svg("M15 2H9a1 1 0 0 0-1 1v2c0 .6.4 1 1 1h6c.6 0 1-.4 1-1V3c0-.6-.4-1-1-1Z"); svg("M8 4H6a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2M16 4h2a2 2 0 0 1 2 2v2M11 14h10"); svg("m17 10 4 4-4 4") }
                "move-horizontal" -> { svg("m18 8 4 4-4 4"); svg("M2 12h20"); svg("m6 8-4 4 4 4") }
                "check" -> { svg("M20 6 9 17l-5-5") }
                "x" -> { svg("M18 6 6 18"); svg("m6 6 12 12") }
                "arrow-down-to-line" -> { svg("M12 17V3"); svg("m6 11 6 6 6-6"); svg("M19 21H5") }
                "chevron-down" -> { svg("m6 9 6 6 6-6") }
                "corner-down-left" -> { svg("M9 10 4 15 9 20"); svg("M20 4v7a4 4 0 0 1-4 4H4") }
                "chevron-left" -> { svg("m15 18-6-6 6-6") }
                "monitor-smartphone" -> { svg("M18 8V6a2 2 0 0 0-2-2H4a2 2 0 0 0-2 2v7a2 2 0 0 0 2 2h8"); svg("M10 19v-3.96 3.15"); svg("M7 19h5"); addRoundRect(16f,12f,22f,22f,2f,2f,Path.Direction.CW) }
                "sun" -> { addCircle(12f,12f,4f,Path.Direction.CW); svg("M12 2v2"); svg("M12 20v2"); svg("m4.93 4.93 1.41 1.41"); svg("m17.66 17.66 1.41 1.41"); svg("M2 12h2"); svg("M20 12h2"); svg("m6.34 17.66-1.41 1.41"); svg("m19.07 4.93-1.41 1.41") }
                "monitor" -> { addRoundRect(2f,3f,22f,17f,2f,2f,Path.Direction.CW); svg("M8 21L16 21"); svg("M12 17L12 21") }
                "smartphone" -> { addRoundRect(5f,2f,19f,22f,2f,2f,Path.Direction.CW); svg("M12 18h.01") }
                "arrow-right" -> { svg("M5 12h14"); svg("m12 5 7 7-7 7") }
                "list-ordered" -> { svg("M10 12h11"); svg("M10 18h11"); svg("M10 6h11"); svg("M4 10h2"); svg("M4 6h1v4"); svg("M6 18H4c0-1 2-2 2-3s-1-1.5-2-1") }
                "circle-x" -> { addCircle(12f,12f,10f,Path.Direction.CW); svg("m15 9-6 6"); svg("m9 9 6 6") }
                "image" -> { addRoundRect(3f,3f,21f,21f,2f,2f,Path.Direction.CW); addCircle(9f,9f,2f,Path.Direction.CW); svg("m21 15-3.086-3.086a2 2 0 0 0-2.828 0L6 21") }
                "search" -> { addCircle(11f,11f,8f,Path.Direction.CW); svg("m21 21-4.3-4.3") }
                "keyboard" -> { svg("M10 8h.01"); svg("M12 12h.01"); svg("M14 8h.01"); svg("M16 12h.01"); svg("M18 8h.01"); svg("M6 8h.01"); svg("M7 16h10"); svg("M8 12h.01"); addRoundRect(2f,4f,22f,20f,2f,2f,Path.Direction.CW) }
                "smile" -> { addCircle(12f,12f,10f,Path.Direction.CW); svg("M8 14s1.5 2 4 2 4-2 4-2"); svg("M9 9L9.01 9"); svg("M15 9L15.01 9") }
                "send" -> { svg("M14.536 21.686a.5.5 0 0 0 .937-.024l6.5-19a.496.496 0 0 0-.635-.635l-19 6.5a.5.5 0 0 0-.024.937l7.93 3.18a2 2 0 0 1 1.112 1.11z"); svg("m21.854 2.147-10.94 10.939") }
                "image-plus" -> { svg("M16 5h6"); svg("M19 2v6"); svg("M21 11.5V19a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h7.5"); svg("m21 15-3.086-3.086a2 2 0 0 0-2.828 0L6 21"); addCircle(9f,9f,2f,Path.Direction.CW) }
            }
        }
    }
}

internal class Glyph(context: Context, icon: String = "", size: Int = 21) : TextView(context) {
    private var shape: Path? = null
    private val pen = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth=1.85f
        strokeCap=Paint.Cap.ROUND
        strokeJoin=Paint.Join.ROUND
    }
    var glyphSize = size
    var hintDigit: String? = null
    var filled = false
    fun setIcon(name: String) {
        shape=if(name.isEmpty()) null else Glyphs.path(name)
        invalidate()
    }
    init {
        gravity=Gravity.CENTER
        typeface=everydayFont
        setIcon(icon)
        setTextColor(C.FUNCTION)
        isSoundEffectsEnabled=false
    }
    override fun onDraw(canvas: Canvas) {
        val vector = shape
        if(vector==null) {
            super.onDraw(canvas)
            hintDigit?.let { digit ->
                val d=resources.displayMetrics.density
                pen.color=C.TEXT_DIM
                pen.style=Paint.Style.FILL
                pen.textSize=10*d
                canvas.drawText(digit,width-12*d,14*d,pen)
            }
            return
        }
        val size = minOf(width.toFloat(),height.toFloat(),resources.displayMetrics.density*glyphSize)
        val saved = canvas.save()
        // TextView can scroll its own layout when centering a single line.
        // The icon belongs to the key face and must stay in view coordinates.
        canvas.translate(scrollX+(width-size)/2,scrollY+(height-size)/2)
        canvas.scale(size/24f,size/24f)
        pen.color=currentTextColor
        pen.style=if(filled) Paint.Style.FILL_AND_STROKE else Paint.Style.STROKE
        canvas.drawPath(vector,pen)
        canvas.restoreToCount(saved)
    }
}
