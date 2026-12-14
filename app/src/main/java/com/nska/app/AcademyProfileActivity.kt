package com.nska.app.ui

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.firestore.FirebaseFirestore
import com.nska.app.R

class AcademyProfileActivity : AppCompatActivity() {

    private val db = FirebaseFirestore.getInstance()
    private val profileDocRef = db.collection("academy_profile").document("main")

    private lateinit var etName: EditText
    private lateinit var etStyle: EditText
    private lateinit var etAddress: EditText
    private lateinit var etPhone: EditText
    private lateinit var etCurrency: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_academy_profile)

        etName = findViewById(R.id.etAcademyName)
        etStyle = findViewById(R.id.etAcademyStyle)
        etAddress = findViewById(R.id.etAcademyAddress)
        etPhone = findViewById(R.id.etAcademyPhone)
        etCurrency = findViewById(R.id.etAcademyCurrency)
        val btnSave = findViewById<Button>(R.id.btnSaveProfile)

        btnSave.setOnClickListener { saveProfile() }

        loadProfile()
    }

    private fun loadProfile() {
        profileDocRef.get()
            .addOnSuccessListener { doc ->
                if (doc != null && doc.exists()) {
                    etName.setText(doc.getString("academyName") ?: "")
                    etStyle.setText(doc.getString("style") ?: "")
                    etAddress.setText(doc.getString("address") ?: "")
                    etPhone.setText(doc.getString("phone") ?: "")
                    etCurrency.setText(doc.getString("currency") ?: "")
                }
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Load error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun saveProfile() {
        val name = etName.text.toString().trim()
        val style = etStyle.text.toString().trim()
        val address = etAddress.text.toString().trim()
        val phone = etPhone.text.toString().trim()
        val currency = etCurrency.text.toString().trim()

        if (name.isEmpty()) {
            Toast.makeText(this, "Please enter academy name", Toast.LENGTH_SHORT).show()
            return
        }

        val data = hashMapOf(
            "academyName" to name,
            "style" to style,
            "address" to address,
            "phone" to phone,
            "currency" to currency,
            "updatedAt" to System.currentTimeMillis()
        )

        profileDocRef.set(data)
            .addOnSuccessListener {
                Toast.makeText(this, "Academy profile saved", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Save failed: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }
}
