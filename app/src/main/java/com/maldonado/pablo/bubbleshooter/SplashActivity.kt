package com.maldonado.pablo.bubbleshooter

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.animation.AnimationUtils
import android.widget.ImageView
import androidx.appcompat.app.AppCompatActivity
import com.maldonado.pablo.bubbleshooter.auth.Login

class SplashActivity : AppCompatActivity() {

    private val prefs by lazy { Prefs(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)

        val logo = findViewById<ImageView>(R.id.imgLogo)
        val anim = AnimationUtils.loadAnimation(this, R.anim.fade_scale)
        logo.startAnimation(anim)

        Handler(Looper.getMainLooper()).postDelayed({
            val next = if (prefs.isLoggedIn) HomeActivity::class.java else Login::class.java
            startActivity(Intent(this, next))
            finish()
        }, 1500)
    }
}
