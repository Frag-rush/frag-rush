package com.fragrush

import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.physics.box2d.Box2D
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class LevelRunTest {
    private lateinit var run: LevelRun

    @Before
    fun setUp() {
        Box2D.init()
        run = LevelRun()
    }

    @After
    fun tearDown() {
        run.dispose()
    }

    @Test
    fun allThreeLayoutsCanBeSolvedAndThenReplayed() {
        for ((index, velocity) in winningThrows.withIndex()) {
            assertEquals(index + 1, run.levelNumber)
            assertEquals(3, run.throwsLeft)

            run.launch(velocity)
            updateUntil { run.shotState == ShotState.HIT }
            assertEquals(index + 1, run.levelNumber)

            if (index < winningThrows.lastIndex) {
                updateUntil { run.levelNumber == index + 2 }
            }
        }

        assertTrue(run.complete)
        repeat(120) { run.update(FRAME) }
        assertEquals(3, run.levelNumber)
        run.restart()
        assertEquals(1, run.levelNumber)
        assertEquals(3, run.throwsLeft)
        assertTrue(run.canAim)
    }

    @Test
    fun missesConsumeTheBudgetAndRetryRestartsTheCurrentLevel() {
        run.launch(winningThrows.first())
        updateUntil { run.levelNumber == 2 }

        run.launch(Vector2.Zero)
        assertEquals(3, run.throwsLeft)
        repeat(3) { index ->
            run.launch(shortThrow)
            run.launch(shortThrow)
            assertEquals(2 - index, run.throwsLeft)
            updateUntil { run.canAim || run.outOfThrows }
        }

        assertTrue(run.outOfThrows)
        assertFalse(run.canAim)
        run.launch(winningThrows[1])
        repeat(120) { run.update(FRAME) }
        assertTrue(run.outOfThrows)
        assertEquals(2, run.levelNumber)

        run.restart()
        assertEquals(2, run.levelNumber)
        assertEquals(3, run.throwsLeft)
        assertTrue(run.canAim)
    }

    @Test
    fun hittingTheRelayOnTheLastThrowStillAdvances() {
        repeat(2) {
            run.launch(shortThrow)
            updateUntil { run.canAim }
        }

        run.launch(winningThrows.first())
        assertEquals(0, run.throwsLeft)
        updateUntil { run.levelNumber == 2 }
        assertEquals(3, run.throwsLeft)
    }

    @Test
    fun selectedLevelReportsOneCompletionBeforeAdvancing() {
        val completed = mutableListOf<Int>()
        val selectedRun = LevelRun(startLevelIndex = 1, onLevelCompleted = { completed.add(it) })
        run.dispose()
        run = selectedRun
        assertEquals(2, run.levelNumber)

        run.launch(winningThrows[1])
        updateUntil { run.shotState == ShotState.HIT }
        assertEquals(2, run.levelNumber)
        assertEquals(listOf(1), completed)

        updateUntil { run.levelNumber == 3 }
        assertEquals(listOf(1), completed)
    }

    @Test
    fun launchAndRelayEmitOneCueForAnAcceptedShot() {
        val events = mutableListOf<ShotEvent>()
        val observedRun = LevelRun(onShotEvent = { events.add(it) })
        run.dispose()
        run = observedRun

        run.launch(Vector2.Zero)
        assertTrue(events.isEmpty())
        run.launch(winningThrows.first())
        run.launch(winningThrows.first())
        assertEquals(listOf(ShotCue.LAUNCH), events.map { it.cue })

        updateUntil { run.levelNumber == 2 }

        assertEquals(listOf(ShotCue.LAUNCH, ShotCue.RELAY), events.map { it.cue })
        assertEquals(Arena.levels.first().relayX, events.last().x, 0f)
        assertEquals(Arena.levels.first().relayY, events.last().y, 0f)
    }

    private fun updateUntil(condition: () -> Boolean) {
        repeat(480) {
            run.update(FRAME)
            if (condition()) return
        }
        throw AssertionError(
            "Expected a state change on level ${run.levelNumber}. State: ${run.shotState}, throws: ${run.throwsLeft}",
        )
    }

    private companion object {
        const val FRAME = 1f / 60f
        val shortThrow = Vector2(2f, 0f)
        val winningThrows = listOf(Vector2(11f, 8.35f), Vector2(10.3f, 9.55f), Vector2(11.6f, 6.75f))
    }
}
