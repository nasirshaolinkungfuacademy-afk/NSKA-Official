package com.nska.app

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.widget.*
import androidx.appcompat.app.AppCompatActivity

class LoginActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.parseColor("#0A0A0A"))
            setPadding(60, 60, 60, 60)
        }
        val title = TextView(this).apply {
            text = "NSKA LOGIN"; textSize = 32f
            setTextColor(Color.parseColor("#E53935")); gravity = Gravity.CENTER
            setTypeface(null, android.graphics.Typeface.BOLD)
        }
        val sub = TextView(this).apply {
            text = "Nasir Shaolin Kungfu Academy"; textSize = 14f
            setTextColor(Color.WHITE); gravity = Gravity.CENTER
            setPadding(0, 10, 0, 50)
        }
        val user = EditText(this).apply {
            hint = "Username"; setHintTextColor(Color.GRAY); setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#1E1E1E")); setPadding(30, 30, 30, 30)
        }
        val pass = EditText(this).apply {
            hint = "Password"; setHintTextColor(Color.GRAY); setTextColor(Color.WHITE)
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
            setBackgroundColor(Color.parseColor("#1E1E1E")); setPadding(30, 30, 30, 30)
        }
        val btn = Button(this).apply {
            text = "LOGIN"; setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#E53935"))
            setOnClickListener {
                startActivity(Intent(this@LoginActivity, MainActivity::class.java))
                finish()
            }
        }
        layout.addView(title)
        layout.addView(sub)
        layout.addView(user)
        layout.addView(pass)
        layout.addView(btn)
        setContentView(layout)
    }
}
