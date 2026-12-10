package com.nska.app

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.ListView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class AttendanceActivity : AppCompatActivity() {

    private lateinit var list: ListView
    private lateinit var names: List<String>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_attendance)

        list = findViewById<ListView>(R.id.listAttendance)
        names = DataHelper.students.map { it.name }
        val adapter = ArrayAdapter(this, android.R.layout.simple_list_item_multiple_choice, names)
        list.adapter = adapter
        list.choiceMode = ListView.CHOICE_MODE_MULTIPLE

        findViewById<Button>(R.id.btnSaveAttendance).setOnClickListener {
            Toast.makeText(this, "Attendance Saved!", Toast.LENGTH_SHORT).show()
        }

        findViewById<Button>(R.id.btnQRScan).setOnClickListener {
            val intent = Intent(this, QRScannerActivity::class.java)
            startActivityForResult(intent, 100)
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 100 && resultCode == Activity.RESULT_OK) {
            val code = data?.getStringExtra("SCAN_RESULT") ?: ""
            if (code.isNotEmpty()) {
                Toast.makeText(this, "Scanned: $code", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
