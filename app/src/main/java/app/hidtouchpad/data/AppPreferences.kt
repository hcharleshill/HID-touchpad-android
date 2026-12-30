package app.hidtouchpad.data

import android.content.Context
import android.content.SharedPreferences

class AppPreferences(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    var lastHostAddress: String?
        get() = prefs.getString(KEY_HOST_ADDRESS, null)
        set(value) {
            prefs.edit().putString(KEY_HOST_ADDRESS, value).apply()
        }

    var lastHostName: String?
        get() = prefs.getString(KEY_HOST_NAME, null)
        set(value) {
            prefs.edit().putString(KEY_HOST_NAME, value).apply()
        }

    var sensitivity: Float
        get() = prefs.getFloat(KEY_SENSITIVITY, DEFAULT_SENSITIVITY)
        set(value) {
            prefs.edit().putFloat(KEY_SENSITIVITY, value.coerceIn(0.4f, 3.0f)).apply()
        }

    var naturalScroll: Boolean
        get() = prefs.getBoolean(KEY_NATURAL_SCROLL, true)
        set(value) {
            prefs.edit().putBoolean(KEY_NATURAL_SCROLL, value).apply()
        }

    var seenGestureHelp: Boolean
        get() = prefs.getBoolean(KEY_SEEN_HELP, false)
        set(value) {
            prefs.edit().putBoolean(KEY_SEEN_HELP, value).apply()
        }

    var stripCodeSeparators: Boolean
        get() = prefs.getBoolean(KEY_STRIP_CODE, true)
        set(value) {
            prefs.edit().putBoolean(KEY_STRIP_CODE, value).apply()
        }

    var pressEnterAfterSend: Boolean
        get() = prefs.getBoolean(KEY_ENTER_AFTER_SEND, true)
        set(value) {
            prefs.edit().putBoolean(KEY_ENTER_AFTER_SEND, value).apply()
        }

    /** Off by default. When on, phone volume keys seek YouTube by 10 seconds. */
    var youtubeVolumeSeek: Boolean
        get() = prefs.getBoolean(KEY_YOUTUBE_VOLUME_SEEK, false)
        set(value) {
            prefs.edit().putBoolean(KEY_YOUTUBE_VOLUME_SEEK, value).apply()
        }

    companion object {
        const val DEFAULT_SENSITIVITY = 1.35f
        private const val PREFS = "hid_touchpad"
        private const val KEY_HOST_ADDRESS = "last_host_address"
        private const val KEY_HOST_NAME = "last_host_name"
        private const val KEY_SENSITIVITY = "sensitivity"
        private const val KEY_NATURAL_SCROLL = "natural_scroll"
        private const val KEY_SEEN_HELP = "seen_gesture_help"
        private const val KEY_STRIP_CODE = "strip_code_separators"
        private const val KEY_ENTER_AFTER_SEND = "press_enter_after_send"
        private const val KEY_YOUTUBE_VOLUME_SEEK = "youtube_volume_seek"
    }
}
