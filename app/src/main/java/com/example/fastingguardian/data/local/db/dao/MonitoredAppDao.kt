package com.example.fastingguardian.data.local.db.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.fastingguardian.data.local.db.entity.MonitoredAppEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MonitoredAppDao {

    @Query("SELECT * FROM monitored_app ORDER BY risk_level DESC, app_name ASC")
    fun getAll(): Flow<List<MonitoredAppEntity>>

    @Query("SELECT * FROM monitored_app WHERE enabled = 1 ORDER BY risk_level DESC")
    fun getEnabled(): Flow<List<MonitoredAppEntity>>

    @Query("SELECT * FROM monitored_app WHERE package_name = :packageName LIMIT 1")
    suspend fun getByPackageName(packageName: String): MonitoredAppEntity?

    @Query("SELECT * FROM monitored_app WHERE enabled = 1 AND package_name = :packageName LIMIT 1")
    suspend fun getEnabledByPackageName(packageName: String): MonitoredAppEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: MonitoredAppEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<MonitoredAppEntity>)

    @Update
    suspend fun update(entity: MonitoredAppEntity)

    @Delete
    suspend fun delete(entity: MonitoredAppEntity)

    @Query("DELETE FROM monitored_app WHERE package_name = :packageName")
    suspend fun deleteByPackageName(packageName: String)

    @Query("UPDATE monitored_app SET enabled = :enabled, updated_at = :updatedAt WHERE id = :id")
    suspend fun setEnabled(id: Long, enabled: Boolean, updatedAt: Long = System.currentTimeMillis())

    @Query("SELECT COUNT(*) FROM monitored_app WHERE enabled = 1")
    suspend fun getEnabledCount(): Int

    @Query("SELECT COUNT(*) FROM monitored_app")
    suspend fun getCount(): Int

    @Query("SELECT package_name FROM monitored_app")
    suspend fun getPackageNames(): List<String>
}
