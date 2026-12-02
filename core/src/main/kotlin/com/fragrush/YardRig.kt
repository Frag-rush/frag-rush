package com.fragrush

internal data class WorldPoint(val x: Float, val y: Float)

internal object YardRig {
    const val FRAME_WIDTH = 400
    const val FRAME_HEIGHT = 344
    const val HERO_X = 0.35f
    const val HERO_HEIGHT = 2.14f
    const val HERO_WIDTH = HERO_HEIGHT * FRAME_WIDTH / FRAME_HEIGHT
    const val DRAG_SCALE = 6.9f

    val releasePoint = hand(ThrowPose.RELEASE)

    fun hand(pose: ThrowPose, stretch: Float = 1f): WorldPoint = WorldPoint(
        x = HERO_X + pose.handX * HERO_WIDTH / FRAME_WIDTH,
        y = Arena.FLOOR_TOP + (FRAME_HEIGHT - pose.handY) * HERO_HEIGHT / FRAME_HEIGHT * stretch,
    )
}
