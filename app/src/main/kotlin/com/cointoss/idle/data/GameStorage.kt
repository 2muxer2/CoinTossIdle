package com.cointoss.idle.data

import android.content.Context
import com.cointoss.idle.model.GameProgress
import com.cointoss.idle.model.WidgetArenaState

class GameStorage(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadProgress(): GameProgress {
        val raw = prefs.getString(KEY_PROGRESS, null)
        return GameProgressSerializer.fromJsonString(raw)
    }

    fun saveProgress(progress: GameProgress, synchronous: Boolean = false) {
        val serialized = GameProgressSerializer.toJsonString(progress)
        val editor = prefs.edit().putString(KEY_PROGRESS, serialized)
        if (synchronous) {
            editor.commit()
        } else {
            editor.apply()
        }
    }

    fun loadWidgetArena(): WidgetArenaState {
        val raw = prefs.getString(KEY_WIDGET_ARENA, null)
        return GameProgressSerializer.widgetFromJsonString(raw)
    }

    fun saveWidgetArena(arena: WidgetArenaState, synchronous: Boolean = true) {
        val serialized = GameProgressSerializer.widgetToJsonString(arena)
        val editor = prefs.edit().putString(KEY_WIDGET_ARENA, serialized)
        if (synchronous) {
            editor.commit()
        } else {
            editor.apply()
        }
    }

    fun getLastUpdateCheckMs(): Long = prefs.getLong(KEY_LAST_UPDATE_CHECK_MS, 0L)

    fun setLastUpdateCheckMs(epochMs: Long) {
        prefs.edit().putLong(KEY_LAST_UPDATE_CHECK_MS, epochMs).apply()
    }

    companion object {
        private const val PREFS_NAME = "coin_toss_idle_prefs"
        private const val KEY_PROGRESS = "progress_json_v1"
        private const val KEY_WIDGET_ARENA = "widget_arena_json_v1"
        private const val KEY_LAST_UPDATE_CHECK_MS = "last_update_check_ms"
    }
}
