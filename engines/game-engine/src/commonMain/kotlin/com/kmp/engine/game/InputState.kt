package com.kmp.engine.game

/**
 * The buttons and axes a device has.
 *
 * The engine names the inputs a game cares about rather than the ones a
 * particular device has. A phone with a keyboard, a game controller and a
 * touch screen all map onto these.
 */
enum class GameButton {
    UP,
    DOWN,
    LEFT,
    RIGHT,
    FIRE,
    ACTION,
}

/**
 * A stick or trigger, as a value from -1 to 1.
 */
enum class GameAxis {
    /** The horizontal stick. */
    HORIZONTAL,
    /** The vertical stick. */
    VERTICAL,
    /** The left trigger, from 0 to 1. */
    TRIGGER,
}

/**
 * What the player is doing right now.
 *
 * This is a snapshot, not a stream. The platform reads the device and fills
 * one in at the start of each frame; the systems read it during the update.
 *
 * The snapshot matters for two reasons. A game that polls a device mid-update
 * sees the device's timing rather than its own, so the same inputs produce
 * different results on different devices. And a recorded input — for a
 * replay, or a test — is just another snapshot.
 */
data class InputState(
    val buttons: Set<GameButton> = emptySet(),
    val axes: Map<GameAxis, Float> = emptyMap(),
) {
    /** Whether [button] is held. */
    fun isPressed(button: GameButton): Boolean = button in buttons

    /**
     * The value of [axis], or zero if the axis is not being moved.
     */
    fun axis(axis: GameAxis): Float = axes[axis] ?: 0f

    /**
     * The direction the player is steering in, as a unit vector.
     *
     * The digital buttons and the analogue stick are combined: whichever is
     * further from centre wins. A stick pushed fully right and a right
     * button held both give the same result, so a game does not have to
     * know which the player used.
     */
    val movementDirection: Vec2
        get() {
            val fromStick = Vec2(
                x = axis(GameAxis.HORIZONTAL),
                y = axis(GameAxis.VERTICAL),
            )
            val fromButtons = Vec2(
                x = buttonAxis(GameButton.RIGHT) - buttonAxis(GameButton.LEFT),
                y = buttonAxis(GameButton.DOWN) - buttonAxis(GameButton.UP),
            )
            return if (fromStick.length >= fromButtons.length) fromStick else fromButtons
        }

    private fun buttonAxis(button: GameButton): Float = if (isPressed(button)) 1f else 0f

    companion object {
        /** No input at all. */
        val EMPTY = InputState()
    }
}
