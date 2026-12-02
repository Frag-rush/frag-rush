package com.fragrush

import com.badlogic.gdx.math.Interpolation
import com.badlogic.gdx.math.MathUtils

internal enum class ThrowPose(val handX: Float, val handY: Float) {
    READY(189f, 176f),
    AIM(90f, 94f),
    RELEASE(372f, 70f),
    FOLLOW_THROUGH(378f, 215f),
}

internal data class EnemyPose(
    val offsetX: Float,
    val lift: Float,
    val heightScale: Float,
    val rotation: Float,
    val opacity: Float = 1f,
)

internal class YardAnimation {
    private var throwTime = THROW_END
    private val knockedDown = mutableMapOf<RelayTarget, Float>()

    var aiming = false
    var elapsed = 0f
        private set

    val heroPose: ThrowPose
        get() = when {
            aiming -> ThrowPose.AIM
            throwTime < RELEASE_END -> ThrowPose.RELEASE
            throwTime < THROW_END -> ThrowPose.FOLLOW_THROUGH
            else -> ThrowPose.READY
        }

    val heroStretch: Float
        get() = when (heroPose) {
            ThrowPose.READY -> 1f + 0.042f * MathUtils.sin(elapsed * 3.2f)
            ThrowPose.FOLLOW_THROUGH -> {
                val blend = (throwTime - RELEASE_END) / (THROW_END - RELEASE_END)
                1f - 0.045f * MathUtils.sinDeg(blend * 180f)
            }
            else -> 1f
        }

    val heldPosition get() = YardRig.hand(heroPose, heroStretch)

    fun onShotEvent(event: ShotEvent) {
        when (event.cue) {
            ShotCue.LAUNCH -> throwTime = 0f
            ShotCue.RELAY -> knockedDown[RelayTarget(event.x, event.y)] = 0f
            else -> Unit
        }
    }

    fun update(delta: Float) {
        val elapsed = delta.coerceIn(0f, 0.15f)
        this.elapsed += elapsed
        throwTime = minOf(THROW_END, throwTime + elapsed)
        for (entry in knockedDown.entries) {
            entry.setValue(minOf(KNOCKDOWN_TIME + FADE_TIME, entry.value + elapsed))
        }
    }

    fun enemyPose(target: RelayTarget, threat: Float): EnemyPose {
        val hitTime = knockedDown[target]
        if (hitTime == null) {
            val flinch = threat.coerceIn(0f, 1f)
            val rhythm = elapsed * (1.55f + target.x * 0.09f) + target.x
            val weightShift = MathUtils.sin(rhythm)
            val breath = MathUtils.sin(rhythm * 1.28f)
            return EnemyPose(
                offsetX = 0.13f * weightShift + 0.15f * flinch,
                lift = 0f,
                heightScale = 1f + 0.055f * breath - 0.19f * flinch,
                rotation = 3.5f * weightShift - 12f * flinch,
            )
        }

        val phase = (hitTime / KNOCKDOWN_TIME).coerceIn(0f, 1f)
        val settle = Interpolation.pow2Out.apply(phase)
        val fade = ((hitTime - KNOCKDOWN_TIME) / FADE_TIME).coerceIn(0f, 1f)
        return EnemyPose(
            offsetX = 0.53f * settle + 0.12f * fade,
            lift = 0.38f * MathUtils.sinDeg(phase * 180f),
            heightScale = 1f - 0.15f * settle - 0.12f * fade,
            rotation = -79f * settle,
            opacity = 1f - Interpolation.smooth.apply(fade),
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
        const val FADE_TIME = 0.43f
    }
}
