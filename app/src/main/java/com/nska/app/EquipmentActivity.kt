package com.nska.academy.app

import android.app.Activity
import android.os.Bundle
import android.widget.LinearLayout
import android.widget.TextView

class EquipmentActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val layout = LinearLayout(this)
        layout.orientation = LinearLayout.VERTICAL
        layout.setPadding(40, 40, 40, 40)
        val t = TextView(this)
        t.text = "Equipment Store"
        t.textSize = 24f
        layout.addView(t)
        val e1 = TextView(this)
        e1.text = "1. Gloves - Rs 2500 - In Stock"
        e1.textSize = 18f
        layout.addView(e1)
        val e2 = TextView(this)
        e2.text = "2. Uniform - Rs 3500 - In Stock"
        e2.textSize = 18f
        layout.addView(e2)
        val e3 = TextView(this)
        e3.text = "3. Pads - Rs 4000 - Low Stock"
        e3.textSize = 18f
        layout.addView(e3)
        setContentView(layout)
    }
}
