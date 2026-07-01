package com.dds.discipline.data.repository

import com.dds.discipline.data.dao.MonitoredAppDao
import com.dds.discipline.data.model.MonitoredAppEntity
import kotlinx.coroutines.flow.Flow

/**
 * Repository that mediates between the [MonitoredAppDao] and the ViewModel layer.
 *
 * The repository is the single point of data access for the ViewModel; it hides
 * the specifics of where data comes from (local database today, potentially a
 * remote source in a future sprint). ViewModels must **never** talk to the DAO
 * directly.
 *
 * ### No business logic (Sprint 2)
 * This implementation is a thin pass-through wrapper. Business rules such as
 * enforcing daily-limit caps or deduplication will be added in later sprints.
 *
 * @param dao The [MonitoredAppDao] injected at construction time. Keeping the
 *            DAO as a constructor parameter (rather than constructing it here)
 *            makes the repository easily testable with a fake DAO.
 */
class AppRepository(private val dao: MonitoredAppDao) {

    // ── Reactive reads ────────────────────────────────────────────────────────

    /**
     * A continuously-updated stream of all monitored apps, ordered by
     * [MonitoredAppEntity.createdAt] descending. Backed by Room's [Flow]
     * integration — new values are emitted automatically when the table changes.
     */
    val allApps: Flow<List<MonitoredAppEntity>> = dao.getAllApps()

    // ── One-shot reads ────────────────────────────────────────────────────────

    /**
     * Looks up a monitored app by its Android package name.
     *
     * @param packageName The package identifier to search for.
     * @return The matching [MonitoredAppEntity], or `null` if not found.
     */
    suspend fun getAppByPackage(packageName: String): MonitoredAppEntity? =
        dao.getAppByPackage(packageName)

    // ── Write operations ──────────────────────────────────────────────────────

    /**
     * Inserts a new [MonitoredAppEntity] into the database.
     *
     * Duplicates (same [MonitoredAppEntity.packageName]) are silently ignored
     * at the DAO level due to [androidx.room.OnConflictStrategy.IGNORE].
     *
     * @return The auto-generated row id, or -1 if the insert was ignored.
     */
    suspend fun insert(app: MonitoredAppEntity): Long = dao.insert(app)

    /**
     * Updates an existing [MonitoredAppEntity] matched by its
     * [MonitoredAppEntity.id].
     *
     * @return Number of rows updated.
     */
    suspend fun update(app: MonitoredAppEntity): Int = dao.update(app)

    /**
     * Deletes the given [MonitoredAppEntity] from the database.
     *
     * @return Number of rows deleted.
     */
    suspend fun delete(app: MonitoredAppEntity): Int = dao.delete(app)

    /**
     * Removes every row from the monitored_apps table.
     * Intended for use in a settings "clear all data" action.
     */
    suspend fun deleteAll() = dao.deleteAll()
}
