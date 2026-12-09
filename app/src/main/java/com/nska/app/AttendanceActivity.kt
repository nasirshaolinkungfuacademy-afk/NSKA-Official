package com.nska.academy.app

import android.app.Activity
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class AttendanceActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val layout = LinearLayout(this)
        layout.orientation = LinearLayout.VERTICAL
        layout.setPadding(40, 40, 40, 40)
        val t = TextView(this)
        t.text = "Today Attendance"
        t.textSize = 24f
        layout.addView(t)
        val s1 = TextView(this)
        s1.text = "Ahmed - Present"
        s1.textSize = 18f
        layout.addView(s1)
        val s2 = TextView(this)
        s2.text = "Bilal - Absent"
        s2.textSize = 18f
        layout.addView(s2)
        val b = Button(this)
        b.text = "Save Attendance"
        b.setOnClickListener {
            Toast.makeText(this, "Attendance Saved!", Toast.LENGTH_SHORT).show()
            finish()
        }
        layout.addView(b)
        setContentView(layout)
    }
}
