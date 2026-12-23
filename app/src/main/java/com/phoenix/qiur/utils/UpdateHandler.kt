package com.phoenix.qiur.utils

import com.phoenix.qiur.BuildConfig
import com.phoenix.qiur.data.DataStoreManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

data class UpdateState(
    val updateStatus: UpdateStatus = UpdateStatus.IDLE,
    val isUpdateAvailable: Boolean = false,
    val nextUpdateVersion: String = "",
    val lastCheckMillis: Long = 0,
)

sealed interface UpdateResult {
    data class Success(val isUpdateAvailable: Boolean, val nextUpdateVersion: String): UpdateResult
    data class Error(val error: String?): UpdateResult
}

enum class UpdateStatus {
    IDLE, CHECKING, FAILED
}

class UpdateStateHolder(val dataStoreManager: DataStoreManager) {

    private val _updateState = MutableStateFlow(UpdateState())
    val updateState = _updateState.asStateFlow()

    private companion object {
        const val UPDATE_CHECK_INTERVAL_MILLIS = 7L * 24 * 60 * 60 * 1000 // 7 days
    }

    suspend fun collectLastData() {
        val isUpdateAvailable = dataStoreManager.isUpdateAvailable.first()
        val nextUpdateVersion = dataStoreManager.nextUpdateVersion.first()
        val lastCheckMillis = dataStoreManager.lastUpdateCheckMillis.first()
        _updateState.update {
            it.copy(
                updateStatus = UpdateStatus.IDLE,
                isUpdateAvailable = isUpdateAvailable,
                nextUpdateVersion = nextUpdateVersion,
                lastCheckMillis = lastCheckMillis,
            )
        }
    }

    suspend fun checkForUpdatePeriodically() {
        val lastCheckMillis = dataStoreManager.lastUpdateCheckMillis.first()
        val hasPeriodPassed =
            (System.currentTimeMillis() - lastCheckMillis) >= UPDATE_CHECK_INTERVAL_MILLIS

        if (hasPeriodPassed)
            checkForUpdates()
    }

    suspend fun checkForUpdates() {
        _updateState.update { it.copy(updateStatus = UpdateStatus.CHECKING) }
        val result = requestLatestVersion()
        _updateState.update { it.copy(updateStatus = UpdateStatus.IDLE) }
        when(result) {
            is UpdateResult.Error -> {
                _updateState.update { it.copy(updateStatus = UpdateStatus.FAILED) }
            }
            is UpdateResult.Success -> {
                setUpdateState(
                    isUpdateAvailable = result.isUpdateAvailable,
                    nextUpdateVersion = result.nextUpdateVersion,
                    updateTimestamp = System.currentTimeMillis(),
                )
            }
        }
    }

    suspend fun setUpdateState(
        isUpdateAvailable: Boolean,
        nextUpdateVersion: String?,
        updateTimestamp: Long,
    ) {
        _updateState.update {
            it.copy(
                isUpdateAvailable = isUpdateAvailable,
                nextUpdateVersion = nextUpdateVersion ?: ""
            )
        }
        dataStoreManager.setUpdateState(
            available = isUpdateAvailable,
            version = nextUpdateVersion,
            timestampMillis = updateTimestamp
        )
    }

}


suspend fun requestLatestVersion(): UpdateResult = withContext(Dispatchers.IO) {
    try {
        val request = Request.Builder()
            .url("https://api.github.com/repos/alibardide-dev/QiuR/releases/latest")
            .build()

        val response = OkHttpClient().newCall(request).execute()
        if (response.code != 200)
            return@withContext UpdateResult.Error("Request Failed: ${response.code}")

        val json = response.body?.string() ?: throw NullPointerException()
        val version = JSONObject(json).getString("name")

        return@withContext UpdateResult.Success(
            isUpdateAvailable = BuildConfig.VERSION_NAME < version,
            nextUpdateVersion = version
        )
    } catch (e: Exception) {
        e.printStackTrace()
        return@withContext UpdateResult.Error(e.message)
    }
}