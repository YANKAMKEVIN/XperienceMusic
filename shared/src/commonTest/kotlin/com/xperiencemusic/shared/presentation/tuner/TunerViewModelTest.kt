package com.xperiencemusic.shared.presentation.tuner

import com.xperiencemusic.music.tuner.TuneStatus
import com.xperiencemusic.music.tuner.TuningPreset
import com.xperiencemusic.shared.domain.usecase.ListenToTunerUseCase
import com.xperiencemusic.shared.fakes.FakeMicrophone
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class TunerViewModelTest {
    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(script: List<Int?>, unavailable: Boolean = false) =
        TunerViewModel(ListenToTunerUseCase(FakeMicrophone(script, unavailable)))

    @Test
    fun `avant d'écouter et rien ne se passe`() {
        val state = viewModel(List(30) { 50 }).state.value
        assertEquals(TunerPhase.IDLE, state.phase)
        assertNull(state.reading)
        assertEquals(TuningPreset.GUITAR_STANDARD, state.tuning)
    }

    @Test
    fun `une corde jouée juste est reconnue puis marquée accordée`() = runTest {
        val vm = viewModel(List(40) { 50 })
        vm.start()
        val state = vm.state.value
        val reading = assertNotNull(state.reading)
        assertEquals(2, reading.stringIndex)
        assertEquals(TuneStatus.IN_TUNE, reading.status)
        assertEquals(setOf(2), state.tunedStrings)
        assertFalse(state.allTuned)
    }

    @Test
    fun `une corde trop basse fait pencher l'aiguille à gauche`() = runTest {
        val vm = viewModel(List(10) { 49 })
        vm.start()
        val state = vm.state.value
        // D3 is 50: a note a semitone below reads as the string far too low, needle pinned left.
        assertEquals(TuneStatus.TOO_LOW, assertNotNull(state.reading).status)
        assertEquals(-1f, state.needle)
    }

    @Test
    fun `le silence n'affiche aucune note`() = runTest {
        val vm = viewModel(List(10) { null })
        vm.start()
        assertNull(vm.state.value.reading)
        assertNull(vm.state.value.needle)
        assertTrue(vm.state.value.isListening)
    }

    @Test
    fun `choisir un accordage repart de zéro`() = runTest {
        val vm = viewModel(List(40) { 50 })
        vm.lockString(1)
        vm.selectTuning(TuningPreset.BASS_STANDARD)
        val state = vm.state.value
        assertEquals(TuningPreset.BASS_STANDARD, state.tuning)
        assertNull(state.lockedString)
        assertTrue(state.tunedStrings.isEmpty())
        assertEquals(TunerPhase.IDLE, state.phase)
    }

    @Test
    fun `changer d'accordage pendant l'écoute continue d'écouter`() = runTest {
        val vm = viewModel(List(20) { 38 })
        vm.start()
        vm.selectTuning(TuningPreset.GUITAR_DROP_D)
        assertTrue(vm.state.value.isListening)
        assertEquals(0, assertNotNull(vm.state.value.reading).stringIndex)
        assertEquals(TuneStatus.IN_TUNE, assertNotNull(vm.state.value.reading).status)
    }

    @Test
    fun `la corde choisie est lue seule et la toucher encore redonne la reconnaissance automatique`() = runTest {
        val vm = viewModel(List(10) { 50 })
        vm.lockString(5)
        assertEquals(5, vm.state.value.lockedString)
        vm.start()
        val reading = assertNotNull(vm.state.value.reading)
        assertEquals(5, reading.stringIndex)
        assertEquals(TuneStatus.TOO_LOW, reading.status)
        vm.lockString(5)
        assertNull(vm.state.value.lockedString)
        vm.lockString(9)
        assertNull(vm.state.value.lockedString)
    }

    @Test
    fun `arrêter coupe l'écoute et efface la note`() = runTest {
        val vm = viewModel(List(10) { 50 })
        vm.start()
        vm.stop()
        assertEquals(TunerPhase.IDLE, vm.state.value.phase)
        assertNull(vm.state.value.reading)
    }

    @Test
    fun `un micro indisponible arrête l'écoute avec une erreur`() = runTest {
        val vm = viewModel(emptyList(), unavailable = true)
        vm.start()
        assertEquals(TunerError.MICROPHONE_UNAVAILABLE, vm.state.value.error)
        assertEquals(TunerPhase.IDLE, vm.state.value.phase)
    }

    @Test
    fun `une permission refusée est signalée et puis effacée à la nouvelle écoute`() = runTest {
        val vm = viewModel(List(5) { 50 })
        vm.permissionDenied()
        assertEquals(TunerError.MICROPHONE_DENIED, vm.state.value.error)
        vm.start()
        assertNull(vm.state.value.error)
    }

    @Test
    fun `toutes les cordes accordées et l'accordeur le dit`() = runTest {
        val state = TunerUiState(tuning = TuningPreset.BASS_STANDARD, tunedStrings = setOf(0, 1, 2, 3))
        assertTrue(state.allTuned)
        assertFalse(state.copy(tunedStrings = setOf(0, 1)).allTuned)
    }
}
