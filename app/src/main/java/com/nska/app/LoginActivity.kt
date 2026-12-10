package com.nska.app

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class LoginActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)
        val etEmail = findViewById<EditText>(R.id.etEmail)
        val etPassword = findViewById<EditText>(R.id.etPassword)
        findViewById<Button>(R.id.btnLogin).setOnClickListener {
            if (etEmail.text.isNotEmpty() && etPassword.text.isNotEmpty()) {
                startActivity(Intent(this, MainActivity::class.java)); finish()
            } else Toast.makeText(this, "Email aur Password Likhein", Toast.LENGTH_SHORT).show()
        }
        findViewById<Button>(R.id.btnCreateAccount).setOnClickListener { startActivity(Intent(this, CreateAccountActivity::class.java)) }
    }
}
