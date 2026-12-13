package com.nska.app

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.nska.app.databinding.ActivityAcademyDashboardBinding
import java.text.NumberFormat
import java.util.Locale

class AcademyDashboardActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAcademyDashboardBinding
    private val auth by lazy { FirebaseAuth.getInstance() }
    private val firestore by lazy { FirebaseFirestore.getInstance() }

    private var academyId: String = ""

    private fun findViewByName(idName: String): View? {
        val id = resources.getIdentifier(idName, "id", packageName)
        return if (id != 0) binding.root.findViewById(id) else null
    }

    private fun firstAvailableView(vararg idNames: String): View? {
        for (name in idNames) {
            val view = findViewByName(name)
            if (view != null) return view
        }
        return null
    }

    private fun findViewByText(root: View, textToMatch: String): View? {
        if (root is TextView) {
            val current = root.text?.toString()?.trim().orEmpty()
            if (current.equals(textToMatch, ignoreCase = true)) {
                return root
            }
        }
        if (root is ViewGroup) {
            for (i in 0 until root.childCount) {
                val found = findViewByText(root.getChildAt(i), textToMatch)
                if (found != null) return found
            }
        }
        return null
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityAcademyDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val prefs = getSharedPreferences("academy_prefs", Context.MODE_PRIVATE)
        academyId = intent.getStringExtra("EXTRA_USER_UID")
            ?.trim()
            .orEmpty()
            .ifEmpty { prefs.getString("academy_id", "").orEmpty().trim() }
            .ifEmpty { auth.currentUser?.uid.orEmpty() }

        if (academyId.isNotEmpty()) {
            prefs.edit().putString("academy_id", academyId).apply()
        }

        val cachedName = prefs.getString("academy_name", "").orEmpty().trim()
        if (cachedName.isNotEmpty()) {
            applyAcademyTitle(cachedName)
        }

        setupNavigation()
        loadAcademyOverview()
    }

    override fun onResume() {
        super.onResume()
        loadAcademyOverview()
    }

    private fun safeStartActivity(targetClass: Class<*>, errorMessage: String) {
        try {
            val intent = Intent(this, targetClass).apply {
                if (academyId.isNotEmpty()) {
                    putExtra("EXTRA_USER_UID", academyId)
                    putExtra("academy_id", academyId)
                }
            }
            startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(this, errorMessage, Toast.LENGTH_SHORT).show()
        }
    }

    private fun setupNavigation() {
        val branchView = firstAvailableView("tvBranchBadge", "btnWarriorHq", "tvWarriorHq")
        branchView?.setOnClickListener {
            safeStartActivity(MainActivity::class.java, "Unable to open HQ screen")
        }

        val kungFuCard = firstAvailableView("cardKungFu", "btnKungFu")
            ?: findViewByText(binding.root, "KUNG FU")
        kungFuCard?.setOnClickListener {
            safeStartActivity(StudentDirectoryActivity::class.java, "Unable to open Kung Fu / Students")
        }

        val sandaCard = firstAvailableView("cardSanda", "btnSanda")
            ?: findViewByText(binding.root, "SANDA")
        sandaCard?.setOnClickListener {
            safeStartActivity(MarkAttendanceActivity::class.java, "Unable to open Sanda / Attendance")
        }

        val studentsCard = firstAvailableView("cardStudents", "cardStudentsId", "btnStudentsList", "btnStudents")
            ?: findViewByText(binding.root, "STUDENTS & ID")
        studentsCard?.setOnClickListener {
            safeStartActivity(StudentDirectoryActivity::class.java, "Unable to open Students Directory")
        }

        val addStudentBtn = firstAvailableView("btnAddStudent", "fabAddStudent", "cardAddStudent")
            ?: findViewByText(binding.root, "ADD STUDENT")
        addStudentBtn?.setOnClickListener {
            safeStartActivity(AddStudentActivity::class.java, "Unable to open Add Student")
        }

        val feesCard = firstAvailableView("cardFeesAndQr", "cardFees", "btnFees")
            ?: findViewByText(binding.root, "FEES & QR SCAN")
        feesCard?.setOnClickListener {
            safeStartActivity(FeeCollectionActivity::class.java, "Unable to open Fees & QR Scan")
        }

        val attendanceCard = firstAvailableView("cardAttendanceAction", "cardAttendance", "btnMarkAttendance", "btnOpenAttendance")
            ?: findViewByText(binding.root, "MARK DAILY ATTENDANCE")
        attendanceCard?.setOnClickListener {
            safeStartActivity(MarkAttendanceActivity::class.java, "Unable to open Daily Attendance")
        }
    }

    private fun applyAcademyTitle(name: String) {
        val titleView = firstAvailableView("tvDashboardTitle", "tvAcademyName", "tvHeaderAcademyName") as? TextView
        titleView?.text = name
    }

    private fun loadAcademyOverview() {
        if (academyId.isEmpty()) return

        firestore.collection("academies")
            .document(academyId)
            .get()
            .addOnSuccessListener { doc ->
                if (isFinishing || isDestroyed) return@addOnSuccessListener
                if (doc.exists()) {
                    val name = doc.getString("academyName")?.trim().orEmpty()
                    if (name.isNotBlank()) {
                        applyAcademyTitle(name)
                        getSharedPreferences("academy_prefs", Context.MODE_PRIVATE)
                            .edit()
                            .putString("academy_name", name)
                            .apply()
                    }
                }
            }

        firestore.collection("academies")
            .document(academyId)
            .collection("students")
            .get()
            .addOnSuccessListener { snap ->
                if (isFinishing || isDestroyed) return@addOnSuccessListener
                val countView = firstAvailableView("tvStatActiveStudents", "tvWarriorsCount") as? TextView
                countView?.text = snap.size().toString()
            }

        firestore.collection("academies")
            .document(academyId)
            .collection("fee_transactions")
            .get()
            .addOnSuccessListener { snap ->
                if (isFinishing || isDestroyed) return@addOnSuccessListener
                var dues = 0.0
                for (doc in snap.documents) {
                    dues += doc.getDouble("dueAmountPkr") ?: 0.0
                }
                val duesView = firstAvailableView("tvStatPendingDues", "tvFeeDue") as? TextView
                duesView?.text = formatPkr(dues)
            }
    }

    private fun formatPkr(amount: Double): String {
        val formatted = NumberFormat.getNumberInstance(Locale.US)
            .format(amount.toLong())
        return "PKR $formatted"
    }
}
