package com.nska.app

import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class NoticeItem(
    val id: String = "",
    val category: String = "GENERAL",
    val title: String = "",
    val description: String = "",
    val publishedDate: String = "",
    val authorName: String = "",
    val updatedAt: Long = 0L
)

class NoticeBoardActivity : AppCompatActivity() {

    private val auth by lazy { FirebaseAuth.getInstance() }
    private val firestore by lazy { FirebaseFirestore.getInstance() }

    private val notices = mutableListOf<NoticeItem>()
    private lateinit var adapter: NoticeAdapter

    private fun academyDocRef() = firestore.collection("academies")
        .document(auth.currentUser?.uid ?: "default_academy")

    private fun findViewByName(idName: String): View? {
        val id = resources.getIdentifier(idName, "id", packageName)
        return if (id != 0) findViewById(id) else null
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layoutId = resources.getIdentifier("activity_notice_board", "layout", packageName)
        if (layoutId != 0) {
            setContentView(layoutId)
        }

        findViewByName("btnBack")?.setOnClickListener { finish() }

        adapter = NoticeAdapter(
            items = notices,
            onEdit = { item -> showNoticeDialog(item) },
            onDelete = { item -> deleteNotice(item) }
        )

        val rv = findViewByName("rvNotices") as? RecyclerView
        rv?.layoutManager = LinearLayoutManager(this)
        rv?.adapter = adapter

        findViewByName("fabPostNotice")?.setOnClickListener {
            showNoticeDialog(existing = null)
        }

        loadNotices()
    }

    private fun loadNotices() {
        academyDocRef().collection("notices")
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snap, err ->
                if (err != null || snap == null || isFinishing || isDestroyed) return@addSnapshotListener
                notices.clear()
                for (doc in snap.documents) {
                    val item = doc.toObject(NoticeItem::class.java)?.copy(id = doc.id)
                    if (item != null) notices.add(item)
                }
                adapter.notifyDataSetChanged()
            }
    }

    private fun showNoticeDialog(existing: NoticeItem?) {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 24, 48, 8)
        }

        val etCategory = EditText(this).apply {
            hint = "Category (e.g. GENERAL, EXAM, CAMP)"
            setText(existing?.category ?: "GENERAL")
        }
        val etTitle = EditText(this).apply {
            hint = "Notice Title"
            setText(existing?.title.orEmpty())
        }
        val etBody = EditText(this).apply {
            hint = "Notice Details"
            setText(existing?.description.orEmpty())
        }

        listOf(etCategory, etTitle, etBody).forEach { container.addView(it) }

        AlertDialog.Builder(this)
            .setTitle(if (existing == null) "Post Notice" else "Edit Notice")
            .setView(container)
            .setPositiveButton("Save") { _, _ ->
                val title = etTitle.text.toString().trim()
                val body = etBody.text.toString().trim()
                if (title.isEmpty() || body.isEmpty()) {
                    Toast.makeText(this, "Title and details required", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                val docRef = if (existing != null && existing.id.isNotEmpty()) {
                    academyDocRef().collection("notices").document(existing.id)
                } else {
                    academyDocRef().collection("notices").document()
                }

                val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                val model = (existing ?: NoticeItem()).copy(
                    id = docRef.id,
                    category = etCategory.text.toString().trim().uppercase(Locale.US).ifEmpty { "GENERAL" },
                    title = title,
                    description = body,
                    publishedDate = existing?.publishedDate?.ifBlank { today } ?: today,
                    authorName = auth.currentUser?.email ?: "Academy",
                    updatedAt = System.currentTimeMillis()
                )

                docRef.set(model)
                    .addOnSuccessListener {
                        Toast.makeText(this, "Notice saved", Toast.LENGTH_SHORT).show()
                    }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun deleteNotice(item: NoticeItem) {
        if (item.id.isEmpty()) return
        AlertDialog.Builder(this)
            .setTitle("Delete Notice")
            .setMessage("Remove \"${item.title}\"?")
            .setPositiveButton("Delete") { _, _ ->
                academyDocRef().collection("notices").document(item.id).delete()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private class NoticeAdapter(
        private val items: List<NoticeItem>,
        private val onEdit: (NoticeItem) -> Unit,
        private val onDelete: (NoticeItem) -> Unit
    ) : RecyclerView.Adapter<NoticeAdapter.VH>() {

        class VH(val root: View) : RecyclerView.ViewHolder(root)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val ctx = parent.context
            val layoutId = ctx.resources.getIdentifier("item_notice_card", "layout", ctx.packageName)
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

            (byId("tvNoticeCategory") as? TextView)?.text = item.category
            (byId("tvNoticeDate") as? TextView)?.text = item.publishedDate
            (byId("tvNoticeTitle") as? TextView)?.text = item.title
            (byId("tvNoticeBody") as? TextView)?.text = item.description
            byId("btnEditNotice")?.setOnClickListener { onEdit(item) }
            byId("btnDeleteNotice")?.setOnClickListener { onDelete(item) }
        }

        override fun getItemCount(): Int = items.size
    }
}
