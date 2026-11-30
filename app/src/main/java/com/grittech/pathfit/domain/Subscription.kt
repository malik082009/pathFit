package com.grittech.pathfit.domain

import kotlin.math.ceil

/** What the backend says about the user's plan. Times are epoch milliseconds, null when unknown. */
data class Entitlement(
    /** none | trialing | active | grace | canceled | expired (anything else is treated as active). */
    val status: String = "none",
    val trialStartedAtMs: Long? = null,
    val trialEndsAtMs: Long? = null,
    val periodEndMs: Long? = null,
    val productId: String? = null,
    val autoRenewing: Boolean = false,
)

/** Decides what the user may do. Pure so it can be unit-tested; the server remains the authority. */
object SubscriptionRules {
    const val TRIAL_DAYS = 7
    const val PRODUCT_MONTHLY = "fitpath_premium_monthly"
    const val PRODUCT_YEARLY = "fitpath_premium_yearly"
    val productIds = listOf(PRODUCT_MONTHLY, PRODUCT_YEARLY)

    private const val DAY_MS = 24L * 60 * 60 * 1000

    enum class Access {
        /** Paid and in good standing. */
        Subscribed,
        /** Inside the free trial. */
        Trial,
        /** Trial or subscription ended: new logging is locked. */
        Blocked,
    }

    data class State(
        val access: Access,
        /** Whole days left in the trial (rounded up), when known. */
        val trialDaysLeft: Int? = null,
        val inGracePeriod: Boolean = false,
        val willRenew: Boolean = false,
        /** When access stops (trial end, or end of a cancelled period). Null when there is no known limit. */
        val endsAtMs: Long? = null,
    ) {
        val canLog get() = access != Access.Blocked
    }

    /**
     * [localTrialStartMs] is the device's record of when onboarding finished. It is only a fallback for
     * the moments before the backend reports its own trial dates.
     */
    fun evaluate(e: Entitlement, localTrialStartMs: Long?, nowMs: Long): State {
        when (e.status.lowercase()) {
            "active", "premium", "annual", "monthly" ->
                return State(Access.Subscribed, willRenew = e.autoRenewing)
            "grace" -> return State(Access.Subscribed, inGracePeriod = true, willRenew = e.autoRenewing)
            "canceled", "cancelled" -> {
                val end = e.periodEndMs
                return if (end != null && nowMs < end) State(Access.Subscribed, willRenew = false, endsAtMs = end) else State(Access.Blocked)
            }
            "expired" -> return State(Access.Blocked)
        }
        // "trialing", "none", "" and unknown values: judge by trial dates.
        val start = e.trialStartedAtMs ?: localTrialStartMs
        val end = e.trialEndsAtMs ?: start?.plus(TRIAL_DAYS * DAY_MS)
        return when {
            end == null -> State(Access.Trial) // new user, dates not reported yet: never lock them out
            nowMs < end -> State(
                Access.Trial,
                trialDaysLeft = ceil((end - nowMs).toDouble() / DAY_MS).toInt().coerceAtLeast(1),
                endsAtMs = end,
            )
            else -> State(Access.Blocked)
        }
    }

    /** Savings of the yearly plan versus paying monthly for 12 months, as a whole percent (0 when unknown). */
    fun yearlySavingsPercent(monthlyMicros: Long?, yearlyMicros: Long?): Int {
        if (monthlyMicros == null || yearlyMicros == null || monthlyMicros <= 0) return 0
        val full = monthlyMicros * 12
        if (yearlyMicros >= full) return 0
        return (((full - yearlyMicros) * 100.0) / full).toInt()
    }

    /** Accepts ISO-8601 strings, epoch seconds/millis, or Firestore-style {seconds}/{_seconds} maps. */
    fun parseTime(value: Any?): Long? = when (value) {
        null -> null
        is Number -> value.toLong().let { if (it in 1..99_999_999_999L) it * 1000 else it }.takeIf { it > 0 }
        is String -> parseIso(value)
        is Map<*, *> -> (value["seconds"] ?: value["_seconds"])?.let { (it as? Number)?.toLong()?.times(1000) }
        else -> null
    }

    private fun parseIso(text: String): Long? {
        val patterns = listOf("yyyy-MM-dd'T'HH:mm:ss.SSSXXX", "yyyy-MM-dd'T'HH:mm:ssXXX", "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", "yyyy-MM-dd'T'HH:mm:ss'Z'")
        for (p in patterns) {
            val fmt = java.text.SimpleDateFormat(p, java.util.Locale.US).apply {
                timeZone = java.util.TimeZone.getTimeZone("UTC")
                isLenient = false
            }
            val parsed = runCatching { fmt.parse(text.trim()) }.getOrNull()
            if (parsed != null) return parsed.time
        }
        return null
    }

    fun fromMap(map: Map<String, Any?>): Entitlement = Entitlement(
        status = (map["subscriptionStatus"] as? String) ?: (map["status"] as? String) ?: "none",
        trialStartedAtMs = parseTime(map["trialStartedAt"]),
        trialEndsAtMs = parseTime(map["trialEndsAt"]),
        periodEndMs = parseTime(map["currentPeriodEnd"]),
        productId = map["productId"] as? String,
        autoRenewing = map["autoRenewing"] as? Boolean ?: false,
    )
}
