package com.foxapk.browser.ua

import com.foxapk.browser.model.UserAgentPreset

object UserAgentManager {

    val defaultPresets: List<UserAgentPreset> = listOf(
        UserAgentPreset(
            label = "Android Chrome (Mobile)",
            value = "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36",
            isDesktop = false
        ),
        UserAgentPreset(
            label = "Windows Chrome (Desktop)",
            value = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36",
            isDesktop = true
        ),
        UserAgentPreset(
            label = "macOS Safari (Desktop)",
            value = "Mozilla/5.0 (Macintosh; Intel Mac OS X 14_7) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/18.0 Safari/605.1.15",
            isDesktop = true
        ),
        UserAgentPreset(
            label = "Linux Firefox (Desktop)",
            value = "Mozilla/5.0 (X11; Linux x86_64; rv:132.0) Gecko/20100101 Firefox/132.0",
            isDesktop = true
        ),
        UserAgentPreset(
            label = "iPhone Safari (Mobile)",
            value = "Mozilla/5.0 (iPhone; CPU iPhone OS 18_0 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/18.0 Mobile/15E148 Safari/604.1",
            isDesktop = false
        )
    )

    fun nextRotatedUserAgent(
        currentUa: String,
        customUserAgents: List<String>
    ): String {
        val pool = (defaultPresets.map { it.value } + customUserAgents)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
        if (pool.isEmpty()) return defaultPresets.first().value
        val currentIndex = pool.indexOf(currentUa)
        val nextIndex = if (currentIndex == -1) 0 else (currentIndex + 1) % pool.size
        return pool[nextIndex]
    }

    fun isDesktopUserAgent(ua: String): Boolean {
        val lower = ua.lowercase()
        return !lower.contains("mobile") &&
            (lower.contains("windows nt") ||
                lower.contains("macintosh") ||
                lower.contains("x11; linux"))
    }
}
