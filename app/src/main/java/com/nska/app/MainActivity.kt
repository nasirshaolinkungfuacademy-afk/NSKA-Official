package com.nska.app

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.nska.app.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private var auth: FirebaseAuth? = null
    private var db: FirebaseFirestore? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            binding = ActivityMainBinding.inflate(layoutInflater)
            setContentView(binding.root)
        } catch (e: Exception) {
            Toast.makeText(this, "Dashboard layout error: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
            finish()
            return
        }

        try {
            auth = FirebaseAuth.getInstance()
            db = FirebaseFirestore.getInstance()
        } catch (e: Exception) {
            Toast.makeText(this, "Firebase error: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
        }

        try {
            DataHelper.ensureCurrentOwner()
        } catch (e: Exception) {
            Toast.makeText(this, "Data init warning: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
        }

        val currentUser = auth?.currentUser
        val displayName = currentUser?.displayName?.takeIf { it.isNotBlank() }
            ?: currentUser?.email
            ?: "Academy Member"
        binding.tvWelcomeUser.text = "Welcome, $displayName"

        val cachedAcademy = getCachedAcademyName()
        if (cachedAcademy.isNotEmpty()) {
            binding.tvAcademyName.text = cachedAcademy
        } else {
            binding.tvAcademyName.text = "Universal Warrior Academy"
        }

        currentUser?.uid?.let { uid ->
            refreshAcademyNameFromFirestore(uid)
        }

        binding.btnAdd.setOnClickListener {
            openActivity(AddStudentActivity::class.java)
        }

        binding.btnView.setOnClickListener {
            openActivity(ViewStudentsActivity::class.java)
        }

        binding.btnFee.setOnClickListener {
            openActivity(FeeActivity::class.java)
        }

        binding.btnAttendance.setOnClickListener {
            openActivity(AttendanceActivity::class.java)
        }

        binding.btnEquipment.setOnClickListener {
            openActivity(EquipmentActivity::class.java)
        }

        binding.btnStudentCard.setOnClickListener {
            openActivity(StudentCardActivity::class.java)
        }

        binding.btnQrScanner.setOnClickListener {
            openActivity(QRScannerActivity::class.java)
        }

        binding.btnLogout.setOnClickListener {
            clearCachedAcademySession()
            try {
                DataHelper.resetOwnerTracking()
            } catch (_: Exception) {
            }
            auth?.signOut()
            try {
                val intent = Intent(this, LoginActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                }
                startActivity(intent)
                finish()
            } catch (e: Exception) {
                Toast.makeText(this, "Unable to return to login screen", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onStart() {
        super.onStart()
        val firebaseAuth = auth ?: run {
            try {
                FirebaseAuth.getInstance().also { auth = it }
            } catch (_: Exception) {
                null
            }
        }

        if (firebaseAuth?.currentUser == null) {
            try {
                DataHelper.resetOwnerTracking()
            } catch (_: Exception) {
            }
            try {
                startActivity(Intent(this, LoginActivity::class.java))
                finish()
            } catch (_: Exception) {
            }
        } else {
            try {
                DataHelper.ensureCurrentOwner()
            } catch (_: Exception) {
            }
        }
    }

    private fun refreshAcademyNameFromFirestore(uid: String) {
        val firestore = db ?: return
        firestore.collection("users")
            .document(uid)
            .get()
            .addOnSuccessListener { doc ->
                if (isFinishing || isDestroyed) return@addOnSuccessListener
                val nameFromUsers = doc.getString("academyName")?.trim().orEmpty()
                if (nameFromUsers.isNotEmpty()) {
                    cacheAcademyName(nameFromUsers)
                    binding.tvAcademyName.text = nameFromUsers
                } else {
                    firestore.collection("academies")
                        .document(uid)
                        .get()
                        .addOnSuccessListener { academyDoc ->
                            if (isFinishing || isDestroyed) return@addOnSuccessListener
                            val nameFromAcademies = academyDoc.getString("academyName")?.trim().orEmpty()
                            if (nameFromAcademies.isNotEmpty()) {
                                cacheAcademyName(nameFromAcademies)
                                binding.tvAcademyName.text = nameFromAcademies
                            }
                        }
                }
            }
    }

    private fun getCachedAcademyName(): String {
        return getSharedPreferences("academy_prefs", Context.MODE_PRIVATE)
            .getString("academy_name", "")
            ?.trim()
            .orEmpty()
    }

    private fun cacheAcademyName(academyName: String) {
        getSharedPreferences("academy_prefs", Context.MODE_PRIVATE)
            .edit()
            .putString("academy_name", academyName)
            .apply()
    }

    private fun clearCachedAcademySession() {
        getSharedPreferences("academy_prefs", Context.MODE_PRIVATE)
            .edit()
            .remove("academy_name")
            .remove("academy_id")
            .apply()
    }

    private fun openActivity(targetClass: Class<*>) {
        try {
            startActivity(Intent(this, targetClass))
        } catch (e: Exception) {
            Toast.makeText(this, "Unable to open screen", Toast.LENGTH_SHORT).show()
        }
    }
}
