package com.nska.app

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val btnAdd = findViewById<Button>(R.id.btnAdd)
        val btnView = findViewById<Button>(R.id.btnView)
        val btnFee = findViewById<Button>(R.id.btnFee)
        val btnAttendance = findViewById<Button>(R.id.btnAttendance)
        val btnEquipment = findViewById<Button>(R.id.btnEquipment)
        val btnLogout = findViewById<Button>(R.id.btnLogout)

        btnAdd.setOnClickListener {
            startActivity(Intent(this, AddStudentActivity::class.java))
        }
        btnView.setOnClickListener {
            startActivity(Intent(this, ViewStudentsActivity::class.java))
        }
        btnFee.setOnClickListener {
            startActivity(Intent(this, FeeActivity::class.java))
        }
        btnAttendance.setOnClickListener {
            startActivity(Intent(this, AttendanceActivity::class.java))
        }
        btnEquipment.setOnClickListener {
            startActivity(Intent(this, EquipmentActivity::class.java))
        }
        btnLogout.setOnClickListener {
            finish()
        }
    }
}
