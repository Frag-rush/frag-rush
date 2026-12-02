package com.fragrush

import com.badlogic.gdx.math.Interpolation
import com.badlogic.gdx.math.MathUtils

internal enum class ThrowPose { READY, AIM, RELEASE, FOLLOW_THROUGH }

internal data class EnemyPose(val offsetX: Float, val lift: Float, val heightScale: Float, val rotation: Float)

internal class YardAnimation {
    private var throwTime = THROW_END
    private val knockedDown = mutableMapOf<RelayTarget, Float>()

    var aiming = false

    val heroPose: ThrowPose
        get() = when {
            aiming -> ThrowPose.AIM
            throwTime < RELEASE_END -> ThrowPose.RELEASE
            throwTime < THROW_END -> ThrowPose.FOLLOW_THROUGH
            else -> ThrowPose.READY
        }

    fun onShotEvent(event: ShotEvent) {
        when (event.cue) {
            ShotCue.LAUNCH -> throwTime = 0f
            ShotCue.RELAY -> knockedDown[RelayTarget(event.x, event.y)] = 0f
            else -> Unit
        }
    }

    fun update(delta: Float) {
        val elapsed = delta.coerceIn(0f, 0.15f)
        throwTime = minOf(THROW_END, throwTime + elapsed)
        for (entry in knockedDown.entries) {
            entry.setValue(minOf(KNOCKDOWN_TIME, entry.value + elapsed))
        }
    }

    fun enemyPose(target: RelayTarget, threat: Float): EnemyPose {
        val hitTime = knockedDown[target]
        if (hitTime == null) {
            val flinch = threat.coerceIn(0f, 1f)
            return EnemyPose(0.15f * flinch, 0f, 1f - 0.19f * flinch, -12f * flinch)
        }

        val phase = hitTime / KNOCKDOWN_TIME
        val settle = Interpolation.pow2Out.apply(phase)
        return EnemyPose(
            offsetX = 0.53f * settle,
            lift = 0.38f * MathUtils.sinDeg(phase * 180f),
            heightScale = 1f - 0.15f * settle,
            rotation = -79f * settle,
        )
    }

    fun clear() {
        aiming = false
        throwTime = THROW_END
        knockedDown.clear()
    }

    private companion object {
        const val RELEASE_END = 0.11f
        const val THROW_END = 0.35f
        const val KNOCKDOWN_TIME = 0.47f
    }
}
