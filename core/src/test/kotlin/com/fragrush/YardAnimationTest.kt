package com.fragrush

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class YardAnimationTest {
    @Test
    fun holdingAimContinuesMovingTheThrowingHandBeforeRelease() {
        val animation = YardAnimation()
        assertEquals(ThrowPose.READY, animation.heroPose)
        animation.aiming = true
        assertEquals(ThrowPose.WINDUP_LIFT, animation.heroPose)
        animation.update(0.10f)
        assertEquals(ThrowPose.WINDUP_COCK, animation.heroPose)

        repeat(2) { animation.update(0.10f) }
        assertEquals(ThrowPose.WINDUP_HOLD, animation.heroPose)
        val heldGrip = animation.heldPosition
        repeat(6) { animation.update(0.10f) }
        assertEquals(ThrowPose.WINDUP_SETTLE, animation.heroPose)
        assertNotEquals(heldGrip, animation.heldPosition)

        animation.onShotEvent(ShotEvent(ShotCue.LAUNCH, YardRig.releasePoint.x, YardRig.releasePoint.y))
        animation.aiming = false
        assertEquals(ThrowPose.RELEASE, animation.heroPose)
        assertEquals(YardRig.releasePoint, animation.heldPosition)
        animation.update(0.13f)
        assertEquals(ThrowPose.FOLLOW_THROUGH, animation.heroPose)
        repeat(3) { animation.update(0.1f) }
        assertEquals(ThrowPose.READY, animation.heroPose)
    }

    @Test
    fun bodyRecoilsAndHeadStaysDazedForItsOwnDuration() {
        val animation = YardAnimation()
        val blue = Arena.harborLock.targets.first()
        val red = Arena.harborLock.targets.last()
        animation.onShotEvent(ShotEvent(ShotCue.GUARD_BODY, blue.x, blue.y, target = blue))
        animation.onShotEvent(ShotEvent(ShotCue.GUARD_HEAD, red.x, red.y, target = red))
        assertEquals(GuardFrame.RECOIL, animation.enemyPose(blue, 0f).frame)
        assertEquals(GuardFrame.DAZED, animation.enemyPose(red, 0f).frame)

        repeat(5) { animation.update(0.1f) }
        assertNotEquals(GuardFrame.RECOIL, animation.enemyPose(blue, 0f).frame)
        assertEquals(GuardFrame.DAZED, animation.enemyPose(red, 0f).frame)
        repeat(9) { animation.update(0.1f) }
        assertNotEquals(GuardFrame.DAZED, animation.enemyPose(red, 0f).frame)
    }

    @Test
    fun proximityAndNearbyBlastAlertTheGuardAndAHitPlaysGroundedFallAndFade() {
        val animation = YardAnimation()
        val blue = Arena.harborLock.targets.first()
        val red = Arena.harborLock.targets.last()
        assertEquals(GuardFrame.ALERT, animation.enemyPose(blue, 1f).frame)
        animation.onShotEvent(ShotEvent(ShotCue.BLAST, blue.x, blue.y))
        assertEquals(GuardFrame.ALERT, animation.enemyPose(blue, 0f).frame)
        assertEquals(GuardFrame.ALERT, animation.enemyPose(red, 0f).frame)

        animation.onShotEvent(ShotEvent(ShotCue.RELAY, blue.x, blue.y))
        assertEquals(GuardFrame.RECOIL, animation.enemyPose(blue, 0f).frame)
        repeat(6) { animation.update(0.1f) }
        val fading = animation.enemyPose(blue, 0f)
        assertEquals(GuardFrame.DOWN, fading.frame)
        assertTrue(fading.opacity > 0f && fading.opacity < 1f)
        repeat(6) { animation.update(0.1f) }
        assertEquals(0f, animation.enemyPose(blue, 0f).opacity, 0.001f)
        assertEquals(1f, animation.enemyPose(red, 0f).opacity, 0f)

        animation.clear()
        assertEquals(1f, animation.enemyPose(blue, 0f).opacity, 0f)
        assertEquals(ThrowPose.READY, animation.heroPose)
    }

    @Test
    fun heldGrenadeFollowsTheGripAndBothActorsMoveAtRest() {
        val animation = YardAnimation()
        val blue = Arena.harborLock.targets.first()
        val red = Arena.harborLock.targets.last()
        val readyGrip = animation.heldPosition
        val blueIdle = animation.enemyPose(blue, 0f)
        val redIdle = animation.enemyPose(red, 0f)
        assertEquals(YardRig.hand(ThrowPose.READY), readyGrip)

        animation.update(0.15f)
        assertEquals(readyGrip.x, animation.heldPosition.x, 0f)
        assertNotEquals(readyGrip.y, animation.heldPosition.y, 0.005f)
        assertNotEquals(blueIdle, animation.enemyPose(blue, 0f))
        assertNotEquals(redIdle, animation.enemyPose(red, 0f))
    }
}
