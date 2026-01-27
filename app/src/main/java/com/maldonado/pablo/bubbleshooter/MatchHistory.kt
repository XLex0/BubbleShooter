package com.maldonado.pablo.bubbleshooter

data class MatchHistory(
    val level: Int = 0,
    val score: Int = 0,
    val stars: Int = 0, // Añadimos las estrellas (0 a 3)
    val date: Long = System.currentTimeMillis()
)