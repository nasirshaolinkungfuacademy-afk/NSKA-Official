package com.nska.app

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth

class SplashActivity : AppCompatActivity() {

    private val splashHandler = Handler(Looper.getMainLooper())
    private val splashRunnable = Runnable {
        if (isFinishing || isDestroyed) return@Runnable

        val currentUser = FirebaseAuth.getInstance().currentUser
        val nextActivity = if (currentUser != null) {
            DataHelper.ensureCurrentOwner()
            MainActivity::class.java
        } else {
            DataHelper.resetOwnerTracking()
            LoginActivity::class.java
        }

        startActivity(Intent(this, nextActivity))
        finish()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)
        splashHandler.postDelayed(splashRunnable, 2000L)
    }

    override fun onDestroy() {
        splashHandler.removeCallbacks(splashRunnable)
        super.onDestroy()
    }
}
