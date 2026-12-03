package com.fragrush

import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.g2d.TextureRegion
import kotlin.math.hypot

/**
 * Renders one continuous shoulder-to-hand drawing. The two sides of the elbow
 * share an edge, so bending the arm cannot expose a cut through the texture.
 */
internal class RigArmSkin(private val region: TextureRegion, thickness: Float) {
    private val radius = thickness * 0.5f
    private val vertices = FloatArray(4 * QUAD_SIZE)

    fun draw(batch: SpriteBatch, feet: WorldPoint, arm: RigArm) {
        val upper = (arm.elbow - arm.shoulder).unit()
        val fore = (arm.hand - arm.elbow).unit()
        val upperSide = upper.normal() * radius
        val foreSide = fore.normal() * radius
        val corner = elbowNormal(upperSide, foreSide)
        val shoulder = feet + arm.shoulder
        val elbow = feet + arm.elbow
        val hand = feet + arm.hand
        // The extra material before the shoulder and past the grip preserves the drawn outline.
        val root = shoulder - upper * SHOULDER_OVERLAP
        val end = hand + fore * HAND_OVERHANG
        val tint = batch.packedColor
        val shoulderSection = Section(shoulder, upperSide, SHOULDER_U)
        val elbowSection = Section(elbow, corner, ELBOW_U)
        val handSection = Section(hand, foreSide, HAND_U)
        writeQuad(0, Section(root, upperSide, 0f), shoulderSection, tint)
        writeQuad(1, shoulderSection, elbowSection, tint)
        writeQuad(2, elbowSection, handSection, tint)
        writeQuad(3, handSection, Section(end, foreSide, 1f), tint)
        batch.draw(region.texture, vertices, 0, vertices.size)
    }

    private fun elbowNormal(upper: WorldPoint, lower: WorldPoint): WorldPoint {
        val normal = upper + lower
        val dot = (upper.x * lower.x + upper.y * lower.y) / (radius * radius)
        // Cap the miter at tight bends so the silhouette does not produce spikes.
        val width = (radius / kotlin.math.sqrt(((1f + dot) * 0.5f).coerceAtLeast(0.01f))).coerceAtMost(1.35f * radius)
        return normal.unit() * width
    }

    private fun writeQuad(index: Int, left: Section, right: Section, tint: Float) {
        val uLeft = region.u + (region.u2 - region.u) * left.u
        val uRight = region.u + (region.u2 - region.u) * right.u
        val start = index * QUAD_SIZE
        writeVertex(start, left.center - left.side, tint, uLeft, region.v2)
        writeVertex(start + VERTEX_SIZE, left.center + left.side, tint, uLeft, region.v)
        writeVertex(start + 2 * VERTEX_SIZE, right.center + right.side, tint, uRight, region.v)
        writeVertex(start + 3 * VERTEX_SIZE, right.center - right.side, tint, uRight, region.v2)
    }

    private fun writeVertex(index: Int, point: WorldPoint, tint: Float, u: Float, v: Float) {
        vertices[index] = point.x
        vertices[index + 1] = point.y
        vertices[index + 2] = tint
        vertices[index + 3] = u
        vertices[index + 4] = v
    }

    private data class Section(val center: WorldPoint, val side: WorldPoint, val u: Float)

    private companion object {
        const val VERTEX_SIZE = 5
        const val QUAD_SIZE = 4 * VERTEX_SIZE
        const val SHOULDER_U = 18f / 232f
        const val ELBOW_U = 107f / 232f
        const val HAND_U = 190f / 232f
        const val SHOULDER_OVERLAP = 0.14f
        const val HAND_OVERHANG = 0.23f
    }
}

private operator fun WorldPoint.minus(other: WorldPoint) = WorldPoint(x - other.x, y - other.y)

private operator fun WorldPoint.times(factor: Float) = WorldPoint(x * factor, y * factor)

private fun WorldPoint.unit(): WorldPoint = this * (1f / hypot(x, y).coerceAtLeast(0.001f))

private fun WorldPoint.normal() = WorldPoint(-y, x)
