package com.nska.app

import android.app.Activity
import android.content.Context
import android.content.Intent

object AppRoutes {
    fun openScreen(context: Context, target: Class<out Activity>) {
        context.startActivity(Intent(context, target))
    }

    fun openAttendance(context: Context) {
        // Replace with your actual AttendanceActivity once verified in repo
        openScreen(context, MainActivity::class.java)
    }

    fun openFees(context: Context) {
        // Replace with your actual FeesActivity once verified in repo
        openScreen(context, MainActivity::class.java)
    }
}
