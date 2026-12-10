package com.nska.app
import android.content.Intent
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.firestore.FirebaseFirestore
import com.google.zxing.integration.android.IntentIntegrator
import com.nska.app.databinding.ActivityAttendanceBinding
class AttendanceActivity : AppCompatActivity() {
private lateinit var binding: ActivityAttendanceBinding
private val db = FirebaseFirestore.getInstance()
private var names = mutableListOf<String>()
override fun onCreate(savedInstanceState: Bundle?) {
super.onCreate(savedInstanceState)
binding = ActivityAttendanceBinding.inflate(layoutInflater)
setContentView(binding.root)
loadStudents()
binding.btnSaveAttendance.setOnClickListener { saveAttendance() }
binding.btnQRScan.setOnClickListener {
val i = IntentIntegrator(this)
i.setDesiredBarcodeFormats(IntentIntegrator.QR_CODE)
i.setPrompt("QR Scan Karo")
i.initiateScan() } }
private fun loadStudents() {
db.collection("students").get().addOnSuccessListener { r ->
names.clear()
for (d in r) { val n = d.getString("name") ?: ""; if (n.isNotEmpty()) names.add(n) }
if (names.isEmpty()) names.addAll(listOf("Ahmed","Ali","Bilal","Hassan"))
binding.listAttendance.adapter = ArrayAdapter(this, android.R.layout.simple_list_item_multiple_choice, names)
binding.listAttendance.choiceMode = android.widget.ListView.CHOICE_MODE_MULTIPLE } }
private fun saveAttendance() {
val p = mutableListOf<String>()
for (i in 0 until binding.listAttendance.count) { if (binding.listAttendance.isItemChecked(i)) p.add(names[i]) }
db.collection("attendance").add(hashMapOf("date" to System.currentTimeMillis().toString(), "present" to p, "total" to names.size)).addOnSuccessListener { Toast.makeText(this, "Saved! ${p.size} Present", Toast.LENGTH_SHORT).show() } }
@Deprecated("Deprecated")
override fun onActivityResult(a: Int, b: Int, c: Intent?) {
super.onActivityResult(a, b, c)
val r = IntentIntegrator.parseActivityResult(a, b, c)
if (r != null && r.contents != null) { Toast.makeText(this, "Scanned: ${r.contents}", Toast.LENGTH_LONG).show() } } }
