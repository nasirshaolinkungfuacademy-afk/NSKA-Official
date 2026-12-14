package com.nska.app

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ComplaintTicket(
    val id: String = "",
    val category: String = "",
    val subject: String = "",
    val message: String = "",
    val status: String = "OPEN",
    val role: String = "",
    val studentId: String = "",
    val uid: String = "",
    val createdAt: Date? = null
)

class CoachComplaintsActivity : AppCompatActivity() {

    private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }
    private val db: FirebaseFirestore by lazy { FirebaseFirestore.getInstance() }

    private var tvComplaintsHeader: TextView? = null
    private var tvEmptyState: TextView? = null
    private var btnFilterAll: Button? = null
    private var btnFilterOpen: Button? = null
    private var btnFilterResolved: Button? = null
    private var rvComplaints: RecyclerView? = null

    private val allTickets = mutableListOf<ComplaintTicket>()
    private val resolvingIds = mutableSetOf<String>()
    private var activeFilter: String = "ALL"
    private lateinit var adapter: ComplaintTicketAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layoutId = resources.getIdentifier("activity_coach_complaints", "layout", packageName)
        if (layoutId == 0) {
            Toast.makeText(this, "Coach complaints layout not found.", Toast.LENGTH_LONG).show()
            finish()
            return
        }
        setContentView(layoutId)

        bindViews()
        setupRecyclerView()
        setupFilterButtons()
        loadComplaints()
    }

    private fun bindViews() {
        tvComplaintsHeader = findViewById(resources.getIdentifier("tvComplaintsHeader", "id", packageName))
        tvEmptyState = findViewById(resources.getIdentifier("tvComplaintsEmpty", "id", packageName))
        btnFilterAll = findViewById(resources.getIdentifier("btnFilterAll", "id", packageName))
        btnFilterOpen = findViewById(resources.getIdentifier("btnFilterOpen", "id", packageName))
        btnFilterResolved = findViewById(resources.getIdentifier("btnFilterResolved", "id", packageName))
        rvComplaints = findViewById(resources.getIdentifier("rvComplaints", "id", packageName))
    }

    private fun setupRecyclerView() {
        adapter = ComplaintTicketAdapter(
            onResolveClick = { ticket -> resolveTicket(ticket) }
        )
        rvComplaints?.layoutManager = LinearLayoutManager(this)
        rvComplaints?.adapter = adapter
    }

    private fun setupFilterButtons() {
        btnFilterAll?.setOnClickListener {
            activeFilter = "ALL"
            applyFilter()
        }
        btnFilterOpen?.setOnClickListener {
            activeFilter = "OPEN"
            applyFilter()
        }
        btnFilterResolved?.setOnClickListener {
            activeFilter = "RESOLVED"
            applyFilter()
        }
    }

    private fun resolveAcademyId(): String {
        val fromIntent = intent.getStringExtra("EXTRA_USER_UID")?.trim().orEmpty()
            .ifEmpty { intent.getStringExtra("academy_id")?.trim().orEmpty() }
        if (fromIntent.isNotEmpty()) return fromIntent

        val prefs = getSharedPreferences("academy_prefs", Context.MODE_PRIVATE)
        val cachedId = prefs.getString("academy_id", "").orEmpty().trim()
        if (cachedId.isNotEmpty()) return cachedId
        return auth.currentUser?.uid.orEmpty().trim()
    }

    private fun normalizeStatus(raw: String?): String {
        return when (raw?.trim()?.uppercase(Locale.US)) {
            "RESOLVED" -> "RESOLVED"
            else -> "OPEN"
        }
    }

    private fun loadComplaints() {
        val academyId = resolveAcademyId()
        if (academyId.isEmpty()) {
            Toast.makeText(this, "Academy session not found.", Toast.LENGTH_LONG).show()
            tvEmptyState?.visibility = View.VISIBLE
            tvEmptyState?.text = "Unable to load complaints: academy ID missing."
            return
        }

        tvComplaintsHeader?.text = "COMPLAINTS INBOX ($academyId)"

        db.collection("academies")
            .document(academyId)
            .collection("complaints")
            .get()
            .addOnSuccessListener { snapshot ->
                if (isFinishing || isDestroyed) return@addOnSuccessListener
                allTickets.clear()

                val parsed = snapshot.documents.map { doc ->
                    ComplaintTicket(
                        id = doc.id,
                        category = doc.getString("category").orEmpty().ifBlank { "General" },
                        subject = doc.getString("subject").orEmpty().ifBlank { "No Subject" },
                        message = doc.getString("message").orEmpty(),
                        status = normalizeStatus(doc.getString("status")),
                        role = doc.getString("role").orEmpty(),
                        studentId = doc.getString("studentId").orEmpty(),
                        uid = doc.getString("uid").orEmpty(),
                        createdAt = doc.getDate("createdAt")
                    )
                }.sortedByDescending { it.createdAt?.time ?: Long.MAX_VALUE }

                allTickets.addAll(parsed)
                applyFilter()
            }
            .addOnFailureListener { e ->
                if (isFinishing || isDestroyed) return@addOnFailureListener
                tvEmptyState?.visibility = View.VISIBLE
                tvEmptyState?.text = e.localizedMessage ?: "Failed to load complaints."
                Toast.makeText(
                    this,
                    e.localizedMessage ?: "Failed to load complaints.",
                    Toast.LENGTH_LONG
                ).show()
            }
    }

    private fun applyFilter() {
        val filtered = when (activeFilter) {
            "OPEN" -> allTickets.filter { it.status == "OPEN" }
            "RESOLVED" -> allTickets.filter { it.status == "RESOLVED" }
            else -> allTickets.toList()
        }

        adapter.submitList(filtered)
        tvEmptyState?.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
        if (filtered.isEmpty()) {
            tvEmptyState?.text = "No ${activeFilter.lowercase(Locale.US)} complaints found."
        }
    }

    private fun resolveTicket(ticket: ComplaintTicket) {
        val academyId = resolveAcademyId()
        if (academyId.isEmpty() || ticket.id.isEmpty() || ticket.status == "RESOLVED") return
        if (!resolvingIds.add(ticket.id)) return

        val coachUid = auth.currentUser?.uid.orEmpty()
        val updates = mapOf(
            "status" to "RESOLVED",
            "resolvedBy" to coachUid,
            "resolvedAt" to FieldValue.serverTimestamp()
        )

        db.collection("academies")
            .document(academyId)
            .collection("complaints")
            .document(ticket.id)
            .update(updates)
            .addOnSuccessListener {
                resolvingIds.remove(ticket.id)
                if (isFinishing || isDestroyed) return@addOnSuccessListener

                if (ticket.uid.isNotBlank() && ticket.uid != "guest") {
                    db.collection("users")
                        .document(ticket.uid)
                        .collection("complaints")
                        .document(ticket.id)
                        .update(updates)
                        .addOnFailureListener {
                            // Ignore if user subcollection rule restricts cross-user update
                        }
                }

                val index = allTickets.indexOfFirst { it.id == ticket.id }
                if (index != -1) {
                    allTickets[index] = allTickets[index].copy(status = "RESOLVED")
                }
                applyFilter()
                Toast.makeText(this, "Complaint marked as resolved.", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener { e ->
                resolvingIds.remove(ticket.id)
                if (isFinishing || isDestroyed) return@addOnFailureListener
                Toast.makeText(
                    this,
                    e.localizedMessage ?: "Failed to update complaint status.",
                    Toast.LENGTH_LONG
                ).show()
            }
    }

    private class ComplaintTicketAdapter(
        private val onResolveClick: (ComplaintTicket) -> Unit
    ) : RecyclerView.Adapter<ComplaintTicketAdapter.TicketViewHolder>() {

        private val items = mutableListOf<ComplaintTicket>()
        private val dateFormatter = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US)

        fun submitList(newItems: List<ComplaintTicket>) {
            items.clear()
            items.addAll(newItems)
            notifyDataSetChanged()
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TicketViewHolder {
            val context = parent.context
            val layoutRes = context.resources.getIdentifier(
                "item_complaint_ticket",
                "layout",
                context.packageName
            )
            val resolvedLayout = if (layoutRes != 0) layoutRes else android.R.layout.simple_list_item_2
            val view = LayoutInflater.from(context).inflate(resolvedLayout, parent, false)
            return TicketViewHolder(view)
        }

        override fun onBindViewHolder(holder: TicketViewHolder, position: Int) {
            holder.bind(items[position], dateFormatter, onResolveClick)
        }

        override fun getItemCount(): Int = items.size

        class TicketViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
            private fun findId(name: String): Int {
                return itemView.resources.getIdentifier(name, "id", itemView.context.packageName)
            }

            private val tvStatusBadge: TextView? = itemView.findViewById(findId("tvTicketStatus"))
            private val tvCategory: TextView? = itemView.findViewById(findId("tvTicketCategory"))
            private val tvSubject: TextView? = itemView.findViewById(findId("tvTicketSubject"))
            private val tvMessage: TextView? = itemView.findViewById(findId("tvTicketMessage"))
            private val tvMeta: TextView? = itemView.findViewById(findId("tvTicketMeta"))
            private val btnResolve: Button? = itemView.findViewById(findId("btnResolveTicket"))

            private val fallbackTitle: TextView? = itemView.findViewById(android.R.id.text1)
            private val fallbackSubtitle: TextView? = itemView.findViewById(android.R.id.text2)

            fun bind(
                ticket: ComplaintTicket,
                formatter: SimpleDateFormat,
                onResolveClick: (ComplaintTicket) -> Unit
            ) {
                val isResolved = ticket.status == "RESOLVED"
                val statusLabel = if (isResolved) "RESOLVED" else "OPEN"
                tvStatusBadge?.text = statusLabel
                tvCategory?.text = ticket.category.uppercase(Locale.US)
                tvSubject?.text = ticket.subject
                tvMessage?.text = ticket.message

                val senderInfo = if (ticket.studentId.isNotBlank()) {
                    "Student ID: ${ticket.studentId}"
                } else {
                    "Role: ${ticket.role.ifBlank { "Member" }}"
                }
                val dateText = ticket.createdAt?.let { formatter.format(it) } ?: "Pending timestamp"
                tvMeta?.text = "$senderInfo  |  $dateText"

                fallbackTitle?.text = "[$statusLabel] ${ticket.subject}"
                fallbackSubtitle?.text = "${ticket.message} ($senderInfo)"

                btnResolve?.isEnabled = !isResolved
                btnResolve?.text = if (isResolved) "RESOLVED" else "MARK RESOLVED"
                btnResolve?.setOnClickListener {
                    if (!isResolved) {
                        onResolveClick(ticket)
                    }
                }
            }
        }
    }
}
