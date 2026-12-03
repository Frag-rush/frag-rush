package com.fragrush

internal object YardRig {
    const val FRAME_WIDTH = 400
    const val FRAME_HEIGHT = 344
    const val HERO_HEIGHT = 2.14f
    const val HERO_WIDTH = HERO_HEIGHT * FRAME_WIDTH / FRAME_HEIGHT

    val releaseOffset = WorldPoint(
        (372f - FRAME_WIDTH / 2f) * HERO_WIDTH / FRAME_WIDTH,
        (FRAME_HEIGHT - 70f) * HERO_HEIGHT / FRAME_HEIGHT,
    )

    fun releasePoint(feet: WorldPoint): WorldPoint = feet + releaseOffset
}
