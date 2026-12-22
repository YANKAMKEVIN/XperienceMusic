package com.xperiencemusic.shared.domain.repository

/** What the phone knows about push notifications: the identifier its notification service gave it. */
interface PushTokenSource {
    /** "android" or "ios", as the server stores it. */
    val platform: String

    /** Null when the phone has no such service (iPhone for now, a phone without Google services). */
    suspend fun currentToken(): String?
}

/** The server's list of phones to notify: each phone is attached to the member signed in on it. */
interface PushRegistration {
    suspend fun register(token: String, platform: String)

    suspend fun forget(token: String)
}
