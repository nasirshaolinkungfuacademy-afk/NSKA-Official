package com.nska.app

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class StudentCardActivity : AppCompatActivity() {

    private lateinit var etSearchStudent: EditText
    private lateinit var btnGenerateCard: Button
    private lateinit var cardStudentPreview: View
    private lateinit var tvCardAcademyName: TextView
    private lateinit var tvCardStudentName: TextView
    private lateinit var tvCardBeltRank: TextView
    private lateinit var tvCardPhone: TextView
    private lateinit var tvCardStatus: TextView

    private var tvCardStudentId: TextView? = null
    private var ivStudentQr: ImageView? = null
    private var ivCardStudentPhoto: ImageView? = null
    private var ivCardAcademyLogo: ImageView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_student_card)

        etSearchStudent = findViewById(R.id.etSearchStudent)
        btnGenerateCard = findViewById(R.id.btnGenerateCard)
        cardStudentPreview = findViewById(R.id.cardStudentPreview)
        tvCardAcademyName = findViewById(R.id.tvCardAcademyName)
        tvCardStudentName = findViewById(R.id.tvCardStudentName)
        tvCardBeltRank = findViewById(R.id.tvCardBeltRank)
        tvCardPhone = findViewById(R.id.tvCardPhone)
        tvCardStatus = findViewById(R.id.tvCardStatus)

        // Optional: agar layout mein tvCardStudentId maujood ho to bind ho jayega
        val idRes = resources.getIdentifier("tvCardStudentId", "id", packageName)
        if (idRes != 0) {
            tvCardStudentId = findViewById(idRes)
        }

        ivStudentQr = findViewById(R.id.ivStudentQr)
        ivCardStudentPhoto = findViewById(R.id.ivCardStudentPhoto)
        ivCardAcademyLogo = findViewById(R.id.ivCardAcademyLogo)

        intent.getStringExtra("STUDENT_NAME")?.let {
            if (it.isNotBlank()) {
                etSearchStudent.setText(it)
                loadCard()
            }
        }

        btnGenerateCard.setOnClickListener { loadCard() }
    }

    private fun loadCard() {
        val query = etSearchStudent.text.toString().trim()
        if (query.isEmpty()) {
            Toast.makeText(this, "Enter student name or ID.", Toast.LENGTH_SHORT).show()
            return
        }

        btnGenerateCard.isEnabled = false
        QrIdCardRepository.findStudentForCard(
            queryText = query,
            onResult = { card: StudentIdCardData ->
                if (isFinishing || isDestroyed) return@findStudentForCard

                btnGenerateCard.isEnabled = true
                cardStudentPreview.visibility = View.VISIBLE

                tvCardAcademyName.text = card.academyName.uppercase()
                tvCardStudentName.text = card.studentName
                tvCardBeltRank.text = card.beltRank
                tvCardPhone.text = if (card.phone.isNotBlank()) {
                    "Phone: ${card.phone}"
                } else {
                    "Phone: --"
                }
                tvCardStatus.text = "${card.status.uppercase()} MEMBER"

                val studentIdText = card.studentId.takeIf { it.isNotBlank() } ?: query
                tvCardStudentId?.text = "ID: $studentIdText"

                val qrPayload = card.toQrPayload().trim().ifEmpty { studentIdText }
                val qrBitmap = QrCodeGenerator.generateQrBitmap(qrPayload, 480)
                if (qrBitmap != null) {
                    ivStudentQr?.setImageBitmap(qrBitmap)
                    ivStudentQr?.visibility = View.VISIBLE
                } else {
                    ivStudentQr?.setImageDrawable(null)
                    ivStudentQr?.visibility = View.GONE
                    Toast.makeText(this, "QR code generate nahi ho saka.", Toast.LENGTH_SHORT).show()
                }

                val photoBitmap = StudentImageHelper.decodeBase64ToBitmap(card.photoBase64)
                if (photoBitmap != null) {
                    ivCardStudentPhoto?.setImageBitmap(photoBitmap)
                }

                val logoBitmap = StudentImageHelper.decodeBase64ToBitmap(card.academyLogoBase64)
                if (logoBitmap != null) {
                    ivCardAcademyLogo?.setImageBitmap(logoBitmap)
                }
            },
            onError = { err: Any? ->
                if (isFinishing || isDestroyed) return@findStudentForCard

                btnGenerateCard.isEnabled = true
                val message = err?.toString()?.takeIf { it.isNotBlank() } ?: "Failed to load card."
                Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
            }
        )
    }
}
