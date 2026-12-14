package com.nska.app

import android.app.AlertDialog
import android.app.DatePickerDialog
import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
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
import com.google.firebase.firestore.Query
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class AcademyEvent(
    val id: String = "",
    val eventType: String = "CAMP",
    val title: String = "",
    val venue: String = "",
    val eventDate: String = "",
    val feePkr: Double = 0.0,
    val description: String = "",
    val updatedAt: Long = 0L
)

class TournamentCampActivity : AppCompatActivity() {

    companion object {
        private val EVENT_TYPES = listOf("TOURNAMENT", "CAMP")
    }

    private val auth by lazy { FirebaseAuth.getInstance() }
    private val firestore by lazy { FirebaseFirestore.getInstance() }

    private var academyId: String = ""
    private val eventsList = mutableListOf<AcademyEvent>()
    private lateinit var adapter: EventAdapter
    private val dateFormatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    private fun academyDocRef() = firestore.collection("academies")
        .document(academyId.ifEmpty { "default_academy" })

    private fun findViewByName(idName: String): View? {
        val id = resources.getIdentifier(idName, "id", packageName)
        return if (id != 0) findViewById(id) else null
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = getSharedPreferences("academy_prefs", Context.MODE_PRIVATE)
        academyId = intent.getStringExtra("EXTRA_USER_UID")
            ?.trim()
            .orEmpty()
            .ifEmpty { intent.getStringExtra("academy_id")?.trim().orEmpty() }
            .ifEmpty { prefs.getString("academy_id", "").orEmpty().trim() }
            .ifEmpty { auth.currentUser?.uid.orEmpty() }

        val layoutId = resources.getIdentifier("activity_tournament_camp", "layout", packageName)
        if (layoutId != 0) {
            setContentView(layoutId)
        }

        findViewByName("btnBack")?.setOnClickListener { finish() }

        adapter = EventAdapter(
            items = eventsList,
            onEdit = { item -> showEventDialog(item) },
            onDelete = { item -> deleteEvent(item) }
        )

        val rv = findViewByName("rvEvents") as? RecyclerView
        rv?.layoutManager = LinearLayoutManager(this)
        rv?.adapter = adapter

        findViewByName("fabAddEvent")?.setOnClickListener {
            showEventDialog(existing = null)
        }

        loadEvents()
    }

    private fun updateEmptyState() {
        val emptyView = (findViewByName("tvEmptyEvents") ?: findViewByName("tvNoEvents")) as? TextView
        emptyView?.visibility = if (eventsList.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun loadEvents() {
        if (academyId.isEmpty()) {
            Toast.makeText(this, "Academy session not found", Toast.LENGTH_SHORT).show()
            updateEmptyState()
            return
        }

        academyDocRef().collection("events")
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snap, err ->
                if (err != null || snap == null || isFinishing || isDestroyed) return@addSnapshotListener
                eventsList.clear()
                for (doc in snap.documents) {
                    val item = doc.toObject(AcademyEvent::class.java)?.copy(id = doc.id)
                    if (item != null) {
                        eventsList.add(item)
                    }
                }
                adapter.notifyDataSetChanged()
                updateEmptyState()
            }
    }

    private fun showEventDialog(existing: AcademyEvent?) {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 24, 48, 8)
        }

        val spType = Spinner(this).apply {
            adapter = ArrayAdapter(
                this@TournamentCampActivity,
                android.R.layout.simple_spinner_dropdown_item,
                EVENT_TYPES
            )
            val initialIdx = EVENT_TYPES.indexOfFirst {
                it.equals(existing?.eventType ?: "CAMP", ignoreCase = true)
            }.coerceAtLeast(0)
            setSelection(initialIdx)
        }

        val etTitle = EditText(this).apply {
            hint = "Event Title"
            setText(existing?.title.orEmpty())
        }
        val etVenue = EditText(this).apply {
            hint = "Venue / Location"
            setText(existing?.venue.orEmpty())
        }
        val etDate = EditText(this).apply {
            hint = "Date (YYYY-MM-DD)"
            setText(existing?.eventDate.orEmpty())
            isFocusable = false
            isClickable = true
            setOnClickListener {
                val cal = Calendar.getInstance()
                val currentText = text.toString().trim()
                runCatching {
                    val parsed = dateFormatter.parse(currentText)
                    if (parsed != null) cal.time = parsed
                }
                DatePickerDialog(
                    this@TournamentCampActivity,
                    { _, year, month, day ->
                        val chosen = Calendar.getInstance().apply {
                            set(Calendar.YEAR, year)
                            set(Calendar.MONTH, month)
                            set(Calendar.DAY_OF_MONTH, day)
                        }
                        setText(dateFormatter.format(chosen.time))
                    },
                    cal.get(Calendar.YEAR),
                    cal.get(Calendar.MONTH),
                    cal.get(Calendar.DAY_OF_MONTH)
                ).show()
            }
        }
        val etFee = EditText(this).apply {
            hint = "Registration Fee (PKR)"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or
                android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
            setText(if ((existing?.feePkr ?: 0.0) > 0.0) existing?.feePkr?.toLong().toString() else "")
        }

        listOf(spType, etTitle, etVenue, etDate, etFee).forEach { container.addView(it) }

        AlertDialog.Builder(this)
            .setTitle(if (existing == null) "Add Event" else "Edit Event")
            .setView(container)
            .setPositiveButton("Save") { _, _ ->
                val title = etTitle.text.toString().trim()
                if (title.isEmpty()) {
                    Toast.makeText(this, "Event title required", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                if (academyId.isEmpty()) {
                    Toast.makeText(this, "Academy ID missing", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                val docRef = if (existing != null && existing.id.isNotEmpty()) {
                    academyDocRef().collection("events").document(existing.id)
                } else {
                    academyDocRef().collection("events").document()
                }

                val selectedType = EVENT_TYPES.getOrElse(spType.selectedItemPosition) { "CAMP" }
                val feeVal = etFee.text.toString().trim().toDoubleOrNull() ?: 0.0
                val model = (existing ?: AcademyEvent()).copy(
                    id = docRef.id,
                    eventType = selectedType,
                    title = title,
                    venue = etVenue.text.toString().trim(),
                    eventDate = etDate.text.toString().trim(),
                    feePkr = feeVal,
                    updatedAt = System.currentTimeMillis()
                )

                docRef.set(model)
                    .addOnSuccessListener {
                        if (!isFinishing && !isDestroyed) {
                            Toast.makeText(this, "Event saved", Toast.LENGTH_SHORT).show()
                        }
                    }
                    .addOnFailureListener { e ->
                        if (!isFinishing && !isDestroyed) {
                            Toast.makeText(this, "Save failed: ${e.message}", Toast.LENGTH_SHORT).show()
                        }
                    }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun deleteEvent(item: AcademyEvent) {
        if (item.id.isEmpty() || academyId.isEmpty()) return
        AlertDialog.Builder(this)
            .setTitle("Delete Event")
            .setMessage("Remove \"${item.title}\"?")
            .setPositiveButton("Delete") { _, _ ->
                academyDocRef().collection("events").document(item.id).delete()
                    .addOnFailureListener { e ->
                        if (!isFinishing && !isDestroyed) {
                            Toast.makeText(this, "Delete failed: ${e.message}", Toast.LENGTH_SHORT).show()
                        }
                    }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun formatPkr(amount: Double): String {
        val formatted = NumberFormat.getNumberInstance(Locale.US).format(amount.toLong())
        return "PKR $formatted"
    }

    private inner class EventAdapter(
        private val items: List<AcademyEvent>,
        private val onEdit: (AcademyEvent) -> Unit,
        private val onDelete: (AcademyEvent) -> Unit
    ) : RecyclerView.Adapter<EventAdapter.VH>() {

        inner class VH(val root: View) : RecyclerView.ViewHolder(root)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val ctx = parent.context
            val layoutId = ctx.resources.getIdentifier("item_event_card", "layout", ctx.packageName)
            val view = if (layoutId != 0) {
                LayoutInflater.from(ctx).inflate(layoutId, parent, false)
            } else {
                View(ctx)
            }
            return VH(view)
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            val item = items[position]
            val root = holder.root
            val ctx = root.context

            fun byId(name: String): View? {
                val resId = ctx.resources.getIdentifier(name, "id", ctx.packageName)
                return if (resId != 0) root.findViewById(resId) else null
            }

            (byId("tvEventTypeBadge") as? TextView)?.text = item.eventType
            (byId("tvEventFeePkr") as? TextView)?.text = formatPkr(item.feePkr)
            (byId("tvEventTitle") as? TextView)?.text = item.title
            val venueAndDate = listOf(item.venue, item.eventDate)
                .filter { it.isNotBlank() }
                .joinToString(" • ")
            (byId("tvEventVenueAndDate") as? TextView)?.text = venueAndDate
            byId("btnEditEvent")?.setOnClickListener { onEdit(item) }
            byId("btnDeleteEvent")?.setOnClickListener { onDelete(item) }
        }

        override fun getItemCount(): Int = items.size
    }
}
