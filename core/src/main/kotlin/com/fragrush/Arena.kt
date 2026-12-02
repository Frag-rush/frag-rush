package com.fragrush

internal data class Platform(val x: Float, val y: Float, val width: Float, val height: Float)

internal class Level(val name: String, val relayX: Float, val relayY: Float, obstacles: List<Platform>) {
    val relayBaseY = relayY - 0.7f
    val platforms = listOf(
        Platform(0f, 0f, Arena.WIDTH, Arena.FLOOR_TOP),
        Platform(relayX - 1.05f, Arena.FLOOR_TOP, 2.1f, relayBaseY - Arena.FLOOR_TOP),
        Platform(17.6f, Arena.FLOOR_TOP, 0.4f, 4.1f),
    ) + obstacles
}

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

    val levels = listOf(
        Level("First relay", 14.5f, 3.65f, listOf(Platform(7.05f, FLOOR_TOP, 1.9f, 2.05f))),
        Level(
            "High wall", 14.9f, 4.75f, listOf(
                Platform(5.4f, FLOOR_TOP, 1.45f, 1.5f),
                Platform(9f, FLOOR_TOP, 1.05f, 3.9f),
            ),
        ),
        Level(
            "Low clearance", 13.7f, 2.85f, listOf(
                Platform(5.5f, 4.55f, 6.3f, 0.65f),
                Platform(8.5f, FLOOR_TOP, 0.85f, 1.85f),
            ),
        ),
    )
}
