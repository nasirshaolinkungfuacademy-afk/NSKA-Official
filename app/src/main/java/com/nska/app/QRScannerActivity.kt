package com.nska.app

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import com.nska.app.databinding.ActivityQrScannerBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class QRScannerActivity : AppCompatActivity() {

    private lateinit var binding: ActivityQrScannerBinding
    private lateinit var dbHelper: DBHelper

    private var lastScannedValue: String = ""

    private val qrLauncher = registerForActivityResult(ScanContract()) { result ->
        val contents = result.contents?.trim().orEmpty()
        if (contents.isEmpty()) {
            Toast.makeText(this, "Scan cancel ho gaya", Toast.LENGTH_SHORT).show()
        } else {
            handleScannedCode(contents)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityQrScannerBinding.inflate(layoutInflater)
        setContentView(binding.root)

        dbHelper = DBHelper(this)

        binding.btnStartScan.setOnClickListener {
            launchQrScanner()
        }

        binding.btnMarkPresent.setOnClickListener {
            val targetName = lastScannedValue.ifBlank {
                binding.etManualCode.text?.toString()?.trim().orEmpty()
            }

            if (targetName.isEmpty()) {
                binding.etManualCode.error = "Pehle QR scan karein ya naam likhein"
                binding.etManualCode.requestFocus()
                return@setOnClickListener
            }

            val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
            val saved = dbHelper.addAttendance(
                name = targetName,
                date = today,
                status = "Present"
            )

            if (saved) {
                DataHelper.attendance.add("$targetName | $today | Present")
                Toast.makeText(this, "$targetName ki Present mark ho gayi", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "Attendance save nahi ho saki", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun launchQrScanner() {
        val options = ScanOptions().apply {
            setPrompt("NSKA Student QR / ID Scan Karein")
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
