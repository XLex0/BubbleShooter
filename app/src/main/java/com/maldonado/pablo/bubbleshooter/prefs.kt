package com.maldonado.pablo.bubbleshooter

import android.content.Context

class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("game_prefs", Context.MODE_PRIVATE)

    var musicOn: Boolean
        get() = sp.getBoolean("musicOn", true)
        set(v) = sp.edit().putBoolean("musicOn", v).apply()

    var sfxOn: Boolean
        get() = sp.getBoolean("sfxOn", true)
        set(v) = sp.edit().putBoolean("sfxOn", v).apply()

    var difficulty: Int
        get() = sp.getInt("difficulty", 1) // 0 easy, 1 normal, 2 hard
        set(v) = sp.edit().putInt("difficulty", v).apply()

    var playerName: String
        get() = sp.getString("playerName", "Jugador") ?: "Jugador"
        set(v) = sp.edit().putString("playerName", v).apply()

    var avatarColor: Int
        get() = sp.getInt("avatarColor", 0) // 0 red,1 blue,2 green
        set(v) = sp.edit().putInt("avatarColor", v).apply()

    var unlockedLevel: Int
        get() = sp.getInt("unlockedLevel", 1)
        set(v) = sp.edit().putInt("unlockedLevel", v).apply()

    fun resetProgress() {
        sp.edit().clear().apply()
    }
}