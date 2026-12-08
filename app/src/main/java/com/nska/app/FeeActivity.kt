package com.nska.app

import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.widget.*
import androidx.appcompat.app.AppCompatActivity

class FeeActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val db = DBHelper(this)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#0A0A0A"))
            setPadding(50, 60, 50, 50)
        }
        val head = TextView(this).apply {
            text = "💰 FEE RECORD"; textSize = 24f
            setTextColor(Color.parseColor("#FFB300")); gravity = Gravity.CENTER
            setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(0, 0, 0, 40)
        }
        layout.addView(head)
        fun input(h: String): EditText {
            return EditText(this).apply {
                hint = h; setHintTextColor(Color.GRAY); setTextColor(Color.WHITE)
                setBackgroundColor(Color.parseColor("#1E1E1E")); setPadding(30, 30, 30, 30)
            }
        }
        val name = input("Student Name")
        val amount = input("Amount - Rs.")
        val date = input("Date")
        val status = input("Paid / Pending")
        val btn = Button(this).apply {
            text = "SAVE FEE"; setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#FFB300")); textSize = 17f
        }
        btn.setOnClickListener {
            if (name.text.isEmpty() || amount.text.isEmpty()) {
                Toast.makeText(this, "Naam aur Amount zaroori hai!", Toast.LENGTH_SHORT).show()
            } else {
                if (db.addFee(name.text.toString(), amount.text.toString(), date.text.toString(), status.text.toString())) {
                    Toast.makeText(this, "Fee Save Hogayi! ✅", Toast.LENGTH_SHORT).show()
                    finish()
                }
            }
        }
        val head2 = TextView(this).apply {
            text = "\n--- Purani Fees ---\n"; setTextColor(Color.WHITE); textSize = 16f
            setTypeface(null, android.graphics.Typeface.BOLD)
        }
        layout.addView(name); layout.addView(TextView(this).apply { text = "" })
        layout.addView(amount); layout.addView(TextView(this).apply { text = "" })
        layout.addView(date); layout.addView(TextView(this).apply { text = "" })
        layout.addView(status); layout.addView(TextView(this).apply { text = "" })
        layout.addView(btn); layout.addView(head2)
        for (f in db.getFees()) {
            layout.addView(TextView(this).apply {
                text = f; setTextColor(Color.WHITE); textSize = 14f
                setBackgroundColor(Color.parseColor("#1E1E1E")); setPadding(25, 20, 25, 20)
            })
            layout.addView(TextView(this).apply { text = "" })
        }
        val scroll = ScrollView(this); scroll.addView(layout)
        setContentView(scroll)
    }
}
