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
    HERO(1f, 0.87f, 0.75f, 0.61f, 0.95f, 0.45f, 0.54f),
    GUARD(-1f, 0.98f, 0.69f, 0.49f, 1.08f, 0.40f, 0.49f);

    fun nearArm(pose: RigPose): RigArm = arm(pose, near = true)

    fun farArm(pose: RigPose): RigArm = arm(pose, near = false)

    fun hips(pose: RigPose): WorldPoint = WorldPoint(pose.hips.x, waist + pose.hips.y)

    fun neck(pose: RigPose): WorldPoint {
        return hips(pose) + WorldPoint(0.045f * facing, torsoHeight - 0.14f).rotated(pose.torsoAngle)
    }

    private fun arm(pose: RigPose, near: Boolean): RigArm {
        val offset = if (near) -0.26f else 0.27f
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
    private val nearSkin = RigArmSkin(part("near-arm"), 0.46f)
    private val farSkin = RigArmSkin(part("far-arm"), 0.44f)
    private val holdSkin = atlas.findRegion("gripping-arm")?.let { RigArmSkin(it, 0.46f) }
    private val legTransform = Affine2()
    val charge get() = part("charge")

    fun draw(batch: SpriteBatch, feet: WorldPoint, pose: RigPose, alpha: Float, carryingCharge: Boolean = false) {
        batch.setColor(1f, 1f, 1f, alpha)
        drawLegs(batch, feet, pose)
        batch.setColor(0.86f, 0.86f, 0.86f, alpha)
        farSkin.draw(batch, feet, body.farArm(pose))
        batch.setColor(1f, 1f, 1f, alpha)
        drawBodyPart(batch, torso, feet + body.hips(pose), body.torsoHeight, pose.torsoAngle, 0.13f)
        val skin = if (carryingCharge && !pose.openHand) requireNotNull(holdSkin) else nearSkin
        skin.draw(batch, feet, body.nearArm(pose))
        drawBodyPart(batch, head, feet + body.neck(pose), body.headHeight, pose.torsoAngle + pose.headAngle, 0.14f)
    }

    private fun drawLegs(batch: SpriteBatch, feet: WorldPoint, pose: RigPose) {
        val height = body.legsHeight
        val width = height * legs.regionWidth / legs.regionHeight
        legTransform.idt()
        // Shear toward the moving hips while preserving both sole positions.
        legTransform.m01 = pose.hips.x / height
        legTransform.m11 = 1f + pose.hips.y / height
        legTransform.m02 = feet.x - width / 2f
        legTransform.m12 = feet.y
        batch.draw(legs, width, height, legTransform)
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

internal operator fun WorldPoint.plus(other: WorldPoint) = WorldPoint(x + other.x, y + other.y)

internal fun WorldPoint.lerp(other: WorldPoint, weight: Float) =
    WorldPoint(MathUtils.lerp(x, other.x, weight), MathUtils.lerp(y, other.y, weight))

private fun WorldPoint.rotated(degrees: Float): WorldPoint {
    val sin = MathUtils.sinDeg(degrees)
    val cos = MathUtils.cosDeg(degrees)
    return WorldPoint(x * cos - y * sin, x * sin + y * cos)
}
