package com.xperiencemusic.shared.ui.tuner

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.xperiencemusic.music.pitch.Pitch
import com.xperiencemusic.music.theory.Notation
import com.xperiencemusic.music.tuner.TuneStatus
import com.xperiencemusic.music.tuner.TunerReading
import com.xperiencemusic.music.tuner.TuningPreset
import com.xperiencemusic.shared.presentation.tuner.TunerError
import com.xperiencemusic.shared.presentation.tuner.TunerPhase
import com.xperiencemusic.shared.presentation.tuner.TunerUiState
import com.xperiencemusic.shared.presentation.tuner.TunerViewModel
import com.xperiencemusic.shared.resources.Res
import com.xperiencemusic.shared.resources.action_back
import com.xperiencemusic.shared.resources.tuner_all_tuned
import com.xperiencemusic.shared.resources.tuner_cents
import com.xperiencemusic.shared.resources.tuner_error_denied
import com.xperiencemusic.shared.resources.tuner_error_mic
import com.xperiencemusic.shared.resources.tuner_hint_auto
import com.xperiencemusic.shared.resources.tuner_hint_locked
import com.xperiencemusic.shared.resources.tuner_level
import com.xperiencemusic.shared.resources.tuner_start
import com.xperiencemusic.shared.resources.tuner_status_idle
import com.xperiencemusic.shared.resources.tuner_status_in_tune
import com.xperiencemusic.shared.resources.tuner_status_too_high
import com.xperiencemusic.shared.resources.tuner_status_too_low
import com.xperiencemusic.shared.resources.tuner_stop
import com.xperiencemusic.shared.resources.tuner_string_number
import com.xperiencemusic.shared.resources.tuner_string_tuned
import com.xperiencemusic.shared.resources.tuner_title
import com.xperiencemusic.shared.resources.tuner_tuning_bass_standard
import com.xperiencemusic.shared.resources.tuner_tuning_guitar_drop_d
import com.xperiencemusic.shared.resources.tuner_tuning_guitar_half_step_down
import com.xperiencemusic.shared.resources.tuner_tuning_guitar_standard
import com.xperiencemusic.shared.ui.brand.GradientButton
import com.xperiencemusic.shared.ui.components.AppCard
import com.xperiencemusic.shared.ui.components.MicrophoneDeniedNotice
import com.xperiencemusic.shared.ui.components.ChoiceChips
import com.xperiencemusic.shared.ui.components.choiceState
import com.xperiencemusic.shared.ui.platform.KeepScreenOn
import com.xperiencemusic.shared.ui.platform.MicrophoneUse
import com.xperiencemusic.shared.ui.platform.rememberMicrophonePermission
import com.xperiencemusic.shared.ui.theme.AppTheme
import com.xperiencemusic.shared.ui.theme.Radius
import com.xperiencemusic.shared.ui.theme.Sizes
import com.xperiencemusic.shared.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import kotlin.math.roundToInt

@Composable
fun TunerScreen(onBack: () -> Unit, vm: TunerViewModel = koinViewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    val permission = rememberMicrophonePermission(MicrophoneUse.LISTEN_INSTRUMENT)
    val listen = { permission.request { granted -> if (granted) vm.start() else vm.permissionDenied() } }
    if (state.isListening) KeepScreenOn()
    // The microphone is open only while the tuner is in front; coming back, it listens again at once.
    LifecycleEventEffect(Lifecycle.Event.ON_START) { if (permission.isGranted) vm.start() }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { vm.stop() }
    TunerScreenContent(
        state = state,
        onBack = onBack,
        onListen = listen,
        onStop = vm::stop,
        onSelectTuning = vm::selectTuning,
        onLockString = vm::lockString,
        onOpenSettings = permission.openSettings,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TunerScreenContent(
    state: TunerUiState,
    onBack: () -> Unit,
    onListen: () -> Unit,
    onStop: () -> Unit,
    onSelectTuning: (TuningPreset) -> Unit,
    onLockString: (Int) -> Unit,
    onOpenSettings: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.tuner_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(Res.string.action_back)) }
                },
                windowInsets = WindowInsets(0),
            )
        },
        contentWindowInsets = WindowInsets(0),
    ) { padding ->
        Column(
            Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(Spacing.l),
            verticalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            ChoiceChips(TuningPreset.entries, state.tuning, label = { tuningLabel(it) }, onSelect = onSelectTuning)
            AppCard {
                Reading(state)
            }
            Strings(state, onLockString)
            Text(
                stringResource(if (state.lockedString == null) Res.string.tuner_hint_auto else Res.string.tuner_hint_locked),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (state.allTuned) {
                Text(
                    stringResource(Res.string.tuner_all_tuned),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
            when (state.error) {
                TunerError.MICROPHONE_DENIED -> MicrophoneDeniedNotice(stringResource(Res.string.tuner_error_denied), onOpenSettings)
                TunerError.MICROPHONE_UNAVAILABLE -> Text(stringResource(Res.string.tuner_error_mic), color = MaterialTheme.colorScheme.error)
                null -> Unit
            }
            ListenButton(state.isListening, onListen, onStop)
        }
    }
}

@Composable
private fun tuningLabel(tuning: TuningPreset): String = stringResource(
    when (tuning) {
        TuningPreset.GUITAR_STANDARD -> Res.string.tuner_tuning_guitar_standard
        TuningPreset.GUITAR_DROP_D -> Res.string.tuner_tuning_guitar_drop_d
        TuningPreset.GUITAR_HALF_STEP_DOWN -> Res.string.tuner_tuning_guitar_half_step_down
        TuningPreset.BASS_STANDARD -> Res.string.tuner_tuning_bass_standard
    },
)

/** The big note, how far off it is, the needle and what to do with the string. */
@Composable
private fun Reading(state: TunerUiState) {
    val reading = state.reading
    val status = when (reading?.status) {
        TuneStatus.TOO_LOW -> stringResource(Res.string.tuner_status_too_low)
        TuneStatus.TOO_HIGH -> stringResource(Res.string.tuner_status_too_high)
        TuneStatus.IN_TUNE -> stringResource(Res.string.tuner_status_in_tune)
        null -> stringResource(Res.string.tuner_status_idle)
    }
    val isInTune = reading?.status == TuneStatus.IN_TUNE
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        val midi = reading?.let { state.tuning.strings[it.stringIndex] }
        Text(
            midi?.let { Pitch.noteLabel(it, Notation.LETTERS, state.tuning.useFlats) } ?: "–",
            style = MaterialTheme.typography.displayMedium,
            fontWeight = FontWeight.Bold,
            color = if (isInTune) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurface,
        )
        Text(
            reading?.let {
                stringResource(Res.string.tuner_string_number, state.tuning.strings.size - it.stringIndex) +
                    " · " + Pitch.noteLabel(state.tuning.strings[it.stringIndex], Notation.SOLFEGE, state.tuning.useFlats)
            } ?: " ",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        TunerGauge(state.needle, isInTune, description = status)
        Text(
            reading?.let { stringResource(Res.string.tuner_cents, signed(it.cents.roundToInt())) } ?: " ",
            style = MaterialTheme.typography.titleMedium,
        )
        // Announced only when the verdict changes, not at every cent.
        Text(
            status,
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            color = if (isInTune) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
        val level = stringResource(Res.string.tuner_level)
        LinearProgressIndicator(
            progress = { state.level },
            modifier = Modifier.fillMaxWidth().semantics { contentDescription = level },
        )
    }
}

private fun signed(cents: Int): String = if (cents > 0) "+$cents" else "$cents"

/** The strings from lowest to highest: tap one to tune only that one, a tick marks the tuned ones. */
@Composable
private fun Strings(state: TunerUiState, onLock: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        state.tuning.strings.forEachIndexed { index, midi ->
            StringButton(
                label = Pitch.noteLabel(midi, Notation.LETTERS, state.tuning.useFlats),
                isLocked = state.lockedString == index,
                isTuned = index in state.tunedStrings,
                onClick = { onLock(index) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun StringButton(label: String, isLocked: Boolean, isTuned: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val tunedText = stringResource(Res.string.tuner_string_tuned, label)
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(Radius.field),
        color = if (isLocked) colors.primaryContainer else colors.surfaceContainer,
        border = BorderStroke(if (isLocked) Sizes.stroke else Sizes.hairline, if (isLocked) colors.primary else colors.outlineVariant),
        modifier = modifier.heightIn(min = Sizes.touchTarget).choiceState(isLocked).semantics { if (isTuned) contentDescription = tunedText },
    ) {
        Column(Modifier.padding(vertical = Spacing.s), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            // The tick's place is always kept, so the buttons do not jump when a string is tuned.
            Box(Modifier.size(Sizes.iconS)) {
                if (isTuned) Icon(Icons.Filled.Check, contentDescription = null, tint = colors.tertiary)
            }
        }
    }
}

@Composable
private fun ListenButton(isListening: Boolean, onListen: () -> Unit, onStop: () -> Unit) {
    GradientButton(onClick = if (isListening) onStop else onListen, modifier = Modifier.fillMaxWidth().heightIn(min = Sizes.actionHeight)) {
        Text(stringResource(if (isListening) Res.string.tuner_stop else Res.string.tuner_start))
    }
}

@Preview
@Composable
private fun TunerScreenPreview() = AppTheme {
    TunerScreenContent(
        state = TunerUiState(
            phase = TunerPhase.LISTENING,
            reading = TunerReading(2, -12.0, TuneStatus.TOO_LOW),
            tunedStrings = setOf(0, 1),
            level = 0.6f,
        ),
        onBack = {}, onListen = {}, onStop = {}, onSelectTuning = {}, onLockString = {}, onOpenSettings = {},
    )
}
