package com.xperiencemusic.shared.data.repository

import com.xperiencemusic.shared.data.remote.AUDIO_BUCKET
import com.xperiencemusic.shared.data.remote.AVATARS_BUCKET
import com.xperiencemusic.shared.data.remote.postgrestCall
import com.xperiencemusic.shared.domain.repository.AccountDeletion
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.storage.BucketApi
import io.github.jan.supabase.storage.storage

/**
 * Follows `20261207000000_account_deletion.sql`: the request first (it also lets the member delete
 * the takes kept for their growth path), then the files, which only the Storage API can remove,
 * then the account itself. The session is dropped on the phone only: the server no longer knows it.
 */
class SupabaseAccountDeletion(private val client: SupabaseClient) : AccountDeletion {
    override suspend fun deleteMyAccount(memberId: String) {
        postgrestCall { client.postgrest.rpc("request_account_deletion") }
        client.storage.from(AUDIO_BUCKET).deleteFolder("submissions/$memberId")
        client.storage.from(AVATARS_BUCKET).deleteFolder(memberId)
        postgrestCall { client.postgrest.rpc("delete_my_account") }
        client.auth.clearSession()
    }

    /** Every file under [folder], at any depth. A listing returns folders with no id. */
    private suspend fun BucketApi.deleteFolder(folder: String) {
        val files = mutableListOf<String>()
        val folders = ArrayDeque(listOf(folder))
        while (folders.isNotEmpty()) {
            val current = folders.removeFirst()
            var offset = 0
            do {
                val page = list(current) {
                    limit = PAGE
                    this.offset = offset
                }
                page.forEach { item -> if (item.id == null) folders += "$current/${item.name}" else files += "$current/${item.name}" }
                offset += page.size
            } while (page.size == PAGE)
        }
        files.chunked(PAGE).forEach { delete(it) }
    }

    private companion object {
        const val PAGE = 100
    }
}
