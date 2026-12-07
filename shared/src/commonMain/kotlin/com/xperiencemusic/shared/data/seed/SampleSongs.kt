package com.xperiencemusic.shared.data.seed

import com.xperiencemusic.music.theory.Key
import com.xperiencemusic.shared.domain.model.Recording
import com.xperiencemusic.shared.domain.model.Song
import com.xperiencemusic.shared.domain.model.SongLink
import com.xperiencemusic.shared.domain.model.VoicePart
import com.xperiencemusic.shared.domain.model.VoiceTrack
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus

/**
 * Demo content until the band's library lives in Supabase. Only public-domain hymns are used, so
 * no copyrighted lyrics ship with the app.
 */
internal object SampleSongs {

    fun all(today: LocalDate): List<Song> = listOf(
        Song(
            id = "a-toi-la-gloire",
            title = "À toi la gloire",
            artist = "E. Budry · G. F. Haendel",
            key = Key(2), // Ré
            chart = """
                # Couplet 1
                [1]À toi la [5]gloire, [1]Ô Ressus[5]ci[1]té !
                À toi la [5]vic[1]toire [4]pour l'éter[5]ni[1]té !
                [5]Brillant de lu[1]mière, [5]l'ange est des[1]cendu,
                [5]Il roule la [1]pierre [2m]du tom[5]beau vain[1]cu.
                # Refrain
                [1]À toi la [5]gloire, [1]Ô Ressus[5]ci[1]té !
                À toi la [5]vic[1]toire [4]pour l'éter[5]ni[1]té !
                # Couplet 2
                [1]Vois-le pa[5]raître : [1]c'est lui, c'est [5]Jé[1]sus,
                Ton Sauveur, ton [5]Maître ! [1]Oh ! ne [4]doute [5]plus [1]!
                [5]Sois dans l'allé[1]gresse, [5]peuple du Sei[1]gneur,
                [5]Et redis sans [1]cesse [2m]que Christ est [5]vain[1]queur !
            """.trimIndent(),
            recordings = listOf(
                recording("atlg-1", "Répétition du mardi", today.minus(DatePeriod(months = 5)), DEMO_CLIP_SECONDS, isReference = true),
                recording("atlg-2", "Version acoustique", today.minus(DatePeriod(months = 2)), DEMO_CLIP_SECONDS),
            ),
            voiceTracks = listOf(
                VoiceTrack("atlg-s", VoicePart.SOPRANO, "demo://a-toi-la-gloire/soprano"),
                VoiceTrack("atlg-a", VoicePart.ALTO, "demo://a-toi-la-gloire/alto"),
                VoiceTrack("atlg-t", VoicePart.TENOR, "demo://a-toi-la-gloire/tenor"),
            ),
            links = emptyList(),
        ),
        Song(
            id = "amazing-grace",
            title = "Amazing Grace",
            artist = "John Newton",
            key = Key(7), // Sol
            chart = """
                # Couplet 1
                A[1]mazing [1/3]grace, how [4]sweet the [1]sound
                That [1]saved a wretch like [5]me
                I [1]once was lost, but [4]now am [1]found
                Was [6m]blind but [5]now I [1]see
                # Couplet 2
                'Twas [1]grace that [1/3]taught my [4]heart to [1]fear,
                And [1]grace my fears re[5]lieved;
                How [1]precious did that [4]grace ap[1]pear
                The [6m]hour I [5]first be[1]lieved.
            """.trimIndent(),
            recordings = listOf(
                recording("ag-1", "Prestation du dimanche", today.minus(DatePeriod(months = 10)), DEMO_CLIP_SECONDS, isReference = true),
            ),
            voiceTracks = emptyList(),
            links = listOf(SongLink("Partition (IMSLP)", "https://imslp.org/wiki/Amazing_Grace")),
        ),
        Song(
            id = "holy-holy-holy",
            title = "Holy, Holy, Holy",
            artist = "Reginald Heber · John B. Dykes",
            key = Key(2), // Ré
            chart = """
                # Couplet 1
                [1]Holy, holy, [6m]holy! [5]Lord God Al[1]mighty!
                [1]Early in the [4]morning our [1]song shall [5]rise to thee
                [1]Holy, holy, [6m]holy! [4]Merciful and [5]mighty!
                [6m]God in three [4]persons, [1/5]blessed [5]Trini[1]ty!
                # Couplet 2
                [1]Holy, holy, [6m]holy! [5]All the saints a[1]dore thee,
                [1]Casting down their [4]golden crowns a[1]round the [5]glassy sea
                [1]Cherubim and [6m]seraphim [4]falling down be[5]fore thee,
                [6m]Which wert, and [4]art, and [1/5]ever[5]more shalt [1]be.
            """.trimIndent(),
            recordings = listOf(
                recording("hhh-1", "Répétition du mardi", today.minus(DatePeriod(months = 1)), DEMO_CLIP_SECONDS, isReference = true),
            ),
            voiceTracks = emptyList(),
            links = emptyList(),
        ),
        Song(
            id = "it-is-well",
            title = "It Is Well With My Soul",
            artist = "Horatio Spafford · Philip Bliss",
            key = Key(3), // Mi♭
            chart = """
                # Couplet
                When [1]peace like a [4]river at[1]tendeth my way,
                When [1]sorrows like [2m]sea billows [5]roll;
                What[1]ever my [4]lot, thou hast [1]taught me to say,
                It is [1]well, it is [5]well with my [1]soul.
                # Refrain
                It is [5]well (it is well) with my [1]soul (with my soul),
                It is [4]well, it is [5]well with my [1]soul.
            """.trimIndent(),
            recordings = listOf(
                recording("iiw-1", "Prestation du dimanche", today.minus(DatePeriod(months = 3)), DEMO_CLIP_SECONDS, isReference = true),
            ),
            voiceTracks = listOf(
                VoiceTrack("iiw-s", VoicePart.SOPRANO, "demo://it-is-well/soprano"),
                VoiceTrack("iiw-a", VoicePart.ALTO, "demo://it-is-well/alto"),
            ),
            links = emptyList(),
        ),
        Song(
            id = "blessed-assurance",
            title = "Blessed Assurance",
            artist = "Fanny Crosby · Phoebe Knapp",
            key = Key(0), // Do
            chart = """
                # Couplet
                [1]Blessed as[4]surance, [1]Jesus is mine!
                [1]O what a fore[2m]taste of [5]glory di[1]vine!
                [1]Heir of sal[4]vation, [1]purchase of God,
                [4]Born of his [1]Spirit, [5]washed in his [1]blood.
                # Refrain
                [1]This is my story, [4]this is my [1]song,
                [1]Praising my [2m]Savior [5]all the day long;
                [1]This is my story, [4]this is my [1]song,
                [4]Praising my [1]Savior [5]all the day [1]long.
            """.trimIndent(),
            recordings = listOf(
                recording("ba-1", "Répétition du mardi", today.minus(DatePeriod(days = 21)), DEMO_CLIP_SECONDS, isReference = true),
            ),
            voiceTracks = emptyList(),
            links = emptyList(),
        ),
        Song(
            id = "il-est-ne",
            title = "Il est né le divin Enfant",
            artist = "Noël traditionnel",
            key = Key(7), // Sol
            chart = """
                # Refrain
                [1]Il est né le di[5]vin En[1]fant,
                Jouez, haut[4]bois, réson[5]nez, mu[1]settes !
                [1]Il est né le di[5]vin En[1]fant,
                Chantons [4]tous son a[5]vène[1]ment !
                # Couplet
                [1]Depuis plus de [5]quatre mille [1]ans,
                Nous le pro[4]met[1]taient les pro[5]phètes ;
                [1]Depuis plus de [5]quatre mille [1]ans,
                Nous atten[4]dions cet [5]heureux [1]temps.
            """.trimIndent(),
            recordings = emptyList(),
            voiceTracks = emptyList(),
            links = emptyList(),
        ),
        Song(
            id = "come-thou-fount",
            title = "Come, Thou Fount",
            artist = "Robert Robinson · John Wyeth",
            key = Key(5), // Fa
            chart = """
                # Couplet
                [1]Come, thou Fount of [4]every [1]blessing,
                [1]Tune my heart to [5]sing thy [1]grace;
                [1]Streams of mercy, [4]never [1]ceasing,
                [1]Call for songs of [5]loudest [1]praise.
            """.trimIndent(),
            recordings = emptyList(),
            voiceTracks = emptyList(),
            links = emptyList(),
        ),
    )

    /** Every demo recording plays the same bundled clip (files/demo-recording.m4a, 7.5 s), so they all show its length. */
    private const val DEMO_CLIP_SECONDS = 7

    private fun recording(
        id: String,
        title: String,
        recordedOn: LocalDate,
        durationSeconds: Int,
        isReference: Boolean = false,
    ) = Recording(id, title, recordedOn, durationSeconds, "demo://$id", isReference)
}
