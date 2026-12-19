package com.nska.app

import android.content.Intent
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

    private var ivHeaderAcademyLogo: ImageView? = null
    private var tvHeaderAcademyName: TextView? = null
    private var etStudentName: EditText? = null
    private var etBeltRank: EditText? = null
    private var etPhone: EditText? = null
    private var etPhotoBase64: EditText? = null
    private var btnAddStudent: View? = null
    private var btnRefreshStudents: View? = null
    private var rvStudentsList: RecyclerView? = null
    private var tvStudentsEmpty: TextView? = null

    private var academyLogoBase64: String = ""
    private var academyTitle: String = ""

    private val students = mutableListOf<StudentProfile>()
    private lateinit var adapter: StudentAdapter

    private fun findViewByName(idName: String): View? {
        val id = resources.getIdentifier(idName, "id", packageName)
        return if (id != 0) findViewById(id) else null
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layoutId = resources.getIdentifier("activity_students_list", "layout", packageName)
        if (layoutId != 0) {
            setContentView(layoutId)
        }

        ivHeaderAcademyLogo = findViewByName("ivHeaderAcademyLogo") as? ImageView
        tvHeaderAcademyName = findViewByName("tvHeaderAcademyName") as? TextView
        etStudentName = findViewByName("etStudentName") as? EditText
        etBeltRank = findViewByName("etBeltRank") as? EditText
        etPhone = findViewByName("etPhone") as? EditText
        etPhotoBase64 = findViewByName("etPhotoBase64") as? EditText
        btnAddStudent = findViewByName("btnAddStudent")
            ?: findViewByName("fabAddWarrior")
            ?: findViewByName("btnAddWarrior")
            ?: findViewByName("fabAddStudent")
        btnRefreshStudents = findViewByName("btnRefreshStudents")
        rvStudentsList = findViewByName("rvStudentsList") as? RecyclerView
        tvStudentsEmpty = findViewByName("tvStudentsEmpty") as? TextView

        adapter = StudentAdapter(
            items = students,
            defaultAcademyLogoBase64 = { academyLogoBase64 }
        )
        rvStudentsList?.layoutManager = LinearLayoutManager(this)
        rvStudentsList?.adapter = adapter

        btnAddStudent?.setOnClickListener {
            val name = etStudentName?.text?.toString()?.trim().orEmpty()
            if (name.isNotEmpty()) {
                createStudent()
            } else {
                startActivity(Intent(this, AddStudentActivity::class.java))
            }
        }
        btnRefreshStudents?.setOnClickListener { loadStudents() }

        loadAcademyBranding()
        loadStudents()
    }

    override fun onResume() {
        super.onResume()
        loadStudents()
    }

    private fun loadAcademyBranding() {
        StudentRepository.fetchAcademyLogoBase64 { logo, name ->
            if (isFinishing || isDestroyed) return@fetchAcademyLogoBase64
            academyLogoBase64 = logo
            if (name.isNotBlank()) {
                academyTitle = name
                tvHeaderAcademyName?.text = name.uppercase()
            }
            val bitmap = StudentImageHelper.decodeBase64ToBitmap(logo)
            if (bitmap != null) {
                ivHeaderAcademyLogo?.setImageBitmap(bitmap)
            } else {
                ivHeaderAcademyLogo?.setImageResource(android.R.drawable.sym_def_app_icon)
            }
            adapter.notifyDataSetChanged()
        }
    }

    private fun createStudent() {
        val name = etStudentName?.text?.toString()?.trim().orEmpty()
        val belt = etBeltRank?.text?.toString()?.trim().orEmpty()
        val phone = etPhone?.text?.toString()?.trim().orEmpty()
        val photoBase64 = etPhotoBase64?.text?.toString()?.trim().orEmpty()

        btnAddStudent?.isEnabled = false
        StudentRepository.addStudent(
            name = name,
            beltRank = belt,
            phone = phone,
            photoBase64 = photoBase64,
            academyLogoBase64 = academyLogoBase64,
            academyName = academyTitle,
            onSuccess = {
                if (isFinishing || isDestroyed) return@addStudent
                btnAddStudent?.isEnabled = true
                etStudentName?.text?.clear()
                etBeltRank?.text?.clear()
                etPhone?.text?.clear()
                etPhotoBase64?.text?.clear()
                Toast.makeText(this, "Student added!", Toast.LENGTH_SHORT).show()
                loadStudents()
            },
            onError = { err ->
                if (isFinishing || isDestroyed) return@addStudent
                btnAddStudent?.isEnabled = true
                Toast.makeText(this, err, Toast.LENGTH_SHORT).show()
            }
        )
    }

    private fun loadStudents() {
        StudentRepository.fetchStudents(
            onResult = { list ->
                if (isFinishing || isDestroyed) return@fetchStudents
                students.clear()
                students.addAll(list)
                adapter.notifyDataSetChanged()
                tvStudentsEmpty?.visibility = if (students.isEmpty()) View.VISIBLE else View.GONE
                rvStudentsList?.visibility = if (students.isEmpty()) View.GONE else View.VISIBLE
            },
            onError = { err ->
                if (isFinishing || isDestroyed) return@fetchStudents
                Toast.makeText(this, err, Toast.LENGTH_SHORT).show()
            }
        )
    }

    private class StudentAdapter(
        private val items: List<StudentProfile>,
        private val defaultAcademyLogoBase64: () -> String
    ) : RecyclerView.Adapter<StudentAdapter.StudentViewHolder>() {

        class StudentViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            private fun byId(name: String): View? {
                val ctx = itemView.context
                val resId = ctx.resources.getIdentifier(name, "id", ctx.packageName)
                return if (resId != 0) itemView.findViewById(resId) else null
            }

            val ivStudentPhoto: ImageView? = byId("ivStudentPhoto") as? ImageView
            val ivItemAcademyLogo: ImageView? = byId("ivItemAcademyLogo") as? ImageView
            val tvStudentName: TextView? = byId("tvStudentName") as? TextView
            val tvBeltRank: TextView? = byId("tvStudentBeltRank") as? TextView
            val tvPhone: TextView? = byId("tvStudentPhone") as? TextView
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): StudentViewHolder {
            val ctx = parent.context
            val layoutId = ctx.resources.getIdentifier("item_student_profile", "layout", ctx.packageName)
            val view = if (layoutId != 0) {
                LayoutInflater.from(ctx).inflate(layoutId, parent, false)
            } else {
                View(ctx)
            }
            return StudentViewHolder(view)
        }

        override fun onBindViewHolder(holder: StudentViewHolder, position: Int) {
            val student = items[position]

            holder.tvStudentName?.text = student.name
            holder.tvBeltRank?.text = student.beltRank
            holder.tvPhone?.text = if (student.phone.isNotBlank()) {
                "Phone: ${student.phone}"
            } else {
                "Phone: --"
            }

            val studentBitmap = StudentImageHelper.decodeBase64ToBitmap(student.photoBase64)
            if (studentBitmap != null) {
                holder.ivStudentPhoto?.setImageBitmap(studentBitmap)
            } else {
                holder.ivStudentPhoto?.setImageResource(android.R.drawable.ic_menu_myplaces)
            }

            val logoSource = student.academyLogoBase64.ifBlank { defaultAcademyLogoBase64() }
            val logoBitmap = StudentImageHelper.decodeBase64ToBitmap(logoSource)
            if (logoBitmap != null) {
                holder.ivItemAcademyLogo?.setImageBitmap(logoBitmap)
            } else {
                holder.ivItemAcademyLogo?.setImageResource(android.R.drawable.sym_def_app_icon)
            }
        }

        override fun getItemCount(): Int = items.size
    }
}
