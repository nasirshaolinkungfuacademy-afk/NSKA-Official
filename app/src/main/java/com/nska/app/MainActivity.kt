package com.nska.academy.app

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val layout = LinearLayout(this)
        layout.orientation = LinearLayout.VERTICAL
        layout.setPadding(40, 40, 40, 40)
        layout.setBackgroundColor(Color.BLACK)

        val title = TextView(this)
        title.text = "NSKA - Nasir Shaolin Kung Fu Academy"
        title.textSize = 22f
        title.setTextColor(Color.RED)
        layout.addView(title)

        fun btn(txt: String, cls: Class<*>): Button {
            val b = Button(this)
            b.text = txt
            b.setOnClickListener { startActivity(Intent(this, cls)) }
            layout.addView(b)
            return b
        }

        btn("Add Student", AddStudentActivity::class.java)
        btn("View Students", ViewStudentsActivity::class.java)
        btn("Fee Record", FeeActivity::class.java)
        btn("Attendance", AttendanceActivity::class.java)
        btn("Equipment", EquipmentActivity::class.java)
        setContentView(layout)
    }
}
