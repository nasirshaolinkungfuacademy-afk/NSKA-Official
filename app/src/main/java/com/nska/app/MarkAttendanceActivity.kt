package com.nska.app

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MarkAttendanceActivity : AppCompatActivity() {

private lateinit var etAttendanceDate: EditText
private lateinit var etStudentId: EditText
private lateinit var etStudentName: EditText
private lateinit var spAttendanceStatus: Spinner
private lateinit var etAttendanceNote: EditText
private lateinit var btnSaveAttendance: Button
private lateinit var btnLoadAttendance: Button
private lateinit var rvAttendanceList: RecyclerView
private lateinit var tvAttendanceEmpty: TextView

private val records = mutableListOf<AttendanceRecord>()
private lateinit var adapter: AttendanceAdapter

override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    setContentView(R.layout.activity_attendance)

    etAttendanceDate = findViewById(R.id.etAttendanceDate)
    etStudentId = findViewById(R.id.etStudentId)
    etStudentName = findViewById(R.id.etStudentName)
    spAttendanceStatus = findViewById(R.id.spAttendanceStatus)
    etAttendanceNote = findViewById(R.id.etAttendanceNote)
    btnSaveAttendance = findViewById(R.id.btnSaveAttendance)
    btnLoadAttendance = findViewById(R.id.btnLoadAttendance)
    rvAttendanceList = findViewById(R.id.rvAttendanceList)
    tvAttendanceEmpty = findViewById(R.id.tvAttendanceEmpty)

    val today = SimpleDateFormat(
        "yyyy-MM-dd",
        Locale.getDefault()
    ).format(Date())

    etAttendanceDate.setText(today)

    val statuses = AttendanceStatus.values()

    spAttendanceStatus.adapter = ArrayAdapter(
        this,
        android.R.layout.simple_spinner_dropdown_item,
        statuses.map { it.label }
    )

    adapter = AttendanceAdapter(records)

    rvAttendanceList.layoutManager = LinearLayoutManager(this)
    rvAttendanceList.adapter = adapter

    btnSaveAttendance.setOnClickListener {
        saveAttendanceRecord()
    }

    btnLoadAttendance.setOnClickListener {
        loadAttendanceForDate()
    }

    loadAttendanceForDate()
}

private fun saveAttendanceRecord() {

    val date = etAttendanceDate.text.toString().trim()
    val studentId = etStudentId.text.toString().trim()
    val studentName = etStudentName.text.toString().trim()

    if (studentId.isEmpty() || studentName.isEmpty()) {
        Toast.makeText(
            this,
            "Enter student ID and name.",
            Toast.LENGTH_SHORT
        ).show()
        return
    }

    val statuses = AttendanceStatus.values()

    val pos = spAttendanceStatus.selectedItemPosition
        .coerceIn(0, statuses.lastIndex)

    val status = statuses[pos]
    val note = etAttendanceNote.text.toString().trim()

    btnSaveAttendance.isEnabled = false

    AttendanceRepository.saveAttendance(
        studentId = studentId,
        studentName = studentName,
        date = date,
        status = status,
        note = note,
        onSuccess = { _ ->

            if (isFinishing || isDestroyed) {
                return@saveAttendance
            }

            btnSaveAttendance.isEnabled = true

            etStudentId.text.clear()
            etStudentName.text.clear()
            etAttendanceNote.text.clear()

            Toast.makeText(
                this,
                "Attendance saved (${status.label}).",
                Toast.LENGTH_SHORT
            ).show()

            loadAttendanceForDate()
        },
        onError = { err ->

            if (isFinishing || isDestroyed) {
                return@saveAttendance
            }

            btnSaveAttendance.isEnabled = true

            Toast.makeText(
                this,
                err,
                Toast.LENGTH_SHORT
            ).show()
        }
    )
}

private fun loadAttendanceForDate() {

    val date = etAttendanceDate.text.toString().trim()

    if (date.isEmpty()) {
        Toast.makeText(
            this,
            "Enter date first.",
            Toast.LENGTH_SHORT
        ).show()
        return
    }

    AttendanceRepository.fetchAttendanceByDate(
        date = date,
        onResult = { list ->

            if (isFinishing || isDestroyed) {
                return@fetchAttendanceByDate
            }

            records.clear()
            records.addAll(list)

            adapter.notifyDataSetChanged()

            tvAttendanceEmpty.visibility =
                if (records.isEmpty()) View.VISIBLE else View.GONE

            rvAttendanceList.visibility =
                if (records.isEmpty()) View.GONE else View.VISIBLE
        },
        onError = { err ->

            if (isFinishing || isDestroyed) {
                return@fetchAttendanceByDate
            }

            Toast.makeText(
                this,
                err,
                Toast.LENGTH_SHORT
            ).show()
        }
    )
}

private class AttendanceAdapter(
    private val items: List<AttendanceRecord>
) : RecyclerView.Adapter<AttendanceAdapter.AttendanceViewHolder>() {

    class AttendanceViewHolder(
        view: View
    ) : RecyclerView.ViewHolder(view) {

        val tvAttendanceStudentName: TextView =
            view.findViewById(R.id.tvAttendanceStudentName)

        val tvAttendanceStatus: TextView =
            view.findViewById(R.id.tvAttendanceStatus)

        val tvAttendanceMeta: TextView =
            view.findViewById(R.id.tvAttendanceMeta)
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): AttendanceViewHolder {

        val view = LayoutInflater.from(parent.context)
            .inflate(
                R.layout.item_attendance_record,
                parent,
                false
            )

        return AttendanceViewHolder(view)
    }

    override fun onBindViewHolder(
        holder: AttendanceViewHolder,
        position: Int
    ) {

        val item = items[position]

        val statusLabel = AttendanceStatus.values()
            .firstOrNull { it.name == item.status }
            ?.label ?: item.status

        holder.tvAttendanceStudentName.text = item.studentName

        holder.tvAttendanceStatus.text =
            statusLabel.uppercase()

        val notePart =
            if (item.note.isNotBlank()) " • ${item.note}" else ""

        holder.tvAttendanceMeta.text =
            "Date: ${item.date}$notePart"
    }

    override fun getItemCount(): Int = items.size
}

}
