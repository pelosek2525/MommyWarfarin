package cz.mommywarfarin.app.data.ai

import kotlinx.serialization.Serializable

@Serializable
data class AnalyzedIngredient(
    val name: String,
    val estimatedGrams: Int = 0,
    val vitaminKMcg: Double = 0.0,
    val note: String = ""
)

@Serializable
data class MealAnalysisResult(
    val mealName: String,
    val totalVitaminKMcg: Double,
    val riskLevel: String = "LOW", // "LOW", "MEDIUM", "HIGH", "INTERACTION"
    val ingredients: List<AnalyzedIngredient> = emptyList(),
    val interactionWarnings: List<String> = emptyList(),
    val friendlyAdvice: String = "",
    val confidenceNote: String = ""
)

data class GeminiModelOption(
    val id: String,
    val displayName: String,
    val description: String
)

object GeminiModels {
    const val DEFAULT_MODEL = "gemini-helium"

    val options = listOf(
        GeminiModelOption(
            id = "gemini-helium",
            displayName = "Gemini Helium",
            description = "Nejnovější a nejlepší zdarma (prosinec 2026)"
        ),
        GeminiModelOption(
            id = "gemini-4-hydrogen",
            displayName = "Gemini 4 Hydrogen",
            description = "Velmi chytrý model na fotky i rady, zdarma"
        ),
        GeminiModelOption(
            id = "gemini-3.8-flash",
            displayName = "Gemini 3.8 Flash",
            description = "Rychlý a spolehlivý model, zdarma"
        ),
        GeminiModelOption(
            id = "gemini-3.5-flash-lite",
            displayName = "Gemini 3.5 Flash-Lite",
            description = "Nejrychlejší s nejvyšším denním limitem, zdarma"
        )
    )

    val fallbackOrder = listOf(
        "gemini-helium",
        "gemini-4-hydrogen",
        "gemini-3.8-flash",
        "gemini-3.5-flash-lite"
    )

    fun buildCandidateModels(preferredModel: String): List<String> {
        val cleaned = preferredModel.trim().ifEmpty { DEFAULT_MODEL }
        return (listOf(cleaned) + fallbackOrder).distinct()
    }

    fun supportsThinkingLevelLow(modelId: String): Boolean {
        val id = modelId.lowercase()
        return id == "gemini-helium" ||
            id.startsWith("gemini-4-") ||
            id == "gemini-3.8-flash" ||
            id == "gemini-3.6-flash"
    }
}

sealed class GeminiException(message: String) : Exception(message) {
    class MissingApiKey : GeminiException(
        "Není nastaven klíč Google AI Studio. Otevřete Více → Nastavení a vložte bezplatný API klíč."
    )
    class NetworkError(detail: String) : GeminiException(
        "Nepodařilo se připojit k internetu nebo ke službě AI ($detail). Zkuste to prosím znovu."
    )
    class ApiError(val statusCode: Int, detail: String) : GeminiException(detail)
    class ParseError(detail: String) : GeminiException(
        "AI vrátila odpověď, kterou se nepodařilo správně přečíst ($detail). Zkuste to prosím znovu."
    )
}
