package com.example.data

import android.content.Context
import android.content.SharedPreferences

class GameStorage(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): PlayerProgress {
        val today = DailyChallenge.forToday()
        val storedDailyId = prefs.getString(KEY_DAILY_ID, "") ?: ""
        val isSameDay = storedDailyId == today.id

        val ownedShapeIds = prefs.getStringSet(KEY_OWNED_SHAPES, null)
            ?.toSet()
            ?.ifEmpty { setOf(OrbShape.CIRCLE.id) }
            ?: setOf(OrbShape.CIRCLE.id)

        val ownedTrailIds = prefs.getStringSet(KEY_OWNED_TRAILS, null)
            ?.toSet()
            ?.ifEmpty { setOf(TrailStyle.SOFT_GLOW.id) }
            ?: setOf(TrailStyle.SOFT_GLOW.id)

        val equippedShapeId = prefs.getString(KEY_EQUIPPED_SHAPE, OrbShape.CIRCLE.id)
        val equippedTrailId = prefs.getString(KEY_EQUIPPED_TRAIL, TrailStyle.SOFT_GLOW.id)

        return PlayerProgress(
            unlockedLevel = prefs.getInt(KEY_UNLOCKED_LEVEL, 1).coerceAtLeast(1),
            highScore = prefs.getInt(KEY_HIGH_SCORE, 0).coerceAtLeast(0),
            coins = prefs.getInt(KEY_COINS, 0).coerceAtLeast(0),
            ownedShapes = ownedShapeIds,
            equippedShape = OrbShape.entries.find { it.id == equippedShapeId } ?: OrbShape.CIRCLE,
            ownedTrails = ownedTrailIds,
            equippedTrail = TrailStyle.entries.find { it.id == equippedTrailId } ?: TrailStyle.SOFT_GLOW,
            soundEnabled = prefs.getBoolean(KEY_SOUND_ENABLED, true),
            vibrationEnabled = prefs.getBoolean(KEY_VIBRATION_ENABLED, true),
            completedRuns = prefs.getInt(KEY_COMPLETED_RUNS, 0).coerceAtLeast(0),
            dailyId = today.id,
            dailyProgress = if (isSameDay) prefs.getInt(KEY_DAILY_PROGRESS, 0) else 0,
            dailyClaimed = if (isSameDay) prefs.getBoolean(KEY_DAILY_CLAIMED, false) else false,
            totalNearMisses = prefs.getInt(KEY_TOTAL_NEAR_MISSES, 0).coerceAtLeast(0)
        )
    }

    fun save(progress: PlayerProgress) {
        prefs.edit()
            .putInt(KEY_UNLOCKED_LEVEL, progress.unlockedLevel)
            .putInt(KEY_HIGH_SCORE, progress.highScore)
            .putInt(KEY_COINS, progress.coins)
            .putStringSet(KEY_OWNED_SHAPES, progress.ownedShapes)
            .putString(KEY_EQUIPPED_SHAPE, progress.equippedShape.id)
            .putStringSet(KEY_OWNED_TRAILS, progress.ownedTrails)
            .putString(KEY_EQUIPPED_TRAIL, progress.equippedTrail.id)
            .putBoolean(KEY_SOUND_ENABLED, progress.soundEnabled)
            .putBoolean(KEY_VIBRATION_ENABLED, progress.vibrationEnabled)
            .putInt(KEY_COMPLETED_RUNS, progress.completedRuns)
            .putString(KEY_DAILY_ID, progress.dailyId)
            .putInt(KEY_DAILY_PROGRESS, progress.dailyProgress)
            .putBoolean(KEY_DAILY_CLAIMED, progress.dailyClaimed)
            .putInt(KEY_TOTAL_NEAR_MISSES, progress.totalNearMisses)
            .apply()
    }

    fun reset(): PlayerProgress {
        val fresh = PlayerProgress(dailyId = DailyChallenge.forToday().id)
        save(fresh)
        return fresh
    }

    companion object {
        private const val PREFS_NAME = "mirror_split_prefs"
        private const val KEY_UNLOCKED_LEVEL = "unlocked_level"
        private const val KEY_HIGH_SCORE = "high_score"
        private const val KEY_COINS = "coins"
        private const val KEY_OWNED_SHAPES = "owned_shapes"
        private const val KEY_EQUIPPED_SHAPE = "equipped_shape"
        private const val KEY_OWNED_TRAILS = "owned_trails"
        private const val KEY_EQUIPPED_TRAIL = "equipped_trail"
        private const val KEY_SOUND_ENABLED = "sound_enabled"
        private const val KEY_VIBRATION_ENABLED = "vibration_enabled"
        private const val KEY_COMPLETED_RUNS = "completed_runs"
        private const val KEY_DAILY_ID = "daily_id"
        private const val KEY_DAILY_PROGRESS = "daily_progress"
        private const val KEY_DAILY_CLAIMED = "daily_claimed"
        private const val KEY_TOTAL_NEAR_MISSES = "total_near_misses"
    }
}
