package com.xperiencemusic.shared.navigation

import kotlinx.serialization.Serializable

@Serializable
data object WeekRoute

@Serializable
data object LibraryRoute

@Serializable
data object ProgressRoute

@Serializable
data object PlanningRoute

/** The super admin's queue of level-up requests and ticked objectives. */
@Serializable
data object GrowthReviewRoute

/** [monthStart] (ISO): the member's answers for that month. */
@Serializable
data class AvailabilityRoute(val monthStart: String)

/** [date] (ISO): the team of that Friday or Sunday. */
@Serializable
data class ServiceRoute(val date: String)

@Serializable
data class SongRoute(val songId: String)

/** [songId] null creates a new song. */
@Serializable
data class SongEditorRoute(val songId: String? = null)

/** [serviceDate] (ISO) edits that week's setlist; null prepares the next week without one. */
@Serializable
data class SetlistEditorRoute(val serviceDate: String? = null)

/** [rehearsalDate] (ISO) when the take comes from a week's rehearsal. */
@Serializable
data class RecordingFormRoute(val songId: String, val rehearsalDate: String? = null)

/** [serviceDate] (ISO) names the week. */
@Serializable
data class RehearsalUploadRoute(val serviceDate: String)

@Serializable
data class ExerciseRoute(val exerciseId: String)

@Serializable
data class VoiceRecordRoute(val songId: String)

@Serializable
data object VoiceReviewRoute

/**
 * [notation] is a [com.xperiencemusic.music.theory.Notation] name; routes only carry simple types.
 * [lyricsOnly] hides the chords, as chosen on the song page.
 */
@Serializable
data class StageRoute(val songId: String, val transposeSemitones: Int, val notation: String, val lyricsOnly: Boolean = false)

@Serializable
data object MembersRoute

/** First guided learning module; objective validation remains with the responsible person. */
@Serializable
data class PianoLearningRoute(val moduleId: String = "piano-chords")

@Serializable
data class LearningAssessmentRoute(val moduleId: String)

@Serializable
data object PianoScaleCoachRoute

/** "Mon profil", from "Mon compte". */
@Serializable
data object ProfileRoute

/** "Mon compte", from the member's circle at the top of Semaine. */
@Serializable
data object AccountRoute

/** "Aide", from "Mon compte": the pages of docs/aide for the member's role. */
@Serializable
data object HelpRoute

/** "Accordeur", from "Mon compte": guitars and basses, tuned with the microphone. */
@Serializable
data object TunerRoute
