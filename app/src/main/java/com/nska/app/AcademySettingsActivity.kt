package com.nska.app.ui

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.nska.app.databinding.ActivityAcademySettingsBinding
import com.nska.app.databinding.DialogAboutNskaBinding
import com.nska.app.databinding.DialogPrivacyPolicyBinding

class AcademySettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAcademySettingsBinding
    private val auth by lazy { FirebaseAuth.getInstance() }
    private val firestore by lazy { FirebaseFirestore.getInstance() }

    private fun academyDocRef() = firestore.collection("academies")
        .document(auth.currentUser?.uid ?: "default_academy")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAcademySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }

        loadAcademySettings()

        binding.btnSaveProfileChanges.setOnClickListener {
            saveAcademyProfile()
        }

        binding.tvOpenHelpSupport.setOnClickListener {
            startActivity(Intent(this, HelpSupportActivity::class.java))
        }

        binding.tvOpenPrivacyPolicy.setOnClickListener {
            showPrivacyDialog()
        }

        binding.tvOpenAboutApp.setOnClickListener {
            showAboutDialog()
        }

        binding.tvDeleteAccountAction.setOnClickListener {
            confirmDeleteAccount()
        }
    }

    private fun loadAcademySettings() {
        academyDocRef().get()
            .addOnSuccessListener { doc ->
                if (!doc.exists()) return@addOnSuccessListener
                val academyName = doc.getString("academyName").orEmpty()
                val coachName = doc.getString("headCoachName").orEmpty()
                val phone = doc.getString("contactPhone").orEmpty()
                val code = doc.getString("academyCode").orEmpty()

                if (academyName.isNotBlank()) {
                    binding.tvSettingsAcademyTitle.text = academyName
                    binding.etSettingsAcademyName.setText(academyName)
                }
                if (coachName.isNotBlank()) {
                    binding.etSettingsCoachName.setText(coachName)
                }
                if (phone.isNotBlank()) {
                    binding.etSettingsPhone.setText(phone)
                }
                if (code.isNotBlank()) {
                    binding.tvSettingsAcademyCode.text = "Code: $code"
                }
            }

        academyDocRef().collection("branches").limit(1).get()
            .addOnSuccessListener { snap ->
                val address = snap.documents.firstOrNull()?.getString("address").orEmpty()
                if (address.isNotBlank()) {
                    binding.etSettingsLocation.setText(address)
                }
            }
    }

    private fun saveAcademyProfile() {
        val coachName = binding.etSettingsCoachName.text?.toString()?.trim().orEmpty()
        val academyName = binding.etSettingsAcademyName.text?.toString()?.trim().orEmpty()
        val phone = binding.etSettingsPhone.text?.toString()?.trim().orEmpty()
        val location = binding.etSettingsLocation.text?.toString()?.trim().orEmpty()

        if (academyName.isEmpty()) {
            binding.etSettingsAcademyName.error = "Academy name required"
            return
        }

        binding.btnSaveProfileChanges.isEnabled = false
        val updates = mapOf(
            "headCoachName" to coachName,
            "academyName" to academyName,
            "contactPhone" to phone,
            "location" to location
        )

        academyDocRef().set(updates, SetOptions.merge())
            .addOnSuccessListener {
                binding.btnSaveProfileChanges.isEnabled = true
                binding.tvSettingsAcademyTitle.text = academyName
                Toast.makeText(this, "Profile updated", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener { e ->
                binding.btnSaveProfileChanges.isEnabled = true
                Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_LONG).show()
            }
    }

    private fun showPrivacyDialog() {
        val dialogBinding = DialogPrivacyPolicyBinding.inflate(layoutInflater)
        val dialog = AlertDialog.Builder(this)
            .setView(dialogBinding.root)
            .create()
        dialogBinding.btnClosePrivacy.setOnClickListener { dialog.dismiss() }
        dialog.show()
    }

    private fun showAboutDialog() {
        val dialogBinding = DialogAboutNskaBinding.inflate(layoutInflater)
        val dialog = AlertDialog.Builder(this)
            .setView(dialogBinding.root)
            .create()
        dialogBinding.btnViewLicenses.setOnClickListener {
            dialog.dismiss()
            Toast.makeText(this, "Open-source Android & Firebase libraries in use", Toast.LENGTH_SHORT).show()
        }
        dialogBinding.btnCloseAbout.setOnClickListener { dialog.dismiss() }
        dialog.show()
    }

    private fun confirmDeleteAccount() {
        AlertDialog.Builder(this)
            .setTitle("Delete Account")
            .setMessage("Are you sure you want to sign out and request account deletion?")
            .setPositiveButton("Delete / Sign Out") { _, _ ->
                auth.signOut()
                val intent = Intent(this, RoleSelectionActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                }
                startActivity(intent)
                finish()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}
