package com.nska.app

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        findViewById<Button>(R.id.btnAdd).setOnClickListener {
            startActivity(Intent(this, AddStudentActivity::class.java))
        }
        findViewById<Button>(R.id.btnView).setOnClickListener {
            startActivity(Intent(this, ViewStudentsActivity::class.java))
        }
        findViewById<Button>(R.id.btnFee).setOnClickListener {
            Toast.makeText(this, "Fee - Coming Soon", Toast.LENGTH_SHORT).show()
        }
        findViewById<Button>(R.id.btnAttendance).setOnClickListener {
            Toast.makeText(this, "Attendance - Coming Soon", Toast.LENGTH_SHORT).show()
        }
        findViewById<Button>(R.id.btnEquipment).setOnClickListener {
            Toast.makeText(this, "Equipment - Coming Soon", Toast.LENGTH_SHORT).show()
        }
        findViewById<Button>(R.id.btnStudentCard).setOnClickListener {
            Toast.makeText(this, "Student Card - Coming Soon", Toast.LENGTH_SHORT).show()
        }
        findViewById<Button>(R.id.btnLogout).setOnClickListener {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }
    }
}
