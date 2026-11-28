package com.bachatgat.app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.bachatgat.app.data.model.AppLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.userPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "bachat_gat_prefs"
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val SELECTED_GROUP_ID = stringPreferencesKey("selected_group_id")
        val LANGUAGE_CODE = stringPreferencesKey("language_code")
    }

    val selectedGroupId: Flow<String?> = context.userPreferencesDataStore.data.map { prefs ->
        prefs[Keys.SELECTED_GROUP_ID]
    }

    val language: Flow<AppLanguage> = context.userPreferencesDataStore.data.map { prefs ->
        AppLanguage.fromCode(prefs[Keys.LANGUAGE_CODE])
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
}
