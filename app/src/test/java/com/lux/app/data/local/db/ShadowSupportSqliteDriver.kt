package com.lux.app.data.local.db

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.driver.SupportSQLiteConnection
import androidx.sqlite.driver.SupportSQLiteDriver
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import org.robolectric.annotation.RealObject

/**
 * Works around a Windows-only bug in androidx.sqlite 2.6.2: [SupportSQLiteDriver.open] checks the
 * database name with `substringAfterLast('/')`, so a Windows path such as
 * `C:\...\databases\migration-test.db` never matches the configured name and the driver throws
 * before SQLite is even opened. This shadow performs the same open without the name check.
 * It is test-only and does not change how migrations or schema validation run.
 */
@Implements(SupportSQLiteDriver::class)
class ShadowSupportSqliteDriver {

    @RealObject
    private lateinit var driver: SupportSQLiteDriver

    @Implementation
    fun open(fileName: String): SQLiteConnection {
        val field = SupportSQLiteDriver::class.java.getDeclaredField("openHelper")
        field.isAccessible = true
        val helper = field.get(driver) as SupportSQLiteOpenHelper
        return SupportSQLiteConnection(helper.writableDatabase)
    }
}
