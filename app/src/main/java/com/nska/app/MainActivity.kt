package com.nska.app

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth

class MainActivity : AppCompatActivity() {

    private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }

    private var ivDashboardLogo: ImageView? = null
    private var tvDashboardAcademyName: TextView? = null
    private var btnLogout: Button? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val currentUser = auth.currentUser
        if (currentUser == null) {
            Toast.makeText(this, "Please sign in to access your academy.", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        setContentView(R.layout.activity_main)

        DataHelper.ensureCurrentOwner()

        ivDashboardLogo = findViewById(R.id.ivDashboardLogo)
        tvDashboardAcademyName = findViewById(R.id.tvDashboardAcademyName)
        btnLogout = findViewById(R.id.btnLogout)

        loadAcademyHeader()
        wireModuleButtons()

        btnLogout?.setOnClickListener {
            auth.signOut()
            Toast.makeText(this, "Signed out.", Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    override fun onResume() {
        super.onResume()
        if (auth.currentUser != null) {
            DataHelper.ensureCurrentOwner()
            loadAcademyHeader()
        }
    }

    private fun loadAcademyHeader() {
        StudentRepository.fetchAcademyLogoBase64 { logoBase64, academyName ->
            if (isFinishing || isDestroyed) return@fetchAcademyLogoBase64

            if (academyName.isNotBlank()) {
                tvDashboardAcademyName?.text = academyName.uppercase()
            }

            val logoBitmap = StudentImageHelper.decodeBase64ToBitmap(logoBase64)
            if (logoBitmap != null) {
                ivDashboardLogo?.setImageBitmap(logoBitmap)
            } else {
                ivDashboardLogo?.setImageResource(android.R.drawable.sym_def_app_icon)
            }
        }
    }

    private fun wireModuleButtons() {
        // Academy Profile Setup (Logo & Name)
        bindLaunch(
            viewIds = listOf(R.id.btnAcademyProfile, R.id.btnProfile),
            targetClass = AcademyProfileActivity::class.java
        )

        // 1. Students List (Logo + Photo)
        bindLaunch(
            viewIds = listOf(R.id.btnStudentsList, R.id.btnStudents),
            targetClass = StudentsListActivity::class.java
        )

        // 2. Student QR ID Card
        bindLaunch(
            viewIds = listOf(R.id.btnStudentCard, R.id.btnQrIdCard, R.id.btnIdCard),
            targetClass = StudentCardActivity::class.java
        )

        // 3. QR Scanner & Auto Check-In
        bindLaunch(
            viewIds = listOf(R.id.btnQrScanner, R.id.btnScanner),
            targetClass = QRScannerActivity::class.java
        )

        // 4. Attendance
        bindLaunch(
            viewIds = listOf(R.id.btnAttendance),
            targetClass = AttendanceActivity::class.java
        )

        // 5. Fees Management
        bindLaunch(
            viewIds = listOf(R.id.btnFees, R.id.btnFee),
            targetClass = FeeActivity::class.java
        )

        // 6. Student Progress
        bindLaunch(
            viewIds = listOf(R.id.btnStudentProgress, R.id.btnProgress),
            targetClass = StudentProgressActivity::class.java
        )

        // 7. Academy Updates
        bindLaunch(
            viewIds = listOf(R.id.btnAcademyUpdates, R.id.btnUpdates),
            targetClass = AcademyUpdatesActivity::class.java
        )
    }

    private fun bindLaunch(viewIds: List<Int>, targetClass: Class<*>) {
        for (id in viewIds) {
            val view: View? = findViewById(id)
            if (view != null) {
                view.setOnClickListener {
                    startActivity(Intent(this, targetClass))
                }
                return
            }
        }
    }
}
