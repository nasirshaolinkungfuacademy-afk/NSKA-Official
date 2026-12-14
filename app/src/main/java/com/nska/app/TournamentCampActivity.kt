package com.nska.app

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class TournamentCampActivity : AppCompatActivity() {

    private val db = FirebaseFirestore.getInstance()

    private lateinit var etTitle: EditText
    private lateinit var etDate: EditText
    private lateinit var etLocation: EditText
    private lateinit var etNotes: EditText
    private lateinit var tvEventsList: TextView

    private val todayDate: String
        get() = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_tournament_camp)

        etTitle = findViewById(R.id.etEventTitle)
        etDate = findViewById(R.id.etEventDate)
        etLocation = findViewById(R.id.etEventLocation)
        etNotes = findViewById(R.id.etEventNotes)
        tvEventsList = findViewById(R.id.tvUpcomingEventsList)
        val btnSave = findViewById<Button>(R.id.btnSaveEvent)

        etDate.setText(todayDate)

        btnSave.setOnClickListener { saveEvent() }

        listenToEvents()
    }

    private fun saveEvent() {
        val title = etTitle.text.toString().trim()
        val eventDate = etDate.text.toString().trim().ifBlank { todayDate }
        val location = etLocation.text.toString().trim()
        val notes = etNotes.text.toString().trim()

        if (title.isEmpty()) {
            Toast.makeText(this, "Please enter event or camp title", Toast.LENGTH_SHORT).show()
            return
        }

        val eventDoc = db.collection("tournaments_camps").document()
        val eventData = hashMapOf(
            "id" to eventDoc.id,
            "title" to title,
            "eventDate" to eventDate,
            "location" to location,
            "notes" to notes,
            "timestamp" to System.currentTimeMillis()
        )

        eventDoc.set(eventData)
            .addOnSuccessListener {
                etTitle.text.clear()
                etLocation.text.clear()
                etNotes.text.clear()
                Toast.makeText(this, "Event published", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Publish failed: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun listenToEvents() {
        db.collection("tournaments_camps")
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .limit(15)
            .addSnapshotListener { snapshots, error ->
                if (error != null) {
                    tvEventsList.text = "Unable to load events."
                    return@addSnapshotListener
                }

                if (snapshots == null || snapshots.isEmpty) {
                    tvEventsList.text = "No scheduled events yet."
                    return@addSnapshotListener
                }

                val sb = StringBuilder()
                snapshots.forEach { doc ->
                    val title = doc.getString("title") ?: ""
                    val date = doc.getString("eventDate") ?: ""
                    val loc = doc.getString("location") ?: ""
                    val locPart = if (loc.isNotBlank()) " • $loc" else ""
                    if (sb.isNotEmpty()) sb.append("\n\n")
                    sb.append("• $title [$date]$locPart")
                }
                tvEventsList.text = sb.toString()
            }
    }
}
