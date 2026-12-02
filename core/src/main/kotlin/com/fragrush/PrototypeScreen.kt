package com.fragrush

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.Input
import com.badlogic.gdx.InputAdapter
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.viewport.FitViewport
import ktx.app.KtxScreen

internal class PrototypeScreen(
    startLevelIndex: Int,
    onLevelCompleted: (Int) -> Unit,
    private val sounds: ShotSounds,
    private val onMenu: () -> Unit,
) : KtxScreen {
    private val effects = ShotEffects()
    private val yardAnimation = YardAnimation()
    private val levelRun = LevelRun(startLevelIndex, onLevelCompleted, ::showFeedback)
    private val viewport = FitViewport(Arena.WIDTH, Arena.HEIGHT)
    private val renderer = PrototypeRenderer(viewport)
    private val touch = Vector2()
    private val grabOrigin = Vector2()
    private val velocity = Vector2()
    private var dragPointer = NO_POINTER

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
            yardAnimation.aiming = true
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
            levelRun.launch(velocity)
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
        val dragScale = if (levelRun.level === Arena.harborLock) YardRig.DRAG_SCALE else Arena.DRAG_SCALE
        velocity.set(grabOrigin).sub(touch).scl(dragScale).limit(Arena.MAX_THROW_SPEED)
    }

    private fun canGrabCharge(): Boolean {
        if (!levelRun.canAim) return false
        val center = if (levelRun.level === Arena.harborLock) yardAnimation.heldPosition else levelRun.level.launchPoint
        return touch.dst2(center.x, center.y) <= 0.9f * 0.9f
    }

    private fun cancelAim() {
        dragPointer = NO_POINTER
        velocity.setZero()
        yardAnimation.aiming = false
    }

    private fun restart() {
        if (levelRun.advancing) return
        clearFeedback()
        levelRun.restart()
    }

    private fun showFeedback(event: ShotEvent) {
        effects.add(event)
        if (levelRun.level === Arena.harborLock) yardAnimation.onShotEvent(event)
        sounds.play(event)
    }

    private fun clearFeedback() {
        effects.clear()
        yardAnimation.clear()
        sounds.stop()
    }

    override fun show() {
        Gdx.input.setCatchKey(Input.Keys.BACK, true)
        Gdx.input.inputProcessor = input
    }

    override fun resize(width: Int, height: Int) {
        cancelAim()
        viewport.update(width, height, true)
    }

    override fun pause() {
        cancelAim()
        sounds.stop()
    }

    override fun hide() {
        cancelAim()
        clearFeedback()
        if (Gdx.input.inputProcessor === input) Gdx.input.inputProcessor = null
    }

    override fun render(delta: Float) {
        effects.update(delta)
        yardAnimation.update(delta)
        levelRun.update(delta)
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
