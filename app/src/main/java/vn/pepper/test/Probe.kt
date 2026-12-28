package vn.pepper.test

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.accessibilityservice.GestureDescription.StrokeDescription as Stroke
import android.graphics.Path
import android.graphics.PointF
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import kotlin.math.hypot

class Probe(private val service: AccessibilityService, private val report: (String)->Unit,
            private val ended: (Boolean)->Unit, private val neutral: ()->PointF?) {
    private val handler=Handler(Looper.getMainLooper())
    private var generation=0L
    private var running=false
    private var deadline=0L
    private var began=0L
    private lateinit var config: Farm
    private lateinit var leg: Leg
    private lateinit var queue: Iterator<Leg>
    private var mode="Farm"
    private val due=mutableMapOf<Int,Long>()
    private var pausedAt=0L
    private var held=emptyList<Stroke>()
    private var inFlight=false
    private fun now()=SystemClock.elapsedRealtime()
    private fun path(p: PointF)=Path().apply { moveTo(p.x,p.y) }

    fun start(f: Farm, selected: String, resume: Boolean=false) {
        if (running) return
        config=f
        mode=selected
        val time=now()
        if (!resume) due.clear()
        due.keys.retainAll(f.timers.keys)
        if (mode=="Farm") for ((key,interval) in f.timers) {
            due[key]=if (resume && key in due) time+(due.getValue(key)-pausedAt).coerceAtLeast(0) else time+interval
        }
        queue=when(mode) {
            "A" -> listOf(Leg("A ↑",0,-1,2000,false)).iterator()
            "B" -> listOf(Leg("B ↑ + đánh",0,-1,5000)).iterator()
            "C" -> listOf(Leg("C · Ô 1",0,0,90,false,2)).iterator()
            else -> f.cycle().iterator()
        }
        running=true
        generation++
        next()
    }

    // A fresh, non-continuing gesture cancels injected pointers. Its only
    // target is the inert drag handle, never a coordinate in the game.
    fun stop() {
        generation++
        handler.removeCallbacksAndMessages(null)
        if (running) pausedAt=now()
        running=false
        val cancel=inFlight || held.isNotEmpty()
        held=emptyList()
        inFlight=false
        if (cancel) neutral()?.let { pos ->
            val ok=runCatching {
                val g=GestureDescription.Builder().addStroke(Stroke(path(pos),0,1,false)).build()
                service.dispatchGesture(g,null,null)
            }.getOrDefault(false)
            if (!ok) report("Không gửi được lệnh nhả")
        }
    }

    private fun next() {
        if (!queue.hasNext()) {
            if (mode!="Farm") {
                running=false
                ended(false)
                report("$mode xong · ${now()-began} ms")
                return
            }
            queue=config.cycle().iterator()
        }
        val overdue=due.entries.minByOrNull { it.value }
        if (overdue!=null && overdue.value+300<=now()) {
            val key=overdue.key
            leg=Leg(targets[key],0,0,90,false,key)
        } else leg=queue.next()
        report(leg.label)
        began=now()
        deadline=began+leg.ms
        send()
    }

    private fun fail() {
        stop()
        ended(false)
        report("Đã dừng · cử chỉ bị hủy")
    }

    private fun send() {
        val token=generation
        val time=now()
        val remaining=(deadline-time).coerceAtLeast(1)
        val more=remaining>300
        // Reserve time for the final UP even with callback latency.
        val duration=if (more) minOf(240L,remaining-100) else remaining
        val builder=GestureDescription.Builder()
        val active=mutableListOf<Stroke>()
        val extra=if (leg.tap<0 && duration>=130)
            due.entries.filter { it.value<=time }.minByOrNull { it.value }?.key else null
        try {
            fun pointer(start: PointF, end: PointF) {
                val old=held.getOrNull(active.size)
                val line=path(if (old==null) start else end)
                if (old==null && start!=end) line.lineTo(end.x,end.y)
                val stroke=old?.continueStroke(line,0,duration,more) ?: Stroke(line,0,duration,more)
                active.add(stroke)
                builder.addStroke(stroke)
            }
            if (leg.tap>=0) {
                builder.addStroke(Stroke(path(config.points[leg.tap]!!),0,duration,false))
            } else {
                val p=config.points[0]!!
                val r=config.radius/hypot(leg.x.toFloat(),leg.y.toFloat())
                pointer(p,PointF(p.x+leg.x*r,p.y+leg.y*r))
                if (leg.hit) config.points[1]!!.let { pointer(it,it) }
                if (extra!=null) builder.addStroke(Stroke(path(config.points[extra]!!),20,85,false))
            }
            val watchdog=Runnable { if (token==generation && running) fail() }
            val cb=object: AccessibilityService.GestureResultCallback() {
                override fun onCompleted(g: GestureDescription) {
                    if (token!=generation || !running) return
                    handler.removeCallbacks(watchdog)
                    inFlight=false
                    held=if (more) active else emptyList()
                    if (leg.tap>=3) due[leg.tap]=now()+config.timers.getValue(leg.tap)
                    if (extra!=null) due[extra]=now()+config.timers.getValue(extra)
                    if (more) send() else next()
                }
                override fun onCancelled(g: GestureDescription) {
                    if (token!=generation || !running) return
                    // A real touch may itself be directed at Pause or Stop.
                    inFlight=false
                    held=emptyList()
                    if (mode=="Farm") {
                        stop()
                        ended(true)
                        report("Tạm dừng · bị ngắt")
                    } else fail()
                }
            }
            if (extra!=null) report("${leg.label} + ${targets[extra]}")
            else if (held.isNotEmpty()) report(leg.label)
            if (!service.dispatchGesture(builder.build(),cb,handler)) { fail(); return }
            inFlight=true
            handler.postDelayed(watchdog,duration+1500)
        } catch (_: RuntimeException) { fail() }
    }
}