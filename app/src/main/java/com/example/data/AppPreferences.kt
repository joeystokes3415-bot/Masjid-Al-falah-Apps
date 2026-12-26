package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "masjid_alfalah_prefs")

val MUADZIN_OPTIONS = listOf(
    "Masjidil Haram Makkah",
    "Masjid Nabawi Madinah",
    "Masjid Al-Falah Pertani"
)

data class LocalPrefsState(
    val darkMode: Boolean = false,
    val adzanEnabledMap: Map<String, Boolean> = mapOf(
        "imsak" to true,
        "subuh" to true,
        "dzuhur" to true,
        "ashar" to true,
        "maghrib" to true,
        "isya" to true
    ),
    val latitude: Double = DEFAULT_LAT,
    val longitude: Double = DEFAULT_LON,
    val locationLabel: String = DEFAULT_LOCATION_LABEL,
    val usingGps: Boolean = false,
    val muadzinName: String = MUADZIN_OPTIONS.first(),
    val adzanVolume: Float = 0.8f,
    val bookmarkSurahNumber: Int = 1,
    val bookmarkSurahName: String = "Al-Fatihah",
    val bookmarkAyahNumber: Int = 1,
    val lastReadNotifEpochMs: Long = 0L
) {
    companion object {
        const val DEFAULT_LAT = -6.257222
        const val DEFAULT_LON = 106.840278
        const val DEFAULT_LOCATION_LABEL = "Jl. Pertani I No.6, Duren Tiga"
        const val DEFAULT_MOSQUE_ADDRESS =
            "Jl. Pertani I No.6, RT.6/RW.3, Duren Tiga, Kec. Pancoran, Kota Jakarta Selatan, DKI Jakarta 12760"
        const val DEFAULT_MAPS_URL =
            "https://www.google.com/maps/search/?api=1&query=Masjid+Al+Falah+Jl.+Pertani+I+No.6+Duren+Tiga+Pancoran+Jakarta+Selatan+12760"
        const val DEFAULT_PLACE_URL =
            "https://www.google.com/search?kgmid=%2Fg%2F1pzsltpcl&q=Masjid%20Al%20Falah"
    }
}

class AppPreferences(private val context: Context) {
    private val keyDarkMode = booleanPreferencesKey("dark_mode")
    private val keyLat = doublePreferencesKey("location_lat")
    private val keyLon = doublePreferencesKey("location_lon")
    private val keyLocationLabel = stringPreferencesKey("location_label")
    private val keyUsingGps = booleanPreferencesKey("using_gps")
    private val keyMuadzin = stringPreferencesKey("muadzin_name")
    private val keyVolume = floatPreferencesKey("adzan_volume")
    private val keyBookmarkSurah = intPreferencesKey("quran_bookmark_surah")
    private val keyBookmarkName = stringPreferencesKey("quran_bookmark_name")
    private val keyBookmarkAyah = intPreferencesKey("quran_bookmark_ayah")
    private val keyLastReadNotif = androidx.datastore.preferences.core.longPreferencesKey("last_read_notif_ms")

    private fun adzanKey(prayerId: String) = booleanPreferencesKey("adzan_enabled_$prayerId")

    val prefsFlow: Flow<LocalPrefsState> = context.dataStore.data.map { prefs ->
        LocalPrefsState(
            darkMode = prefs[keyDarkMode] ?: false,
            adzanEnabledMap = mapOf(
                "imsak" to (prefs[adzanKey("imsak")] ?: true),
                "subuh" to (prefs[adzanKey("subuh")] ?: true),
                "dzuhur" to (prefs[adzanKey("dzuhur")] ?: true),
                "ashar" to (prefs[adzanKey("ashar")] ?: true),
                "maghrib" to (prefs[adzanKey("maghrib")] ?: true),
                "isya" to (prefs[adzanKey("isya")] ?: true)
            ),
            latitude = prefs[keyLat] ?: LocalPrefsState.DEFAULT_LAT,
            longitude = prefs[keyLon] ?: LocalPrefsState.DEFAULT_LON,
            locationLabel = prefs[keyLocationLabel] ?: LocalPrefsState.DEFAULT_LOCATION_LABEL,
            usingGps = prefs[keyUsingGps] ?: false,
            muadzinName = prefs[keyMuadzin] ?: MUADZIN_OPTIONS.first(),
            adzanVolume = prefs[keyVolume] ?: 0.8f,
            bookmarkSurahNumber = prefs[keyBookmarkSurah] ?: 1,
            bookmarkSurahName = prefs[keyBookmarkName] ?: "Al-Fatihah",
            bookmarkAyahNumber = prefs[keyBookmarkAyah] ?: 1,
            lastReadNotifEpochMs = prefs[keyLastReadNotif] ?: 0L
        )
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.dataStore.edit { it[keyDarkMode] = enabled }
    }

    suspend fun setAdzanEnabled(prayerId: String, enabled: Boolean) {
        context.dataStore.edit { it[adzanKey(prayerId)] = enabled }
    }

    suspend fun setMuadzin(name: String) {
        context.dataStore.edit { it[keyMuadzin] = name }
    }

    suspend fun setAdzanVolume(volume: Float) {
        context.dataStore.edit { it[keyVolume] = volume.coerceIn(0f, 1f) }
    }

    suspend fun setQuranBookmark(surahNumber: Int, surahName: String, ayahNumber: Int) {
        context.dataStore.edit {
            it[keyBookmarkSurah] = surahNumber
            it[keyBookmarkName] = surahName
            it[keyBookmarkAyah] = ayahNumber
        }
    }

    suspend fun setLastReadNotifEpochMs(epochMs: Long) {
        context.dataStore.edit { it[keyLastReadNotif] = epochMs }
    }

    suspend fun setLocation(lat: Double, lon: Double, label: String, usingGps: Boolean) {
        context.dataStore.edit {
            it[keyLat] = lat
            it[keyLon] = lon
            it[keyLocationLabel] = label
            it[keyUsingGps] = usingGps
        }
    }

    suspend fun resetDefaultLocation() {
        setLocation(
            LocalPrefsState.DEFAULT_LAT,
            LocalPrefsState.DEFAULT_LON,
            LocalPrefsState.DEFAULT_LOCATION_LABEL,
            false
        )
    }
}
