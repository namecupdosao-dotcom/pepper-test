package vn.pepper.test

import android.app.Activity
import android.content.Intent
import android.graphics.Point
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.widget.*

class MainActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("points", MODE_PRIVATE) }
    private lateinit var coords: TextView
    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(64,80,64,100)
        }
        fun label(s: String) = TextView(this).apply { text=s; textSize=17f; box.addView(this) }
        fun button(s: String, action: ()->Unit) {
            box.addView(Button(this).apply { text=s; setOnClickListener { action() } })
        }
        label("Pepper Test  /  2.0   •   Dừng trước khi chỉnh")
        button("Mở Trợ năng") { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        label("Trong game, mở Căn trên bảng nổi rồi chọn từng vị trí. Kéo dòng trạng thái để di chuyển bảng. Start chạy từ góc đã chọn.")
        coords = label("")
        val buttons=LinearLayout(this)
        targets.forEachIndexed { i,name ->
            buttons.addView(Button(this).apply {
                text=name
                textSize=12f
                setOnClickListener {
                    if (TouchService.calibrate(i)) moveTaskToBack(true)
                    else Toast.makeText(this@MainActivity,"Bật Trợ năng và Stop trước",Toast.LENGTH_SHORT).show()
                }
            }, LinearLayout.LayoutParams(0,-2,1f))
        }
        box.addView(buttons)
        label("Góc ép theo màn hình")
        val spinner = Spinner(this).apply {
            adapter = ArrayAdapter(this@MainActivity,android.R.layout.simple_spinner_dropdown_item,corners)
            setSelection(prefs.getInt("corner",0))
        }
        box.addView(spinner)
        fun input(s: String, decimal: Boolean = false) = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER or (if (decimal) InputType.TYPE_NUMBER_FLAG_DECIMAL else 0)
            setText(s)
            box.addView(this)
        }
        label("speedScale • 0,25–4 • gợi ý 29 / tốc độ thực")
        val scale = input(prefs.getFloat("speedScale",1f).toString(),true)
        val switches = mutableMapOf<Int,CheckBox>()
        val entries = fields.mapIndexed { i,f ->
            if (i >= 6) {
                val id = i-3
                val cb = CheckBox(this).apply {
                    text="Bật ${targets[id]}"
                    isChecked=prefs.getBoolean("enable$id",false)
                }
                switches[id]=cb
                box.addView(cb)
            }
            label("${f.label}  •  ${f.range.first}–${f.range.last}")
            input(prefs.value(f).toString())
        }
        button("Lưu cho lần Start tiếp theo") save@{
            val factor = scale.text.toString().replace(',','.').toFloatOrNull()
            if (factor == null || factor !in 0.25f..4f) {
                scale.requestFocus(); scale.error="0,25–4"; return@save
            }
            val edit = prefs.edit().putFloat("speedScale",factor).putInt("corner",spinner.selectedItemPosition)
            for ((i,f) in fields.withIndex()) {
                val v = entries[i].text.toString().toIntOrNull()
                if (v == null || v !in f.range) {
                    entries[i].requestFocus(); entries[i].error=f.range.toString(); return@save
                }
                edit.putInt(f.key,v)
            }
            for ((id,cb) in switches) edit.putBoolean("enable$id",cb.isChecked)
            edit.apply()
            Toast.makeText(this,"Đã lưu",Toast.LENGTH_SHORT).show()
        }
        setContentView(ScrollView(this).apply { addView(box) })
    }
    @Suppress("DEPRECATION")
    override fun onResume() {
        super.onResume()
        val d=Point()
        windowManager.defaultDisplay.getRealSize(d)
        coords.text=targets.indices.joinToString("   ") { i ->
            val v=prefs.position(d,i)
            targets[i]+" "+(if (v==null) "—" else "${v.x.toInt()},${v.y.toInt()}")
        }
    }
}