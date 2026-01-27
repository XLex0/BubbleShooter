package com.maldonado.pablo.bubbleshooter

import android.content.Intent
import android.os.Bundle
import android.view.animation.AnimationUtils
import android.widget.Button
import android.widget.ImageButton
import android.widget.ImageView
import androidx.appcompat.app.AppCompatActivity
import com.maldonado.pablo.bubbleshooter.auth.Login

class HomeActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home)

        // ELEMENTOS DE LA UI
        val logo = findViewById<ImageView>(R.id.imgLogo)
        val btnPlay = findViewById<Button>(R.id.btnPlay)
        val btnConnect = findViewById<Button>(R.id.btnConnect)
        val btnAvatar = findViewById<ImageButton>(R.id.btnAvatar)
        val btnShop = findViewById<ImageButton>(R.id.btnShop)
        val btnAchievements = findViewById<ImageButton>(R.id.btnAchievements)
        val btnSettings = findViewById<ImageButton>(R.id.btnSettings)

        // ANIMACIONES
        val animEnterScale = AnimationUtils.loadAnimation(this, R.anim.enter_up)      // tu animación previa
        val animEnterUp = AnimationUtils.loadAnimation(this, R.anim.enter_up)
        val animBounce = AnimationUtils.loadAnimation(this, R.anim.bounce_click)
        val animPulse = AnimationUtils.loadAnimation(this, R.anim.pulse_infinite)
        val animFloat = AnimationUtils.loadAnimation(this, R.anim.float_logo)

        // 1️⃣ ANIMACIÓN DEL LOGO: escala + fade y luego flotar
        logo.startAnimation(animEnterScale)
        logo.postDelayed({
            logo.startAnimation(animFloat)
        }, 900)

        // 2️⃣ ANIMACIÓN DE ENTRADA PARA LOS ELEMENTOS
        btnPlay.postDelayed({ btnPlay.startAnimation(animEnterUp) }, 100)
        btnConnect.postDelayed({ btnConnect.startAnimation(animEnterUp) }, 200)
        btnAvatar.postDelayed({ btnAvatar.startAnimation(animEnterUp) }, 300)
        btnShop.postDelayed({ btnShop.startAnimation(animEnterUp) }, 400)
        btnAchievements.postDelayed({ btnAchievements.startAnimation(animEnterUp) }, 500)
        btnSettings.postDelayed({ btnSettings.startAnimation(animEnterUp) }, 600)

        // 3️⃣ EFECTO PULSO EN EL BOTÓN "JUGAR"
        btnPlay.postDelayed({
            btnPlay.startAnimation(animPulse)
        }, 1100)

        // EXTENSIÓN PARA APLICAR "BOUNCE + ACCIÓN"
        fun <T> T.bounceAction(action: () -> Unit) where T : android.view.View {
            this.startAnimation(animBounce)
            this.postDelayed({ action() }, 140)
        }

        // 4️⃣ CLICK LISTENERS PROFESIONALES
        btnPlay.setOnClickListener {
            it.bounceAction {
                startActivity(Intent(this, LevelSelectActivity::class.java))
            }
        }

        btnConnect.setOnClickListener {
            it.bounceAction {
                startActivity(Intent(this, Login::class.java))
                finish()
            }
        }

        btnAvatar.setOnClickListener {
            it.bounceAction {
                startActivity(Intent(this, AvatarActivity::class.java))
            }
        }

        btnShop.setOnClickListener {
            it.bounceAction {
                startActivity(Intent(this, ShopActivity::class.java))
            }
        }

        btnAchievements.setOnClickListener {
            it.bounceAction {
                startActivity(Intent(this, AchievementsActivity::class.java))
            }
        }

        btnSettings.setOnClickListener {
            it.bounceAction {
                startActivity(Intent(this, SettingsActivity::class.java))
            }
        }
    }
}
