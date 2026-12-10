package com.nska.app
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.firestore.FirebaseFirestore
import com.nska.app.databinding.ActivityViewStudentsBinding
class ViewStudentsActivity : AppCompatActivity() {
private lateinit var binding: ActivityViewStudentsBinding
private val db = FirebaseFirestore.getInstance()
override fun onCreate(savedInstanceState: Bundle?) {
super.onCreate(savedInstanceState)
binding = ActivityViewStudentsBinding.inflate(layoutInflater)
setContentView(binding.root)
db.collection("students").get().addOnSuccessListener { r ->
val list = mutableListOf<String>()
for (d in r) {
val n = d.getString("name") ?: ""
val p = d.getString("phone") ?: ""
list.add("$n - $p")
}
if (list.isEmpty()) {
list.add("Koi Student Nahi Hai")
}
binding.listStudents.adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, list)
}.addOnFailureListener {
Toast.makeText(this, "Error: ${it.message}", Toast.LENGTH_SHORT).show()
}
}
}
