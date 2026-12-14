package com.nska.app.ui

import android.content.Context
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.nska.app.databinding.ActivityAcademySettingsBinding

class AcademySettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAcademySettingsBinding
    private val auth by lazy { FirebaseAuth.getInstance() }
    private val firestore by lazy { FirebaseFirestore.getInstance() }
    private var academyId: String = ""

    private fun academyDocRef(): DocumentReference? {
        if (academyId.isEmpty()) return null
        return firestore.collection("academies").document(academyId)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAcademySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val academyPrefs = getSharedPreferences("academy_prefs", Context.MODE_PRIVATE)
        academyId = intent.getStringExtra("EXTRA_USER_UID")
            ?.trim()
            .orEmpty()
            .ifEmpty { intent.getStringExtra("academy_id")?.trim().orEmpty() }
            .ifEmpty { academyPrefs.getString("academy_id", "").orEmpty().trim() }
            .ifEmpty { auth.currentUser?.uid.orEmpty().trim() }

        findOptionalViewByName("btnBack")?.setOnClickListener { finish() }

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

    private fun findOptionalViewByName(name: String): View? {
        val id = resources.getIdentifier(name, "id", packageName)
        return if (id != 0) findViewById(id) else null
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
        val docRef = academyDocRef() ?: return
        docRef.get()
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
            .addOnFailureListener {
                // Local preferences remain loaded as fallback
            }
    }

    private fun saveAcademySettings() {
        val cloudSync = binding.switchCloudSync.isChecked
        val feeAlerts = binding.switchFeeAlerts.isChecked
        val qrAutoAttendance = binding.switchQrAutoAttendance.isChecked
        val feeText = binding.etDefaultMonthlyFee.text?.toString()?.trim().orEmpty()

        val defaultFee = if (feeText.isEmpty()) {
            0
        } else {
            val parsed = feeText.toIntOrNull()
            if (parsed == null || parsed < 0) {
                Toast.makeText(this, "Enter a valid monthly fee amount", Toast.LENGTH_SHORT).show()
                return
            }
            parsed
        }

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

        val docRef = academyDocRef()
        if (docRef == null) {
            Toast.makeText(
                this,
                "Saved locally (academy session not found for cloud sync).",
                Toast.LENGTH_SHORT
            ).show()
            finish()
            return
        }

        binding.btnSaveAcademySettings.isEnabled = false
        docRef.set(updates, SetOptions.merge())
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
