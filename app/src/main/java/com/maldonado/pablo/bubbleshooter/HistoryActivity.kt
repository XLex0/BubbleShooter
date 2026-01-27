package com.maldonado.pablo.bubbleshooter

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ProgressBar
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth

class HistoryActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_history)

        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: "guest"
        val cloud = CloudProgress()

        val rv = findViewById<RecyclerView>(R.id.rvHistory)
        val loader = findViewById<ProgressBar>(R.id.loaderHistory)
        val btnBack = findViewById<Button>(R.id.btnBackHistory)

        rv.layoutManager = LinearLayoutManager(this)

        // ✅ Cargamos el historial personalizado del jugador
        cloud.getMatchHistory(uid) { list ->
            loader.visibility = View.GONE
            rv.adapter = MatchAdapter(list)
        }

        btnBack.setOnClickListener { finish() }
    }
}