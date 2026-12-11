package com.nska.app

import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.nska.app.databinding.ActivityViewStudentsBinding

class ViewStudentsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityViewStudentsBinding
    private lateinit var dbHelper: DBHelper
    private val auth = FirebaseAuth.getInstance()
    private val firestore = FirebaseFirestore.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityViewStudentsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        dbHelper = DBHelper(this)
        DataHelper.ensureCurrentOwner()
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

                if (list.isEmpty()) {
                    list.add("No Students Found")
                }

                setListAdapter(list)
            }
            .addOnFailureListener { e ->
                if (isFinishing || isDestroyed) return@addOnFailureListener
                if (localStudents.isNotEmpty()) {
                    setListAdapter(localStudents)
                    Toast.makeText(
                        this,
                        "Offline mode: showing cached local students",
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    setListAdapter(listOf("No Students Found"))
                    Toast.makeText(
                        this,
                        "Error: ${e.localizedMessage ?: "Unable to load students"}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
    }

    private fun setListAdapter(items: List<String>) {
        binding.listStudents.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_list_item_1,
            items
        )
    }
}
