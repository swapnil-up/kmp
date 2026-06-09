package com.localscribe.features.recording

import com.localscribe.clock.Clock
import com.localscribe.clock.SystemClock
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class RecordingViewModelTest {

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun cleanup() {
        Dispatchers.resetMain()
    }

    @Test
    fun `start transitions from Idle to Recording with file path`() {
        val recorder = FakeRecorder()
        val vm = RecordingViewModel(recorder, SystemClock)

        assertEquals(RecordingStatus.Idle, vm.state.value.status)
        assertNull(vm.state.value.filePath)

        vm.start()

        assertEquals(RecordingStatus.Recording, vm.state.value.status)
        assertEquals("/tmp/test.m4a", vm.state.value.filePath)
    }

    @Test
    fun `pause transitions from Recording to Paused`() {
        val recorder = FakeRecorder()
        val vm = RecordingViewModel(recorder, SystemClock)

        vm.start()
        vm.pause()

        assertEquals(RecordingStatus.Paused, vm.state.value.status)
    }

    @Test
    fun `resume transitions back to Recording after pause`() {
        val recorder = FakeRecorder()
        val vm = RecordingViewModel(recorder, SystemClock)

        vm.start()
        vm.pause()
        vm.resume()

        assertEquals(RecordingStatus.Recording, vm.state.value.status)
    }

    @Test
    fun `stop transitions from Recording to Stopped`() {
        val recorder = FakeRecorder()
        val vm = RecordingViewModel(recorder, SystemClock)

        vm.start()
        vm.stop()

        assertEquals(RecordingStatus.Stopped, vm.state.value.status)
    }

    @Test
    fun `start records error state when recorder throws`() {
        val recorder = FakeRecorder(throwOnStart = true)
        val vm = RecordingViewModel(recorder, SystemClock)

        vm.start()

        assertEquals(RecordingStatus.Idle, vm.state.value.status)
        assertNotNull(vm.state.value.error)
    }

    @Test
    fun `clearError resets error to null`() {
        val recorder = FakeRecorder(throwOnStart = true)
        val vm = RecordingViewModel(recorder, SystemClock)

        vm.start()
        assertNotNull(vm.state.value.error)

        vm.clearError()

        assertNull(vm.state.value.error)
    }
}

private class FakeRecorder(
    private val throwOnStart: Boolean = false,
) : Recorder {
    override fun start(): String {
        if (throwOnStart) throw RuntimeException("Recorder start failed")
        return "/tmp/test.m4a"
    }

    override fun pause() {}
    override fun resume() {}
    override fun stop() {}
    override fun release() {}
    override val isRunning: Boolean = false
}
