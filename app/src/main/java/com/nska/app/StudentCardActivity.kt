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

    private var etSearchStudent: EditText? = null
    private var btnGenerateCard: Button? = null
    private var cardStudentPreview: View? = null
    private var tvCardAcademyName: TextView? = null
    private var tvCardStudentName: TextView? = null
    private var tvCardBeltRank: TextView? = null
    private var tvCardPhone: TextView? = null
    private var tvCardStatus: TextView? = null

    private var tvCardStudentId: TextView? = null
    private var ivStudentQr: ImageView? = null
    private var ivCardStudentPhoto: ImageView? = null
    private var ivCardAcademyLogo: ImageView? = null

    private fun findViewByName(idName: String): View? {
        val id = resources.getIdentifier(idName, "id", packageName)
        return if (id != 0) findViewById(id) else null
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layoutId = resources.getIdentifier("activity_student_card", "layout", packageName)
        if (layoutId != 0) {
            setContentView(layoutId)
        }

        etSearchStudent = findViewByName("etSearchStudent") as? EditText
        btnGenerateCard = findViewByName("btnGenerateCard") as? Button
        cardStudentPreview = findViewByName("cardStudentPreview")
        tvCardAcademyName = findViewByName("tvCardAcademyName") as? TextView
        tvCardStudentName = findViewByName("tvCardStudentName") as? TextView
        tvCardBeltRank = findViewByName("tvCardBeltRank") as? TextView
        tvCardPhone = findViewByName("tvCardPhone") as? TextView
        tvCardStatus = findViewByName("tvCardStatus") as? TextView

        tvCardStudentId = findViewByName("tvCardStudentId") as? TextView
        ivStudentQr = findViewByName("ivStudentQr") as? ImageView
        ivCardStudentPhoto = findViewByName("ivCardStudentPhoto") as? ImageView
        ivCardAcademyLogo = findViewByName("ivCardAcademyLogo") as? ImageView

        intent.getStringExtra("STUDENT_NAME")?.let {
            if (it.isNotBlank()) {
                etSearchStudent?.setText(it)
                loadCard()
            }
        }

        btnGenerateCard?.setOnClickListener { loadCard() }
    }

    private fun loadCard() {
        val query = etSearchStudent?.text?.toString()?.trim().orEmpty()
        if (query.isEmpty()) {
            Toast.makeText(this, "Enter student name or ID.", Toast.LENGTH_SHORT).show()
            return
        }

        btnGenerateCard?.isEnabled = false
        QrIdCardRepository.findStudentForCard(
            queryText = query,
            onResult = { card: StudentIdCardData ->
                if (isFinishing || isDestroyed) return@findStudentForCard

                btnGenerateCard?.isEnabled = true
                cardStudentPreview?.visibility = View.VISIBLE

                tvCardAcademyName?.text = card.academyName.uppercase()
                tvCardStudentName?.text = card.studentName
                tvCardBeltRank?.text = card.beltRank
                tvCardPhone?.text = if (card.phone.isNotBlank()) {
                    "Phone: ${card.phone}"
                } else {
                    "Phone: --"
                }
                tvCardStatus?.text = "${card.status.uppercase()} MEMBER"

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

                btnGenerateCard?.isEnabled = true
                val message = err?.toString()?.takeIf { it.isNotBlank() } ?: "Failed to load card."
                Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
            }
        )
    }
}
