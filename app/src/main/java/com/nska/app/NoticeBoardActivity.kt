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
import com.google.firebase.firestore.Query
import com.nska.app.databinding.ActivityNoticeBoardBinding
import com.nska.app.databinding.ItemNoticeCardBinding
import com.nska.app.model.NoticeItem
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class NoticeBoardActivity : AppCompatActivity() {

    private lateinit var binding: ActivityNoticeBoardBinding
    private val auth by lazy { FirebaseAuth.getInstance() }
    private val firestore by lazy { FirebaseFirestore.getInstance() }

    private val notices = mutableListOf<NoticeItem>()
    private lateinit var adapter: NoticeAdapter

    private fun academyDocRef() = firestore.collection("academies")
        .document(auth.currentUser?.uid ?: "default_academy")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityNoticeBoardBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }

        adapter = NoticeAdapter(
            items = notices,
            onEdit = { item -> showNoticeDialog(item) },
            onDelete = { item -> deleteNotice(item) }
        )
        binding.rvNotices.layoutManager = LinearLayoutManager(this)
        binding.rvNotices.adapter = adapter

        binding.fabPostNotice.setOnClickListener {
            showNoticeDialog(existing = null)
        }

        loadNotices()
    }

    private fun loadNotices() {
        academyDocRef().collection("notices")
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snap, err ->
                if (err != null || snap == null) return@addSnapshotListener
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

        class VH(val binding: ItemNoticeCardBinding) : RecyclerView.ViewHolder(binding.root)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val b = ItemNoticeCardBinding.inflate(LayoutInflater.from(parent.context), parent, false)
            return VH(b)
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            val item = items[position]
            val b = holder.binding
            b.tvNoticeCategory.text = item.category
            b.tvNoticeDate.text = item.publishedDate
            b.tvNoticeTitle.text = item.title
            b.tvNoticeBody.text = item.description
            b.btnEditNotice.setOnClickListener { onEdit(item) }
            b.btnDeleteNotice.setOnClickListener { onDelete(item) }
        }

        override fun getItemCount(): Int = items.size
    }
}
