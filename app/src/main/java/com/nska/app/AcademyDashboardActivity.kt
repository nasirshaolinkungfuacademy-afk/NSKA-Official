package com.nska.app

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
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
        findViewByName("tvBranchBadge")?.setOnClickListener {
            startActivity(Intent(this, AcademySettingsActivity::class.java))
        }

        findViewByName("cardKungFu")?.setOnClickListener {
            startActivity(Intent(this, StudentDirectoryActivity::class.java))
        }

        findViewByName("cardSanda")?.setOnClickListener {
            startActivity(Intent(this, MarkAttendanceActivity::class.java))
        }

        findViewByName("cardStudents")?.setOnClickListener {
            startActivity(Intent(this, StudentDirectoryActivity::class.java))
        }

        findViewByName("cardFeesAndQr")?.setOnClickListener {
            startActivity(Intent(this, FeeCollectionActivity::class.java))
        }

        findViewByName("cardAttendanceAction")?.setOnClickListener {
            startActivity(Intent(this, MarkAttendanceActivity::class.java))
        }
    }

    private fun loadAcademyOverview() {
        if (academyId.isEmpty()) return

        firestore.collection("academies")
            .document(academyId)
            .get()
            .addOnSuccessListener { doc ->
                if (isFinishing || isDestroyed) return@addOnSuccessListener
                if (doc.exists()) {
                    val name = doc.getString("academyName").orEmpty()
                    if (name.isNotBlank()) {
                        (findViewByName("tvDashboardTitle") as? TextView)?.text = name
                    }
                }
            }

        firestore.collection("academies")
            .document(academyId)
            .collection("students")
            .get()
            .addOnSuccessListener { snap ->
                if (isFinishing || isDestroyed) return@addOnSuccessListener
                (findViewByName("tvStatActiveStudents") as? TextView)?.text = snap.size().toString()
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
                (findViewByName("tvStatPendingDues") as? TextView)?.text = formatPkr(dues)
            }
    }

    private fun formatPkr(amount: Double): String {
        val formatted = NumberFormat.getNumberInstance(Locale.US)
            .format(amount.toLong())
        return "PKR $formatted"
    }
}
