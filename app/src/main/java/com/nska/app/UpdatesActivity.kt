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
        val categoryLabels = categories.map { it.label }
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
        val pos = spCategory.selectedItemPosition.coerceIn(0, categories.lastIndex)
        val selectedCategory = categories[pos]
        val title = etTitle.text.toString().trim()
        val message = etMessage.text.toString().trim()
        val targetGroup = etTargetGroup.text.toString().ifBlank { "ALL" }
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
        val filterPos = if (::spFilterCategory.isInitialized) spFilterCategory.selectedItemPosition else 0
        FirebaseFirestore.getInstance().collection("announcements")
            .order
