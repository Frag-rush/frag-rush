package com.fragrush

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.g2d.BitmapFont
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.badlogic.gdx.graphics.glutils.ShapeRenderer.ShapeType.Filled
import com.badlogic.gdx.math.Matrix4
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Rectangle
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Align
import com.badlogic.gdx.utils.Disposable
import com.badlogic.gdx.utils.viewport.Viewport
import ktx.app.clearScreen
import kotlin.math.ceil

internal class PrototypeRenderer(private val viewport: Viewport) : Disposable {
    private val shapes = ShapeRenderer()
    private val batch = SpriteBatch()
    private val title = BitmapFont().apply { data.setScale(2.4f) }
    private val font = BitmapFont().apply { data.setScale(1.35f) }
    private val textProjection = Matrix4().setToOrtho2D(0f, 0f, 960f, 540f)
    private var harborArt: HarborArt? = null

    fun draw(run: LevelRun, velocity: Vector2, effects: ShotEffects, yardAnimation: YardAnimation) {
        clearScreen(0.021f, 0.036f, 0.065f, 1f)
        viewport.apply()
        val yard = run.level.yard
        val artwork = if (yard != null) harborArt ?: HarborArt().also { harborArt = it } else null
        if (artwork != null) {
            batch.projectionMatrix = viewport.camera.combined
            batch.begin()
            artwork.draw(batch, run, yardAnimation)
            batch.end()
        }
        shapes.projectionMatrix = viewport.camera.combined
        Gdx.gl.glEnable(GL20.GL_BLEND)
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA)
        shapes.begin(Filled)
        if (artwork == null) {
            drawArena(run)
            for (target in run.level.targets) {
                val activated = if (run.level.charge == null) run.shotState == ShotState.HIT else !run.isTargetActive(target)
                drawRelay(target, activated)
            }
        }
        effects.draw(shapes)
        if (run.canAim && (artwork == null || velocity.len2() >= Arena.MIN_THROW_SPEED_SQUARED)) {
            drawAim(run.level.launchPoint, velocity)
        }
        if (yard != null) {
            drawDazedGuards(run.level, yardAnimation)
            if (run.shotState == ShotState.READY) {
                val angle = when {
                    yardAnimation.hero.releasePending -> 5f
                    yardAnimation.hero.aiming -> -32f
                    else -> 17f
                }
                YardGrenade.drawAt(shapes, yardAnimation.heldPosition(yard.heroFeet), angle)
            } else if (run.chargeVisible) {
                YardGrenade.drawFlight(shapes, run)
            }
            drawHarborHudPanels()
        } else if (run.chargeVisible) {
            drawOrb(run.orbX, run.orbY)
        }
        drawButton(menuButton)
        if (!run.advancing) drawButton(restartButton)
        shapes.end()
        Gdx.gl.glDisable(GL20.GL_BLEND)
        drawHud(run)
    }

    private fun drawDazedGuards(level: Level, animation: YardAnimation) {
        for (target in level.targets) {
            val guard = target.guard ?: continue
            val pose = animation.enemyPose(target, 0f)
            if (pose.frame != GuardFrame.DAZED) continue
            val head = if (guard.type == GuardType.BLUE) {
                RigBody.GUARD.neck(BlueGuardRigMotion.pose(pose, animation.elapsed)) + WorldPoint(0f, 0.65f)
            } else {
                WorldPoint(-0.20f, 1.70f)
            }
            val x = target.x + pose.offsetX + head.x
            val y = guard.feetY + head.y
            for (star in 0..2) {
                val angle = animation.elapsed * 215f + star * 120f
                drawDizzyStar(x + 0.38f * MathUtils.cosDeg(angle), y + 0.12f * MathUtils.sinDeg(angle))
            }
        }
    }

    private fun drawDizzyStar(x: Float, y: Float) {
        shapes.color = darkAmber
        shapes.circle(x, y, 0.095f, 12)
        shapes.color = accent
        shapes.rectLine(x - 0.10f, y, x + 0.10f, y, 0.038f)
        shapes.rectLine(x, y - 0.10f, x, y + 0.10f, 0.042f)
        shapes.color = bright
        shapes.circle(x, y, 0.038f, 10)
    }

    private fun drawHarborHudPanels() {
        shapes.setColor(0.05f, 0.09f, 0.16f, 0.9f)
        shapes.rect(0f, 8.25f, Arena.WIDTH, Arena.HEIGHT - 8.25f)
        shapes.color = statusBar
        shapes.rect(0.36f, 0.25f, 17.28f, 0.68f)
    }

    private fun drawArena(run: LevelRun) {
        shapes.color = sky
        shapes.rect(0f, 0f, Arena.WIDTH, Arena.HEIGHT)
        shapes.color = grid
        for (x in 1..17) shapes.rect(x.toFloat(), Arena.FLOOR_TOP, 0.016f, 7.1f)
        for (y in 2..8) shapes.rect(0f, y.toFloat(), Arena.WIDTH, 0.016f)

        shapes.color = skyline
        shapes.rect(0f, Arena.FLOOR_TOP, Arena.WIDTH, 0.65f)
        shapes.triangle(0f, 1.95f, 2.8f, 3.2f, 7.6f, 1.95f)
        shapes.triangle(7.5f, 1.95f, 12.35f, 3.65f, 16.9f, 1.95f)
        shapes.triangle(14.1f, 1.95f, 17.45f, 2.85f, 18f, 1.95f)

        for (platform in run.level.platforms) {
            if (!run.isPlatformIntact(platform)) continue
            shapes.color = terrain
            shapes.rect(platform.x, platform.y, platform.width, platform.height)
            shapes.color = terrainEdge
            shapes.rect(platform.x, platform.y + platform.height - 0.08f, platform.width, 0.08f)
        }

        shapes.color = terrainEdge
        shapes.rect(Arena.ORB_X - 0.5f, 1.43f, 1f, 0.08f)
        shapes.color = accent
        shapes.rect(Arena.ORB_X - 0.27f, 1.43f, 0.54f, 0.08f)

        shapes.color = statusBar
        shapes.rect(0.36f, 0.25f, 17.28f, 0.68f)
    }

    private fun drawButton(button: Rectangle) {
        shapes.color = terrain
        shapes.rect(button.x, button.y, button.width, button.height)
        shapes.color = terrainEdge
        shapes.rect(button.x, button.y, button.width, 0.045f)
    }

    private fun drawRelay(target: RelayTarget, active: Boolean) {
        val x = target.x
        val y = target.y
        shapes.color = if (active) mint else relayBlue
        shapes.rectLine(x, y, x, y - 0.7f, 0.08f)
        shapes.circle(x, y, 0.62f, 40)
        shapes.color = statusBar
        shapes.circle(x, y, Arena.RELAY_RADIUS, 36)
        shapes.color = if (active) mint else relayBlue
        shapes.circle(x, y, 0.21f, 26)
        shapes.color = bright
        shapes.circle(x, y, 0.075f, 18)
    }

    private fun drawAim(origin: WorldPoint, velocity: Vector2) {
        shapes.color = accent
        if (velocity.len2() >= Arena.MIN_THROW_SPEED_SQUARED) {
            for (index in 1..11) {
                val t = index * 0.09f
                val x = origin.x + velocity.x * t
                val y = origin.y + velocity.y * t - Arena.GRAVITY * t * t / 2f
                if (y < Arena.FLOOR_TOP || x !in 0f..Arena.WIDTH || y > 8.3f) break
                shapes.circle(x, y, 0.075f - index * 0.003f, 12)
            }
        } else {
            shapes.color = terrainEdge
            shapes.circle(origin.x, origin.y, 0.46f, 32)
            shapes.color = skyline
            shapes.circle(origin.x, origin.y, 0.41f, 32)
        }
    }

    private fun drawOrb(x: Float, y: Float) {
        shapes.color = accent
        shapes.circle(x, y, Arena.ORB_RADIUS, 28)
        shapes.color = bright
        shapes.circle(x - 0.055f, y + 0.075f, 0.095f, 18)
    }

    private fun drawHud(run: LevelRun) {
        batch.projectionMatrix = textProjection
        batch.begin()
        title.color = bright
        title.draw(batch, "FRAG RUSH", 35f, 510f)
        font.color = subdued
        font.draw(batch, "Level ${run.levelNumber} / ${run.levelCount}   ${run.level.name}", 37f, 464f)
        font.color = if (run.throwsLeft == 0) accent else bright
        font.draw(batch, "Throws left: ${run.throwsLeft}", 455f, 495f)
        drawButtonLabel(menuButton, "Menu")
        if (!run.advancing) drawButtonLabel(restartButton, restartLabel(run))
        font.color = if (run.shotState == ShotState.HIT) mint else bright
        val message = if (run.level.charge != null) chargeStatus(run) else when (run.shotState) {
            ShotState.READY -> "Drag the orb back and release."
            ShotState.IN_FLIGHT -> "Orb in flight"
            ShotState.HIT -> if (run.complete) "All relays online!" else "Relay online. Next level..."
            ShotState.MISSED -> if (run.outOfThrows) "Out of throws. Retry this level." else "Missed. Next orb..."
        }
        font.draw(batch, message, 34f, 43f)
        batch.end()
    }

    private fun chargeStatus(run: LevelRun): String {
        val remaining = "Targets: ${run.targetsRemaining}/${run.level.targets.size}"
        return when (run.shotState) {
            ShotState.READY -> "$remaining   |   ${run.level.yard?.hint ?: "Clear every target."}"
            ShotState.IN_FLIGHT -> {
                val seconds = ceil((run.fuseRemaining ?: 0f) * 10f) / 10f
                "$remaining   |   Fuse: ${seconds}s"
            }
            ShotState.HIT -> "Yard secured. All targets down!"
            ShotState.MISSED -> if (run.outOfThrows) "$remaining   |   Out of throws. Retry this level."
            else "$remaining   |   Next charge..."
        }
    }

    private fun restartLabel(run: LevelRun): String = when {
        run.complete -> "Play again"
        run.outOfThrows -> "Retry"
        else -> "Restart"
    }

    private fun drawButtonLabel(button: Rectangle, text: String) {
        val textScale = 960f / Arena.WIDTH
        font.color = bright
        font.draw(batch, text, button.x * textScale, 495f, button.width * textScale, Align.center, false)
    }

    override fun dispose() {
        font.dispose()
        title.dispose()
        batch.dispose()
        shapes.dispose()
        harborArt?.dispose()
    }

    companion object {
        val menuButton = Rectangle(11.9f, 8.85f, 2.5f, 0.92f)
        val restartButton = Rectangle(15.05f, 8.85f, 2.33f, 0.92f)
        private val sky = Color.valueOf("0C1729")
        private val grid = Color.valueOf("14233A")
        private val skyline = Color.valueOf("182B42")
        private val terrain = Color.valueOf("263953")
        private val terrainEdge = Color.valueOf("52718B")
        private val statusBar = Color.valueOf("111F34")
        private val accent = Color.valueOf("FFAE5C")
        private val darkAmber = Color.valueOf("9C6821")
        private val relayBlue = Color.valueOf("48C7F4")
        private val mint = Color.valueOf("62E6A7")
        private val bright = Color.valueOf("F2F7FC")
        private val subdued = Color.valueOf("ADBED4")
    }
}
