package com.nska.app

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class QRScannerActivity : AppCompatActivity() {

    private lateinit var etQrPayload: EditText
    private lateinit var btnOpenCameraScanner: Button
    private lateinit var btnVerifyQr: Button
    private lateinit var cardVerifiedStudent: View
    private lateinit var ivVerifiedPhoto: ImageView
    private lateinit var tvVerifiedName: TextView
    private lateinit var tvVerifiedBelt: TextView
    private lateinit var tvVerifiedStatus: TextView
    private lateinit var tvScanWarning: TextView
    private lateinit var btnMarkPresentQr: Button

    private var currentVerifiedStudent: VerifiedQrStudent? = null

    private val externalScannerLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            val scannedText = result.data?.getStringExtra("SCAN_RESULT")
                ?: result.data?.getStringExtra("QR_RESULT")
                ?: ""
            if (scannedText.isNotBlank()) {
                etQrPayload.setText(scannedText)
                verifyQrCode(scannedText)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_qr_scanner)

        etQrPayload = findViewById(R.id.etQrPayload)
        btnOpenCameraScanner = findViewById(R.id.btnOpenCameraScanner)
        btnVerifyQr = findViewById(R.id.btnVerifyQr)
        cardVerifiedStudent = findViewById(R.id.cardVerifiedStudent)
        ivVerifiedPhoto = findViewById(R.id.ivVerifiedPhoto)
        tvVerifiedName = findViewById(R.id.tvVerifiedName)
        tvVerifiedBelt = findViewById(R.id.tvVerifiedBelt)
        tvVerifiedStatus = findViewById(R.id.tvVerifiedStatus)
        tvScanWarning = findViewById(R.id.tvScanWarning)
        btnMarkPresentQr = findViewById(R.id.btnMarkPresentQr)

        btnOpenCameraScanner.setOnClickListener {
            launchExternalScanIntent()
        }

        btnVerifyQr.setOnClickListener {
            verifyQrCode(etQrPayload.text.toString())
        }

        btnMarkPresentQr.setOnClickListener {
            markVerifiedStudentPresent()
        }
    }

    private fun launchExternalScanIntent() {
        val scanIntent = Intent("com.google.zxing.client.android.SCAN").apply {
            putExtra("SCAN_MODE", "QR_CODE_MODE")
        }
        if (scanIntent.resolveActivity(packageManager) != null) {
            externalScannerLauncher.launch(scanIntent)
        } else {
            Toast.makeText(
                this,
                "Paste or enter QR code payload below to verify.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun verifyQrCode(rawText: String) {
        val clean = rawText.trim()
        if (clean.isEmpty()) {
            Toast.makeText(this, "Enter or scan a QR code first.", Toast.LENGTH_SHORT).show()
            return
        }

        btnVerifyQr.isEnabled = false
        QrScannerRepository.verifyStudentPass(
            rawQrText = clean,
            onVerified = { student, warning ->
                btnVerifyQr.isEnabled = true
                currentVerifiedStudent = student
                cardVerifiedStudent.visibility = View.VISIBLE

                tvVerifiedName.text = student.studentName
                tvVerifiedBelt.text = student.beltRank
                tvVerifiedStatus.text = "VERIFIED • ${student.status.uppercase()}"

                val bitmap = StudentImageHelper.decodeBase64ToBitmap(student.photoBase64)
                if (bitmap != null) {
                    ivVerifiedPhoto.setImageBitmap(bitmap)
                } else {
                    ivVerifiedPhoto.setImageResource(android.R.drawable.ic_menu_myplaces)
                }

                if (!warning.isNullOrBlank()) {
                    tvScanWarning.text = warning
                    tvScanWarning.visibility = View.VISIBLE
                } else {
                    tvScanWarning.visibility = View.GONE
                }
            },
            onError = { err ->
                btnVerifyQr.isEnabled = true
                currentVerifiedStudent = null
                cardVerifiedStudent.visibility = View.GONE
                Toast.makeText(this, err, Toast.LENGTH_SHORT).show()
            }
        )
    }

    private fun markVerifiedStudentPresent() {
        val student = currentVerifiedStudent ?: return
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())

        btnMarkPresentQr.isEnabled = false
        QrScannerRepository.markPresentFromQr(
            student = student,
            date = today,
            onSuccess = { _ ->
                btnMarkPresentQr.isEnabled = true
                Toast.makeText(
                    this,
                    "${student.studentName} marked PRESENT ($today)",
                    Toast.LENGTH_SHORT
                ).show()
            },
            onError = { err ->
                btnMarkPresentQr.isEnabled = true
                Toast.makeText(this, err, Toast.LENGTH_SHORT).show()
            }
        )
    }
}
