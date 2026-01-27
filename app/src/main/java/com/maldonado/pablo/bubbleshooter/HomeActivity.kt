package com.maldonado.pablo.bubbleshooter

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.animation.AnimationUtils
import android.widget.Button
import android.widget.ImageButton
import android.widget.ImageView
import androidx.appcompat.app.AppCompatActivity
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.firebase.auth.FirebaseAuth
import com.maldonado.pablo.bubbleshooter.auth.Login

class HomeActivity : AppCompatActivity() {

    private val prefs by lazy { Prefs(this) }

    private lateinit var btnConnect: Button
    private lateinit var btnLogout: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home)

        val logo = findViewById<ImageView>(R.id.imgLogo)
        val btnPlay = findViewById<Button>(R.id.btnPlay)
        btnConnect = findViewById(R.id.btnConnect)
        btnLogout = findViewById(R.id.btnLogout)

        val btnAvatar = findViewById<ImageButton>(R.id.btnAvatar)
        val btnShop = findViewById<ImageButton>(R.id.btnShop)
        // ✅ Cambio: Ahora referenciamos btnHistory en lugar de btnAchievements
        val btnHistory = findViewById<ImageButton>(R.id.btnHistory)
        val btnSettings = findViewById<ImageButton>(R.id.btnSettings)

        // ---- Animaciones ----
        val animEnterUp = AnimationUtils.loadAnimation(this, R.anim.enter_up)
        val animBounce = AnimationUtils.loadAnimation(this, R.anim.bounce_click)
        val animPulse = AnimationUtils.loadAnimation(this, R.anim.pulse_infinite)
        val animFloat = AnimationUtils.loadAnimation(this, R.anim.float_logo)

        logo.startAnimation(animEnterUp)
        logo.postDelayed({ logo.startAnimation(animFloat) }, 900)

        btnPlay.postDelayed({ btnPlay.startAnimation(animEnterUp) }, 100)
        btnConnect.postDelayed({ btnConnect.startAnimation(animEnterUp) }, 200)
        btnLogout.postDelayed({ btnLogout.startAnimation(animEnterUp) }, 200)
        btnAvatar.postDelayed({ btnAvatar.startAnimation(animEnterUp) }, 300)
        btnShop.postDelayed({ btnShop.startAnimation(animEnterUp) }, 400)
        // ✅ Animación para el botón de historial
        btnHistory.postDelayed({ btnHistory.startAnimation(animEnterUp) }, 500)
        btnSettings.postDelayed({ btnSettings.startAnimation(animEnterUp) }, 600)

        btnPlay.postDelayed({ btnPlay.startAnimation(animPulse) }, 1100)

        fun View.bounceAction(action: () -> Unit) {
            startAnimation(animBounce)
            postDelayed({ action() }, 140)
        }

        // ---- Navegación ----
        btnPlay.setOnClickListener {
            it.bounceAction { startActivity(Intent(this, LevelSelectActivity::class.java)) }
        }

        btnConnect.setOnClickListener {
            it.bounceAction { startActivity(Intent(this, Login::class.java)) }
        }

        btnLogout.setOnClickListener {
            it.bounceAction { logoutAndGoToLogin() }
        }

        btnAvatar.setOnClickListener {
            it.bounceAction { startActivity(Intent(this, AvatarActivity::class.java)) }
        }

        btnShop.setOnClickListener {
            it.bounceAction { startActivity(Intent(this, ShopActivity::class.java)) }
        }

        // ✅ Nueva navegación al Historial de Partidas
        btnHistory.setOnClickListener {
            it.bounceAction { startActivity(Intent(this, HistoryActivity::class.java)) }
        }

        btnSettings.setOnClickListener {
            it.bounceAction { startActivity(Intent(this, SettingsActivity::class.java)) }
        }

        updateSessionUI()
    }

    override fun onResume() {
        super.onResume()
        updateSessionUI()
    }

    private fun updateSessionUI() {
        val logged = FirebaseAuth.getInstance().currentUser != null
        btnConnect.visibility = if (logged) View.GONE else View.VISIBLE
        btnLogout.visibility = if (logged) View.VISIBLE else View.GONE
    }

    private fun logoutAndGoToLogin() {
        FirebaseAuth.getInstance().signOut()
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestEmail()
            .build()
        val gsc = GoogleSignIn.getClient(this, gso)
        gsc.signOut().addOnCompleteListener {
            prefs.logout()
            val i = Intent(this, Login::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
            startActivity(i)
            finish()
        }
    }
}