package com.nska.app

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.widget.*
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#0A0A0A"))
            setPadding(40, 60, 40, 40)
        }
        val head = TextView(this).apply {
            text = "🥋 NSKA DASHBOARD"; textSize = 24f
            setTextColor(Color.parseColor("#E53935")); gravity = Gravity.CENTER
            setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(0, 0, 0, 10)
        }
        val sub = TextView(this).apply {
            text = "Nasir Shaolin Kungfu Academy"; textSize = 13f
            setTextColor(Color.WHITE); gravity = Gravity.CENTER
            setPadding(0, 0, 0, 40)
        }
        layout.addView(head); layout.addView(sub)
        fun btn(txt: String, color: String, go: Class<*>): Button {
            return Button(this).apply {
                text = txt; setTextColor(Color.WHITE)
                setBackgroundColor(Color.parseColor(color)); textSize = 16f
                setOnClickListener { startActivity(Intent(this@MainActivity, go)) }
            }
        }
        layout.addView(btn("➕ ADD STUDENT", "#E53935", AddStudentActivity::class.java))
        layout.addView(btn("👥 VIEW STUDENTS", "#1E1E1E", ViewStudentsActivity::class.java))
        layout.addView(btn("💰 FEE RECORD", "#FFB300", FeeActivity::class.java))
        layout.addView(btn("✅ ATTENDANCE", "#2E7D32", AttendanceActivity::class.java))
        layout.addView(btn("🥋 EQUIPMENT", "#1565C0", EquipmentActivity::class.java))
        val foot = TextView(this).apply {
            text = "NSKA-OFFICIAL"; textSize = 11f
            setTextColor(Color.GRAY); gravity = Gravity.CENTER
            setPadding(0, 60, 0, 0)
        }
        layout.addView(foot)
        val scroll = ScrollView(this); scroll.addView(layout)
        setContentView(scroll)
    }
}
