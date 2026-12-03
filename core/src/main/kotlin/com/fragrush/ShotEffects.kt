package com.fragrush

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.badlogic.gdx.math.MathUtils

internal class ShotEffects {
    private val bursts = mutableListOf<Burst>()

    fun add(event: ShotEvent, yard: Boolean = false) {
        val style = when (event.cue) {
            ShotCue.LAUNCH -> if (yard) yardLaunchStyle else launchStyle
            ShotCue.BOUNCE -> bounceStyle
            ShotCue.RELAY -> relayStyle
            ShotCue.BLAST -> blastStyle
            ShotCue.GUARD_BODY -> guardBodyStyle
            ShotCue.GUARD_HEAD -> guardHeadStyle
        }
        bursts.add(Burst(event, style))
    }

    fun update(delta: Float) {
        val elapsed = delta.coerceIn(0f, 0.15f)
        for (burst in bursts) burst.age += elapsed
        bursts.removeAll { it.age >= it.style.duration }
    }

    fun clear() = bursts.clear()

    fun draw(shapes: ShapeRenderer) {
        for (burst in bursts) drawBurst(shapes, burst)
    }

    private fun drawBurst(shapes: ShapeRenderer, burst: Burst) {
        val event = burst.event
        val style = burst.style
        val remaining = 1f - burst.age / style.duration
        val intensity = 0.6f + 0.4f * event.strength
        val radius = 0.27f + style.reach * intensity * (1f - remaining * remaining)
        val color = style.color

        shapes.setColor(color.r, color.g, color.b, remaining * 0.68f * intensity)
        if (style.ring) drawRing(shapes, event, radius, 0.025f + 0.06f * remaining)
        if (event.cue == ShotCue.RELAY) drawRing(shapes, event, radius * 0.74f, 0.045f)

        shapes.setColor(color.r, color.g, color.b, remaining * intensity)
        for (index in 0 until style.sparks) {
            val angle = 360f * index / style.sparks + 15f
            val directionX = MathUtils.cosDeg(angle)
            val directionY = MathUtils.sinDeg(angle)
            val distance = radius * (0.76f + 0.16f * (index % 3))
            val x = event.x + directionX * distance
            val y = event.y + directionY * distance
            val length = (0.08f + 0.18f * remaining) * intensity
            shapes.rectLine(x, y, x + directionX * length, y + directionY * length, 0.04f + 0.04f * remaining)
        }
    }

    private fun drawRing(shapes: ShapeRenderer, center: ShotEvent, radius: Float, width: Float) {
        var x = center.x + radius
        var y = center.y
        for (segment in 1..RING_SEGMENTS) {
            val angle = 360f * segment / RING_SEGMENTS
            val nextX = center.x + MathUtils.cosDeg(angle) * radius
            val nextY = center.y + MathUtils.sinDeg(angle) * radius
            shapes.rectLine(x, y, nextX, nextY, width)
            x = nextX
            y = nextY
        }
    }

    private data class Burst(val event: ShotEvent, val style: Style, var age: Float = 0f)

    private data class Style(val color: Color, val duration: Float, val reach: Float, val sparks: Int, val ring: Boolean = true)

    private companion object {
        const val RING_SEGMENTS = 32
        val launchStyle = Style(Color.valueOf("FFAE5C"), 0.32f, 0.85f, 7)
        val yardLaunchStyle = Style(Color.valueOf("FFBD78"), 0.16f, 0.27f, 3, ring = false)
        val bounceStyle = Style(Color.valueOf("A9DFFF"), 0.38f, 0.62f, 5)
        val relayStyle = Style(Color.valueOf("62E6A7"), 0.76f, 1.94f, 14)
        val blastStyle = Style(Color.valueOf("FFC169"), 0.64f, 2.38f, 20)
        val guardBodyStyle = Style(Color.valueOf("F3B570"), 0.26f, 0.46f, 5)
        val guardHeadStyle = Style(Color.valueOf("FFE48B"), 0.32f, 0.69f, 9)
    }
}
