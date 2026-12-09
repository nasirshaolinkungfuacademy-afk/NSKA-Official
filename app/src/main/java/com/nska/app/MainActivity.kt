package com.nska.app

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        findViewById<Button>(R.id.btnAddStudent).setOnClickListener {
            startActivity(Intent(this, AddStudentActivity::class.java))
        }
        findViewById<Button>(R.id.btnViewStudents).setOnClickListener {
            startActivity(Intent(this, ViewStudentsActivity::class.java))
        }
        findViewById<Button>(R.id.btnAddFee).setOnClickListener {
            startActivity(Intent(this, AddFeeActivity::class.java))
        }
        findViewById<Button>(R.id.btnViewFees).setOnClickListener {
            startActivity(Intent(this, ViewFeesActivity::class.java))
        }
    }
}
