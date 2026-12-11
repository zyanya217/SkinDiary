package app.skindiary.data.profile

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import app.skindiary.domain.Goal
import app.skindiary.domain.SkinProfile
import app.skindiary.domain.SkinType
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ProfileRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) {
    val profile: Flow<SkinProfile> = dataStore.data.map { prefs ->
        SkinProfile(
            goals = prefs[GOALS].orEmpty()
                .mapNotNull { key -> Goal.entries.firstOrNull { it.name == key } }
                .toSet(),
            skinType = SkinType.entries.firstOrNull { it.name == prefs[SKIN_TYPE] },
            pregnantOrNursing = prefs[PREGNANT] ?: false,
            onDermMedication = prefs[MEDICATION] ?: false,
            irritationDate = prefs[IRRITATION_DAY]?.let(LocalDate::ofEpochDay),
        )
    }

    suspend fun save(profile: SkinProfile) {
        dataStore.edit { prefs ->
            prefs[GOALS] = profile.goals.map { it.name }.toSet()
            val skinType = profile.skinType
            if (skinType != null) prefs[SKIN_TYPE] = skinType.name else prefs.remove(SKIN_TYPE)
            prefs[PREGNANT] = profile.pregnantOrNursing
            prefs[MEDICATION] = profile.onDermMedication
            val irritationDate = profile.irritationDate
            if (irritationDate != null) {
                prefs[IRRITATION_DAY] = irritationDate.toEpochDay()
            } else {
                prefs.remove(IRRITATION_DAY)
            }
        }
    }

    private companion object {
        val GOALS = stringSetPreferencesKey("goals")
        val SKIN_TYPE = stringPreferencesKey("skin_type")
        val PREGNANT = booleanPreferencesKey("pregnant_or_nursing")
        val MEDICATION = booleanPreferencesKey("on_derm_medication")
        val IRRITATION_DAY = longPreferencesKey("irritation_epoch_day")
    }
}
