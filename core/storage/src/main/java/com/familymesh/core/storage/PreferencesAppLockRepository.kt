package com.familymesh.core.storage

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.familymesh.core.common.domain.AppLockPinPolicy
import com.familymesh.core.common.domain.AppLockRepository
import java.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/**
 * The app lock's salt and hash in the small settings store (ADR 0033).
 *
 * Only the salt, the iteration count, and the derived hash are written; the PIN
 * itself never is, and no plaintext copy of it exists on the device.
 */
class PreferencesAppLockRepository(
    private val dataStore: DataStore<Preferences>,
) : AppLockRepository {
    override fun observeEnabled(): Flow<Boolean> =
        dataStore.data.map { it[hashKey] != null }

    override fun observeBiometricEnabled(): Flow<Boolean> =
        dataStore.data.map { it[biometricKey] == true }

    override suspend fun setBiometricEnabled(enabled: Boolean) {
        dataStore.edit { preferences -> preferences[biometricKey] = enabled }
    }

    override suspend fun setPin(pin: String): Boolean = withContext(Dispatchers.IO) {
        if (!AppLockPinPolicy.isValidPin(pin)) return@withContext false
        val salt = AppLockPinPolicy.newSalt()
        val hash = AppLockPinPolicy.derive(pin, salt)
        dataStore.edit { preferences ->
            preferences[saltKey] = Base64.getEncoder().encodeToString(salt)
            preferences[hashKey] = Base64.getEncoder().encodeToString(hash)
            preferences[iterationsKey] = AppLockPinPolicy.DEFAULT_ITERATIONS
        }
        true
    }

    // Six hundred thousand PBKDF2 rounds take close to a second; they must
    // never run on the caller's thread, or the lock gate freezes the UI.
    override suspend fun verifyPin(pin: String): Boolean = withContext(Dispatchers.IO) {
        val preferences = dataStore.data.first()
        val salt = preferences[saltKey]?.let(::decode) ?: return@withContext false
        val expected = preferences[hashKey]?.let(::decode) ?: return@withContext false
        val iterations = preferences[iterationsKey] ?: AppLockPinPolicy.DEFAULT_ITERATIONS
        AppLockPinPolicy.verify(pin, salt, expected, iterations)
    }

    override suspend fun clearPin() {
        dataStore.edit { preferences ->
            preferences.remove(saltKey)
            preferences.remove(hashKey)
            preferences.remove(iterationsKey)
            preferences.remove(biometricKey)
        }
    }

    private fun decode(value: String): ByteArray? =
        runCatching { Base64.getDecoder().decode(value) }.getOrNull()

    private companion object {
        val saltKey = stringPreferencesKey("app_lock_salt")
        val hashKey = stringPreferencesKey("app_lock_hash")
        val iterationsKey = intPreferencesKey("app_lock_iterations")
        val biometricKey = booleanPreferencesKey("app_lock_biometric")
    }
}
