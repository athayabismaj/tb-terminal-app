package com.tbterminal.app.data.local.id

import android.content.Context
import android.provider.Settings
import com.tbterminal.app.BuildConfig
import com.tbterminal.app.data.remote.DevServerConfigStore

class DeviceIdProvider(
    context: Context,
    private val devServerConfigStore: DevServerConfigStore? = null,
) {
    private val appContext = context.applicationContext

    private val hardwareDeviceId: String by lazy {
        val androidId = Settings.Secure.getString(
            appContext.contentResolver,
            Settings.Secure.ANDROID_ID
        )
        "android-${androidId?.takeIf { it.isNotBlank() } ?: "unknown"}"
    }

    val deviceId: String
        get() = if (BuildConfig.DEBUG) {
            devServerConfigStore?.getDebugDeviceIdOverride() ?: hardwareDeviceId
        } else {
            hardwareDeviceId
        }
}
