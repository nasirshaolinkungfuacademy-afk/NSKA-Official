package com.nska.academy.app

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class LoginActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val layout = LinearLayout(this)
        layout.orientation = LinearLayout.VERTICAL
        layout.setPadding(40, 40, 40, 40)
        val t = TextView(this)
        t.text = "Universal Warrior Login"
        t.textSize = 26f
        layout.addView(t)
        val user = EditText(this)
        user.hint = "Username"
        layout.addView(user)
        val pass = EditText(this)
        pass.hint = "Password"
        layout.addView(pass)
        val b = Button(this)
        b.text = "Login"
        b.setOnClickListener {
            if (user.text.toString() == "admin" && pass.text.toString() == "1234") {
                startActivity(Intent(this, MainActivity::class.java))
                finish()
            } else {
                Toast.makeText(this, "Wrong Login", Toast.LENGTH_SHORT).show()
            }
        }
        layout.addView(b)
        setContentView(layout)
    }
}
