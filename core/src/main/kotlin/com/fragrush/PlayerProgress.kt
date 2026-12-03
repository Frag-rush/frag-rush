package com.fragrush

import com.badlogic.gdx.Preferences

internal class PlayerProgress(private val preferences: Preferences, private val levelCount: Int) {
    var completedCount = readCompletedCount()
        private set

    val allCleared get() = completedCount == levelCount
    val continueLevelIndex get() = if (allCleared) 0 else completedCount

    fun canPlay(levelIndex: Int): Boolean = levelIndex in 0 until levelCount && levelIndex <= completedCount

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
        return saved.coerceIn(0, levelCount)
    }

    companion object {
        const val PREFERENCES_NAME = "com.fragrush.progress"
        private const val COMPLETED_COUNT = "completedLevels"
    }
}
