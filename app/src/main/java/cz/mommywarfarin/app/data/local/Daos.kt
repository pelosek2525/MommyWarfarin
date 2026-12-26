package cz.mommywarfarin.app.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface MealDao {
    @Query("SELECT * FROM meals WHERE dateEpochDay = :epochDay ORDER BY timestampMillis DESC")
    fun observeMealsForDay(epochDay: Long): Flow<List<MealEntry>>

    @Query("SELECT * FROM meals WHERE dateEpochDay BETWEEN :fromDay AND :toDay ORDER BY dateEpochDay ASC, timestampMillis ASC")
    fun observeMealsInRange(fromDay: Long, toDay: Long): Flow<List<MealEntry>>

    @Query("SELECT * FROM meals WHERE dateEpochDay BETWEEN :fromDay AND :toDay ORDER BY dateEpochDay ASC, timestampMillis ASC")
    suspend fun getMealsInRange(fromDay: Long, toDay: Long): List<MealEntry>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(meal: MealEntry): Long

    @Delete
    suspend fun delete(meal: MealEntry)
}

@Dao
interface WarfarinDao {
    @Query("SELECT * FROM warfarin_logs WHERE dateEpochDay = :epochDay")
    fun observeForDay(epochDay: Long): Flow<WarfarinLog?>

    @Query("SELECT * FROM warfarin_logs WHERE dateEpochDay = :epochDay")
    suspend fun getForDay(epochDay: Long): WarfarinLog?

    @Query("SELECT * FROM warfarin_logs WHERE dateEpochDay BETWEEN :fromDay AND :toDay ORDER BY dateEpochDay ASC")
    fun observeInRange(fromDay: Long, toDay: Long): Flow<List<WarfarinLog>>

    @Query("SELECT * FROM warfarin_logs WHERE dateEpochDay BETWEEN :fromDay AND :toDay ORDER BY dateEpochDay ASC")
    suspend fun getInRange(fromDay: Long, toDay: Long): List<WarfarinLog>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(log: WarfarinLog)
}

@Dao
interface InrDao {
    @Query("SELECT * FROM inr_records ORDER BY dateEpochDay DESC, id DESC")
    fun observeAll(): Flow<List<InrRecord>>

    @Query("SELECT * FROM inr_records ORDER BY dateEpochDay DESC, id DESC LIMIT 1")
    suspend fun getLatest(): InrRecord?

    @Query("SELECT * FROM inr_records ORDER BY dateEpochDay DESC, id DESC LIMIT :limit")
    suspend fun getRecent(limit: Int): List<InrRecord>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(record: InrRecord): Long

    @Delete
    suspend fun delete(record: InrRecord)
}

@Dao
interface SymptomDao {
    @Query("SELECT * FROM symptom_logs ORDER BY timestampMillis DESC")
    fun observeAll(): Flow<List<SymptomLog>>

    @Query("SELECT * FROM symptom_logs WHERE dateEpochDay BETWEEN :fromDay AND :toDay ORDER BY timestampMillis DESC")
    suspend fun getInRange(fromDay: Long, toDay: Long): List<SymptomLog>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(log: SymptomLog): Long

    @Delete
    suspend fun delete(log: SymptomLog)
}

@Dao
interface CoachDao {
    @Query("SELECT * FROM coach_messages ORDER BY timestampMillis ASC, id ASC")
    fun observeMessages(): Flow<List<CoachMessage>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(message: CoachMessage): Long

    @Query("DELETE FROM coach_messages")
    suspend fun clearAll()
}
