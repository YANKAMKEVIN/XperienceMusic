package com.xperiencemusic.shared.domain.model

/**
 * The one account that signs in with a password instead of an e-mailed code: the store
 * reviewers (Google Play, App Store) cannot read our inbox to get a code. It is created by
 * hand in Supabase with a password and invited like any member; its password is only given
 * to the stores. Every other address keeps the code, so no real member ever has a password.
 */
object ReviewerAccount {
    const val EMAIL = "revue-stores@xperiencemusic.app"

    fun matches(email: String): Boolean = email.trim().lowercase() == EMAIL
}
