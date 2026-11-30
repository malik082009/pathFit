package com.grittech.pathfit.data

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

/** Applies the user's chosen language to a [Context]. Call from `attachBaseContext`. */
object LocaleHelper {
    fun wrap(base: Context): Context {
        val tag = SettingsStore.savedLanguage(base)
        if (tag == "system" || tag.isBlank()) return base
        val locale = Locale.forLanguageTag(tag)
        Locale.setDefault(locale)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        return base.createConfigurationContext(config)
    }

    fun isRtl(tag: String): Boolean = tag == "ar" || tag == "ur"
}
