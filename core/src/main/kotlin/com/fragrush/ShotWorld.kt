package com.fragrush

import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.physics.box2d.BodyDef.BodyType.DynamicBody
import com.badlogic.gdx.physics.box2d.Contact
import com.badlogic.gdx.physics.box2d.ContactImpulse
import com.badlogic.gdx.physics.box2d.ContactListener
import com.badlogic.gdx.physics.box2d.Manifold
import com.badlogic.gdx.utils.Disposable
import ktx.box2d.body
import ktx.box2d.box
import ktx.box2d.circle
import ktx.box2d.createWorld

internal enum class ShotState { READY, IN_FLIGHT, HIT, MISSED }

internal class ShotWorld(level: Level) : Disposable {
    private val world = createWorld(Vector2(0f, -Arena.GRAVITY))
    private val relay = world.body {
        position.set(level.relayX, level.relayY)
        circle(Arena.RELAY_RADIUS) { isSensor = true }
    }
    private var orb = createOrb()
    private var touchedRelay = false
    private var accumulator = 0f
    private var flightTime = 0f

    var state = ShotState.READY
        private set
    val orbX get() = orb.position.x
    val orbY get() = orb.position.y

    init {
        for (platform in level.platforms) {
            world.body {
                position.set(platform.x + platform.width / 2f, platform.y + platform.height / 2f)
                box(platform.width, platform.height) {
                    friction = 0.4f
                    restitution = 0.38f
                }
            }
        }
        world.setContactListener(object : ContactListener {
            override fun beginContact(contact: Contact) {
                if (contact.fixtureA.body === relay || contact.fixtureB.body === relay) {
                    touchedRelay = true
                }
            }

            override fun endContact(contact: Contact) = Unit
            override fun preSolve(contact: Contact, oldManifold: Manifold) = Unit
            override fun postSolve(contact: Contact, impulse: ContactImpulse) = Unit
        })
    }

    fun launch(velocity: Vector2) {
        if (state != ShotState.READY) return
        orb.linearVelocity = velocity
        state = ShotState.IN_FLIGHT
    }

    fun update(delta: Float) {
        if (state != ShotState.IN_FLIGHT) return
        accumulator += delta.coerceIn(0f, 0.15f)
        while (accumulator >= STEP && state == ShotState.IN_FLIGHT) {
            world.step(STEP, 6, 2)
            accumulator -= STEP
            flightTime += STEP
            state = when {
                touchedRelay -> ShotState.HIT
                !orb.isAwake || flightTime >= 6f || orbX !in -1f..(Arena.WIDTH + 1f) || orbY < -1f ->
                    ShotState.MISSED
                else -> ShotState.IN_FLIGHT
            }
        }
    }

    fun reset() {
        world.destroyBody(orb)
        orb = createOrb()
        touchedRelay = false
        accumulator = 0f
        flightTime = 0f
        state = ShotState.READY
    }

    private fun createOrb() = world.body(DynamicBody) {
        position.set(Arena.ORB_X, Arena.ORB_Y)
        bullet = true
        circle(Arena.ORB_RADIUS) {
            density = 1f
            friction = 0.28f
            restitution = 0.48f
        }
    }

    override fun dispose() = world.dispose()

    private companion object {
        const val STEP = 1f / 60f
    }
}
