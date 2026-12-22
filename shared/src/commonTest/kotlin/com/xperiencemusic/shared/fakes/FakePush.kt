package com.xperiencemusic.shared.fakes

import com.xperiencemusic.shared.domain.repository.PushRegistration
import com.xperiencemusic.shared.domain.repository.PushTokenSource

class FakePushTokenSource(
    private val token: String?,
    private val fails: Boolean = false,
    private val delayMillis: Long = 0,
) : PushTokenSource {
    override val platform: String = "android"

    override suspend fun currentToken(): String? {
        if (delayMillis > 0) kotlinx.coroutines.delay(delayMillis)
        if (fails) error("no google services")
        return token
    }
}

class FakePushRegistration(private val fails: Boolean = false) : PushRegistration {
    val registered = mutableListOf<Pair<String, String>>()
    val forgotten = mutableListOf<String>()

    override suspend fun register(token: String, platform: String) {
        if (fails) error("offline")
        registered += token to platform
    }

    override suspend fun forget(token: String) {
        if (fails) error("offline")
        forgotten += token
    }
}
