package com.nska.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import java.util.Calendar

class FeeActivity : AppCompatActivity() {

    private var totalFee = 0
    private var totalPaid = 0
    private var baqayaWale = mutableListOf<Student>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_fee)

        val listView = findViewById<ListView>(R.id.listFee)
        val txtTotal = findViewById<TextView>(R.id.txtTotalFee)
        val btnSend = findViewById<Button>(R.id.btnSendReminder)

        DataHelper.students.forEach { s ->
            totalFee += s.fee.toIntOrNull() ?: 0
            totalPaid += s.paid.toIntOrNull() ?: 0
        }

        txtTotal.text = "Total Fee: $totalFee | Jama: $totalPaid | Baqaya: ${totalFee - totalPaid}"

        baqayaWale = DataHelper.students.filter { (it.fee.toIntOrNull() ?: 0) > (it.paid.toIntOrNull() ?: 0) }.toMutableList()

        val items = baqayaWale.map { "${it.name} - Baqaya: ${(it.fee.toIntOrNull() ?: 0) - (it.paid.toIntOrNull() ?: 0)}" }
        listView.adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, items)

        val day = Calendar.getInstance().get(Calendar.DAY_OF_MONTH)
        if ((day == 28 || day == 1) && baqayaWale.isNotEmpty()) {
            Toast.makeText(this, "Aaj Fee Reminder Ka Din Hai!", Toast.LENGTH_LONG).show()
        }

        btnSend.setOnClickListener {
            if (baqayaWale.isEmpty()) {
                Toast.makeText(this, "Koi Baqaya Nahi Hai", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val msg = StringBuilder("Assalam-o-Alaikum! Universal Warrior Academy Se Fee Reminder:\n\n")
            baqayaWale.forEach {
                val baqaya = (it.fee.toIntOrNull() ?: 0) - (it.paid.toIntOrNull() ?: 0)
                msg.append("${it.name} - Baqaya: $baqaya\n")
            }
            msg.append("\nBaraye Meharbani Fee Jama Karwa Dein. Shukriya!")
            val intent = Intent(Intent.ACTION_VIEW)
            intent.data = Uri.parse("https://wa.me/?text=" + Uri.encode(msg.toString()))
            try {
                startActivity(intent)
            } catch (e: Exception) {
                startActivity(Intent.createChooser(intent, "Share Via"))
            }
        }
    }
}
