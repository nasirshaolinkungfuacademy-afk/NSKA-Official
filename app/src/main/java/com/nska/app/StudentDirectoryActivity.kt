package com.nska.app

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.nska.app.databinding.ActivityStudentDirectoryBinding
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToLong

data class StudentDirectoryItem(
    val id: String,
    val name: String,
    val studentCode: String,
    val belt: String,
    val style: String,
    val status: String,
    val phone: String,
    val guardian: String,
    val feeAmount: Double,
    val currencyCode: String
)

private fun formatPkrFee(amount: Double, currencyCode: String = "PKR"): String {
    val code = currencyCode.trim().uppercase(Locale.US).ifEmpty { "PKR" }
    val formatter = NumberFormat.getNumberInstance(Locale.US)
    val rounded = amount.roundToLong()
    return if (amount == rounded.toDouble()) {
        "$code ${formatter.format(rounded)}"
    } else {
        "$code ${formatter.format(amount)}"
    }
}

class StudentDirectoryActivity : AppCompatActivity() {

    private lateinit var binding: ActivityStudentDirectoryBinding
    private val firestore by lazy { FirebaseFirestore.getInstance() }
    private val auth by lazy { FirebaseAuth.getInstance() }

    private var academyId: String = ""
    private val allStudents = mutableListOf<StudentDirectoryItem>()
    private val filteredStudents = mutableListOf<StudentDirectoryItem>()
    private lateinit var adapter: StudentDirectoryAdapter

    private var selectedStatus = "All"
    private var selectedBelt = "All"
    private var selectedStyle = "All Styles"
    private var searchQuery = ""
    private var isFirstResume = true

    private val baseStyles = listOf(
        "All Styles",
        "Shaolin Kung Fu",
        "Sanda",
        "Karate",
        "Taekwondo",
        "Kickboxing",
        "Boxing",
        "Judo",
        "BJJ",
        "Fitness",
        "Self-Defense"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityStudentDirectoryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val prefs = getSharedPreferences("academy_prefs", Context.MODE_PRIVATE)
        academyId = intent.getStringExtra("EXTRA_USER_UID")
            ?.trim()
            .orEmpty()
            .ifEmpty { intent.getStringExtra("academy_id")?.trim().orEmpty() }
            .ifEmpty { prefs.getString("academy_id", "").orEmpty().trim() }
            .ifEmpty { auth.currentUser?.uid.orEmpty() }

        setupTopActions()
        setupFilters()
        setupRecyclerView()
        loadStudents()
    }

    override fun onResume() {
        super.onResume()
        if (isFirstResume) {
            isFirstResume = false
            return
        }
        loadStudents()
    }

    private fun openAddOrEditStudent(studentId: String? = null) {
        try {
            val intent = Intent(this, AddStudentActivity::class.java).apply {
                if (studentId != null) putExtra("STUDENT_ID", studentId)
                if (academyId.isNotEmpty()) {
                    putExtra("EXTRA_USER_UID", academyId)
                    putExtra("academy_id", academyId)
                }
            }
            startActivity(intent)
        } catch (e: Exception) {
            Log.e("StudentDirectory", "Failed to open AddStudentActivity", e)
            Toast.makeText(this, "Cannot open Add Warrior: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun findOptionalViewByName(idName: String): View? {
        val id = resources.getIdentifier(idName, "id", packageName)
        return if (id != 0) findViewById(id) else null
    }

    private fun setupTopActions() {
        binding.btnBack.setOnClickListener { finish() }

        binding.btnAddStudent.setOnClickListener {
            openAddOrEditStudent()
        }

        // Extra safety for alternate Add Warrior button IDs
        val altIds = listOf("btnAddStudentFromList", "fabAddWarrior", "btnAddWarrior", "fabAddStudent")
        for (idName in altIds) {
            findOptionalViewByName(idName)?.setOnClickListener {
                openAddOrEditStudent()
            }
        }

        binding.btnResetFilters.setOnClickListener {
            selectedStatus = "All"
            selectedBelt = "All"
            selectedStyle = "All Styles"
            searchQuery = ""
            binding.etSearchStudent.setText("")
            binding.spStatusFilter.setSelection(0, false)
            binding.spBeltFilter.setSelection(0, false)
            binding.spStyleFilter.setSelection(0, false)
            applyFilters()
        }
    }

    private fun setupFilters() {
        val statusOptions = listOf("All", "Active", "Inactive")
        binding.spStatusFilter.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, statusOptions).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
        binding.spStatusFilter.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                selectedStatus = statusOptions[position]
                applyFilters()
            }
            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
        }

        val defaultBelts = listOf("All", "Level 1", "Level 2", "Level 3", "Black Belt")
        binding.spBeltFilter.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, defaultBelts).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
        binding.spBeltFilter.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                selectedBelt = (parent?.getItemAtPosition(position) as? String) ?: "All"
                applyFilters()
            }
            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
        }

        binding.spStyleFilter.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, baseStyles).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
        binding.spStyleFilter.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                selectedStyle = (parent?.getItemAtPosition(position) as? String) ?: "All Styles"
                applyFilters()
            }
            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
        }

        binding.etSearchStudent.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                searchQuery = s?.toString()?.trim().orEmpty()
                applyFilters()
            }
            override fun afterTextChanged(s: Editable?) = Unit
        })
    }

    private fun refreshDynamicFilters() {
        val beltOptions = mutableListOf("All", "Level 1", "Level 2", "Level 3", "Black Belt")
        allStudents.map { it.belt.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .sorted()
            .forEach { b ->
                if (beltOptions.none { it.equals(b, ignoreCase = true) }) beltOptions.add(b)
            }

        val beltAdapter = binding.spBeltFilter.adapter as? ArrayAdapter<String>
        if (beltAdapter != null) {
            val currentBelt = selectedBelt
            beltAdapter.clear()
            beltAdapter.addAll(beltOptions)
            beltAdapter.notifyDataSetChanged()
            val idx = beltOptions.indexOfFirst { it.equals(currentBelt, ignoreCase = true) }
            selectedBelt = if (idx >= 0) {
                binding.spBeltFilter.setSelection(idx, false)
                beltOptions[idx]
            } else {
                binding.spBeltFilter.setSelection(0, false)
                "All"
            }
        }

        val styleOptions = baseStyles.toMutableList()
        allStudents.map { it.style.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .forEach { st ->
                if (styleOptions.none { it.equals(st, ignoreCase = true) }) styleOptions.add(st)
            }

        val styleAdapter = binding.spStyleFilter.adapter as? ArrayAdapter<String>
        if (styleAdapter != null) {
            val currentStyle = selectedStyle
            styleAdapter.clear()
            styleAdapter.addAll(styleOptions)
            styleAdapter.notifyDataSetChanged()
            val idx = styleOptions.indexOfFirst { it.equals(currentStyle, ignoreCase = true) }
            selectedStyle = if (idx >= 0) {
                binding.spStyleFilter.setSelection(idx, false)
                styleOptions[idx]
            } else {
                binding.spStyleFilter.setSelection(0, false)
                "All Styles"
            }
        }
    }

    private fun setupRecyclerView() {
        adapter = StudentDirectoryAdapter(
            items = filteredStudents,
            onCardClick = { student ->
                val formattedFee = formatPkrFee(student.feeAmount, student.currencyCode)
                val guardianText = if (student.guardian.isNotEmpty()) "\nGuardian: ${student.guardian}" else ""
                Toast.makeText(
                    this,
                    "${student.name} (${student.studentCode})\n${student.style} • ${student.belt} • $formattedFee$guardianText",
                    Toast.LENGTH_SHORT
                ).show()
            },
            onEditClick = { student -> openAddOrEditStudent(student.id) },
            onDeleteClick = { student -> confirmDeleteStudent(student) }
        )
        binding.rvStudents.layoutManager = LinearLayoutManager(this)
        binding.rvStudents.adapter = adapter
    }

    private fun loadStudents() {
        if (academyId.isEmpty()) {
            Toast.makeText(this, "Academy session not found", Toast.LENGTH_SHORT).show()
            return
        }

        val defaultCurrency = "PKR"

        firestore.collection("academies")
            .document(academyId)
            .collection("students")
            .get()
            .addOnSuccessListener { snap ->
                if (isFinishing || isDestroyed) return@addOnSuccessListener
                allStudents.clear()
                for (doc in snap.documents) {
                    val name = doc.getString("name")
                        ?: doc.getString("fullName")
                        ?: doc.getString("studentName")
                        ?: "Warrior"
                    val code = doc.getString("studentCode")
                        ?: doc.getString("rollNumber")
                        ?: doc.getString("id")
                        ?: doc.id.take(12).uppercase(Locale.US)
                    val belt = doc.getString("belt")
                        ?: doc.getString("rank")
                        ?: "Level 1"
                    val style = doc.getString("style")
                        ?: doc.getString("martialArtStyle")
                        ?: "Shaolin Kung Fu"
                    val status = doc.getString("status") ?: "Active"
                    val phone = doc.getString("phone")
                        ?: doc.getString("contactNumber")
                        ?: ""
                    val guardian = doc.getString("guardianName")
                        ?: doc.getString("parentName")
                        ?: ""
                    val fee = doc.getDouble("monthlyFeePkr")
                        ?: doc.getDouble("feeAmount")
                        ?: doc.getDouble("fee")
                        ?: doc.getLong("monthlyFeePkr")?.toDouble()
                        ?: doc.getLong("feeAmount")?.toDouble()
                        ?: doc.getLong("fee")?.toDouble()
                        ?: 0.0
                    val currency = doc.getString("currencyCode")
                        ?: doc.getString("currency")
                        ?: defaultCurrency

                    allStudents.add(
                        StudentDirectoryItem(
                            id = doc.id,
                            name = name.trim(),
                            studentCode = code.trim(),
                            belt = belt.trim(),
                            style = style.trim(),
                            status = status.trim(),
                            phone = phone.trim(),
                            guardian = guardian.trim(),
                            feeAmount = fee,
                            currencyCode = currency.trim().ifEmpty { defaultCurrency }
                        )
                    )
                }
                refreshDynamicFilters()
                applyFilters()
            }
            .addOnFailureListener { e ->
                if (isFinishing || isDestroyed) return@addOnFailureListener
                Toast.makeText(this, "Failed to load students: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun applyFilters() {
        val q = searchQuery.lowercase(Locale.US)
        filteredStudents.clear()

        for (s in allStudents) {
            val matchesStatus = selectedStatus.equals("All", ignoreCase = true) ||
                s.status.equals(selectedStatus, ignoreCase = true)
            val matchesBelt = selectedBelt.equals("All", ignoreCase = true) ||
                s.belt.equals(selectedBelt, ignoreCase = true)
            val matchesStyle = selectedStyle.equals("All Styles", ignoreCase = true) ||
                s.style.equals(selectedStyle, ignoreCase = true)
            val matchesQuery = q.isEmpty() ||
                s.name.lowercase(Locale.US).contains(q) ||
                s.studentCode.lowercase(Locale.US).contains(q) ||
                s.phone.lowercase(Locale.US).contains(q) ||
                s.guardian.lowercase(Locale.US).contains(q) ||
                s.style.lowercase(Locale.US).contains(q)

            if (matchesStatus && matchesBelt && matchesStyle && matchesQuery) {
                filteredStudents.add(s)
            }
        }

        binding.tvDirectoryCount.text = "Showing ${filteredStudents.size} of ${allStudents.size} Warriors"
        binding.tvEmptyDirectory.visibility = if (filteredStudents.isEmpty()) View.VISIBLE else View.GONE
        binding.rvStudents.visibility = if (filteredStudents.isEmpty()) View.GONE else View.VISIBLE
        adapter.notifyDataSetChanged()
    }

    private fun confirmDeleteStudent(student: StudentDirectoryItem) {
        if (academyId.isEmpty()) return
        AlertDialog.Builder(this)
            .setTitle("Remove Student")
            .setMessage("Delete ${student.name} (${student.studentCode}) from directory?")
            .setPositiveButton("Delete") { _, _ ->
                firestore.collection("academies")
                    .document(academyId)
                    .collection("students")
                    .document(student.id)
                    .delete()
                    .addOnSuccessListener {
                        if (isFinishing || isDestroyed) return@addOnSuccessListener
                        Toast.makeText(this, "${student.name} removed", Toast.LENGTH_SHORT).show()
                        loadStudents()
                    }
                    .addOnFailureListener { e ->
                        if (isFinishing || isDestroyed) return@addOnFailureListener
                        Toast.makeText(this, "Delete failed: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private class StudentDirectoryAdapter(
        private val items: List<StudentDirectoryItem>,
        private val onCardClick: (StudentDirectoryItem) -> Unit,
        private val onEditClick: (StudentDirectoryItem) -> Unit,
        private val onDeleteClick: (StudentDirectoryItem) -> Unit
    ) : RecyclerView.Adapter<StudentDirectoryAdapter.ViewHolder>() {

        class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            private fun findId(name: String): Int =
                itemView.resources.getIdentifier(name, "id", itemView.context.packageName)

            val tvStudentName: TextView? = itemView.findViewById(findId("tvStudentName"))
            val tvStudentStatus: TextView? = itemView.findViewById(findId("tvStudentStatus"))
            val tvStudentMeta: TextView? = itemView.findViewById(findId("tvStudentMeta"))
            val tvStudentContactFee: TextView? = itemView.findViewById(findId("tvStudentContactFee"))
            val btnEditStudent: View? = itemView.findViewById(findId("btnEditStudent"))
            val btnDeleteStudent: View? = itemView.findViewById(findId("btnDeleteStudent"))
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val inflater = LayoutInflater.from(parent.context)
            val layoutId = parent.resources.getIdentifier(
                "item_student_directory",
                "layout",
                parent.context.packageName
            )
            val view = if (layoutId != 0) {
                inflater.inflate(layoutId, parent, false)
            } else {
                inflater.inflate(android.R.layout.simple_list_item_2, parent, false)
            }
            return ViewHolder(view)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val item = items[position]

            holder.tvStudentName?.text = item.name
            holder.tvStudentStatus?.text = item.status

            val isActive = item.status.equals("Active", ignoreCase = true)
            holder.tvStudentStatus?.setBackgroundColor(
                if (isActive) Color.parseColor("#183822") else Color.parseColor("#38181C")
            )
            holder.tvStudentStatus?.setTextColor(
                if (isActive) Color.parseColor("#4ADE80") else Color.parseColor("#F87171")
            )

            holder.tvStudentMeta?.text = "ID: ${item.studentCode} | Belt: ${item.belt}"

            val formattedFee = formatPkrFee(item.feeAmount, item.currencyCode)
            val phoneText = if (item.phone.isNotEmpty()) item.phone else "N/A"
            holder.tvStudentContactFee?.text = "Phone: $phoneText | Fee: $formattedFee"

            holder.itemView.setOnClickListener { onCardClick(item) }
            holder.btnEditStudent?.setOnClickListener { onEditClick(item) }
            holder.btnDeleteStudent?.setOnClickListener { onDeleteClick(item) }
        }

        override fun getItemCount(): Int = items.size
    }
}
