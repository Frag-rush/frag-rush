package com.fragrush

import com.badlogic.gdx.math.Interpolation
import com.badlogic.gdx.math.MathUtils

internal enum class GuardFrame { IDLE, WEIGHT_SHIFT, ALERT, RECOIL, DAZED, DOWN }

internal data class EnemyPose(
    val frame: GuardFrame,
    val offsetX: Float = 0f,
    val heightScale: Float = 1f,
    val opacity: Float = 1f,
    val reaction: Float = 0f,
)

internal class YardAnimation {
    val hero = HeroRigMotion()
    private val knockedDown = mutableMapOf<RelayTarget, Float>()
    private val reactions = mutableMapOf<RelayTarget, Reaction>()
    private var blast: ShotEvent? = null
    private var blastAge = BLAST_REACTION_TIME

    var elapsed = 0f
        private set

    fun heldPosition(feet: WorldPoint): WorldPoint = feet + RigBody.HERO.nearArm(hero.pose).hand

    fun onShotEvent(event: ShotEvent) {
        when (event.cue) {
            ShotCue.LAUNCH -> hero.released()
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

    fun update(delta: Float): Boolean {
        val step = delta.coerceIn(0f, 0.15f)
        elapsed += step
        val release = hero.update(step)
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
        return release
    }

    fun enemyPose(target: RelayTarget, threat: Float): EnemyPose {
        knockedDown[target]?.let { return downedPose(it) }
        reactions[target]?.let { return impactPose(it) }
        val alarm = maxOf(threat, if (blastNear(target)) 1f - blastAge / BLAST_REACTION_TIME else 0f)
        if (alarm > 0f) return EnemyPose(GuardFrame.ALERT, 0.06f * alarm, reaction = alarm.coerceIn(0f, 1f))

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
        val rise = (age / 0.045f).coerceIn(0f, 1f)
        return if (reaction.head) {
            EnemyPose(GuardFrame.DAZED, 0.075f * MathUtils.sin(age * 19f) * settle, reaction = rise * (0.58f + 0.42f * settle))
        } else {
            val frame = if (age < 0.20f) GuardFrame.RECOIL else GuardFrame.ALERT
            EnemyPose(frame, 0.17f * settle, reaction = rise * (0.38f + 0.62f * settle))
        }
    }

    private fun downedPose(age: Float): EnemyPose {
        val phase = (age / KNOCKDOWN_TIME).coerceIn(0f, 1f)
        val slide = Interpolation.pow2Out.apply(phase)
        val fade = ((age - KNOCKDOWN_TIME) / FADE_TIME).coerceIn(0f, 1f)
        val frame = if (age < 0.15f) GuardFrame.RECOIL else GuardFrame.DOWN
        return EnemyPose(frame, 0.38f * slide, opacity = 1f - Interpolation.smooth.apply(fade), reaction = slide)
    }

    fun clear() {
        hero.clear()
        knockedDown.clear()
        reactions.clear()
        blast = null
    }

    private data class Reaction(val head: Boolean, var age: Float = 0f) {
        val duration get() = if (head) 1.25f else 0.34f
    }

    private companion object {
        const val KNOCKDOWN_TIME = 0.49f
        const val FADE_TIME = 0.41f
        const val BLAST_REACTION_TIME = 0.42f
    }
}
