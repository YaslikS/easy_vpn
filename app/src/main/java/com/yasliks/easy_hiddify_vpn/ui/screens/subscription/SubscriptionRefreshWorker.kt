package com.yasliks.easy_hiddify_vpn.ui.screens.subscription

import android.content.Context
import android.content.Intent
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import androidx.core.app.NotificationCompat
import com.yasliks.easy_hiddify_vpn.R
import com.yasliks.easy_hiddify_vpn.base.MainActivity
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.yasliks.business.subscriptions.SubscriptionImport
import com.yasliks.business.subscriptions.SubscriptionRepository
import com.yasliks.business.subscriptions.domain.ImportKind
import com.yasliks.business.subscriptions.domain.ImportRequest
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first

@EntryPoint
@InstallIn(SingletonComponent::class)
internal interface SubscriptionWorkerEntryPoint {
    fun subscriptions(): SubscriptionRepository
    fun subscriptionImport(): SubscriptionImport
}

internal class SubscriptionRefreshWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val url = inputData.getString(KEY_URL) ?: return Result.failure()
        val entry = EntryPointAccessors.fromApplication(
            applicationContext,
            SubscriptionWorkerEntryPoint::class.java,
        )
        val repository = entry.subscriptions()
        if (repository.observeSubscriptions().first().none { it.url == url && it.autoRefreshHours > 0 }) {
            return Result.success()
        }
        return try {
            val preview = entry.subscriptionImport().preview(
                request = ImportRequest(input = url, kind = ImportKind.SUBSCRIPTION),
            )
            val current = repository.observeSubscriptions().first()
                .firstOrNull { it.url == url && it.autoRefreshHours > 0 }
            if (current != null && repository.getPendingPreview(url = url) != preview) {
                repository.storePendingPreview(url = url, preview = preview)
                if (current.notifyOnRefresh) {
                    notifyPreviewReady(url = url, title = current.displayTitle)
                }
            }
            Result.success()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            Result.retry()
        }
    }

    private fun notifyPreviewReady(
        url: String,
        title: String,
    ) {
        val context = applicationContext
        val manager = context.getSystemService(NotificationManager::class.java)
        if (!manager.areNotificationsEnabled()) return
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.subscription_notify_on_refresh),
                NotificationManager.IMPORTANCE_DEFAULT,
            ),
        )
        val openApp = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_notify_sync)
            .setContentTitle(context.getString(R.string.subscription_notification_title))
            .setContentText(title.ifBlank { context.getString(R.string.subscription_notify_on_refresh_hint) })
            .setContentIntent(openApp)
            .setAutoCancel(true)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .build()
        try {
            manager.notify(url, 0, notification)
        } catch (_: SecurityException) {
            // Permission may have been revoked after checking it.
        }
    }

    companion object {
        const val KEY_URL = "url"
        private const val CHANNEL_ID = "subscription-updates"
    }
}

internal class SubscriptionRefreshScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    fun schedule(
        url: String,
        hours: Int,
    ) {
        require(hours in 0..730)
        val name = "subscription-refresh-" + MessageDigest.getInstance("SHA-256")
            .digest(url.toByteArray()).joinToString("") { "%02x".format(it) }
        val manager = WorkManager.getInstance(context)
        if (hours == 0) {
            manager.cancelUniqueWork(name)
            return
        }
        val request = PeriodicWorkRequestBuilder<SubscriptionRefreshWorker>(
            hours.toLong(),
            TimeUnit.HOURS,
        ).setInputData(workDataOf(SubscriptionRefreshWorker.KEY_URL to url))
            .setConstraints(
                Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build(),
            )
            .setInitialDelay(hours.toLong(), TimeUnit.HOURS)
            .build()
        manager.enqueueUniquePeriodicWork(name, ExistingPeriodicWorkPolicy.UPDATE, request)
    }
}
