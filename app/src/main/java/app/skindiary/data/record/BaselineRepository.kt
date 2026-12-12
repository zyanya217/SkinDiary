package app.skindiary.data.record

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** 使用者指定的對比基準；沒指定時用最早一筆有分數的 */
class BaselineRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) {
    val baselineId: Flow<Long?> = dataStore.data.map { it[KEY] }

    suspend fun set(recordId: Long) {
        dataStore.edit { it[KEY] = recordId }
    }

    private companion object {
        val KEY = longPreferencesKey("baseline_record_id")
    }
}
