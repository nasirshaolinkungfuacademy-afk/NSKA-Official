package com.nska.app

import android.content.Intent
import android.os.Bundle
import android.widget.Button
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
            startActivity(Intent(this, FeeActivity::class.java))
        }
        findViewById<Button>(R.id.btnAttendance).setOnClickListener {
            startActivity(Intent(this, AttendanceActivity::class.java))
        }
        findViewById<Button>(R.id.btnEquipment).setOnClickListener {
            startActivity(Intent(this, EquipmentActivity::class.java))
        }
        findViewById<Button>(R.id.btnStudentCard).setOnClickListener {
            startActivity(Intent(this, StudentCardActivity::class.java))
        }
        findViewById<Button>(R.id.btnLogout).setOnClickListener {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }
    }
}
