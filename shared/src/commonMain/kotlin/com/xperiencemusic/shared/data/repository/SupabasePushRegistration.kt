package com.xperiencemusic.shared.data.repository

import com.xperiencemusic.shared.data.remote.postgrestCall
import com.xperiencemusic.shared.domain.repository.PushRegistration
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/** Follows `20261222000000_push_tokens.sql`: the table itself is closed to the app, only these two functions are open. */
class SupabasePushRegistration(private val client: SupabaseClient) : PushRegistration {
    override suspend fun register(token: String, platform: String) {
        postgrestCall {
            client.postgrest.rpc(
                "register_push_token",
                buildJsonObject {
                    put("p_token", token)
                    put("p_platform", platform)
                },
            )
        }
    }

    override suspend fun forget(token: String) {
        postgrestCall { client.postgrest.rpc("forget_push_token", buildJsonObject { put("p_token", token) }) }
    }
}
