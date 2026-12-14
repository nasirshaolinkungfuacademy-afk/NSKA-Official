package com.nska.app

import android.content.Context
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ListView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import java.text.NumberFormat
import java.util.Locale

class EquipmentActivity : AppCompatActivity() {

    private lateinit var dbHelper: DBHelper
    private val auth by lazy { FirebaseAuth.getInstance() }
    private val firestore by lazy { FirebaseFirestore.getInstance() }

    private var academyId: String = ""
    private var academyName: String = ""

    private var btnSaveEquipment: Button? = null
    private var etEquipmentName: EditText? = null
    private var etEquipmentQty: EditText? = null
    private var etEquipmentPricePkr: EditText? = null
    private var listEquipment: ListView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layoutId = resources.getIdentifier("activity_equipment", "layout", packageName)
        if (layoutId == 0) {
            Toast.makeText(this, "Equipment layout not found.", Toast.LENGTH_LONG).show()
            finish()
            return
        }
        setContentView(layoutId)

        bindViews()

        val prefs = getSharedPreferences("academy_prefs", Context.MODE_PRIVATE)
        academyId = intent.getStringExtra("EXTRA_USER_UID")
            ?.trim()
            .orEmpty()
            .ifEmpty { intent.getStringExtra("academy_id")?.trim().orEmpty() }
            .ifEmpty { prefs.getString("academy_id", "").orEmpty().trim() }
            .ifEmpty { auth.currentUser?.uid.orEmpty() }

        academyName = intent.getStringExtra("ACADEMY_NAME")
            ?.trim()
            .orEmpty()
            .ifEmpty { prefs.getString("academy_name", "").orEmpty().trim() }

        if (academyId.isEmpty()) {
            Toast.makeText(this, "Session expired. Please login again.", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        dbHelper = DBHelper(this)
        refreshEquipmentList()
        loadEquipmentFromCloud(academyId)

        btnSaveEquipment?.setOnClickListener {
            saveEquipmentRecord()
        }
    }

    private fun findViewByName(name: String): View? {
        val id = resources.getIdentifier(name, "id", packageName)
        return if (id != 0) findViewById(id) else null
    }

    private fun bindViews() {
        btnSaveEquipment = findViewByName("btnSaveEquipment") as? Button
        etEquipmentName = findViewByName("etEquipmentName") as? EditText
        etEquipmentQty = findViewByName("etEquipmentQty") as? EditText
        etEquipmentPricePkr = findViewByName("etEquipmentPricePkr") as? EditText
        listEquipment = findViewByName("listEquipment") as? ListView
    }

    private fun formatPkr(amount: Double): String {
        val formatted = NumberFormat.getNumberInstance(Locale.US).format(amount.toLong())
        return "PKR $formatted"
    }

    private fun saveEquipmentRecord() {
        val uid = auth.currentUser?.uid.orEmpty().ifEmpty { academyId }
        if (uid.isEmpty()) {
            Toast.makeText(this, "Please sign in first", Toast.LENGTH_SHORT).show()
            return
        }

        val itemName = etEquipmentName?.text?.toString()?.trim().orEmpty()
        val qtyText = etEquipmentQty?.text?.toString()?.trim().orEmpty()
        val priceText = etEquipmentPricePkr?.text?.toString()?.trim().orEmpty()
        val pricePkr = priceText.toDoubleOrNull() ?: 0.0

        etEquipmentName?.error = null
        etEquipmentQty?.error = null

        if (itemName.isEmpty()) {
            etEquipmentName?.error = "Please enter equipment name"
            etEquipmentName?.requestFocus()
            return
        }

        val qtyValue = qtyText.toIntOrNull()
        if (qtyText.isEmpty() || qtyValue == null || qtyValue <= 0) {
            etEquipmentQty?.error = "Please enter a valid quantity"
            etEquipmentQty?.requestFocus()
            return
        }

        btnSaveEquipment?.isEnabled = false
        val savedLocally = dbHelper.addEquipment(
            name = itemName,
            qty = qtyValue.toString()
        )

        val equipmentRecord = hashMapOf<String, Any>(
            "ownerUid" to uid,
            "academyId" to academyId,
            "academyName" to academyName,
            "name" to itemName,
            "qty" to qtyValue.toString(),
            "pricePkr" to pricePkr,
            "createdAt" to FieldValue.serverTimestamp()
        )

        firestore.collection("academies")
            .document(academyId)
            .collection("equipment")
            .add(equipmentRecord)
            .addOnSuccessListener {
                if (isFinishing || isDestroyed) return@addOnSuccessListener
                btnSaveEquipment?.isEnabled = true
                Toast.makeText(this, "Equipment saved successfully", Toast.LENGTH_SHORT).show()
                etEquipmentName?.text?.clear()
                etEquipmentQty?.text?.clear()
                etEquipmentPricePkr?.text?.clear()
                etEquipmentName?.requestFocus()
                refreshEquipmentList()
                loadEquipmentFromCloud(academyId)
            }
            .addOnFailureListener { e ->
                if (isFinishing || isDestroyed) return@addOnFailureListener
                btnSaveEquipment?.isEnabled = true
                if (savedLocally) {
                    Toast.makeText(
                        this,
                        "Saved locally. Cloud sync pending: ${e.localizedMessage ?: "Network error"}",
                        Toast.LENGTH_LONG
                    ).show()
                    etEquipmentName?.text?.clear()
                    etEquipmentQty?.text?.clear()
                    etEquipmentPricePkr?.text?.clear()
                    etEquipmentName?.requestFocus()
                    refreshEquipmentList()
                } else {
                    Toast.makeText(
                        this,
                        "Failed to save equipment: ${e.localizedMessage ?: "Unknown error"}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
    }

    private fun loadEquipmentFromCloud(targetAcademyId: String) {
        firestore.collection("academies")
            .document(targetAcademyId)
            .collection("equipment")
            .get()
            .addOnSuccessListener { result ->
                if (isFinishing || isDestroyed) return@addOnSuccessListener
                if (result.isEmpty) return@addOnSuccessListener

                val cloudItems = mutableListOf<String>()
                for (doc in result) {
                    val name = doc.getString("name")?.trim().orEmpty()
                    val qty = doc.getString("qty")?.trim().orEmpty()
                    val price = doc.getDouble("pricePkr")
                        ?: doc.getLong("pricePkr")?.toDouble()
                        ?: 0.0
                    if (name.isNotEmpty() || qty.isNotEmpty()) {
                        val base = "$name | Qty: $qty"
                        cloudItems.add(if (price > 0.0) "$base | ${formatPkr(price)}" else base)
                    }
                }
                if (cloudItems.isNotEmpty()) {
                    setListAdapter(cloudItems)
                }
            }
            .addOnFailureListener {
                // Keep local academy-isolated list on offline/error
            }
    }

    private fun refreshEquipmentList() {
        val items = dbHelper.getEquipment()
        val displayList = if (items.isEmpty()) {
            listOf("No Equipment Records Found")
        } else {
            items
        }
        setListAdapter(displayList)
    }

    private fun setListAdapter(items: List<String>) {
        listEquipment?.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_list_item_1,
            items
        )
    }
}
