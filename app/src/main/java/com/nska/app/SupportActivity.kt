package com.nska.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore

class SupportActivity : AppCompatActivity() {

    companion object {
        const val SUPPORT_EMAIL = "nasir@junhongkungfu.com"
        const val SUPPORT_WHATSAPP_NUMBER = "923072872272"
    }

    private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }
    private val db: FirebaseFirestore by lazy { FirebaseFirestore.getInstance() }

    private var spinnerCategory: Spinner? = null
    private var etSubject: TextInputEditText? = null
    private var etMessage: TextInputEditText? = null
    private var btnSubmitComplaint: Button? = null
    private var btnContactWhatsApp: Button? = null
    private var btnContactEmail: Button? = null
    private var btnViewPolicy: Button? = null
    private var tvDirectContactInfo: TextView? = null
    private var tvRecentTicketStatus: TextView? = null

    private val categories = listOf(
        "Attendance / QR Pass Issue",
        "Fee / Payment Query",
        "Class Timing / Coach / Training",
        "Account / Login / Biometric",
        "General Complaint / Feedback"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layoutId = resources.getIdentifier("activity_support", "layout", packageName)
        if (layoutId == 0) {
            Toast.makeText(this, "Support layout not found.", Toast.LENGTH_LONG).show()
            finish()
            return
        }
        setContentView(layoutId)

        bindViews()
        setupCategorySpinner()
        bindDirectContact()

        btnSubmitComplaint?.setOnClickListener {
            submitComplaint()
        }

        btnViewPolicy?.setOnClickListener {
            showAcademyPolicyDialog()
        }
    }

    private fun bindViews() {
        spinnerCategory = findViewById(resources.getIdentifier("spinnerSupportCategory", "id", packageName))
        etSubject = findViewById(resources.getIdentifier("etSupportSubject", "id", packageName))
        etMessage = findViewById(resources.getIdentifier("etSupportMessage", "id", packageName))
        btnSubmitComplaint = findViewById(resources.getIdentifier("btnSubmitComplaint", "id", packageName))
        btnContactWhatsApp = findViewById(resources.getIdentifier("btnContactWhatsApp", "id", packageName))
        btnContactEmail = findViewById(resources.getIdentifier("btnContactEmail", "id", packageName))
        btnViewPolicy = findViewById(resources.getIdentifier("btnViewSupportPolicy", "id", packageName))
        tvDirectContactInfo = findViewById(resources.getIdentifier("tvSupportContactInfo", "id", packageName))
        tvRecentTicketStatus = findViewById(resources.getIdentifier("tvRecentTicketStatus", "id", packageName))
    }

    private fun setupCategorySpinner() {
        val sp = spinnerCategory ?: return
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, categories).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
        sp.adapter = adapter
    }

    private fun bindDirectContact() {
        tvDirectContactInfo?.text = "WhatsApp: +$SUPPORT_WHATSAPP_NUMBER\nEmail: $SUPPORT_EMAIL"

        btnContactWhatsApp?.setOnClickListener {
            openWhatsAppSupport()
        }

        btnContactEmail?.setOnClickListener {
            openEmailSupport()
        }
    }

    private fun openWhatsAppSupport() {
        val cleanNumber = SUPPORT_WHATSAPP_NUMBER.filter { it.isDigit() }
        if (cleanNumber.length < 8) {
            Toast.makeText(this, "WhatsApp number is not configured.", Toast.LENGTH_SHORT).show()
            return
        }

        val academyName = getSharedPreferences("academy_prefs", Context.MODE_PRIVATE)
            .getString("academy_name", "Nasir Shaolin Kung Fu Academy")
            .orEmpty()
        val prefillText = Uri.encode("Hello $academyName Support, I need assistance.")
        val url = "https://wa.me/$cleanNumber?text=$prefillText"

        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: Exception) {
            Toast.makeText(this, "Unable to open WhatsApp.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun openEmailSupport() {
        if (SUPPORT_EMAIL.isBlank()) {
            Toast.makeText(this, "Support email is not configured.", Toast.LENGTH_SHORT).show()
            return
        }

        val subject = etSubject?.text?.toString()?.trim().orEmpty().ifBlank { "NSKA Support Request" }
        val body = etMessage?.text?.toString()?.trim().orEmpty()

        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:$SUPPORT_EMAIL")
            putExtra(Intent.EXTRA_EMAIL, arrayOf(SUPPORT_EMAIL))
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
        }

        try {
            startActivity(Intent.createChooser(intent, "Send Email via"))
        } catch (_: Exception) {
            Toast.makeText(this, "No email application found.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun submitComplaint() {
        val currentUser = auth.currentUser
        if (currentUser == null) {
            Toast.makeText(this, "Please sign in before submitting a support ticket.", Toast.LENGTH_LONG).show()
            return
        }

        val subject = etSubject?.text?.toString()?.trim().orEmpty()
        val message = etMessage?.text?.toString()?.trim().orEmpty()
        val category = spinnerCategory?.selectedItem?.toString().orEmpty().ifBlank { "General Complaint" }

        etSubject?.error = null
        etMessage?.error = null

        if (subject.isEmpty()) {
            etSubject?.error = "Please enter a subject"
            etSubject?.requestFocus()
            return
        }

        if (message.length < 10) {
            etMessage?.error = "Please enter at least 10 characters"
            etMessage?.requestFocus()
            return
        }

        val uid = currentUser.uid
        val prefs = getSharedPreferences("academy_prefs", Context.MODE_PRIVATE)
        val role = UserRole.fromValue(prefs.getString("user_role", null)).value
        val academyId = prefs.getString("academy_id", "").orEmpty().trim().ifEmpty { uid }
        val studentId = prefs.getString("student_id", "").orEmpty().trim()

        val complaintData = hashMapOf(
            "uid" to uid,
            "submittedByUid" to uid,
            "submittedByEmail" to (currentUser.email ?: ""),
            "role" to role,
            "academyId" to academyId,
            "studentId" to studentId,
            "category" to category,
            "subject" to subject,
            "message" to message,
            "status" to "OPEN",
            "createdAt" to FieldValue.serverTimestamp()
        )

        btnSubmitComplaint?.isEnabled = false
        btnSubmitComplaint?.text = "SUBMITTING..."

        db.collection("academies")
            .document(academyId)
            .collection("complaints")
            .add(complaintData)
            .addOnSuccessListener { docRef ->
                if (isFinishing || isDestroyed) return@addOnSuccessListener

                db.collection("users")
                    .document(uid)
                    .collection("complaints")
                    .document(docRef.id)
                    .set(complaintData)

                btnSubmitComplaint?.isEnabled = true
                btnSubmitComplaint?.text = "SUBMIT COMPLAINT"
                etSubject?.text?.clear()
                etMessage?.text?.clear()
                tvRecentTicketStatus?.text = "Last Ticket: $category — Submitted (#${docRef.id.take(6)})"
                Toast.makeText(this, "Your complaint has been submitted.", Toast.LENGTH_LONG).show()
            }
            .addOnFailureListener { e ->
                if (isFinishing || isDestroyed) return@addOnFailureListener
                btnSubmitComplaint?.isEnabled = true
                btnSubmitComplaint?.text = "SUBMIT COMPLAINT"
                Toast.makeText(
                    this,
                    e.localizedMessage ?: "Failed to submit complaint.",
                    Toast.LENGTH_LONG
                ).show()
            }
    }

    private fun showAcademyPolicyDialog() {
        val academyName = getSharedPreferences("academy_prefs", Context.MODE_PRIVATE)
            .getString("academy_name", "Nasir Shaolin Kung Fu Academy")
            .orEmpty()
            .ifBlank { "Nasir Shaolin Kung Fu Academy" }

        val policyText = """
1. DISCIPLINE AND TRAINING SAFETY:
- Students must follow coach instructions during Shaolin forms, Sanda, weapons, and self-defense drills.
- Report injuries or health concerns before training begins.
- Sparring requires approved protective gear and coach supervision.

2. ATTENDANCE AND QR PASS:
- Carry your QR pass for check-in and identity verification.
- Regular attendance supports belt grading eligibility.

3. FEES AND REFUND POLICY:
- Monthly fees are due on the scheduled billing cycle.
- Fees paid for an active training cycle are generally non-refundable unless stated otherwise.

4. PRIVACY AND SUPPORT:
- $academyName stores profile, attendance, fee, and support records for academy operations.
- Student personal data is not sold to third parties.
- Support: +$SUPPORT_WHATSAPP_NUMBER | $SUPPORT_EMAIL
        """.trimIndent()

        AlertDialog.Builder(this)
            .setTitle("$academyName — Policy")
            .setMessage(policyText)
            .setPositiveButton("OK", null)
            .show()
    }
}
