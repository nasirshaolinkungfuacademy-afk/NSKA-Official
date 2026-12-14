package com.nska.app.ui

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.switchmaterial.SwitchMaterial
import com.google.firebase.firestore.FirebaseFirestore
import com.nska.app.R

class AcademySettingsActivity : AppCompatActivity() {

    private val db = FirebaseFirestore.getInstance()
    private val settingsDocRef = db.collection("academy_settings").document("main")

    private lateinit var etCoachName: EditText
    private lateinit var etFeeLabel: EditText
    private lateinit var swQrScan: SwitchMaterial
    private lateinit var swStudentPortal: SwitchMaterial

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_academy_settings)

        etCoachName = findViewById(R.id.etDefaultCoachName)
        etFeeLabel = findViewById(R.id.etFeeDuePrefix)
        swQrScan = findViewById(R.id.swEnableQrQuickScan)
        swStudentPortal = findViewById(R.id.swAllowStudentPortal)
        val btnSave = findViewById<Button>(R.id.btnSaveSettings)

        btnSave.setOnClickListener { saveSettings() }

        loadSettings()
    }

    private fun loadSettings() {
        settingsDocRef.get()
            .addOnSuccessListener { doc ->
                if (doc != null && doc.exists()) {
                    etCoachName.setText(doc.getString("leadCoachName") ?: "")
                    etFeeLabel.setText(doc.getString("feeReminderLabel") ?: "")
                    swQrScan.isChecked = doc.getBoolean("enableQrQuickScan") ?: true
                    swStudentPortal.isChecked = doc.getBoolean("allowStudentPortal") ?: true
                }
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Load error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun saveSettings() {
        val coachName = etCoachName.text.toString().trim()
        val feeLabel = etFeeLabel.text.toString().trim()
        val qrEnabled = swQrScan.isChecked
        val portalEnabled = swStudentPortal.isChecked

        val data = hashMapOf(
            "leadCoachName" to coachName,
            "feeReminderLabel" to feeLabel,
            "enableQrQuickScan" to qrEnabled,
            "allowStudentPortal" to portalEnabled,
            "updatedAt" to System.currentTimeMillis()
        )

        settingsDocRef.set(data)
            .addOnSuccessListener {
                Toast.makeText(this, "Academy settings saved", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Save failed: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }
}
