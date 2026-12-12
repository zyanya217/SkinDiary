package app.skindiary.notification

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import app.skindiary.MainActivity
import app.skindiary.R
import app.skindiary.data.product.ProductRepository
import app.skindiary.data.reminder.ReminderLogRepository
import app.skindiary.domain.Reminder
import app.skindiary.domain.ReminderType
import app.skindiary.domain.dueReminders
import app.skindiary.domain.pruneSent
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.first

private const val CHANNEL_ID = "expiry"
private const val WORK_NAME = "expiry_reminder"
private val NOTIFY_TIME = LocalTime.of(9, 0)

/** 每天早上檢查一次保養品的期限，到期前 30 天和到期當天各通知一次 */
class ExpiryReminderWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface Dependencies {
        fun products(): ProductRepository
        fun reminderLog(): ReminderLogRepository
    }

    override suspend fun doWork(): Result {
        val deps = EntryPointAccessors.fromApplication(applicationContext, Dependencies::class.java)
        val products = deps.products().products.first()
        val sent = deps.reminderLog().sent()
        val due = dueReminders(products, LocalDate.now(), sent)

        // 通知被關掉時不算已通知，之後開啟還會補上
        val delivered = if (due.isNotEmpty() && notificationsEnabled()) {
            due.groupBy { it.type }.flatMap { (type, list) ->
                show(type, list)
                list.map { it.key }
            }.toSet()
        } else {
            emptySet()
        }
        deps.reminderLog().save(pruneSent(sent + delivered, products))
        return Result.success()
    }

    private fun notificationsEnabled(): Boolean =
        NotificationManagerCompat.from(applicationContext).areNotificationsEnabled()

    @SuppressLint("MissingPermission") // 已用 areNotificationsEnabled() 檢查
    private fun show(type: ReminderType, reminders: List<Reminder>) {
        val context = applicationContext
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.reminder_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT,
            ),
        )
        val title = context.getString(
            when (type) {
                ReminderType.SOON -> R.string.reminder_soon_title
                ReminderType.EXPIRED -> R.string.reminder_expired_title
            },
            reminders.size,
        )
        val names = reminders.joinToString(context.getString(R.string.list_separator)) {
            it.product.name
        }
        val open = PendingIntent.getActivity(
            context,
            type.ordinal,
            Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_shelf)
            .setContentTitle(title)
            .setContentText(names)
            .setStyle(NotificationCompat.BigTextStyle().bigText(names))
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(type.ordinal, notification)
    }

    companion object {
        /** 排定每天早上 9 點；已經排過就保留原本的 */
        fun schedule(context: Context) {
            val now = ZonedDateTime.now()
            var next = now.with(NOTIFY_TIME)
            if (!next.isAfter(now)) next = next.plusDays(1)
            val request = PeriodicWorkRequestBuilder<ExpiryReminderWorker>(1, TimeUnit.DAYS)
                .setInitialDelay(Duration.between(now, next).toMillis(), TimeUnit.MILLISECONDS)
                .build()
            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
        }
    }
}
