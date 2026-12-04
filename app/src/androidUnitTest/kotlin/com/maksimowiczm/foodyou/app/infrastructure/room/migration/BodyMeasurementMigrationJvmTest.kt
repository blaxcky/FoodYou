package com.maksimowiczm.foodyou.app.infrastructure.room.migration

import android.app.Application
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.sqlite.execSQL
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.maksimowiczm.foodyou.app.infrastructure.room.BodyMeasurementMigration
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], application = Application::class)
class BodyMeasurementMigrationJvmTest {
    private val tables = listOf("BodyMeasurementType", "BodyMeasurementEntry")

    @Test
    fun migratedTablesMatchExportedSchema() {
        val schema =
            Json.parseToJsonElement(
                    File("schemas/com.maksimowiczm.foodyou.app.infrastructure.room.FoodYouDatabase/59.json")
                        .readText()
                )
                .jsonObject
                .getValue("database")
                .jsonObject
        val entities = schema.getValue("entities").jsonArray.map { it.jsonObject }
        val driver = AndroidSQLiteDriver()
        driver.open(":memory:").use { migrated ->
            driver.open(":memory:").use { expected ->
                BodyMeasurementMigration.migrate(migrated)
                tables.forEach { table ->
                    val entity = entities.single { it.getValue("tableName").jsonPrimitive.content == table }
                    expected.execSQL(
                        entity.getValue("createSql").jsonPrimitive.content.replace("\${TABLE_NAME}", table)
                    )
                    assertEquals(expected.rows("PRAGMA table_info(`$table`)"), migrated.rows("PRAGMA table_info(`$table`)"))
                    assertEquals(
                        expected.rows("PRAGMA foreign_key_list(`$table`)"),
                        migrated.rows("PRAGMA foreign_key_list(`$table`)"),
                    )
                    assertEquals(expected.rows("PRAGMA index_list(`$table`)"), migrated.rows("PRAGMA index_list(`$table`)"))
                }
            }
        }
    }

    @Test
    fun oneValuePerDayAndDeletingTypeRemovesItsValues() {
        AndroidSQLiteDriver().open(":memory:").use { connection ->
            connection.execSQL("PRAGMA foreign_keys = ON")
            BodyMeasurementMigration.migrate(connection)
            connection.execSQL("INSERT INTO `BodyMeasurementType` VALUES (1, 'Bauchumfang', 'cm', 0, 0)")
            connection.execSQL("INSERT INTO `BodyMeasurementType` VALUES (2, 'Brustumfang', 'cm', 1, 0)")
            connection.execSQL("INSERT INTO `BodyMeasurementEntry` VALUES (1, 100, 92.9, 10)")
            connection.execSQL("INSERT OR REPLACE INTO `BodyMeasurementEntry` VALUES (1, 100, 92.5, 20)")
            connection.execSQL("INSERT INTO `BodyMeasurementEntry` VALUES (2, 100, 104.0, 10)")

            assertEquals(listOf(listOf("1", "100", "92.5", "20"), listOf("2", "100", "104", "10")), connection.rows("SELECT * FROM `BodyMeasurementEntry` ORDER BY `typeId`"))

            connection.execSQL("DELETE FROM `BodyMeasurementType` WHERE `id` = 1")

            connection.prepare("SELECT `typeId` FROM `BodyMeasurementEntry`").use { statement ->
                assertTrue(statement.step())
                assertEquals(2L, statement.getLong(0))
                assertFalse(statement.step())
            }
        }
    }

    private fun SQLiteConnection.rows(sql: String): List<List<String?>> =
        prepare(sql).use { statement ->
            buildList {
                while (statement.step()) {
                    add(
                        List(statement.getColumnCount()) { index ->
                            if (statement.isNull(index)) null else statement.getText(index)
                        }
                    )
                }
            }
        }
}
