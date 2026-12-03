package com.fragrush

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.glutils.ShapeRenderer

internal object YardGrenade {
    private val outline = Color.valueOf("21261D")
    private val olive = Color.valueOf("71834D")
    private val highlight = Color.valueOf("A3AE6A")
    private val seams = Color.valueOf("415031")
    private val steel = Color.valueOf("D5DCB9")
    private val marker = Color.valueOf("FFC559")

    fun drawFlight(shapes: ShapeRenderer, run: LevelRun) {
        val charge = requireNotNull(run.level.charge)
        val remaining = run.fuseRemaining ?: charge.fuseSeconds
        val angle = (charge.fuseSeconds - remaining) * -410f
        drawAt(shapes, WorldPoint(run.orbX, run.orbY), 17f + angle)
    }

    fun drawAt(shapes: ShapeRenderer, center: WorldPoint, angle: Float) {
        shapes.translate(center.x, center.y, 0f)
        shapes.rotate(0f, 0f, 1f, angle)
        shapes.scale(0.90f, 0.90f, 1f)

        shapes.color = outline
        shapes.ellipse(-0.25f, -0.28f, 0.50f, 0.55f, 24)
        shapes.rect(-0.14f, 0.19f, 0.31f, 0.13f)
        shapes.rectLine(0.13f, 0.26f, 0.24f, 0.09f, 0.11f)
        shapes.color = olive
        shapes.ellipse(-0.22f, -0.25f, 0.44f, 0.49f, 24)
        shapes.color = highlight
        shapes.ellipse(-0.18f, 0.015f, 0.27f, 0.195f, 16)
        shapes.color = seams
        shapes.rectLine(-0.208f, 0.055f, 0.208f, 0.055f, 0.036f)
        shapes.rectLine(-0.193f, -0.11f, 0.193f, -0.11f, 0.036f)
        shapes.rectLine(-0.073f, -0.225f, -0.073f, 0.21f, 0.027f)
        shapes.rectLine(0.081f, -0.225f, 0.081f, 0.21f, 0.027f)
        shapes.color = steel
        shapes.rect(-0.11f, 0.236f, 0.25f, 0.056f)
        shapes.rectLine(0.12f, 0.263f, 0.226f, 0.095f, 0.056f)
        shapes.color = marker
        shapes.circle(-0.052f, 0.267f, 0.019f, 10)

        shapes.identity()
    }
}
