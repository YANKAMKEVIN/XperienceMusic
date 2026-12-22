package com.xperiencemusic.shared.data.repository

import com.xperiencemusic.shared.domain.repository.PushRegistration

/** The offline demo has no server to notify from. */
class NoPushRegistration : PushRegistration {
    override suspend fun register(token: String, platform: String) = Unit

    override suspend fun forget(token: String) = Unit
}
