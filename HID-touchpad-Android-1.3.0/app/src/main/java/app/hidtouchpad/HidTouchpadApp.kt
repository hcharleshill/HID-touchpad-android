package app.hidtouchpad

import android.app.Application
import app.hidtouchpad.data.AppPreferences
import app.hidtouchpad.hid.HidController

class HidTouchpadApp : Application() {
    lateinit var preferences: AppPreferences
        private set
    lateinit var hid: HidController
        private set

    override fun onCreate() {
        super.onCreate()
        preferences = AppPreferences(this)
        hid = HidController(this, preferences)
    }
}
