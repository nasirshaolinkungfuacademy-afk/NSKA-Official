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

class EquipmentActivity : AppCompatActivity() {

    private lateinit var dbHelper: DBHelper
    private val auth = FirebaseAuth.getInstance()
    private val firestore = FirebaseFirestore.getInstance()

    private var btnSaveEquipment: Button? = null
    private var etEquipmentName: EditText? = null
    private var etEquipmentQty: EditText? = null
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

        val currentUid = auth.currentUser?.uid
        if (currentUid == null) {
            Toast.makeText(this, "Session expired. Please login again.", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        dbHelper = DBHelper(this)
        refreshEquipmentList()
        loadEquipmentFromCloud(currentUid)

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
        listEquipment = findViewByName("listEquipment") as? ListView
    }

    private fun saveEquipmentRecord() {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            Toast.makeText(this, "Please sign in first", Toast.LENGTH_SHORT).show()
            return
        }

        val itemName = etEquipmentName?.text?.toString()?.trim().orEmpty()
        val qtyText = etEquipmentQty?.text?.toString()?.trim().orEmpty()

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

        val academyName = getSharedPreferences("academy_prefs", Context.MODE_PRIVATE)
            .getString("academy_name", "Universal Warrior Academy")
            ?.trim()
            .orEmpty()
            .ifEmpty { "Universal Warrior Academy" }

        val equipmentRecord = hashMapOf(
            "ownerUid" to uid,
            "academyId" to uid,
            "academyName" to academyName,
            "name" to itemName,
            "qty" to qtyValue.toString(),
            "createdAt" to FieldValue.serverTimestamp()
        )

        firestore.collection("academies")
            .document(uid)
            .collection("equipment")
            .add(equipmentRecord)
            .addOnSuccessListener {
                if (isFinishing || isDestroyed) return@addOnSuccessListener
                btnSaveEquipment?.isEnabled = true
                Toast.makeText(this, "Equipment saved successfully", Toast.LENGTH_SHORT).show()
                etEquipmentName?.text?.clear()
                etEquipmentQty?.text?.clear()
                etEquipmentName?.requestFocus()
                refreshEquipmentList()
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

    private fun loadEquipmentFromCloud(uid: String) {
        firestore.collection("academies")
            .document(uid)
            .collection("equipment")
            .get()
            .addOnSuccessListener { result ->
                if (isFinishing || isDestroyed) return@addOnSuccessListener
                if (result.isEmpty) return@addOnSuccessListener

                val cloudItems = mutableListOf<String>()
                for (doc in result) {
                    val name = doc.getString("name")?.trim().orEmpty()
                    val qty = doc.getString("qty")?.trim().orEmpty()
                    if (name.isNotEmpty() || qty.isNotEmpty()) {
                        cloudItems.add("$name | Qty: $qty")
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
