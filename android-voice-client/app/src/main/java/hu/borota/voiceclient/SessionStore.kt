package hu.borota.voiceclient

import android.content.Context

class SessionStore(context: Context) {
    private val prefs = context.getSharedPreferences("borota_voice_client", Context.MODE_PRIVATE)

    var userName: String
        get() = prefs.getString("user_name", "").orEmpty()
        set(value) = prefs.edit().putString("user_name", value.trim()).apply()

    var token: String
        get() = prefs.getString("token", "").orEmpty()
        set(value) = prefs.edit().putString("token", value).apply()

    var userId: Int
        get() = prefs.getInt("user_id", 0)
        set(value) = prefs.edit().putInt("user_id", value).apply()

    var deviceId: String
        get() = prefs.getString("device_id", "").orEmpty()
        set(value) = prefs.edit().putString("device_id", value).apply()

    var driveAccessTreeUri: String
        get() = prefs.getString("drive_access_tree_uri", "").orEmpty()
        set(value) = prefs.edit().putString("drive_access_tree_uri", value.trim()).apply()

    fun clearDriveAccessTreeUri() {
        prefs.edit().remove("drive_access_tree_uri").apply()
    }

    fun clearSession() {
        prefs.edit()
            .remove("token")
            .remove("user_id")
            .remove("device_id")
            .apply()
    }
}
