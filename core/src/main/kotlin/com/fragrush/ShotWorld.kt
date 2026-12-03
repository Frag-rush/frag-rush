package com.fragrush

import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.physics.box2d.Body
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

internal class ShotWorld(private val level: Level, private val onEvent: (ShotEvent) -> Unit = {}) : Disposable {
    private val world = createWorld(Vector2(0f, -Arena.GRAVITY))
    private val contactRelay = if (level.charge == null) {
        val target = level.targets.single()
        world.body {
            position.set(target.x, target.y)
            circle(Arena.RELAY_RADIUS) { isSensor = true }
        }
    } else {
        null
    }
    private val terrain = level.platforms.associateWith(::createPlatform).toMutableMap()
    private val activeRelays = level.targets.toMutableSet()
    private var orb = createOrb()
    private val guards = if (level.targets.any { it.guard != null }) GuardContacts(world, level.targets) else null
    private var touchedRelay = false
    private var accumulator = 0f
    private var flightTime = 0f
    private var nextBounceTime = 0f
    private var pendingBounce: ShotEvent? = null

    var state = ShotState.READY
        private set
    val orbX get() = orb.position.x
    val orbY get() = orb.position.y
    val fuseRemaining get() = level.charge?.let { (it.fuseSeconds - flightTime).coerceAtLeast(0f) }
    val targetsRemaining get() = activeRelays.size

    fun isTargetActive(target: RelayTarget): Boolean = target in activeRelays

    fun isPlatformIntact(platform: Platform): Boolean = platform in terrain

    init {
        world.setContactListener(object : ContactListener {
            override fun beginContact(contact: Contact) {
                if (contactRelay != null && (contact.fixtureA.body === contactRelay || contact.fixtureB.body === contactRelay)) {
                    touchedRelay = true
                }
            }

            override fun endContact(contact: Contact) = Unit
            override fun preSolve(contact: Contact, oldManifold: Manifold) = Unit
            override fun postSolve(contact: Contact, impulse: ContactImpulse) {
                if (guards?.capture(contact, impulse, orb.mass, flightTime) != true) captureBounce(contact)
            }
        })
    }

    private fun captureBounce(contact: Contact) {
        if (flightTime < nextBounceTime) return
        val outward = when {
            contact.fixtureA.body === orb -> -1f
            contact.fixtureB.body === orb -> 1f
            else -> return
        }
        val manifold = contact.worldManifold
        if (manifold.numberOfContactPoints == 0) return
        val rebound = orb.linearVelocity.dot(manifold.normal) * outward
        if (rebound < MIN_REBOUND_SPEED) return

        val position = manifold.points[0]
        val strength = (rebound / STRONG_REBOUND_SPEED).coerceIn(0f, 1f)
        if (strength > (pendingBounce?.strength ?: 0f)) {
            pendingBounce = ShotEvent(ShotCue.BOUNCE, position.x, position.y, strength)
        }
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
            guards?.emit(flightTime, onEvent)
            state = resolveStep()
            emitBounce()
        }
    }

    private fun resolveStep(): ShotState {
        if (orbX !in -1f..(Arena.WIDTH + 1f) || orbY < -1f) return ShotState.MISSED
        val charge = level.charge
        if (charge != null) {
            return if (flightTime >= charge.fuseSeconds) detonate(charge) else ShotState.IN_FLIGHT
        }
        if (touchedRelay) return ShotState.HIT
        return if (!orb.isAwake || flightTime >= 6f) ShotState.MISSED else ShotState.IN_FLIGHT
    }

    private fun detonate(charge: Charge): ShotState {
        val origin = orb.position.cpy()
        val radiusSquared = charge.radius * charge.radius
        // Decide what the wave reaches before removing any cover hit by the same pulse.
        val reached = activeRelays.filter {
            origin.dst2(it.x, it.y) <= radiusSquared && clearLine(origin, Vector2(it.x, it.y))
        }
        val broken = terrain.filter { (platform, body) ->
            platform.breakable && reachesCover(origin, platform, body, radiusSquared)
        }

        onEvent(ShotEvent(ShotCue.BLAST, origin.x, origin.y))
        for (target in reached) {
            activeRelays.remove(target)
            guards?.remove(target)
            onEvent(ShotEvent(ShotCue.RELAY, target.x, target.y, target = target))
        }
        for ((platform, body) in broken) {
            world.destroyBody(body)
            terrain.remove(platform)
        }
        return if (activeRelays.isEmpty()) ShotState.HIT else ShotState.MISSED
    }

    private fun reachesCover(origin: Vector2, platform: Platform, body: Body, radiusSquared: Float): Boolean {
        val nearest = Vector2(
            origin.x.coerceIn(platform.x, platform.x + platform.width),
            origin.y.coerceIn(platform.y, platform.y + platform.height),
        )
        return origin.dst2(nearest) <= radiusSquared && clearLine(origin, nearest, ignored = body)
    }

    private fun clearLine(origin: Vector2, destination: Vector2, ignored: Body? = null): Boolean {
        if (origin == destination) return true
        var blocked = false
        world.rayCast({ fixture, _, _, _ ->
            val body = fixture.body
            if (fixture.isSensor || fixture.userData is GuardHitZone || body === orb || body === ignored) {
                -1f
            } else {
                blocked = true
                0f
            }
        }, origin, destination)
        return !blocked
    }

    private fun emitBounce() {
        val bounce = pendingBounce ?: return
        pendingBounce = null
        if (state == ShotState.HIT || (level.charge != null && state != ShotState.IN_FLIGHT)) return
        nextBounceTime = flightTime + BOUNCE_INTERVAL
        onEvent(bounce)
    }

    private fun createPlatform(platform: Platform): Body = world.body {
        position.set(platform.x + platform.width / 2f, platform.y + platform.height / 2f)
        box(platform.width, platform.height) {
            friction = 0.4f
            restitution = 0.38f
        }
    }

    fun reset() {
        world.destroyBody(orb)
        orb = createOrb()
        touchedRelay = false
        accumulator = 0f
        flightTime = 0f
        nextBounceTime = 0f
        pendingBounce = null
        guards?.resetShot()
        state = ShotState.READY
    }

    private fun createOrb() = world.body(DynamicBody) {
        position.set(level.launchPoint.x, level.launchPoint.y)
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
        const val MIN_REBOUND_SPEED = 0.65f
        const val STRONG_REBOUND_SPEED = 4f
        const val BOUNCE_INTERVAL = 0.11f
    }
}
