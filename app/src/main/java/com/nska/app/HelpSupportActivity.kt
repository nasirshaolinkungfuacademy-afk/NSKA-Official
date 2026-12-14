package com.nska.app.ui

import android.content.ActivityNotFoundException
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

            val fallbackIntent = Intent(Intent.ACTION_SEND).apply {
                type = "message/rfc822"
                putExtra(Intent.EXTRA_SUBJECT, "NSKA App Support: $subject")
                putExtra(Intent.EXTRA_TEXT, body)
            }

            launchChooser(
                primaryIntent = emailIntent,
                fallbackIntent = fallbackIntent,
                chooserTitle = "Send via Email / Gmail",
                missingAppMessage = "No email app found on this device"
            )
        }

        binding.btnSendViaWhatsapp.setOnClickListener {
            val subject = binding.etSupportSubject.text?.toString()?.trim().orEmpty()
            val body = binding.etSupportDescription.text?.toString()?.trim().orEmpty()
            if (subject.isEmpty() && body.isEmpty()) {
                Toast.makeText(this, "Write a message first", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val text = buildString {
                append("*NSKA App Support*")
                if (subject.isNotEmpty()) {
                    append("\n*Topic:* $subject")
                }
                if (body.isNotEmpty()) {
                    append("\n\n$body")
                }
            }

            val waIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://wa.me/?text=${Uri.encode(text)}")
            )

            launchChooser(
                primaryIntent = waIntent,
                fallbackIntent = null,
                chooserTitle = "Send via WhatsApp",
                missingAppMessage = "WhatsApp or browser not available on this device"
            )
        }
    }

    private fun launchChooser(
        primaryIntent: Intent,
        fallbackIntent: Intent?,
        chooserTitle: String,
        missingAppMessage: String
    ) {
        try {
            startActivity(Intent.createChooser(primaryIntent, chooserTitle))
        } catch (_: ActivityNotFoundException) {
            if (fallbackIntent != null) {
                try {
                    startActivity(Intent.createChooser(fallbackIntent, chooserTitle))
                    return
                } catch (_: ActivityNotFoundException) {
                    // Fall through to toast
                }
            }
            if (!isFinishing && !isDestroyed) {
                Toast.makeText(this, missingAppMessage, Toast.LENGTH_SHORT).show()
            }
        }
    }
}
