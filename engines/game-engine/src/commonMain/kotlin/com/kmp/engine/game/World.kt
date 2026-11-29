package com.kmp.engine.game

import kotlin.reflect.KClass

/**
 * The entities and components in a game at one moment.
 *
 * A world owns the entities and their components. It knows nothing about
 * what those components mean: a position is just a component, and a system
 * is what turns a position into motion.
 *
 * Components are stored per type, in a map from entity id to component. The
 * map is keyed by the component's Kotlin type, obtained from the instance
 * rather than from a type parameter, so the store works without reflection.
 *
 * The world is not thread-safe. A game updates it from one place — the game
 * loop — and reads it from the same place while drawing. Parallelising the
 * update is possible but is a later concern; doing it now would make the
 * common case harder to reason about for no gain.
 */
class World {

    private val entities = LinkedHashSet<EntityId>()
    private val stores = HashMap<KClass<*>, MutableMap<EntityId, Any>>()
    private var nextId = 1

    /**
     * The number of live entities.
     */
    val entityCount: Int get() = entities.size

    /**
     * The ids of every live entity, in the order they were created.
     *
     * The order is stable so that a system's behaviour does not depend on
     * the hash order of a map.
     */
    val entityIds: List<EntityId> get() = entities.toList()

    /**
     * Creates an entity with no components.
     *
     * The entity exists but does nothing until components are attached and a
     * system picks it up.
     */
    fun createEntity(): EntityId {
        val id = EntityId(nextId++)
        entities += id
        return id
    }

    /**
     * Removes an entity and every component attached to it.
     *
     * Removing an entity that does not exist does nothing.
     */
    fun destroy(entity: EntityId) {
        if (entities.remove(entity)) {
            stores.values.forEach { it.remove(entity) }
        }
    }

    /**
     * Whether [entity] is still alive.
     */
    fun isAlive(entity: EntityId): Boolean = entity in entities

    /**
     * Attaches [component] to [entity], replacing any component of the same
     * type that was already there.
     *
     * The entity must exist. Attaching to a destroyed entity is a mistake in
     * the caller, not a condition to be handled, so it throws rather than
     * silently doing nothing — a component on an entity that is not in the
     * world would never be updated, and the bug would show up much later as
     * a sprite that does not move.
     */
    fun <T : Component> set(entity: EntityId, component: T) {
        check(entity in entities) { "cannot attach a component to a dead entity: $entity" }
        @Suppress("UNCHECKED_CAST")
        val store = stores.getOrPut(component::class) { HashMap() } as MutableMap<EntityId, T>
        store[entity] = component
    }

    /**
     * The component of type [T] on [entity], or null if it has none.
     *
     * The component's type is found from the type parameter, so the call
     * reads `world.get<Position>(entity)`.
     */
    inline fun <reified T : Component> get(entity: EntityId): T? =
        component(entity, T::class)

    /**
     * The component of the given [type] on [entity], or null if it has none.
     *
     * This is the form used when the type is not known at the call site —
     * inside a system that handles several component types, for instance.
     */
    @Suppress("UNCHECKED_CAST")
    fun <T : Component> component(entity: EntityId, type: KClass<T>): T? {
        val store = stores[type] ?: return null
        return store[entity] as T?
    }

    /**
     * Removes the component of type [T] from [entity].
     *
     * @return the component that was removed, or null if there was none.
     */
    @Suppress("UNCHECKED_CAST")
    fun <T : Component> remove(entity: EntityId, type: KClass<T>): T? {
        val store = stores[type] ?: return null
        return store.remove(entity) as T?
    }

    /**
     * Whether [entity] has a component of type [T].
     */
    fun <T : Component> has(entity: EntityId, type: KClass<T>): Boolean =
        stores[type]?.containsKey(entity) == true

    /**
     * Every entity that has a component of type [T], in creation order.
     *
     * Systems iterate over this to touch the entities they care about,
     * without needing to know how many entities there are in total.
     */
    fun <T : Component> entitiesWith(type: KClass<T>): List<EntityId> {
        val store = stores[type] ?: return emptyList()
        return entities.filter { it in store }
    }

    /**
     * Every component of type [T], keyed by entity.
     *
     * The map is a copy, so a system that removes entities while iterating
     * over it is not disturbed.
     */
    @Suppress("UNCHECKED_CAST")
    fun <T : Component> all(type: KClass<T>): Map<EntityId, T> {
        val store = stores[type] ?: return emptyMap()
        return store.mapValues { (_, value) -> value as T }
    }

    /**
     * Removes every entity and every component.
     */
    fun clear() {
        entities.clear()
        stores.clear()
        nextId = 1
    }
}
