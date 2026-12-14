package com.bachatgat.app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.bachatgat.app.data.model.AppLanguage
import com.bachatgat.app.data.model.OfficerRole
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.userPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "bachat_gat_prefs"
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val SELECTED_GROUP_ID = stringPreferencesKey("selected_group_id")
        val LANGUAGE_CODE = stringPreferencesKey("language_code")
        val PRESIDENT_PWD_HASH = stringPreferencesKey("president_pwd_hash")
        val SECRETARY_PWD_HASH = stringPreferencesKey("secretary_pwd_hash")
        val ELEVATED_PWD_HASH = stringPreferencesKey("elevated_pwd_hash")
        val CLOUD_SYNC_GROUP_ID = stringPreferencesKey("cloud_sync_group_id")
        val CLOUD_SYNC_VERSION = longPreferencesKey("cloud_sync_version")
        val CLOUD_LAST_SYNCED_MILLIS = longPreferencesKey("cloud_last_synced_millis")
        val HAS_PENDING_LOCAL_SYNC = booleanPreferencesKey("has_pending_local_sync")
        val ESTABLISHMENT_DATE_MILLIS = longPreferencesKey("establishment_date_millis")
    }

    val selectedGroupId: Flow<String?> = context.userPreferencesDataStore.data.map { prefs ->
        prefs[Keys.SELECTED_GROUP_ID]
    }

    val language: Flow<AppLanguage> = context.userPreferencesDataStore.data.map { prefs ->
        AppLanguage.fromCode(prefs[Keys.LANGUAGE_CODE])
    }

    val hasPresidentPassword: Flow<Boolean> = context.userPreferencesDataStore.data.map { prefs ->
        !prefs[Keys.PRESIDENT_PWD_HASH].isNullOrBlank()
    }

    val hasSecretaryPassword: Flow<Boolean> = context.userPreferencesDataStore.data.map { prefs ->
        !prefs[Keys.SECRETARY_PWD_HASH].isNullOrBlank()
    }

    val cloudSyncVersion: Flow<Long> = context.userPreferencesDataStore.data.map { prefs ->
        if (prefs[Keys.CLOUD_SYNC_GROUP_ID] == SHARED_GROUP_ID) {
            prefs[Keys.CLOUD_SYNC_VERSION] ?: 0L
        } else {
            0L
        }
    }

    val cloudLastSyncedMillis: Flow<Long> = context.userPreferencesDataStore.data.map { prefs ->
        if (prefs[Keys.CLOUD_SYNC_GROUP_ID] == SHARED_GROUP_ID) {
            prefs[Keys.CLOUD_LAST_SYNCED_MILLIS] ?: 0L
        } else {
            0L
        }
    }

    val hasPendingLocalSync: Flow<Boolean> = context.userPreferencesDataStore.data.map { prefs ->
        prefs[Keys.HAS_PENDING_LOCAL_SYNC] ?: false
    }

    val establishmentDateMillis: Flow<Long?> = context.userPreferencesDataStore.data.map { prefs ->
        prefs[Keys.ESTABLISHMENT_DATE_MILLIS]
    }

    suspend fun getEstablishmentDateMillis(): Long? {
        return context.userPreferencesDataStore.data.first()[Keys.ESTABLISHMENT_DATE_MILLIS]
    }

    suspend fun setEstablishmentDateMillis(millis: Long) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.ESTABLISHMENT_DATE_MILLIS] = millis
        }
    }

    suspend fun getHasPendingLocalSync(): Boolean {
        return context.userPreferencesDataStore.data.first()[Keys.HAS_PENDING_LOCAL_SYNC] ?: false
    }

    suspend fun setHasPendingLocalSync(pending: Boolean) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.HAS_PENDING_LOCAL_SYNC] = pending
        }
    }

    suspend fun getSharedGroupSyncVersion(groupId: String): Long {
        val prefs = context.userPreferencesDataStore.data.first()
        return if (prefs[Keys.CLOUD_SYNC_GROUP_ID] == groupId) {
            prefs[Keys.CLOUD_SYNC_VERSION] ?: 0L
        } else {
            0L
        }
    }

    suspend fun updateSharedGroupSyncState(
        groupId: String,
        version: Long,
        syncedAtMillis: Long = System.currentTimeMillis()
    ) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.CLOUD_SYNC_GROUP_ID] = groupId
            prefs[Keys.CLOUD_SYNC_VERSION] = version
            prefs[Keys.CLOUD_LAST_SYNCED_MILLIS] = syncedAtMillis
        }
    }

    suspend fun setSelectedGroupId(groupId: String?) {
        context.userPreferencesDataStore.edit { prefs ->
            if (groupId == null) {
                prefs.remove(Keys.SELECTED_GROUP_ID)
            } else {
                prefs[Keys.SELECTED_GROUP_ID] = groupId
            }
        }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.LANGUAGE_CODE] = language.code
        }
    }

    suspend fun getOfficerPasswordHash(role: OfficerRole): String? {
        val prefs = context.userPreferencesDataStore.data.first()
        return when (role) {
            OfficerRole.PRESIDENT -> prefs[Keys.PRESIDENT_PWD_HASH]
            OfficerRole.SECRETARY -> prefs[Keys.SECRETARY_PWD_HASH]
        }
    }

    suspend fun setOfficerPasswordHash(role: OfficerRole, hash: String) {
        context.userPreferencesDataStore.edit { prefs ->
            when (role) {
                OfficerRole.PRESIDENT -> prefs[Keys.PRESIDENT_PWD_HASH] = hash
                OfficerRole.SECRETARY -> prefs[Keys.SECRETARY_PWD_HASH] = hash
            }
        }
    }

    suspend fun getElevatedPasswordHash(): String {
        val prefs = context.userPreferencesDataStore.data.first()
        return prefs[Keys.ELEVATED_PWD_HASH]?.takeIf { it.isNotBlank() } ?: DEFAULT_ELEVATED_PWD_HASH
    }

    suspend fun getCustomElevatedPasswordHashOrNull(): String? {
        val prefs = context.userPreferencesDataStore.data.first()
        return prefs[Keys.ELEVATED_PWD_HASH]?.takeIf { it.isNotBlank() }
    }

    suspend fun setElevatedPasswordHash(hash: String) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.ELEVATED_PWD_HASH] = hash
        }
    }

    companion object {
        private const val SHARED_GROUP_ID = "maratha_seva_sangh_majalgaon"

        // Salted PBKDF2WithHmacSHA256 hash (120,000 iterations) — no plaintext stored
        private const val DEFAULT_ELEVATED_PWD_HASH =
            "aIOikM5u+SMcgn+Adxk+3A==:9+XjmeCm4bZ/9YQ9HXk6TnduI6JzvTha0pt5/mxrq7Y="
    }
}
