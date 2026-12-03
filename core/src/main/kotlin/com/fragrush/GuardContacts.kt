package com.fragrush

import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.physics.box2d.Body
import com.badlogic.gdx.physics.box2d.Contact
import com.badlogic.gdx.physics.box2d.ContactImpulse
import com.badlogic.gdx.physics.box2d.Shape
import com.badlogic.gdx.physics.box2d.World
import ktx.box2d.body
import ktx.box2d.box
import ktx.box2d.circle

internal data class GuardHitZone(val target: RelayTarget, val cue: ShotCue)

/** Box2D guard bodies. Contacts are reported after the world step. */
internal class GuardContacts(private val world: World, targets: List<RelayTarget>) {
    private val bodies = targets.mapNotNull { target ->
        target.guard?.let { target to createGuard(target, it) }
    }.toMap().toMutableMap()
    private val nextImpactAt = mutableMapOf<RelayTarget, Float>()
    private val pending = mutableMapOf<RelayTarget, ShotEvent>()

    fun capture(contact: Contact, impulse: ContactImpulse, mass: Float, time: Float): Boolean {
        val zone = contact.fixtureA.userData as? GuardHitZone ?: contact.fixtureB.userData as? GuardHitZone ?: return false
        if (time < (nextImpactAt[zone.target] ?: 0f)) return true
        val normalImpulses = impulse.normalImpulses
        val speedChange = (0 until impulse.count).sumOf { normalImpulses[it].toDouble() }.toFloat() / mass
        if (speedChange < MIN_IMPACT_SPEED) return true

        val contactPoints = contact.worldManifold
        if (contactPoints.numberOfContactPoints == 0) return true
        val point = contactPoints.points[0]
        val strength = (speedChange / 7f).coerceIn(0f, 1f)
        val previous = pending[zone.target]
        if (previous == null || (zone.cue == ShotCue.GUARD_HEAD && previous.cue != ShotCue.GUARD_HEAD) ||
            (previous.cue == zone.cue && strength > previous.strength)
        ) {
            pending[zone.target] = ShotEvent(zone.cue, point.x, point.y, strength, zone.target)
        }
        return true
    }

    fun emit(time: Float, onEvent: (ShotEvent) -> Unit) {
        for ((target, event) in pending) {
            nextImpactAt[target] = time + IMPACT_COOLDOWN
            onEvent(event)
        }
        pending.clear()
    }

    fun resetShot() {
        pending.clear()
        nextImpactAt.clear()
    }

    fun remove(target: RelayTarget) {
        bodies.remove(target)?.let(world::destroyBody)
    }

    private fun createGuard(target: RelayTarget, spawn: GuardSpawn): Body {
        val crouched = spawn.type == GuardType.RED
        val headHeight = if (crouched) 0.99f else 1.73f
        val headOffsetX = if (crouched) -0.31f else -0.08f
        val bodyHeight = if (crouched) 0.46f else 0.70f
        val guard = world.body {
            position.set(target.x, spawn.feetY)
            box(0.65f, 0.65f, position = Vector2(0.05f, bodyHeight)) {
                friction = 0.23f
                restitution = 0.22f
            }
            if (!crouched) {
                box(0.61f, 0.52f, position = Vector2(0f, 1.22f)) {
                    friction = 0.23f
                    restitution = 0.22f
                }
            }
            circle(0.23f, position = Vector2(headOffsetX, headHeight)) {
                friction = 0.18f
                restitution = 0.25f
            }
        }
        for (fixture in guard.fixtureList) {
            val cue = if (fixture.type == Shape.Type.Circle) ShotCue.GUARD_HEAD else ShotCue.GUARD_BODY
            fixture.userData = GuardHitZone(target, cue)
        }
        return guard
    }

    private companion object {
        const val MIN_IMPACT_SPEED = 0.55f
        const val IMPACT_COOLDOWN = 0.22f
    }
}
