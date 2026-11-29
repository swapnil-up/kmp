package com.kmp.gamedemo

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.kmp.engine.game.GameButton
import com.kmp.engine.game.GameLoop
import com.kmp.engine.game.InputState
import com.kmp.platform.currentTimeMillis
import com.kmp.gamedemo.game.Collectible
import com.kmp.gamedemo.game.GameCanvas
import com.kmp.gamedemo.game.Player
import com.kmp.gamedemo.game.SKY_COLOR
import com.kmp.gamedemo.game.WORLD_HEIGHT
import com.kmp.gamedemo.game.WORLD_WIDTH
import com.kmp.gamedemo.game.buildDemoWorld
import com.kmp.gamedemo.game.demoSystems
import com.kmp.theme.NeoCard
import com.kmp.theme.NeoSectionHeader
import com.kmp.theme.NeoStatBox
import com.kmp.theme.NeobrutalismTheme
import kotlinx.coroutines.delay

/**
 * The accent colour of the demo game.
 */
private val ACCENT = Color(0xFFFFC43D)

/**
 * How often the game is updated, in milliseconds.
 *
 * Sixty updates a second matches the usual screen refresh rate. The engine's
 * loop advances the simulation in fixed steps regardless of this interval,
 * so the game behaves the same if this is not exact.
 */
private const val FRAME_MILLIS = 16L

/**
 * The demo game.
 *
 * The game runs on a coroutine rather than on Compose's frame clock. The
 * engine's loop is driven by the time between frames, and a coroutine with
 * a delay gives that directly. A game that used `withFrameNanos` would have
 * to convert the nanosecond timestamp into seconds, which is the same thing
 * with more arithmetic.
 */
@Composable
fun App() {
    NeobrutalismTheme(accent = ACCENT, darkTheme = true) {
        GameScreen()
    }
}

@Composable
private fun GameScreen() {
    val world = remember { buildDemoWorld(WORLD_WIDTH, WORLD_HEIGHT) }
    val loop = remember { GameLoop() }

    // The systems are added to the loop once, when the loop is created.
    remember(loop) {
        loop.addSystems(demoSystems(WORLD_WIDTH, WORLD_HEIGHT))
    }

    var input by remember { mutableStateOf(InputState.EMPTY) }
    var score by remember { mutableStateOf(0) }
    var remaining by remember { mutableStateOf(0) }
    var alpha by remember { mutableStateOf(0f) }
    var frame by remember { mutableStateOf(0) }

    // The game's own clock. The loop is updated here and the canvas is
    // redrawn from the state that leaves it.
    LaunchedEffect(world, loop) {
        var last = currentTimeMillis()
        while (true) {
            delay(FRAME_MILLIS)
            val now = currentTimeMillis()
            val deltaSeconds = (now - last).coerceAtLeast(0L) / 1000f
            last = now

            val result = loop.update(world, deltaSeconds, input)
            alpha = result.alpha

            val player = world.entitiesWith(Player::class).firstOrNull()
            score = player?.let { world.component(it, Player::class) }?.score ?: 0
            remaining = world.entitiesWith(Collectible::class).size

            // The canvas reads the world directly, so the screen has to be
            // told to redraw. The counter is what changes every frame.
            frame++
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SKY_COLOR)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            NeoStatBox(
                value = score.toString(),
                label = "score",
                modifier = Modifier.weight(1f),
            )
            NeoStatBox(
                value = remaining.toString(),
                label = "left",
                modifier = Modifier.weight(1f),
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(SKY_COLOR),
            contentAlignment = Alignment.Center,
        ) {
            GameCanvas(
                world = world,
                alpha = alpha,
                // The world is read directly by the canvas, so the screen has
                // to be told to redraw. The frame counter changes every
                // frame, and reading it here is what makes Compose redraw.
                frame = frame,
                modifier = Modifier.fillMaxSize(),
            )
        }

        NeoCard {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                NeoSectionHeader("Controls")
                Text(
                    text = "Drag the pad below to move the player. " +
                        "Walk over the coins and gems to collect them.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }

        TouchPad(
            onDirection = { direction ->
                input = InputState(buttons = direction)
            },
        )
    }
}

/**
 * A pad that turns a drag into a direction.
 *
 * The pad is the platform's way of producing the engine's [InputState]. It
 * has no idea what a player or a velocity is; it says which way the finger
 * is pointing, and the engine does the rest.
 */
@Composable
private fun TouchPad(onDirection: (Set<GameButton>) -> Unit) {
    var buttons by remember { mutableStateOf(emptySet<GameButton>()) }
    var padSize by remember { mutableStateOf(IntSize.Zero) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(76.dp)
            .onSizeChanged { padSize = it }
            .pointerInput(padSize) {
                detectDragGestures(
                    onDragStart = { offset ->
                        buttons = buttonsFor(offset, padSize)
                        onDirection(buttons)
                    },
                    onDrag = { change, _ ->
                        buttons = buttonsFor(change.position, padSize)
                        onDirection(buttons)
                        change.consume()
                    },
                    onDragEnd = {
                        buttons = emptySet()
                        onDirection(emptySet())
                    },
                    onDragCancel = {
                        buttons = emptySet()
                        onDirection(emptySet())
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        NeoCard(modifier = Modifier.fillMaxSize()) {
            Text(
                text = when {
                    GameButton.UP in buttons -> "▲"
                    GameButton.DOWN in buttons -> "▼"
                    GameButton.LEFT in buttons -> "◀"
                    GameButton.RIGHT in buttons -> "▶"
                    else -> "drag to move"
                },
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

/**
 * Which buttons a touch at [offset] corresponds to.
 *
 * The pad is split into four quadrants around its centre. The centre is
 * the middle of the pad's own measured size, so the split is in the same
 * place whatever the screen is.
 */
private fun buttonsFor(offset: Offset, size: IntSize): Set<GameButton> {
    if (size.width == 0 || size.height == 0) return emptySet()

    val dx = offset.x - size.width / 2f
    val dy = offset.y - size.height / 2f
    val deadzone = 10f

    return buildSet {
        if (dx < -deadzone) add(GameButton.LEFT)
        if (dx > deadzone) add(GameButton.RIGHT)
        if (dy < -deadzone) add(GameButton.UP)
        if (dy > deadzone) add(GameButton.DOWN)
    }
}
