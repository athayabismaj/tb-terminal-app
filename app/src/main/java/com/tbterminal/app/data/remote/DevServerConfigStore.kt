package com.tbterminal.app.data.remote

import android.content.Context
import com.tbterminal.app.BuildConfig

/**
 * Stores debug-only server overrides (Base URL & optional deviceId for local demo testing).
 * In release builds, all overrides are disabled and [resolveBaseUrl] always returns [BuildConfig.BASE_URL].
 */
class DevServerConfigStore(context: Context) {
    private val preferences = if (BuildConfig.DEBUG) {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    } else {
        null
    }

    fun getBaseUrlOverride(): String? {
        if (!BuildConfig.DEBUG) return null
        return preferences?.getString(KEY_BASE_URL, null)
            ?.let(::normalizeHttpUrlOrNull)
    }

    fun setBaseUrlOverride(rawUrl: String?) {
        if (!BuildConfig.DEBUG) return
        val normalized = rawUrl?.let(::normalizeHttpUrlOrNull)
        preferences?.edit()?.apply {
            if (normalized == null) remove(KEY_BASE_URL) else putString(KEY_BASE_URL, normalized)
        }?.commit()
    }

    fun getDebugDeviceIdOverride(): String? {
        if (!BuildConfig.DEBUG) return null
        return preferences?.getString(KEY_DEVICE_ID, null)?.trim()?.takeIf(String::isNotBlank)
    }

    fun setDebugDeviceIdOverride(deviceId: String?) {
        if (!BuildConfig.DEBUG) return
        val cleaned = deviceId?.trim()?.takeIf(String::isNotBlank)
        preferences?.edit()?.apply {
            if (cleaned == null) remove(KEY_DEVICE_ID) else putString(KEY_DEVICE_ID, cleaned)
        }?.commit()
    }

    fun resolveBaseUrl(defaultUrl: String = BuildConfig.BASE_URL): String {
        val defaultNormalized = ensureTrailingSlash(defaultUrl)
        if (!BuildConfig.DEBUG) {
            return defaultNormalized
        }
        return getBaseUrlOverride() ?: defaultNormalized
    }

    companion object {
        private const val PREFS_NAME = "dev_server_config"
        private const val KEY_BASE_URL = "dev_base_url"
        private const val KEY_DEVICE_ID = "dev_device_id"

        internal fun normalizeHttpUrlOrNull(raw: String): String? {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) return null
            val withScheme = if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
                trimmed
            } else {
                "http://$trimmed"
            }
            val parsed = runCatching { java.net.URI(withScheme) }.getOrNull() ?: return null
            val scheme = parsed.scheme?.lowercase() ?: return null
            val host = parsed.host?.takeIf(String::isNotBlank) ?: return null
            if (scheme != "http" && scheme != "https") return null
            val portSuffix = if (parsed.port != -1) ":${parsed.port}" else ""
            return "$scheme://$host$portSuffix/"
        }

        private fun ensureTrailingSlash(url: String): String =
            if (url.endsWith("/")) url else "$url/"
    }
}
