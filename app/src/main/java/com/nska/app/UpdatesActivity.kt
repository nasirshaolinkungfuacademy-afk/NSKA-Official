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
        val categoryLabels = AnnouncementCategory.entries.map { it.label }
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

        spFilterCategory.setOnItemSelectedListener(object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onItemSelected(
                parent: android.widget.AdapterView<*>?,
                view: View?,
                position: Int,
                id: Long
            ) {
                loadUpdates()
            }

            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = Unit
        })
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
        val selectedCategory = AnnouncementCategory.entries[spCategory.selectedItemPosition]
        val title = etTitle.text.toString()
        val message = etMessage.text.toString()
        val targetGroup = etTargetGroup.text.toString().ifBlank { "ALL" }
        val effectiveDate = etEffectiveDate.text.toString()

        btnPublish.isEnabled = false
        AnnouncementsRepository.postAnnouncement(
            title = title,
            category = selectedCategory,
            message = message,
            targetGroup = targetGroup,
            effectiveDate = effectiveDate,
            onSuccess = {
                btnPublish.isEnabled = true
                etTitle.text.clear()
                etEffectiveDate.text.clear()
                etMessage.text.clear()
                Toast.makeText(this, "Academy update posted!", Toast.LENGTH_SHORT).show()
                loadUpdates()
            },
            onError = { err ->
                btnPublish.isEnabled = true
                Toast.makeText(this, err, Toast.LENGTH_SHORT).show()
            }
        )
    }

    private fun loadUpdates() {
        val filterPos = spFilterCategory.selectedItemPosition
        val selectedFilter = if (filterPos <= 0) {
            null
        } else {
            AnnouncementCategory.entries[filterPos - 1]
        }

        AnnouncementsRepository.fetchAnnouncements(
            categoryFilter = null,
            onResult = { items ->
                val filtered = if (selectedFilter == null) {
                    items
                } else {
                    items.filter { it.category == selectedFilter.name }
                }

                updatesList.clear()
                updatesList.addAll(filtered)
                adapter.notifyDataSetChanged()

                tvEmpty.visibility = if (updatesList.isEmpty()) View.VISIBLE else View.GONE
                rvUpdates.visibility = if (updatesList.isEmpty()) View.GONE else View.VISIBLE
            },
            onError = { err ->
                Toast.makeText(this, err, Toast.LENGTH_SHORT).show()
            }
        )
    }

    private class UpdatesAdapter(
        private val items: List<AcademyAnnouncement>,
        private val onDeleteClick: (AcademyAnnouncement) -> Unit
    ) : RecyclerView.Adapter<UpdatesAdapter.UpdateViewHolder>() {

        class UpdateViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val tvBadge: TextView = view.findViewById(R.id.tvBadge)
            val tvUpdateTitle: TextView = view.findViewById(R.id.tvUpdateTitle)
            val tvMeta: TextView = view.findViewById(R.id.tvMeta)
            val tvUpdateMessage: TextView = view.findViewById(R.id.tvUpdateMessage)
            val btnDelete: Button = view.findViewById(R.id.btnDelete)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): UpdateViewHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_academy_update, parent, false)
            return UpdateViewHolder(view)
        }

        override fun onBindViewHolder(holder: UpdateViewHolder, position: Int) {
            val item = items[position]
            val categoryLabel = AnnouncementCategory.entries
                .firstOrNull { it.name == item.category }?.label ?: item.category

            holder.tvBadge.text = categoryLabel.uppercase()
            holder.tvUpdateTitle.text = item.title

            val datePart = if (item.effectiveDate.isNotBlank()) " • Date: ${item.effectiveDate}" else ""
            holder.tvMeta.text = "Group: ${item.targetGroup}$datePart"
            holder.tvUpdateMessage.text = item.message

            holder.btnDelete.setOnClickListener { onDeleteClick(item) }
        }

        override fun getItemCount(): Int = items.size
    }
}
