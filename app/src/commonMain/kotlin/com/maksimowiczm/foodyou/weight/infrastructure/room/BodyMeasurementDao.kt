package com.maksimowiczm.foodyou.weight.infrastructure.room

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface BodyMeasurementDao {
    @Query("SELECT * FROM BodyMeasurementType ORDER BY sortOrder, id")
    fun observeTypes(): Flow<List<BodyMeasurementTypeEntity>>

    @Query("SELECT * FROM BodyMeasurementType ORDER BY sortOrder, id")
    suspend fun types(): List<BodyMeasurementTypeEntity>

    @Query("SELECT * FROM BodyMeasurementEntry ORDER BY dateEpochDay DESC")
    fun observeEntries(): Flow<List<BodyMeasurementEntryEntity>>

    @Insert suspend fun insertType(type: BodyMeasurementTypeEntity): Long

    @Update suspend fun updateTypes(types: List<BodyMeasurementTypeEntity>)

    @Query("DELETE FROM BodyMeasurementType WHERE id = :id") suspend fun deleteType(id: Long)

    @Upsert suspend fun upsertEntry(entry: BodyMeasurementEntryEntity)

    @Query("DELETE FROM BodyMeasurementEntry WHERE typeId = :typeId AND dateEpochDay = :dateEpochDay")
    suspend fun deleteEntry(typeId: Long, dateEpochDay: Long)
}
