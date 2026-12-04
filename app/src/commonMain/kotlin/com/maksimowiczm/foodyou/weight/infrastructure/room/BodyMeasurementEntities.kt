package com.maksimowiczm.foodyou.weight.infrastructure.room

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey

@Entity(tableName = "BodyMeasurementType")
data class BodyMeasurementTypeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val unit: String,
    val sortOrder: Int,
    val createdEpochSeconds: Long,
)

@Entity(
    tableName = "BodyMeasurementEntry",
    primaryKeys = ["typeId", "dateEpochDay"],
    foreignKeys =
        [
            ForeignKey(
                entity = BodyMeasurementTypeEntity::class,
                parentColumns = ["id"],
                childColumns = ["typeId"],
                onDelete = ForeignKey.CASCADE,
            )
        ],
)
data class BodyMeasurementEntryEntity(
    val typeId: Long,
    val dateEpochDay: Long,
    val value: Double,
    val measuredEpochSeconds: Long,
)
