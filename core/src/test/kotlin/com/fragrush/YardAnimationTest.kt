package com.fragrush

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class YardAnimationTest {
    @Test
    fun aimingAndAcceptedLaunchPlayTheFourHeroPoses() {
        val animation = YardAnimation()
        assertEquals(ThrowPose.READY, animation.heroPose)

        animation.aiming = true
        assertEquals(ThrowPose.AIM, animation.heroPose)
        animation.aiming = false
        assertEquals(ThrowPose.READY, animation.heroPose)

        animation.onShotEvent(ShotEvent(ShotCue.LAUNCH, Arena.ORB_X, Arena.ORB_Y))
        assertEquals(ThrowPose.RELEASE, animation.heroPose)
        animation.update(0.13f)
        assertEquals(ThrowPose.FOLLOW_THROUGH, animation.heroPose)
        repeat(3) { animation.update(0.1f) }
        assertEquals(ThrowPose.READY, animation.heroPose)
    }

    @Test
    fun threatBendsTheGuardAndAHitStaysDownUntilRestart() {
        val animation = YardAnimation()
        val blue = Arena.harborLock.targets.first()
        val red = Arena.harborLock.targets.last()
        val idle = animation.enemyPose(blue, 0f)
        val threatened = animation.enemyPose(blue, 1f)
        assertTrue(threatened.heightScale < idle.heightScale)
        assertTrue(threatened.rotation < idle.rotation)
        assertEquals(idle, animation.enemyPose(blue, 0f))

        animation.onShotEvent(ShotEvent(ShotCue.RELAY, blue.x, blue.y))
        animation.update(0.12f)
        assertTrue(animation.enemyPose(blue, 0f).lift > 0f)
        repeat(4) { animation.update(0.12f) }
        val fading = animation.enemyPose(blue, 0f)
        assertTrue(fading.opacity > 0f && fading.opacity < 1f)
        repeat(10) { animation.update(0.1f) }
        val down = animation.enemyPose(blue, 0f)
        assertTrue(down.rotation < -60f)
        assertEquals(0f, down.lift, 0.001f)
        assertEquals(0f, down.opacity, 0.001f)
        assertEquals(1f, animation.enemyPose(red, 0f).opacity, 0f)

        animation.onShotEvent(ShotEvent(ShotCue.LAUNCH, Arena.ORB_X, Arena.ORB_Y))
        assertEquals(down, animation.enemyPose(blue, 0f))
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

        animation.aiming = true
        assertEquals(YardRig.hand(ThrowPose.AIM), animation.heldPosition)
        assertTrue(animation.heldPosition.y > readyGrip.y)
    }
}
