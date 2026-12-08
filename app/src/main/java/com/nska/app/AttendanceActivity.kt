package com.nska.app

import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import java.text.SimpleDateFormat
import java.util.*

class AttendanceActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val db = DBHelper(this)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#0A0A0A"))
            setPadding(50, 60, 50, 50)
        }
        val head = TextView(this).apply {
            text = "✅ ATTENDANCE"; textSize = 24f
            setTextColor(Color.parseColor("#2E7D32")); gravity = Gravity.CENTER
            setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(0, 0, 0, 40)
        }
        layout.addView(head)
        val name = EditText(this).apply {
            hint = "Student Name"; setHintTextColor(Color.GRAY); setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#1E1E1E")); setPadding(30, 30, 30, 30)
        }
        val date = SimpleDateFormat("dd-MM-yyyy", Locale.getDefault()).format(Date())
        val dateTxt = TextView(this).apply {
            text = "Date: $date"; setTextColor(Color.WHITE); textSize = 16f
            gravity = Gravity.CENTER; setPadding(0, 20, 0, 20)
        }
        val btnP = Button(this).apply {
            text = "✅ PRESENT"; setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#2E7D32")); textSize = 17f
        }
        val btnA = Button(this).apply {
            text = "❌ ABSENT"; setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#E53935")); textSize = 17f
        }
        btnP.setOnClickListener {
            if (name.text.isEmpty()) Toast.makeText(this, "Naam likho!", Toast.LENGTH_SHORT).show()
            else { db.addAttendance(name.text.toString(), date, "Present"); Toast.makeText(this, "Present Mark! ✅", Toast.LENGTH_SHORT).show(); name.setText("") }
        }
        btnA.setOnClickListener {
            if (name.text.isEmpty()) Toast.makeText(this, "Naam likho!", Toast.LENGTH_SHORT).show()
            else { db.addAttendance(name.text.toString(), date, "Absent"); Toast.makeText(this, "Absent Mark! ❌", Toast.LENGTH_SHORT).show(); name.setText("") }
        }
        layout.addView(name); layout.addView(dateTxt)
        layout.addView(btnP); layout.addView(TextView(this).apply { text = "" })
        layout.addView(btnA)
        val scroll = ScrollView(this); scroll.addView(layout)
        setContentView(scroll)
    }
}
