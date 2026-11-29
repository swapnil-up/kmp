package com.kmp.engine.game

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WorldTest {

    @Test
    fun `an entity starts with no components`() {
        val world = World()
        val entity = world.createEntity()

        assertEquals(1, world.entityCount)
        assertTrue(world.isAlive(entity))
        assertNull(world.get<Position>(entity))
    }

    @Test
    fun `a component is attached to its entity`() {
        val world = World()
        val entity = world.createEntity()

        world.set(entity, Position(10f, 20f))

        assertEquals(Position(10f, 20f), world.get<Position>(entity))
    }

    @Test
    fun `setting a component replaces the one of the same type`() {
        val world = World()
        val entity = world.createEntity()

        world.set(entity, Position(10f, 20f))
        world.set(entity, Position(30f, 40f))

        assertEquals(Position(30f, 40f), world.get<Position>(entity))
    }

    @Test
    fun `components of different types do not replace each other`() {
        val world = World()
        val entity = world.createEntity()

        world.set(entity, Position(10f, 20f))
        world.set(entity, Velocity(1f, 2f))

        assertEquals(Position(10f, 20f), world.get<Position>(entity))
        assertEquals(Velocity(1f, 2f), world.get<Velocity>(entity))
    }

    @Test
    fun `destroying an entity removes its components`() {
        val world = World()
        val entity = world.createEntity()
        world.set(entity, Position(10f, 20f))

        world.destroy(entity)

        assertEquals(0, world.entityCount)
        assertTrue(!world.isAlive(entity))
        assertNull(world.get<Position>(entity))
    }

    @Test
    fun `destroying an entity that does not exist does nothing`() {
        val world = World()
        world.createEntity()

        world.destroy(EntityId(999))

        assertEquals(1, world.entityCount)
    }

    @Test
    fun `attaching a component to a dead entity is refused`() {
        val world = World()
        val entity = world.createEntity()
        world.destroy(entity)

        val failure = runCatching { world.set(entity, Position(1f, 2f)) }.exceptionOrNull()

        assertTrue(
            failure is IllegalStateException,
            "expected the component to be refused, got $failure",
        )
    }

    @Test
    fun `entities with a component are listed in creation order`() {
        val world = World()
        val first = world.createEntity()
        val second = world.createEntity()
        val third = world.createEntity()

        world.set(second, Position(0f, 0f))
        world.set(third, Position(0f, 0f))

        assertEquals(listOf(second, third), world.entitiesWith(Position::class))
    }

    @Test
    fun `every entity can be found by a component type`() {
        val world = World()
        val moving = world.createEntity()
        val still = world.createEntity()
        world.set(moving, Velocity(1f, 0f))
        world.set(still, Position(0f, 0f))

        assertEquals(listOf(moving), world.entitiesWith(Velocity::class))
    }

    @Test
    fun `removing a component leaves the entity alive`() {
        val world = World()
        val entity = world.createEntity()
        world.set(entity, Position(1f, 2f))

        val removed = world.remove(entity, Position::class)

        assertEquals(Position(1f, 2f), removed)
        assertNull(world.get<Position>(entity))
        assertTrue(world.isAlive(entity))
    }

    @Test
    fun `has reports whether a component is present`() {
        val world = World()
        val entity = world.createEntity()

        assertTrue(!world.has(entity, Position::class))

        world.set(entity, Position(0f, 0f))

        assertTrue(world.has(entity, Position::class))
    }

    @Test
    fun `entity ids are unique`() {
        val world = World()
        val ids = (1..100).map { world.createEntity() }

        assertEquals(ids.size, ids.toSet().size)
    }

    @Test
    fun `clearing removes every entity`() {
        val world = World()
        world.createEntity()
        world.createEntity()

        world.clear()

        assertEquals(0, world.entityCount)
    }

    @Test
    fun `all returns a snapshot that is unaffected by later changes`() {
        val world = World()
        val entity = world.createEntity()
        world.set(entity, Position(1f, 2f))

        val snapshot = world.all(Position::class)
        world.set(entity, Position(3f, 4f))

        assertEquals(Position(1f, 2f), snapshot[entity])
    }

    @Test
    fun `the two ways of asking for a component find the same one`() {
        // `set` works out the component's type from the instance, while
        // `get` and `component` work it out from the type. If those two
        // disagreed, a component would be written to one store and read
        // from another, and the component would silently never be found.
        val world = World()
        val entity = world.createEntity()

        world.set(entity, Position(1f, 2f))

        assertEquals(world.get<Position>(entity), world.component(entity, Position::class))
        assertEquals(Position(1f, 2f), world.get<Position>(entity))
    }
}
