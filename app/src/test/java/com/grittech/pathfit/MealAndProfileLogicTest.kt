package com.grittech.pathfit

import com.grittech.pathfit.domain.PaceLogic
import com.grittech.pathfit.domain.PlaceResolver
import com.grittech.pathfit.domain.PortionMath
import com.grittech.pathfit.domain.ProfileRules
import com.grittech.pathfit.domain.WeightRules
import com.grittech.pathfit.model.OnboardingDraft
import com.grittech.pathfit.model.RecipeDraft
import com.grittech.pathfit.model.RecipeLine
import com.grittech.pathfit.ui.components.LegalCopy
import com.grittech.pathfit.ui.components.SyncCopy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MealAndProfileLogicTest {
    @Test
    fun karahi120gIsHalfServingAnd205Kcal() {
        // Acceptance check: 240 g serving at 410 kcal.
        val portion = PortionMath.gramsToPortion(120.0, 240.0)
        assertEquals(0.5, portion, 0.0001)
        assertEquals(205, (410 * portion).toInt())
        assertEquals(120, PortionMath.portionToGrams(portion, 240.0))
        assertEquals("½ serving", PortionMath.servingsText(portion))
    }

    @Test
    fun portionLabelsAreReadable() {
        assertEquals("1½", PortionMath.label(1.5))
        assertEquals("2", PortionMath.label(2.0))
        assertEquals("1.2", PortionMath.label(1.2))
        assertEquals("2 servings", PortionMath.servingsText(2.0))
    }

    @Test
    fun blockedIngredientQuantitiesAreRejected() {
        assertNotNull(PortionMath.quantityError("", "g"))
        assertNotNull(PortionMath.quantityError("0", "g"))
        assertNotNull(PortionMath.quantityError("abc", "g"))
        assertNotNull(PortionMath.quantityError("6", "kg"))
        assertNotNull(PortionMath.quantityError("5001", "g"))
        assertNull(PortionMath.quantityError("125", "g"))
        assertNull(PortionMath.quantityError("4", "oz"))
    }

    @Test
    fun unitConversionToGrams() {
        assertEquals(1000.0, PortionMath.toGrams(1.0, "kg"), 0.001)
        assertEquals(28.3495, PortionMath.toGrams(1.0, "oz"), 0.001)
        assertEquals(50.0, PortionMath.toGrams(50.0, "g"), 0.001)
    }

    @Test
    fun recipeLineScalingIsProportional() {
        assertEquals(400.0, PortionMath.scaleLine(200.0, 100.0, 200.0), 0.001)
        assertEquals(200.0, PortionMath.scaleLine(200.0, 0.0, 300.0), 0.001)
    }

    @Test
    fun wholeBatchRecipeDividesByServings() {
        val lines = listOf(RecipeLine("a", "Rice", 400.0, 800.0, 16.0, 176.0, 2.0))
        val perServing = RecipeDraft(name = "x", lines = lines, basis = "serving", servings = 4)
        val batch = RecipeDraft(name = "x", lines = lines, basis = "batch", servings = 4)
        assertEquals(800.0, perServing.perServingKcal, 0.001)
        assertEquals(200.0, batch.perServingKcal, 0.001)
        assertEquals(100.0, batch.perServingGrams, 0.001)
    }

    @Test
    fun weightGoalMustMatchGoalDirection() {
        val lose = OnboardingDraft(goal = "lose", weightKg = 80.0, targetWeightKg = 85.0, heightCm = 175)
        assertFalse(WeightRules.check(lose).ok)
        val ok = lose.copy(targetWeightKg = 72.0)
        assertTrue(WeightRules.check(ok).ok)
        assertEquals(-8.0, WeightRules.check(ok).deltaKg, 0.001)
        val gain = OnboardingDraft(goal = "build_muscle", weightKg = 70.0, targetWeightKg = 65.0, heightCm = 175)
        assertFalse(WeightRules.check(gain).ok)
    }

    @Test
    fun underweightGoalGetsAWarning() {
        val draft = OnboardingDraft(goal = "lose", weightKg = 60.0, targetWeightKg = 50.0, heightCm = 175)
        val check = WeightRules.check(draft)
        assertTrue(check.ok)
        assertNotNull(check.warning)
    }

    @Test
    fun ageIsNullForBlankOrInvalidDob() {
        assertNull(ProfileRules.ageYears(""))
        assertNull(ProfileRules.ageYears("2020-13-45"))
        assertNotNull(ProfileRules.ageYears("1998-05-14"))
    }

    @Test
    fun otherGenderRequiresAFormulaBaseline() {
        assertNull(ProfileRules.formulaSex("", ""))
        assertNull(ProfileRules.formulaSex("other", ""))
        assertEquals("female", ProfileRules.formulaSex("other", "female"))
        assertEquals("male", ProfileRules.formulaSex("male", ""))
    }

    @Test
    fun countriesCoverTheWorldNotJustFour() {
        val all = PlaceResolver.countries()
        assertTrue(all.size > 150)
        assertEquals("United States", PlaceResolver.countryName("US"))
        assertEquals("US", PlaceResolver.supportedCountry("us"))
        assertNull(PlaceResolver.supportedCountry("ZZ"))
        assertEquals("Pakistan", PlaceResolver.searchCountries("pakis").first().name)
    }

    @Test
    fun regionCatalogOnlyForCountriesWeSeed() {
        assertTrue(PlaceResolver.hasRegionCatalog("PK"))
        assertFalse(PlaceResolver.hasRegionCatalog("US"))
    }

    @Test
    fun customPlaceKeepsTypedCityAndCountry() {
        val dubai = PlaceResolver.custom("Dubai", "AE")
        assertEquals("AE", dubai.countryCode)
        assertEquals("Dubai, United Arab Emirates", dubai.label)
        assertNull(dubai.regionKey)
        val lahore = PlaceResolver.custom("Lahore", "PK")
        assertEquals("pk-punjab", lahore.regionKey)
    }

    @Test
    fun syncBannerCopyCoversEveryState() {
        assertNull(SyncCopy.message(offline = false, pending = 0))
        assertTrue(SyncCopy.message(offline = true, pending = 0)!!.contains("offline", ignoreCase = true))
        assertTrue(SyncCopy.message(offline = true, pending = 2)!!.contains("2 changes"))
        assertEquals("Syncing 1 change…", SyncCopy.message(offline = false, pending = 1))
    }

    @Test
    fun disclaimerNeverClaimsMedicalAdviceOrCertification() {
        val all = listOf(LegalCopy.SHORT, LegalCopy.FULL, LegalCopy.ALLERGEN, LegalCopy.TARGETS).joinToString(" ")
        assertTrue(all.contains("not medical advice", ignoreCase = true))
        assertFalse(all.contains("HIPAA", ignoreCase = true))
        assertFalse(all.contains("clinically", ignoreCase = true))
    }

    @Test
    fun workoutMinutesScaleWithWeight() {
        val walk = PaceLogic.workouts.first { it.key == "walk" }
        val light = PaceLogic.minutesFor(walk, 60.0, 300)
        val heavy = PaceLogic.minutesFor(walk, 100.0, 300)
        assertTrue(light > heavy)
        val hiit = PaceLogic.workouts.first { it.key == "hiit" }
        assertTrue(PaceLogic.minutesFor(hiit, 80.0, 300) < PaceLogic.minutesFor(walk, 80.0, 300))
    }
}
