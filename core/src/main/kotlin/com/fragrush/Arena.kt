package com.fragrush

internal data class Platform(val x: Float, val y: Float, val width: Float, val height: Float, val breakable: Boolean = false)

internal data class RelayTarget(val x: Float, val y: Float)

internal data class Charge(val fuseSeconds: Float, val radius: Float)

internal class Level(
    val name: String,
    val targets: List<RelayTarget>,
    val platforms: List<Platform>,
    val charge: Charge? = null,
    val launchPoint: WorldPoint = WorldPoint(Arena.ORB_X, Arena.ORB_Y),
)

internal object Arena {
    const val WIDTH = 18f
    const val HEIGHT = 10.125f
    const val FLOOR_TOP = 1.3f
    const val GRAVITY = 12f
    const val ORB_X = 2.4f
    const val ORB_Y = 2.05f
    const val ORB_RADIUS = 0.26f
    const val RELAY_RADIUS = 0.44f
    const val DRAG_SCALE = 5.2f
    const val MAX_THROW_SPEED = 16f
    const val MIN_THROW_SPEED_SQUARED = 1f

    private val floor = Platform(0f, 0f, WIDTH, FLOOR_TOP)
    private val endWall = Platform(17.6f, FLOOR_TOP, 0.4f, 4.1f)

    val harborLock = Level(
        name = "Loading Yard",
        targets = listOf(RelayTarget(10.0f, 1.94f), RelayTarget(13.55f, 1.94f)),
        platforms = listOf(
            floor,
            Platform(6.3f, FLOOR_TOP, 1.45f, 1.05f),
            Platform(11.05f, FLOOR_TOP, 1.55f, 1.8f, breakable = true),
            Platform(15.85f, FLOOR_TOP, 1.3f, 2.35f),
        ),
        charge = Charge(fuseSeconds = 1.65f, radius = 2.65f),
        launchPoint = YardRig.releasePoint,
    )

    val levels = listOf(
        training("First relay", RelayTarget(14.5f, 3.65f), listOf(Platform(7.05f, FLOOR_TOP, 1.9f, 2.05f))),
        training(
            "High wall", RelayTarget(14.9f, 4.75f), listOf(
                Platform(5.4f, FLOOR_TOP, 1.45f, 1.5f),
                Platform(9f, FLOOR_TOP, 1.05f, 3.9f),
            ),
        ),
        training(
            "Low clearance", RelayTarget(13.7f, 2.85f), listOf(
                Platform(5.5f, 4.55f, 6.3f, 0.65f),
                Platform(8.5f, FLOOR_TOP, 0.85f, 1.85f),
            ),
        ),
        harborLock,
    )

    private fun training(name: String, relay: RelayTarget, obstacles: List<Platform>): Level {
        val pedestal = Platform(relay.x - 1.05f, FLOOR_TOP, 2.1f, relay.y - 0.7f - FLOOR_TOP)
        return Level(name, listOf(relay), listOf(floor, pedestal, endWall) + obstacles)
    }
}
