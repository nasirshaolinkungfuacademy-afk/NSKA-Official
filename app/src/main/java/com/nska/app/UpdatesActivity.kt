package com.nska.app

import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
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

class UpdatesActivity : AppCompatActivity() {

    private var spCategory: Spinner? = null
    private var spFilterCategory: Spinner? = null
    private var etTitle: EditText? = null
    private var etTargetGroup: EditText? = null
    private var etEffectiveDate: EditText? = null
    private var etMessage: EditText? = null
    private var btnPublish: Button? = null
    private var rvUpdates: RecyclerView? = null
    private var tvEmpty: TextView? = null

    private val updatesList = mutableListOf<AcademyAnnouncement>()
    private lateinit var adapter: UpdatesAdapter

    private fun findViewByName(idName: String): View? {
        val id = resources.getIdentifier(idName, "id", packageName)
        return if (id != 0) findViewById(id) else null
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layoutId = resources.getIdentifier("activity_updates", "layout", packageName)
        if (layoutId != 0) {
            setContentView(layoutId)
        }

        spCategory = findViewByName("spCategory") as? Spinner
        spFilterCategory = findViewByName("spFilterCategory") as? Spinner
        etTitle = findViewByName("etTitle") as? EditText
        etTargetGroup = findViewByName("etTargetGroup") as? EditText
        etEffectiveDate = findViewByName("etEffectiveDate") as? EditText
        etMessage = findViewByName("etMessage") as? EditText
        btnPublish = findViewByName("btnPublish") as? Button
        rvUpdates = findViewByName("rvUpdates") as? RecyclerView
        tvEmpty = findViewByName("tvEmpty") as? TextView

        setupSpinners()
        setupRecyclerView()

        btnPublish?.setOnClickListener {
            publishUpdate()
        }

        loadUpdates()
    }

    private fun setupSpinners() {
        val categories = AnnouncementCategory.values()
        val categoryLabels = categories.map { categoryToLabel(it.name) }

        spCategory?.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            categoryLabels
        )

        val filterLabels = listOf("All Updates") + categoryLabels
        spFilterCategory?.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            filterLabels
        )

        spFilterCategory?.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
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
                Toast.makeText(
                    this,
                    "Cannot delete update without ID.",
                    Toast.LENGTH_SHORT
                ).show()
                return@UpdatesAdapter
            }

            AnnouncementsRepository.deleteAnnouncement(
                announcementId = item.id,
                onSuccess = {
                    Toast.makeText(
                        this,
                        "Announcement removed.",
                        Toast.LENGTH_SHORT
                    ).show()
                    loadUpdates()
                },
                onError = { err ->
                    Toast.makeText(
                        this,
                        err,
                        Toast.LENGTH_SHORT
                    ).show()
                }
            )
        }

        rvUpdates?.layoutManager = LinearLayoutManager(this)
        rvUpdates?.adapter = adapter
    }

    private fun publishUpdate() {
        val categories = AnnouncementCategory.values()

        if (categories.isEmpty()) {
            Toast.makeText(
                this,
                "No categories available.",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val position = (spCategory?.selectedItemPosition ?: 0)
            .coerceIn(0, categories.lastIndex)

        val selectedCategory = categories[position]

        val title = etTitle?.text?.toString()?.trim().orEmpty()
        val message = etMessage?.text?.toString()?.trim().orEmpty()
        val targetGroup = etTargetGroup?.text?.toString()
            ?.trim()
            .orEmpty()
            .ifBlank { "ALL" }

        val effectiveDate = etEffectiveDate?.text?.toString()?.trim().orEmpty()

        if (title.isBlank() || message.isBlank()) {
            Toast.makeText(
                this,
                "Title and message are required.",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        btnPublish?.isEnabled = false

        AnnouncementsRepository.postAnnouncement(
            title = title,
            category = selectedCategory,
            message = message,
            targetGroup = targetGroup,
            effectiveDate = effectiveDate,
            onSuccess = {
                if (isFinishing || isDestroyed) return@postAnnouncement

                btnPublish?.isEnabled = true
                etTitle?.setText("")
                etMessage?.setText("")
                etEffectiveDate?.setText("")

                Toast.makeText(
                    this,
                    "Announcement published.",
                    Toast.LENGTH_SHORT
                ).show()

                loadUpdates()
            },
            onError = { err ->
                if (isFinishing || isDestroyed) return@postAnnouncement

                btnPublish?.isEnabled = true

                Toast.makeText(
                    this,
                    err,
                    Toast.LENGTH_SHORT
                ).show()
            }
        )
    }

    private fun loadUpdates() {
        val uid = FirebaseAuth.getInstance().currentUser?.uid

        if (uid.isNullOrBlank()) {
            Toast.makeText(
                this,
                "Please sign in to view updates.",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val filterPosition = spFilterCategory?.selectedItemPosition ?: 0

        FirebaseFirestore.getInstance()
            .collection("academies")
            .document(uid)
            .collection("announcements")
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .get()
            .addOnSuccessListener { snapshot ->
                if (isFinishing || isDestroyed) return@addOnSuccessListener

                updatesList.clear()

                val categories = AnnouncementCategory.values()

                val wantedCategory = if (
                    filterPosition > 0 &&
                    filterPosition - 1 < categories.size
                ) {
                    categories[filterPosition - 1]
                } else {
                    null
                }

                for (doc in snapshot.documents) {
                    val rawCategory = doc.get("category")

                    val resolvedCategory = resolveCategory(rawCategory, categories)
                        ?: continue

                    if (
                        wantedCategory != null &&
                        resolvedCategory != wantedCategory
                    ) {
                        continue
                    }

                    val categoryString = when (rawCategory) {
                        is String -> rawCategory.trim()
                            .ifBlank { resolvedCategory.name }

                        is AnnouncementCategory -> rawCategory.name

                        else -> resolvedCategory.name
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

                tvEmpty?.visibility =
                    if (updatesList.isEmpty()) View.VISIBLE else View.GONE
            }
            .addOnFailureListener { error ->
                if (isFinishing || isDestroyed) return@addOnFailureListener

                Toast.makeText(
                    this,
                    error.message ?: "Failed to load updates.",
                    Toast.LENGTH_SHORT
                ).show()
            }
    }

    private fun resolveCategory(
        rawValue: Any?,
        allCategories: Array<AnnouncementCategory>
    ): AnnouncementCategory? {
        if (rawValue is AnnouncementCategory) {
            return rawValue
        }

        val text = rawValue?.toString()?.trim().orEmpty()

        if (text.isNotEmpty()) {
            allCategories.firstOrNull {
                it.name.equals(text, ignoreCase = true) ||
                    categoryToLabel(it.name).equals(
                        text,
                        ignoreCase = true
                    )
            }?.let {
                return it
            }
        }

        return allCategories.firstOrNull()
    }
}

internal fun categoryToLabel(category: String): String {
    return category.trim()
        .replace('_', ' ')
        .lowercase()
        .replaceFirstChar {
            it.uppercase()
        }
}

class UpdatesAdapter(
    private val items: List<AcademyAnnouncement>,
    private val onDelete: (AcademyAnnouncement) -> Unit
) : RecyclerView.Adapter<UpdatesAdapter.ViewHolder>() {

    class ViewHolder(
        val container: LinearLayout,
        val tvTitle: TextView,
        val tvMessage: TextView,
        val tvCategory: TextView,
        val btnDelete: Button
    ) : RecyclerView.ViewHolder(container)

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): ViewHolder {
        val context = parent.context

        val container = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 20, 24, 20)
            setBackgroundColor(Color.rgb(35, 35, 35))
            layoutParams = RecyclerView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(12, 8, 12, 8)
            }
        }

        val category = TextView(context).apply {
            textSize = 12f
            setTextColor(Color.rgb(255, 190, 40))
        }

        val title = TextView(context).apply {
            textSize = 18f
            setTextColor(Color.WHITE)
            setPadding(0, 8, 0, 8)
        }

        val message = TextView(context).apply {
            textSize = 14f
            setTextColor(Color.LTGRAY)
            setPadding(0, 4, 0, 12)
        }

        val deleteButton = Button(context).apply {
            text = "Delete Update"
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.rgb(170, 25, 25))
        }

        container.addView(category)
        container.addView(title)
        container.addView(message)
        container.addView(deleteButton)

        return ViewHolder(
            container,
            title,
            message,
            category,
            deleteButton
        )
    }

    override fun onBindViewHolder(
        holder: ViewHolder,
        position: Int
    ) {
        val item = items[position]

        holder.tvTitle.text = item.title
        holder.tvMessage.text = item.message
        holder.tvCategory.text = categoryToLabel(item.category)

        holder.btnDelete.setOnClickListener {
            onDelete(item)
        }
    }

    override fun getItemCount(): Int = items.size
}
