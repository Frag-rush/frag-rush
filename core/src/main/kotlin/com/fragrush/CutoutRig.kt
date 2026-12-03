package com.fragrush

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.g2d.TextureAtlas
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Affine2
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.utils.Disposable
import kotlin.math.atan2
import kotlin.math.sqrt

internal data class RigPose(
    val hips: WorldPoint,
    val torsoAngle: Float,
    val headAngle: Float,
    val nearHand: WorldPoint,
    val farHand: WorldPoint,
    val openHand: Boolean = false,
) {
    fun mix(next: RigPose, weight: Float) = RigPose(
        hips.lerp(next.hips, weight),
        MathUtils.lerp(torsoAngle, next.torsoAngle, weight),
        MathUtils.lerp(headAngle, next.headAngle, weight),
        nearHand.lerp(next.nearHand, weight),
        farHand.lerp(next.farHand, weight),
        if (weight < 0.75f) openHand else next.openHand,
    )
}

internal data class RigArm(val shoulder: WorldPoint, val elbow: WorldPoint, val hand: WorldPoint)

internal enum class RigBody(
    val facing: Float,
    val waist: Float,
    val torsoHeight: Float,
    val headHeight: Float,
    val legsHeight: Float,
    val upperArm: Float,
    val forearm: Float,
) {
    HERO(1f, 0.79f, 0.73f, 0.66f, 0.85f, 0.44f, 0.53f),
    GUARD(-1f, 0.69f, 0.67f, 0.59f, 0.75f, 0.37f, 0.46f);

    fun nearArm(pose: RigPose): RigArm = arm(pose, near = true)

    fun farArm(pose: RigPose): RigArm = arm(pose, near = false)

    fun hips(pose: RigPose): WorldPoint = WorldPoint(pose.hips.x, waist + pose.hips.y)

    fun neck(pose: RigPose): WorldPoint {
        return hips(pose) + WorldPoint(0.045f * facing, torsoHeight - 0.14f).rotated(pose.torsoAngle)
    }

    private fun arm(pose: RigPose, near: Boolean): RigArm {
        val offset = if (near) -0.30f else 0.27f
        val shoulder = hips(pose) + WorldPoint(offset * facing, torsoHeight * 0.70f).rotated(pose.torsoAngle)
        val hand = if (near) pose.nearHand else pose.farHand
        // The visible elbows fold toward the viewer when the fists pass in front of the chest.
        val bend = if (near) 1f else -1f
        return solveArm(shoulder, hand, bend)
    }

    private fun solveArm(shoulder: WorldPoint, goal: WorldPoint, bend: Float): RigArm {
        val dx = goal.x - shoulder.x
        val dy = goal.y - shoulder.y
        val distance = sqrt(dx * dx + dy * dy)
        val length = distance.coerceIn(kotlin.math.abs(upperArm - forearm) + 0.001f, upperArm + forearm - 0.001f)
        val direction = atan2(dy, dx)
        val cosine = ((upperArm * upperArm + length * length - forearm * forearm) / (2f * upperArm * length))
            .coerceIn(-1f, 1f)
        val angle = direction + bend * kotlin.math.acos(cosine)
        val elbow = shoulder + WorldPoint(MathUtils.cos(angle) * upperArm, MathUtils.sin(angle) * upperArm)
        val hand = if (distance == length) goal else shoulder +
            WorldPoint(MathUtils.cos(direction) * length, MathUtils.sin(direction) * length)
        return RigArm(shoulder, elbow, hand)
    }
}

internal class CutoutRig(atlasName: String, private val body: RigBody) : Disposable {
    private val atlas = TextureAtlas(Gdx.files.internal("art/yard/rigs/$atlasName.atlas"))
    private val legs = part("legs")
    private val torso = part("torso")
    private val head = part("head")
    private val sleeve = part("sleeve")
    private val fist = part("fist")
    private val open = part("open")
    private val legTransform = Affine2()

    fun draw(batch: SpriteBatch, placement: RigPlacement, pose: RigPose, alpha: Float) {
        batch.setColor(1f, 1f, 1f, alpha)
        drawLegs(batch, placement, pose)
        batch.setColor(0.84f, 0.84f, 0.84f, alpha)
        val far = body.farArm(pose)
        val near = body.nearArm(pose)
        drawSleeve(batch, placement, far, 0.66f)
        drawGlove(batch, placement, far, fist, 0.66f)
        batch.setColor(1f, 1f, 1f, alpha)
        drawSleeve(batch, placement, near, 0.78f)
        val torsoAngle = placement.tilt + pose.torsoAngle
        drawBodyPart(batch, torso, placement.apply(body.hips(pose)), body.torsoHeight, torsoAngle, 0.16f)
        drawBodyPart(batch, head, placement.apply(body.neck(pose)), body.headHeight, torsoAngle + pose.headAngle, 0.16f)
        drawGlove(batch, placement, near, if (pose.openHand) open else fist, 0.78f)
    }

    private fun drawLegs(batch: SpriteBatch, placement: RigPlacement, pose: RigPose) {
        val height = body.legsHeight
        val width = height * legs.regionWidth / legs.regionHeight
        val origin = placement.apply(WorldPoint(-width / 2f, 0f))
        val hips = WorldPoint(pose.hips.x, height + pose.hips.y).rotated(placement.tilt)
        legTransform.setToRotation(placement.tilt)
        // Shear toward the moving hips while preserving both sole positions.
        legTransform.m01 = hips.x / height
        legTransform.m11 = hips.y / height
        legTransform.m02 = origin.x
        legTransform.m12 = origin.y
        batch.draw(legs, width, height, legTransform)
    }

    private fun drawSleeve(batch: SpriteBatch, placement: RigPlacement, arm: RigArm, thickness: Float) {
        drawBone(batch, sleeve, placement.apply(arm.shoulder), placement.apply(arm.elbow), 0.18f, 0.86f, thickness)
    }

    private fun drawGlove(batch: SpriteBatch, placement: RigPlacement, arm: RigArm, glove: TextureRegion, thickness: Float) {
        val tip = if (glove === open) 0.77f else 0.83f
        drawBone(batch, glove, placement.apply(arm.elbow), placement.apply(arm.hand), 0.16f, tip, thickness)
    }

    private fun drawBone(
        batch: SpriteBatch,
        region: TextureRegion,
        start: WorldPoint,
        end: WorldPoint,
        root: Float,
        tip: Float,
        thickness: Float,
    ) {
        val dx = end.x - start.x
        val dy = end.y - start.y
        val width = sqrt(dx * dx + dy * dy) / (tip - root)
        val height = width * region.regionHeight / region.regionWidth * thickness
        val originX = width * root
        val originY = height / 2f
        val angle = atan2(dy, dx) * MathUtils.radDeg
        batch.draw(region, start.x - originX, start.y - originY, originX, originY, width, height, 1f, 1f, angle)
    }

    private fun drawBodyPart(batch: SpriteBatch, part: TextureRegion, point: WorldPoint, height: Float, angle: Float, pivot: Float) {
        val width = height * part.regionWidth / part.regionHeight
        val x = width / 2f
        val y = height * pivot
        batch.draw(part, point.x - x, point.y - y, x, y, width, height, 1f, 1f, angle)
    }

    private fun part(name: String): TextureRegion = requireNotNull(atlas.findRegion(name)) { "Missing rig part $name" }

    override fun dispose() = atlas.dispose()
}

internal data class RigPlacement(val origin: WorldPoint, val tilt: Float = 0f) {
    fun apply(point: WorldPoint): WorldPoint = origin + point.rotated(tilt)
}

internal operator fun WorldPoint.plus(other: WorldPoint) = WorldPoint(x + other.x, y + other.y)

internal fun WorldPoint.lerp(other: WorldPoint, weight: Float) =
    WorldPoint(MathUtils.lerp(x, other.x, weight), MathUtils.lerp(y, other.y, weight))

private fun WorldPoint.rotated(degrees: Float): WorldPoint {
    val sin = MathUtils.sinDeg(degrees)
    val cos = MathUtils.cosDeg(degrees)
    return WorldPoint(x * cos - y * sin, x * sin + y * cos)
}
