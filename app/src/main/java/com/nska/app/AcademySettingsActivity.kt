package com.nska.app.ui

import android.content.Context
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.nska.app.databinding.ActivityAcademySettingsBinding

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

        loadLocalSettings()
        loadRemoteSettings()

        binding.btnOpenFingerprintSettings.setOnClickListener {
            Toast.makeText(
                this,
                "Biometric lock preferences can be configured on your device lock screen.",
                Toast.LENGTH_SHORT
            ).show()
        }

        binding.btnSaveAcademySettings.setOnClickListener {
            saveAcademySettings()
        }
    }

    private fun loadLocalSettings() {
        val prefs = getSharedPreferences("academy_settings_prefs", Context.MODE_PRIVATE)
        binding.switchCloudSync.isChecked = prefs.getBoolean("cloud_sync", true)
        binding.switchFeeAlerts.isChecked = prefs.getBoolean("fee_alerts", true)
        binding.switchQrAutoAttendance.isChecked = prefs.getBoolean("qr_auto_attendance", true)

        val savedFee = prefs.getInt("default_monthly_fee", 0)
        if (savedFee > 0) {
            binding.etDefaultMonthlyFee.setText(savedFee.toString())
        }
    }

    private fun loadRemoteSettings() {
        academyDocRef().get()
            .addOnSuccessListener { doc ->
                if (isFinishing || isDestroyed || !doc.exists()) return@addOnSuccessListener

                doc.getBoolean("cloudSync")?.let { binding.switchCloudSync.isChecked = it }
                doc.getBoolean("feeAlerts")?.let { binding.switchFeeAlerts.isChecked = it }
                doc.getBoolean("qrAutoAttendance")?.let { binding.switchQrAutoAttendance.isChecked = it }

                val fee = doc.getLong("defaultMonthlyFee")?.toInt() ?: 0
                if (fee > 0) {
                    binding.etDefaultMonthlyFee.setText(fee.toString())
                }
            }
    }

    private fun saveAcademySettings() {
        val cloudSync = binding.switchCloudSync.isChecked
        val feeAlerts = binding.switchFeeAlerts.isChecked
        val qrAutoAttendance = binding.switchQrAutoAttendance.isChecked
        val feeText = binding.etDefaultMonthlyFee.text?.toString()?.trim().orEmpty()
        val defaultFee = feeText.toIntOrNull() ?: 0

        getSharedPreferences("academy_settings_prefs", Context.MODE_PRIVATE)
            .edit()
            .putBoolean("cloud_sync", cloudSync)
            .putBoolean("fee_alerts", feeAlerts)
            .putBoolean("qr_auto_attendance", qrAutoAttendance)
            .putInt("default_monthly_fee", defaultFee)
            .apply()

        val updates = mapOf(
            "cloudSync" to cloudSync,
            "feeAlerts" to feeAlerts,
            "qrAutoAttendance" to qrAutoAttendance,
            "defaultMonthlyFee" to defaultFee
        )

        binding.btnSaveAcademySettings.isEnabled = false
        academyDocRef().set(updates, SetOptions.merge())
            .addOnSuccessListener {
                if (isFinishing || isDestroyed) return@addOnSuccessListener
                binding.btnSaveAcademySettings.isEnabled = true
                Toast.makeText(this, "Settings saved.", Toast.LENGTH_SHORT).show()
                finish()
            }
            .addOnFailureListener { e ->
                if (isFinishing || isDestroyed) return@addOnFailureListener
                binding.btnSaveAcademySettings.isEnabled = true
                Toast.makeText(
                    this,
                    "Saved locally; cloud sync error: ${e.localizedMessage ?: "Network error"}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }
}
