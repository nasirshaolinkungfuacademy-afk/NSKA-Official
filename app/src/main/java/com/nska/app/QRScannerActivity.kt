package com.nska.app

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class QRScannerActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_qr_scanner)

        val etCode = findViewById<EditText>(R.id.etQrCode)
        val btnOk = findViewById<Button>(R.id.btnQrOk)

        btnOk.setOnClickListener {
            val code = etCode.text.toString().trim()
            if (code.isEmpty()) {
                Toast.makeText(this, "Pehle Code Likho", Toast.LENGTH_SHORT).show()
            } else {
                val result = Intent()
                result.putExtra("SCAN_RESULT", code)
                setResult(Activity.RESULT_OK, result)
                finish()
            }
        }
    }
}
