package com.foxapk.browser.storage

import android.content.Context
import android.webkit.CookieManager
import com.foxapk.browser.model.BrowserProfile
import com.foxapk.browser.ua.UserAgentManager
import org.json.JSONArray
import org.json.JSONObject

class ProfileStore(context: Context) {

    private val prefs = context.getSharedPreferences("fox_apk_profiles", Context.MODE_PRIVATE)

    fun loadProfiles(): List<BrowserProfile> {
        val raw = prefs.getString(KEY_PROFILES, null)
        if (raw.isNullOrBlank()) {
            val initial = listOf(
                BrowserProfile(
                    id = "profile_1",
                    name = "Profile 1",
                    userAgent = UserAgentManager.defaultPresets.first().value,
                    isDesktopMode = false
                ),
                BrowserProfile(
                    id = "profile_2",
                    name = "Profile 2 (Desktop)",
                    userAgent = UserAgentManager.defaultPresets[1].value,
                    isDesktopMode = true
                )
            )
            saveProfiles(initial)
            return initial
        }
        val array = JSONArray(raw)
        val result = mutableListOf<BrowserProfile>()
        for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            result.add(
                BrowserProfile(
                    id = obj.getString("id"),
                    name = obj.getString("name"),
                    userAgent = obj.getString("userAgent"),
                    homeUrl = obj.optString("homeUrl", "https://www.google.com"),
                    isDesktopMode = obj.optBoolean("isDesktopMode", false)
                )
            )
        }
        return result
    }

    fun saveProfiles(profiles: List<BrowserProfile>) {
        val array = JSONArray()
        profiles.forEach { profile ->
            array.put(
                JSONObject().apply {
                    put("id", profile.id)
                    put("name", profile.name)
                    put("userAgent", profile.userAgent)
                    put("homeUrl", profile.homeUrl)
                    put("isDesktopMode", profile.isDesktopMode)
                }
            )
        }
        prefs.edit().putString(KEY_PROFILES, array.toString()).apply()
    }

    fun loadActiveProfileId(defaultId: String): String =
        prefs.getString(KEY_ACTIVE_PROFILE_ID, defaultId) ?: defaultId

    fun saveActiveProfileId(id: String) {
        prefs.edit().putString(KEY_ACTIVE_PROFILE_ID, id).apply()
    }

    fun loadCustomUserAgents(): List<String> {
        val raw = prefs.getString(KEY_CUSTOM_UAS, null) ?: return emptyList()
        val array = JSONArray(raw)
        return List(array.length()) { index -> array.getString(index) }
    }

    fun saveCustomUserAgents(list: List<String>) {
        val array = JSONArray(list)
        prefs.edit().putString(KEY_CUSTOM_UAS, array.toString()).apply()
    }

    fun isAutoRotateEnabled(): Boolean = prefs.getBoolean(KEY_AUTO_ROTATE, false)

    fun setAutoRotateEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_ROTATE, enabled).apply()
    }

    fun saveCookiesForProfile(profileId: String, url: String) {
        val cookies = CookieManager.getInstance().getCookie(url).orEmpty()
        prefs.edit().putString("cookies_$profileId", cookies).apply()
    }

    fun restoreCookiesForProfile(profileId: String, url: String) {
        val cookieManager = CookieManager.getInstance()
        cookieManager.removeAllCookies(null)
        val saved = prefs.getString("cookies_$profileId", "").orEmpty()
        if (saved.isNotBlank()) {
            saved.split(";").forEach { item ->
                val trimmed = item.trim()
                if (trimmed.isNotEmpty()) {
                    cookieManager.setCookie(url, trimmed)
                }
            }
        }
        cookieManager.flush()
    }

    fun clearProfileCookies(profileId: String) {
        prefs.edit().remove("cookies_$profileId").apply()
        CookieManager.getInstance().removeAllCookies(null)
        CookieManager.getInstance().flush()
    }

    companion object {
        private const val KEY_PROFILES = "profiles_json"
        private const val KEY_ACTIVE_PROFILE_ID = "active_profile_id"
        private const val KEY_CUSTOM_UAS = "custom_uas_json"
        private const val KEY_AUTO_ROTATE = "auto_rotate_ua"
    }
}
