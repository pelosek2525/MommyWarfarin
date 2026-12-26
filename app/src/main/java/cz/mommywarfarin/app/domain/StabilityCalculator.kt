package cz.mommywarfarin.app.domain

import cz.mommywarfarin.app.data.local.InrRecord
import cz.mommywarfarin.app.data.local.MealEntry
import cz.mommywarfarin.app.data.local.SymptomLog
import cz.mommywarfarin.app.data.local.UserSettings
import cz.mommywarfarin.app.data.local.WarfarinLog
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

enum class VitKStatus(val label: String) {
    LOW("Nízký příjem"),
    STABLE("V ideálním pásmu"),
    ELEVATED("Trochu vyšší"),
    HIGH("Vysoký příjem")
}

data class DailyVitKEvaluation(
    val totalMcg: Double,
    val status: VitKStatus,
    val label: String,
    val explanation: String
)

data class PeriodStats(
    val averageMcg: Double,
    val stabilityScore: Int, // 0..100
    val daysInBand: Int,
    val trackedDays: Int,
    val warfarinAdherencePct: Int,
    val takenCount: Int,
    val expectedDays: Int,
    val insight: String
)

object StabilityCalculator {

    private val czDateFormatter = DateTimeFormatter.ofPattern("d. M. yyyy", Locale("cs", "CZ"))
    private val czDayMonthFormatter = DateTimeFormatter.ofPattern("d. M.", Locale("cs", "CZ"))

    fun formatDateCz(epochDay: Long): String = LocalDate.ofEpochDay(epochDay).format(czDateFormatter)

    fun formatShortDateCz(epochDay: Long): String = LocalDate.ofEpochDay(epochDay).format(czDayMonthFormatter)

    fun formatMg(mg: Double): String {
        return if (mg % 1.0 == 0.0) {
            "${mg.toInt()} mg"
        } else {
            val formatted = String.format(Locale("cs", "CZ"), "%.2f", mg).trimEnd('0').trimEnd(',')
            "$formatted mg"
        }
    }

    fun formatMcg(mcg: Double): String = "${mcg.roundToInt()} µg"

    fun evaluateDailyVitK(
        totalMcg: Double,
        minTarget: Int,
        maxTarget: Int
    ): DailyVitKEvaluation {
        val safeMin = minTarget.coerceAtLeast(10)
        val safeMax = maxTarget.coerceAtLeast(safeMin + 10)
        return when {
            totalMcg < safeMin -> DailyVitKEvaluation(
                totalMcg = totalMcg,
                status = VitKStatus.LOW,
                label = "Pod běžným pásmem",
                explanation = "Zatím jste snědla méně vitamínu K než obvykle ($safeMin–$safeMax µg). Nevadí, pokud jste ještě neměla hlavní jídlo."
            )
            totalMcg <= safeMax -> DailyVitKEvaluation(
                totalMcg = totalMcg,
                status = VitKStatus.STABLE,
                label = "Výborně a stabilně",
                explanation = "Dnešní příjem je přesně ve Vašem doporučeném pásmu ($safeMin–$safeMax µg). To pomáhá udržet INR v rovnováze."
            )
            totalMcg <= safeMax * 1.4 -> DailyVitKEvaluation(
                totalMcg = totalMcg,
                status = VitKStatus.ELEVATED,
                label = "O něco vyšší příjem",
                explanation = "Dnes je vitamínu K trochu více než obvykle. Další jídla volte spíše lehčí a zapište si to pro případnou kontrolu INR."
            )
            else -> DailyVitKEvaluation(
                totalMcg = totalMcg,
                status = VitKStatus.HIGH,
                label = "Výrazně vyšší příjem",
                explanation = "Dnes jste měla hodně vitamínu K nad běžné pásmo. Nelekejte se, neměňte dávku warfarinu – v dalších dnech se vraťte k běžnému jídelníčku."
            )
        }
    }

    /**
     * Human-friendly Czech helper for splitting standard Warfarin Orion tablets (3 mg blue / 5 mg pink).
     */
    fun formatTabletHelper(doseMg: Double, tabletStrengthMg: Double): String {
        if (doseMg <= 0.0) return "Bez dávky (0 mg)"
        val isBlue = abs(tabletStrengthMg - 3.0) < 0.01
        val strength = if (isBlue) 3.0 else 5.0
        val count = doseMg / strength
        val roundedQuarters = (count * 4.0).roundToInt()
        val exactQuarterMatch = abs(count * 4.0 - roundedQuarters) < 0.06

        val colorOne = if (isBlue) "modrá tableta" else "růžová tableta"
        val colorFew = if (isBlue) "modré tablety" else "růžové tablety"
        val colorGenitive = if (isBlue) "modré tablety" else "růžové tablety"

        if (!exactQuarterMatch) {
            val nice = String.format(Locale("cs", "CZ"), "%.2f", count).trimEnd('0').trimEnd(',')
            return "$nice × ${if (isBlue) "3 mg (modrá)" else "5 mg (růžová)"}"
        }

        val whole = roundedQuarters / 4
        val rem = roundedQuarters % 4
        val fraction = when (rem) {
            1 -> "¼"
            2 -> "½"
            3 -> "¾"
            else -> ""
        }

        return when {
            whole == 0 && rem > 0 -> "$fraction $colorGenitive"
            whole == 1 && rem == 0 -> "1 $colorOne"
            whole in 2..4 && rem == 0 -> "$whole $colorFew"
            whole >= 5 && rem == 0 -> "$whole ${if (isBlue) "modrých tablet" else "růžových tablet"}"
            else -> "$whole$fraction $colorGenitive"
        }
    }

    fun calculatePeriodStats(
        dailyTotals: List<Pair<Long, Double>>,
        warfarinLogs: List<WarfarinLog>,
        expectedDays: Int,
        targetMin: Int,
        targetMax: Int
    ): PeriodStats {
        val safeExpected = expectedDays.coerceAtLeast(1)
        val tracked = dailyTotals.filter { it.second > 0.0 }
        val avg = if (tracked.isEmpty()) 0.0 else tracked.map { it.second }.average()
        val inBand = tracked.count { it.second >= targetMin && it.second <= targetMax }

        // Stability score combines staying inside target band (70%) + low day-to-day spread (30%)
        val stabilityScore = if (tracked.isEmpty()) {
            0
        } else {
            val targetMid = (targetMin + targetMax) / 2.0
            val bandRatio = inBand.toDouble() / tracked.size.toDouble()
            val meanAbsDev = tracked.map { abs(it.second - targetMid) }.average()
            val spreadPenalty = (meanAbsDev / targetMid.coerceAtLeast(1.0)).coerceIn(0.0, 1.0)
            ((bandRatio * 70.0) + ((1.0 - spreadPenalty) * 30.0)).roundToInt().coerceIn(0, 100)
        }

        val takenCount = warfarinLogs.count { it.taken }
        val adherencePct = ((takenCount.toDouble() / safeExpected.toDouble()) * 100.0)
            .roundToInt()
            .coerceIn(0, 100)

        val insight = when {
            tracked.isEmpty() ->
                "Začněte vyfocením nebo zapsáním jídla a brzy zde uvidíte přehled stability."
            stabilityScore >= 80 ->
                "Skvělá práce! Váš příjem vitamínu K je krásně vyrovnaný."
            stabilityScore >= 55 ->
                "Příjem je převážně stabilní. Dejte si jen pozor na větší výkyvy v některých dnech."
            else ->
                "Příjem vitamínu K v tomto období více kolísal. Zkuste jíst zeleninu v pravidelnějších menších porcích."
        }

        return PeriodStats(
            averageMcg = avg,
            stabilityScore = stabilityScore,
            daysInBand = inBand,
            trackedDays = tracked.size,
            warfarinAdherencePct = adherencePct,
            takenCount = takenCount,
            expectedDays = safeExpected,
            insight = insight
        )
    }

    fun buildCoachContext(
        settings: UserSettings,
        todayMeals: List<MealEntry>,
        last7DaysTotals: List<Pair<Long, Double>>,
        warfarinLogs: List<WarfarinLog>,
        latestInr: InrRecord?,
        recentSymptoms: List<SymptomLog>
    ): String {
        val today = LocalDate.now()
        val todayEpoch = today.toEpochDay()
        val todayTotal = todayMeals.sumOf { it.vitaminKMcg }
        val todayDose = settings.doseForDate(today)
        val todayWarfarin = warfarinLogs.firstOrNull { it.dateEpochDay == todayEpoch }

        return buildString {
            appendLine("Pacientka: ${settings.patientName} (${settings.valveType})")
            appendLine("Cílové pásmo INR: ${settings.targetInrMin}–${settings.targetInrMax}")
            appendLine("Cílové denní pásmo vitamínu K: ${settings.targetVitKMinMcg}–${settings.targetVitKMaxMcg} µg")
            appendLine("Dnešní dávka warfarinu: ${formatMg(todayDose)} (${formatTabletHelper(todayDose, settings.tabletStrengthMg)})")
            appendLine("Vzala dnes warfarin: ${if (todayWarfarin?.taken == true) "ANO" else "zatím ne / nezapsáno"}")
            if (latestInr != null) {
                appendLine("Poslední INR: ${latestInr.value} dne ${formatDateCz(latestInr.dateEpochDay)}")
            } else {
                appendLine("Poslední INR: zatím nezapsáno")
            }
            if (settings.nextInrEpochDay != null) {
                appendLine("Příští kontrola INR: ${formatDateCz(settings.nextInrEpochDay)}")
            }
            appendLine("Dnešní celkový vitamín K: ${formatMcg(todayTotal)}")
            if (todayMeals.isNotEmpty()) {
                appendLine("Dnešní jídla:")
                todayMeals.forEach { meal ->
                    appendLine("  - ${meal.mealType}: ${meal.name} (~${formatMcg(meal.vitaminKMcg)}, riziko: ${meal.riskLevel})")
                }
            }
            val loggedDays = last7DaysTotals.filter { it.second > 0.0 }
            if (loggedDays.isNotEmpty()) {
                val avg7 = loggedDays.map { it.second }.average()
                appendLine("Průměr vitamínu K za posledních 7 dní (${loggedDays.size} dní se záznamem): ${formatMcg(avg7)}")
            }
            if (recentSymptoms.isNotEmpty()) {
                appendLine("Nedávné zaznamenané příznaky:")
                recentSymptoms.take(5).forEach { s ->
                    appendLine("  - ${formatShortDateCz(s.dateEpochDay)}: ${s.symptomType} (${s.severity}) ${s.note}")
                }
            }
        }.trim()
    }
}
