package com.fragrush

import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.g2d.TextureRegion

internal object YardGrenade {
    fun drawFlight(batch: SpriteBatch, sprite: TextureRegion, run: LevelRun) {
        val charge = requireNotNull(run.level.charge)
        val remaining = run.fuseRemaining ?: charge.fuseSeconds
        val angle = 17f - (charge.fuseSeconds - remaining) * 410f
        val width = 0.41f
        val height = width * sprite.regionHeight / sprite.regionWidth
        val x = width * 0.5f
        val y = height * 0.47f
        batch.draw(sprite, run.orbX - x, run.orbY - y, x, y, width, height, 1f, 1f, angle)
    }
}
