package com.xperiencemusic.shared.platform

import com.xperiencemusic.shared.domain.repository.PushTokenSource

/** Push on iPhone needs an Apple Developer account and its notification key: not set up yet. */
class IosPushTokenSource : PushTokenSource {
    override val platform: String = "ios"

    override suspend fun currentToken(): String? = null
}
