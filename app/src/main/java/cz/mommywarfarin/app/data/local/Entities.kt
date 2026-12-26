package cz.mommywarfarin.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "meals")
data class MealEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateEpochDay: Long,
    val timestampMillis: Long,
    val name: String,
    val mealType: String, // "Snídaně", "Oběd", "Večeře", "Svačina"
    val vitaminKMcg: Double,
    val riskLevel: String, // "LOW", "MEDIUM", "HIGH", "INTERACTION"
    val ingredientsJson: String = "[]",
    val warnings: String = "",
    val aiNote: String = "",
    val photoPath: String? = null,
    val portionMultiplier: Double = 1.0,
    val source: String = "AI" // "AI", "CATALOG", "MANUAL"
)

@Entity(tableName = "warfarin_logs")
data class WarfarinLog(
    @PrimaryKey val dateEpochDay: Long,
    val prescribedMg: Double,
    val takenMg: Double,
    val taken: Boolean,
    val takenAtMillis: Long? = null,
    val note: String = ""
)

@Entity(tableName = "inr_records")
data class InrRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateEpochDay: Long,
    val value: Double,
    val nextCheckEpochDay: Long? = null,
    val note: String = ""
)

@Entity(tableName = "symptom_logs")
data class SymptomLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateEpochDay: Long,
    val timestampMillis: Long,
    val symptomType: String,
    val severity: String, // "Mírné", "Střední", "Závažné"
    val note: String = ""
)

@Entity(tableName = "coach_messages")
data class CoachMessage(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestampMillis: Long,
    val isFromUser: Boolean,
    val text: String
)
