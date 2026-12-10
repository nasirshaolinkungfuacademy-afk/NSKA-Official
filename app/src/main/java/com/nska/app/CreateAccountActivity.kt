package com.nasirshaolinkungfu.academy

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class CreateAccountActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_create_account)

        val etName = findViewById<EditText>(R.id.etName)
        val btnCreate = findViewById<Button>(R.id.btnCreate)

        btnCreate.setOnClickListener {
            val name = etName.text.toString().trim()
            if (name.isNotEmpty()) {
                val prefs = getSharedPreferences("account", MODE_PRIVATE)
                prefs.edit().putString("name", name).apply()
                Toast.makeText(this, "Account Ban Gaya: $name", Toast.LENGTH_SHORT).show()
                startActivity(Intent(this, MainActivity::class.java))
                finish()
            } else {
                Toast.makeText(this, "Naam Likhein", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
