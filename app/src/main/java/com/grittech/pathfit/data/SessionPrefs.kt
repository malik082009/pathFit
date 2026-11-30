package com.grittech.pathfit.data

import android.content.Context

/** Small per-install flags that do not belong to a user profile. */
class SessionPrefs(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("fitpath_session", Context.MODE_PRIVATE)

    /**
     * True only while the user explicitly chose "review my profile". A returning user whose server
     * profile is complete must go straight to Home, so this defaults to false.
     */
    var forceOnboarding: Boolean
        get() = prefs.getBoolean(KEY_FORCE_ONBOARDING, false)
        set(value) = prefs.edit().putBoolean(KEY_FORCE_ONBOARDING, value).apply()

    /** When onboarding finished on this device; fallback for the trial clock until the backend reports its own. */
    var trialStartMs: Long
        get() = prefs.getLong(KEY_TRIAL_START, 0L)
        set(value) = prefs.edit().putLong(KEY_TRIAL_START, value).apply()

    companion object {
        private const val KEY_FORCE_ONBOARDING = "force_onboarding"
        private const val KEY_TRIAL_START = "trial_start_ms"
    }
}
