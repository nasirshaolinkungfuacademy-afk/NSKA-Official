package com.nska.academy.app

import android.app.Activity
import android.os.Bundle
import android.widget.LinearLayout
import android.widget.TextView

class ViewStudentsActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val layout = LinearLayout(this)
        layout.orientation = LinearLayout.VERTICAL
        layout.setPadding(40, 40, 40, 40)
        val t = TextView(this)
        t.text = "All Students List"
        t.textSize = 24f
        layout.addView(t)
        val s1 = TextView(this)
        s1.text = "1. Ahmed - 12 Years - Active"
        s1.textSize = 18f
        layout.addView(s1)
        val s2 = TextView(this)
        s2.text = "2. Bilal - 15 Years - Active"
        s2.textSize = 18f
        layout.addView(s2)
        val s3 = TextView(this)
        s3.text = "3. Usman - 10 Years - New"
        s3.textSize = 18f
        layout.addView(s3)
        setContentView(layout)
    }
}
