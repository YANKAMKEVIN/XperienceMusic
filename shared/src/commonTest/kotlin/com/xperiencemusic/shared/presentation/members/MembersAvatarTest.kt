package com.xperiencemusic.shared.presentation.members

import com.xperiencemusic.shared.domain.model.Avatar
import com.xperiencemusic.shared.domain.model.AvatarPreset
import com.xperiencemusic.shared.domain.model.Band
import com.xperiencemusic.shared.domain.model.BandMember
import com.xperiencemusic.shared.domain.model.Instrument
import com.xperiencemusic.shared.domain.model.Level
import com.xperiencemusic.shared.domain.model.Role
import com.xperiencemusic.shared.domain.model.VoicePart
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class MembersAvatarTest {
    @Test
    fun `the members list carries each member's chosen avatar`() {
        val preset = Avatar.Preset(AvatarPreset.SINGER_BOY_1)
        val band = Band(
            members = listOf(
                BandMember("1", "k@x.fr", "Kevin", Role.SUPER_ADMIN, Instrument.SINGER, VoicePart.TENOR, Level.PRO, preset),
                BandMember("2", "g@x.fr", "Grâce", Role.MEMBER, Instrument.SINGER, VoicePart.ALTO, Level.BEGINNER),
            ),
            pendingInvitations = emptyList(),
        )
        val rows = deriveMembersState(band, me = null, form = MembersForm()).members
        assertEquals(preset, rows[0].avatar)
        assertNull(rows[1].avatar)
    }
}
