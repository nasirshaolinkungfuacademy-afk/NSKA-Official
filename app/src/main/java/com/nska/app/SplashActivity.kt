package com.nska.academy.app

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.LinearLayout
import android.widget.TextView

class SplashActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val layout = LinearLayout(this)
        layout.orientation = LinearLayout.VERTICAL
        layout.setBackgroundColor(Color.BLACK)
        layout.gravity = android.view.Gravity.CENTER
        layout.setPadding(32, 32, 32, 32)

        val t = TextView(this)
        t.text = "Universal Warrior"
        t.textSize = 32f
        t.setTextColor(Color.parseColor("#FFD700"))
        t.gravity = android.view.Gravity.CENTER
        layout.addView(t)

        val t2 = TextView(this)
        t2.text = "Nasir Shaolin Kungfu Academy"
        t2.textSize = 16f
        t2.setTextColor(Color.WHITE)
        t2.gravity = android.view.Gravity.CENTER
        layout.addView(t2)

        setContentView(layout)
        Handler(Looper.getMainLooper()).postDelayed({
            startActivity(Intent(this, MainActivity::class.java))
            finish()
        }, 2000)
    }
}
