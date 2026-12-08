package com.nska.app

import android.graphics.Color
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity

class ViewStudentsActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val db = DBHelper(this)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#0A0A0A"))
            setPadding(40, 60, 40, 40)
        }
        val head = TextView(this).apply {
            text = "👥 ALL STUDENTS"; textSize = 24f
            setTextColor(Color.parseColor("#E53935"))
            setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(0, 0, 0, 30)
        }
        layout.addView(head)
        val list = db.getStudents()
        if (list.isEmpty()) {
            layout.addView(TextView(this).apply {
                text = "Abhi koi student nahi hai.\nPehle Add Student karo!"
                setTextColor(Color.WHITE); textSize = 16f
            })
        } else {
            for (s in list) {
                val t = TextView(this).apply {
                    text = s; setTextColor(Color.WHITE); textSize = 15f
                    setBackgroundColor(Color.parseColor("#1E1E1E"))
                    setPadding(30, 25, 30, 25)
                }
                layout.addView(t)
                layout.addView(TextView(this).apply { text = "" })
            }
        }
        val scroll = ScrollView(this); scroll.addView(layout)
        setContentView(scroll)
    }
}
