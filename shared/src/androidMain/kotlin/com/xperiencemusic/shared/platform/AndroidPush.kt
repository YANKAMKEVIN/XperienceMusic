package com.xperiencemusic.shared.platform

import com.google.firebase.FirebaseApp
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.xperiencemusic.shared.domain.repository.PushTokenSource
import com.xperiencemusic.shared.domain.usecase.SyncPushTokenUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import kotlin.coroutines.resume

/** The identifier Firebase gives this phone; null where Firebase is not set up or the phone lacks Google services. */
class AndroidPushTokenSource(private val context: android.content.Context) : PushTokenSource {
    override val platform: String = "android"

    override suspend fun currentToken(): String? {
        if (FirebaseApp.getApps(context).isEmpty()) return null
        return suspendCancellableCoroutine { continuation ->
            FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
                continuation.resume(if (task.isSuccessful) task.result else null)
            }
        }
    }
}

/**
 * Receives what the server sends. The server sends data only (title and text), never Firebase's own
 * "notification" format, so that the app always shows the message itself, in the foreground or not,
 * in the same channel as the planning reminders.
 */
class XmMessagingService : FirebaseMessagingService(), KoinComponent {
    private val syncToken: SyncPushTokenUseCase by inject()

    override fun onNewToken(token: String) {
        CoroutineScope(Dispatchers.Default).launch { syncToken() }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        val title = message.data[KEY_TITLE] ?: return
        val body = message.data[KEY_BODY].orEmpty()
        val id = message.data[KEY_TAG] ?: message.messageId ?: title
        CoroutineScope(Dispatchers.Default).launch { showReminder(applicationContext, "push-$id", title, body) }
    }

    private companion object {
        const val KEY_TITLE = "title"
        const val KEY_BODY = "body"
        const val KEY_TAG = "tag"
    }
}
