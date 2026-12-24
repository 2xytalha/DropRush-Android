package com.talhaates.droprush.physics

import com.talhaates.droprush.core.BlockID
import com.talhaates.droprush.core.BlockLayout
import com.talhaates.droprush.core.CeilingLayout
import com.talhaates.droprush.core.ContactEdge
import com.talhaates.droprush.core.ContactGeometry
import com.talhaates.droprush.core.DescentContact
import com.talhaates.droprush.core.JuiceTuning
import com.talhaates.droprush.core.PlayVector
import com.talhaates.droprush.core.RoundLayout
import org.jbox2d.callbacks.ContactImpulse
import org.jbox2d.callbacks.ContactListener
import org.jbox2d.collision.Manifold
import org.jbox2d.collision.WorldManifold
import org.jbox2d.collision.shapes.ChainShape
import org.jbox2d.collision.shapes.EdgeShape
import org.jbox2d.collision.shapes.PolygonShape
import org.jbox2d.common.Vec2
import org.jbox2d.dynamics.Body
import org.jbox2d.dynamics.BodyDef
import org.jbox2d.dynamics.BodyType
import org.jbox2d.dynamics.FixtureDef
import org.jbox2d.dynamics.World
import org.jbox2d.dynamics.contacts.Contact
import kotlin.math.max
import kotlin.math.min

/**
 * Collision categories mirroring SpriteKit's PhysicsCategory.
 */
object PhysicsCategory {
    const val BLOCK: Int = 1 shl 0
    const val WALL: Int = 1 shl 1
    const val CEILING: Int = 1 shl 2
}

/**
 * Contact tag attached to every JBox2D Body.userData.
 */
sealed class BodyTag {
    data class Block(val id: BlockID) : BodyTag()
    data object Wall : BodyTag()
    data object Ceiling : BodyTag()
}

data class PhysicsContactEvent(
    val tagA: BodyTag,
    val tagB: BodyTag,
    val floorHit: Boolean,
    var floorSpeed: Double
)

/**
 * High-precision 2D Box2D physics world matching DropRush!'s SpriteKit physics:
 * - 150 scene points = 1 meter (SpriteKit Box2D PTM scale)
 * - 8-vertex chamfered square block polygons
 * - U-shaped wall/floor ChainShape + separate Ceiling EdgeShape
 * - Fixed-timestep accumulator (120 Hz, max 4 substeps) independent of display refresh rate
 * - All public coordinates & velocities are in scene points and scene points/sec;
 *   gravity is in Box2D m/s² matching JuiceTuning.GRAVITY (-7.84 m/s²).
 */
class DropRushPhysicsWorld(
    val width: Double = RoundLayout.SCENE_SIZE.width,
    val height: Double = RoundLayout.SCENE_SIZE.height
) {
    private val world = World(Vec2(0f, JuiceTuning.GRAVITY.toFloat())).apply {
        isAllowSleep = true
    }

    private val wallBody: Body
    private val ceilingBody: Body
    private val bodies = HashMap<BlockID, Body>(64)

    // Pre-allocated scratch objects for zero-allocation stepping and impulse calls
    private val tempVec = Vec2()
    private val tempPoint = Vec2()
    private val tempManifold = WorldManifold()
    private val pendingEvents = ArrayList<PhysicsContactEvent>(32)
    private val activeFloorEvents = HashMap<Contact, PhysicsContactEvent>(8)

    private var accumulator: Double = 0.0
    var gravityX: Double = 0.0
        private set
    var gravityY: Double = JuiceTuning.GRAVITY
        private set

    init {
        val roofY = CeilingLayout.ceilingY(height)

        // U-shaped wall + floor chain (left wall -> bottom-left -> bottom-right -> right wall)
        val wallDef = BodyDef().apply {
            type = BodyType.STATIC
            userData = BodyTag.Wall
        }
        wallBody = world.createBody(wallDef)
        val chain = ChainShape()
        val wallVerts = arrayOf(
            Vec2(0f, toMeters(roofY)),
            Vec2(0f, 0f),
            Vec2(toMeters(width), 0f),
            Vec2(toMeters(width), toMeters(roofY))
        )
        chain.createChain(wallVerts, wallVerts.size)
        val wallFixture = FixtureDef().apply {
            shape = chain
            friction = BLOCK_FRICTION
            restitution = BLOCK_RESTITUTION
            filter.categoryBits = PhysicsCategory.WALL
            filter.maskBits = PhysicsCategory.BLOCK
        }
        wallBody.createFixture(wallFixture)

        // Separate roof edge body so side-wall hits cannot be confused with roof impacts
        val roofDef = BodyDef().apply {
            type = BodyType.STATIC
            userData = BodyTag.Ceiling
        }
        ceilingBody = world.createBody(roofDef)
        val roofShape = EdgeShape()
        roofShape.set(Vec2(0f, toMeters(roofY)), Vec2(toMeters(width), toMeters(roofY)))
        val roofFixture = FixtureDef().apply {
            shape = roofShape
            friction = 0.0f
            restitution = BLOCK_RESTITUTION
            filter.categoryBits = PhysicsCategory.CEILING
            filter.maskBits = PhysicsCategory.BLOCK
        }
        ceilingBody.createFixture(roofFixture)

        world.setContactListener(object : ContactListener {
            override fun beginContact(contact: Contact) {
                val bodyA = contact.fixtureA?.body ?: return
                val bodyB = contact.fixtureB?.body ?: return
                val tagA = bodyA.userData as? BodyTag ?: return
                val tagB = bodyB.userData as? BodyTag ?: return

                contact.getWorldManifold(tempManifold)
                val contactY = tempManifold.points[0].y.toDouble() * PTM
                val normalY = tempManifold.normal.y.toDouble()
                val isWallPair = tagA === BodyTag.Wall || tagB === BodyTag.Wall
                val floorHit = isWallPair && DescentContact.isFloorHit(y = contactY, normalY = normalY)

                var floorSpeed = 0.0
                if (floorHit) {
                    val blockBody = if (tagA === BodyTag.Wall) bodyB else bodyA
                    floorSpeed = max(0.0, -blockBody.linearVelocity.y.toDouble() * PTM)
                }

                val event = PhysicsContactEvent(
                    tagA = tagA,
                    tagB = tagB,
                    floorHit = floorHit,
                    floorSpeed = floorSpeed
                )
                pendingEvents.add(event)
                if (floorHit) {
                    activeFloorEvents[contact] = event
                }
            }

            override fun endContact(contact: Contact) {
                activeFloorEvents.remove(contact)
            }

            override fun preSolve(contact: Contact, oldManifold: Manifold) {
                // No custom pre-solve overrides needed.
            }

            override fun postSolve(contact: Contact, impulse: ContactImpulse) {
                val event = activeFloorEvents[contact] ?: return
                val bodyA = contact.fixtureA?.body ?: return
                val bodyB = contact.fixtureB?.body ?: return
                val blockBody = if (event.tagA === BodyTag.Wall) bodyB else bodyA
                val normalImpulse = if (impulse.count > 0) impulse.normalImpulses[0].toDouble() else 0.0
                val mass = max(blockBody.mass.toDouble(), 0.001)
                val impulseSpeed = (normalImpulse / mass) * PTM
                if (impulseSpeed > event.floorSpeed) {
                    event.floorSpeed = impulseSpeed
                }
            }
        })
    }

    fun createBlock(
        id: BlockID,
        x: Double,
        y: Double,
        angle: Double = 0.0,
        incoming: Boolean = false
    ) {
        val bodyDef = BodyDef().apply {
            type = BodyType.DYNAMIC
            position.set(toMeters(x), toMeters(y))
            this.angle = angle.toFloat()
            linearDamping = if (incoming) 0f else BLOCK_LINEAR_DAMPING
            angularDamping = 0f
            fixedRotation = incoming
            gravityScale = if (incoming) 0f else 1f
            bullet = incoming
            allowSleep = true
            awake = true
            userData = BodyTag.Block(id)
        }
        val body = world.createBody(bodyDef)
        val vertices = ContactGeometry.corners(PlayVector.ZERO, 0.0, BlockLayout.SIDE)
        val polyVerts = Array(vertices.size) { i ->
            Vec2(toMeters(vertices[i].x), toMeters(vertices[i].y))
        }
        val shape = PolygonShape()
        shape.set(polyVerts, polyVerts.size)

        val fixtureDef = FixtureDef().apply {
            this.shape = shape
            density = BLOCK_DENSITY
            friction = BLOCK_FRICTION
            restitution = if (incoming) 0f else BLOCK_RESTITUTION
            filter.categoryBits = PhysicsCategory.BLOCK
            filter.maskBits = PhysicsCategory.BLOCK or PhysicsCategory.WALL or PhysicsCategory.CEILING
        }
        body.createFixture(fixtureDef)
        bodies[id] = body
    }

    fun removeBlock(id: BlockID) {
        val body = bodies.remove(id) ?: return
        world.destroyBody(body)
    }

    fun clearAllBlocks() {
        for (body in bodies.values) {
            world.destroyBody(body)
        }
        bodies.clear()
        pendingEvents.clear()
        activeFloorEvents.clear()
        accumulator = 0.0
    }

    fun setGravity(gx: Double, gy: Double) {
        if (gx != gravityX || gy != gravityY) {
            gravityX = gx
            gravityY = gy
            tempVec.set(gx.toFloat(), gy.toFloat())
            world.gravity = tempVec
        }
    }

    fun resetAccumulator() {
        accumulator = 0.0
    }

    /**
     * Advances physics with a refresh-rate-independent fixed timestep (120 Hz).
     * Returns true if at least one physics step ran.
     */
    fun step(frameDelta: Double): Boolean {
        val clamped = min(MAX_FRAME_DELTA, max(0.0, if (frameDelta.isFinite()) frameDelta else 0.0))
        accumulator += clamped
        var stepped = false
        var steps = 0
        while (accumulator >= FIXED_DT && steps < MAX_SUBSTEPS) {
            world.step(FIXED_DT.toFloat(), VELOCITY_ITERATIONS, POSITION_ITERATIONS)
            accumulator -= FIXED_DT
            stepped = true
            steps += 1
        }
        if (steps == MAX_SUBSTEPS && accumulator > FIXED_DT) {
            accumulator = 0.0
        }
        return stepped
    }

    /** Steps a single exact fixed interval (useful for deterministic headless tests). */
    fun stepFixed(dt: Double = FIXED_DT) {
        world.step(dt.toFloat(), VELOCITY_ITERATIONS, POSITION_ITERATIONS)
    }

    fun drainContactEvents(out: MutableList<PhysicsContactEvent>) {
        out.clear()
        if (pendingEvents.isNotEmpty()) {
            out.addAll(pendingEvents)
            pendingEvents.clear()
        }
    }

    fun getPositionX(id: BlockID): Double {
        val body = bodies[id] ?: return 0.0
        return body.position.x.toDouble() * PTM
    }

    fun getPositionY(id: BlockID): Double {
        val body = bodies[id] ?: return 0.0
        return body.position.y.toDouble() * PTM
    }

    fun getAngle(id: BlockID): Double {
        return bodies[id]?.angle?.toDouble() ?: 0.0
    }

    fun getVelocityX(id: BlockID): Double {
        val body = bodies[id] ?: return 0.0
        return body.linearVelocity.x.toDouble() * PTM
    }

    fun getVelocityY(id: BlockID): Double {
        val body = bodies[id] ?: return 0.0
        return body.linearVelocity.y.toDouble() * PTM
    }

    fun getAngularVelocity(id: BlockID): Double {
        return bodies[id]?.angularVelocity?.toDouble() ?: 0.0
    }

    fun isResting(id: BlockID): Boolean {
        val body = bodies[id] ?: return true
        return !body.isAwake
    }

    fun isBullet(id: BlockID): Boolean {
        return bodies[id]?.isBullet ?: false
    }

    fun setTransform(id: BlockID, x: Double, y: Double, angle: Double) {
        val body = bodies[id] ?: return
        tempVec.set(toMeters(x), toMeters(y))
        body.setTransform(tempVec, angle.toFloat())
    }

    fun setVelocity(id: BlockID, vxPoints: Double, vyPoints: Double) {
        val body = bodies[id] ?: return
        tempVec.set(toMeters(vxPoints), toMeters(vyPoints))
        body.linearVelocity = tempVec
    }

    fun setAngularVelocity(id: BlockID, omega: Double) {
        val body = bodies[id] ?: return
        body.angularVelocity = omega.toFloat()
    }

    /**
     * Applies a velocity change impulse in scene points/sec (`deltaV * mass`).
     */
    fun applyVelocityImpulse(id: BlockID, dvxPoints: Double, dvyPoints: Double) {
        val body = bodies[id] ?: return
        val mass = body.mass
        tempVec.set(toMeters(dvxPoints) * mass, toMeters(dvyPoints) * mass)
        val center = body.worldCenter
        tempPoint.set(center.x, center.y)
        body.isAwake = true
        body.applyLinearImpulse(tempVec, tempPoint)
    }

    fun setResting(id: BlockID, resting: Boolean) {
        val body = bodies[id] ?: return
        body.isAwake = !resting
    }

    fun setAffectedByGravity(id: BlockID, affected: Boolean) {
        val body = bodies[id] ?: return
        body.gravityScale = if (affected) 1f else 0f
    }

    fun setBullet(id: BlockID, bullet: Boolean) {
        val body = bodies[id] ?: return
        body.isBullet = bullet
    }

    fun setBlockDynamicLanded(id: BlockID) {
        val body = bodies[id] ?: return
        body.gravityScale = 1f
        body.isFixedRotation = false
        body.linearDamping = BLOCK_LINEAR_DAMPING
        body.isBullet = false
        var fixture = body.fixtureList
        while (fixture != null) {
            fixture.restitution = BLOCK_RESTITUTION
            fixture = fixture.next
        }
        tempVec.set(0f, 0f)
        body.linearVelocity = tempVec
        body.angularVelocity = 0f
        body.isAwake = true
    }

    fun wakeBlock(id: BlockID) {
        val body = bodies[id] ?: return
        if (!body.isAwake) {
            body.isAwake = true
        }
    }

    fun hasAnyTouchingContact(id: BlockID): Boolean {
        val body = bodies[id] ?: return false
        var edge = body.contactList
        while (edge != null) {
            if (edge.contact?.isTouching == true) return true
            edge = edge.next
        }
        return false
    }

    fun isTouchingAnyBlock(id: BlockID): Boolean {
        val body = bodies[id] ?: return false
        var edge = body.contactList
        while (edge != null) {
            if (edge.contact?.isTouching == true && edge.other?.userData is BodyTag.Block) {
                return true
            }
            edge = edge.next
        }
        return false
    }

    fun collectTouchingBlockEdges(id: BlockID, excludeId: BlockID?, out: MutableSet<ContactEdge>) {
        val body = bodies[id] ?: return
        var edge = body.contactList
        while (edge != null) {
            if (edge.contact?.isTouching == true) {
                val otherTag = edge.other?.userData as? BodyTag.Block
                if (otherTag != null && otherTag.id != excludeId) {
                    out.add(ContactEdge(id, otherTag.id))
                }
            }
            edge = edge.next
        }
    }

    companion object {
        /** SpriteKit Box2D scale: 150 points = 1 meter. */
        const val PTM: Double = 150.0
        const val FIXED_DT: Double = 1.0 / 120.0
        const val MAX_SUBSTEPS: Int = 4
        const val MAX_FRAME_DELTA: Double = 0.05
        const val VELOCITY_ITERATIONS: Int = 8
        const val POSITION_ITERATIONS: Int = 3

        const val BLOCK_FRICTION: Float = 0.18f
        const val BLOCK_RESTITUTION: Float = 0.32f
        const val BLOCK_LINEAR_DAMPING: Float = 0.35f
        const val BLOCK_DENSITY: Float = 1.0f

        private fun toMeters(points: Double): Float = (points / PTM).toFloat()
    }
}
