package com.soundsentinel.ui

import com.soundsentinel.core.AudioClip
import com.soundsentinel.core.AudioFormat
import com.soundsentinel.core.ClipStatus
import com.soundsentinel.core.RecordingState
import com.soundsentinel.core.Session
import com.soundsentinel.core.SessionMode
import com.soundsentinel.core.SessionStatus
import com.soundsentinel.core.Settings
import com.soundsentinel.core.audio.TriggerDetector
import com.soundsentinel.core.engine.RecordingEngine
import com.soundsentinel.data.repository.AudioClipRepository
import com.soundsentinel.data.repository.SessionRepository
import com.soundsentinel.platform.UiStateProvider
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.Instant
import kotlin.uuid.Uuid

private class FakeSessionRepository : SessionRepository {
    private val sessions = mutableListOf<Session>()

    override suspend fun getAll(): List<Session> = sessions.toList()

    override suspend fun create(session: Session) { sessions.add(session) }
    override suspend fun getById(id: Uuid): Session? = sessions.find { it.id == id }
    override suspend fun getActive(): Session? = sessions.find { it.status == SessionStatus.ACTIVE }
    override suspend fun getByStatus(status: SessionStatus): List<Session> = sessions.filter { it.status == status }
    override suspend fun closeSession(id: Uuid, endTime: Instant) {
        sessions.indexOfFirst { it.id == id }.takeIf { it >= 0 }?.let { i ->
            sessions[i] = sessions[i].copy(status = SessionStatus.CLOSED, endTime = endTime)
        }
    }
    override suspend fun updateStatus(id: Uuid, status: SessionStatus) {}
    override suspend fun deleteById(id: Uuid) { sessions.removeAll { it.id == id } }
}

private class FakeAudioClipRepository : AudioClipRepository {
    private val clips = mutableListOf<AudioClip>()

    override suspend fun getByStatus(status: ClipStatus): List<AudioClip> = clips.filter { it.status == status }

    override suspend fun create(clip: AudioClip) { clips.add(clip) }
    override suspend fun getAll(): List<AudioClip> = clips.toList()
    override suspend fun getById(id: Uuid): AudioClip? = clips.find { it.id == id }
    override suspend fun getBySession(sessionId: Uuid): List<AudioClip> = clips.filter { it.sessionId == sessionId }
    override suspend fun getPending(): List<AudioClip> = clips.filter { it.status == ClipStatus.COMPLETED }
    override suspend fun updateStatus(id: Uuid, status: ClipStatus) {}
    override suspend fun complete(id: Uuid, durationMs: Long, status: ClipStatus) {}
    override suspend fun updatePath(id: Uuid, path: String, status: ClipStatus) {}
    override suspend fun deleteById(id: Uuid) { clips.removeAll { it.id == id } }
    override suspend fun deleteBySession(sessionId: Uuid) { clips.removeAll { it.sessionId == sessionId } }
}

private class FakeUiStateProvider(
    override val hasAudioPermission: Boolean = false,
    override val hasNotificationPermission: Boolean = false,
    override val isPlaying: Boolean = false,
    override val playbackPosition: Long = 0,
    override val playbackDuration: Long = 0,
) : UiStateProvider

private fun createEngine(settings: Settings = Settings()): RecordingEngine {
    val engine = RecordingEngine(
        detector = TriggerDetector(0.3f, 0.15f, smoothingWindow = 1),
    )
    engine.updateSettings(settings)
    return engine
}

class UiStateControllerTest {

    @Test
    fun `initial state is default Off after start`() = runTest {
        val controller = UiStateController(
            RecordingEngine(),
            FakeSessionRepository(),
            FakeAudioClipRepository(),
            FakeUiStateProvider(),
        )
        controller.start(backgroundScope)

        assertEquals(RecordingState.Off, controller.uiState.value.currentState)
        assertFalse(controller.uiState.value.hasAudioPermission)
        assertFalse(controller.uiState.value.hasNotificationPermission)
    }

    @Test
    fun `poll reads engine state`() = runTest {
        val engine = createEngine()
        engine.start(Uuid.random())

        val controller = UiStateController(
            engine,
            FakeSessionRepository(),
            FakeAudioClipRepository(),
            FakeUiStateProvider(hasAudioPermission = true, hasNotificationPermission = true),
        )
        controller.start(backgroundScope)

        advanceTimeBy(200)

        val state = controller.uiState.value
        assertTrue(state.currentState is RecordingState.Monitoring)
        assertTrue(state.hasAudioPermission)
        assertTrue(state.hasNotificationPermission)
    }

    @Test
    fun `poll reads engine signal levels and thresholds`() = runTest {
        val engine = RecordingEngine(
            detector = TriggerDetector(0.5f, 0.25f, smoothingWindow = 1),
        )

        val controller = UiStateController(
            engine,
            FakeSessionRepository(),
            FakeAudioClipRepository(),
            FakeUiStateProvider(),
        )
        controller.start(backgroundScope)

        advanceTimeBy(200)

        val state = controller.uiState.value
        assertEquals(0.5f, state.triggerThreshold)
        assertEquals(0.25f, state.releaseThreshold)
    }

    @Test
    fun `poll reads platform playback state`() = runTest {
        val controller = UiStateController(
            createEngine(),
            FakeSessionRepository(),
            FakeAudioClipRepository(),
            FakeUiStateProvider(
                isPlaying = true,
                playbackPosition = 5000,
                playbackDuration = 30000,
            ),
        )
        controller.start(backgroundScope)

        advanceTimeBy(200)

        val state = controller.uiState.value
        assertTrue(state.isPlaying)
        assertEquals(5000, state.playbackPosition)
        assertEquals(30000, state.playbackDuration)
    }

    @Test
    fun `poll reads engine settings`() = runTest {
        val engine = createEngine(Settings(tailTimeoutMs = 10000))
        val controller = UiStateController(
            engine,
            FakeSessionRepository(),
            FakeAudioClipRepository(),
            FakeUiStateProvider(),
        )
        controller.start(backgroundScope)

        advanceTimeBy(200)

        assertEquals(10000, controller.uiState.value.settings.tailTimeoutMs)
    }

    @Test
    fun `data poll populates clips`() = runTest {
        val clipRepo = FakeAudioClipRepository()

        val sessionId = Uuid.random()
        val now = Instant.fromEpochMilliseconds(0)
        clipRepo.create(
            AudioClip(
                id = Uuid.random(),
                sessionId = sessionId,
                path = "/test.wav",
                format = AudioFormat.WAV,
                sampleRate = 16000,
                channels = 1,
                bitsPerSample = 16,
                durationMs = 5000,
                status = ClipStatus.COMPLETED,
                createdAt = now,
            )
        )

        val controller = UiStateController(
            createEngine(),
            FakeSessionRepository(),
            clipRepo,
            FakeUiStateProvider(),
        )
        controller.start(backgroundScope)

        advanceTimeBy(3000)

        assertEquals(1, controller.uiState.value.clips.size)
    }

    @Test
    fun `preserves externally managed fields across polls`() = runTest {
        val controller = UiStateController(
            createEngine(),
            FakeSessionRepository(),
            FakeAudioClipRepository(),
            FakeUiStateProvider(isPlaying = true),
        )
        controller.start(backgroundScope)

        advanceTimeBy(200)

        assertTrue(controller.uiState.value.isPlaying)
        assertFalse(controller.uiState.value.showSettings)
        assertFalse(controller.uiState.value.showDebug)
    }

    @Test
    fun `pollDataOnce fetches clips`() = runTest {
        val clipRepo = FakeAudioClipRepository()
        val sessionId = Uuid.random()
        val now = Instant.fromEpochMilliseconds(0)

        clipRepo.create(
            AudioClip(
                id = Uuid.random(),
                sessionId = sessionId,
                path = "/test.wav",
                format = AudioFormat.WAV,
                sampleRate = 16000,
                channels = 1,
                bitsPerSample = 16,
                durationMs = 5000,
                status = ClipStatus.COMPLETED,
                createdAt = now,
            )
        )

        val controller = UiStateController(
            createEngine(),
            FakeSessionRepository(),
            clipRepo,
            FakeUiStateProvider(),
        )

        controller.pollDataOnce()

        assertEquals(1, controller.uiState.value.clips.size)
    }
}
