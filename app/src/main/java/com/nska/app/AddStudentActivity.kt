package com.nska.app

import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.widget.*
import androidx.appcompat.app.AppCompatActivity

class AddStudentActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val db = DBHelper(this)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#0A0A0A"))
            setPadding(50, 60, 50, 50)
        }
        val head = TextView(this).apply {
            text = "➕ ADD STUDENT"; textSize = 24f
            setTextColor(Color.parseColor("#E53935")); gravity = Gravity.CENTER
            setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(0, 0, 0, 40)
        }
        layout.addView(head)
        fun input(h: String): EditText {
            return EditText(this).apply {
                hint = h; setHintTextColor(Color.GRAY); setTextColor(Color.WHITE)
                setBackgroundColor(Color.parseColor("#1E1E1E")); setPadding(30, 30, 30, 30)
            }
        }
        val name = input("Student Name")
        val phone = input("Phone Number")
        val belt = input("Belt - White / Yellow / Green / Black")
        val fee = input("Monthly Fee")
        val date = input("Joining Date")
        val btn = Button(this).apply {
            text = "SAVE STUDENT"; setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#E53935")); textSize = 17f
        }
        btn.setOnClickListener {
            if (name.text.isEmpty() || phone.text.isEmpty()) {
                Toast.makeText(this, "Naam aur Phone zaroori hai!", Toast.LENGTH_SHORT).show()
            } else {
                if (db.addStudent(name.text.toString(), phone.text.toString(), belt.text.toString(), fee.text.toString(), date.text.toString())) {
                    Toast.makeText(this, "Student Save Hogaya! ✅", Toast.LENGTH_SHORT).show()
                    finish()
                } else Toast.makeText(this, "Error!", Toast.LENGTH_SHORT).show()
            }
        }
        layout.addView(name); layout.addView(TextView(this).apply { text = "" })
        layout.addView(phone); layout.addView(TextView(this).apply { text = "" })
        layout.addView(belt); layout.addView(TextView(this).apply { text = "" })
        layout.addView(fee); layout.addView(TextView(this).apply { text = "" })
        layout.addView(date); layout.addView(TextView(this).apply { text = "" })
        layout.addView(btn)
        val scroll = ScrollView(this); scroll.addView(layout)
        setContentView(scroll)
    }
}
