package com.kmp.database

import app.cash.sqldelight.db.AfterVersion
import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.db.SqlSchema
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class DatabaseDriverTest {

    private val testSchema = object : SqlSchema<QueryResult.Value<Unit>> {
        override val version: Long = 1

        override fun create(driver: SqlDriver): QueryResult.Value<Unit> {
            return QueryResult.Unit
        }

        override fun migrate(
            driver: SqlDriver,
            oldVersion: Long,
            newVersion: Long,
            vararg callbacks: AfterVersion,
        ): QueryResult.Value<Unit> {
            return QueryResult.Unit
        }
    }

    @Test
    fun `schema implements SqlSchema`() {
        assertNotNull(testSchema)
    }

    @Test
    fun `schema version is 1`() {
        assertEquals(1L, testSchema.version)
    }
}
