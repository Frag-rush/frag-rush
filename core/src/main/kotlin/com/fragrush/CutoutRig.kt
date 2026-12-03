package com.fragrush

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.g2d.TextureAtlas
import com.badlogic.gdx.graphics.g2d.TextureRegion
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
    HERO(1f, 0.73f, 0.71f, 0.73f, 0.80f, 0.53f, 0.59f),
    GUARD(-1f, 0.64f, 0.61f, 0.62f, 0.70f, 0.45f, 0.51f);

    fun nearArm(pose: RigPose): RigArm = arm(pose, near = true)

    fun farArm(pose: RigPose): RigArm = arm(pose, near = false)

    fun hips(pose: RigPose): WorldPoint = WorldPoint(pose.hips.x, waist + pose.hips.y)

    fun neck(pose: RigPose): WorldPoint {
        return hips(pose) + WorldPoint(0.055f * facing, torsoHeight - 0.12f).rotated(pose.torsoAngle)
    }

    private fun arm(pose: RigPose, near: Boolean): RigArm {
        val offset = if (near) -0.23f else 0.25f
        val shoulder = hips(pose) + WorldPoint(offset * facing, torsoHeight * 0.68f).rotated(pose.torsoAngle)
        val hand = if (near) pose.nearHand else pose.farHand
        val bend = if (near) -facing else facing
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

    fun draw(batch: SpriteBatch, feet: WorldPoint, pose: RigPose, alpha: Float) {
        batch.setColor(1f, 1f, 1f, alpha)
        drawBodyPart(batch, legs, feet, body.legsHeight, 0f, 0.008f)
        batch.setColor(0.76f, 0.78f, 0.79f, alpha)
        drawArm(batch, feet, body.farArm(pose), fist)
        batch.setColor(1f, 1f, 1f, alpha)
        drawBodyPart(batch, torso, feet + body.hips(pose), body.torsoHeight, pose.torsoAngle, 0.12f)
        drawBodyPart(batch, head, feet + body.neck(pose), body.headHeight, pose.torsoAngle + pose.headAngle, 0.13f)
        drawArm(batch, feet, body.nearArm(pose), if (pose.openHand) open else fist)
    }

    private fun drawArm(batch: SpriteBatch, feet: WorldPoint, arm: RigArm, glove: TextureRegion) {
        drawBone(batch, sleeve, feet + arm.shoulder, feet + arm.elbow, 0.13f, 0.86f)
        drawBone(batch, glove, feet + arm.elbow, feet + arm.hand, 0.10f, if (glove === open) 0.77f else 0.83f)
    }

    private fun drawBone(batch: SpriteBatch, region: TextureRegion, start: WorldPoint, end: WorldPoint, root: Float, tip: Float) {
        val dx = end.x - start.x
        val dy = end.y - start.y
        val width = sqrt(dx * dx + dy * dy) / (tip - root)
        val height = width * region.regionHeight / region.regionWidth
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

internal operator fun WorldPoint.plus(other: WorldPoint) = WorldPoint(x + other.x, y + other.y)

internal fun WorldPoint.lerp(other: WorldPoint, weight: Float) =
    WorldPoint(MathUtils.lerp(x, other.x, weight), MathUtils.lerp(y, other.y, weight))

private fun WorldPoint.rotated(degrees: Float): WorldPoint {
    val sin = MathUtils.sinDeg(degrees)
    val cos = MathUtils.cosDeg(degrees)
    return WorldPoint(x * cos - y * sin, x * sin + y * cos)
}
