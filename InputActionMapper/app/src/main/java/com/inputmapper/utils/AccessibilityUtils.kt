package com.inputmapper.utils

import android.content.Context
import android.provider.Settings
import android.text.TextUtils
import com.inputmapper.services.InputMapperAccessibilityService

/** Helpers for checking whether the accessibility service is enabled by the user. */
object AccessibilityUtils {

    /**
     * Returns true when [InputMapperAccessibilityService] is currently enabled in the system
     * Accessibility settings. This is the reliable, permission-free way to know the service is live.
     */
    fun isServiceEnabled(context: Context): Boolean {
        val expected = "${context.packageName}/${InputMapperAccessibilityService::class.java.name}"
        val enabledServices = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
        ) ?: return false

        val splitter = TextUtils.SimpleStringSplitter(':')
        splitter.setString(enabledServices)
        while (splitter.hasNext()) {
            if (splitter.next().equals(expected, ignoreCase = true)) return true
        }
        return false
    }
}
