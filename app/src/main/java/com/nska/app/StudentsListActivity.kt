package com.nska.app

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class StudentsListActivity : AppCompatActivity() {

    private lateinit var ivHeaderAcademyLogo: ImageView
    private lateinit var tvHeaderAcademyName: TextView
    private lateinit var etStudentName: EditText
    private lateinit var etBeltRank: EditText
    private lateinit var etPhone: EditText
    private lateinit var etPhotoBase64: EditText
    private lateinit var btnAddStudent: Button
    private lateinit var btnRefreshStudents: Button
    private lateinit var rvStudentsList: RecyclerView
    private lateinit var tvStudentsEmpty: TextView

    private var academyLogoBase64: String = ""
    private var academyTitle: String = ""

    private val students = mutableListOf<StudentProfile>()
    private lateinit var adapter: StudentAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_students_list)

        ivHeaderAcademyLogo = findViewById(R.id.ivHeaderAcademyLogo)
        tvHeaderAcademyName = findViewById(R.id.tvHeaderAcademyName)
        etStudentName = findViewById(R.id.etStudentName)
        etBeltRank = findViewById(R.id.etBeltRank)
        etPhone = findViewById(R.id.etPhone)
        etPhotoBase64 = findViewById(R.id.etPhotoBase64)
        btnAddStudent = findViewById(R.id.btnAddStudent)
        btnRefreshStudents = findViewById(R.id.btnRefreshStudents)
        rvStudentsList = findViewById(R.id.rvStudentsList)
        tvStudentsEmpty = findViewById(R.id.tvStudentsEmpty)

        adapter = StudentAdapter(
            items = students,
            defaultAcademyLogoBase64 = { academyLogoBase64 }
        )
        rvStudentsList.layoutManager = LinearLayoutManager(this)
        rvStudentsList.adapter = adapter

        btnAddStudent.setOnClickListener { createStudent() }
        btnRefreshStudents.setOnClickListener { loadStudents() }

        loadAcademyBranding()
        loadStudents()
    }

    private fun loadAcademyBranding() {
        StudentRepository.fetchAcademyLogoBase64 { logo, name ->
            academyLogoBase64 = logo
            if (name.isNotBlank()) {
                academyTitle = name
                tvHeaderAcademyName.text = name.uppercase()
            }
            val bitmap = StudentImageHelper.decodeBase64ToBitmap(logo)
            if (bitmap != null) {
                ivHeaderAcademyLogo.setImageBitmap(bitmap)
            } else {
                ivHeaderAcademyLogo.setImageResource(android.R.drawable.sym_def_app_icon)
            }
            adapter.notifyDataSetChanged()
        }
    }

    private fun createStudent() {
        val name = etStudentName.text.toString().trim()
        val belt = etBeltRank.text.toString().trim()
        val phone = etPhone.text.toString().trim()
        val photoBase64 = etPhotoBase64.text.toString().trim()

        btnAddStudent.isEnabled = false
        StudentRepository.addStudent(
            name = name,
            beltRank = belt,
            phone = phone,
            photoBase64 = photoBase64,
            academyLogoBase64 = academyLogoBase64,
            academyName = academyTitle,
            onSuccess = {
                btnAddStudent.isEnabled = true
                etStudentName.text.clear()
                etBeltRank.text.clear()
                etPhone.text.clear()
                etPhotoBase64.text.clear()
                Toast.makeText(this, "Student added!", Toast.LENGTH_SHORT).show()
                loadStudents()
            },
            onError = { err ->
                btnAddStudent.isEnabled = true
                Toast.makeText(this, err, Toast.LENGTH_SHORT).show()
            }
        )
    }

    private fun loadStudents() {
        StudentRepository.fetchStudents(
            onResult = { list ->
                students.clear()
                students.addAll(list)
                adapter.notifyDataSetChanged()
                tvStudentsEmpty.visibility = if (students.isEmpty()) View.VISIBLE else View.GONE
                rvStudentsList.visibility = if (students.isEmpty()) View.GONE else View.VISIBLE
            },
            onError = { err ->
                Toast.makeText(this, err, Toast.LENGTH_SHORT).show()
            }
        )
    }

    private class StudentAdapter(
        private val items: List<StudentProfile>,
        private val defaultAcademyLogoBase64: () -> String
    ) : RecyclerView.Adapter<StudentAdapter.StudentViewHolder>() {

        class StudentViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val ivStudentPhoto: ImageView = view.findViewById(R.id.ivStudentPhoto)
            val ivItemAcademyLogo: ImageView = view.findViewById(R.id.ivItemAcademyLogo)
            val tvStudentName: TextView = view.findViewById(R.id.tvStudentName)
            val tvBeltRank: TextView = view.findViewById(R.id.tvStudentBeltRank)
            val tvPhone: TextView = view.findViewById(R.id.tvStudentPhone)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): StudentViewHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_student_profile, parent, false)
            return StudentViewHolder(view)
        }

        override fun onBindViewHolder(holder: StudentViewHolder, position: Int) {
            val student = items[position]

            holder.tvStudentName.text = student.name
            holder.tvBeltRank.text = student.beltRank
            holder.tvPhone.text = if (student.phone.isNotBlank()) {
                "Phone: ${student.phone}"
            } else {
                "Phone: --"
            }

            val studentBitmap = StudentImageHelper.decodeBase64ToBitmap(student.photoBase64)
            if (studentBitmap != null) {
                holder.ivStudentPhoto.setImageBitmap(studentBitmap)
            } else {
                holder.ivStudentPhoto.setImageResource(android.R.drawable.ic_menu_myplaces)
            }

            val logoSource = student.academyLogoBase64.ifBlank { defaultAcademyLogoBase64() }
            val logoBitmap = StudentImageHelper.decodeBase64ToBitmap(logoSource)
            if (logoBitmap != null) {
                holder.ivItemAcademyLogo.setImageBitmap(logoBitmap)
            } else {
                holder.ivItemAcademyLogo.setImageResource(android.R.drawable.sym_def_app_icon)
            }
        }

        override fun getItemCount(): Int = items.size
    }
}
