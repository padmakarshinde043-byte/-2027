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
        val LOGGED_IN_MEMBER_ID = stringPreferencesKey("logged_in_member_id")
        val LANGUAGE_CODE = stringPreferencesKey("language_code")
        val PRESIDENT_PWD_HASH = stringPreferencesKey("president_pwd_hash")
        val SECRETARY_PWD_HASH = stringPreferencesKey("secretary_pwd_hash")
        val ELEVATED_PWD_HASH = stringPreferencesKey("elevated_pwd_hash")
        val SUPER_ADMIN_PIN_HASH = stringPreferencesKey("super_admin_pin_hash")
        val CLOUD_SYNC_GROUP_ID = stringPreferencesKey("cloud_sync_group_id")
        val CLOUD_SYNC_VERSION = longPreferencesKey("cloud_sync_version")
        val CLOUD_LAST_SYNCED_MILLIS = longPreferencesKey("cloud_last_synced_millis")
        val HAS_PENDING_LOCAL_SYNC = booleanPreferencesKey("has_pending_local_sync")
        val ESTABLISHMENT_DATE_MILLIS = longPreferencesKey("establishment_date_millis")
    }

    val selectedGroupId: Flow<String?> = context.userPreferencesDataStore.data.map { prefs ->
        prefs[Keys.SELECTED_GROUP_ID]
    }

    val loggedInMemberId: Flow<String?> = context.userPreferencesDataStore.data.map { prefs ->
        prefs[Keys.LOGGED_IN_MEMBER_ID]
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

    val hasSuperAdminPin: Flow<Boolean> = context.userPreferencesDataStore.data.map { prefs ->
        !prefs[Keys.SUPER_ADMIN_PIN_HASH].isNullOrBlank()
    }

    val cloudSyncVersion: Flow<Long> = context.userPreferencesDataStore.data.map { prefs ->
        val activeId = prefs[Keys.SELECTED_GROUP_ID]
        if (!activeId.isNullOrBlank() && prefs[Keys.CLOUD_SYNC_GROUP_ID] == activeId) {
            prefs[Keys.CLOUD_SYNC_VERSION] ?: 0L
        } else {
            0L
        }
    }

    val cloudLastSyncedMillis: Flow<Long> = context.userPreferencesDataStore.data.map { prefs ->
        val activeId = prefs[Keys.SELECTED_GROUP_ID]
        if (!activeId.isNullOrBlank() && prefs[Keys.CLOUD_SYNC_GROUP_ID] == activeId) {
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

    suspend fun setEstablishmentDateMillis(millis: Long?) {
        context.userPreferencesDataStore.edit { prefs ->
            if (millis == null) {
                prefs.remove(Keys.ESTABLISHMENT_DATE_MILLIS)
            } else {
                prefs[Keys.ESTABLISHMENT_DATE_MILLIS] = millis
            }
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

    suspend fun getSelectedGroupId(): String? {
        return context.userPreferencesDataStore.data.first()[Keys.SELECTED_GROUP_ID]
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

    suspend fun getLoggedInMemberId(): String? {
        return context.userPreferencesDataStore.data.first()[Keys.LOGGED_IN_MEMBER_ID]
    }

    suspend fun setLoggedInMemberId(memberId: String?) {
        context.userPreferencesDataStore.edit { prefs ->
            if (memberId.isNullOrBlank()) {
                prefs.remove(Keys.LOGGED_IN_MEMBER_ID)
            } else {
                prefs[Keys.LOGGED_IN_MEMBER_ID] = memberId
            }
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

    suspend fun clearGroupSessionState() {
        context.userPreferencesDataStore.edit { prefs ->
            prefs.remove(Keys.SELECTED_GROUP_ID)
            prefs.remove(Keys.LOGGED_IN_MEMBER_ID)
            prefs.remove(Keys.PRESIDENT_PWD_HASH)
            prefs.remove(Keys.SECRETARY_PWD_HASH)
            prefs.remove(Keys.ELEVATED_PWD_HASH)
            prefs.remove(Keys.CLOUD_SYNC_GROUP_ID)
            prefs.remove(Keys.CLOUD_SYNC_VERSION)
            prefs.remove(Keys.CLOUD_LAST_SYNCED_MILLIS)
            prefs[Keys.HAS_PENDING_LOCAL_SYNC] = false
            prefs.remove(Keys.ESTABLISHMENT_DATE_MILLIS)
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

    suspend fun setOfficerPasswordHash(role: OfficerRole, hash: String?) {
        context.userPreferencesDataStore.edit { prefs ->
            val key = when (role) {
                OfficerRole.PRESIDENT -> Keys.PRESIDENT_PWD_HASH
                OfficerRole.SECRETARY -> Keys.SECRETARY_PWD_HASH
            }
            if (hash.isNullOrBlank()) {
                prefs.remove(key)
            } else {
                prefs[key] = hash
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

    suspend fun setElevatedPasswordHash(hash: String?) {
        context.userPreferencesDataStore.edit { prefs ->
            if (hash.isNullOrBlank()) {
                prefs.remove(Keys.ELEVATED_PWD_HASH)
            } else {
                prefs[Keys.ELEVATED_PWD_HASH] = hash
            }
        }
    }

    suspend fun getSuperAdminPinHash(): String? {
        return context.userPreferencesDataStore.data.first()[Keys.SUPER_ADMIN_PIN_HASH]?.takeIf { it.isNotBlank() }
    }

    suspend fun setSuperAdminPinHash(hash: String) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.SUPER_ADMIN_PIN_HASH] = hash
        }
    }

    companion object {
        // Salted PBKDF2WithHmacSHA256 hash (120,000 iterations) — no plaintext stored
        private const val DEFAULT_ELEVATED_PWD_HASH =
            "aIOikM5u+SMcgn+Adxk+3A==:9+XjmeCm4bZ/9YQ9HXk6TnduI6JzvTha0pt5/mxrq7Y="
    }
}
