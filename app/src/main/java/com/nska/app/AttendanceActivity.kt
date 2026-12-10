package com.nska.app

import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.nska.app.databinding.ActivityAttendanceBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AttendanceActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAttendanceBinding
    private lateinit var dbHelper: DBHelper

    private val statusOptions = listOf("Present", "Absent", "Leave")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAttendanceBinding.inflate(layoutInflater)
        setContentView(binding.root)

        dbHelper = DBHelper(this)

        setupStatusSpinner()
        setDefaultTodayDate()
        refreshAttendanceList()

        binding.btnSaveAttendance.setOnClickListener {
            saveAttendanceRecord()
        }
    }

    private fun setupStatusSpinner() {
        val adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            statusOptions
        ).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
        binding.spinnerStatus.adapter = adapter
    }

    private fun setDefaultTodayDate() {
        if (binding.etAttendanceDate.text.isNullOrBlank()) {
            val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
            binding.etAttendanceDate.setText(today)
        }
    }

    private fun saveAttendanceRecord() {
        val studentName = binding.etStudentName.text?.toString()?.trim().orEmpty()
        val date = binding.etAttendanceDate.text?.toString()?.trim().orEmpty()
        val status = binding.spinnerStatus.selectedItem?.toString().orEmpty()

        binding.etStudentName.error = null
        binding.etAttendanceDate.error = null

        if (studentName.isEmpty()) {
            binding.etStudentName.error = "Student ka naam likho"
            binding.etStudentName.requestFocus()
            return
        }

        if (date.isEmpty()) {
            binding.etAttendanceDate.error = "Date likho (yyyy-MM-dd)"
            binding.etAttendanceDate.requestFocus()
            return
        }

        val saved = dbHelper.addAttendance(
            name = studentName,
            date = date,
            status = status
        )

        if (saved) {
            DataHelper.attendance.add("$studentName | $date | $status")
            Toast.makeText(this, "Attendance save ho gayi ($status)", Toast.LENGTH_SHORT).show()
            binding.etStudentName.text?.clear()
            refreshAttendanceList()
        } else {
            Toast.makeText(this, "Attendance save nahi ho saki", Toast.LENGTH_SHORT).show()
        }
    }

    private fun refreshAttendanceList() {
        val records = dbHelper.getAttendance()
        val displayItems = if (records.isEmpty()) {
            listOf("Koi Attendance Record Nahi Hai")
        } else {
            records
        }

        binding.listAttendance.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_list_item_1,
            displayItems
        )
    }
}
