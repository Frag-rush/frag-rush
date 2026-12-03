package com.fragrush

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class YardAnimationTest {
    private val heroFeet = requireNotNull(TestLevels.yard.yard).heroFeet

    @Test
    fun holdingAimContinuesMovingTheThrowingHandBeforeRelease() {
        val animation = YardAnimation()
        val readyGrip = animation.heldPosition(heroFeet)
        animation.hero.aiming = true
        repeat(3) { assertFalse(animation.update(0.10f)) }
        val heldGrip = animation.heldPosition(heroFeet)
        assertNotEquals(readyGrip, heldGrip)
        repeat(6) { animation.update(0.10f) }
        assertNotEquals(heldGrip, animation.heldPosition(heroFeet))

        animation.hero.requestRelease()
        assertFalse(animation.update(0.045f))
        val halfway = animation.heldPosition(heroFeet)
        assertNotEquals(TestLevels.yard.launchPoint, halfway)
        assertTrue(halfway.y > TestLevels.yard.launchPoint.y)
        assertFalse(animation.update(0.04f))
        assertFalse(animation.hero.pose.openHand)
        assertTrue(animation.update(0.01f))
        assertTrue(animation.hero.pose.openHand)
        assertEquals(TestLevels.yard.launchPoint, animation.heldPosition(heroFeet))
        assertFalse(animation.update(0.02f))
        animation.onShotEvent(ShotEvent(ShotCue.LAUNCH, TestLevels.yard.launchPoint.x, TestLevels.yard.launchPoint.y))
        assertEquals(TestLevels.yard.launchPoint, animation.heldPosition(heroFeet))
        animation.update(0.13f)
        assertNotEquals(TestLevels.yard.launchPoint, animation.heldPosition(heroFeet))
        repeat(4) { animation.update(0.1f) }
        assertFalse(animation.hero.releasePending)
    }

    @Test
    fun canceledReleaseDoesNotEmitAMarker() {
        val animation = YardAnimation()
        animation.hero.aiming = true
        animation.update(0.11f)
        animation.hero.requestRelease()
        animation.update(0.025f)
        animation.hero.cancelRelease()
        repeat(8) { assertFalse(animation.update(0.10f)) }
        assertFalse(animation.hero.releasePending)
    }

    @Test
    fun bodyRecoilsAndHeadStaysDazedForItsOwnDuration() {
        val animation = YardAnimation()
        val blue = TestLevels.yard.targets.first()
        val red = TestLevels.yard.targets.last()
        animation.onShotEvent(ShotEvent(ShotCue.GUARD_BODY, blue.x, blue.y, target = blue))
        animation.onShotEvent(ShotEvent(ShotCue.GUARD_HEAD, red.x, red.y, target = red))
        assertEquals(GuardFrame.RECOIL, animation.enemyPose(blue, 0f).frame)
        assertEquals(GuardFrame.DAZED, animation.enemyPose(red, 0f).frame)
        animation.update(0.08f)
        val torsoReaction = BlueGuardRigMotion.pose(animation.enemyPose(blue, 0f), animation.elapsed)
        val headReaction = BlueGuardRigMotion.pose(animation.enemyPose(red, 0f), animation.elapsed)
        assertTrue(torsoReaction.torsoAngle < headReaction.torsoAngle)
        assertTrue(headReaction.nearHand.y > torsoReaction.nearHand.y)

        repeat(5) { animation.update(0.1f) }
        assertNotEquals(GuardFrame.RECOIL, animation.enemyPose(blue, 0f).frame)
        assertEquals(GuardFrame.DAZED, animation.enemyPose(red, 0f).frame)
        repeat(9) { animation.update(0.1f) }
        assertNotEquals(GuardFrame.DAZED, animation.enemyPose(red, 0f).frame)
    }

    @Test
    fun proximityAndNearbyBlastAlertTheGuardAndAHitPlaysGroundedFallAndFade() {
        val animation = YardAnimation()
        val blue = TestLevels.yard.targets.first()
        val red = TestLevels.yard.targets.last()
        assertEquals(GuardFrame.ALERT, animation.enemyPose(blue, 1f).frame)
        animation.onShotEvent(ShotEvent(ShotCue.BLAST, blue.x, blue.y))
        assertEquals(GuardFrame.ALERT, animation.enemyPose(blue, 0f).frame)
        assertEquals(GuardFrame.ALERT, animation.enemyPose(red, 0f).frame)

        animation.onShotEvent(ShotEvent(ShotCue.GUARD_HEAD, blue.x, blue.y, target = blue))
        animation.update(0.10f)
        val reaction = animation.enemyPose(blue, 0f)
        val impactPose = BlueGuardRigMotion.pose(reaction, animation.elapsed)
        animation.onShotEvent(ShotEvent(ShotCue.RELAY, blue.x, blue.y, target = blue))
        val beginFall = animation.enemyPose(blue, 0f)
        assertEquals(GuardFrame.RECOIL, beginFall.frame)
        assertEquals(reaction.offsetX, beginFall.offsetX)
        assertEquals(impactPose, BlueGuardRigMotion.pose(beginFall, animation.elapsed))
        val feet = WorldPoint(blue.x, requireNotNull(blue.guard).feetY)
        val startingPlacement = BlueGuardRigMotion.placement(feet, beginFall.fallProgress)
        assertEquals(feet, startingPlacement.origin)
        assertEquals(0f, startingPlacement.tilt, 0f)
        repeat(6) { animation.update(0.1f) }
        val fading = animation.enemyPose(blue, 0f)
        assertEquals(GuardFrame.DOWN, fading.frame)
        assertTrue(BlueGuardRigMotion.placement(feet, fading.fallProgress).tilt < -75f)
        assertTrue(fading.opacity > 0f && fading.opacity < 1f)
        repeat(6) { animation.update(0.1f) }
        assertEquals(0f, animation.enemyPose(blue, 0f).opacity, 0.001f)
        assertEquals(1f, animation.enemyPose(red, 0f).opacity, 0f)

        animation.clear()
        assertEquals(1f, animation.enemyPose(blue, 0f).opacity, 0f)
        assertFalse(animation.hero.aiming)
    }

    @Test
    fun heldGrenadeFollowsTheGripAndBothActorsMoveAtRest() {
        val animation = YardAnimation()
        val blue = TestLevels.yard.targets.first()
        val red = TestLevels.yard.targets.last()
        val readyGrip = animation.heldPosition(heroFeet)
        val blueIdle = animation.enemyPose(blue, 0f)
        val redIdle = animation.enemyPose(red, 0f)
        assertEquals(RigBody.HERO.nearArm(animation.hero.pose).hand + heroFeet, readyGrip)

        animation.update(0.15f)
        assertEquals(readyGrip.x, animation.heldPosition(heroFeet).x, 0f)
        assertNotEquals(readyGrip.y, animation.heldPosition(heroFeet).y, 0.005f)
        assertNotEquals(blueIdle, animation.enemyPose(blue, 0f))
        assertNotEquals(redIdle, animation.enemyPose(red, 0f))
    }

    @Test
    fun releasePosePreservesTheLengthsOfBothArmBones() {
        val animation = YardAnimation()
        animation.hero.requestRelease()
        animation.update(0.10f)
        val arm = RigBody.HERO.nearArm(animation.hero.pose)
        assertEquals(YardRig.releaseOffset, arm.hand)
        assertEquals(RigBody.HERO.upperArm, distance(arm.shoulder, arm.elbow), 0.001f)
        assertEquals(RigBody.HERO.forearm, distance(arm.elbow, arm.hand), 0.002f)
    }

    private fun distance(a: WorldPoint, b: WorldPoint): Float = kotlin.math.hypot(a.x - b.x, a.y - b.y)
}
