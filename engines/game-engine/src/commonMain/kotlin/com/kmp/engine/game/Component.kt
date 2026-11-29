package com.kmp.engine.game

/**
 * A piece of state that belongs to an entity.
 *
 * A component is data, not behaviour. It says what an entity *is* — its
 * position, its velocity, whether it is collidable — and the systems say what
 * happens to it.
 *
 * Components are held in typed stores rather than as fields on a single
 * entity class. Two reasons: an entity can then have a position without
 * having a sprite, and the engine does not need reflection to find
 * components, which matters because Kotlin/Native has no reflection.
 *
 * Implementations should be immutable value types. A system that needs to
 * change a component replaces it:
 *
 * ```
 * world.set(entity, position.copy(x = position.x + speed * dt))
 * ```
 */
interface Component

/**
 * An identifier for an entity.
 *
 * Entities are identified by an integer rather than by reference so that an
 * entity can be looked up in a world it is not currently part of, and so that
 * a system can pass an entity around without exposing the world itself.
 *
 * The zero value is not a valid entity id. It is what a component store
 * returns for "this entity has no such component", which keeps "missing" and
 * "entity zero" from being confused.
 */
@JvmInline
value class EntityId(val value: Int) {
    companion object {
        /** The id that stands for "no entity". */
        val NONE = EntityId(0)
    }
}
