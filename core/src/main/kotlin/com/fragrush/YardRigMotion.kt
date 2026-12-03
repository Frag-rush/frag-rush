package com.fragrush

import com.badlogic.gdx.math.Interpolation
import com.badlogic.gdx.math.MathUtils

internal class HeroRigMotion {
    private var phase = Phase.IDLE
    private var time = 0f
    private var clock = 0f
    private var start = idle

    var aiming: Boolean
        get() = phase == Phase.AIMING
        set(value) {
            if (value && phase != Phase.AIMING && !releasePending) transition(Phase.AIMING)
            if (!value && phase == Phase.AIMING) transition(Phase.RELAXING)
        }

    val releasePending get() = phase == Phase.WHIP || phase == Phase.RELEASE_MARK

    val pose: RigPose
        get() = when (phase) {
            Phase.IDLE -> idleAt(clock)
            Phase.AIMING -> windup()
            Phase.WHIP -> start.mix(release, ease(time / WHIP_TIME)).copy(openHand = false)
            Phase.RELEASE_MARK -> release
            Phase.RECOVERY -> recover()
            Phase.RELAXING -> start.mix(idleAt(clock), ease(time / RELAX_TIME))
        }

    fun requestRelease() = transition(Phase.WHIP)

    fun released() {
        phase = Phase.RECOVERY
        time = 0f
    }

    fun update(delta: Float): Boolean {
        clock += delta
        time += delta
        if (phase == Phase.WHIP && time >= WHIP_TIME) {
            phase = Phase.RELEASE_MARK
            time = 0f
            return true
        }
        if ((phase == Phase.RECOVERY && time >= RECOVERY_TIME) || (phase == Phase.RELAXING && time >= RELAX_TIME)) {
            phase = Phase.IDLE
        }
        return false
    }

    fun cancelRelease() {
        if (releasePending) transition(Phase.RELAXING)
    }

    fun clear() {
        phase = Phase.IDLE
        time = 0f
    }

    private fun transition(next: Phase) {
        start = pose
        phase = next
        time = 0f
    }

    private fun windup(): RigPose {
        val breath = MathUtils.sin(time * 5.2f)
        val hold = cock.copy(
            torsoAngle = cock.torsoAngle + 1.3f * breath,
            nearHand = WorldPoint(cock.nearHand.x + 0.028f * breath, cock.nearHand.y + 0.028f * breath),
            headAngle = cock.headAngle + 1.8f * breath,
        )
        return if (time < LIFT_TIME) {
            start.mix(lift, ease(time / LIFT_TIME))
        } else {
            lift.mix(hold, ease((time - LIFT_TIME) / (WINDUP_TIME - LIFT_TIME)))
        }
    }

    private fun recover(): RigPose = if (time < FOLLOW_TIME) {
        release.mix(follow, ease(time / FOLLOW_TIME))
    } else {
        follow.mix(idleAt(clock), ease((time - FOLLOW_TIME) / (RECOVERY_TIME - FOLLOW_TIME)))
    }

    private fun idleAt(clock: Float): RigPose {
        val breath = MathUtils.sin(clock * 3.2f)
        return idle.copy(
            hips = WorldPoint(0.018f * breath, 0.022f * breath),
            torsoAngle = idle.torsoAngle + 1.2f * breath,
            nearHand = WorldPoint(idle.nearHand.x, idle.nearHand.y + 0.025f * breath),
        )
    }

    private enum class Phase { IDLE, AIMING, WHIP, RELEASE_MARK, RECOVERY, RELAXING }

    private companion object {
        const val LIFT_TIME = 0.11f
        const val WINDUP_TIME = 0.25f
        const val WHIP_TIME = 0.065f
        const val FOLLOW_TIME = 0.13f
        const val RECOVERY_TIME = 0.41f
        const val RELAX_TIME = 0.16f
        val idle = RigPose(WorldPoint(0f, 0f), -2f, 4f, WorldPoint(-0.07f, 1.04f), WorldPoint(0.64f, 0.78f))
        val lift = RigPose(WorldPoint(-0.045f, -0.02f), 5f, -4f, WorldPoint(-0.34f, 1.39f), WorldPoint(0.69f, 1.02f))
        val cock = RigPose(WorldPoint(-0.10f, -0.06f), 13f, -8f, WorldPoint(-0.62f, 1.65f), WorldPoint(0.75f, 1.17f))
        val release = RigPose(WorldPoint(0.17f, 0.025f), -24f, 4f, YardRig.releaseOffset, WorldPoint(-0.43f, 0.77f), true)
        val follow = RigPose(WorldPoint(0.18f, -0.085f), -30f, 14f, WorldPoint(0.99f, 0.91f), WorldPoint(-0.47f, 0.74f), true)

        fun ease(value: Float): Float = Interpolation.smooth.apply(value.coerceIn(0f, 1f))
    }
}

internal object BlueGuardRigMotion {
    fun pose(enemy: EnemyPose, time: Float): RigPose {
        val breath = MathUtils.sin(time * 3.1f)
        val idle = resting.copy(
            hips = WorldPoint(0.022f * breath, 0.017f * breath),
            torsoAngle = resting.torsoAngle + 1.45f * breath,
            headAngle = resting.headAngle + 2.4f * MathUtils.sin(time * 2.3f),
        )
        val reaction = when (enemy.frame) {
            GuardFrame.ALERT -> cover
            GuardFrame.RECOIL -> recoil
            GuardFrame.DAZED -> dazed.copy(headAngle = dazed.headAngle + 10f * MathUtils.sin(time * 19f))
            else -> idle
        }
        return idle.mix(reaction, enemy.reaction)
    }

    private val resting = RigPose(WorldPoint(0f, 0f), 2f, 1f, WorldPoint(0.32f, 0.77f), WorldPoint(-0.52f, 0.88f))
    private val cover = RigPose(WorldPoint(0.06f, -0.12f), 11f, -6f, WorldPoint(-0.29f, 1.32f), WorldPoint(-0.64f, 1.04f), true)
    private val recoil = RigPose(WorldPoint(0.10f, -0.06f), -24f, -12f, WorldPoint(0.78f, 0.94f), WorldPoint(-0.54f, 1.12f), true)
    private val dazed = RigPose(WorldPoint(0.025f, -0.095f), -5f, 14f, WorldPoint(0.23f, 1.47f), WorldPoint(-0.39f, 0.64f), true)
}
