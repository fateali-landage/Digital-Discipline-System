package com.dds.discipline.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.dds.discipline.data.dao.MonitoredAppDao
import com.dds.discipline.data.model.MonitoredAppEntity

/** Increment this constant whenever the schema changes and a migration is required. */
private const val DATABASE_VERSION = 1

/** Filename used by Room on-disk. */
private const val DATABASE_NAME = "dds_database"

/**
 * Single source of truth for all local data in the Digital Discipline System.
 *
 * This class is a [RoomDatabase] and acts as the main access point to the
 * persisted data. It uses the **Singleton pattern** with double-checked locking
 * to guarantee exactly one instance across the entire application lifetime,
 * even when multiple threads race to create the database simultaneously.
 *
 * ### Adding a new entity
 * 1. Create the `@Entity` data class.
 * 2. Add it to the [entities] array in the [Database] annotation.
 * 3. Increment [DATABASE_VERSION] and provide a [androidx.room.migration.Migration].
 * 4. Add a `abstract fun <NewDao>(): <NewDao>` accessor below.
 *
 * ### No Dependency Injection (Sprint 2)
 * Access via [AppDatabase.getInstance]. Future sprints may replace this with
 * a DI-provided singleton once Hilt is introduced.
 */
@Database(
    entities = [MonitoredAppEntity::class],
    version = DATABASE_VERSION,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    /** Provides access to [MonitoredAppEntity] persistence operations. */
    abstract fun monitoredAppDao(): MonitoredAppDao

    companion object {

        /**
         * Volatile ensures that writes to [INSTANCE] are immediately visible to
         * all threads — without it, a thread could read a stale cached copy.
         */
        @Volatile
        private var INSTANCE: AppDatabase? = null

        /**
         * Returns the existing [AppDatabase] instance or creates one if it has
         * not been initialised yet.
         *
         * Double-checked locking pattern:
         * - First `?.let` avoids acquiring the lock on every call once the
         *   database is already initialised (happy-path: zero synchronisation cost).
         * - The `synchronized` block ensures only one thread builds the database
         *   when multiple threads call [getInstance] concurrently before init.
         *
         * @param context Application context. **Never** pass an Activity context
         *   here to prevent memory leaks.
         */
        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(context).also { INSTANCE = it }
            }
        }

        private fun buildDatabase(context: Context): AppDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                DATABASE_NAME
            ).build()
    }
}
