package com.fragrush

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.utils.Disposable

internal class YardScenery : Disposable {
    private val backdrop = load("backdrop.jpg")
    private val cloud = load("ambient-cloud.png")
    private val gull = load("ambient-gull.png")
    private val wings = TextureRegion.split(gull, 224, 224).single()
    private val glint = load("ambient-glint.png")

    fun draw(batch: SpriteBatch, seconds: Float) {
        batch.color = Color.WHITE
        batch.draw(backdrop, 0f, 0f, Arena.WIDTH, Arena.HEIGHT)
        batch.setColor(1f, 1f, 1f, 0.62f)
        for (bank in clouds) {
            val x = drift(seconds, bank.speed, bank.offset, bank.width)
            batch.draw(cloud, x, bank.y, bank.width, bank.width * cloud.height / cloud.width)
        }

        drawGull(batch, seconds, 0f)
        drawGull(batch, seconds, 4.1f)

        val shimmer = 0.34f + 0.16f * MathUtils.sin(seconds * 3.3f)
        batch.setColor(1f, 1f, 1f, shimmer)
        batch.draw(glint, 7.1f + 0.18f * MathUtils.sin(seconds * 0.8f), 2.82f, 1.65f, 0.31f)
        batch.color = Color.WHITE
    }

    private fun drawGull(batch: SpriteBatch, seconds: Float, separation: Float) {
        val time = seconds + separation
        val x = drift(time, 1.42f, 4f, 0.83f)
        val height = 0.76f
        val y = 6.05f + 0.28f * MathUtils.sin(time * 1.6f)
        batch.setColor(1f, 1f, 1f, 0.88f)
        batch.draw(wings[(time * 6f).toInt() % wings.size], x, y, height, height)
    }

    private fun drift(seconds: Float, speed: Float, offset: Float, width: Float): Float =
        (seconds * speed + offset) % (Arena.WIDTH + width * 2f) - width

    private fun load(name: String): Texture = Texture(Gdx.files.internal("art/yard/$name")).apply {
        setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear)
    }

    override fun dispose() {
        listOf(backdrop, cloud, gull, glint).forEach { it.dispose() }
    }

    private data class CloudBank(val width: Float, val y: Float, val speed: Float, val offset: Float)

    private companion object {
        val clouds = listOf(CloudBank(3.75f, 6.95f, 0.24f, 7.3f), CloudBank(2.6f, 6.28f, 0.13f, 12.35f))
    }
}
