package com.networkinspector.pro.data

import androidx.room.*

@Entity(tableName = "sessions")
data class RecordingSession(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startedAt: Long,
    val endedAt: Long?,
    val name: String,
    val paused: Boolean = false
)

@Entity(tableName = "measurements", indices = [Index(value = ["sessionId"]), Index(value = ["timestamp"])] )
data class Measurement(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long?,
    val timestamp: Long,
    val technology: String,
    val networkName: String,
    val cellId: String?,
    val pci: Int?,
    val tacOrLac: String?,
    val channel: Int?,
    val levelDbm: Int?,
    val qualityDb: Int?,
    val latitude: Double?,
    val longitude: Double?
)

@Dao
interface MeasurementDao {
    @Query("SELECT * FROM measurements ORDER BY timestamp DESC") suspend fun getAll(): List<Measurement>
    @Query("SELECT * FROM measurements WHERE sessionId = :sessionId ORDER BY timestamp ASC") suspend fun getBySession(sessionId: Long): List<Measurement>
    @Insert suspend fun insert(item: Measurement): Long
    @Query("DELETE FROM measurements") suspend fun clear()

    @Insert suspend fun insertSession(item: RecordingSession): Long
    @Update suspend fun updateSession(item: RecordingSession)
    @Query("SELECT * FROM sessions ORDER BY startedAt DESC") suspend fun getSessions(): List<RecordingSession>
}

@Database(entities = [Measurement::class, RecordingSession::class], version = 2, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun measurementDao(): MeasurementDao
}
