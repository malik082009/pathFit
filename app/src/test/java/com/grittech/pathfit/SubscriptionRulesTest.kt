package com.grittech.pathfit

import com.grittech.pathfit.domain.Entitlement
import com.grittech.pathfit.domain.SubscriptionRules
import com.grittech.pathfit.domain.SubscriptionRules.Access
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SubscriptionRulesTest {
    private val day = 24L * 60 * 60 * 1000
    private val start = 1_800_000_000_000L

    private fun eval(e: Entitlement, local: Long? = null, now: Long) = SubscriptionRules.evaluate(e, local, now)

    @Test
    fun trialLastsSevenDays() {
        assertEquals(7, SubscriptionRules.TRIAL_DAYS)
        val e = Entitlement(status = "trialing", trialStartedAtMs = start)
        assertEquals(7, eval(e, now = start).trialDaysLeft)
        assertEquals(5, eval(e, now = start + 2 * day + day / 2).trialDaysLeft)
        assertEquals(1, eval(e, now = start + 6 * day + day / 10).trialDaysLeft)
        assertTrue(eval(e, now = start + 7 * day - 1).canLog)
    }

    @Test
    fun trialEndsExactlyAtSevenDays() {
        val e = Entitlement(status = "trialing", trialStartedAtMs = start)
        val after = eval(e, now = start + 7 * day)
        assertEquals(Access.Blocked, after.access)
        assertFalse(after.canLog)
    }

    @Test
    fun backendTrialEndWinsOverTheLocalClock() {
        val e = Entitlement(status = "trialing", trialEndsAtMs = start + 2 * day)
        // Local start says the trial would still run, but the server's end date is earlier.
        val state = eval(e, local = start, now = start + 3 * day)
        assertEquals(Access.Blocked, state.access)
    }

    @Test
    fun localClockIsOnlyAFallback() {
        val e = Entitlement(status = "none")
        assertEquals(Access.Trial, eval(e, local = start, now = start + day).access)
        assertEquals(Access.Blocked, eval(e, local = start, now = start + 8 * day).access)
    }

    @Test
    fun unknownTrialDatesNeverLockANewUserOut() {
        val state = eval(Entitlement(status = "none"), local = null, now = start)
        assertEquals(Access.Trial, state.access)
        assertNull(state.trialDaysLeft)
        assertTrue(state.canLog)
    }

    @Test
    fun paidStatesGiveFullAccess() {
        assertEquals(Access.Subscribed, eval(Entitlement(status = "active", autoRenewing = true), now = start).access)
        assertTrue(eval(Entitlement(status = "active", autoRenewing = true), now = start).willRenew)
        val grace = eval(Entitlement(status = "grace"), now = start)
        assertEquals(Access.Subscribed, grace.access)
        assertTrue(grace.inGracePeriod)
    }

    @Test
    fun cancelledKeepsAccessUntilThePeriodEnds() {
        val e = Entitlement(status = "canceled", periodEndMs = start + 10 * day)
        val during = eval(e, now = start + 5 * day)
        assertEquals(Access.Subscribed, during.access)
        assertFalse(during.willRenew)
        assertEquals(start + 10 * day, during.endsAtMs)
        assertEquals(Access.Blocked, eval(e, now = start + 11 * day).access)
    }

    @Test
    fun expiredIsBlockedEvenInsideAnOldTrialWindow() {
        val e = Entitlement(status = "expired", trialStartedAtMs = start)
        assertEquals(Access.Blocked, eval(e, now = start + day).access)
    }

    @Test
    fun yearlySavingsPercent() {
        assertEquals(33, SubscriptionRules.yearlySavingsPercent(5_000_000, 40_000_000))
        assertEquals(0, SubscriptionRules.yearlySavingsPercent(5_000_000, 60_000_000))
        assertEquals(0, SubscriptionRules.yearlySavingsPercent(null, 40_000_000))
        assertEquals(0, SubscriptionRules.yearlySavingsPercent(0, 40_000_000))
    }

    @Test
    fun parsesEveryTimeFormatTheBackendMightSend() {
        val withMillis = SubscriptionRules.parseTime("2026-12-07T10:00:00.000Z")
        val without = SubscriptionRules.parseTime("2026-12-07T10:00:00Z")
        assertEquals(withMillis, without)
        assertEquals(3_600_000L, SubscriptionRules.parseTime("2026-12-07T11:00:00Z")!! - without!!)
        assertEquals(1_700_000_000_000L, SubscriptionRules.parseTime(1_700_000_000))
        assertEquals(1_700_000_000_000L, SubscriptionRules.parseTime(1_700_000_000_000L))
        assertEquals(1_700_000_000_000L, SubscriptionRules.parseTime(mapOf("seconds" to 1_700_000_000L)))
        assertNull(SubscriptionRules.parseTime("not a date"))
        assertNull(SubscriptionRules.parseTime(null))
    }

    @Test
    fun buildsAnEntitlementFromTheBackendMap() {
        val e = SubscriptionRules.fromMap(
            mapOf(
                "subscriptionStatus" to "trialing",
                "trialEndsAt" to "2026-12-07T10:00:00Z",
                "productId" to SubscriptionRules.PRODUCT_YEARLY,
                "autoRenewing" to true,
            ),
        )
        assertEquals("trialing", e.status)
        assertEquals(SubscriptionRules.parseTime("2026-12-07T10:00:00Z"), e.trialEndsAtMs)
        assertEquals(SubscriptionRules.PRODUCT_YEARLY, e.productId)
        assertTrue(e.autoRenewing)
        assertEquals("none", SubscriptionRules.fromMap(emptyMap()).status)
    }
}
