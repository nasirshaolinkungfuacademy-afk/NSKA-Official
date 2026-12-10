package com.nska.app

import android.os.Bundle
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class CreateAccountActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_create_account)
        val btn = findViewById<Button>(R.id.btnCreate)
        btn.setOnClickListener {
            Toast.makeText(this, "Account Ban Gaya!", Toast.LENGTH_SHORT).show()
            finish()
        }
    }
}
