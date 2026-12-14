package com.nska.app.ui

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.firestore.FirebaseFirestore
import com.nska.app.R

class HelpSupportActivity : AppCompatActivity() {

    private val db = FirebaseFirestore.getInstance()

    private var academyName: String = "Academy Support"
    private var supportPhone: String = ""
    private var supportEmail: String = ""

    private lateinit var tvAcademyInfo: TextView
    private lateinit var tvContactDetails: TextView
    private lateinit var etMessage: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_help_support)

        tvAcademyInfo = findViewById(R.id.tvSupportAcademyInfo)
        tvContactDetails = findViewById(R.id.tvSupportContactDetails)
        etMessage = findViewById(R.id.etSupportMessage)

        findViewById<Button>(R.id.btnSupportWhatsApp).setOnClickListener {
            openWhatsAppSupport()
        }
        findViewById<Button>(R.id.btnSupportEmail).setOnClickListener {
            openEmailSupport()
        }

        loadSupportInfo()
    }

    private fun loadSupportInfo() {
        db.collection("academy_profile").document("main")
            .get()
            .addOnSuccessListener { doc ->
                if (doc != null && doc.exists()) {
                    academyName = doc.getString("academyName")?.trim().orEmpty().ifEmpty { "Academy Support" }
                    supportPhone = doc.getString("phone")?.trim().orEmpty()
                    supportEmail = doc.getString("email")?.trim().orEmpty()

                    tvAcademyInfo.text = academyName
                    val phonePart = if (supportPhone.isNotEmpty()) "Phone: $supportPhone" else ""
                    val emailPart = if (supportEmail.isNotEmpty()) "Email: $supportEmail" else ""
                    val combined = listOf(phonePart, emailPart).filter { it.isNotEmpty() }.joinToString(" • ")
                    tvContactDetails.text = combined.ifEmpty { "Configure contact details in Academy Profile" }
                }
            }
    }

    private fun openWhatsAppSupport() {
        val msg = etMessage.text.toString().trim().ifEmpty { "Hello $academyName, I need assistance." }
        val digitsOnly = supportPhone.replace(Regex("[^0-9]"), "")

        val uri = if (digitsOnly.isNotEmpty()) {
            Uri.parse("https://wa.me/$digitsOnly?text=${Uri.encode(msg)}")
        } else {
            Uri.parse("https://api.whatsapp.com/send?text=${Uri.encode(msg)}")
        }

        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            setPackage("com.whatsapp")
        }

        try {
            startActivity(intent)
        } catch (_: Exception) {
            try {
                startActivity(Intent(Intent.ACTION_VIEW, uri))
            } catch (_: Exception) {
                Toast.makeText(this, "WhatsApp is not available on this device", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun openEmailSupport() {
        val msg = etMessage.text.toString().trim().ifEmpty { "Hello $academyName, I need assistance." }
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:")
            if (supportEmail.isNotEmpty()) {
                putExtra(Intent.EXTRA_EMAIL, arrayOf(supportEmail))
            }
            putExtra(Intent.EXTRA_SUBJECT, "$academyName - Support Inquiry")
            putExtra(Intent.EXTRA_TEXT, msg)
        }

        try {
            startActivity(Intent.createChooser(intent, "Send Email"))
        } catch (_: Exception) {
            Toast.makeText(this, "No email app found", Toast.LENGTH_SHORT).show()
        }
    }
}
