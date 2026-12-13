package com.nska.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.util.Base64
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.nska.app.R
import java.io.ByteArrayOutputStream

class AcademyProfileActivity : AppCompatActivity() {

    private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }
    private val firestore: FirebaseFirestore by lazy { FirebaseFirestore.getInstance() }

    private lateinit var ivAcademyLogoPreview: ImageView
    private lateinit var btnPickAcademyLogo: Button
    private lateinit var etAcademyName: EditText
    private lateinit var etAcademyLocation: EditText
    private lateinit var btnSaveAcademyProfile: Button

    private var currentLogoBase64: String = ""

    private val pickLogoLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri == null || isFinishing || isDestroyed) return@registerForActivityResult
        val encoded = encodeUriToBase64(uri)
        if (encoded != null) {
            currentLogoBase64 = encoded
            val bitmap = StudentImageHelper.decodeBase64ToBitmap(encoded)
            if (bitmap != null) {
                ivAcademyLogoPreview.setImageBitmap(bitmap)
            }
        } else {
            Toast.makeText(this, "Could not load selected logo image.", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (auth.currentUser?.uid == null) {
            Toast.makeText(this, "Session expired. Please sign in again.", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        setContentView(R.layout.activity_academy_profile)

        ivAcademyLogoPreview = findViewById(R.id.ivAcademyLogoPreview)
        btnPickAcademyLogo = findViewById(R.id.btnPickAcademyLogo)
        etAcademyName = findViewById(R.id.etAcademyName)
        etAcademyLocation = findViewById(R.id.etAcademyLocation)
        btnSaveAcademyProfile = findViewById(R.id.btnSaveAcademyProfile)

        btnPickAcademyLogo.setOnClickListener {
            pickLogoLauncher.launch("image/*")
        }

        btnSaveAcademyProfile.setOnClickListener {
            saveAcademyProfile()
        }

        loadExistingProfile()
    }

    private fun loadExistingProfile() {
        val uid = auth.currentUser?.uid ?: return

        val prefs = getSharedPreferences("academy_prefs", Context.MODE_PRIVATE)
        val cachedName = prefs.getString("academy_name", "").orEmpty()
        val cachedLocation = prefs.getString("academy_location", "").orEmpty()
        if (cachedName.isNotBlank() && etAcademyName.text.isNullOrBlank()) {
            etAcademyName.setText(cachedName)
        }
        if (cachedLocation.isNotBlank() && etAcademyLocation.text.isNullOrBlank()) {
            etAcademyLocation.setText(cachedLocation)
        }

        firestore.collection("academies")
            .document(uid)
            .get()
            .addOnSuccessListener { doc ->
                if (isFinishing || isDestroyed || !doc.exists()) return@addOnSuccessListener

                val name = doc.getString("name")
                    ?: doc.getString("academyName")
                    ?: ""
                val location = doc.getString("location") ?: ""
                val logo = doc.getString("logoBase64")
                    ?: doc.getString("academyLogoBase64")
                    ?: ""

                if (name.isNotBlank()) {
                    etAcademyName.setText(name)
                }
                if (location.isNotBlank()) {
                    etAcademyLocation.setText(location)
                }
                if (logo.isNotBlank()) {
                    currentLogoBase64 = logo
                    StudentImageHelper.decodeBase64ToBitmap(logo)?.let { bmp ->
                        ivAcademyLogoPreview.setImageBitmap(bmp)
                    }
                }
            }
            .addOnFailureListener {
                // Keep cached local values if offline
            }
    }

    private fun saveAcademyProfile() {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            Toast.makeText(this, "Session expired. Please sign in again.", Toast.LENGTH_SHORT).show()
            return
        }

        val academyName = etAcademyName.text?.toString()?.trim().orEmpty()
        val location = etAcademyLocation.text?.toString()?.trim().orEmpty()

        etAcademyName.error = null
        if (academyName.isEmpty()) {
            etAcademyName.error = "Please enter academy name"
            etAcademyName.requestFocus()
            return
        }

        btnSaveAcademyProfile.isEnabled = false

        val profileMap = hashMapOf<String, Any>(
            "ownerUid" to uid,
            "academyId" to uid,
            "name" to academyName,
            "academyName" to academyName,
            "location" to location,
            "logoBase64" to currentLogoBase64,
            "academyLogoBase64" to currentLogoBase64,
            "updatedAt" to FieldValue.serverTimestamp()
        )

        getSharedPreferences("academy_prefs", Context.MODE_PRIVATE)
            .edit()
            .putString("academy_name", academyName)
            .putString("academy_location", location)
            .apply()

        firestore.collection("academies")
            .document(uid)
            .set(profileMap, SetOptions.merge())
            .addOnSuccessListener {
                if (isFinishing || isDestroyed) return@addOnSuccessListener
                btnSaveAcademyProfile.isEnabled = true
                Toast.makeText(this, "Academy profile saved.", Toast.LENGTH_SHORT).show()
                finish()
            }
            .addOnFailureListener { e ->
                if (isFinishing || isDestroyed) return@addOnFailureListener
                btnSaveAcademyProfile.isEnabled = true
                Toast.makeText(
                    this,
                    "Failed to save profile: ${e.localizedMessage ?: "Network error"}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }

    private fun encodeUriToBase64(uri: Uri): String? {
        return try {
            contentResolver.openInputStream(uri)?.use { inputStream ->
                val originalBitmap = BitmapFactory.decodeStream(inputStream) ?: return null
                val scaledBitmap = scaleDownBitmap(originalBitmap, 512)
                val outputStream = ByteArrayOutputStream()
                scaledBitmap.compress(Bitmap.CompressFormat.JPEG, 80, outputStream)
                Base64.encodeToString(outputStream.toByteArray(), Base64.NO_WRAP)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun scaleDownBitmap(bitmap: Bitmap, maxDimension: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        if (width <= maxDimension && height <= maxDimension) return bitmap

        val ratio = width.toFloat() / height.toFloat()
        val targetWidth: Int
        val targetHeight: Int
        if (ratio > 1f) {
            targetWidth = maxDimension
            targetHeight = (maxDimension / ratio).toInt().coerceAtLeast(1)
        } else {
            targetHeight = maxDimension
            targetWidth = (maxDimension * ratio).toInt().coerceAtLeast(1)
        }
        return Bitmap.createScaledBitmap(bitmap, targetWidth, targetHeight, true)
    }
}
