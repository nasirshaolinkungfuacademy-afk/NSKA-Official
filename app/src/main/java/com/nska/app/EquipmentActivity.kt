package com.nska.app

import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.widget.*
import androidx.appcompat.app.AppCompatActivity

class EquipmentActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val db = DBHelper(this)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#0A0A0A"))
            setPadding(50, 60, 50, 50)
        }
        val head = TextView(this).apply {
            text = "🥋 EQUIPMENT"; textSize = 24f
            setTextColor(Color.parseColor("#1565C0")); gravity = Gravity.CENTER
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
        val item = input("Item Name - Gloves / Pad / Uniform")
        val qty = input("Quantity")
        val price = input("Price - Rs.")
        val btn = Button(this).apply {
            text = "ADD EQUIPMENT"; setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#1565C0")); textSize = 17f
        }
        btn.setOnClickListener {
            if (item.text.isEmpty()) Toast.makeText(this, "Item naam likho!", Toast.LENGTH_SHORT).show()
            else {
                if (db.addEquipment(item.text.toString(), qty.text.toString(), price.text.toString())) {
                    Toast.makeText(this, "Equipment Add Hogaya! ✅", Toast.LENGTH_SHORT).show()
                    finish()
                }
            }
        }
        val head2 = TextView(this).apply {
            text = "\n--- Equipment List ---\n"; setTextColor(Color.WHITE); textSize = 16f
            setTypeface(null, android.graphics.Typeface.BOLD)
        }
        layout.addView(item); layout.addView(TextView(this).apply { text = "" })
        layout.addView(qty); layout.addView(TextView(this).apply { text = "" })
        layout.addView(price); layout.addView(TextView(this).apply { text = "" })
        layout.addView(btn); layout.addView(head2)
        for (e in db.getEquipment()) {
            layout.addView(TextView(this).apply {
                text = e; setTextColor(Color.WHITE); textSize = 14f
                setBackgroundColor(Color.parseColor("#1E1E1E")); setPadding(25, 20, 25, 20)
            })
            layout.addView(TextView(this).apply { text = "" })
        }
        val scroll = ScrollView(this); scroll.addView(layout)
        setContentView(scroll)
    }
}
