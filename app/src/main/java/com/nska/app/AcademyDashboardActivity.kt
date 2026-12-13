package com.nska.app.ui

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.nska.app.MarkAttendanceActivity
import com.nska.app.databinding.ActivityAcademyDashboardBinding
import java.text.NumberFormat
import java.util.Locale

class AcademyDashboardActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAcademyDashboardBinding
    private val auth by lazy { FirebaseAuth.getInstance() }
    private val firestore by lazy { FirebaseFirestore.getInstance() }

    private var academyId: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAcademyDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)

        academyId = intent.getStringExtra("EXTRA_USER_UID")
            ?: auth.currentUser?.uid.orEmpty()

        setupNavigation()
        loadAcademyOverview()
    }

    override fun onResume() {
        super.onResume()
        loadAcademyOverview()
    }

    private fun setupNavigation() {
        binding.tvBranchBadge.setOnClickListener {
            startActivity(Intent(this, AcademySettingsActivity::class.java))
        }

        binding.cardKungFu.setOnClickListener {
            startActivity(Intent(this, StudentDirectoryActivity::class.java))
        }

        binding.cardSanda.setOnClickListener {
            startActivity(Intent(this, MarkAttendanceActivity::class.java))
        }

        binding.cardStudents.setOnClickListener {
            startActivity(Intent(this, StudentDirectoryActivity::class.java))
        }

        binding.cardFeesAndQr.setOnClickListener {
            startActivity(Intent(this, FeeCollectionActivity::class.java))
        }

        binding.cardAttendanceAction.setOnClickListener {
            startActivity(Intent(this, MarkAttendanceActivity::class.java))
        }
    }

    private fun loadAcademyOverview() {
        if (academyId.isEmpty()) return

        firestore.collection("academies").document(academyId)
            .get()
            .addOnSuccessListener { doc ->
                if (doc.exists()) {
                    val name = doc.getString("academyName").orEmpty()
                    if (name.isNotBlank()) {
                        binding.tvDashboardTitle.text = name
                    }
                }
            }

        firestore.collection("academies").document(academyId)
            .collection("students")
            .get()
            .addOnSuccessListener { snap ->
                binding.tvStatActiveStudents.text = snap.size().toString()
            }

        firestore.collection("academies").document(academyId)
            .collection("fee_transactions")
            .get()
            .addOnSuccessListener { snap ->
                var dues = 0.0
                for (doc in snap.documents) {
                    dues += doc.getDouble("dueAmountPkr") ?: 0.0
                }
                binding.tvStatPendingDues.text = formatPkr(dues)
            }
    }

    private fun formatPkr(amount: Double): String {
        val formatted = NumberFormat.getNumberInstance(Locale.US).format(amount.toLong())
        return "PKR $formatted"
    }
}
