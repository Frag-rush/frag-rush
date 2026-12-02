package com.fragrush

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Disposable

internal class HarborArt : Disposable {
    private val scenery = YardScenery()
    private val heroAtlas = load("hero-poses.png")
    private val heroFrames = TextureRegion.split(heroAtlas, YardRig.FRAME_WIDTH, YardRig.FRAME_HEIGHT).single()
    private val windupAtlas = load("hero-windup.png")
    private val windupFrames = split(windupAtlas)
    private val barrier = load("barrier.png")
    private val crate = load("crate.png")
    private val floor = load("floor.png")
    private val shadow = load("contact-shadow.png")
    private val blueAtlas = load("enemy-blue-poses.png")
    private val redAtlas = load("enemy-red-poses.png")
    private val enemies = listOf(split(blueAtlas), split(redAtlas))

    fun draw(batch: SpriteBatch, run: LevelRun, animation: YardAnimation) {
        scenery.draw(batch, animation.elapsed)
        repeat(6) { batch.draw(floor, it * 3f, 0f, 3f, Arena.FLOOR_TOP) }
        for ((index, target) in run.level.targets.withIndex()) {
            val pose = animation.enemyPose(target, threat(run, target))
            if (pose.opacity <= 0f) continue
            val x = target.x + pose.offsetX
            batch.setColor(1f, 1f, 1f, pose.opacity)
            drawShadow(batch, x, if (pose.frame == GuardFrame.DOWN) 1.77f else 1.3f)
            val frame = enemies[index][pose.frame.ordinal]
            batch.draw(frame, x - YardRig.HERO_WIDTH / 2f, Arena.FLOOR_TOP, YardRig.HERO_WIDTH, YardRig.HERO_HEIGHT * pose.heightScale)
        }
        batch.color = Color.WHITE
        for (platform in run.level.platforms) {
            if (platform.y > 0f && run.isPlatformIntact(platform)) {
                val sprite = if (platform.breakable) crate else barrier
                batch.draw(sprite, platform.x, platform.y, platform.width, platform.height)
            }
        }
        drawShadow(batch, YardRig.HERO_X + YardRig.HERO_WIDTH / 2f, 1.4f)
        val pose = animation.heroPose
        val hero = if (pose.windupIndex >= 0) windupFrames[pose.windupIndex] else heroFrames[pose.ordinal]
        batch.draw(hero, YardRig.HERO_X, Arena.FLOOR_TOP, YardRig.HERO_WIDTH, YardRig.HERO_HEIGHT * animation.heroStretch)
    }

    private fun drawShadow(batch: SpriteBatch, center: Float, width: Float) {
        batch.draw(shadow, center - width / 2f, Arena.FLOOR_TOP - 0.075f, width, 0.17f)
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

    private fun split(atlas: Texture): List<TextureRegion> =
        TextureRegion.split(atlas, YardRig.FRAME_WIDTH, YardRig.FRAME_HEIGHT).flatMap { it.asList() }

    override fun dispose() {
        scenery.dispose()
        listOf(heroAtlas, windupAtlas, barrier, crate, floor, shadow, blueAtlas, redAtlas)
            .forEach { it.dispose() }
    }
}
