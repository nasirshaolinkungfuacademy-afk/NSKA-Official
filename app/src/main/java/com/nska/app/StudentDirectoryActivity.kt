package com.nska.app

import android.app.AlertDialog
import android.os.Bundle
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.nska.app.databinding.ActivityStudentDirectoryBinding
import com.nska.app.databinding.ItemStudentCardBinding
import java.text.NumberFormat
import java.util.Locale

class StudentDirectoryActivity : AppCompatActivity() {

    private lateinit var binding: ActivityStudentDirectoryBinding
    private val auth by lazy { FirebaseAuth.getInstance() }
    private val firestore by lazy { FirebaseFirestore.getInstance() }

    private val allStudents = mutableListOf<StudentModel>()
    private val filteredStudents = mutableListOf<StudentModel>()
    private val branchOptions = mutableListOf("All Branches")
    private lateinit var adapter: StudentAdapter

    private fun academyDocRef() = firestore.collection("academies")
        .document(auth.currentUser?.uid ?: "default_academy")

    private fun findView(root: View, idName: String): View? {
        val id = resources.getIdentifier(idName, "id", packageName)
        return if (id != 0) root.findViewById(id) else null
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityStudentDirectoryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        findView(binding.root, "btnBack")?.setOnClickListener { finish() }

        adapter = StudentAdapter(
            items = filteredStudents,
            onEdit = { student -> showStudentFormDialog(student) },
            onDelete = { student -> confirmDeleteStudent(student) }
        )

        val rv = findView(binding.root, "rvStudents") as? RecyclerView
        rv?.layoutManager = LinearLayoutManager(this)
        rv?.adapter = adapter

        findView(binding.root, "fabAddStudent")?.setOnClickListener {
            showStudentFormDialog(existing = null)
        }

        val etSearch = findView(binding.root, "etSearchStudent") as? EditText
        etSearch?.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                applyFilters()
            }
            override fun afterTextChanged(s: Editable?) = Unit
        })

        loadBranchesAndStudents()
    }

    private fun loadBranchesAndStudents() {
        academyDocRef().collection("branches").get()
            .addOnSuccessListener { snap ->
                if (isFinishing || isDestroyed) return@addOnSuccessListener
                branchOptions.clear()
                branchOptions.add("All Branches")
                for (doc in snap.documents) {
                    val bName = doc.getString("branchName").orEmpty()
                    if (bName.isNotBlank() && !branchOptions.contains(bName)) {
                        branchOptions.add(bName)
                    }
                }
                val spinner = findView(binding.root, "spFilterBranch") as? Spinner
                val spAdapter = ArrayAdapter(
                    this,
                    android.R.layout.simple_spinner_dropdown_item,
                    branchOptions
                )
                spinner?.adapter = spAdapter
                spinner?.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                    override fun onItemSelected(parent: AdapterView<*>?, view: View?, pos: Int, id: Long) {
                        applyFilters()
                    }
                    override fun onNothingSelected(parent: AdapterView<*>?) = Unit
                }
            }

        academyDocRef().collection("students")
            .addSnapshotListener { snap, err ->
                if (err != null || snap == null || isFinishing || isDestroyed) return@addSnapshotListener
                allStudents.clear()
                for (doc in snap.documents) {
                    val base = doc.toObject(StudentModel::class.java)?.copy(id = doc.id)
                    if (base != null) {
                        val enriched = base.copy(
                            beltRank = doc.getString("beltRank").orEmpty().ifBlank { base.beltRank },
                            branchName = doc.getString("branchName").orEmpty().ifBlank { base.branchName }
                        )
                        allStudents.add(enriched)
                    }
                }
                applyFilters()
            }
    }

    private fun applyFilters() {
        val etSearch = findView(binding.root, "etSearchStudent") as? EditText
        val spinner = findView(binding.root, "spFilterBranch") as? Spinner
        val tvSummary = findView(binding.root, "tvStudentCountSummary") as? TextView

        val query = etSearch?.text?.toString()?.trim()?.lowercase(Locale.getDefault()).orEmpty()
        val selectedBranch = spinner?.selectedItem?.toString() ?: "All Branches"

        filteredStudents.clear()
        for (s in allStudents) {
            val matchesBranch = selectedBranch == "All Branches" || s.branchName.equals(selectedBranch, ignoreCase = true)
            val matchesQuery = query.isEmpty() ||
                s.fullName.lowercase(Locale.getDefault()).contains(query) ||
                s.studentCode.lowercase(Locale.getDefault()).contains(query) ||
                s.phone.lowercase(Locale.getDefault()).contains(query) ||
                s.beltRank.lowercase(Locale.getDefault()).contains(query)
            if (matchesBranch && matchesQuery) {
                filteredStudents.add(s)
            }
        }

        tvSummary?.text = "${filteredStudents.size} Active Warriors (${filteredStudents.size} Shown)"
        adapter.notifyDataSetChanged()
    }

    private fun showStudentFormDialog(existing: StudentModel?) {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 24, 48, 8)
        }

        val etName = EditText(this).apply {
            hint = "Full Name"
            setText(existing?.fullName.orEmpty())
        }
        val etCode = EditText(this).apply {
            hint = "Student ID / Code (e.g. STU-001)"
            setText(existing?.studentCode.orEmpty())
        }
        val etPhone = EditText(this).apply {
            hint = "Phone Number"
            setText(existing?.phone.orEmpty())
        }
        val etBranch = EditText(this).apply {
            hint = "Branch Name"
            setText(existing?.branchName.orEmpty())
        }
        val etRank = EditText(this).apply {
            hint = "Belt / Rank"
            setText(existing?.beltRank.orEmpty())
        }
        val etFee = EditText(this).apply {
            hint = "Monthly Fee (Rs)"
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            setText(if (existing != null && existing.monthlyFeePkr > 0) existing.monthlyFeePkr.toLong().toString() else "")
        }

        listOf(etName, etCode, etPhone, etBranch, etRank, etFee).forEach { container.addView(it) }

        AlertDialog.Builder(this)
            .setTitle(if (existing == null) "Add Student" else "Edit Student")
            .setView(container)
            .setPositiveButton("Save") { _, _ ->
                val name = etName.text.toString().trim()
                if (name.isEmpty()) {
                    Toast.makeText(this, "Student name required", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                val code = etCode.text.toString().trim().ifEmpty {
                    "STU-${(100..999).random()}"
                }
                val feeVal = etFee.text.toString().trim().toDoubleOrNull() ?: 0.0

                val docRef = if (existing != null && existing.id.isNotEmpty()) {
                    academyDocRef().collection("students").document(existing.id)
                } else {
                    academyDocRef().collection("students").document()
                }

                val model = (existing ?: StudentModel()).copy(
                    id = docRef.id,
                    studentCode = code,
                    fullName = name,
                    phone = etPhone.text.toString().trim(),
                    branchName = etBranch.text.toString().trim(),
                    beltRank = etRank.text.toString().trim(),
                    monthlyFeePkr = feeVal
                )

                docRef.set(model)
                    .addOnSuccessListener {
                        Toast.makeText(this, "Student saved", Toast.LENGTH_SHORT).show()
                    }
                    .addOnFailureListener { e ->
                        Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_LONG).show()
                    }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun confirmDeleteStudent(student: StudentModel) {
        AlertDialog.Builder(this)
            .setTitle("Delete Student")
            .setMessage("Remove ${student.fullName} (${student.studentCode})?")
            .setPositiveButton("Delete") { _, _ ->
                if (student.id.isNotEmpty()) {
                    academyDocRef().collection("students").document(student.id).delete()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private class StudentAdapter(
        private val items: List<StudentModel>,
        private val onEdit: (StudentModel) -> Unit,
        private val onDelete: (StudentModel) -> Unit
    ) : RecyclerView.Adapter<StudentAdapter.VH>() {

        class VH(val binding: ItemStudentCardBinding) : RecyclerView.ViewHolder(binding.root)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val b = ItemStudentCardBinding.inflate(LayoutInflater.from(parent.context), parent, false)
            return VH(b)
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            val s = items[position]
            val root = holder.binding.root
            val ctx = root.context

            fun byId(name: String): View? {
                val resId = ctx.resources.getIdentifier(name, "id", ctx.packageName)
                return if (resId != 0) root.findViewById(resId) else null
            }

            (byId("tvStudentName") as? TextView)?.text = s.fullName
            (byId("tvStudentStatus") as? TextView)?.text = "Active"
            (byId("tvStudentCodeAndRank") as? TextView)?.text = listOf(s.studentCode, s.beltRank)
                .filter { it.isNotBlank() }
                .joinToString(" • ")

            val feeFormatted = NumberFormat.getNumberInstance(Locale.US).format(s.monthlyFeePkr.toLong())
            (byId("tvStudentBranchAndFee") as? TextView)?.text = listOf(
                s.branchName.ifBlank { "General Branch" },
                "Monthly Fee: Rs $feeFormatted"
            ).joinToString(" • ")

            byId("btnEditStudent")?.setOnClickListener { onEdit(s) }
            byId("btnDeleteStudent")?.setOnClickListener { onDelete(s) }
        }

        override fun getItemCount(): Int = items.size
    }
}
