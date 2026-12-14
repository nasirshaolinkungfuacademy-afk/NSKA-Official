package com.nska.app

import android.app.DatePickerDialog
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.nska.app.databinding.ActivityNoticeBoardBinding
import com.nska.app.databinding.ItemNoticeCardBinding
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class NoticeItem(
    val id: String = "",
    val title: String = "",
    val message: String = "",
    val category: String = "General",
    val styleTag: String = "All Styles",
    val publishedDate: String = "",
    val expiryDate: String = "",
    val pinned: Boolean = false,
    val createdAt: Long = 0L
)

class NoticeBoardActivity : AppCompatActivity() {

    private lateinit var binding: ActivityNoticeBoardBinding
    private val firestore by lazy { FirebaseFirestore.getInstance() }
    private val auth by lazy { FirebaseAuth.getInstance() }

    private var academyId: String = ""
    private val allNotices = mutableListOf<NoticeItem>()
    private val visibleNotices = mutableListOf<NoticeItem>()
    private lateinit var adapter: NoticeBoardAdapter

    private val dateFormatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    private val categories = listOf(
        "All",
        "General",
        "Competition / Event",
        "Training Schedule",
        "Belt Grading",
        "Fee Reminder"
    )

    private val styleOptions = listOf(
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

    private var selectedCategory = "All"
    private var selectedStyle = "All Styles"
    private var searchQuery = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityNoticeBoardBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val prefs = getSharedPreferences("academy_prefs", Context.MODE_PRIVATE)
        academyId = intent.getStringExtra("EXTRA_USER_UID")
            ?.trim()
            .orEmpty()
            .ifEmpty { intent.getStringExtra("academy_id")?.trim().orEmpty() }
            .ifEmpty { prefs.getString("academy_id", "").orEmpty().trim() }
            .ifEmpty { auth.currentUser?.uid.orEmpty() }

        binding.btnBack.setOnClickListener { finish() }
        binding.fabNewNotice.setOnClickListener { showNoticeEditorDialog(existing = null) }

        setupFilters()
        setupRecyclerView()
        loadNotices()
    }

    private fun findOptionalViewByName(name: String): View? {
        val id = resources.getIdentifier(name, "id", packageName)
        return if (id != 0) findViewById(id) else null
    }

    private fun setupFilters() {
        val catAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, categories).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
        binding.spNoticeCategoryFilter.adapter = catAdapter
        binding.spNoticeCategoryFilter.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                selectedCategory = categories[position]
                applyFilters()
            }

            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
        }

        val styleSpinner = findOptionalViewByName("spNoticeStyleFilter") as? Spinner
        if (styleSpinner != null) {
            val stAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, styleOptions).apply {
                setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            }
            styleSpinner.adapter = stAdapter
            styleSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                    selectedStyle = styleOptions[position]
                    applyFilters()
                }

                override fun onNothingSelected(parent: AdapterView<*>?) = Unit
            }
        }

        binding.etSearchNotice.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                searchQuery = s?.toString()?.trim().orEmpty()
                applyFilters()
            }
            override fun afterTextChanged(s: Editable?) = Unit
        })
    }

    private fun setupRecyclerView() {
        adapter = NoticeBoardAdapter(
            items = visibleNotices,
            onPinClick = { notice -> togglePinNotice(notice) },
            onEditClick = { notice -> showNoticeEditorDialog(existing = notice) },
            onShareClick = { notice -> shareNotice(notice) },
            onDeleteClick = { notice -> confirmDeleteNotice(notice) }
        )
        binding.rvNotices.layoutManager = LinearLayoutManager(this)
        binding.rvNotices.adapter = adapter
    }

    private fun loadNotices() {
        if (academyId.isEmpty()) {
            Toast.makeText(this, "Academy session not found", Toast.LENGTH_SHORT).show()
            applyFilters()
            return
        }

        firestore.collection("academies")
            .document(academyId)
            .collection("notices")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .get()
            .addOnSuccessListener { snap ->
                if (isFinishing || isDestroyed) return@addOnSuccessListener
                allNotices.clear()
                for (doc in snap.documents) {
                    val title = doc.getString("title").orEmpty().trim()
                    val message = doc.getString("message").orEmpty().trim()
                    if (title.isEmpty() && message.isEmpty()) continue

                    val published = doc.getString("publishedDate")
                        ?: doc.getString("date")
                        ?: ""
                    val expires = doc.getString("expiryDate")
                        ?: doc.getString("expiresAt")
                        ?: ""

                    allNotices.add(
                        NoticeItem(
                            id = doc.id,
                            title = title.ifEmpty { "Academy Notice" },
                            message = message,
                            category = doc.getString("category")?.trim().orEmpty().ifEmpty { "General" },
                            styleTag = doc.getString("styleTag")?.trim().orEmpty().ifEmpty { "All Styles" },
                            publishedDate = published.trim(),
                            expiryDate = expires.trim(),
                            pinned = doc.getBoolean("pinned") ?: false,
                            createdAt = doc.getLong("createdAt") ?: 0L
                        )
                    )
                }
                allNotices.sortWith(
                    compareByDescending<NoticeItem> { it.pinned }.thenByDescending { it.createdAt }
                )
                applyFilters()
            }
            .addOnFailureListener { e ->
                if (isFinishing || isDestroyed) return@addOnFailureListener
                Toast.makeText(this, "Failed to load notices: ${e.message}", Toast.LENGTH_SHORT).show()
                applyFilters()
            }
    }

    private fun applyFilters() {
        val q = searchQuery.lowercase(Locale.US)
        visibleNotices.clear()

        for (item in allNotices) {
            val matchesCat = selectedCategory.equals("All", ignoreCase = true) ||
                item.category.equals(selectedCategory, ignoreCase = true)
            val matchesStyle = selectedStyle.equals("All Styles", ignoreCase = true) ||
                item.styleTag.equals(selectedStyle, ignoreCase = true) ||
                item.styleTag.equals("All Styles", ignoreCase = true)
            val matchesQuery = q.isEmpty() ||
                item.title.lowercase(Locale.US).contains(q) ||
                item.message.lowercase(Locale.US).contains(q) ||
                item.styleTag.lowercase(Locale.US).contains(q) ||
                item.category.lowercase(Locale.US).contains(q)

            if (matchesCat && matchesStyle && matchesQuery) {
                visibleNotices.add(item)
            }
        }

        binding.tvEmptyNotices.visibility = if (visibleNotices.isEmpty()) View.VISIBLE else View.GONE
        binding.rvNotices.visibility = if (visibleNotices.isEmpty()) View.GONE else View.VISIBLE
        adapter.notifyDataSetChanged()
    }

    private fun showNoticeEditorDialog(existing: NoticeItem?) {
        if (academyId.isEmpty()) {
            Toast.makeText(this, "Academy session missing", Toast.LENGTH_SHORT).show()
            return
        }

        val isEditing = existing != null
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 24, 40, 8)
        }

        val etTitle = EditText(this).apply {
            hint = "Notice Title"
            setText(existing?.title.orEmpty())
            setTextColor(0xFFFFFFFF.toInt())
            setHintTextColor(0xFF8E8E98.toInt())
            maxLines = 2
        }

        val etBody = EditText(this).apply {
            hint = "Announcement details..."
            setText(existing?.message.orEmpty())
            setTextColor(0xFFFFFFFF.toInt())
            setHintTextColor(0xFF8E8E98.toInt())
            minLines = 3
            maxLines = 7
        }

        val postCategories = categories.filterNot { it == "All" }
        val spCategory = Spinner(this).apply {
            adapter = ArrayAdapter(
                this@NoticeBoardActivity,
                android.R.layout.simple_spinner_item,
                postCategories
            ).apply {
                setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            }
            val catIdx = existing?.let { ex ->
                postCategories.indexOfFirst { it.equals(ex.category, ignoreCase = true) }
            } ?: 0
            if (catIdx >= 0) setSelection(catIdx)
        }

        val spStyle = Spinner(this).apply {
            adapter = ArrayAdapter(
                this@NoticeBoardActivity,
                android.R.layout.simple_spinner_item,
                styleOptions
            ).apply {
                setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            }
            val stIdx = existing?.let { ex ->
                styleOptions.indexOfFirst { it.equals(ex.styleTag, ignoreCase = true) }
            } ?: 0
            if (stIdx >= 0) setSelection(stIdx)
        }

        val defaultCal = Calendar.getInstance().apply { add(Calendar.DAY_OF_MONTH, 15) }
        var chosenExpiry = existing?.expiryDate?.ifEmpty { null }
            ?: dateFormatter.format(Date(defaultCal.timeInMillis))

        val tvExpiryPicker = TextView(this).apply {
            text = "Expires: $chosenExpiry (Tap to change)"
            setTextColor(0xFFF59E0B.toInt())
            textSize = 14sp
            setPadding(4, 18, 4, 14)
            setOnClickListener {
                val cal = Calendar.getInstance()
                val dialog = DatePickerDialog(
                    this@NoticeBoardActivity,
                    { _, year, month, dayOfMonth ->
                        cal.set(year, month, dayOfMonth)
                        chosenExpiry = dateFormatter.format(Date(cal.timeInMillis))
                        text = "Expires: $chosenExpiry (Tap to change)"
                    },
                    cal.get(Calendar.YEAR),
                    cal.get(Calendar.MONTH),
                    cal.get(Calendar.DAY_OF_MONTH)
                )
                dialog.datePicker.minDate = System.currentTimeMillis() - 1000L
                dialog.show()
            }
        }

        val cbPin = CheckBox(this).apply {
            text = "Pin this notice at top"
            isChecked = existing?.pinned ?: false
            setTextColor(0xFFFFFFFF.toInt())
        }

        container.addView(etTitle)
        container.addView(etBody)
        container.addView(spCategory)
        container.addView(spStyle)
        container.addView(tvExpiryPicker)
        container.addView(cbPin)

        AlertDialog.Builder(this)
            .setTitle(if (isEditing) "Edit Notice" else "Post New Notice")
            .setView(container)
            .setPositiveButton(if (isEditing) "Update" else "Publish") { _, _ ->
                val title = etTitle.text?.toString()?.trim().orEmpty()
                val body = etBody.text?.toString()?.trim().orEmpty()
                if (title.isEmpty() || body.isEmpty()) {
                    Toast.makeText(this, "Enter both title and notice details", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                val cat = postCategories[spCategory.selectedItemPosition]
                val style = styleOptions[spStyle.selectedItemPosition]

                if (existing == null) {
                    createNoticeInFirestore(title, body, cat, style, chosenExpiry, cbPin.isChecked)
                } else {
                    updateNoticeInFirestore(existing.id, title, body, cat, style, chosenExpiry, cbPin.isChecked)
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun createNoticeInFirestore(
        title: String,
        message: String,
        category: String,
        styleTag: String,
        expiryDate: String,
        pinned: Boolean
    ) {
        val now = System.currentTimeMillis()
        val publishedDate = dateFormatter.format(Date(now))
        val payload = hashMapOf<String, Any>(
            "title" to title,
            "message" to message,
            "category" to category,
            "styleTag" to styleTag,
            "date" to publishedDate,
            "publishedDate" to publishedDate,
            "expiryDate" to expiryDate,
            "pinned" to pinned,
            "createdAt" to now
        )

        firestore.collection("academies")
            .document(academyId)
            .collection("notices")
            .add(payload)
            .addOnSuccessListener {
                if (isFinishing || isDestroyed) return@addOnSuccessListener
                Toast.makeText(this, "Notice published", Toast.LENGTH_SHORT).show()
                loadNotices()
            }
            .addOnFailureListener { e ->
                if (isFinishing || isDestroyed) return@addOnFailureListener
                Toast.makeText(this, "Publish failed: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun updateNoticeInFirestore(
        noticeId: String,
        title: String,
        message: String,
        category: String,
        styleTag: String,
        expiryDate: String,
        pinned: Boolean
    ) {
        val updates = mapOf<String, Any>(
            "title" to title,
            "message" to message,
            "category" to category,
            "styleTag" to styleTag,
            "expiryDate" to expiryDate,
            "pinned" to pinned,
            "updatedAt" to System.currentTimeMillis()
        )

        firestore.collection("academies")
            .document(academyId)
            .collection("notices")
            .document(noticeId)
            .update(updates)
            .addOnSuccessListener {
                if (isFinishing || isDestroyed) return@addOnSuccessListener
                Toast.makeText(this, "Notice updated", Toast.LENGTH_SHORT).show()
                loadNotices()
            }
            .addOnFailureListener { e ->
                if (isFinishing || isDestroyed) return@addOnFailureListener
                Toast.makeText(this, "Update failed: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun togglePinNotice(notice: NoticeItem) {
        if (academyId.isEmpty() || notice.id.isEmpty()) return
        val nextPin = !notice.pinned
        firestore.collection("academies")
            .document(academyId)
            .collection("notices")
            .document(notice.id)
            .update("pinned", nextPin)
            .addOnSuccessListener {
                if (isFinishing || isDestroyed) return@addOnSuccessListener
                Toast.makeText(
                    this,
                    if (nextPin) "Notice pinned" else "Notice unpinned",
                    Toast.LENGTH_SHORT
                ).show()
                loadNotices()
            }
            .addOnFailureListener { e ->
                if (isFinishing || isDestroyed) return@addOnFailureListener
                Toast.makeText(this, "Pin update failed: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun shareNotice(notice: NoticeItem) {
        val styleLine = if (notice.styleTag.isNotEmpty() && !notice.styleTag.equals("All Styles", ignoreCase = true)) {
            "\nDiscipline: ${notice.styleTag}"
        } else {
            ""
        }
        val expiryLine = if (notice.expiryDate.isNotEmpty()) "\nExpires: ${notice.expiryDate}" else ""
        val shareBody =
            "[${notice.category.uppercase(Locale.US)}] ${notice.title}\n" +
                "Published: ${notice.publishedDate}$styleLine$expiryLine\n\n" +
                notice.message
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, shareBody)
        }
        startActivity(Intent.createChooser(intent, "Share Notice"))
    }

    private fun confirmDeleteNotice(notice: NoticeItem) {
        if (academyId.isEmpty() || notice.id.isEmpty()) return
        AlertDialog.Builder(this)
            .setTitle("Delete Notice")
            .setMessage("Delete \"${notice.title}\" from Academy Notice Board?")
            .setPositiveButton("Delete") { _, _ ->
                firestore.collection("academies")
                    .document(academyId)
                    .collection("notices")
                    .document(notice.id)
                    .delete()
                    .addOnSuccessListener {
                        if (isFinishing || isDestroyed) return@addOnSuccessListener
                        Toast.makeText(this, "Notice deleted", Toast.LENGTH_SHORT).show()
                        loadNotices()
                    }
                    .addOnFailureListener { e ->
                        if (isFinishing || isDestroyed) return@addOnFailureListener
                        Toast.makeText(this, "Delete failed: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private class NoticeBoardAdapter(
        private val items: List<NoticeItem>,
        private val onPinClick: (NoticeItem) -> Unit,
        private val onEditClick: (NoticeItem) -> Unit,
            private fun togglePinNotice(notice: NoticeItem) {
        if (academyId.isEmpty() || notice.id.isEmpty()) return
        val nextPin = !notice.pinned
        firestore.collection("academies")
            .document(academyId)
            .collection("notices")
            .document(notice.id)
            .update("pinned", nextPin)
            .addOnSuccessListener {
                if (isFinishing || isDestroyed) return@addOnSuccessListener
                Toast.makeText(
                    this,
                    if (nextPin) "Notice pinned" else "Notice unpinned",
                    Toast.LENGTH_SHORT
                ).show()
                loadNotices()
            }
            .addOnFailureListener { e ->
                if (isFinishing || isDestroyed) return@addOnFailureListener
                Toast.makeText(this, "Pin update failed: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun shareNotice(notice: NoticeItem) {
        val styleLine = if (notice.styleTag.isNotEmpty() && !notice.styleTag.equals("All Styles", ignoreCase = true)) {
            "\nDiscipline: ${notice.styleTag}"
        } else {
            ""
        }
        val expiryLine = if (notice.expiryDate.isNotEmpty()) "\nExpires: ${notice.expiryDate}" else ""
        val shareBody =
            "[${notice.category.uppercase(Locale.US)}] ${notice.title}\n" +
                "Published: ${notice.publishedDate}$styleLine$expiryLine\n\n" +
                notice.message
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, shareBody)
        }
        startActivity(Intent.createChooser(intent, "Share Notice"))
    }

    private fun confirmDeleteNotice(notice: NoticeItem) {
        if (academyId.isEmpty() || notice.id.isEmpty()) return
        AlertDialog.Builder(this)
            .setTitle("Delete Notice")
            .setMessage("Delete \"${notice.title}\" from Academy Notice Board?")
            .setPositiveButton("Delete") { _, _ ->
                firestore.collection("academies")
                    .document(academyId)
                    .collection("notices")
                    .document(notice.id)
                    .delete()
                    .addOnSuccessListener {
                        if (isFinishing || isDestroyed) return@addOnSuccessListener
                        Toast.makeText(this, "Notice deleted", Toast.LENGTH_SHORT).show()
                        loadNotices()
                    }
                    .addOnFailureListener { e ->
                        if (isFinishing || isDestroyed) return@addOnFailureListener
                        Toast.makeText(this, "Delete failed: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private class NoticeBoardAdapter(
        private val items: List<NoticeItem>,
        private val onPinClick: (NoticeItem) -> Unit,
        private val onEditClick: (NoticeItem) -> Unit,
        private val onShareClick: (NoticeItem) -> Unit,
        private val onDeleteClick: (NoticeItem) -> Unit
    ) : RecyclerView.Adapter<NoticeBoardAdapter.ViewHolder>() {

        class ViewHolder(val binding: ItemNoticeCardBinding) :
            RecyclerView.ViewHolder(binding.root)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val inflater = LayoutInflater.from(parent.context)
            return ViewHolder(ItemNoticeCardBinding.inflate(inflater, parent, false))
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val item = items[position]
            val b = holder.binding

            b.tvNoticeCategory.text = item.category.uppercase(Locale.US)
            b.tvPinnedBadge.visibility = if (item.pinned) View.VISIBLE else View.GONE
            b.tvNoticeTitle.text = item.title
            b.tvNoticeBody.text = item.message

            b.tvPublishedDate.text = if (item.publishedDate.isNotEmpty()) {
                "Published: ${item.publishedDate}"
            } else {
                ""
            }

            if (item.expiryDate.isNotEmpty()) {
                b.tvExpiryDate.visibility = View.VISIBLE
                b.tvExpiryDate.text = "Expires: ${item.expiryDate}"
            } else {
                b.tvExpiryDate.visibility = View.GONE
            }

            b.btnPinNotice.setImageResource(
                if (item.pinned) android.R.drawable.btn_star_big_on
                else android.R.drawable.btn_star_big_off
            )

            b.btnPinNotice.setOnClickListener { onPinClick(item) }
            b.btnEditNotice.setOnClickListener { onEditClick(item) }
            b.btnShareNotice.setOnClickListener { onShareClick(item) }
            b.btnDeleteNotice.setOnClickListener { onDeleteClick(item) }
        }

        override fun getItemCount(): Int = items.size
    }
        }
        
