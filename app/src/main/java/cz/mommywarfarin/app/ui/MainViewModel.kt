package cz.mommywarfarin.app.ui

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import cz.mommywarfarin.app.WarfarinApplication
import cz.mommywarfarin.app.data.ai.GeminiClient
import cz.mommywarfarin.app.data.ai.ImageUtils
import cz.mommywarfarin.app.data.ai.MealAnalysisResult
import cz.mommywarfarin.app.data.catalog.FoodCatalogItem
import cz.mommywarfarin.app.data.local.CoachMessage
import cz.mommywarfarin.app.data.local.InrRecord
import cz.mommywarfarin.app.data.local.MealEntry
import cz.mommywarfarin.app.data.local.SymptomLog
import cz.mommywarfarin.app.data.local.UserSettings
import cz.mommywarfarin.app.data.local.WarfarinLog
import cz.mommywarfarin.app.domain.StabilityCalculator
import cz.mommywarfarin.app.export.DoctorReportGenerator
import cz.mommywarfarin.app.notifications.ReminderScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import java.time.LocalDate

data class AnalyzerState(
    val isLoading: Boolean = false,
    val photoPath: String? = null,
    val result: MealAnalysisResult? = null,
    val usedModel: String? = null,
    val errorMessage: String? = null,
    val originalDescription: String = ""
)

data class AppUiState(
    val settings: UserSettings = UserSettings(),
    val todayEpochDay: Long = LocalDate.now().toEpochDay(),
    val todayMeals: List<MealEntry> = emptyList(),
    val last30Meals: List<MealEntry> = emptyList(),
    val todayWarfarin: WarfarinLog? = null,
    val last30Warfarin: List<WarfarinLog> = emptyList(),
    val inrRecords: List<InrRecord> = emptyList(),
    val symptoms: List<SymptomLog> = emptyList(),
    val coachMessages: List<CoachMessage> = emptyList(),
    val analyzer: AnalyzerState = AnalyzerState(),
    val coachLoading: Boolean = false,
    val coachError: String? = null,
    val connectionTestStatus: String? = null,
    val connectionTestBusy: Boolean = false
) {
    val todayTotalVitK: Double get() = todayMeals.sumOf { it.vitaminKMcg }
    val latestInr: InrRecord? get() = inrRecords.firstOrNull()
}

private data class LocalTransientState(
    val analyzer: AnalyzerState = AnalyzerState(),
    val coachLoading: Boolean = false,
    val coachError: String? = null,
    val connectionTestStatus: String? = null,
    val connectionTestBusy: Boolean = false
)

class MainViewModel(private val app: WarfarinApplication) : ViewModel() {

    private val db = app.database
    private val prefs = app.userPreferences
    private val gemini = app.geminiClient

    private val todayEpochDay = LocalDate.now().toEpochDay()
    private val from30EpochDay = todayEpochDay - 29L

    private val transient = MutableStateFlow(LocalTransientState())

    private val dbFlow = combine(
        prefs.settingsFlow,
        db.mealDao().observeMealsForDay(todayEpochDay),
        db.mealDao().observeMealsInRange(from30EpochDay, todayEpochDay),
        db.warfarinDao().observeForDay(todayEpochDay),
        db.warfarinDao().observeInRange(from30EpochDay, todayEpochDay)
    ) { settings, todayMeals, last30Meals, todayW, last30W ->
        DbBundle(settings, todayMeals, last30Meals, todayW, last30W)
    }

    private val secondaryFlow = combine(
        db.inrDao().observeAll(),
        db.symptomDao().observeAll(),
        db.coachDao().observeMessages(),
        transient
    ) { inrs, symptoms, messages, t ->
        SecondaryBundle(inrs, symptoms, messages, t)
    }

    val uiState: StateFlow<AppUiState> = combine(dbFlow, secondaryFlow) { a, b ->
        AppUiState(
            settings = a.settings,
            todayEpochDay = todayEpochDay,
            todayMeals = a.todayMeals,
            last30Meals = a.last30Meals,
            todayWarfarin = a.todayWarfarin,
            last30Warfarin = a.last30Warfarin,
            inrRecords = b.inrs,
            symptoms = b.symptoms,
            coachMessages = b.messages,
            analyzer = b.transient.analyzer,
            coachLoading = b.transient.coachLoading,
            coachError = b.transient.coachError,
            connectionTestStatus = b.transient.connectionTestStatus,
            connectionTestBusy = b.transient.connectionTestBusy
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AppUiState()
    )

    private data class DbBundle(
        val settings: UserSettings,
        val todayMeals: List<MealEntry>,
        val last30Meals: List<MealEntry>,
        val todayWarfarin: WarfarinLog?,
        val last30Warfarin: List<WarfarinLog>
    )

    private data class SecondaryBundle(
        val inrs: List<InrRecord>,
        val symptoms: List<SymptomLog>,
        val messages: List<CoachMessage>,
        val transient: LocalTransientState
    )

    fun toggleTodayWarfarin(note: String = "") {
        viewModelScope.launch {
            val today = LocalDate.now()
            val epoch = today.toEpochDay()
            val current = uiState.value.todayWarfarin
            val prescribed = uiState.value.settings.doseForDate(today)
            val newTaken = !(current?.taken ?: false)
            db.warfarinDao().upsert(
                WarfarinLog(
                    dateEpochDay = epoch,
                    prescribedMg = prescribed,
                    takenMg = if (newTaken) prescribed else 0.0,
                    taken = newTaken,
                    takenAtMillis = if (newTaken) System.currentTimeMillis() else null,
                    note = note.ifEmpty { current?.note.orEmpty() }
                )
            )
        }
    }

    fun analyzePhoto(uri: Uri, extraDescription: String = "") {
        viewModelScope.launch {
            val settings = uiState.value.settings
            transient.value = transient.value.copy(
                analyzer = AnalyzerState(isLoading = true, originalDescription = extraDescription)
            )
            try {
                val (jpegBytes, localPath) = ImageUtils.prepareMealImage(app, uri)
                if (!settings.hasApiKey()) {
                    transient.value = transient.value.copy(
                        analyzer = AnalyzerState(
                            isLoading = false,
                            photoPath = localPath,
                            errorMessage = "Pro automatický odhad z fotky prosím vložte bezplatný klíč Google AI Studio v nabídce Více → Nastavení."
                        )
                    )
                    return@launch
                }
                val result = gemini.analyzeMealPhoto(
                    apiKey = settings.geminiApiKey,
                    preferredModel = settings.geminiModel,
                    imageJpegBytes = jpegBytes,
                    extraDescription = extraDescription
                )
                result.onSuccess { (analysis, modelUsed) ->
                    transient.value = transient.value.copy(
                        analyzer = AnalyzerState(
                            isLoading = false,
                            photoPath = localPath,
                            result = analysis,
                            usedModel = modelUsed
                        )
                    )
                }.onFailure { err ->
                    transient.value = transient.value.copy(
                        analyzer = AnalyzerState(
                            isLoading = false,
                            photoPath = localPath,
                            errorMessage = err.message ?: "Nepodařilo se analyzovat fotku."
                        )
                    )
                }
            } catch (e: Exception) {
                transient.value = transient.value.copy(
                    analyzer = AnalyzerState(
                        isLoading = false,
                        errorMessage = e.message ?: "Nepodařilo se zpracovat obrázek."
                    )
                )
            }
        }
    }

    fun analyzeText(description: String) {
        if (description.isBlank()) return
        viewModelScope.launch {
            val settings = uiState.value.settings
            transient.value = transient.value.copy(
                analyzer = AnalyzerState(isLoading = true, originalDescription = description.trim())
            )
            val result = gemini.analyzeMealText(
                apiKey = settings.geminiApiKey,
                preferredModel = settings.geminiModel,
                description = description
            )
            result.onSuccess { (analysis, modelUsed) ->
                transient.value = transient.value.copy(
                    analyzer = AnalyzerState(
                        isLoading = false,
                        result = analysis,
                        usedModel = modelUsed,
                        originalDescription = description.trim()
                    )
                )
            }.onFailure { err ->
                transient.value = transient.value.copy(
                    analyzer = AnalyzerState(
                        isLoading = false,
                        errorMessage = err.message ?: "Nepodařilo se odhadnout jídlo.",
                        originalDescription = description.trim()
                    )
                )
            }
        }
    }

    fun saveAnalyzedMeal(
        result: MealAnalysisResult,
        mealType: String,
        portionMultiplier: Double,
        photoPath: String?
    ) {
        viewModelScope.launch {
            val ingredientsJson = try {
                GeminiClient.json.encodeToString(result.ingredients)
            } catch (_: Exception) {
                "[]"
            }
            val scaledVitK = (result.totalVitaminKMcg * portionMultiplier).coerceAtLeast(0.0)
            db.mealDao().insert(
                MealEntry(
                    dateEpochDay = LocalDate.now().toEpochDay(),
                    timestampMillis = System.currentTimeMillis(),
                    name = result.mealName,
                    mealType = mealType,
                    vitaminKMcg = scaledVitK,
                    riskLevel = result.riskLevel,
                    ingredientsJson = ingredientsJson,
                    warnings = result.interactionWarnings.joinToString("\n"),
                    aiNote = result.friendlyAdvice,
                    photoPath = photoPath,
                    portionMultiplier = portionMultiplier,
                    source = "AI"
                )
            )
            clearAnalyzer()
        }
    }

    fun logCatalogItem(item: FoodCatalogItem, mealType: String, portionMultiplier: Double = 1.0) {
        viewModelScope.launch {
            db.mealDao().insert(
                MealEntry(
                    dateEpochDay = LocalDate.now().toEpochDay(),
                    timestampMillis = System.currentTimeMillis(),
                    name = item.name,
                    mealType = mealType,
                    vitaminKMcg = item.vitaminKMcg * portionMultiplier,
                    riskLevel = item.riskLevel,
                    ingredientsJson = "[]",
                    warnings = if (item.riskLevel == "INTERACTION") item.note else "",
                    aiNote = item.note,
                    photoPath = null,
                    portionMultiplier = portionMultiplier,
                    source = "CATALOG"
                )
            )
        }
    }

    fun logManualMeal(name: String, vitKMcg: Double, mealType: String, note: String = "") {
        viewModelScope.launch {
            val risk = when {
                vitKMcg > 80.0 -> "HIGH"
                vitKMcg > 25.0 -> "MEDIUM"
                else -> "LOW"
            }
            db.mealDao().insert(
                MealEntry(
                    dateEpochDay = LocalDate.now().toEpochDay(),
                    timestampMillis = System.currentTimeMillis(),
                    name = name.trim().ifEmpty { "Vlastní jídlo" },
                    mealType = mealType,
                    vitaminKMcg = vitKMcg.coerceAtLeast(0.0),
                    riskLevel = risk,
                    ingredientsJson = "[]",
                    warnings = "",
                    aiNote = note.trim(),
                    source = "MANUAL"
                )
            )
        }
    }

    fun deleteMeal(meal: MealEntry) {
        viewModelScope.launch {
            db.mealDao().delete(meal)
        }
    }

    fun clearAnalyzer() {
        transient.value = transient.value.copy(analyzer = AnalyzerState())
    }

    fun addInrRecord(value: Double, dateEpochDay: Long, nextCheckEpochDay: Long?, note: String) {
        viewModelScope.launch {
            db.inrDao().insert(
                InrRecord(
                    dateEpochDay = dateEpochDay,
                    value = value,
                    nextCheckEpochDay = nextCheckEpochDay,
                    note = note.trim()
                )
            )
            if (nextCheckEpochDay != null) {
                prefs.updateNextInrDate(nextCheckEpochDay)
            }
        }
    }

    fun deleteInrRecord(record: InrRecord) {
        viewModelScope.launch {
            db.inrDao().delete(record)
        }
    }

    fun addSymptom(type: String, severity: String, note: String) {
        viewModelScope.launch {
            db.symptomDao().insert(
                SymptomLog(
                    dateEpochDay = LocalDate.now().toEpochDay(),
                    timestampMillis = System.currentTimeMillis(),
                    symptomType = type,
                    severity = severity,
                    note = note.trim()
                )
            )
        }
    }

    fun deleteSymptom(log: SymptomLog) {
        viewModelScope.launch {
            db.symptomDao().delete(log)
        }
    }

    fun askCoach(question: String) {
        val clean = question.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            val state = uiState.value
            db.coachDao().insert(
                CoachMessage(
                    timestampMillis = System.currentTimeMillis(),
                    isFromUser = true,
                    text = clean
                )
            )
            transient.value = transient.value.copy(coachLoading = true, coachError = null)

            val last7Totals = buildDailyTotals(7, state.last30Meals)
            val contextSummary = StabilityCalculator.buildCoachContext(
                settings = state.settings,
                todayMeals = state.todayMeals,
                last7DaysTotals = last7Totals,
                warfarinLogs = state.last30Warfarin,
                latestInr = state.latestInr,
                recentSymptoms = state.symptoms
            )
            val recentHistory = state.coachMessages.takeLast(6).map { it.isFromUser to it.text }

            val result = gemini.askCoach(
                apiKey = state.settings.geminiApiKey,
                preferredModel = state.settings.geminiModel,
                contextSummary = contextSummary,
                recentHistory = recentHistory,
                userQuestion = clean
            )

            result.onSuccess { (reply, _) ->
                db.coachDao().insert(
                    CoachMessage(
                        timestampMillis = System.currentTimeMillis(),
                        isFromUser = false,
                        text = reply
                    )
                )
                transient.value = transient.value.copy(coachLoading = false, coachError = null)
            }.onFailure { err ->
                transient.value = transient.value.copy(
                    coachLoading = false,
                    coachError = err.message ?: "AI kouč je momentálně nedostupný."
                )
            }
        }
    }

    fun clearCoachHistory() {
        viewModelScope.launch {
            db.coachDao().clearAll()
        }
    }

    fun saveSettings(settings: UserSettings) {
        viewModelScope.launch {
            prefs.updateSettings(settings)
            ReminderScheduler.scheduleNext(app, settings)
        }
    }

    fun testGeminiConnection(apiKey: String, modelId: String) {
        viewModelScope.launch {
            transient.value = transient.value.copy(
                connectionTestBusy = true,
                connectionTestStatus = null
            )
            val res = gemini.testConnection(apiKey, modelId)
            val status = res.fold(
                onSuccess = { msg -> "✅ $msg" },
                onFailure = { err -> "❌ ${err.message}" }
            )
            transient.value = transient.value.copy(
                connectionTestBusy = false,
                connectionTestStatus = status
            )
        }
    }

    fun clearConnectionTestStatus() {
        transient.value = transient.value.copy(connectionTestStatus = null)
    }

    fun buildDailyTotals(days: Int, meals: List<MealEntry> = uiState.value.last30Meals): List<Pair<Long, Double>> {
        val today = LocalDate.now().toEpochDay()
        val from = today - (days - 1)
        val byDay = meals.groupBy { it.dateEpochDay }.mapValues { (_, list) -> list.sumOf { it.vitaminKMcg } }
        return (from..today).map { day -> day to (byDay[day] ?: 0.0) }
    }

    fun shareDoctorPdf(context: Context, days: Int) {
        val state = uiState.value
        val today = LocalDate.now().toEpochDay()
        val from = today - (days - 1)
        val filteredMeals = state.last30Meals.filter { it.dateEpochDay in from..today }
        val filteredWarfarin = state.last30Warfarin.filter { it.dateEpochDay in from..today }
        val filteredSymptoms = state.symptoms.filter { it.dateEpochDay in from..today }

        DoctorReportGenerator.generateAndSharePdf(
            context = context,
            settings = state.settings,
            days = days,
            meals = filteredMeals,
            warfarinLogs = filteredWarfarin,
            inrRecords = state.inrRecords,
            symptoms = filteredSymptoms
        )
    }

    fun buildShareText(days: Int): String {
        val state = uiState.value
        val today = LocalDate.now().toEpochDay()
        val from = today - (days - 1)
        val totals = buildDailyTotals(days, state.last30Meals)
        val filteredWarfarin = state.last30Warfarin.filter { it.dateEpochDay in from..today }
        return DoctorReportGenerator.buildTextSummary(
            settings = state.settings,
            days = days,
            dailyTotals = totals,
            warfarinLogs = filteredWarfarin,
            inrRecords = state.inrRecords
        )
    }

    class Factory(private val app: WarfarinApplication) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(app) as T
        }
    }
}
