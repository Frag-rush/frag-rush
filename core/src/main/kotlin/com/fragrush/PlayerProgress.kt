package com.fragrush

import com.badlogic.gdx.Preferences

internal class PlayerProgress(private val preferences: Preferences) {
    var completedCount = readCompletedCount()
        private set

    val allCleared get() = completedCount == Arena.levels.size
    val continueLevelIndex get() = if (allCleared) 0 else completedCount

    fun canPlay(levelIndex: Int): Boolean = levelIndex in Arena.levels.indices && levelIndex <= completedCount

    fun recordCompletion(levelIndex: Int) {
        if (allCleared || levelIndex != completedCount) return
        val nextCount = completedCount + 1
        preferences.putInteger(COMPLETED_COUNT, nextCount).flush()
        completedCount = nextCount
    }

    private fun readCompletedCount(): Int {
        val saved = try {
            preferences.getInteger(COMPLETED_COUNT, 0)
        } catch (_: IllegalArgumentException) {
            0
        } catch (_: ClassCastException) {
            0
        }
        return saved.coerceIn(0, Arena.levels.size)
    }

    companion object {
        const val PREFERENCES_NAME = "com.fragrush.progress"
        private const val COMPLETED_COUNT = "completedLevels"
    }
}
