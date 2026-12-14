package com.familymesh.core.storage

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/**
 * The relay endpoint (ADR 0038): the `wss://` URL of the internet relay this
 * installation may use. It stays empty until the user fills it in, and the
 * app works fully offline-first with or without it.
 */
interface RelaySettings {
    fun observeEndpoint(): Flow<String>

    /** The endpoint, or null when none is configured. */
    suspend fun endpoint(): String?

    suspend fun setEndpoint(value: String)
}

class DataStoreRelaySettings(
    private val dataStore: DataStore<Preferences>,
) : RelaySettings {
    override fun observeEndpoint(): Flow<String> =
        dataStore.data
            .catch { emit(emptyPreferences()) }
            .map { it[endpointKey] ?: "" }

    override suspend fun endpoint(): String? =
        dataStore.data
            .catch { emit(emptyPreferences()) }
            .map { it[endpointKey] }
            .first()
            ?.trim()
            ?.takeIf { it.isNotBlank() }

    override suspend fun setEndpoint(value: String) {
        dataStore.edit { preferences -> preferences[endpointKey] = value.trim() }
    }

    private companion object {
        val endpointKey = stringPreferencesKey("relay_endpoint")
    }
}
