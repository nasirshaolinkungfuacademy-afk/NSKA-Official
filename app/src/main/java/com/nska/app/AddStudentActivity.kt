package com.nska.app

import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.ListView
import androidx.appcompat.app.AppCompatActivity

class ViewStudentsActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_view_students)
        val list = findViewById<ListView>(R.id.listStudents)
        val names = DataHelper.students.map { "${it.name} - ${it.belt} - Fee: ${it.fee}" }
        list.adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, names)
    }
}
