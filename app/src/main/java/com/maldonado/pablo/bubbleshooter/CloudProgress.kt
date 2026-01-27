package com.maldonado.pablo.bubbleshooter

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions

class CloudProgress(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    private fun doc(uid: String) = db.collection("players").document(uid)

    fun ensureUserDoc(uid: String) {
        doc(uid).set(
            mapOf(
                "unlockedLevel" to 1,
                "totalScore" to 0,
                "bestScores" to emptyMap<String, Any>()
            ),
            SetOptions.merge()
        )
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
}
