package com.fragrush

import com.badlogic.gdx.math.Interpolation
import com.badlogic.gdx.math.MathUtils

internal enum class ThrowPose(val handX: Float, val handY: Float, val windupIndex: Int = -1) {
    READY(189f, 176f),
    AIM(90f, 94f),
    RELEASE(372f, 70f),
    FOLLOW_THROUGH(378f, 215f),
    WINDUP_LIFT(175f, 168f, 0),
    WINDUP_COCK(99f, 98f, 1),
    WINDUP_HOLD(118f, 90f, 2),
    WINDUP_SETTLE(135f, 98f, 3),
}

internal enum class GuardFrame { IDLE, WEIGHT_SHIFT, ALERT, RECOIL, DAZED, DOWN }

internal data class EnemyPose(
    val frame: GuardFrame,
    val offsetX: Float = 0f,
    val heightScale: Float = 1f,
    val opacity: Float = 1f,
)

internal class YardAnimation {
    private var throwTime = THROW_END
    private var aimTime = 0f
    private val knockedDown = mutableMapOf<RelayTarget, Float>()
    private val reactions = mutableMapOf<RelayTarget, Reaction>()
    private var blast: ShotEvent? = null
    private var blastAge = BLAST_REACTION_TIME

    var aiming = false
        set(value) {
            if (field == value) return
            field = value
            aimTime = 0f
        }
    var elapsed = 0f
        private set

    val heroPose: ThrowPose
        get() = when {
            aiming -> windupPose()
            throwTime < RELEASE_END -> ThrowPose.RELEASE
            throwTime < THROW_END -> ThrowPose.FOLLOW_THROUGH
            else -> ThrowPose.READY
        }

    val heroStretch: Float
        get() = when (heroPose) {
            ThrowPose.READY -> 1f + 0.036f * MathUtils.sin(elapsed * 3.2f)
            ThrowPose.WINDUP_HOLD, ThrowPose.WINDUP_SETTLE -> 1f + 0.026f * MathUtils.sin(aimTime * 5.2f)
            ThrowPose.FOLLOW_THROUGH -> {
                val blend = (throwTime - RELEASE_END) / (THROW_END - RELEASE_END)
                1f - 0.045f * MathUtils.sinDeg(blend * 180f)
            }
            else -> 1f
        }

    fun heldPosition(feet: WorldPoint): WorldPoint = YardRig.hand(heroPose, feet, heroStretch)

    private fun windupPose(): ThrowPose = when {
        aimTime < 0.09f -> ThrowPose.WINDUP_LIFT
        aimTime < 0.18f -> ThrowPose.WINDUP_COCK
        aimTime < 0.25f -> ThrowPose.AIM
        (aimTime - 0.25f) % 0.92f < 0.57f -> ThrowPose.WINDUP_HOLD
        else -> ThrowPose.WINDUP_SETTLE
    }

    fun onShotEvent(event: ShotEvent) {
        when (event.cue) {
            ShotCue.LAUNCH -> throwTime = 0f
            ShotCue.RELAY -> {
                event.target?.let { target ->
                    knockedDown[target] = 0f
                    reactions.remove(target)
                }
            }
            ShotCue.BLAST -> {
                blast = event
                blastAge = 0f
            }
            ShotCue.GUARD_BODY, ShotCue.GUARD_HEAD -> reactToImpact(event)
            else -> Unit
        }
    }

    private fun reactToImpact(event: ShotEvent) {
        val target = event.target ?: return
        if (target in knockedDown) return
        val current = reactions[target]
        if (current?.head == true && event.cue == ShotCue.GUARD_BODY) return
        reactions[target] = Reaction(event.cue == ShotCue.GUARD_HEAD)
    }

    fun update(delta: Float) {
        val step = delta.coerceIn(0f, 0.15f)
        elapsed += step
        if (aiming) aimTime += step
        throwTime = minOf(THROW_END, throwTime + step)
        blastAge += step
        if (blastAge >= BLAST_REACTION_TIME) blast = null

        for (entry in knockedDown.entries) {
            entry.setValue(minOf(KNOCKDOWN_TIME + FADE_TIME, entry.value + step))
        }
        val iterator = reactions.values.iterator()
        while (iterator.hasNext()) {
            val reaction = iterator.next()
            reaction.age += step
            if (reaction.age >= reaction.duration) iterator.remove()
        }
    }

    fun enemyPose(target: RelayTarget, threat: Float): EnemyPose {
        knockedDown[target]?.let { return downedPose(it) }
        reactions[target]?.let { return impactPose(it) }
        if (threat > 0.27f || blastNear(target)) return EnemyPose(GuardFrame.ALERT, 0.06f)

        val rhythm = elapsed * (1.7f + target.x * 0.055f) + target.x
        val sway = MathUtils.sin(rhythm)
        val frame = if (sway > 0.37f) GuardFrame.WEIGHT_SHIFT else GuardFrame.IDLE
        return EnemyPose(frame, offsetX = 0.045f * sway, heightScale = 1f + 0.024f * MathUtils.sin(rhythm))
    }

    private fun blastNear(target: RelayTarget): Boolean {
        val event = blast ?: return false
        val dx = target.x - event.x
        val dy = target.y - event.y
        return dx * dx + dy * dy < 16f
    }

    private fun impactPose(reaction: Reaction): EnemyPose {
        val age = reaction.age
        val settle = 1f - Interpolation.pow2Out.apply(age / reaction.duration)
        return if (reaction.head) {
            EnemyPose(GuardFrame.DAZED, 0.075f * MathUtils.sin(age * 19f) * settle)
        } else {
            val frame = if (age < 0.20f) GuardFrame.RECOIL else GuardFrame.ALERT
            EnemyPose(frame, 0.17f * settle)
        }
    }

    private fun downedPose(age: Float): EnemyPose {
        val phase = (age / KNOCKDOWN_TIME).coerceIn(0f, 1f)
        val slide = Interpolation.pow2Out.apply(phase)
        val fade = ((age - KNOCKDOWN_TIME) / FADE_TIME).coerceIn(0f, 1f)
        val frame = if (age < 0.15f) GuardFrame.RECOIL else GuardFrame.DOWN
        return EnemyPose(frame, 0.38f * slide, opacity = 1f - Interpolation.smooth.apply(fade))
    }

    fun clear() {
        aiming = false
        throwTime = THROW_END
        knockedDown.clear()
        reactions.clear()
        blast = null
    }

    private data class Reaction(val head: Boolean, var age: Float = 0f) {
        val duration get() = if (head) 1.25f else 0.34f
    }

    private companion object {
        const val RELEASE_END = 0.11f
        const val THROW_END = 0.35f
        const val KNOCKDOWN_TIME = 0.49f
        const val FADE_TIME = 0.41f
        const val BLAST_REACTION_TIME = 0.42f
    }
}
