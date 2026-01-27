package com.maldonado.pablo.bubbleshooter

import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth

class ShopActivity : AppCompatActivity() {

    private lateinit var cloud: CloudProgress
    private lateinit var uid: String

    private lateinit var txtCoins: TextView
    private lateinit var txtBombOwned: TextView
    private lateinit var txtRainbowOwned: TextView

    private lateinit var btnBuyBomb: Button
    private lateinit var btnBuyRainbow: Button
    private lateinit var btnBack: Button

    private val bombPrice = 50
    private val rainbowPrice = 80

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_shop)

        uid = FirebaseAuth.getInstance().currentUser?.uid ?: "guest"
        cloud = CloudProgress()

        txtCoins = findViewById(R.id.txtCoins)
        txtBombOwned = findViewById(R.id.txtBombOwned)
        txtRainbowOwned = findViewById(R.id.txtRainbowOwned)

        btnBuyBomb = findViewById(R.id.btnBuyBomb)
        btnBuyRainbow = findViewById(R.id.btnBuyRainbow)
        btnBack = findViewById(R.id.btnBack)

        if (uid == "guest") {
            Toast.makeText(this, "Inicia sesión para usar la tienda", Toast.LENGTH_LONG).show()
            btnBuyBomb.isEnabled = false
            btnBuyRainbow.isEnabled = false
        } else {
            cloud.ensureUserDoc(uid)
            loadShopUi()
        }

        btnBuyBomb.setOnClickListener {
            buy(item = "bomb", price = bombPrice, successMsg = "Compraste Bomba 💣")
        }

        btnBuyRainbow.setOnClickListener {
            buy(item = "rainbow", price = rainbowPrice, successMsg = "Compraste Arcoíris 🌈")
        }

        btnBack.setOnClickListener { finish() }
    }

    private fun setLoading(loading: Boolean) {
        btnBuyBomb.isEnabled = !loading && uid != "guest"
        btnBuyRainbow.isEnabled = !loading && uid != "guest"
        btnBack.isEnabled = !loading
    }

    private fun loadShopUi() {
        setLoading(true)
        cloud.loadShop(
            uid,
            onOk = { coins, bomb, rainbow ->
                txtCoins.text = "Monedas: $coins"
                txtBombOwned.text = "Tienes: $bomb"
                txtRainbowOwned.text = "Tienes: $rainbow"

                // opcional: desactivar si no alcanza
                btnBuyBomb.isEnabled = coins >= bombPrice
                btnBuyRainbow.isEnabled = coins >= rainbowPrice

                setLoading(false)
            },
            onErr = { e ->
                Toast.makeText(this, "Error cargando tienda: ${e.message}", Toast.LENGTH_LONG).show()
                setLoading(false)
            }
        )
    }

    private fun buy(item: String, price: Int, successMsg: String) {
        if (uid == "guest") return

        setLoading(true)
        cloud.buyItem(
            uid = uid,
            item = item,
            price = price,
            onOk = {
                Toast.makeText(this, successMsg, Toast.LENGTH_SHORT).show()
                loadShopUi()
            },
            onNoMoney = {
                Toast.makeText(this, "No tienes monedas suficientes", Toast.LENGTH_SHORT).show()
                loadShopUi()
            },
            onErr = { e ->
                Toast.makeText(this, "Error comprando: ${e.message}", Toast.LENGTH_LONG).show()
                setLoading(false)
            }
        )
    }
}
