package vn.pepper.test

import android.accessibilityservice.AccessibilityService
import android.graphics.*
import android.view.*
import android.view.accessibility.AccessibilityEvent
import android.widget.*
import android.content.res.Configuration

class TouchService : AccessibilityService() {
    companion object {
        private var current=java.lang.ref.WeakReference<TouchService>(null)
        fun calibrate(id: Int): Boolean {
            val service=current.get() ?: return false
            if (service.active || service.picker!=null || service.panel==null) return false
            service.choose(id)
            return true
        }
    }
    private val wm by lazy { requireNotNull(getSystemService(WindowManager::class.java)) }
    private val prefs by lazy { getSharedPreferences("points", MODE_PRIVATE) }
    private var paused=false
    private var active=false
    private var farming=false
    private lateinit var controls: LinearLayout
    private val probe = Probe(this, { msg ->
        status.text=msg
    }, { interrupted ->
        active=false
        paused=interrupted
    }) {
        if (!::status.isInitialized || !status.isShown || status.width==0) null else {
            val at=IntArray(2)
            status.getLocationOnScreen(at)
            PointF(at[0]+status.width/2f, at[1]+status.height/2f)
        }
    }
    private lateinit var status: TextView
    private var panel: View? = null
    private var picker: View? = null
    @Suppress("DEPRECATION")
    private fun screen() = Point().also { wm.defaultDisplay.getRealSize(it) }
    private fun params(size: Int) = WindowManager.LayoutParams(size, size,
        WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
        PixelFormat.TRANSLUCENT).apply { gravity = Gravity.TOP or Gravity.LEFT }

    override fun onServiceConnected() {
        clear()
        val lp = params(-2).apply { x = prefs.getInt("panelX",screen().x / 3); y = prefs.getInt("panelY",48) }
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(0xE6172134.toInt())
        }
        status = TextView(this).apply {
            text = "≡  Pepper 2 · Kéo tại đây"
            isSingleLine=true
            textSize=13f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(8, 12, 8, 12)
            var dx = 0f
            var dy = 0f
            setOnTouchListener { _, e ->
                when (e.actionMasked) {
                    MotionEvent.ACTION_UP -> prefs.edit().putInt("panelX",lp.x).putInt("panelY",lp.y).apply()
                    MotionEvent.ACTION_DOWN -> { dx = e.rawX - lp.x; dy = e.rawY - lp.y }
                    MotionEvent.ACTION_MOVE -> {
                        val d = screen()
                        lp.x = (e.rawX-dx).toInt().coerceIn(0, maxOf(0,d.x-box.width))
                        lp.y = (e.rawY-dy).toInt().coerceIn(0, maxOf(0,d.y-box.height))
                        wm.updateViewLayout(box, lp)
                    }
                }
                true
            }
        }
        box.addView(status)
        controls=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; visibility=View.GONE }
        fun row(parent: LinearLayout, names: List<String>, action: (Int)->Unit) {
            val line=LinearLayout(this)
            names.forEachIndexed { i,name ->
                val btn=Button(this).apply {
                    text=name
                    textSize=12f
                    isAllCaps=false
                    setPadding(2,0,2,0)
                    if (parent===box && i in 1..2) {
                        setOnTouchListener { _,e ->
                            if (e.actionMasked==MotionEvent.ACTION_DOWN) action(i)
                            true
                        }
                    } else setOnClickListener { action(i) }
                }
                line.addView(btn,LinearLayout.LayoutParams(0,(40*resources.displayMetrics.density).toInt(),1f))
            }
            parent.addView(line)
        }
        lp.width=minOf(screen().x,(280*resources.displayMetrics.density).toInt())
        row(box,listOf("Start","Pause","Stop","Căn")) { i ->
            when(i) {
                0 -> if (!active) launchMode("Farm")
                1 -> if (active) halt(farming)
                2 -> halt(false)
                3 -> if (!active) {
                    controls.visibility=if (controls.visibility==View.GONE) View.VISIBLE else View.GONE
                    status.text="Chọn vị trí hoặc thử A/B/C"
                }
            }
        }
        box.addView(controls)
        row(controls,targets.take(3)) { choose(it) }
        row(controls,targets.drop(3)) { choose(it+3) }
        row(controls,listOf("A · 2s","B · 5s","C · Ô 1")) { launchMode(listOf("A","B","C")[it]) }
        wm.addView(box, lp)
        panel = box
        current=java.lang.ref.WeakReference(this)
    }

    private fun choose(i: Int) {
        val layer = TextView(this).apply {
            text = "Chạm vị trí ${targets[i]}"
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setShadowLayer(6f, 0f, 0f, Color.BLACK)
            setBackgroundColor(0x22000000)
            setOnTouchListener { _, e ->
                if (e.actionMasked == MotionEvent.ACTION_DOWN) {
                    val k = screen().prefix(i)
                    prefs.edit().putFloat(k+"x", e.rawX).putFloat(k+"y", e.rawY).apply()
                    status.text = "${targets[i]} • ${e.rawX.toInt()}, ${e.rawY.toInt()}"
                    dismissPicker()
                }
                true
            }
        }
        panel?.visibility = View.INVISIBLE
        picker = layer
        wm.addView(layer, params(-1))
    }
    private fun dismissPicker() {
        picker?.let { wm.removeViewImmediate(it) }
        picker = null
        panel?.visibility = View.VISIBLE
    }
    private fun halt(pause: Boolean) {
        active=false
        paused=pause
        status.text=if (pause) "Tạm dừng · Start để tiếp tục" else "Đã dừng"
        probe.stop()
    }

    private fun launchMode(mode: String) {
        if (active || picker!=null) return
        val d=screen()
        if (d.x<=d.y) { status.text="Xoay ngang trước"; return }
        val f=Farm(prefs,d)
        val needed=when(mode) {
            "A" -> listOf(0)
            "B" -> listOf(0,1)
            "C" -> listOf(2)
            else -> listOf(0,1,2)+f.timers.keys
        }
        controls.visibility=View.GONE
        val top=IntArray(2)
        status.getLocationOnScreen(top)
        val area=RectF(top[0].toFloat(),top[1].toFloat(),(top[0]+status.width).toFloat(),
            top[1]+status.height+40*resources.displayMetrics.density)
        for (id in needed) {
            val p=f.points[id]
            if (p==null) { status.text="Căn → ${targets[id]}"; return }
            val r=if (id==0 && mode=="Farm") f.radius else 0f
            if ((id==0 && p.y<f.radius) || p.x-r<0 || p.y-r<0 || p.x+r>=d.x || p.y+r>=d.y) {
                status.text="Căn lại ${targets[id]} hoặc giảm bán kính"; return
            }
            if (RectF(area).apply { inset(-r,-r); if (id==0 && r==0f) bottom+=f.radius }.contains(p.x,p.y)) {
                status.text="Kéo bảng khỏi ${targets[id]}"; return
            }
        }
        val resume=paused && mode=="Farm"
        paused=false
        farming=mode=="Farm"
        active=true
        probe.start(f,mode,resume)
    }
    private fun clear() {
        active=false
        paused=false
        probe.stop()
        dismissPicker()
        panel?.let { wm.removeViewImmediate(it) }
        panel = null
    }
    override fun onConfigurationChanged(config: Configuration) {
        super.onConfigurationChanged(config)
        if (panel != null) onServiceConnected()
    }
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() { if (active) halt(false); dismissPicker() }
    override fun onDestroy() { current.clear(); clear(); super.onDestroy() }
}
