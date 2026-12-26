package cz.mommywarfarin.app

import cz.mommywarfarin.app.data.ai.GeminiClient
import cz.mommywarfarin.app.data.ai.GeminiModels
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GeminiParsingTest {

    @Test
    fun extractTextFromResponse_skipsThoughtParts() {
        val sampleResponse = """
        {
          "candidates": [
            {
              "content": {
                "parts": [
                  {"thought": true, "text": "Internal reasoning that should be skipped"},
                  {"text": "{\"mealName\":\"Polévka\",\"totalVitaminKMcg\":12.5,\"riskLevel\":\"LOW\"}"}
                ]
              }
            }
          ]
        }
        """.trimIndent()

        val extracted = GeminiClient.extractTextFromResponse(sampleResponse)
        assertFalse(extracted.contains("Internal reasoning"))
        val meal = GeminiClient.parseMealAnalysisJson(extracted)
        assertEquals("Polévka", meal.mealName)
        assertEquals(12.5, meal.totalVitaminKMcg, 0.01)
        assertEquals("LOW", meal.riskLevel)
    }

    @Test
    fun parseMealAnalysisJson_stripsMarkdownCodeFences() {
        val fenced = """
        ```json
        {
          "mealName": "Dušený špenát s vejcem",
          "totalVitaminKMcg": 380,
          "riskLevel": "high",
          "ingredients": [
            {"name": "Špenát", "estimatedGrams": 120, "vitaminKMcg": 379, "note": "Vysoký obsah"}
          ],
          "interactionWarnings": ["Pozor na velkou porci listové zeleniny."],
          "friendlyAdvice": "Příště zkuste menší porci."
        }
        ```
        """.trimIndent()

        val parsed = GeminiClient.parseMealAnalysisJson(fenced)
        assertEquals("Dušený špenát s vejcem", parsed.mealName)
        assertEquals("HIGH", parsed.riskLevel)
        assertEquals(1, parsed.ingredients.size)
        assertEquals(1, parsed.interactionWarnings.size)
    }

    @Test
    fun candidateModels_prioritizesSelectedAndDeduplicates() {
        val candidates = GeminiModels.buildCandidateModels("gemini-4-hydrogen")
        assertEquals("gemini-4-hydrogen", candidates.first())
        assertEquals(candidates.size, candidates.distinct().size)
        assertTrue(candidates.contains("gemini-helium"))
        assertTrue(candidates.contains("gemini-3.5-flash-lite"))
    }

    @Test
    fun requestBody_omitsTemperatureAndIncludesThinkingLevelLowForHelium() {
        val parts = buildJsonArray {
            add(buildJsonObject { put("text", "Ahoj") })
        }
        val heliumBody = GeminiClient.buildRequestBodyJson(
            modelId = "gemini-helium",
            systemPrompt = "Sys",
            userParts = parts,
            jsonMode = true,
            includeThinkingConfig = true
        )
        assertFalse(heliumBody.contains("\"temperature\""))
        assertTrue(heliumBody.contains("\"thinkingLevel\":\"LOW\""))
        assertTrue(heliumBody.contains("\"responseMimeType\":\"application/json\""))

        val liteBody = GeminiClient.buildRequestBodyJson(
            modelId = "gemini-3.5-flash-lite",
            systemPrompt = "Sys",
            userParts = parts,
            jsonMode = false,
            includeThinkingConfig = true
        )
        assertFalse(liteBody.contains("thinkingConfig"))
    }
}
