package com.nska.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.firestore.FirebaseFirestore
import com.nska.app.databinding.ActivityFeeBinding
import java.util.Calendar

class FeeActivity : AppCompatActivity() {

    private lateinit var binding: ActivityFeeBinding
    private val db = FirebaseFirestore.getInstance()
    private var dueStudents = mutableListOf<String>()
    private var totalFee = 0
    private var totalPaid = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityFeeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        loadFees()

        val day = Calendar.getInstance().get(Calendar.DAY_OF_MONTH)
        if (day == 28) {
            Toast.makeText(this, "Today is Fee Reminder Day", Toast.LENGTH_LONG).show()
        }

        binding.btnSendReminder.setOnClickListener {
            if (dueStudents.isEmpty()) {
                Toast.makeText(this, "No pending fees", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val msg = StringBuilder("Assalam-o-Alaikum! Fee Reminder from Nasir Shaolin Kung Fu Academy:\n\n")
            dueStudents.forEach { msg.append(it).append("\n") }
            msg.append("\nPlease clear the remaining fee at your earliest convenience. Thank you!")
            val intent = Intent(Intent.ACTION_VIEW)
            intent.data = Uri.parse("https://wa.me/?text=" + Uri.encode(msg.toString()))
            try {
                startActivity(intent)
            } catch (e: Exception) {
                startActivity(Intent.createChooser(intent, "Share Via"))
            }
        }
    }

    private fun loadFees() {
        db.collection("fees").get()
            .addOnSuccessListener { result ->
                totalFee = 0
                totalPaid = 0
                dueStudents.clear()
                val items = mutableListOf<String>()
                for (doc in result) {
                    val name = doc.getString("name") ?: ""
                    val fee = doc.getString("fee")?.toIntOrNull() ?: 0
                    val paid = doc.getString("paid")?.toIntOrNull() ?: 0
                    totalFee += fee
                    totalPaid += paid
                    val balance = fee - paid
                    if (balance > 0) {
                        val line = "$name - Due: $balance"
                        dueStudents.add(line)
                        items.add(line)
                    } else {
                        items.add("$name - Paid")
                    }
                }
                binding.txtTotalFee.text = "Total Fee: $totalFee | Paid: $totalPaid | Due: ${totalFee - totalPaid}"
                binding.listFee.adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, items)
            }
            .addOnFailureListener {
                Toast.makeText(this, "Error: ${it.message}", Toast.LENGTH_SHORT).show()
            }
    }
}
