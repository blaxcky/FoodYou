package com.maksimowiczm.foodyou.app.infrastructure.room

import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.immediateTransaction
import androidx.room.migration.Migration
import androidx.room.useWriterConnection
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL
import com.maksimowiczm.foodyou.app.infrastructure.room.migration.FoodSearchFtsCyrillicMigration
import com.maksimowiczm.foodyou.app.infrastructure.room.migration.FoodSearchFtsMigration
import com.maksimowiczm.foodyou.app.infrastructure.room.migration.LegacyMigrations
import com.maksimowiczm.foodyou.app.infrastructure.room.migration.ActivityMigration
import com.maksimowiczm.foodyou.training.*
import com.maksimowiczm.foodyou.workout.infrastructure.WorkoutDao
import com.maksimowiczm.foodyou.workout.infrastructure.WorkoutEntryEntity
import com.maksimowiczm.foodyou.workout.infrastructure.WorkoutExerciseEntity
import com.maksimowiczm.foodyou.workout.infrastructure.WorkoutMilestoneEntity
import com.maksimowiczm.foodyou.activity.ActivityDatabase
import com.maksimowiczm.foodyou.activity.infrastructure.room.DailyStepSummaryEntity
import com.maksimowiczm.foodyou.activity.infrastructure.room.ManualActivityEntryEntity
import com.maksimowiczm.foodyou.activity.infrastructure.room.StepExclusionPeriodEntity
import com.maksimowiczm.foodyou.app.infrastructure.room.migration.deleteUsedFoodEvent
import com.maksimowiczm.foodyou.app.infrastructure.room.migration.fixMeasurementSuggestions
import com.maksimowiczm.foodyou.app.infrastructure.room.migration.foodYou3Migration
import com.maksimowiczm.foodyou.app.infrastructure.room.migration.unlinkDiaryMigration
import com.maksimowiczm.foodyou.common.domain.database.TransactionProvider
import com.maksimowiczm.foodyou.common.domain.database.TransactionScope as DomainTransactionScope
import com.maksimowiczm.foodyou.common.infrastructure.room.FoodSourceTypeConverter
import com.maksimowiczm.foodyou.common.infrastructure.room.FoodSourceTypeSQLConstants
import com.maksimowiczm.foodyou.common.infrastructure.room.MeasurementTypeConverter
import com.maksimowiczm.foodyou.common.infrastructure.room.RoomTransactionScope
import com.maksimowiczm.foodyou.food.infrastructure.fddb.decodeFddbHtmlEntities
import com.maksimowiczm.foodyou.food.infrastructure.room.FoodDatabase
import com.maksimowiczm.foodyou.food.infrastructure.room.FoodEventEntity
import com.maksimowiczm.foodyou.food.infrastructure.room.FddbDiarySyncEntryEntity
import com.maksimowiczm.foodyou.food.infrastructure.room.FddbImportQueueItemEntity
import com.maksimowiczm.foodyou.food.infrastructure.room.FddbProductSyncStatusEntity
import com.maksimowiczm.foodyou.food.infrastructure.room.FoodEventTypeConverter
import com.maksimowiczm.foodyou.food.infrastructure.room.LatestMeasurementSuggestion
import com.maksimowiczm.foodyou.food.infrastructure.room.MeasurementSuggestionEntity
import com.maksimowiczm.foodyou.food.infrastructure.room.PendingProductEntity
import com.maksimowiczm.foodyou.food.infrastructure.room.ProductEntity
import com.maksimowiczm.foodyou.food.infrastructure.room.ProductFts
import com.maksimowiczm.foodyou.food.infrastructure.room.ProductPortionEntity
import com.maksimowiczm.foodyou.food.infrastructure.room.ProductPortionOverrideEntity
import com.maksimowiczm.foodyou.food.infrastructure.room.QuickCaptureFoodNameEntity
import com.maksimowiczm.foodyou.food.infrastructure.room.QuickCaptureLogEntryEntity
import com.maksimowiczm.foodyou.food.infrastructure.room.RecipeEntity
import com.maksimowiczm.foodyou.food.infrastructure.room.RecipeFts
import com.maksimowiczm.foodyou.food.infrastructure.room.RecipeIngredientEntity
import com.maksimowiczm.foodyou.food.search.infrastructure.room.FoodSearchDatabase
import com.maksimowiczm.foodyou.food.search.infrastructure.room.OpenFoodFactsPagingKeyEntity
import com.maksimowiczm.foodyou.food.search.infrastructure.room.RecipeAllIngredientsView
import com.maksimowiczm.foodyou.food.search.infrastructure.room.SearchEntry
import com.maksimowiczm.foodyou.food.search.infrastructure.room.USDAPagingKeyEntity
import com.maksimowiczm.foodyou.fooddiary.infrastructure.room.DiaryProductEntity
import com.maksimowiczm.foodyou.fooddiary.infrastructure.room.DiaryRecipeEntity
import com.maksimowiczm.foodyou.fooddiary.infrastructure.room.DiaryRecipeIngredientEntity
import com.maksimowiczm.foodyou.fooddiary.infrastructure.room.FoodDiaryDatabase
import com.maksimowiczm.foodyou.fooddiary.infrastructure.room.InitializeMealsCallback
import com.maksimowiczm.foodyou.fooddiary.infrastructure.room.ManualDiaryEntryEntity
import com.maksimowiczm.foodyou.fooddiary.infrastructure.room.MealEntity
import com.maksimowiczm.foodyou.fooddiary.infrastructure.room.MeasurementEntity
import com.maksimowiczm.foodyou.sponsorship.infrastructure.room.SponsorshipDatabase
import com.maksimowiczm.foodyou.sponsorship.infrastructure.room.SponsorshipEntity
import com.maksimowiczm.foodyou.weight.WeightDatabase
import com.maksimowiczm.foodyou.weight.infrastructure.room.BodyMeasurementEntryEntity
import com.maksimowiczm.foodyou.weight.infrastructure.room.BodyMeasurementTypeEntity
import com.maksimowiczm.foodyou.weight.infrastructure.room.DailyWeightEntryEntity

@Database(
    entities =
        [
            ProductEntity::class,
            RecipeEntity::class,
            RecipeIngredientEntity::class,
            OpenFoodFactsPagingKeyEntity::class,
            USDAPagingKeyEntity::class,
            FoodEventEntity::class,
            SearchEntry::class,
            MealEntity::class,
            MeasurementEntity::class,
            DiaryProductEntity::class,
            DiaryRecipeEntity::class,
            DiaryRecipeIngredientEntity::class,
            SponsorshipEntity::class,
            MeasurementSuggestionEntity::class,
            ManualDiaryEntryEntity::class,
            ManualActivityEntryEntity::class,
            DailyStepSummaryEntity::class,
            StepExclusionPeriodEntity::class,
            PendingProductEntity::class,
            QuickCaptureFoodNameEntity::class,
            QuickCaptureLogEntryEntity::class,
            ProductFts::class,
            RecipeFts::class,
            FddbImportQueueItemEntity::class,
            FddbDiarySyncEntryEntity::class,
            FddbProductSyncStatusEntity::class,
            ProductPortionEntity::class,
            ProductPortionOverrideEntity::class,
            DailyWeightEntryEntity::class,
            ImportedTrainingActivityEntity::class,
            TrainingImportReceiptEntity::class,
            WorkoutExerciseEntity::class,
            WorkoutEntryEntity::class,
            WorkoutMilestoneEntity::class,
            BodyMeasurementTypeEntity::class,
            BodyMeasurementEntryEntity::class,
        ],
    views = [RecipeAllIngredientsView::class, LatestMeasurementSuggestion::class],
    version = FoodYouDatabase.VERSION,
    exportSchema = true,
    autoMigrations =
        [
            /** @see [LegacyMigrations.MIGRATION_1_2] Add rank to MealEntity */
            /** @see [LegacyMigrations.MIGRATION_2_3] 2.0.0 schema change */
            AutoMigration(from = 3, to = 4),
            AutoMigration(from = 4, to = 5),
            AutoMigration(from = 5, to = 6),
            AutoMigration(from = 6, to = 7),
            /**
             * @see [LegacyMigrations.MIGRATION_7_8] Remove unused products from OpenFoodFacts
             *   source
             */
            /** @see [LegacyMigrations.MIGRATION_8_9] Remove OpenFoodFactsPagingKeyEntity */
            AutoMigration(from = 9, to = 10, spec = LegacyMigrations.MIGRATION_9_10::class),
            AutoMigration(from = 10, to = 11),
            /**
             * @see [LegacyMigrations.MIGRATION_11_12] Fix sodium value in ProductEntity. Convert
             *   grams to milligrams.
             */
            AutoMigration(from = 12, to = 13),
            AutoMigration(from = 13, to = 14),
            AutoMigration(from = 14, to = 15),
            AutoMigration(from = 15, to = 16),
            AutoMigration(from = 16, to = 17),
            AutoMigration(from = 17, to = 18),
            /**
             * @see [LegacyMigrations.MIGRATION_18_19] Merge product and recipe measurements into
             *   MeasurementEntity
             */
            AutoMigration(from = 19, to = 20),
            /**
             * @see [LegacyMigrations.MIGRATION_20_21] Add isLiquid column to ProductEntity and
             *   RecipeEntity
             */
            /**
             * @see [LegacyMigrations.MIGRATION_21_22] Add `note` column to ProductEntity and
             *   RecipeEntity
             */
            AutoMigration(from = 23, to = 24), // Add LatestFoodMeasuredEventView
            AutoMigration(from = 24, to = 25), // Add FoodEventEntity onDelete cascade
            AutoMigration(from = 28, to = 29), // Add ManualDiaryEntryEntity
            AutoMigration(from = 29, to = 30), // Add MeasurementSuggestion indices
            /** @see [FoodSearchFtsMigration] Add FTS tables for ProductEntity and RecipeEntity */
            /**
             * @see [FoodSearchFtsCyrillicMigration] Add Cyrillic tokenizer support to FTS tables
             */
        ],
)
@TypeConverters(
    FoodSourceTypeConverter::class,
    MeasurementTypeConverter::class,
    FoodEventTypeConverter::class,
)
abstract class FoodYouDatabase :
    RoomDatabase(),
    TransactionProvider,
    FoodDatabase,
    FoodSearchDatabase,
    FoodDiaryDatabase,
    ActivityDatabase,
    SponsorshipDatabase,
    WeightDatabase {

    override suspend fun <T> withTransaction(block: suspend DomainTransactionScope<T>.() -> T): T =
        useWriterConnection {
            it.immediateTransaction {
                val scope = RoomTransactionScope<T>(this)
                scope.block()
            }
        }

    abstract val trainingImportDao: TrainingImportDao

    abstract val workoutDao: WorkoutDao

    companion object {
        const val VERSION = 59

        private val migrations: List<Migration> =
            listOf(
                LegacyMigrations.MIGRATION_1_2,
                LegacyMigrations.MIGRATION_2_3,
                LegacyMigrations.MIGRATION_7_8,
                LegacyMigrations.MIGRATION_8_9,
                LegacyMigrations.MIGRATION_11_12,
                LegacyMigrations.MIGRATION_18_19,
                LegacyMigrations.MIGRATION_20_21,
                LegacyMigrations.MIGRATION_21_22,
                foodYou3Migration,
                unlinkDiaryMigration,
                deleteUsedFoodEvent,
                fixMeasurementSuggestions,
                FoodSearchFtsMigration,
                FoodSearchFtsCyrillicMigration,
                ActivityMigration,
                PendingProductMigration,
                PendingProductNullableBarcodeMigration,
                PendingProductMultiplePhotosMigration,
                FddbImportQueueMigration,
                FddbDiarySyncEntryMigration,
                ProductPortionMigration,
                DailyWeightEntryMigration,
                FddbPortionServingWeightMigration,
                FddbServingWeightCleanupMigration,
                ProductPortionOverrideMigration,
                FddbProductSyncStatusMigration,
                FoodSnapMigration,
                ProductFavoriteMigration,
                ProductQuickCaptureMigration,
                StepExclusionMigration,
                QuickCaptureMigration,
                WeightMeasurementsMigration,
                QuickCaptureAiMigration,
                TrainingImportMigration,
                QuickCaptureSuggestionFeedbackMigration,
                ProductStandardPortionVisibilityMigration,
                ProductPreferredMealMigration,
                FddbHtmlEntityCleanupMigration,
                WorkoutMigration,
                WorkoutMediaMigration,
                BodyMeasurementMigration,
            )

        fun Builder<FoodYouDatabase>.buildDatabase(
            mealsCallback: InitializeMealsCallback
        ): FoodYouDatabase {
            addMigrations(*migrations.toTypedArray())
            addCallback(mealsCallback)
            return build()
        }
    }
}

internal object ProductStandardPortionVisibilityMigration : Migration(53, 54) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE `Product` ADD COLUMN `isPackagePortionHidden` INTEGER NOT NULL DEFAULT 0")
        connection.execSQL("ALTER TABLE `Product` ADD COLUMN `isServingPortionHidden` INTEGER NOT NULL DEFAULT 0")
    }
}

internal object WeightMeasurementsMigration : Migration(49, 50) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `DailyWeightEntry_new` (
                `id` TEXT NOT NULL PRIMARY KEY,
                `dateEpochDay` INTEGER NOT NULL,
                `measuredEpochSeconds` INTEGER NOT NULL,
                `weightKg` REAL NOT NULL,
                `healthConnectRecordId` TEXT,
                `isFoodYouRecord` INTEGER NOT NULL,
                `sourcePackageName` TEXT,
                `sourceDeviceType` INTEGER,
                `isHidden` INTEGER NOT NULL
            )
            """.trimIndent()
        )
        connection.execSQL(
            """
            INSERT INTO `DailyWeightEntry_new` (
                `id`, `dateEpochDay`, `measuredEpochSeconds`, `weightKg`,
                `healthConnectRecordId`, `isFoodYouRecord`, `sourcePackageName`,
                `sourceDeviceType`, `isHidden`
            )
            SELECT CASE WHEN `isFoodYouRecord` = 1 THEN 'local:' || `dateEpochDay`
                        WHEN `healthConnectRecordId` IS NOT NULL THEN 'hc:' || `healthConnectRecordId`
                        ELSE 'legacy:' || `dateEpochDay` END,
                   `dateEpochDay`, `measuredEpochSeconds`, `weightKg`,
                   `healthConnectRecordId`, `isFoodYouRecord`, NULL, NULL, 0
            FROM `DailyWeightEntry`
            """.trimIndent()
        )
        connection.execSQL("DROP TABLE `DailyWeightEntry`")
        connection.execSQL("ALTER TABLE `DailyWeightEntry_new` RENAME TO `DailyWeightEntry`")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_DailyWeightEntry_dateEpochDay` ON `DailyWeightEntry` (`dateEpochDay`)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_DailyWeightEntry_measuredEpochSeconds` ON `DailyWeightEntry` (`measuredEpochSeconds`)")
    }
}

internal object QuickCaptureMigration : Migration(48, 49) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `QuickCaptureFoodName` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `name` TEXT NOT NULL,
                `normalizedName` TEXT NOT NULL,
                `usageCount` INTEGER NOT NULL,
                `lastUsedAt` INTEGER NOT NULL
            )
            """.trimIndent()
        )
        connection.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_QuickCaptureFoodName_normalizedName` ON `QuickCaptureFoodName` (`normalizedName`)"
        )
        connection.execSQL(
            """
            INSERT INTO `QuickCaptureFoodName` (`name`, `normalizedName`, `usageCount`, `lastUsedAt`)
            SELECT MIN(TRIM(`foodName`)), LOWER(TRIM(`foodName`)), COUNT(*), MAX(`createdAt`)
            FROM `FoodSnapEntry`
            WHERE `foodName` IS NOT NULL AND TRIM(`foodName`) != ''
            GROUP BY LOWER(TRIM(`foodName`))
            """.trimIndent()
        )
        connection.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `QuickCaptureLogEntry` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `foodNameId` INTEGER,
                `foodName` TEXT,
                `weightMode` INTEGER NOT NULL,
                `directWeightInGrams` REAL,
                `beforeWeightInGrams` REAL,
                `afterWeightInGrams` REAL,
                `afterRequired` INTEGER NOT NULL,
                `photoPath` TEXT,
                `createdAt` INTEGER NOT NULL,
                `completedAt` INTEGER,
                FOREIGN KEY(`foodNameId`) REFERENCES `QuickCaptureFoodName`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
            )
            """.trimIndent()
        )
        connection.execSQL(
            """
            INSERT INTO `QuickCaptureLogEntry` (
                `id`, `foodNameId`, `foodName`, `weightMode`, `directWeightInGrams`,
                `beforeWeightInGrams`, `afterWeightInGrams`, `afterRequired`, `photoPath`,
                `createdAt`, `completedAt`
            )
            SELECT f.`id`, n.`id`, f.`foodName`, 0, f.`weightInGrams`, NULL, NULL, 0,
                   f.`photoPath`, f.`createdAt`, NULL
            FROM `FoodSnapEntry` f
            LEFT JOIN `QuickCaptureFoodName` n
                ON n.`normalizedName` = LOWER(TRIM(f.`foodName`))
            """.trimIndent()
        )
        connection.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_QuickCaptureLogEntry_foodNameId` ON `QuickCaptureLogEntry` (`foodNameId`)"
        )
        connection.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_QuickCaptureLogEntry_createdAt` ON `QuickCaptureLogEntry` (`createdAt`)"
        )
        connection.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_QuickCaptureLogEntry_completedAt` ON `QuickCaptureLogEntry` (`completedAt`)"
        )
        connection.execSQL("DROP TABLE `FoodSnapEntry`")
    }
}

internal object ProductQuickCaptureMigration : Migration(46, 47) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE `Product` ADD COLUMN `isQuickCapture` INTEGER NOT NULL DEFAULT 0")
    }
}

internal object StepExclusionMigration : Migration(47, 48) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            """
                CREATE TABLE `DailyStepSummary_new` (
                    `dateEpochDay` INTEGER NOT NULL,
                    `rawSteps` INTEGER NOT NULL,
                    `excludedSteps` INTEGER NOT NULL,
                    `syncedEpochSeconds` INTEGER NOT NULL,
                    PRIMARY KEY(`dateEpochDay`)
                )
            """.trimIndent()
        )
        connection.execSQL(
            """
                INSERT INTO `DailyStepSummary_new` (
                    `dateEpochDay`, `rawSteps`, `excludedSteps`, `syncedEpochSeconds`
                )
                SELECT `dateEpochDay`, `steps`, 0, `syncedEpochSeconds`
                FROM `DailyStepSummary`
            """.trimIndent()
        )
        connection.execSQL("DROP TABLE `DailyStepSummary`")
        connection.execSQL("ALTER TABLE `DailyStepSummary_new` RENAME TO `DailyStepSummary`")
        connection.execSQL(
            """
                CREATE TABLE IF NOT EXISTS `StepExclusionPeriod` (
                    `dateEpochDay` INTEGER NOT NULL,
                    `startMinute` INTEGER NOT NULL,
                    `endMinute` INTEGER NOT NULL,
                    PRIMARY KEY(`dateEpochDay`, `startMinute`, `endMinute`)
                )
            """.trimIndent()
        )
    }
}

internal object ProductFavoriteMigration : Migration(45, 46) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE `Product` ADD COLUMN `isFavorite` INTEGER NOT NULL DEFAULT 0")
    }
}

internal object FoodSnapMigration : Migration(44, 45) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `FoodSnapEntry` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `photoPath` TEXT NOT NULL,
                `createdAt` INTEGER NOT NULL,
                `foodType` INTEGER,
                `foodId` INTEGER,
                `foodName` TEXT,
                `weightInGrams` REAL
            )
            """.trimIndent()
        )
    }
}

internal object FddbProductSyncStatusMigration : Migration(43, 44) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `FddbProductSyncStatus` (
                `productId` INTEGER NOT NULL,
                `lastSyncedAt` INTEGER,
                `lastAttemptAt` INTEGER,
                `lastError` TEXT,
                PRIMARY KEY(`productId`),
                FOREIGN KEY(`productId`) REFERENCES `Product`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """
                .trimIndent()
        )
        connection.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_FddbProductSyncStatus_productId` ON `FddbProductSyncStatus` (`productId`)"
        )
    }
}

internal object ProductPortionOverrideMigration : Migration(42, 43) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("""CREATE TABLE IF NOT EXISTS `ProductPortionOverride` (`productId` INTEGER NOT NULL, `normalizedLabel` TEXT NOT NULL, `label` TEXT NOT NULL, `amount` REAL NOT NULL, `unit` TEXT NOT NULL, `isDeleted` INTEGER NOT NULL, PRIMARY KEY(`productId`, `normalizedLabel`), FOREIGN KEY(`productId`) REFERENCES `Product`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)""")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_ProductPortionOverride_productId` ON `ProductPortionOverride` (`productId`)")
    }
}

internal object FddbServingWeightCleanupMigration : Migration(41, 42) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            """
            UPDATE `Product`
            SET `servingWeight` = NULL
            WHERE `sourceType` = 4
            """
                .trimIndent()
        )
    }
}

internal object FddbPortionServingWeightMigration : Migration(40, 41) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            """
            UPDATE `Product`
            SET `servingWeight` = NULL
            WHERE `sourceType` = 4
                AND `servingWeight` IS NOT NULL
                AND EXISTS (
                    SELECT 1
                    FROM `ProductPortion`
                    WHERE `ProductPortion`.`productId` = `Product`.`id`
                        AND `ProductPortion`.`sourceType` = 4
                        AND `ProductPortion`.`unit` = 'g'
                        AND ABS(`ProductPortion`.`amount` - `Product`.`servingWeight`) < 0.000001
                )
            """
                .trimIndent()
        )
    }
}

internal object DailyWeightEntryMigration : Migration(39, 40) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `DailyWeightEntry` (
                `dateEpochDay` INTEGER NOT NULL,
                `measuredEpochSeconds` INTEGER NOT NULL,
                `weightKg` REAL NOT NULL,
                `healthConnectRecordId` TEXT,
                `isFoodYouRecord` INTEGER NOT NULL,
                PRIMARY KEY(`dateEpochDay`)
            )
            """
                .trimIndent()
        )
        connection.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_DailyWeightEntry_measuredEpochSeconds` ON `DailyWeightEntry` (`measuredEpochSeconds`)"
        )
    }
}

internal object ProductPortionMigration : Migration(38, 39) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `ProductPortion` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `productId` INTEGER NOT NULL,
                `sourceType` INTEGER NOT NULL,
                `label` TEXT NOT NULL,
                `normalizedLabel` TEXT NOT NULL,
                `amount` REAL NOT NULL,
                `unit` TEXT NOT NULL,
                FOREIGN KEY(`productId`) REFERENCES `Product`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """
                .trimIndent()
        )
        connection.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_ProductPortion_productId` ON `ProductPortion` (`productId`)"
        )
        connection.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_ProductPortion_productId_sourceType_normalizedLabel` ON `ProductPortion` (`productId`, `sourceType`, `normalizedLabel`)"
        )
    }
}

internal object FddbDiarySyncEntryMigration : Migration(37, 38) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `FddbDiarySyncEntry` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `fddbEntryId` TEXT NOT NULL,
                `syncedAt` INTEGER NOT NULL
            )
            """
                .trimIndent()
        )
        connection.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_FddbDiarySyncEntry_fddbEntryId` ON `FddbDiarySyncEntry` (`fddbEntryId`)"
        )
    }
}

internal object FddbImportQueueMigration : Migration(36, 37) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `FddbImportQueueItem` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `url` TEXT NOT NULL,
                `createdAt` INTEGER NOT NULL,
                `lastAttemptedAt` INTEGER,
                `lastError` TEXT
            )
            """
                .trimIndent()
        )
        connection.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_FddbImportQueueItem_url` ON `FddbImportQueueItem` (`url`)"
        )
    }
}

private object PendingProductMigration : Migration(33, 34) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `PendingProduct` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `barcode` TEXT,
                `photoPath` TEXT NOT NULL,
                `createdAt` INTEGER NOT NULL,
                `updatedAt` INTEGER
            )
            """
                .trimIndent()
        )
        connection.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_PendingProduct_barcode` ON `PendingProduct` (`barcode`)"
        )
    }
}

private object PendingProductNullableBarcodeMigration : Migration(34, 35) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `PendingProduct_new` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `barcode` TEXT,
                `photoPath` TEXT NOT NULL,
                `createdAt` INTEGER NOT NULL,
                `updatedAt` INTEGER
            )
            """
                .trimIndent()
        )
        connection.execSQL(
            """
            INSERT INTO `PendingProduct_new` (`id`, `barcode`, `photoPath`, `createdAt`, `updatedAt`)
            SELECT `id`, `barcode`, `photoPath`, `createdAt`, `updatedAt`
            FROM `PendingProduct`
            """
                .trimIndent()
        )
        connection.execSQL("DROP TABLE `PendingProduct`")
        connection.execSQL("ALTER TABLE `PendingProduct_new` RENAME TO `PendingProduct`")
        connection.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_PendingProduct_barcode` ON `PendingProduct` (`barcode`)"
        )
    }
}

private object PendingProductMultiplePhotosMigration : Migration(35, 36) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `PendingProduct_new` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `barcode` TEXT,
                `photoPaths` TEXT NOT NULL,
                `createdAt` INTEGER NOT NULL,
                `updatedAt` INTEGER
            )
            """
                .trimIndent()
        )
        connection.execSQL(
            """
            INSERT INTO `PendingProduct_new` (`id`, `barcode`, `photoPaths`, `createdAt`, `updatedAt`)
            SELECT `id`, `barcode`, `photoPath`, `createdAt`, `updatedAt`
            FROM `PendingProduct`
            """
                .trimIndent()
        )
        connection.execSQL("DROP TABLE `PendingProduct`")
        connection.execSQL("ALTER TABLE `PendingProduct_new` RENAME TO `PendingProduct`")
        connection.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_PendingProduct_barcode` ON `PendingProduct` (`barcode`)"
        )
    }
}

internal object QuickCaptureAiMigration : Migration(50, 51) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE QuickCaptureLogEntry ADD COLUMN suggestedWeightInGrams REAL")
        connection.execSQL("ALTER TABLE QuickCaptureLogEntry ADD COLUMN aiAnalysisStatus TEXT")
        connection.execSQL("ALTER TABLE QuickCaptureLogEntry ADD COLUMN aiAnalysisProvider TEXT")
        connection.execSQL("ALTER TABLE QuickCaptureLogEntry ADD COLUMN aiAnalysisModel TEXT")
        connection.execSQL("ALTER TABLE QuickCaptureLogEntry ADD COLUMN aiAnalyzedAt INTEGER")
    }
}

internal object TrainingImportMigration : Migration(51, 52) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("CREATE TABLE IF NOT EXISTS ImportedTrainingActivity (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, firebaseProjectId TEXT NOT NULL, firebaseUid TEXT NOT NULL, importId TEXT NOT NULL, sessionId TEXT NOT NULL, dateEpochDay INTEGER NOT NULL, name TEXT NOT NULL, energyKcal INTEGER NOT NULL)")
        connection.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_ImportedTrainingActivity_firebaseProjectId_firebaseUid_importId ON ImportedTrainingActivity (firebaseProjectId, firebaseUid, importId)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS index_ImportedTrainingActivity_firebaseProjectId_firebaseUid_dateEpochDay ON ImportedTrainingActivity (firebaseProjectId, firebaseUid, dateEpochDay)")
        connection.execSQL("CREATE TABLE IF NOT EXISTS TrainingImportReceipt (firebaseProjectId TEXT NOT NULL, firebaseUid TEXT NOT NULL, sessionId TEXT NOT NULL, canonicalPayload TEXT NOT NULL, importedAtMillis INTEGER NOT NULL, receivedAtMillis INTEGER NOT NULL, PRIMARY KEY(firebaseProjectId, firebaseUid, sessionId))")
    }
}

internal object QuickCaptureSuggestionFeedbackMigration : Migration(52, 53) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            "ALTER TABLE QuickCaptureLogEntry ADD COLUMN aiSuggestionRejected INTEGER NOT NULL DEFAULT 0"
        )
    }
}

internal object ProductPreferredMealMigration : Migration(54, 55) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE `Product` ADD COLUMN `preferredMealId` INTEGER")
    }
}

/**
 * Decodes HTML character references (such as `&#039;`) that older FDDB parsers left in the names
 * of imported products and in the diary snapshots of those products.
 */
internal object FddbHtmlEntityCleanupMigration : Migration(55, 56) {
    override fun migrate(connection: SQLiteConnection) {
        connection.decodeColumns(table = "Product", columns = listOf("name", "brand"))
        connection.decodeColumns(table = "DiaryProduct", columns = listOf("name"))
        // Rebuild the external-content index so that search finds the repaired names.
        connection.execSQL("INSERT INTO `ProductFts`(`ProductFts`) VALUES('rebuild')")
    }

    private fun SQLiteConnection.decodeColumns(table: String, columns: List<String>) {
        val selectColumns = columns.joinToString(", ") { "`$it`" }
        val hasEntity = columns.joinToString(" OR ") { "`$it` LIKE '%&%;%'" }
        val changedRows = mutableListOf<Pair<Long, List<String?>>>()

        prepare(
                "SELECT `id`, $selectColumns FROM `$table` " +
                    "WHERE `sourceType` = ${FoodSourceTypeSQLConstants.FDDB} AND ($hasEntity)"
            )
            .use { statement ->
                while (statement.step()) {
                    val original =
                        columns.indices.map { index ->
                            if (statement.isNull(index + 1)) null else statement.getText(index + 1)
                        }
                    val decoded = original.map { it?.decodeFddbHtmlEntities() }
                    if (decoded != original) {
                        changedRows += statement.getLong(0) to decoded
                    }
                }
            }

        if (changedRows.isEmpty()) return

        val assignments = columns.joinToString(", ") { "`$it` = ?" }
        prepare("UPDATE `$table` SET $assignments WHERE `id` = ?").use { statement ->
            for ((id, values) in changedRows) {
                statement.reset()
                statement.clearBindings()
                values.forEachIndexed { index, value ->
                    if (value == null) statement.bindNull(index + 1)
                    else statement.bindText(index + 1, value)
                }
                statement.bindLong(columns.size + 1, id)
                statement.step()
            }
        }
    }
}

/** Adds the home training module: exercises, logged sets or sessions, and milestones. */
internal object WorkoutMigration : Migration(56, 57) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS `WorkoutExercise` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `kind` TEXT NOT NULL, `measure` TEXT NOT NULL, `usesWeight` INTEGER NOT NULL, `weightOptionsKg` TEXT NOT NULL, `note` TEXT NOT NULL, `kcalMode` TEXT NOT NULL, `kcalValue` REAL NOT NULL, `helpsWith` TEXT NOT NULL, `reminderDays` INTEGER, `cardioConversion` TEXT NOT NULL, `cardioFactor` REAL NOT NULL, `cardioDiscountPercent` REAL NOT NULL, `askDistance` INTEGER NOT NULL, `excludeSteps` INTEGER NOT NULL, `archived` INTEGER NOT NULL, `createdEpochSeconds` INTEGER NOT NULL)"
        )
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS `WorkoutEntry` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `exerciseId` INTEGER NOT NULL, `dateEpochDay` INTEGER NOT NULL, `minuteOfDay` INTEGER NOT NULL, `reps` INTEGER, `seconds` INTEGER, `level` INTEGER, `weightKg` REAL, `durationMinutes` INTEGER, `deviceKcal` REAL, `distanceMeters` INTEGER, `energyKcal` REAL NOT NULL, `feel` TEXT, `createdEpochSeconds` INTEGER NOT NULL, `updatedEpochSeconds` INTEGER NOT NULL, FOREIGN KEY(`exerciseId`) REFERENCES `WorkoutExercise`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )"
        )
        connection.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_WorkoutEntry_dateEpochDay` ON `WorkoutEntry` (`dateEpochDay`)"
        )
        connection.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_WorkoutEntry_exerciseId` ON `WorkoutEntry` (`exerciseId`)"
        )
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS `WorkoutMilestone` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `description` TEXT NOT NULL, `achieved` INTEGER NOT NULL, `sortOrder` INTEGER NOT NULL)"
        )
    }
}

/** Lets every workout exercise carry one demonstration GIF. */
internal object WorkoutMediaMigration : Migration(57, 58) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE `WorkoutExercise` ADD COLUMN `mediaPath` TEXT")
    }
}

/** Adds user-defined body measurements such as waist circumference, one value per type and day. */
internal object BodyMeasurementMigration : Migration(58, 59) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS `BodyMeasurementType` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `unit` TEXT NOT NULL, `sortOrder` INTEGER NOT NULL, `createdEpochSeconds` INTEGER NOT NULL)"
        )
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS `BodyMeasurementEntry` (`typeId` INTEGER NOT NULL, `dateEpochDay` INTEGER NOT NULL, `value` REAL NOT NULL, `measuredEpochSeconds` INTEGER NOT NULL, PRIMARY KEY(`typeId`, `dateEpochDay`), FOREIGN KEY(`typeId`) REFERENCES `BodyMeasurementType`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )"
        )
    }
}
