package com.nska.academy.app

import android.app.Activity
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class AddStudentActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val layout = LinearLayout(this)
        layout.orientation = LinearLayout.VERTICAL
        layout.setPadding(40, 40, 40, 40)
        val t = TextView(this)
        t.text = "Add New Student"
        t.textSize = 24f
        layout.addView(t)
        val name = EditText(this)
        name.hint = "Student Name"
        layout.addView(name)
        val age = EditText(this)
        age.hint = "Age"
        layout.addView(age)
        val phone = EditText(this)
        phone.hint = "Phone Number"
        layout.addView(phone)
        val b = Button(this)
        b.text = "Save Student"
        b.setOnClickListener {
            if (name.text.isEmpty()) {
                Toast.makeText(this, "Name likho!", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "Saved: " + name.text, Toast.LENGTH_SHORT).show()
                finish()
            }
        }
        layout.addView(b)
        setContentView(layout)
    }
}
