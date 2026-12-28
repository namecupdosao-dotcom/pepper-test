package vn.pepper.test

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.accessibilityservice.GestureDescription.StrokeDescription
import android.graphics.Path
import android.graphics.PointF

class Probe(private val service: AccessibilityService) {
    private var generation = 0
    var busy = false
        private set

    fun stop() {
        generation++
        busy = false
    }

    fun run(mode: String, p: PointF, attack: PointF?, distance: Float, done: (String) -> Unit) {
        if (busy) return
        busy = true
        val id = ++generation
        val count = when (mode) { "A" -> 8; "B" -> 20; else -> 1 }
        val duration = if (mode == "C") 90L else 250L
        fun point(pos: PointF) = Path().apply { moveTo(pos.x, pos.y) }
        val end = if (mode == "C") p else PointF(p.x, p.y - distance)
        fun finish(message: String) {
            if (id == generation) {
                stop()
                done(message)
            }
        }
        fun step(i: Int, previous: List<StrokeDescription>) {
            if (id != generation) return
            val more = i + 1 < count
            try {
                val paths = mutableListOf(if (i == 0 && mode != "C")
                    point(p).apply { lineTo(end.x, end.y) } else point(end))
                if (attack != null) paths.add(point(attack))
                val strokes = paths.mapIndexed { j, path ->
                    if (i == 0) StrokeDescription(path, 0, duration, more)
                    else previous[j].continueStroke(path, 0, duration, more)
                }
                val builder = GestureDescription.Builder()
                strokes.forEach { builder.addStroke(it) }
                val callback = object : AccessibilityService.GestureResultCallback() {
                    override fun onCompleted(g: GestureDescription) {
                        if (more) step(i + 1, strokes) else finish("$mode • Xong")
                    }
                    override fun onCancelled(g: GestureDescription) = finish("$mode • Bị hủy")
                }
                if (!service.dispatchGesture(builder.build(), callback, null)) finish("Bị từ chối")
            } catch (e: RuntimeException) {
                finish("Lỗi cử chỉ")
            }
        }
        step(0, emptyList())
    }
}