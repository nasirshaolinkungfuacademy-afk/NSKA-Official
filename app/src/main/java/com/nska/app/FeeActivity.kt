package com.nska.academy.app

import android.app.Activity
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class FeeActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val layout = LinearLayout(this)
        layout.orientation = LinearLayout.VERTICAL
        layout.setPadding(40, 40, 40, 40)
        val t = TextView(this)
        t.text = "Fee Record"
        t.textSize = 24f
        layout.addView(t)
        val name = EditText(this)
        name.hint = "Student Name"
        layout.addView(name)
        val amount = EditText(this)
        amount.hint = "Fee Amount"
        layout.addView(amount)
        val b = Button(this)
        b.text = "Save Fee"
        b.setOnClickListener {
            Toast.makeText(this, "Fee Saved: " + amount.text, Toast.LENGTH_SHORT).show()
            finish()
        }
        layout.addView(b)
        setContentView(layout)
    }
}
