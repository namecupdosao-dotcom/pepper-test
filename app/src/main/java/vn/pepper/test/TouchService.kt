package vn.pepper.test

import android.accessibilityservice.AccessibilityService
import android.graphics.*
import android.view.*
import android.view.accessibility.AccessibilityEvent
import android.widget.*
import android.content.res.Configuration

class TouchService : AccessibilityService() {
    private val wm by lazy { requireNotNull(getSystemService(WindowManager::class.java)) }
    private val prefs by lazy { getSharedPreferences("points", MODE_PRIVATE) }
    private val probe = Probe(this)
    private lateinit var status: TextView
    private var panel: View? = null
    private var picker: View? = null
    private val labels = listOf("Joystick", "Đánh", "Ô 1")
    @Suppress("DEPRECATION")
    private fun screen() = Point().also { wm.defaultDisplay.getRealSize(it) }
    private fun key(i: Int) = "${screen().x}x${screen().y}_$i"
    private fun read(i: Int): PointF? {
        val k = key(i)
        if (!prefs.contains(k+"x")) return null
        return PointF(prefs.getFloat(k+"x", 0f), prefs.getFloat(k+"y", 0f))
    }
    private fun params(size: Int) = WindowManager.LayoutParams(size, size,
        WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
        PixelFormat.TRANSLUCENT).apply { gravity = Gravity.TOP or Gravity.LEFT }

    override fun onServiceConnected() {
        clear()
        val lp = params(-2).apply { x = screen().x / 3; y = 48 }
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(0xE6172134.toInt())
        }
        status = TextView(this).apply {
            text = "≡  Pepper • Kéo tại đây"
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(8, 12, 8, 12)
            var dx = 0f
            var dy = 0f
            setOnTouchListener { _, e ->
                when (e.actionMasked) {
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
        fun row(names: List<String>, action: (Int) -> Unit) {
            val line = LinearLayout(this)
            names.forEachIndexed { i, name ->
                line.addView(Button(this).apply {
                    text = name
                    textSize = 12f
                    isAllCaps = false
                    setOnClickListener { if (!probe.busy && picker == null) action(i) }
                })
            }
            box.addView(line)
        }
        row(labels.map { "Chọn $it" }) { choose(it) }
        row(listOf("A • 2s", "B • 5s", "C • Ô 1")) { test(it) }
        wm.addView(box, lp)
        panel = box
    }

    private fun choose(i: Int) {
        val layer = TextView(this).apply {
            text = "Chạm vị trí ${labels[i]}"
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setShadowLayer(6f, 0f, 0f, Color.BLACK)
            setBackgroundColor(0x22000000)
            setOnTouchListener { _, e ->
                if (e.actionMasked == MotionEvent.ACTION_DOWN) {
                    val k = key(i)
                    prefs.edit().putFloat(k+"x", e.rawX).putFloat(k+"y", e.rawY).apply()
                    status.text = "${labels[i]} • ${e.rawX.toInt()}, ${e.rawY.toInt()}"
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
    private fun test(i: Int) {
        val d = screen()
        if (d.x <= d.y) { status.text = "Xoay ngang trước"; return }
        val index = if (i == 2) 2 else 0
        val p = read(index) ?: run { status.text = "Chọn ${labels[index]} trước"; return }
        val attack = if (i == 1) read(1) else null
        if (i == 1 && attack == null) { status.text = "Chọn Đánh trước"; return }
        val mode = listOf("A","B","C")[i]
        status.text = "$mode • Đang chạy"
        probe.run(mode, p, attack, minOf(d.y * .12f, p.y)) { status.text = it }
    }
    private fun clear() {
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
    override fun onInterrupt() { dismissPicker() }
    override fun onDestroy() { clear(); super.onDestroy() }
}