package com.phoenix.qiur.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.phoenix.qiur.data.model.InputSource
import com.phoenix.qiur.data.model.UserSettings
import com.phoenix.qiur.utils.DataStoreConstants
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(DataStoreConstants.KEY_PREFS)

class DataStoreManager(private val context: Context) {

    companion object {
        val UPDATE_AVAILABLE = booleanPreferencesKey(DataStoreConstants.SETTING_UPDATE_AVAILABLE)
        val UPDATE_VERSION = stringPreferencesKey(DataStoreConstants.SETTING_UPDATE_VERSION)
        val LAST_UPDATE_CHECK = longPreferencesKey(DataStoreConstants.SETTING_LAST_UPDATE_CHECK)

        val SHOW_CAMERA_POPUP = booleanPreferencesKey(DataStoreConstants.SETTING_SHOW_CAMERA_POPUP)
        val LAST_INPUT_SOURCE = intPreferencesKey(DataStoreConstants.SETTING_LAST_INPUT_SOURCE)
        val IS_HISTORY_ENABLED = booleanPreferencesKey(DataStoreConstants.SETTING_IS_HISTORY_ENABLED)
    }

    val settings: Flow<UserSettings> =
        context.dataStore.data.map { preferences ->
            val showCameraPopup = preferences[SHOW_CAMERA_POPUP]
            val lastInputSource = preferences[LAST_INPUT_SOURCE]
            val isHistoryEnabled = preferences[IS_HISTORY_ENABLED]

            UserSettings(
                showCameraPopup = showCameraPopup ?: true,
                source =
                    lastInputSource?.let {
                        if (lastInputSource == 0) InputSource.PICTURE
                        else InputSource.CAMERA
                    } ?: InputSource.PICTURE,
                isHistoryEnabled = isHistoryEnabled ?: false
            )
        }

    val isUpdateAvailable: Flow<Boolean> = context.dataStore.data
        .map { prefs -> prefs[UPDATE_AVAILABLE] ?: false }

    val nextUpdateVersion: Flow<String> = context.dataStore.data
        .map { prefs -> prefs[UPDATE_VERSION] ?: "" }

    val lastUpdateCheckMillis: Flow<Long> = context.dataStore.data
        .map { prefs -> prefs[LAST_UPDATE_CHECK] ?: 0 }

    suspend fun dismissCameraPopup() =
        context.dataStore.edit { preferences ->
            preferences[SHOW_CAMERA_POPUP] = false
        }

    suspend fun changeInputSource(inputSource: InputSource) {
        context.dataStore.edit { preferences ->
            preferences[LAST_INPUT_SOURCE] = when (inputSource) {
                InputSource.STANDBY -> 0
                InputSource.PICTURE -> 0
                InputSource.CAMERA -> 1
            }
        }
    }

    suspend fun setUpdateState(available: Boolean, version: String?, timestampMillis: Long) {
        context.dataStore.edit { prefs ->
            prefs[UPDATE_AVAILABLE] = available
            version?.let { prefs[UPDATE_VERSION] = version }
            prefs[LAST_UPDATE_CHECK] = timestampMillis
        }
    }

    suspend fun setHistoryEnabled(isEnabled: Boolean) =
        context.dataStore.edit { preferences ->
            preferences[IS_HISTORY_ENABLED] = isEnabled
        }

}