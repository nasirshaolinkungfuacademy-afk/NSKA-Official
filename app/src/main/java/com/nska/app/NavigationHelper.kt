package com.nska.app.ui

import android.app.Activity
import android.content.Intent
import android.widget.Toast
import com.nska.app.AcademyDashboardActivity
import com.nska.app.AttendanceHistoryActivity
import com.nska.app.FeeCollectionActivity
import com.nska.app.LeaderboardActivity
import com.nska.app.MarkAttendanceActivity
import com.nska.app.NoticeBoardActivity
import com.nska.app.StudentDirectoryActivity
import com.nska.app.TournamentCampActivity

object AppRoutes {
    fun openScreen(activity: Activity, target: Class<out Activity>) = launch(activity, target)

    fun openHome(activity: Activity) = launch(activity, AcademyDashboardActivity::class.java)
    fun openStudents(activity: Activity) = launch(activity, StudentDirectoryActivity::class.java)
    fun openAttendance(activity: Activity) = launch(activity, MarkAttendanceActivity::class.java)
    fun openAttendanceHistory(activity: Activity) = launch(activity, AttendanceHistoryActivity::class.java)
    fun openFees(activity: Activity) = launch(activity, FeeCollectionActivity::class.java)
    fun openQuests(activity: Activity) = launch(activity, DailyQuestsActivity::class.java)
    fun openLeaderboard(activity: Activity) = launch(activity, LeaderboardActivity::class.java)
    fun openSettings(activity: Activity) = launch(activity, AcademySettingsActivity::class.java)
    fun openHelpSupport(activity: Activity) = launch(activity, HelpSupportActivity::class.java)
    fun openNoticeBoard(activity: Activity) = launch(activity, NoticeBoardActivity::class.java)
    fun openTournamentCamp(activity: Activity) = launch(activity, TournamentCampActivity::class.java)

    private fun launch(activity: Activity, target: Class<out Activity>) {
        runCatching {
            activity.startActivity(Intent(activity, target))
        }.onFailure { e ->
            Toast.makeText(
                activity,
                "Open nahi ho saka (${target.simpleName}): ${e.localizedMessage}",
                Toast.LENGTH_LONG
            ).show()
        }
    }
}
