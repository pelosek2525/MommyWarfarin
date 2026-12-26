package cz.mommywarfarin.app.data.ai

import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

class GeminiClient(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()
) {
    companion object {
        private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models"
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

        val json = Json {
            ignoreUnknownKeys = true
            isLenient = true
            coerceInputValues = true
        }

        private const val MEAL_SYSTEM_PROMPT = """
Jsi laskavý, srozumitelný a opatrný český výživový pomocník pro starší paní po operaci srdeční chlopně (umělá chlopeň), která užívá warfarin.
Tvým úkolem je odhadnout z fotky nebo popisu jídla:
1. Název jídla v češtině.
2. Jednotlivé suroviny, přibližnou gramáž porce na talíři a odhad vitamínu K v mikrogramech (µg) podle běžných tabulek (USDA / české tabulky).
3. Celkový obsah vitamínu K (µg).
4. Úroveň rizika výkyvu:
   - "LOW": nízký obsah vitamínu K (cca 0–25 µg) a bez interakcí
   - "MEDIUM": střední obsah vitamínu K (cca 26–80 µg)
   - "HIGH": vysoký obsah vitamínu K (nad 80 µg – např. špenát, kapusta, kadeřávek, hodně brokolice, růžičkové kapusty, velká hrst petržele, játra)
   - "INTERACTION": obsahuje potravinu nebo bylinku s významnou interakcí s warfarinem (grapefruit/džus, brusinkový džus/koncentrát, třezalka, alkohol, velké množství zeleného čaje, koncentrované doplňky ginkgo/česnek/zázvor/kurkuma). Pokud má jídlo interakci, vždy nastav "INTERACTION".
5. Praktická, klidná a krátká rada v češtině vhodná pro seniorku (vykání, bez strašení). Vždy zdůrazňuj STABILITU vitamínu K – ne jeho úplné vyřazení!

DŮLEŽITÉ: Vrať výhradně platný JSON objekt přesně s těmito klíči:
{
  "mealName": "string",
  "totalVitaminKMcg": number,
  "riskLevel": "LOW" | "MEDIUM" | "HIGH" | "INTERACTION",
  "ingredients": [
    {
      "name": "string",
      "estimatedGrams": integer,
      "vitaminKMcg": number,
      "note": "string"
    }
  ],
  "interactionWarnings": ["string"],
  "friendlyAdvice": "string",
  "confidenceNote": "string"
}
Nikdy neodkazuj na změnu dávky warfarinu bez lékaře. Pokud na fotce není jídlo, napiš to slušně do friendlyAdvice a dej totalVitaminKMcg: 0.
"""

        private const val COACH_SYSTEM_PROMPT = """
Jsi laskavý, trpělivý a jasný český AI kouč pro starší paní po operaci srdeční chlopně (má umělou chlopeň) a užívá warfarin.
Mluv česky, slušně (vykej jí), krátkými a přehlednými odstavci bez složitého lékařského žargonu.
Tvoje hlavní zásady:
1. Zdůrazňuj, že u warfarinu není cílem mít "nula vitamínu K", ale jíst přibližně STEJNÉ množství vitamínu K každý den (stabilita).
2. Vždy upozorni na důležité interakce (grapefruit, brusinkový džus, třezalka, alkohol, nárazově velké porce špenátu/kapusty/brokolice/jater, volně prodejné léky proti bolesti jako ibuprofen/aspirin a bylinné doplňky).
3. NIKDY nedoporučuj měnit dávku warfarinu – to smí vždy jen ošetřující lékař / kardiolog podle výsledku INR.
4. Pokud uživatelka popíše varovné příznaky krvácení (krev v moči nebo stolici, černá stolice, silné krvácení z nosu či dásní, vykašlávání krve, náhlá silná bolest hlavy, motání hlavy, porucha řeči nebo slabost končetin), okamžitě a jasně doporuč kontaktovat lékaře nebo volat záchrannou službu 155!
5. Když máš v kontextu její dnešní jídla, týdenní přehled nebo poslední INR, jemně se na ně odkazuj a pochval ji za pravidelnost.
"""

        /**
         * Extracts visible text from Gemini generateContent JSON response,
         * ignoring thinking parts (thought == true).
         */
        fun extractTextFromResponse(responseBody: String): String {
            val root = json.parseToJsonElement(responseBody).jsonObject
            val candidates = root["candidates"]?.jsonArray
                ?: throw GeminiException.ParseError("Chybí pole candidates")
            if (candidates.isEmpty()) {
                throw GeminiException.ParseError("Prázdná odpověď od modelu")
            }
            val content = candidates[0].jsonObject["content"]?.jsonObject
                ?: throw GeminiException.ParseError("Chybí obsah odpovědi")
            val parts = content["parts"]?.jsonArray
                ?: throw GeminiException.ParseError("Chybí textová část")

            val textParts = parts.mapNotNull { partEl ->
                val obj = partEl.jsonObject
                val isThought = obj["thought"]?.jsonPrimitive?.booleanOrNull == true
                if (isThought) return@mapNotNull null
                obj["text"]?.jsonPrimitive?.contentOrNull
            }

            val combined = textParts.joinToString("\n").trim()
            if (combined.isEmpty()) {
                throw GeminiException.ParseError("Model nevrátil žádný text")
            }
            return combined
        }

        /**
         * Strips accidental markdown ```json fences and parses MealAnalysisResult safely.
         */
        fun parseMealAnalysisJson(rawText: String): MealAnalysisResult {
            var cleaned = rawText.trim()
            if (cleaned.startsWith("```")) {
                cleaned = cleaned
                    .removePrefix("```json")
                    .removePrefix("```JSON")
                    .removePrefix("```")
                    .trim()
                if (cleaned.endsWith("```")) {
                    cleaned = cleaned.removeSuffix("```").trim()
                }
            }
            val firstBrace = cleaned.indexOf('{')
            val lastBrace = cleaned.lastIndexOf('}')
            if (firstBrace >= 0 && lastBrace > firstBrace) {
                cleaned = cleaned.substring(firstBrace, lastBrace + 1)
            }

            val parsed = try {
                json.decodeFromString(MealAnalysisResult.serializer(), cleaned)
            } catch (e: Exception) {
                throw GeminiException.ParseError(e.message ?: "Neplatný JSON")
            }

            val normalizedRisk = when (parsed.riskLevel.uppercase().trim()) {
                "INTERACTION" -> "INTERACTION"
                "HIGH" -> "HIGH"
                "MEDIUM" -> "MEDIUM"
                else -> "LOW"
            }
            val safeTotal = if (parsed.totalVitaminKMcg >= 0) parsed.totalVitaminKMcg else 0.0
            return parsed.copy(
                mealName = parsed.mealName.trim().ifEmpty { "Odhadnuté jídlo" },
                totalVitaminKMcg = safeTotal,
                riskLevel = normalizedRisk
            )
        }

        fun buildRequestBodyJson(
            modelId: String,
            systemPrompt: String,
            userParts: JsonArray,
            jsonMode: Boolean,
            includeThinkingConfig: Boolean
        ): String {
            val payload = buildJsonObject {
                putJsonObject("systemInstruction") {
                    putJsonArray("parts") {
                        add(buildJsonObject { put("text", systemPrompt) })
                    }
                }
                putJsonArray("contents") {
                    add(
                        buildJsonObject {
                            put("role", "user")
                            put("parts", userParts)
                        }
                    )
                }
                putJsonObject("generationConfig") {
                    put("maxOutputTokens", 8192)
                    if (jsonMode) {
                        put("responseMimeType", "application/json")
                    }
                    if (includeThinkingConfig && GeminiModels.supportsThinkingLevelLow(modelId)) {
                        putJsonObject("thinkingConfig") {
                            put("thinkingLevel", "LOW")
                        }
                    }
                }
            }
            return payload.toString()
        }
    }

    suspend fun analyzeMealPhoto(
        apiKey: String,
        preferredModel: String,
        imageJpegBytes: ByteArray,
        extraDescription: String = ""
    ): Result<Pair<MealAnalysisResult, String>> = withContext(Dispatchers.IO) {
        val promptText = buildString {
            append("Prohlédni si prosím tuto fotku jídla a odhadni suroviny, gramáž a množství vitamínu K (µg). ")
            append("Zkontroluj také případné interakce s warfarinem (grapefruit, brusinky, třezalka, zelený čaj, alkohol, velké dávky bylinek).")
            if (extraDescription.isNotBlank()) {
                append("\nPoznámka od uživatelky: ").append(extraDescription.trim())
            }
        }
        val base64 = Base64.encodeToString(imageJpegBytes, Base64.NO_WRAP)
        val userParts = buildJsonArray {
            add(buildJsonObject { put("text", promptText) })
            add(
                buildJsonObject {
                    putJsonObject("inlineData") {
                        put("mimeType", "image/jpeg")
                        put("data", base64)
                    }
                }
            )
        }
        executeWithFallback(
            apiKey = apiKey,
            preferredModel = preferredModel,
            systemPrompt = MEAL_SYSTEM_PROMPT,
            userParts = userParts,
            jsonMode = true
        ).mapCatching { (rawText, usedModel) ->
            parseMealAnalysisJson(rawText) to usedModel
        }
    }

    suspend fun analyzeMealText(
        apiKey: String,
        preferredModel: String,
        description: String
    ): Result<Pair<MealAnalysisResult, String>> = withContext(Dispatchers.IO) {
        val promptText = "Uživatelka snědla nebo se chystá sníst: \"${description.trim()}\". " +
            "Odhadni prosím suroviny, gramáž, vitamín K (µg) a případné interakce s warfarinem."
        val userParts = buildJsonArray {
            add(buildJsonObject { put("text", promptText) })
        }
        executeWithFallback(
            apiKey = apiKey,
            preferredModel = preferredModel,
            systemPrompt = MEAL_SYSTEM_PROMPT,
            userParts = userParts,
            jsonMode = true
        ).mapCatching { (rawText, usedModel) ->
            parseMealAnalysisJson(rawText) to usedModel
        }
    }

    suspend fun askCoach(
        apiKey: String,
        preferredModel: String,
        contextSummary: String,
        recentHistory: List<Pair<Boolean, String>>,
        userQuestion: String
    ): Result<Pair<String, String>> = withContext(Dispatchers.IO) {
        val historyBlock = if (recentHistory.isNotEmpty()) {
            recentHistory.takeLast(6).joinToString("\n") { (fromUser, text) ->
                val who = if (fromUser) "Maminka" else "AI Kouč"
                "$who: $text"
            }
        } else {
            ""
        }

        val combinedPrompt = buildString {
            append("=== AKTUÁLNÍ KONTEXT PACIENTKY ===\n")
            append(contextSummary)
            if (historyBlock.isNotBlank()) {
                append("\n\n=== PŘEDCHOZÍ ZPRÁVY ===\n")
                append(historyBlock)
            }
            append("\n\n=== NOVÝ DOTAZ ===\n")
            append(userQuestion.trim())
        }

        val userParts = buildJsonArray {
            add(buildJsonObject { put("text", combinedPrompt) })
        }
        executeWithFallback(
            apiKey = apiKey,
            preferredModel = preferredModel,
            systemPrompt = COACH_SYSTEM_PROMPT,
            userParts = userParts,
            jsonMode = false
        )
    }

    suspend fun testConnection(
        apiKey: String,
        preferredModel: String
    ): Result<String> = withContext(Dispatchers.IO) {
        val userParts = buildJsonArray {
            add(buildJsonObject { put("text", "Odpověz jedinou krátkou českou větou: Spojení funguje.") })
        }
        executeWithFallback(
            apiKey = apiKey,
            preferredModel = preferredModel,
            systemPrompt = "Jsi stručný asistent.",
            userParts = userParts,
            jsonMode = false
        ).map { (text, usedModel) ->
            "OK ($usedModel): $text"
        }
    }

    private fun executeWithFallback(
        apiKey: String,
        preferredModel: String,
        systemPrompt: String,
        userParts: JsonArray,
        jsonMode: Boolean
    ): Result<Pair<String, String>> {
        val cleanKey = apiKey.trim()
        if (cleanKey.isEmpty()) {
            return Result.failure(GeminiException.MissingApiKey())
        }

        val candidates = GeminiModels.buildCandidateModels(preferredModel)
        var lastError: Throwable? = null

        for (modelId in candidates) {
            var includeThinking = GeminiModels.supportsThinkingLevelLow(modelId)
            var retriedWithoutThinking = false

            while (true) {
                val bodyJson = buildRequestBodyJson(
                    modelId = modelId,
                    systemPrompt = systemPrompt,
                    userParts = userParts,
                    jsonMode = jsonMode,
                    includeThinkingConfig = includeThinking
                )
                val request = Request.Builder()
                    .url("$BASE_URL/$modelId:generateContent")
                    .addHeader("x-goog-api-key", cleanKey)
                    .addHeader("Content-Type", "application/json")
                    .post(bodyJson.toRequestBody(JSON_MEDIA_TYPE))
                    .build()

                try {
                    val outcome: String = httpClient.newCall(request).execute().use { response ->
                        val responseBody = response.body?.string().orEmpty()
                        if (response.isSuccessful) {
                            val text = extractTextFromResponse(responseBody)
                            return Result.success(text to modelId)
                        }

                        val code = response.code
                        val apiMessage = extractApiErrorMessage(responseBody)

                        // Retry once without thinkingConfig if model complains about thinking parameter
                        if (code == 400 && !retriedWithoutThinking && includeThinking &&
                            apiMessage.lowercase().contains("thinking")
                        ) {
                            "RETRY_NO_THINKING"
                        } else if (code == 401 || (code == 400 && apiMessage.lowercase().contains("api key"))) {
                            return Result.failure(
                                GeminiException.ApiError(
                                    code,
                                    "Neplatný API klíč Google AI Studio. Zkontrolujte ho prosím v Nastavení."
                                )
                            )
                        } else if (code == 403) {
                            return Result.failure(
                                GeminiException.ApiError(
                                    code,
                                    "API klíč nemá oprávnění nebo byl zablokován ($apiMessage)."
                                )
                            )
                        } else if (code == 429 || code == 503 || code == 404 || code == 500) {
                            lastError = GeminiException.ApiError(code, friendlyHttpError(code, modelId, apiMessage))
                            "FALLBACK_NEXT_MODEL"
                        } else {
                            return Result.failure(
                                GeminiException.ApiError(code, friendlyHttpError(code, modelId, apiMessage))
                            )
                        }
                    }

                    if (outcome == "RETRY_NO_THINKING") {
                        includeThinking = false
                        retriedWithoutThinking = true
                        continue
                    } else if (outcome == "FALLBACK_NEXT_MODEL") {
                        break
                    }
                } catch (e: IOException) {
                    return Result.failure(GeminiException.NetworkError(e.localizedMessage ?: "chyba sítě"))
                } catch (e: GeminiException) {
                    lastError = e
                    break
                } catch (e: Exception) {
                    return Result.failure(GeminiException.NetworkError(e.localizedMessage ?: "neočekávaná chyba"))
                }
            }
        }

        return Result.failure(
            lastError ?: GeminiException.ApiError(500, "Nepodařilo se získat odpověď od žádného AI modelu.")
        )
    }

    private fun extractApiErrorMessage(body: String): String {
        return try {
            val obj = json.parseToJsonElement(body).jsonObject
            obj["error"]?.jsonObject?.get("message")?.jsonPrimitive?.contentOrNull
                ?: body.take(200)
        } catch (_: Exception) {
            body.take(200)
        }
    }

    private fun friendlyHttpError(code: Int, modelId: String, detail: String): String {
        return when (code) {
            429 -> "Dočasně byl překročen bezplatný limit AI ($modelId). Zkuste to prosím za minutku."
            503 -> "Služba AI ($modelId) je momentálně vytížená. Zkuste to prosím za chvilku."
            404 -> "Model $modelId není pro tento klíč dostupný."
            else -> "Chyba AI ($code): $detail"
        }
    }
}
