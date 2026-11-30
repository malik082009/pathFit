package com.grittech.pathfit.ui

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.firestore.ListenerRegistration
import com.grittech.pathfit.data.AppSettings
import com.grittech.pathfit.R
import com.grittech.pathfit.billing.BillingManager
import com.grittech.pathfit.billing.PlanOffer
import com.grittech.pathfit.billing.PurchaseEvent
import com.grittech.pathfit.domain.Entitlement
import com.grittech.pathfit.domain.SubscriptionRules
import com.grittech.pathfit.data.FitPathRepository
import com.grittech.pathfit.data.LocaleHelper
import com.grittech.pathfit.data.SettingsStore
import com.grittech.pathfit.data.TodayStore
import com.grittech.pathfit.data.FriendlyErrors
import com.grittech.pathfit.data.Outcome
import com.grittech.pathfit.domain.CoachEngine
import com.grittech.pathfit.domain.DayClock
import com.grittech.pathfit.domain.ExerciseCatalog
import com.grittech.pathfit.domain.ExportBuilder
import com.grittech.pathfit.domain.SleepRules
import com.grittech.pathfit.domain.TodaySnapshot
import com.grittech.pathfit.notify.Notifier
import com.grittech.pathfit.notify.ReminderScheduler
import com.grittech.pathfit.widget.LogWidgetProvider
import com.grittech.pathfit.domain.DishSearch
import com.grittech.pathfit.domain.PaceLogic
import com.grittech.pathfit.domain.PlaceResolver
import com.grittech.pathfit.domain.PortionMath
import com.grittech.pathfit.domain.ProfileRules
import com.grittech.pathfit.domain.WeightRules
import com.grittech.pathfit.model.CommonCard
import com.grittech.pathfit.model.CustomMealDraft
import com.grittech.pathfit.model.DishHit
import com.grittech.pathfit.model.ExerciseLog
import com.grittech.pathfit.model.HistoryData
import com.grittech.pathfit.model.SleepLog
import com.grittech.pathfit.model.HomeTab
import com.grittech.pathfit.model.IngredientHit
import com.grittech.pathfit.model.MealLog
import com.grittech.pathfit.model.OnboardingDraft
import com.grittech.pathfit.model.PickerMode
import com.grittech.pathfit.model.PlateItem
import com.grittech.pathfit.model.RecipeDraft
import com.grittech.pathfit.model.RecipeLine
import com.grittech.pathfit.model.Targets
import com.grittech.pathfit.model.UsualItem
import com.grittech.pathfit.model.UsualMeal
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.TimeZone
import java.util.UUID
import kotlin.math.roundToInt

sealed interface NavCommand {
    data class To(val route: String, val clear: Boolean = false) : NavCommand
}

object Routes {
    const val Splash = "splash"
    const val SignIn = "sign_in"
    const val About = "about"
    const val Biometrics = "biometrics"
    const val Activity = "activity"
    const val Weight = "weight"
    const val Pace = "pace"
    const val Diet = "diet"
    const val Preview = "preview"
    const val Staples = "staples"
    const val BuildMeal = "build_meal"
    const val Dishes = "dishes"
    const val Ingredients = "ingredients"
    const val Recipe = "recipe"
    const val Home = "home"
    const val QuickLog = "quick_log"
    const val Stats = "stats"
    const val Habits = "habits"
    const val Settings = "settings"
    const val Exercise = "exercise_log"
    const val Sleep = "sleep_log"
    const val History = "history"
    const val Help = "help"
    const val Paywall = "paywall"
}

data class FitUiState(
    val busy: Boolean = false,
    val error: String? = null,
    val agreed: Boolean = true,
    val splashError: String? = null,
    val draft: OnboardingDraft = OnboardingDraft(),
    val targets: Targets? = null,
    val entitlement: String = "none",
    val onboardingStatus: String = "pending",
    val dayKey: String = "",
    val selectedSlot: String = "lunch",
    val logs: List<MealLog> = emptyList(),
    val waterMl: Int = 0,
    val usuals: List<UsualMeal> = emptyList(),
    val staples: Map<String, List<CommonCard>> = emptyMap(),
    val staplesOffline: Boolean = false,
    val selectedTemplates: Set<String> = emptySet(),
    val custom: CustomMealDraft = CustomMealDraft(),
    val recipe: RecipeDraft = RecipeDraft(),
    val dishes: List<DishHit> = emptyList(),
    val dishQuery: String = "",
    val dishTag: String? = null,
    val selectedDishId: String? = null,
    val dishPortion: Double = 1.0,
    /** templateId → (item index → adjusted portion) for Everyday Staples. */
    val stapleAdjust: Map<String, Map<Int, Double>> = emptyMap(),
    /** Plate item key whose recipe is being edited; its card is replaced on save. */
    val recipeTargetKey: String? = null,
    val recipeLoading: Boolean = false,
    val dishPrep: String? = null,
    val ingredients: List<IngredientHit> = emptyList(),
    val ingredientQuery: String = "",
    val ingredientCategory: String = "all",
    val ingredientQty: String = "100",
    val ingredientUnit: String = "g",
    val selectedIngredientId: String? = null,
    val homeTab: HomeTab = HomeTab.Today,
    val pickerMode: PickerMode = PickerMode.AddToPlate,
    val snackbar: String? = null,
    val undoIds: List<String> = emptyList(),
    val showAdjust: Boolean = false,
    val adjustItems: List<UsualItem> = emptyList(),
    val coachTip: String? = null,
    val showBmrInfo: Boolean = false,
    val offline: Boolean = false,
    /** Changes stored on this device and waiting for the server. */
    val pendingSync: Int = 0,
    val exercise: List<ExerciseLog> = emptyList(),
    val sleep: List<SleepLog> = emptyList(),
    val settings: AppSettings = AppSettings(),
    /** Deep link from a notification or widget, consumed by the Home screen. */
    val pendingAction: String? = null,
    val history: HistoryData? = null,
    val historyLoading: Boolean = false,
    val historyDays: Int = 7,
    val exportBusy: Boolean = false,
    val entitlementInfo: Entitlement = Entitlement(),
    val plans: List<PlanOffer> = emptyList(),
    val plansLoading: Boolean = false,
    val plansUnavailable: Boolean = false,
    val billingBusy: Boolean = false,
    val billingMessage: String? = null,
)

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = FitPathRepository(app)
    private val _state = MutableStateFlow(FitUiState())
    val state = _state.asStateFlow()
    private val _nav = MutableSharedFlow<NavCommand>(extraBufferCapacity = 8)
    val nav = _nav.asSharedFlow()

    private var targetsReg: ListenerRegistration? = null
    private var insightsReg: ListenerRegistration? = null
    private var usualsReg: ListenerRegistration? = null
    private var logsReg: ListenerRegistration? = null
    private var drinksReg: ListenerRegistration? = null
    private var exerciseReg: ListenerRegistration? = null
    private var sleepReg: ListenerRegistration? = null
    private var boundDay: String? = null
    private var dishSearchJob: Job? = null

    init {
        repo.currentUid()?.let { attach(it, navigate = false) }
        viewModelScope.launch { repo.online.collect { on -> _state.update { it.copy(offline = !on) } } }
        viewModelScope.launch { repo.pendingWrites.collect { n -> _state.update { it.copy(pendingSync = n) } } }
    }

    fun clearError() = _state.update { it.copy(error = null, snackbar = null) }

    fun setAgreed(value: Boolean) = _state.update { it.copy(agreed = value) }

    fun onSplashFinished() {
        viewModelScope.launch {
            val uid = repo.currentUid()
            if (uid == null) {
                go(Routes.SignIn, clear = true)
                return@launch
            }
            when (val boot = repo.bootstrap()) {
                is Outcome.Err -> _state.update { it.copy(splashError = boot.message) }
                is Outcome.Ok -> {
                    _state.update {
                        it.copy(
                            splashError = null,
                            onboardingStatus = boot.value.onboardingStatus,
                            entitlement = boot.value.subscriptionStatus,
                            entitlementInfo = boot.value.entitlement,
                        )
                    }
                    attach(uid, navigate = false)
                    routeAfterAuth(boot.value.onboardingStatus)
                }
            }
        }
    }

    fun signIn(activity: android.app.Activity) {
        if (!_state.value.agreed) {
            _state.update { it.copy(error = "Agree to the Terms of Service and Privacy Policy.") }
            return
        }
        if (!repo.isOnline()) {
            _state.update { it.copy(error = FriendlyErrors.OFFLINE) }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(busy = true, error = null) }
            when (val signed = repo.signInWithGoogle(activity)) {
                is Outcome.Err -> _state.update {
                    // Dismissing the account chooser is a choice, not a failure.
                    it.copy(busy = false, error = signed.message.takeIf { m -> m != FriendlyErrors.CANCELLED })
                }
                is Outcome.Ok -> when (val boot = repo.bootstrap()) {
                    is Outcome.Err -> _state.update { it.copy(busy = false, error = boot.message) }
                    is Outcome.Ok -> {
                        val uid = repo.currentUid()
                        _state.update {
                            it.copy(
                                busy = false,
                                onboardingStatus = boot.value.onboardingStatus,
                                entitlement = boot.value.subscriptionStatus,
                                entitlementInfo = boot.value.entitlement,
                            )
                        }
                        if (uid != null) attach(uid, navigate = false)
                        routeAfterAuth(boot.value.onboardingStatus)
                    }
                }
            }
        }
    }

    fun signOut() {
        go(Routes.SignIn, clear = true)
        clearListeners()
        repo.signOut()
        clearLocalTracking()
        _state.value = FitUiState(settings = settingsStore.current)
    }

    fun deleteAccount(activity: android.app.Activity) {
        viewModelScope.launch {
            _state.update { it.copy(busy = true, error = null) }
            when (val result = repo.deleteAccount(activity)) {
                is Outcome.Err -> _state.update {
                    it.copy(busy = false, error = result.message.takeIf { m -> m != FriendlyErrors.CANCELLED })
                }
                is Outcome.Ok -> {
                    go(Routes.SignIn, clear = true)
                    clearListeners()
                    clearLocalTracking()
                    _state.value = FitUiState(busy = false, settings = settingsStore.current)
                }
            }
        }
    }

    private var draftSaveJob: Job? = null

    fun editDraft(block: (OnboardingDraft) -> OnboardingDraft) {
        val next = block(_state.value.draft)
        _state.update { it.copy(draft = next) }
        val uid = repo.currentUid() ?: return
        draftSaveJob?.cancel()
        draftSaveJob = viewModelScope.launch {
            delay(280)
            repo.drafts.save(uid, _state.value.draft)
        }
    }

    fun markStep(step: String) = editDraft { it.copy(onboardingStep = step) }

    fun openOnboarding() {
        repo.session.forceOnboarding = true
        editDraft { it.copy(onboardingStep = "about_you") }
        go(Routes.About, clear = true)
    }

    fun useDashboard() {
        repo.session.forceOnboarding = false
        go(Routes.Home, clear = true)
    }

    fun setGoal(goal: String) {
        editDraft { it.copy(goal = goal, weeklyPaceKg = PaceLogic.defaultPace(goal)) }
    }

    fun calculateTargets() {
        val draft = _state.value.draft
        val problem = validate(draft)
        if (problem != null) {
            _state.update { it.copy(error = problem) }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(busy = true, error = null) }
            when (val result = repo.completeOnboarding(draft.copy(onboardingStep = "preview"))) {
                is Outcome.Err -> _state.update { it.copy(busy = false, error = result.message) }
                is Outcome.Ok -> {
                    repo.session.forceOnboarding = false
                    editDraft { it.copy(onboardingStep = "preview") }
                    _state.update {
                        it.copy(
                            busy = false,
                            targets = result.value,
                            onboardingStatus = "complete",
                            entitlement = if (it.entitlement in setOf("none", "")) "trialing" else it.entitlement,
                            entitlementInfo = it.entitlementInfo.takeIf { e -> e.status !in setOf("none", "", "trialing") }
                                ?: it.entitlementInfo.copy(
                                    status = "trialing",
                                    trialStartedAtMs = it.entitlementInfo.trialStartedAtMs ?: startLocalTrial(),
                                ),
                        )
                    }
                    go(Routes.Preview, clear = true)
                }
            }
        }
    }

    fun openMealSetup() {
        go(Routes.Staples)
        loadStaples()
    }

    fun loadStaples() {
        viewModelScope.launch {
            _state.update { it.copy(busy = true, error = null) }
            repo.logRegionContext("loadStaples")
            when (val result = repo.suggestAll()) {
                is Outcome.Err -> _state.update { it.copy(busy = false, error = result.message) }
                is Outcome.Ok -> {
                    val offline = result.value.values.any { cards -> cards.any { it.source == "offline" } }
                    logStaplesGotVsShown("staplesScreen", result.value, showingLimit = null)
                    _state.update { it.copy(busy = false, staples = result.value, staplesOffline = offline || !repo.isOnline()) }
                }
            }
        }
    }

    fun toggleTemplate(id: String) {
        _state.update { state ->
            val next = state.selectedTemplates.toMutableSet()
            if (!next.add(id)) next.remove(id)
            state.copy(selectedTemplates = next)
        }
    }

    fun setStaplePortion(templateId: String, itemIndex: Int, portion: Double) {
        _state.update { state ->
            val perCard = state.stapleAdjust[templateId].orEmpty() + (itemIndex to PortionMath.clampPortion(portion))
            state.copy(stapleAdjust = state.stapleAdjust + (templateId to perCard))
        }
    }

    /** Card with any portion adjustments applied; kcal scales from the item's own per-portion energy. */
    fun adjustedCard(card: CommonCard): CommonCard {
        val adjust = _state.value.stapleAdjust[card.templateId] ?: return card
        return card.copy(
            items = card.items.mapIndexed { index, item ->
                val portion = adjust[index] ?: return@mapIndexed item
                val perPortion = if (item.defaultPortion > 0) item.estimateKcal / item.defaultPortion else item.estimateKcal.toDouble()
                item.copy(defaultPortion = portion, estimateKcal = (perPortion * portion).roundToInt())
            },
        )
    }

    fun saveStaples() {
        val selected = _state.value.staples.values.flatten()
            .filter { it.templateId in _state.value.selectedTemplates }
            .map { adjustedCard(it) }
        if (selected.isEmpty()) {
            go(Routes.Home, clear = true)
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(busy = true, error = null) }
            when (val result = repo.saveUsualFromCards(selected)) {
                is Outcome.Err -> _state.update { it.copy(busy = false, error = result.message) }
                is Outcome.Ok -> {
                    repo.session.forceOnboarding = false
                    _state.update { it.copy(busy = false, snackbar = logMessage("Saved ${result.value} usuals")) }
                    go(Routes.Home, clear = true)
                }
            }
        }
    }

    fun skipToToday() {
        repo.session.forceOnboarding = false
        go(Routes.Home, clear = true)
    }

    fun startCustom(slot: String) {
        val name = when (slot) {
            "breakfast" -> "Custom Nashta Plate"
            "lunch" -> "Custom Lunch Plate"
            "dinner" -> "Custom Dinner Plate"
            else -> "Custom Snack Plate"
        }
        _state.update { it.copy(custom = CustomMealDraft(mealSlot = slot, name = name, items = emptyList())) }
        go(Routes.BuildMeal)
    }

    fun editCustom(block: (CustomMealDraft) -> CustomMealDraft) {
        _state.update { it.copy(custom = block(it.custom)) }
    }

    fun openDishPicker(mode: PickerMode) {
        _state.update { it.copy(pickerMode = mode, dishQuery = "", dishTag = null, selectedDishId = null, dishPortion = 1.0) }
        go(Routes.Dishes)
        searchDishes("")
    }

    fun openQuickLog(slot: String? = null) {
        val chosen = slot ?: _state.value.selectedSlot
        _state.update { it.copy(selectedSlot = chosen) }
        ensureSlotSuggestions()
        go(Routes.QuickLog)
    }

    fun openStats() = go(Routes.Stats)

    fun openHabits() = go(Routes.Habits)

    fun toggleUsualPin(usualId: String) {
        val usual = _state.value.usuals.firstOrNull { it.id == usualId } ?: return
        viewModelScope.launch {
            when (val result = repo.setUsualPinned(usualId, !usual.pinned)) {
                is Outcome.Err -> _state.update { it.copy(error = result.message) }
                is Outcome.Ok -> Unit
            }
        }
    }

    fun skipPendingSlot(slot: String) {
        viewModelScope.launch {
            when (
                val result = repo.skipMealSlot(
                    _state.value.dayKey,
                    slot,
                    _state.value.draft.timezone,
                )
            ) {
                is Outcome.Err -> _state.update { it.copy(error = result.message) }
                is Outcome.Ok -> _state.update { it.copy(snackbar = "Skipped ${ProfileRules.slotTitle(slot)}") }
            }
        }
    }

    fun logCustomOnce() {
        if (!ensureAccess()) return
        val custom = _state.value.custom
        if (custom.items.isEmpty()) return
        viewModelScope.launch {
            _state.update { it.copy(busy = true, error = null) }
            val items = custom.items.map { plate ->
                UsualItem(
                    dishId = plate.dishId,
                    userRecipeId = plate.userRecipeId,
                    name = plate.name,
                    portion = plate.portion,
                    oilLevel = plate.oilLevel,
                    unit = plate.unit,
                    count = plate.portion,
                    kcalPerServing = plate.kcalPerServing,
                    proteinPer = plate.proteinPer,
                    carbsPer = plate.carbsPer,
                    fatPer = plate.fatPer,
                    addedFatKcal = plate.addedFatKcal,
                )
            }
            when (val result = repo.logItems(_state.value.dayKey, custom.mealSlot, custom.name, items, null)) {
                is Outcome.Err -> _state.update { it.copy(busy = false, error = result.message) }
                is Outcome.Ok -> {
                    _state.update {
                        it.copy(
                            busy = false,
                            undoIds = result.value,
                            snackbar = logMessage("Logged ${custom.name}"),
                        )
                    }
                    go(Routes.Home, clear = true)
                }
            }
        }
    }

    fun editUsualBlueprint(usualId: String) {
        val usual = _state.value.usuals.firstOrNull { it.id == usualId } ?: return
        _state.update {
            it.copy(
                custom = CustomMealDraft(
                    mealSlot = usual.mealSlot,
                    name = usual.name,
                    items = usual.items.mapIndexed { index, item ->
                        PlateItem(
                            key = "${item.dishId ?: item.name}-$index",
                            dishId = item.dishId,
                            userRecipeId = item.userRecipeId,
                            name = item.name,
                            portion = item.portion,
                            unit = item.unit,
                            kcalPerServing = item.kcalPerServing,
                            proteinPer = item.proteinPer,
                            carbsPer = item.carbsPer,
                            fatPer = item.fatPer,
                            addedFatKcal = item.addedFatKcal,
                            oilLevel = item.oilLevel,
                        )
                    },
                ),
            )
        }
        go(Routes.BuildMeal)
    }

    fun exportHealthData() {
        viewModelScope.launch {
            _state.update { it.copy(busy = true, error = null) }
            when (val result = repo.exportUserData()) {
                is Outcome.Err -> _state.update { it.copy(busy = false, error = result.message, snackbar = result.message) }
                is Outcome.Ok -> _state.update {
                    it.copy(busy = false, snackbar = "Export ready (${result.value.keys.size} sections)")
                }
            }
        }
    }

    fun searchDishes(query: String, tag: String? = _state.value.dishTag) {
        _state.update { it.copy(dishQuery = query, dishTag = tag) }
        dishSearchJob?.cancel()
        dishSearchJob = viewModelScope.launch {
            // Wait while the user is still typing; empty query / tag-only runs immediately.
            if (query.isNotBlank()) delay(DISH_SEARCH_DEBOUNCE_MS)
            val searchText = when {
                tag != null && query.isNotBlank() -> query
                tag != null -> tag
                else -> query
            }
            val hits = repo.searchDishes(searchText)
            val filtered = when {
                tag != null && query.isNotBlank() ->
                    hits.filter { DishSearch.matches(it, query) && DishSearch.matches(it, tag) }
                else -> hits
            }
            Log.d(
                TAG,
                "dishes got=${hits.size} showing=${filtered.size} query='$query' tag=$tag " +
                    "gotNames=${hits.map { it.nameEn }} shownNames=${filtered.map { it.nameEn }}",
            )
            _state.update {
                it.copy(
                    dishes = filtered,
                    selectedDishId = it.selectedDishId ?: filtered.firstOrNull()?.dishId,
                    dishPrep = filtered.firstOrNull()?.preps?.firstOrNull(),
                )
            }
        }
    }

    fun selectDish(id: String) {
        val dish = _state.value.dishes.firstOrNull { it.dishId == id }
        _state.update { it.copy(selectedDishId = id, dishPrep = dish?.preps?.firstOrNull(), dishPortion = 1.0) }
    }

    fun setDishPortion(portion: Double) =
        _state.update { it.copy(dishPortion = PortionMath.clampPortion(portion)) }

    fun setDishPrep(prep: String) = _state.update { it.copy(dishPrep = prep) }

    fun confirmDish() {
        val state = _state.value
        val dish = state.dishes.firstOrNull { it.dishId == state.selectedDishId } ?: return
        val portion = state.dishPortion
        if (state.pickerMode == PickerMode.LogOnce) {
            if (!ensureAccess()) return
            viewModelScope.launch {
                val item = dish.toUsualItem(portion, state.dishPrep)
                when (val result = repo.logItems(state.dayKey, state.selectedSlot, dish.nameEn, listOf(item), null)) {
                    is Outcome.Err -> _state.update { it.copy(error = result.message) }
                    is Outcome.Ok -> {
                        _state.update { it.copy(undoIds = result.value, snackbar = logMessage("Logged ${dish.nameEn}")) }
                        go(Routes.Home)
                    }
                }
            }
            return
        }
        val plate = dish.toPlate(portion, state.dishPrep)
        _state.update { it.copy(custom = it.custom.copy(items = it.custom.items + plate)) }
        go(Routes.BuildMeal)
    }

    fun saveCustom(logToday: Boolean) {
        if (logToday && !ensureAccess()) return
        val custom = _state.value.custom
        viewModelScope.launch {
            _state.update { it.copy(busy = true, error = null) }
            when (val result = repo.saveCustomUsual(custom.name, custom.mealSlot, custom.items, logToday, _state.value.dayKey)) {
                is Outcome.Err -> _state.update { it.copy(busy = false, error = result.message) }
                is Outcome.Ok -> {
                    val note = if (logToday) "Saved and logged" else "Saved to Your Usuals"
                    _state.update { it.copy(busy = false, snackbar = logMessage(note)) }
                    // Prefer Don't Log on first Meal Setup — return to staples hub; Log → Today
                    if (logToday) {
                        repo.session.forceOnboarding = false
                        go(Routes.Home, clear = true)
                    } else {
                        go(Routes.Staples)
                    }
                }
            }
        }
    }

    fun openRecipe() {
        _state.update {
            it.copy(
                recipe = RecipeDraft(name = "", mealSlot = _state.value.custom.mealSlot),
                recipeTargetKey = null,
                error = null,
            )
        }
        go(Routes.Recipe)
    }

    /** Start a personal copy of a catalogue dish so its ingredients and amounts can be changed. */
    fun editDishAsRecipe(dish: DishHit, portion: Double) {
        val grams = dish.servingGrams?.let { it * portion } ?: 0.0
        val line = RecipeLine(
            ingredientId = dish.dishId,
            name = dish.nameEn,
            grams = grams,
            kcal = dish.kcal * portion,
            proteinG = dish.proteinG * portion,
            carbsG = dish.carbsG * portion,
            fatG = dish.fatG * portion,
        )
        _state.update {
            it.copy(
                recipe = RecipeDraft(name = dish.nameEn, mealSlot = it.custom.mealSlot, lines = listOf(line)),
                recipeTargetKey = null,
                error = null,
            )
        }
        go(Routes.Recipe)
    }

    /** Re-open a saved personal recipe from a plate item; saving replaces that plate item. */
    fun editSavedRecipe(item: PlateItem) {
        val recipeId = item.userRecipeId ?: return
        viewModelScope.launch {
            _state.update { it.copy(recipeLoading = true, error = null) }
            val loaded = repo.loadRecipe(recipeId)
            if (loaded == null) {
                _state.update {
                    it.copy(recipeLoading = false, snackbar = "Couldn't open that recipe. Check your connection and try again.")
                }
                return@launch
            }
            _state.update { it.copy(recipe = loaded, recipeTargetKey = item.key, recipeLoading = false) }
            go(Routes.Recipe)
        }
    }

    fun editRecipe(block: (RecipeDraft) -> RecipeDraft) = _state.update { it.copy(recipe = block(it.recipe), error = null) }

    fun setRecipeLineGrams(index: Int, grams: Double) {
        editRecipe { draft ->
            val line = draft.lines.getOrNull(index) ?: return@editRecipe draft
            val safe = grams.coerceIn(0.0, PortionMath.MAX_GRAMS)
            val scaled = line.copy(
                grams = safe,
                kcal = PortionMath.scaleLine(line.kcal, line.grams, safe),
                proteinG = PortionMath.scaleLine(line.proteinG, line.grams, safe),
                carbsG = PortionMath.scaleLine(line.carbsG, line.grams, safe),
                fatG = PortionMath.scaleLine(line.fatG, line.grams, safe),
            )
            draft.copy(lines = draft.lines.toMutableList().also { it[index] = scaled })
        }
    }

    fun removeRecipeLine(index: Int) {
        editRecipe { draft -> draft.copy(lines = draft.lines.filterIndexed { i, _ -> i != index }) }
    }

    fun openIngredients() {
        _state.update { it.copy(pickerMode = PickerMode.AddToRecipe) }
        go(Routes.Ingredients)
        searchIngredients(_state.value.ingredientQuery, _state.value.ingredientCategory)
    }

    fun searchIngredients(query: String, category: String) {
        _state.update { it.copy(ingredientQuery = query, ingredientCategory = category) }
        viewModelScope.launch {
            val hits = repo.searchIngredients(query, category)
            _state.update {
                it.copy(
                    ingredients = hits,
                    selectedIngredientId = it.selectedIngredientId ?: hits.firstOrNull()?.id,
                )
            }
        }
    }

    fun selectIngredient(id: String) = _state.update { it.copy(selectedIngredientId = id) }

    fun setIngredientQty(text: String) {
        // Digits and one decimal point only; keeps the field editable while typing.
        val cleaned = text.filter { it.isDigit() || it == '.' }.let { raw ->
            val firstDot = raw.indexOf('.')
            if (firstDot < 0) raw else raw.substring(0, firstDot + 1) + raw.substring(firstDot + 1).replace(".", "")
        }.take(7)
        _state.update { it.copy(ingredientQty = cleaned) }
    }

    fun setIngredientUnit(unit: String) = _state.update { it.copy(ingredientUnit = unit) }

    /** Add [deltaGrams] (in grams) to the current quantity, converting through the chosen unit. */
    fun nudgeIngredient(deltaGrams: Double) {
        val s = _state.value
        val current = s.ingredientQty.toDoubleOrNull() ?: 0.0
        val inGrams = PortionMath.toGrams(current, s.ingredientUnit) + deltaGrams
        val next = when (s.ingredientUnit) {
            "kg" -> inGrams / 1000.0
            "oz" -> inGrams / 28.3495
            else -> inGrams
        }.coerceAtLeast(0.0)
        val text = if (next == next.toInt().toDouble()) next.toInt().toString() else String.format(java.util.Locale.US, "%.1f", next)
        _state.update { it.copy(ingredientQty = text) }
    }

    fun confirmIngredient() {
        val state = _state.value
        val hit = state.ingredients.firstOrNull { it.id == state.selectedIngredientId } ?: return
        // Blocked quantities never reach the recipe.
        if (PortionMath.quantityError(state.ingredientQty, state.ingredientUnit) != null) return
        val gramsValue = PortionMath.toGrams(state.ingredientQty.toDouble(), state.ingredientUnit)
        val factor = gramsValue / 100.0
        val line = RecipeLine(
            ingredientId = hit.id,
            name = hit.nameEn,
            grams = gramsValue,
            kcal = hit.kcalPer100g * factor,
            proteinG = hit.proteinPer100g * factor,
            carbsG = hit.carbsPer100g * factor,
            fatG = hit.fatPer100g * factor,
        )
        _state.update { it.copy(recipe = it.recipe.copy(lines = it.recipe.lines + line)) }
        go(Routes.Recipe)
    }

    fun saveRecipe(addToMeal: Boolean) {
        val recipe = _state.value.recipe
        viewModelScope.launch {
            _state.update { it.copy(busy = true, error = null) }
            when (val result = repo.saveRecipe(recipe)) {
                is Outcome.Err -> _state.update { it.copy(busy = false, error = result.message) }
                is Outcome.Ok -> {
                    val targetKey = _state.value.recipeTargetKey
                    val existing = _state.value.custom.items.firstOrNull { it.key == targetKey }
                    // Editing a recipe already on the plate refreshes that card in place.
                    if (addToMeal || existing != null) {
                        val plate = PlateItem(
                            key = existing?.key ?: UUID.randomUUID().toString(),
                            userRecipeId = result.value,
                            name = recipe.name.trim(),
                            detail = "Personal recipe",
                            portion = existing?.portion ?: 1.0,
                            unit = "serving",
                            kcalPerServing = recipe.perServingKcal,
                            proteinPer = recipe.perServingProtein,
                            carbsPer = recipe.perServingCarbs,
                            fatPer = recipe.perServingFat,
                        )
                        _state.update {
                            val items = if (existing != null) {
                                it.custom.items.map { item -> if (item.key == existing.key) plate else item }
                            } else {
                                it.custom.items + plate
                            }
                            it.copy(
                                busy = false,
                                recipeTargetKey = null,
                                custom = it.custom.copy(items = items),
                                snackbar = if (existing != null) "Recipe updated" else null,
                            )
                        }
                        go(Routes.BuildMeal)
                    } else {
                        _state.update { it.copy(busy = false, snackbar = "Recipe saved to your library") }
                        go(Routes.BuildMeal)
                    }
                }
            }
        }
    }

    // ───────────── Health tracking: exercise, sleep, history, reminders ─────────────

    private val settingsStore = SettingsStore.get(app)
    private val todayStore = TodayStore(app)

    init {
        startTrackingObservers()
    }

    private fun str(@androidx.annotation.StringRes id: Int, vararg args: Any): String =
        LocaleHelper.wrap(getApplication<Application>()).getString(id, *args)

    private fun refreshReminders(settings: AppSettings) {
        val app = getApplication<Application>()
        if (repo.currentUid() != null && settings.anyReminderOn) ReminderScheduler.scheduleNext(app)
        else ReminderScheduler.cancel(app)
    }

    private fun buildSnapshot(s: FitUiState): TodaySnapshot? {
        if (repo.currentUid() == null) return null
        val tz = s.draft.timezone
        val today = DayClock.todayKey(tz)
        if (s.dayKey != today) return null
        val live = s.logs.filter { !it.deleted }
        val eaten = live.filter { it.status in setOf("eaten", "partial") }
        val range = SleepRules.recommended(ProfileRules.ageYears(s.draft.dateOfBirth))
        return TodaySnapshot(
            dayKey = today,
            firstName = ProfileRules.firstName(s.draft.displayName),
            goal = s.draft.goal,
            kcalTarget = s.targets?.takeIf { it.status == "active" }?.calorieTarget ?: 0,
            kcalEaten = eaten.sumOf { it.kcal },
            loggedSlots = eaten.map { it.mealSlot }.toSet(),
            skippedSlots = live.filter { it.status == "skipped" }.map { it.mealSlot }.toSet(),
            waterMl = s.waterMl,
            exerciseMin = s.exercise.sumOf { it.minutes },
            sleepHours = s.sleep.sumOf { it.hours },
            sleepMinHours = range.minHours,
            sleepMaxHours = range.maxHours,
        )
    }

    private fun startTrackingObservers() {
        Notifier.createChannels(getApplication<Application>())
        viewModelScope.launch {
            settingsStore.flow.collect { s ->
                _state.update { it.copy(settings = s) }
                refreshReminders(s)
            }
        }
        viewModelScope.launch {
            // Keep reminders and the widget in step with the plan (trial end, cancellation, renewal).
            _state.map { it.entitlementInfo }.distinctUntilChanged().collect {
                publishAccessLimit()
                LogWidgetProvider.refresh(getApplication<Application>())
            }
        }
        viewModelScope.launch {
            _state.map { buildSnapshot(it) }.filterNotNull().distinctUntilChanged().collect { snap ->
                todayStore.save(snap.copy(updatedAt = System.currentTimeMillis()))
                LogWidgetProvider.refresh(getApplication<Application>())
            }
        }
    }

    private fun clearLocalTracking() {
        val app = getApplication<Application>()
        todayStore.clear()
        ReminderScheduler.cancel(app)
        LogWidgetProvider.refresh(app)
    }

    /** Today's numbers for the coach and progress tiles; null when another day is being viewed. */
    fun todaySnapshot(): TodaySnapshot? = buildSnapshot(_state.value)

    fun openSettings() = go(Routes.Settings)

    fun openExercise() = go(Routes.Exercise)

    fun openSleep() = go(Routes.Sleep)

    fun openHelp() = go(Routes.Help)

    fun openHistory() {
        go(Routes.History)
        loadHistory(_state.value.historyDays)
    }

    fun handleLaunchAction(action: String?) {
        if (action != null) _state.update { it.copy(pendingAction = action) }
    }

    /** Runs a deep link from a notification or widget once the Home screen is showing. */
    fun consumeLaunchAction() {
        val action = _state.value.pendingAction ?: return
        _state.update { it.copy(pendingAction = null) }
        val name = action.substringBefore(':')
        val arg = action.substringAfter(':', "")
        when (name) {
            CoachEngine.ACTION_LOG_MEAL -> openQuickLog(arg.ifBlank { null })
            CoachEngine.ACTION_WATER -> addGlass()
            CoachEngine.ACTION_EXERCISE -> openExercise()
            CoachEngine.ACTION_SLEEP -> openSleep()
        }
    }

    fun logExercise(type: String, minutes: Int, note: String) {
        if (!ensureAccess()) return
        val s = _state.value
        val kcal = ExerciseCatalog.kcal(type, minutes, s.draft.weightKg)
        viewModelScope.launch {
            when (val r = repo.logExercise(s.dayKey, type, minutes, kcal, note, s.draft.timezone)) {
                is Outcome.Err -> _state.update { it.copy(error = r.message) }
                is Outcome.Ok -> _state.update { it.copy(error = null, snackbar = logMessage(str(R.string.snack_exercise_logged))) }
            }
        }
    }

    private fun epochOf(dayKey: String, minuteOfDay: Int, tz: String): Long {
        val cal = Calendar.getInstance(DayClock.zone(tz))
        val parts = dayKey.split('-').mapNotNull { it.toIntOrNull() }
        if (parts.size == 3) cal.set(parts[0], parts[1] - 1, parts[2], minuteOfDay / 60, minuteOfDay % 60, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    /** [bedMin] and [wakeMin] are minutes after midnight; bed may be the evening before wake. */
    fun logSleep(bedMin: Int, wakeMin: Int, quality: Int) {
        if (!ensureAccess()) return
        val s = _state.value
        val tz = s.draft.timezone
        val hours = SleepRules.hoursBetween(bedMin, wakeMin)
        val wakeAt = epochOf(s.dayKey, wakeMin, tz)
        val bedAt = wakeAt - (hours * 3_600_000.0).toLong()
        viewModelScope.launch {
            when (val r = repo.logSleep(s.dayKey, bedAt, wakeAt, quality, tz)) {
                is Outcome.Err -> _state.update { it.copy(error = r.message) }
                is Outcome.Ok -> _state.update { it.copy(error = null, snackbar = logMessage(str(R.string.snack_sleep_logged))) }
            }
        }
    }

    fun deleteExercise(id: String) = deleteLog("exerciseLogs", id)

    fun deleteSleep(id: String) = deleteLog("sleepLogs", id)

    private fun deleteLog(collection: String, id: String) {
        viewModelScope.launch {
            when (val r = repo.deleteLog(collection, id)) {
                is Outcome.Err -> _state.update { it.copy(error = r.message) }
                is Outcome.Ok -> _state.update { it.copy(snackbar = str(R.string.snack_entry_removed)) }
            }
        }
    }

    fun loadHistory(days: Int) {
        val tz = _state.value.draft.timezone
        val end = DayClock.todayKey(tz)
        val start = DayClock.shiftKey(end, -(days - 1), tz)
        _state.update { it.copy(historyLoading = true, historyDays = days) }
        viewModelScope.launch {
            when (val r = repo.loadHistory(start, end)) {
                is Outcome.Err -> _state.update { it.copy(historyLoading = false, error = r.message) }
                is Outcome.Ok -> _state.update { it.copy(historyLoading = false, history = r.value) }
            }
        }
    }

    /** File name and contents for the loaded history, or null when nothing is loaded yet. */
    fun exportFile(format: String): Pair<String, String>? {
        val state = _state.value
        val history = state.history ?: return null
        val tz = state.draft.timezone
        return if (format == "json") {
            ExportBuilder.fileName(history, "json") to ExportBuilder.json(history, tz)
        } else {
            ExportBuilder.fileName(history, "csv") to ExportBuilder.csv(history, tz)
        }
    }

    fun setExportBusy(busy: Boolean) = _state.update { it.copy(exportBusy = busy) }

    fun postSnackbar(message: String) = _state.update { it.copy(snackbar = message) }

    fun updateSettings(block: (AppSettings) -> AppSettings) = settingsStore.update(block)

    // ───────────── Subscription: 7-day trial, then Google Play Billing ─────────────

    private var billing: BillingManager? = null

    private fun billingManager(): BillingManager =
        billing ?: BillingManager(getApplication<Application>()) { event -> onPurchaseEvent(event) }.also { billing = it }

    private fun startLocalTrial(): Long {
        val existing = repo.session.trialStartMs
        if (existing > 0) return existing
        val now = System.currentTimeMillis()
        repo.session.trialStartMs = now
        return now
    }

    /** What the user may do right now (trial days left, subscribed, or locked). The server stays the authority. */
    fun accessState(): SubscriptionRules.State = SubscriptionRules.evaluate(
        _state.value.entitlementInfo,
        repo.session.trialStartMs.takeIf { it > 0 },
        System.currentTimeMillis(),
    )

    /** Call before creating a log. Sends the user to the paywall and returns false when access has ended. */
    private fun ensureAccess(): Boolean {
        if (accessState().canLog) return true
        go(Routes.Paywall)
        loadPlans()
        return false
    }

    private fun publishAccessLimit() {
        val st = accessState()
        todayStore.accessUntilMs = when {
            !st.canLog -> 1L
            st.access == SubscriptionRules.Access.Trial || !st.willRenew -> st.endsAtMs ?: 0L
            else -> 0L
        }
    }

    fun openPaywall() {
        go(Routes.Paywall)
        loadPlans()
    }

    fun loadPlans() {
        if (_state.value.plansLoading) return
        viewModelScope.launch {
            _state.update { it.copy(plansLoading = true, plansUnavailable = false) }
            val plans = runCatching { billingManager().loadPlans() }.getOrDefault(emptyList())
            _state.update { it.copy(plansLoading = false, plans = plans, plansUnavailable = plans.isEmpty()) }
        }
    }

    fun purchase(activity: android.app.Activity, plan: PlanOffer) {
        if (_state.value.billingBusy) return
        _state.update { it.copy(billingBusy = true, billingMessage = null) }
        if (!billingManager().launch(activity, plan)) {
            _state.update { it.copy(billingBusy = false) }
        }
    }

    private fun onPurchaseEvent(event: PurchaseEvent) {
        when (event) {
            is PurchaseEvent.Purchased -> verifyPurchase(event.purchase, restored = false)
            PurchaseEvent.Pending -> _state.update { it.copy(billingBusy = false, billingMessage = str(R.string.paywall_pending)) }
            PurchaseEvent.Cancelled -> _state.update { it.copy(billingBusy = false) }
            is PurchaseEvent.Failed -> _state.update { it.copy(billingBusy = false, billingMessage = str(R.string.paywall_error)) }
        }
    }

    private fun verifyPurchase(purchase: com.android.billingclient.api.Purchase, restored: Boolean) {
        val productId = purchase.products.firstOrNull() ?: return
        viewModelScope.launch {
            _state.update { it.copy(billingBusy = true, billingMessage = null) }
            when (val result = repo.verifyPurchase(purchase.purchaseToken, productId)) {
                is Outcome.Ok -> {
                    billing?.acknowledge(purchase)
                    _state.update {
                        it.copy(
                            billingBusy = false,
                            entitlement = result.value.status,
                            entitlementInfo = result.value,
                            billingMessage = str(if (restored) R.string.paywall_restored else R.string.paywall_success),
                        )
                    }
                    publishAccessLimit()
                }
                is Outcome.Err -> _state.update {
                    it.copy(billingBusy = false, billingMessage = str(R.string.paywall_verify_failed))
                }
            }
        }
    }

    fun restorePurchases() {
        viewModelScope.launch {
            _state.update { it.copy(billingBusy = true, billingMessage = null) }
            val owned = runCatching { billingManager().activePurchases() }.getOrDefault(emptyList())
            if (owned.isEmpty()) {
                _state.update { it.copy(billingBusy = false, billingMessage = str(R.string.paywall_nothing_to_restore)) }
                return@launch
            }
            owned.forEach { verifyPurchase(it, restored = true) }
        }
    }

    /** Re-reads the plan from the backend (for example after a renewal or when the app returns to the foreground). */
    fun refreshEntitlement() {
        if (repo.currentUid() == null) return
        viewModelScope.launch {
            when (val boot = repo.bootstrap()) {
                is Outcome.Ok -> {
                    _state.update { it.copy(entitlement = boot.value.subscriptionStatus, entitlementInfo = boot.value.entitlement) }
                    publishAccessLimit()
                }
                is Outcome.Err -> Unit
            }
        }
    }

    fun clearBillingMessage() = _state.update { it.copy(billingMessage = null) }

    fun selectTab(tab: HomeTab) = _state.update { it.copy(homeTab = tab) }

    fun selectSlot(slot: String) = _state.update { it.copy(selectedSlot = slot, showAdjust = false) }

    fun shiftDay(days: Int) {
        val tz = _state.value.draft.timezone
        val current = DayClock.resolveKey(_state.value.dayKey, tz)
        val next = DayClock.shiftKey(current, days, tz)
        _state.update { it.copy(dayKey = next) }
        repo.currentUid()?.let { bindDay(it, next) }
    }

    fun setDayKey(dayKey: String) {
        val tz = _state.value.draft.timezone
        val next = DayClock.resolveKey(dayKey, tz)
        _state.update { it.copy(dayKey = next) }
        repo.currentUid()?.let { bindDay(it, next) }
    }

    fun openAdjust() {
        val usual = heroUsual() ?: return
        _state.update { it.copy(showAdjust = true, adjustItems = usual.items) }
    }

    fun closeAdjust() = _state.update { it.copy(showAdjust = false) }

    fun updateAdjustPortion(index: Int, portion: Double) {
        _state.update { state ->
            val items = state.adjustItems.toMutableList()
            if (index in items.indices) items[index] = items[index].copy(portion = portion.coerceIn(0.5, 12.0))
            state.copy(adjustItems = items)
        }
    }

    fun logUsual(id: String) {
        if (!ensureAccess()) return
        val usual = _state.value.usuals.firstOrNull { it.id == id } ?: return
        viewModelScope.launch {
            _state.update { it.copy(busy = true, selectedSlot = usual.mealSlot) }
            when (val result = repo.logItems(_state.value.dayKey, usual.mealSlot, usual.name, usual.items, usual.id)) {
                is Outcome.Err -> _state.update { it.copy(busy = false, error = result.message) }
                is Outcome.Ok -> _state.update {
                    it.copy(busy = false, undoIds = result.value, snackbar = logMessage("Logged ${usual.name}"))
                }
            }
        }
    }

    fun logHero(adjusted: Boolean) {
        if (!ensureAccess()) return
        val usual = heroUsual() ?: return
        val items = if (adjusted) _state.value.adjustItems else usual.items
        viewModelScope.launch {
            _state.update { it.copy(busy = true, showAdjust = false) }
            when (val result = repo.logItems(_state.value.dayKey, usual.mealSlot, usual.name, items, usual.id)) {
                is Outcome.Err -> _state.update { it.copy(busy = false, error = result.message) }
                is Outcome.Ok -> _state.update {
                    it.copy(busy = false, undoIds = result.value, snackbar = logMessage("Logged ${usual.name}"))
                }
            }
        }
    }

    fun undoLast() = undoLogIds(_state.value.undoIds)

    fun undoLogIds(ids: List<String>) {
        if (ids.isEmpty()) return
        viewModelScope.launch {
            runCatching { repo.undoLogs(ids) }
            _state.update { it.copy(undoIds = emptyList(), snackbar = "Undone") }
        }
    }

    fun addGlass() {
        val current = (_state.value.waterMl / 250).coerceIn(0, 8)
        setWaterGlasses(current + 1)
    }

    fun setWaterGlasses(count: Int) {
        if (!ensureAccess()) return
        val target = count.coerceIn(0, 8)
        val previousMl = _state.value.waterMl
        val dayKey = _state.value.dayKey
        val timezone = _state.value.draft.timezone
        _state.update { it.copy(waterMl = target * 250) }
        viewModelScope.launch {
            when (val result = repo.setWaterGlasses(dayKey, target, timezone)) {
                is Outcome.Err -> _state.update {
                    it.copy(waterMl = previousMl, error = result.message, snackbar = result.message)
                }
                is Outcome.Ok -> Unit
            }
        }
    }

    fun logCommonOnce(card: CommonCard) {
        if (!ensureAccess()) return
        viewModelScope.launch {
            val items = card.items.map { item ->
                UsualItem(
                    dishId = item.dishId,
                    name = item.nameEn,
                    portion = item.defaultPortion,
                    oilLevel = if (item.addedFatKcal > 0) "normal" else null,
                    unit = item.unit,
                    count = item.defaultPortion,
                    kcalPerServing = if (item.defaultPortion == 0.0) item.estimateKcal.toDouble() else item.estimateKcal / item.defaultPortion,
                    proteinPer = item.proteinG,
                    carbsPer = item.carbsG,
                    fatPer = item.fatG,
                    addedFatKcal = item.addedFatKcal,
                )
            }
            when (val result = repo.logItems(_state.value.dayKey, _state.value.selectedSlot, card.nameEn, items, null)) {
                is Outcome.Err -> _state.update { it.copy(error = result.message) }
                is Outcome.Ok -> _state.update { it.copy(undoIds = result.value, snackbar = logMessage("Logged ${card.nameEn}")) }
            }
        }
    }

    fun pinCommon(card: CommonCard) {
        viewModelScope.launch {
            when (val result = repo.saveUsualFromCards(listOf(card.copy(mealSlot = _state.value.selectedSlot)))) {
                is Outcome.Err -> _state.update { it.copy(error = result.message) }
                is Outcome.Ok -> _state.update { it.copy(snackbar = "Added to Your Usuals") }
            }
        }
    }

    fun ensureSlotSuggestions() {
        val slot = _state.value.selectedSlot
        if (_state.value.staples[slot].orEmpty().isNotEmpty()) {
            logStaplesGotVsShown("home/$slot/cached", _state.value.staples, showingLimit = 4)
            return
        }
        viewModelScope.launch {
            when (val result = repo.suggestSlot(slot)) {
                is Outcome.Ok -> {
                    val next = _state.value.staples + (slot to result.value)
                    logStaplesGotVsShown("home/$slot", next, showingLimit = 4)
                    _state.update { state -> state.copy(staples = next) }
                }
                is Outcome.Err -> _state.update { it.copy(error = result.message) }
            }
        }
    }

    fun showBmr(show: Boolean) = _state.update { it.copy(showBmrInfo = show) }

    fun heroUsual(): UsualMeal? {
        val slot = _state.value.selectedSlot
        return _state.value.usuals
            .filter { it.status == "active" && it.mealSlot == slot }
            .sortedWith(compareByDescending<UsualMeal> { it.pinned }.thenByDescending { it.lastUsedAt })
            .firstOrNull()
    }

    private fun attach(uid: String, navigate: Boolean) {
        val existing = repo.drafts.load(uid)
        val deviceTz = TimeZone.getDefault().id.ifBlank { "Asia/Karachi" }
        val base = existing ?: OnboardingDraft(timezone = deviceTz)
        val name = base.displayName.ifBlank { repo.currentDisplayName().orEmpty() }
        val draft = base.copy(
            displayName = name,
            timezone = base.timezone.ifBlank { deviceTz },
            regionKey = PlaceResolver.migrateRegionKey(base.regionKey),
        )
        val day = DayClock.todayKey(draft.timezone)
        repo.logRegionContext("attach")
        Log.d(
            TAG,
            "attach uid=$uid regionKey=${draft.regionKey} countryCode=${draft.countryCode} " +
                "locationLabel=${draft.locationLabel} dayKey=$day",
        )
        _state.update {
            it.copy(
                draft = draft,
                dayKey = it.dayKey.ifBlank { day },
                selectedSlot = DayClock.defaultSlot(DayClock.hour(draft.timezone)),
                offline = !repo.isOnline(),
            )
        }
        repo.drafts.save(uid, draft)
        clearListeners()
        targetsReg = repo.listenTargets(uid) { targets ->
            if (targets != null) _state.update { it.copy(targets = targets) }
        }
        insightsReg = repo.listenInsights(uid) { tip -> _state.update { it.copy(coachTip = tip) } }
        usualsReg = repo.listenUsuals(uid) { meals -> _state.update { it.copy(usuals = meals) } }
        bindDay(uid, _state.value.dayKey.ifBlank { day })
        if (navigate) Unit
    }

    private fun logStaplesGotVsShown(
        surface: String,
        bySlot: Map<String, List<CommonCard>>,
        showingLimit: Int?,
    ) {
        bySlot.forEach { (slot, cards) ->
            val dishesGot = cards.sumOf { it.items.size }
            val shownCards = if (showingLimit == null) cards else cards.take(showingLimit)
            val dishesShown = shownCards.sumOf { it.items.size }
            Log.d(
                TAG,
                "staples [$surface]/$slot gotCards=${cards.size} shownCards=${shownCards.size} " +
                    "gotDishes=$dishesGot shownDishes=$dishesShown " +
                    "got=${cards.map { c -> "${c.nameEn}(${c.items.map { it.nameEn }})" }} " +
                    "shown=${shownCards.map { c -> "${c.nameEn}(${c.items.map { it.nameEn }})" }}",
            )
        }
        val allCards = bySlot.values.flatten()
        val allShown = if (showingLimit == null) {
            allCards
        } else {
            bySlot.values.flatMap { it.take(showingLimit) }
        }
        Log.d(
            TAG,
            "staples [$surface]/ALL gotCards=${allCards.size} shownCards=${allShown.size} " +
                "gotDishes=${allCards.sumOf { it.items.size }} shownDishes=${allShown.sumOf { it.items.size }}",
        )
    }

    private fun bindDay(uid: String, day: String) {
        if (boundDay == day && logsReg != null) return
        boundDay = day
        logsReg?.remove()
        drinksReg?.remove()
        logsReg = repo.listenLogs(uid, day) { logs -> _state.update { it.copy(logs = logs) } }
        drinksReg = repo.listenDrinks(uid, day) { ml -> _state.update { it.copy(waterMl = ml) } }
        exerciseReg?.remove()
        sleepReg?.remove()
        exerciseReg = repo.listenExercise(uid, day) { list -> _state.update { it.copy(exercise = list) } }
        sleepReg = repo.listenSleep(uid, day) { list -> _state.update { it.copy(sleep = list) } }
    }

    private suspend fun routeAfterAuth(status: String) {
        refreshReminders(settingsStore.current)
        val force = repo.session.forceOnboarding
        val showOnboarding = force || status != "complete"
        if (showOnboarding) {
            if (force) {
                editDraft { draft ->
                    if (draft.onboardingStep == "done" || draft.onboardingStep == "preview") {
                        draft.copy(onboardingStep = "about_you")
                    } else draft
                }
            }
            val step = _state.value.draft.onboardingStep
            val route = when (step) {
                "biometrics" -> Routes.Biometrics
                "activity_goals" -> Routes.Activity
                "weight_goal" -> Routes.Weight
                "target_pace" -> Routes.Pace
                "diet_safeguards" -> Routes.Diet
                "preview" -> if (_state.value.targets?.calorieTarget != null) Routes.Preview else Routes.About
                "done" -> Routes.About
                else -> Routes.About
            }
            go(route, clear = true)
            return
        }
        // An ended trial or subscription lands on the paywall first; history and export stay reachable from there.
        if (!accessState().canLog) {
            go(Routes.Paywall, clear = true)
            loadPlans()
            return
        }
        if (_state.value.targets?.status != "active") {
            when (val refreshed = repo.refreshTargets()) {
                is Outcome.Ok -> _state.update { it.copy(targets = refreshed.value) }
                is Outcome.Err -> Unit
            }
        }
        go(Routes.Home, clear = true)
    }

    private fun stepRoute(step: String): String = when (step) {
        "biometrics" -> Routes.Biometrics
        "activity_goals" -> Routes.Activity
        "weight_goal" -> Routes.Weight
        "target_pace" -> Routes.Pace
        "diet_safeguards" -> Routes.Diet
        "preview" -> Routes.Preview
        "done" -> Routes.Home
        else -> Routes.About
    }

    private fun validate(draft: OnboardingDraft): String? {
        if (draft.displayName.isBlank()) return "Add the name we should use."
        if (draft.locationLabel.isBlank() || draft.countryCode.isBlank()) return "Choose where you are based."
        if (draft.dateOfBirth.length != 10) return "Choose a date of birth."
        if (ProfileRules.formulaSex(draft.gender, draft.sexAtBirth) == null) return "Choose your gender."
        if (ProfileRules.ageYears(draft.dateOfBirth) == null) return "Choose a valid date of birth."
        if (!WeightRules.check(draft).ok) return WeightRules.check(draft).error
        if (draft.heightCm !in 120..230) return "Height must be between 120 and 230 cm."
        if (draft.weightKg !in 30.0..300.0) return "Weight must be between 30 and 300 kg."
        if (draft.targetWeightKg !in 30.0..300.0) return "Target weight must be between 30 and 300 kg."
        if (draft.activityLevel !in setOf("sedentary", "moderate", "active")) return "Choose an activity level."
        if (draft.goal.isBlank()) return "Choose a goal."
        return null
    }

    private fun logMessage(action: String): String =
        if (repo.isOnline()) action else "$action. Will sync when online"

    private fun go(route: String, clear: Boolean = false) {
        _nav.tryEmit(NavCommand.To(route, clear))
    }

    private fun clearListeners() {
        targetsReg?.remove()
        insightsReg?.remove()
        usualsReg?.remove()
        logsReg?.remove()
        drinksReg?.remove()
        targetsReg = null
        insightsReg = null
        usualsReg = null
        logsReg = null
        drinksReg = null
        exerciseReg?.remove()
        sleepReg?.remove()
        exerciseReg = null
        sleepReg = null
        boundDay = null
    }

    override fun onCleared() {
        clearListeners()
        repo.close()
        billing?.close()
        super.onCleared()
    }

    companion object {
        private const val TAG = "FitPathFirebase"
        private const val DISH_SEARCH_DEBOUNCE_MS = 400L
    }
}

private fun DishHit.toPlate(portion: Double, prep: String?) = PlateItem(
    key = UUID.randomUUID().toString(),
    dishId = dishId,
    name = nameEn,
    detail = prep ?: detail,
    portion = portion,
    unit = unit,
    kcalPerServing = kcal,
    proteinPer = proteinG,
    carbsPer = carbsG,
    fatPer = fatG,
    addedFatKcal = addedFatKcal,
    oilLevel = if (addedFatKcal > 0) "normal" else null,
    prep = prep,
    servingGrams = servingGrams,
)

private fun DishHit.toUsualItem(portion: Double, prep: String?) = UsualItem(
    dishId = dishId,
    name = nameEn,
    portion = portion,
    oilLevel = if (addedFatKcal > 0) "normal" else null,
    unit = unit,
    count = portion,
    kcalPerServing = kcal,
    proteinPer = proteinG,
    carbsPer = carbsG,
    fatPer = fatG,
    addedFatKcal = addedFatKcal,
)
