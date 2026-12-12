package com.nska.app.ui

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.nska.app.databinding.ActivityHelpSupportBinding

class HelpSupportActivity : AppCompatActivity() {

    private lateinit var binding: ActivityHelpSupportBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityHelpSupportBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }

        binding.btnSendViaGmail.setOnClickListener {
            val subject = binding.etSupportSubject.text?.toString()?.trim().orEmpty()
            val body = binding.etSupportDescription.text?.toString()?.trim().orEmpty()
            if (subject.isEmpty() || body.isEmpty()) {
                Toast.makeText(this, "Enter subject and description", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val emailIntent = Intent(Intent.ACTION_SENDTO).apply {
                data = Uri.parse("mailto:")
                putExtra(Intent.EXTRA_SUBJECT, "NSKA App Support: $subject")
                putExtra(Intent.EXTRA_TEXT, body)
            }
            startActivity(Intent.createChooser(emailIntent, "Send via Email / Gmail"))
        }

        binding.btnSendViaWhatsapp.setOnClickListener {
            val subject = binding.etSupportSubject.text?.toString()?.trim().orEmpty()
            val body = binding.etSupportDescription.text?.toString()?.trim().orEmpty()
            if (subject.isEmpty() && body.isEmpty()) {
                Toast.makeText(this, "Write a message first", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val text = "*NSKA App Support*\n*Topic:* $subject\n\n$body"
            val waIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/?text=${Uri.encode(text)}"))
            startActivity(Intent.createChooser(waIntent, "Send via WhatsApp"))
        }
    }
}
