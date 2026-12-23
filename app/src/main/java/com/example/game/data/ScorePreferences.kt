package com.example.game.data

import android.content.Context
import com.example.game.model.GameMode

/** Lightweight SharedPreferences store for persistent match scores and sound preference. */
class ScorePreferences(context: Context) {

  private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

  fun loadScores(mode: GameMode): List<Int> {
    val prefix = if (mode == GameMode.VS_AI) "ai_score_" else "pnp_score_"
    return (0..3).map { idx -> prefs.getInt("$prefix$idx", 0) }
  }

  fun saveScores(mode: GameMode, scores: List<Int>) {
    val prefix = if (mode == GameMode.VS_AI) "ai_score_" else "pnp_score_"
    prefs.edit().apply {
      scores.forEachIndexed { idx, value -> putInt("$prefix$idx", value) }
      apply()
    }
  }

  fun loadRoundsPlayed(mode: GameMode): Int {
    val key = if (mode == GameMode.VS_AI) "ai_rounds" else "pnp_rounds"
    return prefs.getInt(key, 0)
  }

  fun saveRoundsPlayed(mode: GameMode, count: Int) {
    val key = if (mode == GameMode.VS_AI) "ai_rounds" else "pnp_rounds"
    prefs.edit().putInt(key, count).apply()
  }

  fun isSoundEnabled(): Boolean = prefs.getBoolean(KEY_SOUND, true)

  fun setSoundEnabled(enabled: Boolean) {
    prefs.edit().putBoolean(KEY_SOUND, enabled).apply()
  }

  fun loadLastMode(): GameMode {
    val raw = prefs.getString(KEY_LAST_MODE, GameMode.VS_AI.name)
    return try {
      GameMode.valueOf(raw ?: GameMode.VS_AI.name)
    } catch (_: Exception) {
      GameMode.VS_AI
    }
  }

  fun saveLastMode(mode: GameMode) {
    prefs.edit().putString(KEY_LAST_MODE, mode.name).apply()
  }

  companion object {
    private const val PREFS_NAME = "pen_fight_prefs"
    private const val KEY_SOUND = "sound_enabled"
    private const val KEY_LAST_MODE = "last_mode"
  }
}
