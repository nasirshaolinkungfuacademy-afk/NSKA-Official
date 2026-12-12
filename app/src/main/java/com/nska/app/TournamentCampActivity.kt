package com.nska.app.ui

import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.nska.app.databinding.ActivityTournamentCampBinding
import com.nska.app.databinding.ItemEventCardBinding
import com.nska.app.model.AcademyEvent
import java.text.NumberFormat
import java.util.Locale

class TournamentCampActivity : AppCompatActivity() {

    private lateinit var binding: ActivityTournamentCampBinding
    private val auth by lazy { FirebaseAuth.getInstance() }
    private val firestore by lazy { FirebaseFirestore.getInstance() }

    private val events = mutableListOf<AcademyEvent>()
    private lateinit var adapter: EventAdapter

    private fun academyDocRef() = firestore.collection("academies")
        .document(auth.currentUser?.uid ?: "default_academy")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityTournamentCampBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }

        adapter = EventAdapter(events)
        binding.rvEvents.layoutManager = LinearLayoutManager(this)
        binding.rvEvents.adapter = adapter

        binding.fabNewEvent.setOnClickListener {
            showNewEventDialog()
        }

        loadEvents()
    }

    private fun loadEvents() {
        academyDocRef().collection("events")
            .addSnapshotListener { snap, err ->
                if (err != null || snap == null) return@addSnapshotListener
                events.clear()
                for (doc in snap.documents) {
                    val ev = doc.toObject(AcademyEvent::class.java)?.copy(id = doc.id)
                    if (ev != null) events.add(ev)
                }
                adapter.notifyDataSetChanged()
            }
    }

    private fun showNewEventDialog() {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 24, 48, 8)
        }
        val etType = EditText(this).apply { hint = "Type (Tournament / Camp / Seminar)" }
        val etName = EditText(this).apply { hint = "Event Name" }
        val etVenue = EditText(this).apply { hint = "Venue / Location" }
        val etDate = EditText(this).apply { hint = "Date (e.g. 2026-12-25)" }
        val etFee = EditText(this).apply {
            hint = "Entry Fee (Rs)"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
        }
        listOf(etType, etName, etVenue, etDate, etFee).forEach { container.addView(it) }

        AlertDialog.Builder(this)
            .setTitle("Create Event")
            .setView(container)
            .setPositiveButton("Create") { _, _ ->
                val name = etName.text.toString().trim()
                if (name.isEmpty()) {
                    Toast.makeText(this, "Event name required", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                val docRef = academyDocRef().collection("events").document()
                val ev = AcademyEvent(
                    id = docRef.id,
                    eventType = etType.text.toString().trim().ifBlank { "Tournament" },
                    eventName = name,
                    venue = etVenue.text.toString().trim(),
                    startDate = etDate.text.toString().trim(),
                    entryFeePkr = etFee.text.toString().trim().toDoubleOrNull() ?: 0.0
                )
                docRef.set(ev)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private class EventAdapter(
        private val items: List<AcademyEvent>
    ) : RecyclerView.Adapter<EventAdapter.VH>() {

        class VH(val binding: ItemEventCardBinding) : RecyclerView.ViewHolder(binding.root)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val b = ItemEventCardBinding.inflate(LayoutInflater.from(parent.context), parent, false)
            return VH(b)
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            val ev = items[position]
            val b = holder.binding
            b.tvEventTypeBadge.text = ev.eventType.uppercase(Locale.getDefault())
            val feeFormatted = NumberFormat.getNumberInstance(Locale.US).format(ev.entryFeePkr.toLong())
            b.tvEventFeePkr.text = "Rs $feeFormatted"
            b.tvEventTitle.text = ev.eventName
            b.tvEventVenueAndDate.text = listOf(ev.venue, ev.startDate)
                .filter { it.isNotBlank() }
                .joinToString(" • ")
        }

        override fun getItemCount(): Int = items.size
    }
}
