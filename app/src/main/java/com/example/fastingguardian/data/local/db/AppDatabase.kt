package com.example.fastingguardian.data.local.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.fastingguardian.data.local.db.dao.CooldownEventDao
import com.example.fastingguardian.data.local.db.dao.GuardEventDao
import com.example.fastingguardian.data.local.db.dao.MonitoredAppDao
import com.example.fastingguardian.data.local.db.dao.RiskEventDao
import com.example.fastingguardian.data.local.db.entity.CooldownEventEntity
import com.example.fastingguardian.data.local.db.entity.GuardEventEntity
import com.example.fastingguardian.data.local.db.entity.MonitoredAppEntity
import com.example.fastingguardian.data.local.db.entity.RiskEventEntity

@Database(
    entities = [
        MonitoredAppEntity::class,
        RiskEventEntity::class,
        GuardEventEntity::class,
        CooldownEventEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun monitoredAppDao(): MonitoredAppDao
    abstract fun riskEventDao(): RiskEventDao
    abstract fun guardEventDao(): GuardEventDao
    abstract fun cooldownEventDao(): CooldownEventDao

    companion object {
        private const val DATABASE_NAME = "fasting_guardian.db"

        fun create(context: Context): AppDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                DATABASE_NAME
            )
                .addMigrations(MIGRATION_1_2)
                .fallbackToDestructiveMigration()
                .build()
        }

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    DELETE FROM monitored_app
                    WHERE id NOT IN (
                        SELECT MAX(id) FROM monitored_app GROUP BY package_name
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE UNIQUE INDEX IF NOT EXISTS index_monitored_app_package_name
                    ON monitored_app(package_name)
                    """.trimIndent()
                )
            }
        }
    }
}
