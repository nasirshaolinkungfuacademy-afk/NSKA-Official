package com.nska.app

import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.ListView
import androidx.appcompat.app.AppCompatActivity

class EquipmentActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_equipment)
        val listView = findViewById<ListView>(R.id.listEquipment)
        val items = listOf("Uniform", "Gloves", "Head Guard", "Shin Guard")
        listView.adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, items)
    }
}
