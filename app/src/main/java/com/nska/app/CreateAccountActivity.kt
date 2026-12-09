package com.nska.app

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class CreateAccountActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_create_account)

        val etNewUser = findViewById<EditText>(R.id.etNewUser)
        val etNewPass = findViewById<EditText>(R.id.etNewPass)
        val btnCreate = findViewById<Button>(R.id.btnCreate)

        btnCreate.setOnClickListener {
            val u = etNewUser.text.toString()
            val p = etNewPass.text.toString()
            if (u.isEmpty() || p.isEmpty()) {
                Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show()
            } else {
                val prefs = getSharedPreferences("NSKA", MODE_PRIVATE)
                prefs.edit().putString("user", u).putString("pass", p).apply()
                Toast.makeText(this, "Account Created Successfully! Please Login", Toast.LENGTH_SHORT).show()
                finish()
            }
        }
    }
}
