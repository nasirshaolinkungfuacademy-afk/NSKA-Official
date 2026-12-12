package com.nska.app

import android.content.Context
import android.content.Intent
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

class SupportSettingsActivity : AppCompatActivity() {

    private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }
    private val db: FirebaseFirestore by lazy { FirebaseFirestore.getInstance() }

    private var spinnerCategory: Spinner? = null
    private var etSubject: TextInputEditText? = null
    private var etMessage: TextInputEditText? = null
    private var btnSubmitComplaint: Button? = null
    private var btnOpenFingerprintSettings: Button? = null
    private var btnViewAcademyPolicy: Button? = null
    private var tvRecentComplaintStatus: TextView? = null

    private val categories = listOf(
        "Attendance / QR Pass Issue",
        "Fee / Payment Query",
        "Class Timing / Coach / Training",
        "App Bug / Account / Login",
        "General Complaint / Feedback"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layoutId = resources.getIdentifier("activity_support_settings", "layout", packageName)
        if (layoutId == 0) {
            Toast.makeText(this, "activity_support_settings.xml is missing", Toast.LENGTH_LONG).show()
            finish()
            return
        }
        setContentView(layoutId)

        bindViews()
        setupCategorySpinner()

        btnSubmitComplaint?.setOnClickListener {
            submitComplaint()
        }

        btnOpenFingerprintSettings?.setOnClickListener {
            startActivity(Intent(this, FingerprintSettingsActivity::class.java))
        }

        btnViewAcademyPolicy?.setOnClickListener {
            showAcademyPolicyDialog()
        }
    }

    private fun bindViews() {
        spinnerCategory = findViewById(resources.getIdentifier("spinnerComplaintCategory", "id", packageName))
        etSubject = findViewById(resources.getIdentifier("etComplaintSubject", "id", packageName))
        etMessage = findViewById(resources.getIdentifier("etComplaintMessage", "id", packageName))
        btnSubmitComplaint = findViewById(resources.getIdentifier("btnSubmitComplaint", "id", packageName))
        btnOpenFingerprintSettings = findViewById(resources.getIdentifier("btnOpenFingerprintSettings", "id", packageName))
        btnViewAcademyPolicy = findViewById(resources.getIdentifier("btnViewAcademyPolicy", "id", packageName))
        tvRecentComplaintStatus = findViewById(resources.getIdentifier("tvRecentComplaintStatus", "id", packageName))
    }

    private fun setupCategorySpinner() {
        val sp = spinnerCategory ?: return
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, categories).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
        sp.adapter = adapter
    }

    private fun submitComplaint() {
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
            etMessage?.error = "Please enter details of at least 10 characters"
            etMessage?.requestFocus()
            return
        }

        val currentUser = auth.currentUser
        val prefs = getSharedPreferences("academy_prefs", Context.MODE_PRIVATE)
        val uid = currentUser?.uid.orEmpty().ifBlank { "guest" }
        val role = prefs.getString("user_role", "student").orEmpty()
        val academyId = prefs.getString("academy_id", "").orEmpty().ifBlank { uid }
        val studentId = prefs.getString("student_id", "").orEmpty()

        val complaintData = hashMapOf(
            "uid" to uid,
            "role" to role,
            "academyId" to academyId,
            "studentId" to studentId,
            "category" to category,
            "subject" to subject,
            "message" to message,
            "status" to "open",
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
                if (uid != "guest") {
                    db.collection("users")
                        .document(uid)
                        .collection("complaints")
                        .document(docRef.id)
                        .set(complaintData)
                }

                btnSubmitComplaint?.isEnabled = true
                btnSubmitComplaint?.text = "SUBMIT COMPLAINT"
                etSubject?.text?.clear()
                etMessage?.text?.clear()
                tvRecentComplaintStatus?.text = "Last Ticket: $category — Submitted (#${docRef.id.take(6)})"
                Toast.makeText(this, "Your complaint or request has been submitted.", Toast.LENGTH_LONG).show()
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

        val policyText = buildAcademyPolicyText(academyName)

        AlertDialog.Builder(this)
            .setTitle("$academyName — Policy")
            .setMessage(policyText)
            .setPositiveButton("OK", null)
            .show()
    }

    private fun buildAcademyPolicyText(academyName: String): String {
        return """
1. DISCIPLINE & TRAINING SAFETY:
• Students must follow coach instructions during Shaolin forms, Sanda / sparring, weapons, and self-defense drills.
• Inform the coach before class about any injury or medical condition.
• Sparring and contact drills require proper protective gear and coach supervision.

2. ATTENDANCE & QR PASS:
• Bring your QR ID card / pass for daily check-in and verification.
• Regular attendance is required for belt grading and test eligibility.

3. FEES & REFUND POLICY:
• Monthly academy fees should be paid on time as scheduled by the academy.
• Paid registration or monthly fees are generally non-refundable once a training cycle begins, except where academy policy states otherwise.

4. PRIVACY & DATA POLICY:
• $academyName stores student profile, attendance, fee, and complaint records to manage academy operations.
• We do not sell student personal data to third parties.
• Biometric login credentials stay locally on your device.
        """.trimIndent()
    }
}
