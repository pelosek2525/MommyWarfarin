package cz.mommywarfarin.app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import cz.mommywarfarin.app.BuildConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.DayOfWeek
import java.time.LocalDate

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "user_settings")

data class UserSettings(
    val patientName: String = "Maminka",
    val valveType: String = "Umělá srdeční chlopeň",
    val targetVitKMinMcg: Int = 60,
    val targetVitKMaxMcg: Int = 120,
    val targetInrMin: Double = 2.5,
    val targetInrMax: Double = 3.5,
    val tabletStrengthMg: Double = 5.0, // 3.0 (modrá) nebo 5.0 (růžová)
    val weeklyScheduleMg: List<Double> = listOf(5.0, 5.0, 5.0, 5.0, 5.0, 5.0, 5.0), // Po..Ne
    val reminderHour: Int = 18,
    val reminderMinute: Int = 0,
    val remindersEnabled: Boolean = true,
    val nextInrEpochDay: Long? = null,
    val doctorName: String = "",
    val doctorPhone: String = "",
    val familyContactName: String = "",
    val familyContactPhone: String = "",
    val geminiApiKey: String = BuildConfig.DEFAULT_GEMINI_API_KEY,
    val geminiModel: String = "gemini-helium",
    val extraLargeFont: Boolean = true
) {
    fun doseForDate(date: LocalDate): Double {
        val index = (date.dayOfWeek.value - 1).coerceIn(0, 6)
        return weeklyScheduleMg.getOrElse(index) { 5.0 }
    }

    fun doseForDayOfWeek(dayOfWeek: DayOfWeek): Double {
        val index = (dayOfWeek.value - 1).coerceIn(0, 6)
        return weeklyScheduleMg.getOrElse(index) { 5.0 }
    }

    fun hasApiKey(): Boolean = geminiApiKey.trim().isNotEmpty()
}

class UserPreferences(private val context: Context) {

    private object Keys {
        val PATIENT_NAME = stringPreferencesKey("patient_name")
        val VALVE_TYPE = stringPreferencesKey("valve_type")
        val TARGET_VITK_MIN = intPreferencesKey("target_vitk_min")
        val TARGET_VITK_MAX = intPreferencesKey("target_vitk_max")
        val TARGET_INR_MIN = doublePreferencesKey("target_inr_min")
        val TARGET_INR_MAX = doublePreferencesKey("target_inr_max")
        val TABLET_STRENGTH = doublePreferencesKey("tablet_strength_mg")
        val WEEKLY_SCHEDULE = stringPreferencesKey("weekly_schedule_mg")
        val REMINDER_HOUR = intPreferencesKey("reminder_hour")
        val REMINDER_MINUTE = intPreferencesKey("reminder_minute")
        val REMINDERS_ENABLED = booleanPreferencesKey("reminders_enabled")
        val NEXT_INR_EPOCH_DAY = longPreferencesKey("next_inr_epoch_day")
        val DOCTOR_NAME = stringPreferencesKey("doctor_name")
        val DOCTOR_PHONE = stringPreferencesKey("doctor_phone")
        val FAMILY_NAME = stringPreferencesKey("family_name")
        val FAMILY_PHONE = stringPreferencesKey("family_phone")
        val GEMINI_API_KEY = stringPreferencesKey("gemini_api_key")
        val GEMINI_MODEL = stringPreferencesKey("gemini_model")
        val EXTRA_LARGE_FONT = booleanPreferencesKey("extra_large_font")
    }

    val settingsFlow: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        val scheduleStr = prefs[Keys.WEEKLY_SCHEDULE]
        val schedule = scheduleStr
            ?.split(",")
            ?.mapNotNull { it.trim().toDoubleOrNull() }
            ?.takeIf { it.size == 7 }
            ?: listOf(5.0, 5.0, 5.0, 5.0, 5.0, 5.0, 5.0)

        val storedKey = prefs[Keys.GEMINI_API_KEY]
        val effectiveKey = if (storedKey.isNullOrBlank()) BuildConfig.DEFAULT_GEMINI_API_KEY else storedKey

        UserSettings(
            patientName = prefs[Keys.PATIENT_NAME] ?: "Maminka",
            valveType = prefs[Keys.VALVE_TYPE] ?: "Umělá srdeční chlopeň",
            targetVitKMinMcg = prefs[Keys.TARGET_VITK_MIN] ?: 60,
            targetVitKMaxMcg = prefs[Keys.TARGET_VITK_MAX] ?: 120,
            targetInrMin = prefs[Keys.TARGET_INR_MIN] ?: 2.5,
            targetInrMax = prefs[Keys.TARGET_INR_MAX] ?: 3.5,
            tabletStrengthMg = prefs[Keys.TABLET_STRENGTH] ?: 5.0,
            weeklyScheduleMg = schedule,
            reminderHour = prefs[Keys.REMINDER_HOUR] ?: 18,
            reminderMinute = prefs[Keys.REMINDER_MINUTE] ?: 0,
            remindersEnabled = prefs[Keys.REMINDERS_ENABLED] ?: true,
            nextInrEpochDay = prefs[Keys.NEXT_INR_EPOCH_DAY]?.takeIf { it > 0L },
            doctorName = prefs[Keys.DOCTOR_NAME] ?: "",
            doctorPhone = prefs[Keys.DOCTOR_PHONE] ?: "",
            familyContactName = prefs[Keys.FAMILY_NAME] ?: "",
            familyContactPhone = prefs[Keys.FAMILY_PHONE] ?: "",
            geminiApiKey = effectiveKey,
            geminiModel = prefs[Keys.GEMINI_MODEL] ?: "gemini-helium",
            extraLargeFont = prefs[Keys.EXTRA_LARGE_FONT] ?: true
        )
    }

    suspend fun getSettings(): UserSettings = settingsFlow.first()

    suspend fun updateSettings(settings: UserSettings) {
        context.dataStore.edit { prefs ->
            prefs[Keys.PATIENT_NAME] = settings.patientName.trim().ifEmpty { "Maminka" }
            prefs[Keys.VALVE_TYPE] = settings.valveType.trim().ifEmpty { "Umělá srdeční chlopeň" }
            prefs[Keys.TARGET_VITK_MIN] = settings.targetVitKMinMcg.coerceIn(10, 300)
            prefs[Keys.TARGET_VITK_MAX] = settings.targetVitKMaxMcg.coerceIn(20, 500)
            prefs[Keys.TARGET_INR_MIN] = settings.targetInrMin.coerceIn(1.0, 5.0)
            prefs[Keys.TARGET_INR_MAX] = settings.targetInrMax.coerceIn(1.5, 6.0)
            prefs[Keys.TABLET_STRENGTH] = if (settings.tabletStrengthMg == 3.0) 3.0 else 5.0
            prefs[Keys.WEEKLY_SCHEDULE] = settings.weeklyScheduleMg.take(7).joinToString(",") { it.toString() }
            prefs[Keys.REMINDER_HOUR] = settings.reminderHour.coerceIn(0, 23)
            prefs[Keys.REMINDER_MINUTE] = settings.reminderMinute.coerceIn(0, 59)
            prefs[Keys.REMINDERS_ENABLED] = settings.remindersEnabled
            prefs[Keys.NEXT_INR_EPOCH_DAY] = settings.nextInrEpochDay ?: 0L
            prefs[Keys.DOCTOR_NAME] = settings.doctorName.trim()
            prefs[Keys.DOCTOR_PHONE] = settings.doctorPhone.trim()
            prefs[Keys.FAMILY_NAME] = settings.familyContactName.trim()
            prefs[Keys.FAMILY_PHONE] = settings.familyContactPhone.trim()
            prefs[Keys.GEMINI_API_KEY] = settings.geminiApiKey.trim()
            prefs[Keys.GEMINI_MODEL] = settings.geminiModel.trim().ifEmpty { "gemini-helium" }
            prefs[Keys.EXTRA_LARGE_FONT] = settings.extraLargeFont
        }
    }

    suspend fun updateNextInrDate(epochDay: Long?) {
        context.dataStore.edit { prefs ->
            prefs[Keys.NEXT_INR_EPOCH_DAY] = epochDay ?: 0L
        }
    }
}
