package com.nska.app

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth

class StudentDashboardActivity : AppCompatActivity() {

    private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }

    private var tvStudentAcademyName: TextView? = null
    private var tvStudentName: TextView? = null
    private var tvStudentId: TextView? = null
    private var tvStudentBelt: TextView? = null
    private var tvStudentStatus: TextView? = null
    private var tvStudentPhone: TextView? = null
    private var ivStudentQrPass: ImageView? = null
    private var ivStudentAvatar: ImageView? = null
    private var ivAcademyBadge: ImageView? = null
    private var btnViewFullCard: Button? = null
    private var btnSupportSettings: Button? = null
    private var btnStudentLogout: Button? = null

    private var activeStudentLookupKey: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val currentUser = auth.currentUser
        if (currentUser == null) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        val prefs = getSharedPreferences("academy_prefs", Context.MODE_PRIVATE)
        val cachedRole = UserRole.fromValue(prefs.getString("user_role", null))
        if (cachedRole != UserRole.STUDENT) {
            RoleRouter.routeUser(this, currentUser.uid)
            finish()
            return
        }

        val layoutRes = resources.getIdentifier("activity_student_dashboard", "layout", packageName)
        if (layoutRes != 0) {
            setContentView(layoutRes)
        } else {
            setContentView(R.layout.activity_student_card)
        }

        bindViews()

        activeStudentLookupKey = (
            intent.getStringExtra("STUDENT_ID")
                ?: prefs.getString("student_id", "")
                ?: currentUser.uid
            ).trim()

        btnViewFullCard?.setOnClickListener {
            startActivity(Intent(this, StudentCardActivity::class.java).apply {
                putExtra("STUDENT_NAME", activeStudentLookupKey)
            })
        }

        btnSupportSettings?.setOnClickListener {
            startActivity(Intent(this, SupportSettingsActivity::class.java))
        }

        btnStudentLogout?.setOnClickListener {
            auth.signOut()
            prefs.edit().clear().apply()
            Toast.makeText(this, "Signed out.", Toast.LENGTH_SHORT).show()
            startActivity(Intent(this, LoginActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            })
            finish()
        }

        loadStudentDashboard(activeStudentLookupKey)
    }

    override fun onResume() {
        super.onResume()
        if (auth.currentUser != null && activeStudentLookupKey.isNotBlank()) {
            loadStudentDashboard(activeStudentLookupKey)
        }
    }

    private fun bindViews() {
        tvStudentAcademyName = findOptionalTextView("tvStudentAcademyName", "tvCardAcademyName")
        tvStudentName = findOptionalTextView("tvStudentName", "tvCardStudentName")
        tvStudentId = findOptionalTextView("tvStudentId", "tvCardStudentId")
        tvStudentBelt = findOptionalTextView("tvStudentBelt", "tvCardBeltRank")
        tvStudentStatus = findOptionalTextView("tvStudentStatus", "tvCardStatus")
        tvStudentPhone = findOptionalTextView("tvStudentPhone", "tvCardPhone")

        ivStudentQrPass = findOptionalImageView("ivStudentQrPass", "ivStudentQr")
        ivStudentAvatar = findOptionalImageView("ivStudentAvatar", "ivCardStudentPhoto")
        ivAcademyBadge = findOptionalImageView("ivAcademyBadge", "ivCardAcademyLogo")

        btnViewFullCard = findOptionalButton("btnViewFullCard", "btnGenerateCard")
        btnSupportSettings = findOptionalButton("btnSupportSettings", "btnSupport", "btnSettings")
        btnStudentLogout = findOptionalButton("btnStudentLogout", "btnLogout")
    }

    private fun loadStudentDashboard(lookupKey: String) {
        if (lookupKey.isBlank()) {
            Toast.makeText(this, "Student profile ID is missing.", Toast.LENGTH_SHORT).show()
            return
        }

        QrIdCardRepository.findStudentForCard(
            queryText = lookupKey,
            onResult = { card: StudentIdCardData ->
                if (isFinishing || isDestroyed) return@findStudentForCard

                val resolvedId = card.studentId.takeIf { it.isNotBlank() } ?: lookupKey
                activeStudentLookupKey = resolvedId

                tvStudentAcademyName?.text = card.academyName.uppercase()
                tvStudentName?.text = card.studentName.ifBlank { "Student" }
                tvStudentId?.text = "ID: $resolvedId"
                tvStudentBelt?.text = card.beltRank
                tvStudentStatus?.text = "${card.status.uppercase()} MEMBER"
                tvStudentPhone?.text = if (card.phone.isNotBlank()) {
                    "Phone: ${card.phone}"
                } else {
                    "Phone: --"
                }

                val payload = card.toQrPayload().trim().ifEmpty { resolvedId }
                val qrBitmap = QrCodeGenerator.generateQrBitmap(payload, 480)
                if (qrBitmap != null) {
                    ivStudentQrPass?.setImageBitmap(qrBitmap)
                    ivStudentQrPass?.visibility = View.VISIBLE
                } else {
                    ivStudentQrPass?.setImageDrawable(null)
                    ivStudentQrPass?.visibility = View.GONE
                    Toast.makeText(this, "Unable to generate QR pass.", Toast.LENGTH_SHORT).show()
                }

                StudentImageHelper.decodeBase64ToBitmap(card.photoBase64)?.let { photo ->
                    ivStudentAvatar?.setImageBitmap(photo)
                }

                StudentImageHelper.decodeBase64ToBitmap(card.academyLogoBase64)?.let { logo ->
                    ivAcademyBadge?.setImageBitmap(logo)
                }
            },
            onError = { err: Any? ->
                if (isFinishing || isDestroyed) return@findStudentForCard
                val message = err?.toString()?.takeIf { it.isNotBlank() }
                    ?: "Unable to load student record."
                Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
            }
        )
    }

    private fun findOptionalTextView(vararg names: String): TextView? {
        for (name in names) {
            val id = resources.getIdentifier(name, "id", packageName)
            if (id != 0) return findViewById(id)
        }
        return null
    }

    private fun findOptionalImageView(vararg names: String): ImageView? {
        for (name in names) {
            val id = resources.getIdentifier(name, "id", packageName)
            if (id != 0) return findViewById(id)
        }
        return null
    }

    private fun findOptionalButton(vararg names: String): Button? {
        for (name in names) {
            val id = resources.getIdentifier(name, "id", packageName)
            if (id != 0) return findViewById(id)
        }
        return null
    }
}
