package com.thelightphone.sanntid

import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey

/** What the Settings page can change, apart from the language (see [AppLanguage]). */
data class SanntidSettings(
    /** Platform, track or stop letter at the end of every departure. */
    val showPlatforms: Boolean = true,
    /** Where the vehicle is, on the page that opens when a departure is tapped. */
    val livePosition: Boolean = true,
    val departuresPerDirection: Int = 8,
    val hiddenModes: Set<TransportMode> = emptySet(),
    /** Departures sooner than this are left out of the stop's list. 0 = show all. */
    val walkMinutes: Int = 0,
) {
    fun toggleMode(mode: TransportMode): SanntidSettings =
        copy(hiddenModes = if (mode in hiddenModes) hiddenModes - mode else hiddenModes + mode)

    internal fun writeTo(prefs: MutablePreferences) {
        prefs[PLATFORMS] = showPlatforms
        prefs[LIVE] = livePosition
        prefs[COUNT] = departuresPerDirection
        prefs[HIDDEN] = hiddenModes.joinToString(",") { it.enturCode }
        prefs[WALK] = walkMinutes
    }

    companion object {
        val DEPARTURE_COUNTS = listOf(4, 8, 12)
        val WALK_MINUTES = listOf(0, 2, 4, 6, 8, 10, 15)

        private val PLATFORMS = booleanPreferencesKey("show_platforms")
        private val LIVE = booleanPreferencesKey("live_position")
        private val COUNT = intPreferencesKey("departures_per_direction")
        private val HIDDEN = stringPreferencesKey("hidden_modes")
        private val WALK = intPreferencesKey("walk_minutes")

        internal fun from(prefs: Preferences): SanntidSettings {
            val default = SanntidSettings()
            return SanntidSettings(
                showPlatforms = prefs[PLATFORMS] ?: default.showPlatforms,
                livePosition = prefs[LIVE] ?: default.livePosition,
                departuresPerDirection = prefs[COUNT]?.takeIf { it in DEPARTURE_COUNTS }
                    ?: default.departuresPerDirection,
                hiddenModes = prefs[HIDDEN].orEmpty().split(",").mapNotNull(TransportMode::fromEntur).toSet(),
                walkMinutes = prefs[WALK]?.takeIf { it in WALK_MINUTES } ?: default.walkMinutes,
            )
        }
    }
}

/** The settings, each with its own page of options. */
enum class SettingChoice { Platforms, LivePosition, Departures, WalkTime, Language, Modes }
