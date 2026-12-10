package com.nska.app

import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.firestore.FirebaseFirestore
import com.nska.app.databinding.ActivityViewStudentsBinding

class ViewStudentsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityViewStudentsBinding
    private lateinit var dbHelper: DBHelper
    private val firestore = FirebaseFirestore.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityViewStudentsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        dbHelper = DBHelper(this)
        loadStudents()
    }

    private fun loadStudents() {
        val localStudents = dbHelper.getStudents()

        firestore.collection("students")
            .get()
            .addOnSuccessListener { result ->
                val list = mutableListOf<String>()

                for (doc in result) {
                    val name = doc.getString("name")?.trim().orEmpty()
                    val phone = doc.getString("phone")?.trim().orEmpty()
                    val belt = doc.getString("belt")?.trim().orEmpty()

                    if (name.isNotEmpty() || phone.isNotEmpty()) {
                        val beltPart = if (belt.isNotEmpty()) " | $belt" else ""
                        list.add("$name - $phone$beltPart")
                    }
                }

                if (list.isEmpty() && localStudents.isNotEmpty()) {
                    list.addAll(localStudents)
                }

                if (list.isEmpty()) {
                    list.add("Koi Student Nahi Hai")
                }

                setListAdapter(list)
            }
            .addOnFailureListener { e ->
                if (localStudents.isNotEmpty()) {
                    setListAdapter(localStudents)
                    Toast.makeText(
                        this,
                        "Offline mode: local students dikhaye ja rahe hain",
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    setListAdapter(listOf("Koi Student Nahi Hai"))
                    Toast.makeText(
                        this,
                        "Error: ${e.message ?: "Data load nahi ho saka"}",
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
