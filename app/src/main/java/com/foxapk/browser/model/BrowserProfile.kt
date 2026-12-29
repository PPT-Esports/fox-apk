package com.foxapk.browser.model

data class BrowserProfile(
    val id: String,
    val name: String,
    val userAgent: String,
    val homeUrl: String = "https://www.google.com",
    val isDesktopMode: Boolean = false
)

data class UserAgentPreset(
    val label: String,
    val value: String,
    val isDesktop: Boolean
)
