package app.skindiary

import android.app.Application
import app.skindiary.notification.ExpiryReminderWorker
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class SkinDiaryApp : Application() {
    override fun onCreate() {
        super.onCreate()
        ExpiryReminderWorker.schedule(this)
    }
}
