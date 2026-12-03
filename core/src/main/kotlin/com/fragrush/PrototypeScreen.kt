package com.fragrush

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.Input
import com.badlogic.gdx.InputAdapter
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.viewport.FitViewport
import ktx.app.KtxScreen

internal class PrototypeScreen(
    private val levelRun: LevelRun,
    private val sounds: ShotSounds,
    private val onMenu: () -> Unit,
) : KtxScreen {
    private val effects = ShotEffects()
    private val yardAnimation = YardAnimation()
    private val viewport = FitViewport(Arena.WIDTH, Arena.HEIGHT)
    private val renderer = PrototypeRenderer(viewport)
    private val touch = Vector2()
    private val grabOrigin = Vector2()
    private val velocity = Vector2()
    private val pendingVelocity = Vector2()
    private var dragPointer = NO_POINTER

    init {
        levelRun.onShotEvent = ::showFeedback
    }

    private val input = object : InputAdapter() {
        override fun touchDown(screenX: Int, screenY: Int, pointer: Int, button: Int): Boolean {
            if (button != Input.Buttons.LEFT || dragPointer != NO_POINTER) return false
            locate(screenX, screenY)
            if (PrototypeRenderer.menuButton.contains(touch)) {
                onMenu()
                return true
            }
            if (PrototypeRenderer.restartButton.contains(touch)) {
                restart()
                return true
            }
            if (!canGrabCharge()) return false
            grabOrigin.set(touch)
            velocity.setZero()
            dragPointer = pointer
            if (levelRun.level.yard != null) yardAnimation.hero.aiming = true
            return true
        }

        override fun touchDragged(screenX: Int, screenY: Int, pointer: Int): Boolean {
            if (dragPointer != pointer) return false
            aim(screenX, screenY)
            return true
        }

        override fun touchUp(screenX: Int, screenY: Int, pointer: Int, button: Int): Boolean {
            if (dragPointer != pointer || button != Input.Buttons.LEFT) return false
            aim(screenX, screenY)
            if (levelRun.level.yard != null && velocity.len2() >= Arena.MIN_THROW_SPEED_SQUARED) {
                pendingVelocity.set(velocity)
                yardAnimation.hero.requestRelease()
            } else {
                levelRun.launch(velocity)
            }
            cancelAim()
            return true
        }

        override fun touchCancelled(screenX: Int, screenY: Int, pointer: Int, button: Int): Boolean {
            if (dragPointer != pointer) return false
            cancelAim()
            return true
        }

        override fun keyDown(keycode: Int): Boolean {
            when (keycode) {
                Input.Keys.ESCAPE, Input.Keys.BACK -> onMenu()
                Input.Keys.R -> {
                    cancelAim()
                    restart()
                }
                else -> return false
            }
            return true
        }
    }

    private fun locate(x: Int, y: Int) {
        viewport.unproject(touch.set(x.toFloat(), y.toFloat()))
    }

    private fun aim(x: Int, y: Int) {
        locate(x, y)
        val dragScale = levelRun.level.yard?.dragScale ?: Arena.DRAG_SCALE
        velocity.set(grabOrigin).sub(touch).scl(dragScale).limit(Arena.MAX_THROW_SPEED)
    }

    private fun canGrabCharge(): Boolean {
        if (!levelRun.canAim || yardAnimation.hero.releasePending) return false
        val center = levelRun.level.yard?.let { yardAnimation.heldPosition(it.heroFeet) } ?: levelRun.level.launchPoint
        return touch.dst2(center.x, center.y) <= 0.9f * 0.9f
    }

    private fun cancelAim() {
        dragPointer = NO_POINTER
        velocity.setZero()
        yardAnimation.hero.aiming = false
    }

    private fun restart() {
        if (levelRun.advancing) return
        clearFeedback()
        levelRun.restart()
    }

    private fun showFeedback(event: ShotEvent) {
        val yard = levelRun.level.yard
        if (yard == null || event.cue != ShotCue.RELAY) effects.add(event, yard != null)
        if (yard != null) yardAnimation.onShotEvent(event)
        sounds.play(event)
    }

    private fun clearFeedback() {
        effects.clear()
        yardAnimation.clear()
        pendingVelocity.setZero()
        sounds.stop()
    }

    override fun show() {
        Gdx.input.setCatchKey(Input.Keys.BACK, true)
        Gdx.input.inputProcessor = input
    }

    override fun resize(width: Int, height: Int) {
        cancelAim()
        yardAnimation.hero.cancelRelease()
        viewport.update(width, height, true)
    }

    override fun pause() {
        cancelAim()
        yardAnimation.hero.cancelRelease()
        sounds.stop()
    }

    override fun hide() {
        cancelAim()
        clearFeedback()
        if (Gdx.input.inputProcessor === input) Gdx.input.inputProcessor = null
    }

    override fun render(delta: Float) {
        effects.update(delta)
        val release = yardAnimation.update(delta)
        val level = levelRun.level
        if (release) {
            levelRun.launch(pendingVelocity)
            pendingVelocity.setZero()
        } else {
            levelRun.update(delta)
        }
        if (levelRun.level !== level) clearFeedback()
        renderer.draw(levelRun, velocity, effects, yardAnimation)
    }

    override fun dispose() {
        hide()
        levelRun.dispose()
        renderer.dispose()
    }

    private companion object {
        const val NO_POINTER = -1
    }
}
