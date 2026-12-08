package com.nska.app

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class SplashActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.parseColor("#0A0A0A"))
            setPadding(60, 60, 60, 60)
        }

        val logo = TextView(this).apply {
            text = "🥋"
            textSize = 90f
            gravity = Gravity.CENTER
        }

        val title = TextView(this).apply {
            text = "NSKA"
            textSize = 48f
            setTextColor(Color.parseColor("#E53935"))
            gravity = Gravity.CENTER
            setTypeface(null, android.graphics.Typeface.BOLD)
        }

        val sub = TextView(this).apply {
            text = "NASIR SHAOLIN\nKUNGFU ACADEMY"
            textSize = 18f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setTypeface(null, android.graphics.Typeface.BOLD)
        }

        val tag = TextView(this).apply {
            text = "DISCIPLINE • RESPECT • POWER"
            textSize = 12f
            setTextColor(Color.parseColor("#FFB300"))
            gravity = Gravity.CENTER
            setPadding(0, 40, 0, 0)
        }

        val off = TextView(this).apply {
            text = "NSKA-OFFICIAL"
            textSize = 11f
            setTextColor(Color.GRAY)
            gravity = Gravity.CENTER
            setPadding(0, 100, 0, 0)
        }

        layout.addView(logo)
        layout.addView(title)
        layout.addView(sub)
        layout.addView(tag)
        layout.addView(off)
        setContentView(layout)

        Handler(Looper.getMainLooper()).postDelayed({
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }, 2500)
    }
}
