package com.nska.app

import android.app.Activity
import android.content.Context
import android.content.Intent

object AppRoutes {
    fun openScreen(context: Context, target: Class<out Activity>) {
        context.startActivity(Intent(context, target))
    }

    fun openAttendance(context: Context) {
        openScreen(context, MarkAttendanceActivity::class.java)
    }

    fun openFees(context: Context) {
        openScreen(context, FeeManagementActivity::class.java)
    }
}
