package com.nska.app.utils

import android.content.Context
import android.view.LayoutInflater
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import com.nska.app.R
import com.nska.app.models.Student

object QrCardHelper {

    fun showStudentQrCard(context: Context, student: Student) {
        val dialogView = LayoutInflater.from(context).inflate(R.layout.dialog_student_qr_card, null)

        val tvTitle = dialogView.findViewById<TextView>(R.id.tvCardAcademyTitle)
        val tvCode = dialogView.findViewById<TextView>(R.id.tvCardStudentCode)
        val tvName = dialogView.findViewById<TextView>(R.id.tvCardStudentName)
        val tvStyleBelt = dialogView.findViewById<TextView>(R.id.tvCardStyleBelt)
        val ivQr = dialogView.findViewById<ImageView>(R.id.ivStudentQr)

        tvTitle.text = "STUDENT ID CARD"
        tvCode.text = student.studentCode
        tvName.text = student.fullName.ifBlank { "Student" }

        val styleText = student.style.ifBlank { "Martial Arts" }
        val beltText = student.belt.ifBlank { "No Belt" }
        tvStyleBelt.text = "$styleText • $beltText"

        val qrBitmap = QrCodeHelper.generateQrBitmap(student.studentCode, 512)
        if (qrBitmap != null) {
            ivQr.setImageBitmap(qrBitmap)
        }

        AlertDialog.Builder(context)
            .setView(dialogView)
            .setPositiveButton("Close", null)
            .show()
    }
}
