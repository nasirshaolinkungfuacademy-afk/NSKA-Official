package com.nska.app

import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.ListView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class AttendanceActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_attendance)
        val list = findViewById<ListView>(R.id.listAttendance)
        val names = DataHelper.students.map { it.name }
        list.adapter = ArrayAdapter(this, android.R.layout.simple_list_item_multiple_choice, names)
        list.choiceMode = ListView.CHOICE_MODE_MULTIPLE
        findViewById<Button>(R.id.btnSaveAttendance).setOnClickListener {
            Toast.makeText(this, "Attendance Save Ho Gayi!", Toast.LENGTH_SHORT).show()
        }
    }
}
