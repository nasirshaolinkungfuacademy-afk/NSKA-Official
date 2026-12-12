package com.nska.app

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query

class UpdatesActivity : AppCompatActivity() {

    private lateinit var spCategory: Spinner
    private lateinit var spFilterCategory: Spinner
    private lateinit var etTitle: EditText
    private lateinit var etTargetGroup: EditText
    private lateinit var etEffectiveDate: EditText
    private lateinit var etMessage: EditText
    private lateinit var btnPublish: Button
    private lateinit var rvUpdates: RecyclerView
    private lateinit var tvEmpty: TextView

    private val updatesList = mutableListOf<AcademyAnnouncement>()
    private lateinit var adapter: UpdatesAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_updates)

        spCategory = findViewById(R.id.spCategory)
        spFilterCategory = findViewById(R.id.spFilterCategory)
        etTitle = findViewById(R.id.etTitle)
        etTargetGroup = findViewById(R.id.etTargetGroup)
        etEffectiveDate = findViewById(R.id.etEffectiveDate)
        etMessage = findViewById(R.id.etMessage)
        btnPublish = findViewById(R.id.btnPublish)
        rvUpdates = findViewById(R.id.rvUpdates)
        tvEmpty = findViewById(R.id.tvEmpty)

        setupSpinners()
        setupRecyclerView()
        btnPublish.setOnClickListener { publishUpdate() }
        loadUpdates()
    }

    private fun setupSpinners() {
        val categories = AnnouncementCategory.values()
        val categoryLabels = categories.map { categoryToLabel(it.name) }
        spCategory.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            categoryLabels
        )

        val filterLabels = listOf("All Updates") + categoryLabels
        spFilterCategory.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            filterLabels
        )

        spFilterCategory.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(
                parent: AdapterView<*>?,
                view: View?,
                position: Int,
                id: Long
            ) {
                loadUpdates()
            }

            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
        }
    }

    private fun setupRecyclerView() {
        adapter = UpdatesAdapter(updatesList) { item ->
            if (item.id.isBlank()) {
                Toast.makeText(this, "Cannot delete update without ID.", Toast.LENGTH_SHORT).show()
                return@UpdatesAdapter
            }
            AnnouncementsRepository.deleteAnnouncement(
                announcementId = item.id,
                onSuccess = {
                    Toast.makeText(this, "Announcement removed.", Toast.LENGTH_SHORT).show()
                    loadUpdates()
                },
                onError = { err ->
                    Toast.makeText(this, err, Toast.LENGTH_SHORT).show()
                }
            )
        }
        rvUpdates.layoutManager = LinearLayoutManager(this)
        rvUpdates.adapter = adapter
    }

    private fun publishUpdate() {
        val categories = AnnouncementCategory.values()
        if (categories.isEmpty()) {
            Toast.makeText(this, "No categories available.", Toast.LENGTH_SHORT).show()
            return
        }

        val pos = spCategory.selectedItemPosition.coerceIn(0, categories.lastIndex)
        val selectedCategory = categories[pos]
        val title = etTitle.text.toString().trim()
        val message = etMessage.text.toString().trim()
        val targetGroup = etTargetGroup.text.toString().trim().ifBlank { "ALL" }
        val effectiveDate = etEffectiveDate.text.toString().trim()

        if (title.isBlank() || message.isBlank()) {
            Toast.makeText(this, "Title and message are required.", Toast.LENGTH_SHORT).show()
            return
        }

        btnPublish.isEnabled = false
        AnnouncementsRepository.postAnnouncement(
            title = title,
            category = selectedCategory,
            message = message,
            targetGroup = targetGroup,
            effectiveDate = effectiveDate,
            onSuccess = {
                btnPublish.isEnabled = true
                etTitle.setText("")
                etMessage.setText("")
                etEffectiveDate.setText("")
                Toast.makeText(this, "Announcement published.", Toast.LENGTH_SHORT).show()
                loadUpdates()
            },
            onError = { err ->
                btnPublish.isEnabled = true
                Toast.makeText(this, err, Toast.LENGTH_SHORT).show()
            }
        )
    }

    private fun loadUpdates() {
        val uid = FirebaseAuth.getInstance().currentUser?.uid
        if (uid.isNullOrBlank()) {
            Toast.makeText(this, "Please sign in to view updates.", Toast.LENGTH_SHORT).show()
            return
        }

        val filterPos = if (::spFilterCategory.isInitialized) {
            spFilterCategory.selectedItemPosition
        } else {
            0
        }

        FirebaseFirestore.getInstance()
            .collection("academies")
            .document(uid)
            .collection("announcements")
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .get()
            .addOnSuccessListener { snap ->
                updatesList.clear()
                val allCategories = AnnouncementCategory.values()
                val wantedCategory: AnnouncementCategory? =
                    if (filterPos > 0 && filterPos - 1 < allCategories.size) {
                        allCategories[filterPos - 1]
                    } else {
                        null
                    }

                for (doc in snap.documents) {
                    val rawCategory = doc.get("category")
                    val resolvedEnum = resolveCategory(rawCategory, allCategories) ?: continue

                    if (wantedCategory != null && resolvedEnum != wantedCategory) {
                        continue
                    }

                    val categoryString = when (rawCategory) {
                        is String -> rawCategory.trim().ifBlank { resolvedEnum.name }
                        is AnnouncementCategory -> rawCategory.name
                        else -> resolvedEnum.name
                    }

                    updatesList.add(
                        AcademyAnnouncement(
                            id = doc.id,
                            title = doc.getString("title") ?: "",
                            category = categoryString,
                            message = doc.getString("message") ?: "",
                            targetGroup = doc.getString("targetGroup") ?: "ALL",
                            effectiveDate = doc.getString("effectiveDate") ?: ""
                        )
                    )
                }
                adapter.notifyDataSetChanged()
                tvEmpty.visibility = if (updatesList.isEmpty()) View.VISIBLE else View.GONE
            }
            .addOnFailureListener { err ->
                Toast.makeText(this, err.message ?: "Failed to load updates.", Toast.LENGTH_SHORT).show()
            }
    }

    private fun resolveCategory(
        rawValue: Any?,
        allCategories: Array<AnnouncementCategory>
    ): AnnouncementCategory? {
        if (rawValue is AnnouncementCategory) return rawValue
        val text = rawValue?.toString()?.trim().orEmpty()
        if (text.isNotEmpty()) {
            allCategories.firstOrNull {
                it.name.equals(text, ignoreCase = true) ||
                    categoryToLabel(it.name).equals(text, ignoreCase = true)
            }?.let { return it }
        }
        return allCategories.firstOrNull()
    }
}

internal fun categoryToLabel(category: String): String {
    return category.trim()
        .replace('_', ' ')
        .lowercase()
        .replaceFirstChar { it.uppercase() }
}

class UpdatesAdapter(
    private val items: List<AcademyAnnouncement>,
    private val onDelete: (AcademyAnnouncement) -> Unit
) : RecyclerView.Adapter<UpdatesAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvTitle: TextView = view.findViewById(R.id.tvUpdateTitle)
        val tvMessage: TextView = view.findViewById(R.id.tvUpdateMessage)
        val tvCategory: TextView = view.findViewById(R.id.tvUpdateCategory)
        val btnDelete: Button = view.findViewById(R.id.btnDeleteUpdate)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_update, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        holder.tvTitle.text = item.title
        holder.tvMessage.text = item.message
        holder.tvCategory.text = categoryToLabel(item.category)
        holder.btnDelete.setOnClickListener { onDelete(item) }
    }

    override fun getItemCount(): Int = items.size
}
