package com.nska.app

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.nska.app.databinding.ActivityViewStudentsBinding

class ViewStudentsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityViewStudentsBinding
    private lateinit var dbHelper: DBHelper
    private lateinit var adapter: StudentTextAdapter
    private val auth = FirebaseAuth.getInstance()
    private val firestore = FirebaseFirestore.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityViewStudentsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        dbHelper = DBHelper(this)
        DataHelper.ensureCurrentOwner()

        adapter = StudentTextAdapter(emptyList())
        binding.rvViewStudents.layoutManager = LinearLayoutManager(this)
        binding.rvViewStudents.adapter = adapter

        loadStudents()
    }

    private fun loadStudents() {
        val currentUid = auth.currentUser?.uid
        if (currentUid == null) {
            Toast.makeText(this, "Session expired. Please login again.", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        val localStudents = dbHelper.getStudents()

        firestore.collection("academies")
            .document(currentUid)
            .collection("students")
            .get()
            .addOnSuccessListener { result ->
                if (isFinishing || isDestroyed) return@addOnSuccessListener
                val list = mutableListOf<String>()

                for (doc in result) {
                    val name = doc.getString("name")?.trim().orEmpty()
                    val phone = doc.getString("phone")?.trim().orEmpty()
                    val belt = doc.getString("belt")?.trim().orEmpty()
                    val rank = doc.getString("rank")?.trim().orEmpty()

                    if (name.isNotEmpty() || phone.isNotEmpty()) {
                        val beltPart = if (belt.isNotEmpty()) " | $belt" else ""
                        val rankPart = if (rank.isNotEmpty()) " ($rank)" else ""
                        list.add("$name - $phone$beltPart$rankPart")
                    }
                }

                if (list.isEmpty() && localStudents.isNotEmpty()) {
                    list.addAll(localStudents)
                }

                updateList(list)
            }
            .addOnFailureListener { e ->
                if (isFinishing || isDestroyed) return@addOnFailureListener
                if (localStudents.isNotEmpty()) {
                    updateList(localStudents)
                    Toast.makeText(
                        this,
                        "Offline mode: showing cached local students",
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    updateList(emptyList())
                    Toast.makeText(
                        this,
                        "Error: ${e.localizedMessage ?: "Unable to load students"}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
    }

    private fun updateList(items: List<String>) {
        adapter.submitList(items)
        val isEmpty = items.isEmpty()
        binding.tvViewStudentsEmpty.visibility = if (isEmpty) View.VISIBLE else View.GONE
        binding.rvViewStudents.visibility = if (isEmpty) View.GONE else View.VISIBLE
    }

    private class StudentTextAdapter(
        private var items: List<String>
    ) : RecyclerView.Adapter<StudentTextAdapter.StudentViewHolder>() {

        class StudentViewHolder(val textView: TextView) : RecyclerView.ViewHolder(textView)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): StudentViewHolder {
            val tv = TextView(parent.context).apply {
                layoutParams = RecyclerView.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
                setPadding(24, 24, 24, 24)
                textSize = 14f
                setTextColor(parent.context.getColor(R.color.nska_text_primary))
            }
            return StudentViewHolder(tv)
        }

        override fun onBindViewHolder(holder: StudentViewHolder, position: Int) {
            holder.textView.text = items[position]
        }

        override fun getItemCount(): Int = items.size

        fun submitList(newItems: List<String>) {
            items = newItems
            notifyDataSetChanged()
        }
    }
}
