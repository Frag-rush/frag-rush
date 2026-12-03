package com.fragrush

import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.physics.box2d.Box2D
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class ShotWorldTest {
    private lateinit var arena: ShotWorld
    private val bounces = mutableListOf<ShotEvent>()

    @Before
    fun setUp() {
        Box2D.init()
        arena = ShotWorld(Arena.trainingLevels.first()) { bounces.add(it) }
    }

    @After
    fun tearDown() {
        arena.dispose()
    }

    @Test
    fun shotOverBarrierActivatesRelay() {
        arena.launch(Vector2(11f, 8.35f))

        runShot(30)

        assertEquals(ShotState.HIT, arena.state)
    }

    @Test
    fun shortShotBouncesMissesAndCanBeRetried() {
        arena.launch(Vector2(2f, 0f))
        var bounced = false
        var previousY = arena.orbY
        repeat(90) {
            arena.update(1f / 60f)
            if (arena.orbY > previousY + 0.001f) bounced = true
            previousY = arena.orbY
        }
        runShot(60)

        assertTrue("The floor should bounce the orb", bounced)
        assertEquals(ShotState.MISSED, arena.state)

        arena.reset()

        assertEquals(ShotState.READY, arena.state)
        assertEquals(Arena.ORB_X, arena.orbX, 0.001f)
        assertEquals(Arena.ORB_Y, arena.orbY, 0.001f)
        arena.launch(Vector2(11f, 8.35f))
        runShot(60)
        assertEquals(ShotState.HIT, arena.state)
    }

    @Test
    fun reportsRealFloorReboundsWithoutRepeatingWhileSettling() {
        arena.launch(Vector2(2f, 0f))
        runShot(60)

        assertTrue("Expected a limited burst of rebound events", bounces.size in 1..3)
        val firstBounce = bounces.first()
        assertEquals(ShotCue.BOUNCE, firstBounce.cue)
        assertEquals(Arena.FLOOR_TOP, firstBounce.y, 0.1f)
        assertTrue(firstBounce.strength in 0f..1f)

        bounces.clear()
        arena.reset()
        arena.launch(Vector2(2f, 0f))
        runShot(60)
        assertTrue(bounces.isNotEmpty())
    }

    private fun runShot(updatesPerSecond: Int) {
        repeat(updatesPerSecond * 7) { arena.update(1f / updatesPerSecond) }
    }
}
