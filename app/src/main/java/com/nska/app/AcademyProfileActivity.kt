package com.nska.app

import android.content.Context
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions

class AcademyProfileActivity : AppCompatActivity() {

    private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }
    private val firestore: FirebaseFirestore by lazy { FirebaseFirestore.getInstance() }

    private lateinit var ivAcademyProfileLogo: ImageView
    private lateinit var tvAcademyProfileName: TextView
    private lateinit var etAcademyPrimaryAddress: EditText
    private lateinit var etAcademySecondBranch: EditText
    private lateinit var etAcademyContactPhone: EditText
    private lateinit var etAcademyPrograms: EditText
    private lateinit var btnSaveAcademyProfile: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (auth.currentUser?.uid == null) {
            Toast.makeText(this, "Session expired. Please sign in again.", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        setContentView(R.layout.activity_academy_profile)

        ivAcademyProfileLogo = findViewById(R.id.ivAcademyProfileLogo)
        tvAcademyProfileName = findViewById(R.id.tvAcademyProfileName)
        etAcademyPrimaryAddress = findViewById(R.id.etAcademyPrimaryAddress)
        etAcademySecondBranch = findViewById(R.id.etAcademySecondBranch)
        etAcademyContactPhone = findViewById(R.id.etAcademyContactPhone)
        etAcademyPrograms = findViewById(R.id.etAcademyPrograms)
        btnSaveAcademyProfile = findViewById(R.id.btnSaveAcademyProfile)

        btnSaveAcademyProfile.setOnClickListener {
            saveAcademyProfile()
        }

        loadExistingProfile()
    }

    private fun loadExistingProfile() {
        val uid = auth.currentUser?.uid ?: return

        val prefs = getSharedPreferences("academy_prefs", Context.MODE_PRIVATE)
        val cachedName = prefs.getString("academy_name", "").orEmpty()
        val cachedPrimaryAddress = prefs.getString("primary_address", "").orEmpty()
        val cachedSecondBranch = prefs.getString("second_branch", "").orEmpty()
        val cachedPhone = prefs.getString("contact_phone", "").orEmpty()
        val cachedPrograms = prefs.getString("programs", "").orEmpty()

        if (cachedName.isNotBlank()) {
            tvAcademyProfileName.text = cachedName
        }
        if (cachedPrimaryAddress.isNotBlank() && etAcademyPrimaryAddress.text.isNullOrBlank()) {
            etAcademyPrimaryAddress.setText(cachedPrimaryAddress)
        }
        if (cachedSecondBranch.isNotBlank() && etAcademySecondBranch.text.isNullOrBlank()) {
            etAcademySecondBranch.setText(cachedSecondBranch)
        }
        if (cachedPhone.isNotBlank() && etAcademyContactPhone.text.isNullOrBlank()) {
            etAcademyContactPhone.setText(cachedPhone)
        }
        if (cachedPrograms.isNotBlank() && etAcademyPrograms.text.isNullOrBlank()) {
            etAcademyPrograms.setText(cachedPrograms)
        }

        firestore.collection("academies")
            .document(uid)
            .get()
            .addOnSuccessListener { doc ->
                if (isFinishing || isDestroyed || !doc.exists()) return@addOnSuccessListener

                val name = doc.getString("name")
                    ?: doc.getString("academyName")
                    ?: ""
                val primaryAddress = doc.getString("primaryAddress")
                    ?: doc.getString("location")
                    ?: ""
                val secondBranch = doc.getString("secondBranch") ?: ""
                val phone = doc.getString("contactPhone") ?: ""
                val programs = doc.getString("programs") ?: ""

                if (name.isNotBlank()) {
                    tvAcademyProfileName.text = name
                }
                if (primaryAddress.isNotBlank()) {
                    etAcademyPrimaryAddress.setText(primaryAddress)
                }
                if (secondBranch.isNotBlank()) {
                    etAcademySecondBranch.setText(secondBranch)
                }
                if (phone.isNotBlank()) {
                    etAcademyContactPhone.setText(phone)
                }
                if (programs.isNotBlank()) {
                    etAcademyPrograms.setText(programs)
                }
            }
            .addOnFailureListener {
                // Keep cached local values if offline
            }
    }

    private fun saveAcademyProfile() {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            Toast.makeText(this, "Session expired. Please sign in again.", Toast.LENGTH_SHORT).show()
            return
        }

        val academyName = tvAcademyProfileName.text?.toString()?.trim()
            ?.takeIf { it.isNotBlank() }
            ?: "NASIR SHAOLIN KUNG FU ACADEMY"
        val primaryAddress = etAcademyPrimaryAddress.text?.toString()?.trim().orEmpty()
        val secondBranch = etAcademySecondBranch.text?.toString()?.trim().orEmpty()
        val phone = etAcademyContactPhone.text?.toString()?.trim().orEmpty()
        val programs = etAcademyPrograms.text?.toString()?.trim().orEmpty()

        etAcademyPrimaryAddress.error = null
        if (primaryAddress.isEmpty()) {
            etAcademyPrimaryAddress.error = "Please enter primary branch address"
            etAcademyPrimaryAddress.requestFocus()
            return
        }

        btnSaveAcademyProfile.isEnabled = false

        val profileMap = hashMapOf<String, Any>(
            "ownerUid" to uid,
            "academyId" to uid,
            "name" to academyName,
            "academyName" to academyName,
            "primaryAddress" to primaryAddress,
            "location" to primaryAddress,
            "secondBranch" to secondBranch,
            "contactPhone" to phone,
            "programs" to programs,
            "updatedAt" to FieldValue.serverTimestamp()
        )

        getSharedPreferences("academy_prefs", Context.MODE_PRIVATE)
            .edit()
            .putString("academy_name", academyName)
            .putString("primary_address", primaryAddress)
            .putString("second_branch", secondBranch)
            .putString("contact_phone", phone)
            .putString("programs", programs)
            .apply()

        firestore.collection("academies")
            .document(uid)
            .set(profileMap, SetOptions.merge())
            .addOnSuccessListener {
                if (isFinishing || isDestroyed) return@addOnSuccessListener
                btnSaveAcademyProfile.isEnabled = true
                Toast.makeText(this, "Academy profile saved.", Toast.LENGTH_SHORT).show()
                finish()
            }
            .addOnFailureListener { e ->
                if (isFinishing || isDestroyed) return@addOnFailureListener
                btnSaveAcademyProfile.isEnabled = true
                Toast.makeText(
                    this,
                    "Failed to save profile: ${e.localizedMessage ?: "Network error"}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }
}
