package com.nska.app

import android.content.Context
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import com.nska.app.databinding.ActivityQrScannerBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class QRScannerActivity : AppCompatActivity() {

    private lateinit var binding: ActivityQrScannerBinding
    private lateinit var dbHelper: DBHelper
    private val auth = FirebaseAuth.getInstance()
    private val firestore = FirebaseFirestore.getInstance()

    private var lastScannedValue: String = ""

    private val qrLauncher = registerForActivityResult(ScanContract()) { result ->
        if (isFinishing || isDestroyed) return@registerForActivityResult
        val contents = result.contents?.trim().orEmpty()
        if (contents.isEmpty()) {
            Toast.makeText(this, "Scan cancelled", Toast.LENGTH_SHORT).show()
        } else {
            handleScannedCode(contents)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityQrScannerBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val currentUid = auth.currentUser?.uid
        if (currentUid == null) {
            Toast.makeText(this, "Session expired. Please login again.", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        dbHelper = DBHelper(this)
        DataHelper.ensureCurrentOwner()

        binding.btnStartScan.setOnClickListener {
            launchQrScanner()
        }

        binding.btnMarkPresent.setOnClickListener {
            markAttendancePresent(currentUid)
        }
    }

    private fun markAttendancePresent(uid: String) {
        val targetName = lastScannedValue.ifBlank {
            binding.etManualCode.text?.toString()?.trim().orEmpty()
        }

        binding.etManualCode.error = null
        if (targetName.isEmpty()) {
            binding.etManualCode.error = "Scan a QR code or enter student name first"
            binding.etManualCode.requestFocus()
            return
        }

        binding.btnMarkPresent.isEnabled = false
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val savedLocally = dbHelper.addAttendance(
            name = targetName,
            date = today,
            status = "Present"
        )

        DataHelper.ensureCurrentOwner()
        if (savedLocally) {
            DataHelper.attendance.add("$targetName | $today | Present")
        }

        val academyName = getSharedPreferences("academy_prefs", Context.MODE_PRIVATE)
            .getString("academy_name", "Universal Warrior Academy")
            ?.trim()
            .orEmpty()
            .ifEmpty { "Universal Warrior Academy" }

        val attendanceRecord = hashMapOf(
            "ownerUid" to uid,
            "academyId" to uid,
            "academyName" to academyName,
            "name" to targetName,
            "date" to today,
            "status" to "Present",
            "source" to "QR_SCANNER",
            "createdAt" to FieldValue.serverTimestamp()
        )

        firestore.collection("academies")
            .document(uid)
            .collection("attendance")
            .add(attendanceRecord)
            .addOnSuccessListener {
                if (isFinishing || isDestroyed) return@addOnSuccessListener
                binding.btnMarkPresent.isEnabled = true
                Toast.makeText(this, "$targetName marked Present", Toast.LENGTH_SHORT).show()
                resetScannerInput()
            }
            .addOnFailureListener { e ->
                if (isFinishing || isDestroyed) return@addOnFailureListener
                binding.btnMarkPresent.isEnabled = true
                if (savedLocally) {
                    Toast.makeText(
                        this,
                        "$targetName marked Present locally. Cloud sync pending: ${e.localizedMessage ?: "Network error"}",
                        Toast.LENGTH_LONG
                    ).show()
                    resetScannerInput()
                } else {
                    Toast.makeText(
                        this,
                        "Failed to save attendance: ${e.localizedMessage ?: "Unknown error"}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
    }

    private fun resetScannerInput() {
        lastScannedValue = ""
        binding.etManualCode.text?.clear()
        binding.tvScanResult.text = "Scanned: None"
        binding.tvScanDetails.text = "Ready for next scan or manual entry"
    }

    private fun launchQrScanner() {
        val options = ScanOptions().apply {
            setPrompt("Scan Student QR / ID Code")
            setBeepEnabled(true)
            setOrientationLocked(true)
            setDesiredBarcodeFormats(ScanOptions.QR_CODE)
        }
        qrLauncher.launch(options)
    }

    private fun handleScannedCode(rawCode: String) {
        lastScannedValue = rawCode
        binding.etManualCode.setText(rawCode)
        binding.tvScanResult.text = "Scanned: $rawCode"

        val matchedStudent = DataHelper.findStudentByName(rawCode)
        if (matchedStudent != null) {
            binding.tvScanDetails.text =
                "Student Found: ${matchedStudent.name} • ${matchedStudent.belt} Belt (${matchedStudent.rank})"
        } else {
            binding.tvScanDetails.text = "Code / Student ID ready for attendance or lookup"
        }
    }
}
