package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

/**
 * Strictly device-local Room storage for query history, saved clinical Library items,
 * and 7-day offline query cache. Never synced to any server (zero query logging).
 */
@Entity(tableName = "clinical_records")
data class ClinicalRecordEntity(
    @PrimaryKey val id: String,
    val cacheKey: String,
    val queryText: String,
    val modeName: String,
    val specialtyName: String,
    val bottomLinePreview: String,
    val sourceCount: Int,
    val payloadJson: String,
    val searchedAtEpochMs: Long,
    val expiresAtEpochMs: Long,
    val isSaved: Boolean = false
)

@Dao
interface ClinicalRecordDao {
    @Query("SELECT * FROM clinical_records ORDER BY searchedAtEpochMs DESC LIMIT 100")
    fun observeHistory(): Flow<List<ClinicalRecordEntity>>

    @Query("SELECT * FROM clinical_records WHERE isSaved = 1 ORDER BY searchedAtEpochMs DESC")
    fun observeSavedLibrary(): Flow<List<ClinicalRecordEntity>>

    @Query("SELECT * FROM clinical_records WHERE cacheKey = :cacheKey AND expiresAtEpochMs > :nowMs ORDER BY searchedAtEpochMs DESC LIMIT 1")
    suspend fun findValidCache(cacheKey: String, nowMs: Long): ClinicalRecordEntity?

    @Query("SELECT * FROM clinical_records WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ClinicalRecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ClinicalRecordEntity)

    @Query("UPDATE clinical_records SET isSaved = :saved, payloadJson = :updatedJson WHERE id = :id")
    suspend fun updateSaved(id: String, saved: Boolean, updatedJson: String)

    @Query("UPDATE clinical_records SET payloadJson = :updatedJson WHERE id = :id")
    suspend fun updatePayload(id: String, updatedJson: String)

    @Query("DELETE FROM clinical_records WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM clinical_records WHERE isSaved = 0 AND expiresAtEpochMs < :nowMs")
    suspend fun purgeExpiredUnsaved(nowMs: Long)

    @Query("DELETE FROM clinical_records")
    suspend fun clearAll()
}

@Database(entities = [ClinicalRecordEntity::class], version = 1, exportSchema = false)
abstract class EvidenceDatabase : RoomDatabase() {
    abstract fun clinicalRecordDao(): ClinicalRecordDao

    companion object {
        @Volatile
        private var INSTANCE: EvidenceDatabase? = null

        fun getInstance(context: Context): EvidenceDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    EvidenceDatabase::class.java,
                    "evidence_india_local.db"
                ).fallbackToDestructiveMigration(true).build().also { INSTANCE = it }
            }
        }
    }
}
