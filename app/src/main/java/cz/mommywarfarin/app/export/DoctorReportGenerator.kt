package cz.mommywarfarin.app.export

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import cz.mommywarfarin.app.data.local.InrRecord
import cz.mommywarfarin.app.data.local.MealEntry
import cz.mommywarfarin.app.data.local.SymptomLog
import cz.mommywarfarin.app.data.local.UserSettings
import cz.mommywarfarin.app.data.local.WarfarinLog
import cz.mommywarfarin.app.domain.StabilityCalculator
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate

object DoctorReportGenerator {

    fun generateAndSharePdf(
        context: Context,
        settings: UserSettings,
        days: Int,
        meals: List<MealEntry>,
        warfarinLogs: List<WarfarinLog>,
        inrRecords: List<InrRecord>,
        symptoms: List<SymptomLog>
    ) {
        val file = generatePdfFile(context, settings, days, meals, warfarinLogs, inrRecords, symptoms)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Přehled Warfarinu a vitamínu K – ${settings.patientName}")
            putExtra(Intent.EXTRA_TEXT, "Přikládám přehled užívání warfarinu, hodnot INR a vitamínu K za posledních $days dní.")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Poslat zprávu lékaři (PDF)"))
    }

    fun buildTextSummary(
        settings: UserSettings,
        days: Int,
        dailyTotals: List<Pair<Long, Double>>,
        warfarinLogs: List<WarfarinLog>,
        inrRecords: List<InrRecord>
    ): String {
        val stats = StabilityCalculator.calculatePeriodStats(
            dailyTotals = dailyTotals,
            warfarinLogs = warfarinLogs,
            expectedDays = days,
            targetMin = settings.targetVitKMinMcg,
            targetMax = settings.targetVitKMaxMcg
        )
        val latestInr = inrRecords.firstOrNull()
        return buildString {
            appendLine("Přehled – Můj Warfarin (${settings.patientName})")
            appendLine("Období: posledních $days dní (do ${StabilityCalculator.formatDateCz(LocalDate.now().toEpochDay())})")
            appendLine("Diagnóza: ${settings.valveType}")
            appendLine("Cílové INR: ${settings.targetInrMin}–${settings.targetInrMax}")
            if (latestInr != null) {
                appendLine("Poslední INR: ${latestInr.value} (${StabilityCalculator.formatDateCz(latestInr.dateEpochDay)})")
            }
            if (settings.nextInrEpochDay != null) {
                appendLine("Příští kontrola INR: ${StabilityCalculator.formatDateCz(settings.nextInrEpochDay)}")
            }
            appendLine("Užití warfarinu: ${stats.takenCount}/${stats.expectedDays} dní (${stats.warfarinAdherencePct} %)")
            appendLine("Průměrný vitamín K: ${StabilityCalculator.formatMcg(stats.averageMcg)}/den (cíl ${settings.targetVitKMinMcg}–${settings.targetVitKMaxMcg} µg)")
            appendLine("Skóre stability vitamínu K: ${stats.stabilityScore} % (${stats.daysInBand}/${stats.trackedDays} dní v pásmu)")
        }.trim()
    }

    private fun generatePdfFile(
        context: Context,
        settings: UserSettings,
        days: Int,
        meals: List<MealEntry>,
        warfarinLogs: List<WarfarinLog>,
        inrRecords: List<InrRecord>,
        symptoms: List<SymptomLog>
    ): File {
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create() // A4 72dpi
        val page = document.startPage(pageInfo)
        val canvas: Canvas = page.canvas

        val titlePaint = Paint().apply {
            color = Color.parseColor("#146C5E")
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val headingPaint = Paint().apply {
            color = Color.parseColor("#1A1F1E")
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val bodyPaint = Paint().apply {
            color = Color.parseColor("#2A3130")
            textSize = 10.5f
            isAntiAlias = true
        }
        val mutedPaint = Paint().apply {
            color = Color.parseColor("#5C6664")
            textSize = 9.5f
            isAntiAlias = true
        }
        val linePaint = Paint().apply {
            color = Color.parseColor("#D5DDD9")
            strokeWidth = 1f
        }

        var y = 46f
        val left = 40f

        canvas.drawText("Přehled terapie Warfarinem", left, y, titlePaint)
        y += 18f
        canvas.drawText(
            "Pacientka: ${settings.patientName}  |  ${settings.valveType}  |  Vygenerováno: ${StabilityCalculator.formatDateCz(LocalDate.now().toEpochDay())}",
            left,
            y,
            mutedPaint
        )
        y += 10f
        canvas.drawLine(left, y, 555f, y, linePaint)
        y += 22f

        val todayEpoch = LocalDate.now().toEpochDay()
        val fromEpoch = todayEpoch - (days - 1)
        val totalsByDay = meals.groupBy { it.dateEpochDay }.mapValues { (_, list) -> list.sumOf { it.vitaminKMcg } }
        val dailyList = (fromEpoch..todayEpoch).map { day -> day to (totalsByDay[day] ?: 0.0) }
        val stats = StabilityCalculator.calculatePeriodStats(
            dailyTotals = dailyList,
            warfarinLogs = warfarinLogs,
            expectedDays = days,
            targetMin = settings.targetVitKMinMcg,
            targetMax = settings.targetVitKMaxMcg
        )

        canvas.drawText("Souhrn za posledních $days dní", left, y, headingPaint)
        y += 17f
        canvas.drawText("• Cílové INR: ${settings.targetInrMin} – ${settings.targetInrMax}", left + 8f, y, bodyPaint); y += 15f
        canvas.drawText("• Cílový denní vitamín K: ${settings.targetVitKMinMcg} – ${settings.targetVitKMaxMcg} µg", left + 8f, y, bodyPaint); y += 15f
        canvas.drawText("• Průměrný příjem vitamínu K: ${StabilityCalculator.formatMcg(stats.averageMcg)}/den (stabilita: ${stats.stabilityScore} %, v pásmu ${stats.daysInBand}/${stats.trackedDays} dní)", left + 8f, y, bodyPaint); y += 15f
        canvas.drawText("• Užití warfarinu: ${stats.takenCount}/${stats.expectedDays} dní (${stats.warfarinAdherencePct} %)", left + 8f, y, bodyPaint); y += 15f
        val doseToday = settings.doseForDate(LocalDate.now())
        canvas.drawText("• Aktuální denní dávka (dnes): ${StabilityCalculator.formatMg(doseToday)} (${StabilityCalculator.formatTabletHelper(doseToday, settings.tabletStrengthMg)})", left + 8f, y, bodyPaint); y += 22f

        // INR history
        canvas.drawText("Poslední hodnoty INR", left, y, headingPaint); y += 16f
        if (inrRecords.isEmpty()) {
            canvas.drawText("Zatím nebyly zaznamenány žádné hodnoty INR.", left + 8f, y, mutedPaint); y += 18f
        } else {
            inrRecords.take(8).forEach { record ->
                val notePart = if (record.note.isNotBlank()) "  (${record.note})" else ""
                canvas.drawText(
                    "• ${StabilityCalculator.formatDateCz(record.dateEpochDay)} — INR ${record.value}$notePart",
                    left + 8f,
                    y,
                    bodyPaint
                )
                y += 14f
            }
            y += 8f
        }

        // Daily table (last 14 rows max to fit cleanly on 1 page)
        canvas.drawText("Denní přehled (posledních až 14 dní)", left, y, headingPaint); y += 16f
        val recentDays = dailyList.takeLast(14).reversed()
        canvas.drawText("Datum", left + 4f, y, headingPaint)
        canvas.drawText("Vitamín K", left + 130f, y, headingPaint)
        canvas.drawText("Warfarin", left + 250f, y, headingPaint)
        canvas.drawText("Stav", left + 390f, y, headingPaint)
        y += 6f
        canvas.drawLine(left, y, 555f, y, linePaint)
        y += 14f

        recentDays.forEach { (epochDay, vitK) ->
            val wLog = warfarinLogs.firstOrNull { it.dateEpochDay == epochDay }
            val wText = if (wLog?.taken == true) "Vzato (${StabilityCalculator.formatMg(wLog.takenMg)})" else "Nezapsáno"
            val status = if (vitK <= 0.0) "Bez záznamu" else StabilityCalculator.evaluateDailyVitK(
                vitK, settings.targetVitKMinMcg, settings.targetVitKMaxMcg
            ).label
            canvas.drawText(StabilityCalculator.formatDateCz(epochDay), left + 4f, y, bodyPaint)
            canvas.drawText(StabilityCalculator.formatMcg(vitK), left + 130f, y, bodyPaint)
            canvas.drawText(wText, left + 250f, y, bodyPaint)
            canvas.drawText(status, left + 390f, y, bodyPaint)
            y += 15f
        }

        if (symptoms.isNotEmpty() && y < 740f) {
            y += 12f
            canvas.drawText("Zaznamenané příznaky", left, y, headingPaint); y += 15f
            symptoms.take(5).forEach { s ->
                if (y < 790f) {
                    canvas.drawText(
                        "• ${StabilityCalculator.formatDateCz(s.dateEpochDay)}: ${s.symptomType} (${s.severity}) ${s.note}",
                        left + 8f,
                        y,
                        bodyPaint
                    )
                    y += 14f
                }
            }
        }

        canvas.drawLine(left, 804f, 555f, 804f, linePaint)
        canvas.drawText(
            "Aplikace Můj Warfarin – hodnoty vitamínu K jsou orientační odhady a nenahrazují krevní test INR ani rozhodnutí lékaře.",
            left,
            820f,
            mutedPaint
        )

        document.finishPage(page)

        val reportsDir = File(context.filesDir, "reports").apply { mkdirs() }
        val file = File(reportsDir, "warfarin_prehled.pdf")
        FileOutputStream(file).use { out ->
            document.writeTo(out)
        }
        document.close()
        return file
    }
}
