package com.phoenix.qiur.utils

object DataStoreConstants {
    const val KEY_PREFS = "QiuR-prefs"
    const val SETTING_UPDATE_AVAILABLE = "update_available"
    const val SETTING_UPDATE_VERSION = "update_version"
    const val SETTING_LAST_UPDATE_CHECK = "last_update_check_millis"
    const val SETTING_SHOW_CAMERA_POPUP = "show_camera_popup"
    const val SETTING_LAST_INPUT_SOURCE = "last_input_source"
    const val SETTING_IS_HISTORY_ENABLED = "is_history_enabled"
}

object DatabaseConstants {
    const val DB_NAME = "qiur"
    const val DB_VERSION = 1
}

object DateFormatConstants {
    const val DATE_ALL_DAY = "yyyyMMdd"
    const val DATE_UTC = "yyyyMMdd'T'HHmmss'Z'"
    const val DATE_LOCAL = "yyyyMMdd'T'HHmmss"
}
