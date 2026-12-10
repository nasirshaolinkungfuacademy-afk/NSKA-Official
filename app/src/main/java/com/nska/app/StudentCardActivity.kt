package com.nska.app

import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class StudentCardActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_student_card)
        val s = DataHelper.students.firstOrNull()
        if (s != null) {
            findViewById<TextView>(R.id.tvCardName).text = "Name: ${s.name}"
            findViewById<TextView>(R.id.tvCardFather).text = "Father: ${s.father}"
            findViewById<TextView>(R.id.tvCardBelt).text = "Belt: ${s.belt}"
            findViewById<TextView>(R.id.tvCardPhone).text = "Phone: ${s.phone}"
        } else {
            findViewById<TextView>(R.id.tvCardName).text = "Koi Student Nahi - Pehle Add Karein"
        }
    }
}
