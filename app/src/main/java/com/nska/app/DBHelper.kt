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
