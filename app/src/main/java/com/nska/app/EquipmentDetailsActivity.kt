package com.nska.app.ui

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.nska.app.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class EquipmentDetailsActivity : AppCompatActivity() {

    private val db = FirebaseFirestore.getInstance()

    private lateinit var etName: EditText
    private lateinit var etQty: EditText
    private lateinit var etStudentCode: EditText
    private lateinit var etNotes: EditText
    private lateinit var tvRecentEquipment: TextView

    private val todayDate: String
        get() = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_equipment_details)

        etName = findViewById(R.id.etEquipmentName)
        etQty = findViewById(R.id.etEquipmentQty)
        etStudentCode = findViewById(R.id.etEquipmentStudentCode)
        etNotes = findViewById(R.id.etEquipmentNotes)
        tvRecentEquipment = findViewById(R.id.tvRecentEquipmentList)
        val btnSave = findViewById<Button>(R.id.btnSaveEquipment)

        btnSave.setOnClickListener { saveEquipmentLog() }

        listenToEquipmentLogs()
    }

    private fun saveEquipmentLog() {
        val name = etName.text.toString().trim()
        val qtyText = etQty.text.toString().trim()
        val studentCode = etStudentCode.text.toString().trim().uppercase(Locale.getDefault())
        val notes = etNotes.text.toString().trim()

        if (name.isEmpty()) {
            Toast.makeText(this, "Please enter equipment name", Toast.LENGTH_SHORT).show()
            return
        }
        val quantity = qtyText.toIntOrNull()
        if (quantity == null || quantity <= 0) {
            Toast.makeText(this, "Please enter valid quantity", Toast.LENGTH_SHORT).show()
            return
        }

        val equipDoc = db.collection("equipment_logs").document()
        val itemData = hashMapOf(
            "id" to equipDoc.id,
            "equipmentName" to name,
            "quantity" to quantity,
            "studentCode" to studentCode,
            "notes" to notes,
            "loggedDate" to todayDate,
            "timestamp" to System.currentTimeMillis()
        )

        equipDoc.set(itemData)
            .addOnSuccessListener {
                etName.text.clear()
                etQty.text.clear()
                etStudentCode.text.clear()
                etNotes.text.clear()
                Toast.makeText(this, "Equipment log saved", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Save failed: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun listenToEquipmentLogs() {
        db.collection("equipment_logs")
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .limit(15)
            .addSnapshotListener { snapshots, error ->
                if (error != null) {
                    tvRecentEquipment.text = "Unable to load equipment logs."
                    return@addSnapshotListener
                }

                if (snapshots == null || snapshots.isEmpty) {
                    tvRecentEquipment.text = "No equipment logs yet."
                    return@addSnapshotListener
                }

                val sb = StringBuilder()
                snapshots.forEach { doc ->
                    val name = doc.getString("equipmentName") ?: ""
                    val qty = doc.getLong("quantity")?.toInt() ?: 0
                    val code = doc.getString("studentCode") ?: ""
                    val date = doc.getString("loggedDate") ?: ""
                    val assignedPart = if (code.isNotBlank()) " • $code" else ""
                    if (sb.isNotEmpty()) sb.append("\n\n")
                    sb.append("• $name (x$qty)$assignedPart [$date]")
                }
                tvRecentEquipment.text = sb.toString()
            }
    }
}
