package com.fragrush

import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.physics.box2d.Box2D
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class HarborLevelTest {
    @Before
    fun initializeBox2D() = Box2D.init()

    @Test
    fun fuseExplodesOnlyAfterItsTimeAndCoverShieldsTheFarTarget() {
        val near = RelayTarget(2.94f, 1.94f)
        val far = RelayTarget(4.35f, 1.94f)
        val cover = Platform(3.2f, Arena.FLOOR_TOP, 0.65f, 1.5f, TerrainKind.CRATE)
        val floor = Platform(0f, 0f, Arena.WIDTH, Arena.FLOOR_TOP)
        val level = Level("Shield test", listOf(near, far), listOf(floor, cover), Charge(0.3f, 2.65f))
        val cues = mutableListOf<ShotEvent>()
        val world = ShotWorld(level) { cues.add(it) }
        try {
            world.launch(Vector2(1f, 0f))
            repeat(16) { world.update(FRAME) }
            assertEquals(ShotState.IN_FLIGHT, world.state)
            assertTrue(world.isPlatformIntact(cover))
            assertEquals(2, world.targetsRemaining)

            repeat(30) { world.update(FRAME) }
            assertEquals(ShotState.MISSED, world.state)
            assertFalse(world.isTargetActive(near))
            assertTrue(world.isTargetActive(far))
            assertFalse(world.isPlatformIntact(cover))
            assertTrue(world.isPlatformIntact(floor))
            assertEquals(1, cues.count { it.cue == ShotCue.BLAST })

            world.reset()
            world.launch(Vector2(1f, 0f))
            repeat(48) { world.update(FRAME) }
            assertEquals(ShotState.HIT, world.state)
            assertEquals(0, world.targetsRemaining)
        } finally {
            world.dispose()
        }
    }

    @Test
    fun harborCanBeSolvedInTwoThrowsAndReplayed() {
        val completed = mutableListOf<Int>()
        val run = LevelRun(TestLevels.campaign, TestLevels.campaign.lastIndex, onLevelCompleted = { completed.add(it) })
        val cover = TestLevels.yard.platforms.single { it.breakable }
        try {
            assertEquals(TestLevels.yard.launchPoint.x, run.orbX, 0f)
            assertEquals(TestLevels.yard.launchPoint.y, run.orbY, 0f)
            run.launch(Vector2(9.4f, 4.6f))
            repeat(180) { run.update(FRAME) }
            assertTrue(run.canAim)
            assertEquals(1, run.targetsRemaining)
            assertFalse(run.isTargetActive(run.level.targets.first()))
            assertTrue(run.isTargetActive(run.level.targets.last()))
            assertFalse(run.isPlatformIntact(cover))
            assertEquals(2, run.throwsLeft)
            assertTrue(completed.isEmpty())

            run.launch(Vector2(8.6f, 5.9f))
            repeat(180) { run.update(FRAME) }
            assertTrue(run.complete)
            assertEquals(0, run.targetsRemaining)
            assertEquals(listOf(TestLevels.campaign.lastIndex), completed)

            run.restart()
            assertEquals(1, run.levelNumber)
            assertEquals(3, run.throwsLeft)
        } finally {
            run.dispose()
        }
    }

    @Test
    fun restartingHarborRestoresEveryRelayAndTheCover() {
        val run = LevelRun(TestLevels.campaign, TestLevels.campaign.lastIndex)
        val cover = run.level.platforms.single { it.breakable }
        try {
            run.launch(Vector2(9.4f, 4.6f))
            repeat(180) { run.update(FRAME) }
            assertEquals(1, run.targetsRemaining)
            assertFalse(run.isPlatformIntact(cover))

            run.restart()
            assertEquals(TestLevels.yard, run.level)
            assertEquals(2, run.targetsRemaining)
            assertEquals(3, run.throwsLeft)
            assertTrue(run.isPlatformIntact(cover))
        } finally {
            run.dispose()
        }
    }

    @Test
    fun headAndBodyCollisionsEmitDistinctEventsBeforeTheBlast() {
        assertDirectImpact(Vector2(9.4f, 4.6f), ShotCue.GUARD_HEAD, 1.50f..1.97f)
        assertDirectImpact(Vector2(9.2f, 3.8f), ShotCue.GUARD_BODY, 0.95f..1.49f)
    }

    private fun assertDirectImpact(velocity: Vector2, cue: ShotCue, heightAboveFeet: ClosedFloatingPointRange<Float>) {
        val events = mutableListOf<ShotEvent>()
        val world = ShotWorld(TestLevels.yard) { events.add(it) }
        try {
            world.launch(velocity)
            for (step in 0 until 95) {
                world.update(FRAME)
                if (events.any { it.cue == cue }) break
            }
            val impact = events.single { it.cue == cue }
            val blue = TestLevels.yard.targets.first()
            assertEquals(blue, impact.target)
            val feet = requireNotNull(blue.guard).feetY
            assertTrue(impact.y - feet in heightAboveFeet)
            assertEquals(ShotState.IN_FLIGHT, world.state)
            assertEquals(2, world.targetsRemaining)
            assertTrue(events.none { it.cue == ShotCue.BLAST })
        } finally {
            world.dispose()
        }
    }

    private companion object {
        const val FRAME = 1f / 60f
    }
}
