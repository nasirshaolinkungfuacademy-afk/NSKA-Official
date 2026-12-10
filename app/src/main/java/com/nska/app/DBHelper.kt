package com.nska.app

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class DBHelper(context: Context) : SQLiteOpenHelper(context, "UniversalWarrior.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE students(id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT, phone TEXT, belt TEXT, fee TEXT, date TEXT)")
        db.execSQL("CREATE TABLE fees(id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT, amount TEXT, date TEXT)")
        db.execSQL("CREATE TABLE attendance(id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT, date TEXT, status TEXT)")
        db.execSQL("CREATE TABLE equipment(id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT, qty TEXT)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS students")
        db.execSQL("DROP TABLE IF EXISTS fees")
        db.execSQL("DROP TABLE IF EXISTS attendance")
        db.execSQL("DROP TABLE IF EXISTS equipment")
        onCreate(db)
    }

    fun addStudent(name: String, phone: String, belt: String, fee: String, date: String): Boolean {
        val db = writableDatabase
        val r = db.execSQL("INSERT INTO students(name, phone, belt, fee, date) VALUES('$name','$phone','$belt','$fee','$date')")
        return true
    }

    fun getStudents(): ArrayList<String> {
        val list = ArrayList<String>()
        val db = readableDatabase
        val c = db.rawQuery("SELECT * FROM students", null)
        while (c.moveToNext()) {
            list.add("${c.getString(1)} | ${c.getString(3)} | ${c.getString(4)}")
        }
        c.close()
        return list
    }

    fun addFee(name: String, amount: String, date: String): Boolean {
        val db = writableDatabase
        db.execSQL("INSERT INTO fees(name, amount, date) VALUES('$name','$amount','$date')")
        return true
    }

    fun getFees(): ArrayList<String> {
        val list = ArrayList<String>()
        val db = readableDatabase
        val c = db.rawQuery("SELECT * FROM fees", null)
        while (c.moveToNext()) {
            list.add("${c.getString(1)} | Rs ${c.getString(2)} | ${c.getString(3)}")
        }
        c.close()
        return list
    }

    fun addAttendance(name: String, date: String, status: String): Boolean {
        val db = writableDatabase
        db.execSQL("INSERT INTO attendance(name, date, status) VALUES('$name','$date','$status')")
        return true
    }

    fun getAttendance(): ArrayList<String> {
        val list = ArrayList<String>()
        val db = readableDatabase
        val c = db.rawQuery("SELECT * FROM attendance", null)
        while (c.moveToNext()) {
            list.add("${c.getString(1)} | ${c.getString(2)} | ${c.getString(3)}")
        }
        c.close()
        return list
    }

    fun addEquipment(name: String, qty: String): Boolean {
        val db = writableDatabase
        db.execSQL("INSERT INTO equipment(name, qty) VALUES('$name','$qty')")
        return true
    }

    fun getEquipment(): ArrayList<String> {
        val list = ArrayList<String>()
        val db = readableDatabase
        val c = db.rawQuery("SELECT * FROM equipment", null)
        while (c.moveToNext()) {
            list.add("${c.getString(1)} | Qty: ${c.getString(2)}")
        }
        c.close()
        return list
    }
}
