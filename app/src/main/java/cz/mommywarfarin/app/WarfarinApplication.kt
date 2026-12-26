package cz.mommywarfarin.app

import android.app.Application
import cz.mommywarfarin.app.data.ai.GeminiClient
import cz.mommywarfarin.app.data.local.AppDatabase
import cz.mommywarfarin.app.data.local.UserPreferences
import cz.mommywarfarin.app.notifications.ReminderScheduler
import cz.mommywarfarin.app.notifications.ReminderWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class WarfarinApplication : Application() {
    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }
    val userPreferences: UserPreferences by lazy { UserPreferences(this) }
    val geminiClient: GeminiClient by lazy { GeminiClient() }

    override fun onCreate() {
        super.onCreate()
        ReminderWorker.ensureNotificationChannels(this)
        CoroutineScope(Dispatchers.IO).launch {
            val settings = userPreferences.getSettings()
            ReminderScheduler.scheduleNext(this@WarfarinApplication, settings)
        }
    }
}
