package com.nska.app

import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.ListView
import androidx.appcompat.app.AppCompatActivity

class EquipmentActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_equipment)
        val items = listOf("Uniform - Rs. 2500", "Gloves - Rs. 1500", "Head Guard - Rs. 2000", "Shin Guard - Rs. 1800", "Belt - Rs. 500", "Shoes - Rs. 3000")
        findViewById<ListView>(R.id.listEquipment).adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, items)
    }
}
