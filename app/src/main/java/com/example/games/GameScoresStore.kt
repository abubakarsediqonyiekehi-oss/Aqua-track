package com.example.games

import android.content.Context
import android.content.SharedPreferences

class GameScoresStore(context: Context) {
    private val prefs: SharedPreferences = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    fun getDropletBest(): Int = prefs.getInt(KEY_DROPLET_BEST, 0)

    fun saveDropletScore(score: Int): Int {
        val best = maxOf(getDropletBest(), score)
        prefs.edit().putInt(KEY_DROPLET_BEST, best).apply()
        return best
    }

    fun getMemoryBestMoves(gridKey: String): Int =
        prefs.getInt("${KEY_MEMORY_BEST_PREFIX}$gridKey", 0)

    fun saveMemoryMoves(gridKey: String, moves: Int): Int {
        val current = getMemoryBestMoves(gridKey)
        val best = if (current == 0 || moves < current) moves else current
        prefs.edit().putInt("${KEY_MEMORY_BEST_PREFIX}$gridKey", best).apply()
        return best
    }

    fun getTicTacToeWins(): Int = prefs.getInt(KEY_TTT_WINS, 0)

    fun incrementTicTacToeWins(): Int {
        val next = getTicTacToeWins() + 1
        prefs.edit().putInt(KEY_TTT_WINS, next).apply()
        return next
    }

    fun get2048Best(): Int = prefs.getInt(KEY_2048_BEST, 0)

    fun save2048Score(score: Int): Int {
        val best = maxOf(get2048Best(), score)
        prefs.edit().putInt(KEY_2048_BEST, best).apply()
        return best
    }

    private companion object {
        const val PREFS_NAME = "aquatrack_game_scores"
        const val KEY_DROPLET_BEST = "droplet_best"
        const val KEY_MEMORY_BEST_PREFIX = "memory_best_"
        const val KEY_TTT_WINS = "ttt_wins"
        const val KEY_2048_BEST = "merge_2048_best"
    }
}
