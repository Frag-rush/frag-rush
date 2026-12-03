package com.fragrush

import com.badlogic.gdx.files.FileHandle
import com.badlogic.gdx.physics.box2d.Box2D
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class TiledLevelLoaderTest {
    @get:Rule
    val temporary = TemporaryFolder()

    @Test
    fun packagedMapConvertsTopLeftCoordinatesAndBindsTheGuardTypes() {
        val level = TestLevels.yard
        val crate = level.platforms.single { it.kind == TerrainKind.CRATE }
        val lowBarrier = level.platforms.first { it.kind == TerrainKind.BARRIER }

        assertEquals("Loading Yard", level.name)
        assertEquals(11.05f, crate.x, EPSILON)
        assertEquals(1.3f, crate.y, EPSILON)
        assertEquals(1.8f, crate.height, EPSILON)
        assertEquals(6.3f, lowBarrier.x, EPSILON)
        assertEquals(1.3f, lowBarrier.y, EPSILON)
        assertEquals(listOf(GuardType.BLUE, GuardType.RED), level.targets.map { it.guard?.type })
        assertEquals(1.94f, level.targets.first().y, EPSILON)
        assertEquals(1.3f, requireNotNull(level.targets.last().guard).feetY, EPSILON)
        assertEquals(3, level.throwLimit)
        assertEquals(Charge(1.65f, 2.65f), level.charge)
        val oldRelease = WorldPoint(
            0.35f + ThrowPose.RELEASE.handX * YardRig.HERO_WIDTH / YardRig.FRAME_WIDTH,
            Arena.FLOOR_TOP + (YardRig.FRAME_HEIGHT - ThrowPose.RELEASE.handY) * YardRig.HERO_HEIGHT / YardRig.FRAME_HEIGHT,
        )
        assertEquals(oldRelease.x, level.launchPoint.x, EPSILON)
        assertEquals(oldRelease.y, level.launchPoint.y, EPSILON)
    }

    @Test
    fun anEditedMapFeedsTheSameRuntimeWithNewObjectsAndSettings() {
        Box2D.init()
        val addedGuard = """
            <object id="8" name="Extra blue guard" type="guard-blue" x="680" y="706">
                <point/>
            </object>
        """.trimIndent()
        val edited = TestLevels.yardFile.readString("UTF-8")
            .replace("nextobjectid=\"8\"", "nextobjectid=\"9\"")
            .replace("x=\"884\" y=\"562\"", "x=\"924\" y=\"562\"")
            .replace("x=\"127.53488\" y=\"706\"", "x=\"207.53488\" y=\"706\"")
            .replace("name=\"throwLimit\" type=\"int\" value=\"3\"", "name=\"throwLimit\" type=\"int\" value=\"5\"")
            .replace("name=\"fuseSeconds\" type=\"float\" value=\"1.65\"", "name=\"fuseSeconds\" type=\"float\" value=\"2.2\"")
            .replace(" </objectgroup>\n</map>", "$addedGuard\n </objectgroup>\n</map>")
        val loaded = loadEdit(edited)
        assertEquals(11.55f, loaded.platforms.single { it.breakable }.x, EPSILON)
        assertEquals(listOf(GuardType.BLUE, GuardType.RED, GuardType.BLUE), loaded.targets.map { it.guard?.type })
        assertEquals(8.5f, loaded.targets.last().x, EPSILON)
        assertEquals(TestLevels.yard.launchPoint.x + 1f, loaded.launchPoint.x, EPSILON)

        val run = LevelRun(listOf(loaded))
        try {
            assertEquals(5, run.throwsLeft)
            assertEquals(3, run.targetsRemaining)
            assertEquals(2.2f, requireNotNull(run.fuseRemaining), EPSILON)
            assertEquals(loaded.launchPoint.x, run.orbX, EPSILON)
        } finally {
            run.dispose()
        }
    }

    @Test
    fun invalidObjectTypeReportsTheMapAndActor() {
        val edited = TestLevels.yardFile.readString("UTF-8")
            .replace("type=\"guard-red\"", "type=\"guard-unknown\"")
        val error = assertThrows(IllegalArgumentException::class.java) { loadEdit(edited) }
        assertTrue(error.message.orEmpty().contains("edited.tmx"))
        assertTrue(error.message.orEmpty().contains("guard-unknown"))
        assertTrue(error.message.orEmpty().contains("Red guard"))
    }

    private fun loadEdit(tmx: String): Level {
        val file = temporary.newFile("edited.tmx").apply { writeText(tmx) }
        return TiledLevelLoader { FileHandle(file) }.load(file.name)
    }

    private companion object {
        const val EPSILON = 0.0001f
    }
}
