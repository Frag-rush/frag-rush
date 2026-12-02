package com.fragrush

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.Sprite
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Disposable
import kotlin.math.abs

internal class HarborArt : Disposable {
    private val backdrop = load("backdrop.jpg")
    private val heroAtlas = load("hero-poses.png")
    private val heroFrames = TextureRegion.split(heroAtlas, FRAME_WIDTH, FRAME_HEIGHT).single()
    private val barrier = load("barrier.png")
    private val crate = load("crate.png")
    private val floor = load("floor.png")
    private val blueOpponent = Sprite(load("enemy-blue.png"))
    private val redOpponent = Sprite(load("enemy-red.png"))
    private val enemies = listOf(blueOpponent, redOpponent)

    fun draw(batch: SpriteBatch, run: LevelRun, animation: YardAnimation) {
        batch.color = Color.WHITE
        batch.draw(backdrop, 0f, 0f, Arena.WIDTH, Arena.HEIGHT)
        repeat(6) { batch.draw(floor, it * 3f, 0f, 3f, Arena.FLOOR_TOP) }
        for ((index, target) in run.level.targets.withIndex()) {
            val pose = animation.enemyPose(target, threat(run, target))
            drawEnemy(batch, enemies[index], target, pose)
        }
        for (platform in run.level.platforms) {
            if (platform.y > 0f && run.isPlatformIntact(platform)) {
                val sprite = if (platform.breakable) crate else barrier
                batch.draw(sprite, platform.x, platform.y, platform.width, platform.height)
            }
        }
        val hero = heroFrames[animation.heroPose.ordinal]
        batch.draw(hero, 0.35f, Arena.FLOOR_TOP, HERO_WIDTH, HERO_HEIGHT)
    }

    private fun drawEnemy(batch: SpriteBatch, sprite: Sprite, target: RelayTarget, pose: EnemyPose) {
        val size = if (sprite === blueOpponent) BLUE_HEIGHT else RED_HEIGHT
        val width = size * sprite.regionWidth / sprite.regionHeight
        val height = size * pose.heightScale
        val halfHeight = (abs(MathUtils.sinDeg(pose.rotation)) * width + abs(MathUtils.cosDeg(pose.rotation)) * height) / 2f
        sprite.setSize(width, height)
        sprite.setOriginCenter()
        sprite.setPosition(target.x + pose.offsetX - width / 2f, Arena.FLOOR_TOP + pose.lift + halfHeight - height / 2f)
        sprite.rotation = pose.rotation
        sprite.color = if (pose.rotation < -45f) downed else Color.WHITE
        sprite.draw(batch)
    }

    private fun threat(run: LevelRun, target: RelayTarget): Float {
        if (run.shotState != ShotState.IN_FLIGHT) return 0f
        val distance = Vector2.dst(run.orbX, run.orbY, target.x, target.y)
        return ((2.8f - distance) / 1.65f).coerceIn(0f, 1f)
    }

    private fun load(name: String): Texture =
        Texture(Gdx.files.internal("art/yard/$name")).apply {
            setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear)
        }

    override fun dispose() {
        listOf(backdrop, heroAtlas, barrier, crate, floor, blueOpponent.texture, redOpponent.texture)
            .forEach { it.dispose() }
    }

    private companion object {
        const val FRAME_WIDTH = 400
        const val FRAME_HEIGHT = 344
        const val HERO_HEIGHT = 2.14f
        const val HERO_WIDTH = HERO_HEIGHT * FRAME_WIDTH / FRAME_HEIGHT
        const val BLUE_HEIGHT = 1.6f
        const val RED_HEIGHT = 1.18f
        val downed = Color(0.73f, 0.72f, 0.77f, 1f)
    }
}
