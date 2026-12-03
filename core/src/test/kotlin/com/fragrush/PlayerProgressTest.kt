package com.fragrush

import com.badlogic.gdx.backends.headless.HeadlessPreferences
import com.badlogic.gdx.files.FileHandle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class PlayerProgressTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    @Test
    fun freshProfileOnlyAllowsLevelOne() {
        val progress = PlayerProgress(preferences(), TestLevels.campaign.size)

        assertEquals(0, progress.continueLevelIndex)
        assertTrue(progress.canPlay(0))
        assertFalse(progress.canPlay(1))
        assertFalse(progress.canPlay(-1))
        assertFalse(progress.canPlay(TestLevels.campaign.size))
    }

    @Test
    fun reopeningPreferencesRestoresProgressAndReplaysKeepIt() {
        val progress = PlayerProgress(preferences(), TestLevels.campaign.size)
        progress.recordCompletion(0)
        progress.recordCompletion(2)

        val restored = PlayerProgress(preferences(), TestLevels.campaign.size)
        assertEquals(1, restored.completedCount)
        assertEquals(1, restored.continueLevelIndex)
        assertTrue(restored.canPlay(1))
        assertFalse(restored.canPlay(2))

        restored.recordCompletion(1)
        restored.recordCompletion(0)
        assertEquals(2, PlayerProgress(preferences(), TestLevels.campaign.size).completedCount)

        restored.recordCompletion(2)
        val trainingComplete = PlayerProgress(preferences(), TestLevels.campaign.size)
        assertFalse(trainingComplete.allCleared)
        assertEquals(3, trainingComplete.continueLevelIndex)
        assertTrue(trainingComplete.canPlay(3))

        trainingComplete.recordCompletion(3)
        val finished = PlayerProgress(preferences(), TestLevels.campaign.size)
        assertTrue(finished.allCleared)
        assertEquals(0, finished.continueLevelIndex)
        assertTrue(TestLevels.campaign.indices.all(finished::canPlay))
    }

    @Test
    fun invalidSavedValuesDoNotBreakTheMenu() {
        val storage = preferences()
        storage.putString("completedLevels", "invalid").flush()
        assertEquals(0, PlayerProgress(preferences(), TestLevels.campaign.size).completedCount)

        storage.putInteger("completedLevels", -1).flush()
        assertEquals(0, PlayerProgress(preferences(), TestLevels.campaign.size).completedCount)

        storage.putInteger("completedLevels", Int.MAX_VALUE).flush()
        assertEquals(TestLevels.campaign.size, PlayerProgress(preferences(), TestLevels.campaign.size).completedCount)
    }

    private fun preferences() = HeadlessPreferences(FileHandle(File(temporaryFolder.root, "progress")))
}
