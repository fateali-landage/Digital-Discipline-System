package com.dds.discipline.data.model

/**
 * Represents an application installed on the user's device.
 * Used for displaying the list of available apps in the Installed Apps screen.
 *
 * Note: The application icon is deliberately omitted from this model.
 * It should be loaded on-demand by the UI layer using PackageManager to
 * avoid holding large amounts of memory and to keep the ViewModel pure.
 *
 * @property packageName Unique identifier (e.g. "com.example.app")
 * @property appName Human-readable name of the application
 * @property selected Whether the user has marked this app for monitoring
 */
data class InstalledApp(
    val packageName: String,
    val appName: String,
    val selected: Boolean = false
)
