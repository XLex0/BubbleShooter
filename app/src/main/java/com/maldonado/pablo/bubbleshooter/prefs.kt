package com.maldonado.pablo.bubbleshooter

import android.content.Context

class Prefs(context: Context) {

    private val sp = context.getSharedPreferences("game_prefs", Context.MODE_PRIVATE)

    // -------------------------
    // ✅ Sesión (para Splash/Login)
    // -------------------------
    var isLoggedIn: Boolean
        get() = sp.getBoolean("isLoggedIn", false)
        set(v) = sp.edit().putBoolean("isLoggedIn", v).apply()

    // Si usas login real, puedes guardar un id/email
    var userId: String
        get() = sp.getString("userId", "") ?: ""
        set(v) = sp.edit().putString("userId", v).apply()

    // -------------------------
    // Settings
    // -------------------------
    var musicOn: Boolean
        get() = sp.getBoolean("musicOn", true)
        set(v) = sp.edit().putBoolean("musicOn", v).apply()

    var sfxOn: Boolean
        get() = sp.getBoolean("sfxOn", true)
        set(v) = sp.edit().putBoolean("sfxOn", true).apply()
    // ^ si quieres que se guarde el valor real: cambia "true" por "v"
    // set(v) = sp.edit().putBoolean("sfxOn", v).apply()

    var difficulty: Int
        get() = sp.getInt("difficulty", 1) // 0 easy, 1 normal, 2 hard
        set(v) = sp.edit().putInt("difficulty", v.coerceIn(0, 2)).apply()

    // -------------------------
    // Perfil
    // -------------------------
    var playerName: String
        get() = sp.getString("playerName", "Jugador") ?: "Jugador"
        set(v) = sp.edit().putString("playerName", v.ifBlank { "Jugador" }).apply()

    var avatarType: Int
        get() = sp.getInt("avatarType", 0) // 0 gato, 1 perro, 2 pato
        set(v) = sp.edit().putInt("avatarType", v.coerceIn(0, 2)).apply()
    var avatarColor: Int
        get() = sp.getInt("avatarColor", 0) // 0 red,1 blue,2 green
        set(v) = sp.edit().putInt("avatarColor", v.coerceIn(0, 2)).apply()

    // -------------------------
    // Progreso
    // -------------------------
    var unlockedLevel: Int
        get() = sp.getInt("unlockedLevel", 1)
        set(v) = sp.edit().putInt("unlockedLevel", v.coerceAtLeast(1)).apply()

    // Best score por nivel (opcional pero pro)
    fun getBestScore(level: Int): Int =
        sp.getInt("bestScore_$level", 0)

    fun setBestScore(level: Int, score: Int) {
        val key = "bestScore_$level"
        val current = sp.getInt(key, 0)
        if (score > current) sp.edit().putInt(key, score).apply()
    }

    // -------------------------
    // ✅ Reset PRO (solo progreso)
    // -------------------------
    fun resetProgressOnly() {
        val editor = sp.edit()
        editor.remove("unlockedLevel")
        // Borra best scores
        for (lvl in 1..50) editor.remove("bestScore_$lvl") // ajusta 50 si tienes más/menos niveles
        editor.apply()
    }

    // Si de verdad quieres borrar todo (no recomendado para UX)
    fun resetAll() {
        sp.edit().clear().apply()
    }

    // Logout limpio
    fun logout() {
        isLoggedIn = false
        userId = ""
    }
}
