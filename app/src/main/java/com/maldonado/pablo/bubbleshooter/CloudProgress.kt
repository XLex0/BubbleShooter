package com.maldonado.pablo.bubbleshooter

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions

class CloudProgress(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    private fun doc(uid: String) = db.collection("players").document(uid)

    fun ensureUserDoc(uid: String) {
        db.runTransaction { tr ->
            val ref = doc(uid)
            val snap = tr.get(ref)

            if (!snap.exists()) {
                // ✅ Crear por primera vez
                tr.set(
                    ref,
                    mapOf(
                        "unlockedLevel" to 1,
                        "totalScore" to 0,
                        "bestScores" to emptyMap<String, Any>(),
                        "coins" to 0,
                        "items" to mapOf("bomb" to 0, "rainbow" to 0)
                    )
                )
            } else {
                // ✅ Si existe, solo completar campos faltantes (sin resetear)
                val updates = HashMap<String, Any>()

                if (!snap.contains("unlockedLevel")) updates["unlockedLevel"] = 1
                if (!snap.contains("totalScore")) updates["totalScore"] = 0
                if (!snap.contains("bestScores")) updates["bestScores"] = emptyMap<String, Any>()
                if (!snap.contains("coins")) updates["coins"] = 0

                if (!snap.contains("items")) {
                    updates["items"] = mapOf("bomb" to 0, "rainbow" to 0)
                } else {
                    val items = snap.get("items") as? Map<*, *> ?: emptyMap<Any, Any>()
                    val missingItems = HashMap<String, Any>()
                    if (!items.containsKey("bomb")) missingItems["bomb"] = 0
                    if (!items.containsKey("rainbow")) missingItems["rainbow"] = 0
                    if (missingItems.isNotEmpty()) updates["items"] = itemsToMerged(items, missingItems)
                }

                if (updates.isNotEmpty()) {
                    tr.set(ref, updates, SetOptions.merge())
                }
            }
        }
    }

    private fun itemsToMerged(oldItems: Map<*, *>, add: Map<String, Any>): Map<String, Any> {
        val out = HashMap<String, Any>()
        for ((k, v) in oldItems) {
            if (k != null) out[k.toString()] = v as Any
        }
        out.putAll(add)
        return out
    }

    fun load(
        uid: String,
        onOk: (unlocked: Int, best: Map<Int, Int>, total: Int) -> Unit,
        onErr: (Exception) -> Unit
    ) {
        doc(uid).get()
            .addOnSuccessListener { snap ->
                val unlocked = (snap.getLong("unlockedLevel") ?: 1L).toInt().coerceAtLeast(1)
                val total = (snap.getLong("totalScore") ?: 0L).toInt().coerceAtLeast(0)

                val raw = snap.get("bestScores") as? Map<*, *> ?: emptyMap<Any, Any>()
                val best = raw.mapNotNull { (k, v) ->
                    val level = k.toString().toIntOrNull() ?: return@mapNotNull null
                    val score = when (v) {
                        is Number -> v.toInt()
                        else -> v.toString().toIntOrNull()
                    } ?: 0
                    level to score.coerceAtLeast(0)
                }.toMap()

                onOk(unlocked, best, total)
            }
            .addOnFailureListener(onErr)
    }

    fun updateUnlockedIfHigher(uid: String, newUnlocked: Int) {
        db.runTransaction { tr ->
            val ref = doc(uid)
            val snap = tr.get(ref)
            val cur = (snap.getLong("unlockedLevel") ?: 1L).toInt().coerceAtLeast(1)
            val best = maxOf(cur, newUnlocked.coerceAtLeast(1))
            tr.set(ref, mapOf("unlockedLevel" to best), SetOptions.merge())
        }
    }

    fun updateBestScoreIfHigher(uid: String, level: Int, score: Int) {
        val lvlKey = level.toString()
        db.runTransaction { tr ->
            val ref = doc(uid)
            val snap = tr.get(ref)
            val bestScores = snap.get("bestScores") as? Map<*, *> ?: emptyMap<Any, Any>()
            val cur = (bestScores[lvlKey] as? Number)?.toInt()
                ?: bestScores[lvlKey]?.toString()?.toIntOrNull()
                ?: 0

            if (score > cur) {
                tr.set(ref, mapOf("bestScores" to mapOf(lvlKey to score)), SetOptions.merge())
            }
        }
    }

    fun addToTotalScore(uid: String, add: Int) {
        doc(uid).set(
            mapOf("totalScore" to FieldValue.increment(add.toLong())),
            SetOptions.merge()
        )
    }
    fun loadShop(uid: String, onOk: (coins: Int, bomb: Int, rainbow: Int) -> Unit, onErr: (Exception) -> Unit) {
        doc(uid).get()
            .addOnSuccessListener { snap ->
                val coins = (snap.getLong("coins") ?: 0L).toInt().coerceAtLeast(0)
                val items = snap.get("items") as? Map<*, *> ?: emptyMap<Any, Any>()
                val bomb = (items["bomb"] as? Number)?.toInt() ?: 0
                val rainbow = (items["rainbow"] as? Number)?.toInt() ?: 0
                onOk(coins, bomb.coerceAtLeast(0), rainbow.coerceAtLeast(0))
            }
            .addOnFailureListener(onErr)
    }

    fun buyItem(uid: String, item: String, price: Int, onOk: () -> Unit, onNoMoney: () -> Unit, onErr: (Exception) -> Unit) {
        db.runTransaction { tr ->
            val ref = doc(uid)
            val snap = tr.get(ref)

            val coins = (snap.getLong("coins") ?: 0L).toInt().coerceAtLeast(0)
            if (coins < price) return@runTransaction "NO_MONEY"

            val items = snap.get("items") as? Map<*, *> ?: emptyMap<Any, Any>()
            val cur = (items[item] as? Number)?.toInt() ?: 0

            tr.set(ref, mapOf("coins" to (coins - price)), SetOptions.merge())
            tr.set(ref, mapOf("items" to mapOf(item to (cur + 1))), SetOptions.merge())
            "OK"
        }.addOnSuccessListener { result ->
            if (result == "OK") onOk() else onNoMoney()
        }.addOnFailureListener(onErr)
    }

    fun saveAvatarCloud(uid: String, name: String, color: Int, type: Int) {
        val data = mapOf(
            "playerName" to name,
            "avatarColor" to color,
            "avatarType" to type
        )
        doc(uid).set(data, SetOptions.merge())
    }

    fun loadAvatarCloud(uid: String, onOk: (String, Int, Int) -> Unit, onErr: (Exception) -> Unit) {
        doc(uid).get()
            .addOnSuccessListener { snap ->
                val name = snap.getString("playerName") ?: "Jugador"
                val color = (snap.getLong("avatarColor") ?: 0L).toInt()
                val type = (snap.getLong("avatarType") ?: 0L).toInt()
                onOk(name, color, type)
            }
            .addOnFailureListener(onErr)
    }
    fun saveMatchToHistory(uid: String, level: Int, score: Int, stars: Int) {
        if (uid == "guest") return

        // Referencia: users -> {ID_USUARIO} -> history -> {ID_PARTIDA_AUTO}
        val historyRef = db.collection("users").document(uid).collection("history")

        val match = MatchHistory(level, score, stars, System.currentTimeMillis())

        historyRef.add(match)
            .addOnSuccessListener {
                // Confirmación de guardado en la nube
            }
            .addOnFailureListener { e ->
                // Error de conexión o permisos
            }
    }

    // 2. Obtener la lista de partidas pasadas
    fun getMatchHistory(uid: String, callback: (List<MatchHistory>) -> Unit) {
        if (uid == "guest") {
            callback(emptyList())
            return
        }
        db.collection("users").document(uid).collection("history")
            .orderBy("date", com.google.firebase.firestore.Query.Direction.DESCENDING)
            .get()
            .addOnSuccessListener { result ->
                val list = result.toObjects(MatchHistory::class.java)
                callback(list)
            }
            .addOnFailureListener { callback(emptyList()) }
    }
    fun resetCloudProgress(uid: String, callback: (Boolean) -> Unit) {
        val userDoc = db.collection("users").document(uid)

        // Reseteamos los valores principales a su estado inicial
        val updates = mapOf(
            "bestScore" to 0,
            "unlockedLevel" to 1,
            "totalScore" to 0
        )

        userDoc.update(updates)
            .addOnSuccessListener {
                // Opcional: Borrar la subcolección 'history' para una limpieza total
                callback(true)
            }
            .addOnFailureListener { callback(false) }
    }
}
