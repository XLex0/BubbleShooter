package com.maldonado.pablo.bubbleshooter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.*

class MatchAdapter(private val history: List<MatchHistory>) :
    RecyclerView.Adapter<MatchAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val txtLevel: TextView = view.findViewById(R.id.txtMatchLevel)
        val txtScore: TextView = view.findViewById(R.id.txtMatchScore)
        val txtStars: TextView = view.findViewById(R.id.txtMatchStars)
        val txtDate: TextView = view.findViewById(R.id.txtMatchDate)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_match, parent, false)
        return ViewHolder(v)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val m = history[position]
        holder.txtLevel.text = "Nivel ${m.level}"
        holder.txtScore.text = "Puntaje: ${m.score}"
        holder.txtStars.text = "⭐".repeat(m.stars)

        val sdf = SimpleDateFormat("dd/MM/yy HH:mm", Locale.getDefault())
        holder.txtDate.text = sdf.format(Date(m.date))
    }

    override fun getItemCount() = history.size
}