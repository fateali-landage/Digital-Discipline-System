package com.dds.discipline.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.dds.discipline.data.model.MonitoredAppEntity
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object for [MonitoredAppEntity].
 *
 * All write operations are `suspend` functions — they must be called from a
 * coroutine scope (e.g. [kotlinx.coroutines.CoroutineScope] or
 * [androidx.lifecycle.viewModelScope]).
 *
 * [getAllApps] returns a [Flow] so the UI automatically reacts to database
 * changes without manual polling.
 */
@Dao
interface MonitoredAppDao {

    // ── Write operations ──────────────────────────────────────────────────────

    /**
     * Inserts a new monitored-app row.
     *
     * [OnConflictStrategy.IGNORE] is used so that attempting to insert a
     * duplicate [MonitoredAppEntity.packageName] silently does nothing instead
     * of crashing — the unique index on [MonitoredAppEntity.packageName] still
     * enforces uniqueness.
     *
     * @return The new row's auto-generated id, or -1 if the row was ignored.
     */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(app: MonitoredAppEntity): Long

    /**
     * Updates an existing row matched by its [MonitoredAppEntity.id].
     *
     * @return Number of rows updated (0 if no match found).
     */
    @Update
    suspend fun update(app: MonitoredAppEntity): Int

    /**
     * Deletes a specific row matched by its [MonitoredAppEntity.id].
     *
     * @return Number of rows deleted.
     */
    @Delete
    suspend fun delete(app: MonitoredAppEntity): Int

    /**
     * Deletes every row in the monitored_apps table.
     * Useful for a full reset / factory-clear operation.
     */
    @Query("DELETE FROM monitored_apps")
    suspend fun deleteAll()

    // ── Read operations ───────────────────────────────────────────────────────

    /**
     * Observes the full list of monitored apps, ordered by insertion time
     * (newest first). Emits a new list whenever the table changes.
     */
    @Query("SELECT * FROM monitored_apps ORDER BY createdAt DESC")
    fun getAllApps(): Flow<List<MonitoredAppEntity>>

    /**
     * Returns a single app by its package name, or `null` if not found.
     * `suspend` because this is a one-shot read, not a continuous observer.
     *
     * @param packageName The Android package identifier to look up.
     */
    @Query("SELECT * FROM monitored_apps WHERE packageName = :packageName LIMIT 1")
    suspend fun getAppByPackage(packageName: String): MonitoredAppEntity?
}
