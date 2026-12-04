package com.xperiencemusic.shared.platform

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.xperiencemusic.shared.domain.usecase.CheckForNewsUseCase
import com.xperiencemusic.shared.domain.usecase.NewsCheck
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import java.util.concurrent.TimeUnit

/**
 * Android wakes this about once an hour, app closed or not, when the phone has a connection: a
 * setlist published meanwhile gets its notification. No push service is involved, so the news can
 * be up to an hour late, more when the phone sleeps deeply.
 */
class NewsCheckWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params), KoinComponent {
    private val check: CheckForNewsUseCase by inject()

    override suspend fun doWork(): Result = when (check()) {
        NewsCheck.DONE, NewsCheck.NOBODY -> Result.success()
        // Android tries again a little later, then the next round takes over.
        NewsCheck.UNREACHABLE -> if (runAttemptCount < MAX_RETRIES) Result.retry() else Result.success()
    }

    private companion object {
        const val MAX_RETRIES = 2
    }
}

private const val WORK_NAME = "news-check"
private const val HOURS_BETWEEN_CHECKS = 1L

/** Called at each start of the process; the round already planned is kept. */
fun scheduleNewsChecks(context: Context) {
    val request = PeriodicWorkRequestBuilder<NewsCheckWorker>(HOURS_BETWEEN_CHECKS, TimeUnit.HOURS)
        .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
        .build()
    WorkManager.getInstance(context).enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
}
