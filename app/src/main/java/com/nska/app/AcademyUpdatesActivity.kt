package com.nska.app

import android.content.Context
import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AcademyUpdatesActivity : AppCompatActivity() {

    private data class AcademyUpdateItem(
        val id: String,
        val category: String,
        val title: String,
        val message: String,
        val dateStr: String
    )

    private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }
    private val db: FirebaseFirestore by lazy { FirebaseFirestore.getInstance() }

    private lateinit var tvUpdatesAcademySub: TextView
    private lateinit var spinnerUpdateFilter: Spinner
    private lateinit var etUpdateTitle: TextInputEditText
    private lateinit var etUpdateMessage: TextInputEditText
    private lateinit var btnPublishUpdate: Button
    private lateinit var tvFilteredFeedHeader: TextView
    private lateinit var tvUpdatesList: TextView

    private val filterOptions = listOf(
        "All Updates",
        "Class Schedule",
        "Fee & Billing",
        "Belt & Grading",
        "General Notice"
    )

    private val allUpdates = mutableListOf<AcademyUpdateItem>()
    private var activeUid: String = ""
    private var activeAcademyName: String = "Nasir Shaolin Kung Fu Academy"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layoutResId = resolveUpdatesLayoutResId()
        if (layoutResId == 0) {
            Toast.makeText(this, "Updates layout not found.", Toast.LENGTH_LONG).show()
            finish()
            return
        }
        setContentView(layoutResId)

        val uid = auth.currentUser?.uid
        if (uid == null) {
            Toast.makeText(this, "Session expired. Please sign in again.", Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        activeUid = uid

        val prefs = getSharedPreferences("academy_prefs", Context.MODE_PRIVATE)
        activeAcademyName = (
            intent.getStringExtra("ACADEMY_NAME")
                ?: prefs.getString("academy_name", "")
                ?: "Nasir Shaolin Kung Fu Academy"
            ).trim().ifEmpty { "Nasir Shaolin Kung Fu Academy" }

        bindViews()
        tvUpdatesAcademySub.text = activeAcademyName
        setupSingleFilter()
        wirePublishAction()
        loadUpdates()
    }

    private fun resolveUpdatesLayoutResId(): Int {
        val candidates = listOf(
            "activity_academy_updates",
            "activity_academy_update",
            "activity_updates"
        )
        for (name in candidates) {
            val id = resources.getIdentifier(name, "layout", packageName)
            if (id != 0) return id
        }
        return 0
    }

    private fun bindViews() {
        tvUpdatesAcademySub = findViewById(R.id.tvUpdatesAcademySub)
        spinnerUpdateFilter = findViewById(R.id.spinnerUpdateFilter)
        etUpdateTitle = findViewById(R.id.etUpdateTitle)
        etUpdateMessage = findViewById(R.id.etUpdateMessage)
        btnPublishUpdate = findViewById(R.id.btnPublishUpdate)
        tvFilteredFeedHeader = findViewById(R.id.tvFilteredFeedHeader)
        tvUpdatesList = findViewById(R.id.tvUpdatesList)
    }

    private fun setupSingleFilter() {
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, filterOptions).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
        spinnerUpdateFilter.adapter = adapter

        spinnerUpdateFilter.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(
                parent: AdapterView<*>?,
                view: View?,
                position: Int,
                id: Long
            ) {
                renderFilteredUpdates()
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {
                renderFilteredUpdates()
            }
        }
    }

    private fun wirePublishAction() {
        btnPublishUpdate.setOnClickListener {
            val title = etUpdateTitle.text?.toString()?.trim().orEmpty()
            val message = etUpdateMessage.text?.toString()?.trim().orEmpty()
            val selectedFilter = spinnerUpdateFilter.selectedItem?.toString().orEmpty()
            val category = if (selectedFilter.isBlank() || selectedFilter == "All Updates") {
                "General Notice"
            } else {
                selectedFilter
            }

            etUpdateTitle.error = null
            etUpdateMessage.error = null

            if (title.isEmpty()) {
                etUpdateTitle.error = "Please enter an update title"
                etUpdateTitle.requestFocus()
                return@setOnClickListener
            }

            if (message.isEmpty()) {
                etUpdateMessage.error = "Please enter update details"
                etUpdateMessage.requestFocus()
                return@setOnClickListener
            }

            val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            val payload = hashMapOf<String, Any>(
                "ownerUid" to activeUid,
                "academyId" to activeUid,
                "academyName" to activeAcademyName,
                "category" to category,
                "title" to title,
                "message" to message,
                "date" to dateStr,
                "createdAt" to FieldValue.serverTimestamp()
            )

            btnPublishUpdate.isEnabled = false
            btnPublishUpdate.text = "POSTING..."

            db.collection("academies")
                .document(activeUid)
                .collection("updates")
                .add(payload)
                .addOnSuccessListener { docRef ->
                    if (isFinishing || isDestroyed) return@addOnSuccessListener
                    btnPublishUpdate.isEnabled = true
                    btnPublishUpdate.text = "POST UPDATE"
                    etUpdateTitle.text?.clear()
                    etUpdateMessage.text?.clear()
                    allUpdates.add(
                        0,
                        AcademyUpdateItem(
                            id = docRef.id,
                            category = category,
                            title = title,
                            message = message,
                            dateStr = dateStr
                        )
                    )
                    renderFilteredUpdates()
                    Toast.makeText(this, "Academy update published.", Toast.LENGTH_SHORT).show()
                }
                .addOnFailureListener { e ->
                    if (isFinishing || isDestroyed) return@addOnFailureListener
                    btnPublishUpdate.isEnabled = true
                    btnPublishUpdate.text = "POST UPDATE"
                    Toast.makeText(
                        this,
                        e.localizedMessage ?: "Failed to publish update.",
                        Toast.LENGTH_LONG
                    ).show()
                }
        }
    }

    private fun loadUpdates() {
        tvUpdatesList.text = "Loading updates..."
        db.collection("academies")
            .document(activeUid)
            .collection("updates")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .get()
            .addOnSuccessListener { snapshot ->
                if (isFinishing || isDestroyed) return@addOnSuccessListener
                allUpdates.clear()
                for (doc in snapshot.documents) {
                    val data = doc.data ?: continue
                    val category = (data["category"] as? String).orEmpty().ifBlank { "General Notice" }
                    val title = (data["title"] as? String).orEmpty().ifBlank { "Untitled Update" }
                    val message = (data["message"] as? String).orEmpty()
                    val dateStr = (data["date"] as? String).orEmpty().ifBlank { "Recent" }
                    allUpdates.add(
                        AcademyUpdateItem(
                            id = doc.id,
                            category = category,
                            title = title,
                            message = message,
                            dateStr = dateStr
                        )
                    )
                }
                renderFilteredUpdates()
            }
            .addOnFailureListener { e ->
                if (isFinishing || isDestroyed) return@addOnFailureListener
                tvUpdatesList.text = e.localizedMessage ?: "Unable to load academy updates."
            }
    }

    private fun renderFilteredUpdates() {
        val selectedFilter = spinnerUpdateFilter.selectedItem?.toString().orEmpty().ifBlank { "All Updates" }
        tvFilteredFeedHeader.text = selectedFilter.uppercase(Locale.US)

        val filtered = if (selectedFilter == "All Updates") {
            allUpdates
        } else {
            allUpdates.filter { it.category.equals(selectedFilter, ignoreCase = true) }
        }

        if (filtered.isEmpty()) {
            tvUpdatesList.text = "No updates found for $selectedFilter."
            return
        }

        val formatted = filtered.joinToString("\n\n") { item ->
            "[${item.category}] ${item.title} (${item.dateStr})\n${item.message}"
        }
        tvUpdatesList.text = formatted
    }
}
