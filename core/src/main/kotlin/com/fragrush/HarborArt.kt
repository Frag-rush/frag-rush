package com.fragrush

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.utils.Disposable

internal class HarborArt : Disposable {
    private val backdrop = load("backdrop.jpg")
    private val engineer = load("engineer.png")
    private val steel = load("steel.png")
    private val cover = load("cover.png")
    private val deck = load("deck.png")
    private val relay = load("relay.png")
    private val charge = load("charge.png")

    fun draw(batch: SpriteBatch, run: LevelRun) {
        batch.color = Color.WHITE
        batch.draw(backdrop, 0f, 0f, Arena.WIDTH, Arena.HEIGHT)
        repeat(6) { batch.draw(deck, it * 3f, 0f, 3f, Arena.FLOOR_TOP) }
        for (platform in run.level.platforms) {
            if (platform.y > 0f && run.isPlatformIntact(platform)) {
                val sprite = if (platform.breakable) cover else steel
                batch.draw(sprite, platform.x, platform.y, platform.width, platform.height)
            }
        }
        batch.draw(engineer, 0.56f, Arena.FLOOR_TOP, 1.83f, 1.73f)
        for (target in run.level.targets) {
            batch.color = if (run.isTargetActive(target)) Color.WHITE else disabled
            batch.draw(relay, target.x - RELAY_HALF_SIZE, target.y - RELAY_HALF_SIZE, RELAY_SIZE, RELAY_SIZE)
        }
        batch.color = Color.WHITE
    }

    fun drawCharge(batch: SpriteBatch, run: LevelRun) {
        val radius = Arena.ORB_RADIUS
        batch.draw(charge, run.orbX - radius, run.orbY - radius, radius * 2f, radius * 2f)
    }

    private fun load(name: String): Texture = Texture(Gdx.files.internal("art/harbor/$name")).apply {
        setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear)
    }

    override fun dispose() {
        listOf(backdrop, engineer, steel, cover, deck, relay, charge).forEach { it.dispose() }
    }

    private companion object {
        const val RELAY_SIZE = 1.28f
        const val RELAY_HALF_SIZE = RELAY_SIZE / 2f
        val disabled = Color(0.44f, 0.52f, 0.58f, 1f)
    }
}
