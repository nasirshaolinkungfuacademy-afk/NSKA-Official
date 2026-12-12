package com.nska.app

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.util.Base64
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AddStudentActivity : AppCompatActivity() {

    private lateinit var dbHelper: DBHelper
    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    private lateinit var ivStudentPhoto: ImageView
    private lateinit var btnSelectPhoto: Button
    private lateinit var btnRemovePhoto: Button
    private lateinit var etStudentId: EditText
    private lateinit var btnLoadStudent: Button
    private lateinit var etName: EditText
    private lateinit var etFather: EditText
    private lateinit var etPhone: EditText
    private lateinit var spinnerBelt: Spinner
    private lateinit var spinnerRank: Spinner
    private lateinit var etFee: EditText
    private lateinit var etPaid: EditText
    private lateinit var btnSave: Button
    private lateinit var btnClearForm: Button
    private lateinit var btnDeleteStudent: Button

    private var editingDocId: String? = null
    private var originalStudentName: String? = null
    private var selectedPhotoUri: String = ""
    private var selectedPhotoBase64: String = ""

    private val belts = arrayOf("White", "Yellow", "Green", "Blue", "Brown", "Black")
    private val ranks = arrayOf("Rank 1", "Rank 2", "Rank 3", "Rank 4", "Rank 5")

    private val pickPhotoLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri == null) return@registerForActivityResult
        try {
            contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        } catch (_: SecurityException) {
            // Provider does not require or support persistable URI permission
        }

        val bitmap = decodeAndResizeBitmap(uri)
        if (bitmap != null) {
            ivStudentPhoto.setImageBitmap(bitmap)
            selectedPhotoUri = uri.toString()
            selectedPhotoBase64 = encodeBitmapToBase64(bitmap)
        } else {
            try {
                ivStudentPhoto.setImageURI(uri)
                selectedPhotoUri = uri.toString()
                selectedPhotoBase64 = ""
            } catch (_: Exception) {
                Toast.makeText(this, "Unable to load selected image.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_student)

        dbHelper = DBHelper(this)
        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        val currentUid = auth.currentUser?.uid
        if (currentUid == null) {
            Toast.makeText(this, "Session expired. Please sign in again.", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        val tvAcademySub = findViewById<TextView?>(R.id.tvAcademySub)
        val cachedAcademy = getSharedPreferences("academy_prefs", Context.MODE_PRIVATE)
            .getString("academy_name", "")
            ?.trim()
            .orEmpty()
        tvAcademySub?.text = if (cachedAcademy.isNotEmpty()) cachedAcademy else "Universal Warrior Academy"

        bindViews()
        setupSpinners()
        wireListeners()
        updateActionButtons()

        val incomingId = intent.getStringExtra("STUDENT_ID")?.trim().orEmpty()
        if (incomingId.isNotEmpty()) {
            etStudentId.setText(incomingId)
            loadStudent(currentUid, incomingId)
        }
    }

    private fun bindViews() {
        ivStudentPhoto = findViewById(R.id.ivStudentPhoto)
        btnSelectPhoto = findViewById(R.id.btnSelectPhoto)
        btnRemovePhoto = findViewById(R.id.btnRemovePhoto)
        etStudentId = findViewById(R.id.etStudentId)
        btnLoadStudent = findViewById(R.id.btnLoadStudent)
        etName = findViewById(R.id.etName)
        etFather = findViewById(R.id.etFather)
        etPhone = findViewById(R.id.etPhone)
        spinnerBelt = findViewById(R.id.spinnerBelt)
        spinnerRank = findViewById(R.id.spinnerRank)
        etFee = findViewById(R.id.etFee)
        etPaid = findViewById(R.id.etPaid)
        btnSave = findViewById(R.id.btnSave)
        btnClearForm = findViewById(R.id.btnClearForm)
        btnDeleteStudent = findViewById(R.id.btnDeleteStudent)
    }

    private fun setupSpinners() {
        val beltAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, belts).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
        spinnerBelt.adapter = beltAdapter

        val rankAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, ranks).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
        spinnerRank.adapter = rankAdapter
    }

    private fun wireListeners() {
        btnSelectPhoto.setOnClickListener {
            pickPhotoLauncher.launch("image/*")
        }

        btnRemovePhoto.setOnClickListener {
            selectedPhotoUri = ""
            selectedPhotoBase64 = ""
            ivStudentPhoto.setImageResource(R.mipmap.ic_launcher)
            Toast.makeText(this, "Student photo removed.", Toast.LENGTH_SHORT).show()
        }

        btnLoadStudent.setOnClickListener {
            val uid = auth.currentUser?.uid
            if (uid == null) {
                Toast.makeText(this, "Please sign in first.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val lookupKey = etStudentId.text.toString().trim()
            if (lookupKey.isEmpty()) {
                etStudentId.error = "Enter a Student ID to load"
                etStudentId.requestFocus()
                return@setOnClickListener
            }
            etStudentId.error = null
            loadStudent(uid, lookupKey)
        }

        btnSave.setOnClickListener {
            saveOrUpdateStudent()
        }

        btnClearForm.setOnClickListener {
            resetForm()
        }

        btnDeleteStudent.setOnClickListener {
            confirmDeleteStudent()
        }
    }

    private fun loadStudent(uid: String, lookupKey: String) {
        setLoading(true)
        val studentsRef = db.collection("academies").document(uid).collection("students")

        studentsRef.whereEqualTo("studentId", lookupKey)
            .limit(1)
            .get()
            .addOnSuccessListener { querySnapshot ->
                if (isFinishing || isDestroyed) return@addOnSuccessListener
                val matchedDoc = querySnapshot.documents.firstOrNull()
                if (matchedDoc != null) {
                    applyLoadedStudent(matchedDoc.id, matchedDoc.data ?: emptyMap())
                    setLoading(false)
                    Toast.makeText(this, "Student loaded for editing.", Toast.LENGTH_SHORT).show()
                } else {
                    studentsRef.document(lookupKey)
                        .get()
                        .addOnSuccessListener { directDoc ->
                            if (isFinishing || isDestroyed) return@addOnSuccessListener
                            setLoading(false)
                            if (directDoc.exists()) {
                                applyLoadedStudent(directDoc.id, directDoc.data ?: emptyMap())
                                Toast.makeText(this, "Student loaded for editing.", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(this, "No student found for ID: $lookupKey", Toast.LENGTH_SHORT).show()
                            }
                        }
                        .addOnFailureListener { e ->
                            if (isFinishing || isDestroyed) return@addOnFailureListener
                            setLoading(false)
                            Toast.makeText(
                                this,
                                e.localizedMessage ?: "Failed to load student.",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                }
            }
            .addOnFailureListener { e ->
                if (isFinishing || isDestroyed) return@addOnFailureListener
                setLoading(false)
                Toast.makeText(
                    this,
                    e.localizedMessage ?: "Failed to load student.",
                    Toast.LENGTH_LONG
                ).show()
            }
    }

    private fun applyLoadedStudent(docId: String, data: Map<String, Any>) {
        editingDocId = docId
        val idVal = (data["studentId"] as? String)?.trim().orEmpty().ifBlank { docId }
        val nameVal = (data["name"] as? String).orEmpty()
        val fatherVal = (data["father"] as? String).orEmpty()
        val phoneVal = (data["phone"] as? String).orEmpty()
        val beltVal = (data["belt"] as? String).orEmpty()
        val rankVal = (data["rank"] as? String).orEmpty()
        val feeVal = data["fee"]?.toString().orEmpty()
        val paidVal = data["paid"]?.toString().orEmpty()
        val photoBase64 = (data["photoBase64"] as? String).orEmpty()
        val photoUri = (data["photoUri"] as? String).orEmpty()

        originalStudentName = nameVal
        etStudentId.setText(idVal)
        etName.setText(nameVal)
        etFather.setText(fatherVal)
        etPhone.setText(phoneVal)
        etFee.setText(feeVal)
        etPaid.setText(paidVal)

        val beltIndex = belts.indexOfFirst { it.equals(beltVal, ignoreCase = true) }
        if (beltIndex >= 0) spinnerBelt.setSelection(beltIndex)

        val rankIndex = ranks.indexOfFirst { it.equals(rankVal, ignoreCase = true) }
        if (rankIndex >= 0) spinnerRank.setSelection(rankIndex)

        selectedPhotoBase64 = photoBase64
        selectedPhotoUri = photoUri

        if (photoBase64.isNotBlank()) {
            decodeBase64ToBitmap(photoBase64)?.let {
                ivStudentPhoto.setImageBitmap(it)
            } ?: ivStudentPhoto.setImageResource(R.mipmap.ic_launcher)
        } else if (photoUri.isNotBlank()) {
            try {
                ivStudentPhoto.setImageURI(Uri.parse(photoUri))
            } catch (_: Exception) {
                ivStudentPhoto.setImageResource(R.mipmap.ic_launcher)
            }
        } else {
            ivStudentPhoto.setImageResource(R.mipmap.ic_launcher)
        }

        updateActionButtons()
    }

    private fun saveOrUpdateStudent() {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            Toast.makeText(this, "Please sign in first.", Toast.LENGTH_SHORT).show()
            return
        }

        val name = etName.text.toString().trim()
        val father = etFather.text.toString().trim()
        val phone = etPhone.text.toString().trim()
        val belt = spinnerBelt.selectedItem?.toString().orEmpty()
        val rank = spinnerRank.selectedItem?.toString().orEmpty()
        val fee = etFee.text.toString().trim().ifEmpty { "0" }
        val paid = etPaid.text.toString().trim().ifEmpty { "0" }
        val enteredId = etStudentId.text.toString().trim()

        etName.error = null
        etPhone.error = null

        if (name.isEmpty()) {
            etName.error = "Please enter student name"
            etName.requestFocus()
            Toast.makeText(this, "Please enter student name", Toast.LENGTH_SHORT).show()
            return
        }

        if (phone.isEmpty()) {
            etPhone.error = "Please enter phone number"
            etPhone.requestFocus()
            Toast.makeText(this, "Please enter phone number", Toast.LENGTH_SHORT).show()
            return
        }

        val isEditing = editingDocId != null
        val studentId = enteredId.ifBlank {
            val datePrefix = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
            "STU-$datePrefix-${(100..999).random()}"
        }
        etStudentId.setText(studentId)

        setLoading(true)
        val currentDate = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val savedInLocalDb = dbHelper.addStudent(name, phone, belt, fee, currentDate)

        originalStudentName?.let { oldName ->
            DataHelper.students.removeAll { it.name.equals(oldName, ignoreCase = true) }
            DataHelper.studentsMap.remove(oldName)
        }
        DataHelper.students.removeAll { it.name.equals(name, ignoreCase = true) }
        DataHelper.students.add(
            DataHelper.Student(
                name = name,
                father = father,
                phone = phone,
                belt = belt,
                rank = rank,
                fee = fee,
                paid = paid
            )
        )
        DataHelper.studentsMap[name] = phone

        val academyName = getSharedPreferences("academy_prefs", Context.MODE_PRIVATE)
            .getString("academy_name", "Universal Warrior Academy")
            ?.trim()
            .orEmpty()
            .ifEmpty { "Universal Warrior Academy" }

        val studentRecord = hashMapOf<String, Any>(
            "studentId" to studentId,
            "ownerUid" to uid,
            "academyId" to uid,
            "academyName" to academyName,
            "name" to name,
            "father" to father,
            "phone" to phone,
            "belt" to belt,
            "rank" to rank,
            "fee" to fee,
            "paid" to paid,
            "photoUri" to selectedPhotoUri,
            "photoBase64" to selectedPhotoBase64,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (!isEditing) {
            studentRecord["joinedDate"] = currentDate
            studentRecord["createdAt"] = FieldValue.serverTimestamp()
        }

        val docRef = editingDocId?.let { existingId ->
            db.collection("academies").document(uid).collection("students").document(existingId)
        } ?: db.collection("academies").document(uid).collection("students").document()

        docRef.set(studentRecord, SetOptions.merge())
            .addOnSuccessListener {
                if (isFinishing || isDestroyed) return@addOnSuccessListener
                editingDocId = docRef.id
                originalStudentName = name
                setLoading(false)
                updateActionButtons()
                Toast.makeText(
                    this,
                    if (isEditing) "Student updated successfully!" else "Student added successfully!",
                    Toast.LENGTH_SHORT
                ).show()
                finish()
            }
            .addOnFailureListener { e ->
                if (isFinishing || isDestroyed) return@addOnFailureListener
                setLoading(false)
                if (savedInLocalDb) {
                    Toast.makeText(
                        this,
                        "Saved locally. Cloud sync pending: ${e.localizedMessage ?: "Network error"}",
                        Toast.LENGTH_LONG
                    ).show()
                    finish()
                } else {
                    Toast.makeText(
                        this,
                        "Failed to save student: ${e.localizedMessage ?: "Unknown error"}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
    }

    private fun confirmDeleteStudent() {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            Toast.makeText(this, "Please sign in first.", Toast.LENGTH_SHORT).show()
            return
        }

        val docId = editingDocId
        val nameToDelete = etName.text.toString().trim().ifBlank { originalStudentName.orEmpty() }
        val idToDelete = etStudentId.text.toString().trim()

        if (docId == null && nameToDelete.isEmpty() && idToDelete.isEmpty()) {
            Toast.makeText(this, "Load a student first to delete.", Toast.LENGTH_SHORT).show()
            return
        }

        val label = nameToDelete.ifBlank { idToDelete }
        AlertDialog.Builder(this)
            .setTitle("Delete Student")
            .setMessage("Are you sure you want to delete $label?")
            .setPositiveButton("DELETE") { _, _ ->
                deleteStudent(uid, docId, idToDelete, nameToDelete)
            }
            .setNegativeButton("CANCEL", null)
            .show()
    }

    private fun deleteStudent(
        uid: String,
        docId: String?,
        studentId: String,
        studentName: String
    ) {
        setLoading(true)
        val studentsRef = db.collection("academies").document(uid).collection("students")

        val onDeletedSuccess = {
            if (!isFinishing && !isDestroyed) {
                if (studentName.isNotBlank()) {
                    DataHelper.students.removeAll { it.name.equals(studentName, ignoreCase = true) }
                    DataHelper.studentsMap.remove(studentName)
                }
                originalStudentName?.let { oldName ->
                    DataHelper.students.removeAll { it.name.equals(oldName, ignoreCase = true) }
                    DataHelper.studentsMap.remove(oldName)
                }
                setLoading(false)
                Toast.makeText(this, "Student deleted successfully.", Toast.LENGTH_SHORT).show()
                finish()
            }
        }

        val onDeleteFailure: (Exception) -> Unit = { e ->
            if (!isFinishing && !isDestroyed) {
                setLoading(false)
                Toast.makeText(
                    this,
                    "Failed to delete student: ${e.localizedMessage ?: "Unknown error"}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }

        if (docId != null) {
            studentsRef.document(docId)
                .delete()
                .addOnSuccessListener { onDeletedSuccess() }
                .addOnFailureListener(onDeleteFailure)
        } else if (studentId.isNotBlank()) {
            studentsRef.whereEqualTo("studentId", studentId)
                .get()
                .addOnSuccessListener { snap ->
                    if (snap.isEmpty) {
                        onDeletedSuccess()
                        return@addOnSuccessListener
                    }
                    val batch = db.batch()
                    for (document in snap.documents) {
                        batch.delete(document.reference)
                    }
                    batch.commit()
                        .addOnSuccessListener { onDeletedSuccess() }
                        .addOnFailureListener(onDeleteFailure)
                }
                .addOnFailureListener(onDeleteFailure)
        } else {
            studentsRef.whereEqualTo("name", studentName)
                .get()
                .addOnSuccessListener { snap ->
                    if (snap.isEmpty) {
                        onDeletedSuccess()
                        return@addOnSuccessListener
                    }
                    val batch = db.batch()
                    for (document in snap.documents) {
                        batch.delete(document.reference)
                                                batch.delete(document.reference)
                    }
                    batch.commit()
                        .addOnSuccessListener { onDeletedSuccess() }
                        .addOnFailureListener(onDeleteFailure)
                }
                .addOnFailureListener(onDeleteFailure)
        } else {
            studentsRef.whereEqualTo("name", studentName)
                .get()
                .addOnSuccessListener { snap ->
                    if (snap.isEmpty) {
                        onDeletedSuccess()
                        return@addOnSuccessListener
                    }
                    val batch = db.batch()
                    for (document in snap.documents) {
                        batch.delete(document.reference)
                    }
                    batch.commit()
                        .addOnSuccessListener { onDeletedSuccess() }
                        .addOnFailureListener(onDeleteFailure)
                }
                .addOnFailureListener(onDeleteFailure)
        }
    }

    private fun resetForm() {
        editingDocId = null
        originalStudentName = null
        selectedPhotoUri = ""
        selectedPhotoBase64 = ""
        etStudentId.error = null
        etName.error = null
        etPhone.error = null
        etStudentId.text?.clear()
        etName.text?.clear()
        etFather.text?.clear()
        etPhone.text?.clear()
        etFee.text?.clear()
        etPaid.text?.clear()
        spinnerBelt.setSelection(0)
        spinnerRank.setSelection(0)
        ivStudentPhoto.setImageResource(R.mipmap.ic_launcher)
        updateActionButtons()
    }

    private fun updateActionButtons() {
        val isEditing = editingDocId != null
        btnSave.text = if (isEditing) "UPDATE STUDENT" else "SAVE STUDENT"
        btnDeleteStudent.isEnabled = isEditing || etStudentId.text.isNotBlank() || etName.text.isNotBlank()
    }

    private fun setLoading(loading: Boolean) {
        btnSelectPhoto.isEnabled = !loading
        btnRemovePhoto.isEnabled = !loading
        btnLoadStudent.isEnabled = !loading
        btnSave.isEnabled = !loading
        btnClearForm.isEnabled = !loading
        btnDeleteStudent.isEnabled = !loading && (editingDocId != null || etStudentId.text.isNotBlank() || etName.text.isNotBlank())
    }

    private fun decodeAndResizeBitmap(uri: Uri): Bitmap? {
        return try {
            contentResolver.openInputStream(uri)?.use { inputStream ->
                val decoded = BitmapFactory.decodeStream(inputStream) ?: return null
                val maxDimension = 480
                val scale = minOf(
                    maxDimension.toFloat() / decoded.width.coerceAtLeast(1),
                    maxDimension.toFloat() / decoded.height.coerceAtLeast(1),
                    1f
                )
                val width = (decoded.width * scale).toInt().coerceAtLeast(1)
                val height = (decoded.height * scale).toInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(decoded, width, height, true)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun encodeBitmapToBase64(bitmap: Bitmap): String {
        val output = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 75, output)
        return Base64.encodeToString(output.toByteArray(), Base64.NO_WRAP)
    }

    private fun decodeBase64ToBitmap(base64: String): Bitmap? {
        return try {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Exception) {
            null
        }
    }
}

                        
                    
