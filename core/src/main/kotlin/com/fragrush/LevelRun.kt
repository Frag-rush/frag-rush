package com.fragrush

import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Disposable

internal class LevelRun(
    private val levels: List<Level>,
    startLevelIndex: Int = 0,
    private val onLevelCompleted: (Int) -> Unit = {},
) : Disposable {
    var onShotEvent: (ShotEvent) -> Unit = {}
    private var levelIndex = startLevelIndex
    private var shot = newShot(levelIndex)
    private var resultTime = 0f

    val level get() = levels[levelIndex]
    val levelNumber get() = levelIndex + 1
    val levelCount get() = levels.size
    val shotState get() = shot.state
    val orbX get() = shot.orbX
    val orbY get() = shot.orbY
    val fuseRemaining get() = shot.fuseRemaining
    val targetsRemaining get() = shot.targetsRemaining
    val canAim get() = shotState == ShotState.READY && throwsLeft > 0
    val outOfThrows get() = shotState == ShotState.MISSED && throwsLeft == 0
    val complete get() = shotState == ShotState.HIT && levelNumber == levelCount
    val advancing get() = shotState == ShotState.HIT && !complete
    val chargeVisible get() = level.charge == null || shotState == ShotState.READY || shotState == ShotState.IN_FLIGHT

    fun isTargetActive(target: RelayTarget): Boolean = shot.isTargetActive(target)

    fun isPlatformIntact(platform: Platform): Boolean = shot.isPlatformIntact(platform)

    var throwsLeft = level.throwLimit
        private set

    fun launch(velocity: Vector2) {
        if (!canAim || velocity.len2() < Arena.MIN_THROW_SPEED_SQUARED) return
        shot.launch(velocity)
        throwsLeft--
        onShotEvent(ShotEvent(ShotCue.LAUNCH, orbX, orbY))
    }

    fun update(delta: Float) {
        when (shotState) {
            ShotState.IN_FLIGHT -> {
                shot.update(delta)
                if (shotState == ShotState.HIT) {
                    onLevelCompleted(levelIndex)
                    if (level.charge == null) {
                        val target = level.targets.single()
                        onShotEvent(ShotEvent(ShotCue.RELAY, target.x, target.y, target = target))
                    }
                }
            }
            ShotState.HIT -> {
                if (advancing && waitForResult(delta, HIT_DELAY)) openLevel(levelIndex + 1)
            }
            ShotState.MISSED -> {
                if (!outOfThrows && waitForResult(delta, MISS_DELAY)) resetShot()
            }
            ShotState.READY -> Unit
        }
    }

    fun restart() {
        if (advancing) return
        openLevel(if (complete) 0 else levelIndex)
    }

    private fun waitForResult(delta: Float, delay: Float): Boolean {
        resultTime += delta.coerceIn(0f, 0.15f)
        return resultTime >= delay
    }

    private fun openLevel(index: Int) {
        val nextShot = newShot(index)
        shot.dispose()
        shot = nextShot
        levelIndex = index
        resultTime = 0f
        throwsLeft = level.throwLimit
    }

    private fun newShot(index: Int) = ShotWorld(levels[index]) { onShotEvent(it) }

    private fun resetShot() {
        shot.reset()
        resultTime = 0f
    }

    override fun dispose() = shot.dispose()

    private companion object {
        const val HIT_DELAY = 0.9f
        const val MISS_DELAY = 0.7f
    }
}
