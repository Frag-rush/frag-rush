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
            Phase.WHIP -> whip()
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
        val breath = MathUtils.sin(time * 4.1f)
        val hold = cock.copy(
            torsoAngle = cock.torsoAngle + 1.3f * breath,
            nearHand = WorldPoint(cock.nearHand.x + 0.034f * breath, cock.nearHand.y + 0.021f * breath),
            headAngle = cock.headAngle + 1.1f * breath,
        )
        return if (time < LIFT_TIME) {
            start.mix(lift, ease(time / LIFT_TIME))
        } else {
            lift.mix(hold, ease((time - LIFT_TIME) / (WINDUP_TIME - LIFT_TIME)))
        }
    }

    private fun whip(): RigPose {
        val weight = ease(time / WHIP_TIME)
        val pose = start.mix(release, weight)
        // Carry the grenade above the helmet as the arm passes forward.
        val lift = 0.40f * MathUtils.sin(MathUtils.PI * weight)
        return pose.copy(nearHand = pose.nearHand + WorldPoint(0f, lift), openHand = false)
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
        const val WHIP_TIME = 0.09f
        const val FOLLOW_TIME = 0.13f
        const val RECOVERY_TIME = 0.41f
        const val RELAX_TIME = 0.16f
        val idle = RigPose(WorldPoint(0f, 0f), -3f, 3f, WorldPoint(-0.55f, 1.02f), WorldPoint(0.69f, 1.03f))
        val lift = RigPose(WorldPoint(-0.04f, -0.025f), 3f, -3f, WorldPoint(-0.67f, 1.47f), WorldPoint(0.71f, 1.17f))
        val cock = RigPose(WorldPoint(-0.10f, -0.045f), 8f, -6f, WorldPoint(-0.71f, 1.98f), WorldPoint(0.87f, 1.37f))
        val release = RigPose(WorldPoint(0.22f, 0.04f), -33f, 22f, YardRig.releaseOffset, WorldPoint(-0.32f, 0.66f), true)
        val follow = RigPose(WorldPoint(0.18f, -0.095f), -28f, 19f, WorldPoint(0.91f, 0.82f), WorldPoint(-0.46f, 0.75f), true)

        fun ease(value: Float): Float = Interpolation.smooth.apply(value.coerceIn(0f, 1f))
    }
}

internal object BlueGuardRigMotion {
    fun pose(enemy: EnemyPose, time: Float): RigPose {
        enemy.fallFrom?.let { return it.mix(fallen, enemy.fallProgress) }
        val breath = MathUtils.sin(time * 3.1f)
        val idle = resting.copy(
            hips = WorldPoint(0.022f * breath, 0.017f * breath),
            torsoAngle = resting.torsoAngle + 1.45f * breath,
            headAngle = resting.headAngle + 2.4f * MathUtils.sin(time * 2.3f),
        )
        val reaction = when (enemy.frame) {
            GuardFrame.ALERT -> cover
            GuardFrame.RECOIL -> recoil
            GuardFrame.DAZED -> dazed.copy(headAngle = dazed.headAngle + 6f * MathUtils.sin(time * 14f))
            else -> idle
        }
        return idle.mix(reaction, enemy.reaction)
    }

    private val resting = RigPose(WorldPoint(0f, 0f), 3f, -1f, WorldPoint(0.42f, 0.64f), WorldPoint(-0.44f, 0.63f))
    private val cover = RigPose(WorldPoint(0.06f, -0.10f), 7f, -5f, WorldPoint(-0.11f, 1.22f), WorldPoint(-0.67f, 1.18f))
    private val recoil = RigPose(WorldPoint(0.12f, -0.035f), -23f, 13f, WorldPoint(-0.23f, 1.28f), WorldPoint(-0.66f, 1.43f), true)
    private val dazed = RigPose(WorldPoint(0.06f, -0.065f), 8f, 15f, WorldPoint(0.53f, 0.70f), WorldPoint(-0.22f, 1.80f))
    private val fallen = RigPose(WorldPoint(0.13f, -0.32f), 32f, 23f, WorldPoint(-0.38f, 0.46f), WorldPoint(-0.66f, 0.53f))
}
