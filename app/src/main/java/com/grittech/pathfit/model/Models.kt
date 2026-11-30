package com.grittech.pathfit.model

import com.grittech.pathfit.domain.Entitlement

data class OnboardingDraft(
    val onboardingStep: String = "about_you",
    val displayName: String = "",
    val countryCode: String = "",
    val regionKey: String? = null,
    val locationLabel: String = "",
    val dateOfBirth: String = "",
    /** UI identity choice: male | female | other (blank until chosen). */
    val gender: String = "",
    /** Baseline used by the calorie formula; backend accepts male | female only. */
    val sexAtBirth: String = "",
    val heightCm: Int = 178,
    val heightUnit: String = "cm",
    /** Display preference only; weights are always stored in kg. */
    val weightUnit: String = "kg",
    val weightKg: Double = 78.5,
    val targetWeightKg: Double = 72.0,
    val activityLevel: String = "moderate",
    val goal: String = "lose",
    val weeklyPaceKg: Double = 0.5,
    val allergenFlags: List<String> = emptyList(),
    val dietTypes: List<String> = emptyList(),
    val conditionKeys: List<String> = emptyList(),
    val timezone: String = "Asia/Karachi",
    val schemaVersion: Int = 1,
)

data class RegionOption(
    val label: String,
    val countryCode: String,
    val regionKey: String?,
)

data class Targets(
    val status: String = "incomplete",
    val blockReasons: List<String> = emptyList(),
    val calorieTarget: Int? = null,
    val rawCalorieTarget: Int? = null,
    val floorApplied: Boolean = false,
    val adjustments: List<String> = emptyList(),
    val goalEffective: String? = null,
    val goalRequested: String? = null,
    val proteinG: Int? = null,
    val carbsG: Int? = null,
    val fatG: Int? = null,
    val proteinPct: Int? = null,
    val carbsPct: Int? = null,
    val fatPct: Int? = null,
    val bmr: Double? = null,
    val tdee: Double? = null,
    val activityMultiplier: Double? = null,
    val goalDelta: Double? = null,
    val appliedGoalDelta: Double? = null,
    val weeklyPaceKg: Double? = null,
    val method: String? = null,
    val clinicalPending: Boolean = false,
)

data class PreviewUi(
    val active: Boolean,
    val blockMessage: String?,
    val heroKcal: Int?,
    val subtitle: String,
    val bmr: Int?,
    val tdee: Int?,
    val delta: Int?,
    val deltaLabel: String,
    val deltaCaption: String,
    val proteinG: Int?,
    val carbsG: Int?,
    val fatG: Int?,
    val proteinPct: Int,
    val carbsPct: Int,
    val fatPct: Int,
    val clinicalPending: Boolean,
    val floorCapped: Boolean,
)

data class BootstrapResult(
    val uid: String,
    val onboardingStatus: String,
    val subscriptionStatus: String,
    val entitlement: Entitlement = Entitlement(),
)

data class CommonItem(
    val dishId: String,
    val nameEn: String,
    val defaultPortion: Double,
    val estimateKcal: Int,
    val unit: String,
    val proteinG: Double = 0.0,
    val carbsG: Double = 0.0,
    val fatG: Double = 0.0,
    val addedFatKcal: Double = 0.0,
    /** Grams in one [unit], when the catalog provides it. */
    val servingGrams: Double? = null,
)

data class CommonCard(
    val templateId: String,
    val nameEn: String,
    val nameUr: String? = null,
    val items: List<CommonItem>,
    val mealSlot: String,
    val source: String = "country",
)

data class DishHit(
    val dishId: String,
    val nameEn: String,
    val detail: String,
    val kcal: Double,
    val proteinG: Double,
    val carbsG: Double,
    val fatG: Double,
    val addedFatKcal: Double = 0.0,
    val tags: List<String> = emptyList(),
    val searchAliases: List<String> = emptyList(),
    val preps: List<String> = emptyList(),
    val unit: String = "serving",
    val slug: String = "",
    /** Grams in one serving; null when the catalog has no gram weight for this dish. */
    val servingGrams: Double? = null,
)

data class IngredientHit(
    val id: String,
    val nameEn: String,
    val detail: String,
    val category: String,
    val kcalPer100g: Double,
    val proteinPer100g: Double,
    val carbsPer100g: Double,
    val fatPer100g: Double,
)

data class PlateItem(
    val key: String,
    val dishId: String? = null,
    val userRecipeId: String? = null,
    val name: String,
    val detail: String = "",
    val portion: Double = 1.0,
    val unit: String = "serving",
    val kcalPerServing: Double = 0.0,
    val proteinPer: Double = 0.0,
    val carbsPer: Double = 0.0,
    val fatPer: Double = 0.0,
    val addedFatKcal: Double = 0.0,
    val oilLevel: String? = null,
    val prep: String? = null,
    val servingGrams: Double? = null,
)

data class CustomMealDraft(
    val mealSlot: String = "breakfast",
    val name: String = "Custom Nashta Plate",
    val items: List<PlateItem> = emptyList(),
)

data class RecipeLine(
    val ingredientId: String,
    val name: String,
    val grams: Double,
    val kcal: Double,
    val proteinG: Double,
    val carbsG: Double,
    val fatG: Double,
)

data class RecipeDraft(
    /** Set when editing a saved recipe; null for a new one. */
    val id: String? = null,
    val name: String = "",
    val mealSlot: String = "lunch",
    val lines: List<RecipeLine> = emptyList(),
    /** "serving": amounts are for one serving. "batch": amounts are for the whole pot. */
    val basis: String = "serving",
    val servings: Int = 1,
    val batchGrams: Double? = null,
) {
    private val divisor get() = if (basis == "batch") servings.coerceAtLeast(1) else 1
    val perServingKcal get() = lines.sumOf { it.kcal } / divisor
    val perServingProtein get() = lines.sumOf { it.proteinG } / divisor
    val perServingCarbs get() = lines.sumOf { it.carbsG } / divisor
    val perServingFat get() = lines.sumOf { it.fatG } / divisor
    val perServingGrams get() = lines.sumOf { it.grams } / divisor
}

data class UsualItem(
    val dishId: String? = null,
    val userRecipeId: String? = null,
    val name: String = "",
    val portion: Double = 1.0,
    val oilLevel: String? = null,
    val unit: String = "serving",
    val count: Double = 1.0,
    val kcalPerServing: Double = 0.0,
    val proteinPer: Double = 0.0,
    val carbsPer: Double = 0.0,
    val fatPer: Double = 0.0,
    val addedFatKcal: Double = 0.0,
)

data class UsualMeal(
    val id: String,
    val mealSlot: String,
    val name: String,
    val items: List<UsualItem>,
    val pinned: Boolean,
    val status: String,
    val lastUsedAt: Long,
    val source: String,
    val templateId: String?,
)

data class MealLog(
    val id: String,
    val dayKey: String,
    val mealSlot: String,
    val status: String,
    val title: String,
    val kcal: Int,
    val proteinG: Double,
    val carbsG: Double,
    val fatG: Double,
    val loggedAt: Long,
    val deleted: Boolean,
    val usualMealId: String?,
)

data class MealEpisode(
    val key: String,
    val mealSlot: String,
    val title: String,
    val loggedAt: Long,
    val kcal: Int,
    val proteinG: Double,
    val carbsG: Double,
    val fatG: Double,
    val status: String,
    val usualMealId: String?,
    val lines: List<MealLog>,
)

data class StatsHorizon(val label: String, val days: Int)

data class DayEnergy(
    val dayKey: String,
    val kcal: Int,
    val proteinG: Double,
    val carbsG: Double,
    val fatG: Double,
    val waterMl: Int,
    val logged: Boolean,
)

data class StatsRollup(
    val dayKeys: List<String>,
    val days: List<DayEnergy>,
    val daysLogged: Int,
    val daysMet: Int,
    val waterDaysMet: Int,
    val meanKcal: Int?,
    val netDeficit: Int?,
    val meanProtein: Double?,
    val meanCarbs: Double?,
    val meanFat: Double?,
    val stabilityScore: Int,
    val stabilityLetter: String,
    val oilLightPct: Int,
    val oilNormalPct: Int,
    val oilRichPct: Int,
)

data class MacroTotals(
    val kcal: Int = 0,
    val proteinG: Double = 0.0,
    val carbsG: Double = 0.0,
    val fatG: Double = 0.0,
)

enum class HomeTab { Today, Diary, Usuals, Profile }

enum class PickerMode { AddToPlate, LogOnce, AddToRecipe }

data class ExerciseLog(
    val id: String,
    val dayKey: String,
    val type: String,
    val minutes: Int,
    val kcal: Int,
    val loggedAt: Long,
    val note: String = "",
    val deleted: Boolean = false,
)

data class SleepLog(
    val id: String,
    /** Day the sleep ended (wake-up day). */
    val dayKey: String,
    val bedtimeAt: Long,
    val wakeAt: Long,
    val hours: Double,
    /** 1 (poor) to 5 (great); 0 when not rated. */
    val quality: Int = 0,
    val deleted: Boolean = false,
)

/** Everything logged across a date range, used for the history screen and data export. */
data class HistoryData(
    val startKey: String,
    val endKey: String,
    val meals: List<MealLog> = emptyList(),
    val waterMlByDay: Map<String, Int> = emptyMap(),
    val exercise: List<ExerciseLog> = emptyList(),
    val sleep: List<SleepLog> = emptyList(),
)
