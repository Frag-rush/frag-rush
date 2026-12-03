package com.fragrush

internal object YardRig {
    const val FRAME_WIDTH = 400
    const val FRAME_HEIGHT = 344
    const val HERO_HEIGHT = 2.14f
    const val HERO_WIDTH = HERO_HEIGHT * FRAME_WIDTH / FRAME_HEIGHT

    fun hand(pose: ThrowPose, feet: WorldPoint, stretch: Float = 1f): WorldPoint = WorldPoint(
        x = feet.x + (pose.handX - FRAME_WIDTH / 2f) * HERO_WIDTH / FRAME_WIDTH,
        y = feet.y + (FRAME_HEIGHT - pose.handY) * HERO_HEIGHT / FRAME_HEIGHT * stretch,
    )
}
