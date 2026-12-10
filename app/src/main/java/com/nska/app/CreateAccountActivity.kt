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
        findViewById<Button>(R.id.btnCreate).setOnClickListener {
            val name = findViewById<EditText>(R.id.etName).text.toString()
            if (name.isNotEmpty()) { Toast.makeText(this, "Account Ban Gaya: $name", Toast.LENGTH_SHORT).show(); finish() }
            else Toast.makeText(this, "Naam Likhein", Toast.LENGTH_SHORT).show()
        }
    }
}
