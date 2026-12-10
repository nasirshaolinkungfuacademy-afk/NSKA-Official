package com.nska.app

import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.nska.app.databinding.ActivityEquipmentBinding

class EquipmentActivity : AppCompatActivity() {

    private lateinit var binding: ActivityEquipmentBinding
    private lateinit var dbHelper: DBHelper

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityEquipmentBinding.inflate(layoutInflater)
        setContentView(binding.root)

        dbHelper = DBHelper(this)
        refreshEquipmentList()

        binding.btnSaveEquipment.setOnClickListener {
            saveEquipmentRecord()
        }
    }

    private fun saveEquipmentRecord() {
        val itemName = binding.etEquipmentName.text?.toString()?.trim().orEmpty()
        val qtyText = binding.etEquipmentQty.text?.toString()?.trim().orEmpty()

        binding.etEquipmentName.error = null
        binding.etEquipmentQty.error = null

        if (itemName.isEmpty()) {
            binding.etEquipmentName.error = "Equipment ka naam likho"
            binding.etEquipmentName.requestFocus()
            return
        }

        val qtyValue = qtyText.toIntOrNull()
        if (qtyText.isEmpty() || qtyValue == null || qtyValue <= 0) {
            binding.etEquipmentQty.error = "Durust quantity likho"
            binding.etEquipmentQty.requestFocus()
            return
        }

        val saved = dbHelper.addEquipment(
            name = itemName,
            qty = qtyValue.toString()
        )

        if (saved) {
            Toast.makeText(this, "Equipment save ho gaya", Toast.LENGTH_SHORT).show()
            binding.etEquipmentName.text?.clear()
            binding.etEquipmentQty.text?.clear()
            binding.etEquipmentName.requestFocus()
            refreshEquipmentList()
        } else {
            Toast.makeText(this, "Equipment save nahi ho saka", Toast.LENGTH_SHORT).show()
        }
    }

    private fun refreshEquipmentList() {
        val items = dbHelper.getEquipment()
        val displayList = if (items.isEmpty()) {
            listOf("Koi Equipment Record Nahi Hai")
        } else {
            items
        }

        binding.listEquipment.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_list_item_1,
            displayList
        )
    }
}
