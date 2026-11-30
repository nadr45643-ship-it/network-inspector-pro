package com.networkinspector.pro.data

import androidx.room.*

@Entity(tableName = "measurements")
data class Measurement(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long,
    val technology: String,
    val networkName: String,
    val cellId: String?,
    val pci: Int?,
    val arfcn: Int?,
    val levelDbm: Int?,
    val quality: String,
    val latitude: Double?,
    val longitude: Double?
)

@Dao
interface MeasurementDao {
    @Query("SELECT * FROM measurements ORDER BY timestamp DESC")
    suspend fun getAll(): List<Measurement>
    @Insert
    suspend fun insert(item: Measurement): Long
    @Query("DELETE FROM measurements")
    suspend fun clear()
}

@Database(entities = [Measurement::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun measurementDao(): MeasurementDao
}
