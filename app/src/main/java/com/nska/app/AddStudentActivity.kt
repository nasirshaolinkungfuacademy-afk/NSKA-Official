package com.nska.app

import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class AddStudentActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_student)

        val etName = findViewById<EditText>(R.id.etName)
        val etFather = findViewById<EditText>(R.id.etFather)
        val etPhone = findViewById<EditText>(R.id.etPhone)
        val spinnerBelt = findViewById<Spinner>(R.id.spinnerBelt)
        val spinnerRank = findViewById<Spinner>(R.id.spinnerRank)
        val etFee = findViewById<EditText>(R.id.etFee)
        val etPaid = findViewById<EditText>(R.id.etPaid)
        val btnSave = findViewById<Button>(R.id.btnSave)

        val belts = arrayOf("White", "Yellow", "Green", "Blue", "Brown", "Black")
        spinnerBelt.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, belts)

        val ranks = arrayOf("Rank 1", "Rank 2", "Rank 3", "Rank 4", "Rank 5")
        spinnerRank.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, ranks)

        btnSave.setOnClickListener {
            val
