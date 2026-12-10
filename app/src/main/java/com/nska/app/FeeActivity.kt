package com.nska.app

import android.content.Intent
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class FeeActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_fee)
        val tvFee = findViewById<TextView>(R.id.tvFee)
        val tvTotal = findViewById<TextView>(R.id.tvTotalStudents)
        val list = findViewById<ListView>(R.id.listFee)

        fun refresh() {
            var total = 0
            var baqayaTotal = 0
            for (s in DataHelper.students) {
                total += s.fee.toIntOrNull() ?: 0
                baqayaTotal += s.baqaya
            }
            tvFee.text = "Total Fee: Rs. $total - Total Baqaya: Rs. $baqayaTotal"
            tvTotal.text = "Total Students: ${DataHelper.students.size}"
            val data = DataHelper.students.map { "${it.name} - Fee: ${it.fee} - Baqaya: ${it.baqaya}" }
            list.adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, data)
        }
        refresh()

        // 28 or 1 Tareekh Reminder
        val day = java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_MONTH)
        val baqayaWale = DataHelper.students.filter { it.baqaya > 0 }
        if ((day == 28 || day == 1) && baqayaWale.isNotEmpty()) {
            AlertDialog.Builder(this)
                .setTitle("Fee Reminder - $day Tareekh")
                .setMessage("${baqayaWale.size} Bacho Ki Fee Baqi Hai!")
                .setPositiveButton("WhatsApp Pe Bhejo") { _, _ ->
                    val msg = "Assalam-o-Alaikum, Nasir Shaolin Kungfu Academy Se - Aapki Fee Baqi Hai, Meharbani Kar Ke Jama Karwa Dein - Shukriya!"
                    val intent = Intent(Intent.ACTION_SEND)
                    intent.type = "text/plain"
                    intent.setPackage("com.whatsapp")
                    intent.putExtra(Intent.EXTRA_TEXT, msg)
                    try { startActivity(intent) } catch(e: Exception) {
                        val i2 = Intent(Intent.ACTION_SEND)
                        i2.type = "text/plain"
                        i2.putExtra(Intent.EXTRA_TEXT, msg)
                        startActivity(Intent.createChooser(i2, "Kahan Bhejna Hai?"))
                    }
                }
                .setNegativeButton("Baad Me", null)
                .show()
        }

        list.setOnItemClickListener { _, _, position, _ ->
            val s = DataHelper.students[position]
            val input = EditText(this)
            input.hint = "Kitni Fee Jama Hui? Baqaya: ${s.b
