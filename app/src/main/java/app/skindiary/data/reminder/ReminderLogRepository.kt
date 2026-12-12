package app.skindiary.data.reminder

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import javax.inject.Inject
import kotlinx.coroutines.flow.first

/** 已經通知過的提醒，每筆是 [app.skindiary.domain.reminderKey] */
class ReminderLogRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) {
    suspend fun sent(): Set<String> = dataStore.data.first()[KEY].orEmpty()

    suspend fun save(keys: Set<String>) {
        dataStore.edit { it[KEY] = keys }
    }

    private companion object {
        val KEY = stringSetPreferencesKey("sent_expiry_reminders")
    }
}
