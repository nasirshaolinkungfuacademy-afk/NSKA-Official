package com.nska.app

import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.ListView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class FeeActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_fee)
        var total = 0
        for (s in DataHelper.students) total += s.fee.toIntOrNull() ?: 0
        findViewById<TextView>(R.id.tvTotalFee).text = "Total Fee: Rs. $total"
        findViewById<TextView>(R.id.tvTotalStudents).text = "Total Students: ${DataHelper.students.size}"
        val list = findViewById<ListView>(R.id.listFee)
        val data = DataHelper.students.map { "${it.name} - Fee: ${it.fee} - Baqaya: ${it.fee}" }
        list.adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, data)
    }
}
