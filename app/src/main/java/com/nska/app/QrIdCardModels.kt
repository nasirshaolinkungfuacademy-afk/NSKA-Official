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

class QrScannerActivity : AppCompatActivity() {

    private var etQrPayload: EditText? = null
    private var btnOpenCameraScanner: Button? = null
    private var btnVerifyQr: Button? = null
    private var cardVerifiedStudent: View? = null
    private var ivVerifiedPhoto: ImageView? = null
    private var tvVerifiedName: TextView? = null
    private var tvVerifiedBelt: TextView? = null
    private var tvVerifiedStatus: TextView? = null
    private var tvScanWarning: TextView? = null
    private var btnMarkPresentQr: Button? = null

    private var currentVerifiedStudent: VerifiedQrStudent? = null

    private fun findViewByName(idName: String): View? {
        val id = resources.getIdentifier(idName, "id", packageName)
        return if (id != 0) findViewById(id) else null
    }

    private val externalScannerLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            val scannedText = result.data?.getStringExtra("SCAN_RESULT")
                ?: result.data?.getStringExtra("QR_RESULT")
                ?: ""
            if (scannedText.isNotBlank()) {
                etQrPayload?.setText(scannedText)
                verifyQrCode(scannedText)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layoutId = resources.getIdentifier("activity_qr_scanner", "layout", packageName)
        if (layoutId != 0) {
            setContentView(layoutId)
        }

        etQrPayload = findViewByName("etQrPayload") as? EditText
        btnOpenCameraScanner = findViewByName("btnOpenCameraScanner") as? Button
        btnVerifyQr = findViewByName("btnVerifyQr") as? Button
        cardVerifiedStudent = findViewByName("cardVerifiedStudent")
        ivVerifiedPhoto = findViewByName("ivVerifiedPhoto") as? ImageView
        tvVerifiedName = findViewByName("tvVerifiedName") as? TextView
        tvVerifiedBelt = findViewByName("tvVerifiedBelt") as? TextView
        tvVerifiedStatus = findViewByName("tvVerifiedStatus") as? TextView
        tvScanWarning = findViewByName("tvScanWarning") as? TextView
        btnMarkPresentQr = findViewById(resources.getIdentifier("btnMarkPresentQr", "id", packageName)) as? Button

        btnOpenCameraScanner?.setOnClickListener {
            launchExternalScanIntent()
        }

        btnVerifyQr?.setOnClickListener {
            verifyQrCode(etQrPayload?.text?.toString().orEmpty())
        }

        btnMarkPresentQr?.setOnClickListener {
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

        btnVerifyQr?.isEnabled = false
        QrScannerRepository.verifyStudentPass(
            rawQrText = clean,
            onVerified = { student, warning ->
                if (isFinishing || isDestroyed) return@verifyStudentPass
                btnVerifyQr?.isEnabled = true
                currentVerifiedStudent = student
                cardVerifiedStudent?.visibility = View.VISIBLE

                tvVerifiedName?.text = student.studentName
                tvVerifiedBelt?.text = student.beltRank
                tvVerifiedStatus?.text = "VERIFIED • ${student.status.uppercase()}"

                val bitmap = StudentImageHelper.decodeBase64ToBitmap(student.photoBase64)
                if (bitmap != null) {
                    ivVerifiedPhoto?.setImageBitmap(bitmap)
                } else {
                    ivVerifiedPhoto?.setImageResource(android.R.drawable.ic_menu_myplaces)
                }

                if (!warning.isNullOrBlank()) {
                    tvScanWarning?.text = warning
                    tvScanWarning?.visibility = View.VISIBLE
                } else {
                    tvScanWarning?.visibility = View.GONE
                }
            },
            onError = { err ->
                if (isFinishing || isDestroyed) return@verifyStudentPass
                btnVerifyQr?.isEnabled = true
                currentVerifiedStudent = null
                cardVerifiedStudent?.visibility = View.GONE
                Toast.makeText(this, err, Toast.LENGTH_SHORT).show()
            }
        )
    }

    private fun markVerifiedStudentPresent() {
        val student = currentVerifiedStudent ?: return
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())

        btnMarkPresentQr?.isEnabled = false
        QrScannerRepository.markPresentFromQr(
            student = student,
            date = today,
            onSuccess = {
                if (isFinishing || isDestroyed) return@markPresentFromQr
                btnMarkPresentQr?.isEnabled = true
                Toast.makeText(
                    this,
                    "${student.studentName} marked PRESENT ($today)",
                    Toast.LENGTH_SHORT
                ).show()
            },
            onError = { err ->
                if (isFinishing || isDestroyed) return@markPresentFromQr
                btnMarkPresentQr?.isEnabled = true
                Toast.makeText(this, err, Toast.LENGTH_SHORT).show()
            }
        )
    }
}
