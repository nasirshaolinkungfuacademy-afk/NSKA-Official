package com.nska.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.journeyapps.barcodescanner.CaptureActivity
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class QRScannerActivity : AppCompatActivity() {

    private val requestCameraPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
            if (isGranted) {
                launchQrScanner()
            } else {
                Toast.makeText(
                    this,
                    "Camera permission is required to scan QR codes.",
                    Toast.LENGTH_LONG
                ).show()
                finish()
            }
        }

    private val qrScanLauncher =
        registerForActivityResult(ScanContract()) { result ->
            val rawQr = result.contents?.trim().orEmpty()
            if (rawQr.isEmpty()) {
                Toast.makeText(this, "Scan cancelled.", Toast.LENGTH_SHORT).show()
                finish()
                return@registerForActivityResult
            }

            verifyAndMarkAttendance(rawQr)
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        checkCameraPermissionAndScan()
    }

    private fun checkCameraPermissionAndScan() {
        val hasPermission = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED

        if (hasPermission) {
            launchQrScanner()
        } else {
            requestCameraPermission.launch(Manifest.permission.CAMERA)
        }
    }

    private fun launchQrScanner() {
        try {
            val options = ScanOptions().apply {
                setDesiredBarcodeFormats(ScanOptions.QR_CODE)
                setPrompt("Scan Warrior QR Pass")
                setCameraId(0)
                setBeepEnabled(true)
                setOrientationLocked(true)
                setCaptureActivity(CaptureActivity::class.java)
            }
            qrScanLauncher.launch(options)
        } catch (e: Exception) {
            Toast.makeText(
                this,
                "Cannot open QR scanner: ${e.localizedMessage}",
                Toast.LENGTH_LONG
            ).show()
            finish()
        }
    }

    private fun verifyAndMarkAttendance(rawQrText: String) {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

        QrScannerRepository.verifyStudentPass(
            rawQrText = rawQrText,
            onVerified = { student, warning ->
                QrScannerRepository.markPresentFromQr(
                    student = student,
                    date = today,
                    onSuccess = { msg ->
                        val alertMessage = buildString {
                            append("Warrior: ${student.studentName}\n")
                            append("ID: ${student.studentId}\n")
                            append("Belt: ${student.beltRank}\n")
                            append("Date: $today")
                            if (!warning.isNullOrBlank()) {
                                append("\n\n$warning")
                            }
                        }

                        if (!isFinishing && !isDestroyed) {
                            AlertDialog.Builder(this)
                                .setTitle("Attendance Marked")
                                .setMessage(alertMessage)
                                .setPositiveButton("Scan Next") { _, _ -> launchQrScanner() }
                                .setNegativeButton("Done") { _, _ -> finish() }
                                .setCancelable(false)
                                .show()
                        } else {
                            Toast.makeText(this, msg.toString(), Toast.LENGTH_SHORT).show()
                        }
                    },
                    onError = { err ->
                        Toast.makeText(this, "Save error: $err", Toast.LENGTH_LONG).show()
                        finish()
                    }
                )
            },
            onError = { err ->
                Toast.makeText(this, err, Toast.LENGTH_LONG).show()
                finish()
            }
        )
    }
}
