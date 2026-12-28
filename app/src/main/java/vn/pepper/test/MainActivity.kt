package vn.pepper.test

import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.provider.Settings
import android.widget.*

class MainActivity : Activity() {
    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(64, 80, 64, 80)
        }
        box.addView(TextView(this).apply {
            textSize = 20f
            text = "Pepper Test  •  Giai đoạn 1\n\nBật Trợ năng → Pepper Test, rồi vào Roblox màn hình ngang.\nKéo dòng trạng thái để di chuyển bảng. Bấm Chọn và chạm vào từng vị trí.\n\nA   Kéo lên 2 giây\nB   Kéo lên và giữ đánh 5 giây\nC   Chạm ô 1 một lần\n\nTắt dịch vụ để gỡ bảng nổi."
        })
        box.addView(Button(this).apply {
            text = "Mở Trợ năng"
            setOnClickListener { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        })
        setContentView(ScrollView(this).apply { addView(box) })
    }
}