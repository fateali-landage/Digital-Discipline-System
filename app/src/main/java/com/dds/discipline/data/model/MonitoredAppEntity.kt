package com.dds.discipline.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Room entity representing an app that the user has chosen to monitor.
 *
 * Each row corresponds to one installed application on the device. The
 * [packageName] is enforced unique at the database level via an index so
 * that a package can never be inserted twice.
 *
 * @property id           Auto-generated surrogate primary key.
 * @property packageName  Android package identifier (e.g. "com.example.app").
 *                        Unique across all rows.
 * @property appName      Human-readable label displayed in the UI.
 * @property dailyLimitMinutes  Daily screen-time cap in minutes. A value of 0
 *                              means "no limit enforced".
 * @property isEnabled    Whether DDS is actively monitoring this app.
 * @property createdAt    Unix epoch timestamp (ms) when this row was inserted.
 *                        Used for default sort order.
 */
@Entity(
    tableName = "monitored_apps",
    indices = [Index(value = ["packageName"], unique = true)]
)
data class MonitoredAppEntity(

    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,

    val packageName: String,

    val appName: String,

    val dailyLimitMinutes: Int,

    val isEnabled: Boolean,

    val createdAt: Long
)
