@file:OptIn(ExperimentalLayoutApi::class)

package com.grittech.pathfit.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.grittech.pathfit.domain.CalorieMath
import com.grittech.pathfit.domain.PortionMath
import com.grittech.pathfit.domain.ProfileRules
import com.grittech.pathfit.domain.formatCount
import com.grittech.pathfit.model.CommonCard
import com.grittech.pathfit.model.PickerMode
import com.grittech.pathfit.model.PlateItem
import com.grittech.pathfit.ui.components.FieldCard
import com.grittech.pathfit.ui.components.PrimaryButton
import com.grittech.pathfit.ui.components.RoundStepButton
import com.grittech.pathfit.ui.components.SecondaryButton
import com.grittech.pathfit.ui.components.SectionLabel
import com.grittech.pathfit.ui.components.SegmentedToggle
import com.grittech.pathfit.ui.components.SelectedTint
import com.grittech.pathfit.ui.components.rememberFitViewModel
import com.grittech.pathfit.ui.theme.Amber
import com.grittech.pathfit.ui.theme.Canvas
import com.grittech.pathfit.ui.theme.CardRest
import com.grittech.pathfit.ui.theme.Cyan
import com.grittech.pathfit.ui.theme.Danger
import com.grittech.pathfit.ui.theme.Ink
import com.grittech.pathfit.ui.theme.InkMuted
import com.grittech.pathfit.ui.theme.Line
import com.grittech.pathfit.ui.theme.Mint
import com.grittech.pathfit.ui.theme.OnMint
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private val Slots = listOf("breakfast", "lunch", "dinner", "snack")
private val SlotLabels = mapOf("breakfast" to "Breakfast", "lunch" to "Lunch", "dinner" to "Dinner", "snack" to "Snack")

// ───────────────────────────── Everyday staples ─────────────────────────────

@Composable
fun StaplesScreen(onBack: () -> Unit) {
    val vm = rememberFitViewModel()
    val state by vm.state.collectAsStateWithLifecycle()
    var slot by remember { mutableStateOf("breakfast") }
    LaunchedEffect(Unit) { if (state.staples.isEmpty()) vm.loadStaples() }
    val cards = state.staples[slot].orEmpty()
    val selectedCount = state.selectedTemplates.size

    MealScaffold(
        contextLabel = "Meal setup",
        onBack = onBack,
        footer = {
            PrimaryButton(
                when {
                    state.busy -> "Saving…"
                    selectedCount > 0 -> "Save & continue · $selectedCount selected"
                    else -> "Continue"
                },
                onClick = { vm.saveStaples() },
                enabled = !state.busy,
            )
            SecondaryButton("Skip for now", onClick = { vm.skipToToday() })
        },
    ) {
        Text("Pick Your Everyday Staples", color = Ink, fontSize = 28.sp, fontWeight = FontWeight.Bold, lineHeight = 33.sp)
        Spacer(Modifier.height(8.dp))
        Text(
            "Tap familiar meals to save them to Your Usuals. You can adjust each dish before saving.",
            color = InkMuted,
            fontSize = 14.sp,
            lineHeight = 20.sp,
        )
        Spacer(Modifier.height(16.dp))
        SegmentedToggle(
            options = Slots.map { SlotLabels.getValue(it) },
            selectedIndex = Slots.indexOf(slot),
            onSelect = { slot = Slots[it] },
            modifier = Modifier.fillMaxWidth(),
            height = 44.dp,
        )
        Spacer(Modifier.height(18.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                when (slot) {
                    "breakfast" -> "Breakfast · Nashta"
                    "lunch" -> "Lunch · Dopahar"
                    "dinner" -> "Dinner · Raat"
                    else -> "Snack · Chai time"
                },
                color = Ink,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                modifier = Modifier.weight(1f),
            )
            Text(
                "Build custom",
                color = Mint,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                modifier = Modifier.clip(CircleShape).clickable { vm.startCustom(slot) }.padding(horizontal = 8.dp, vertical = 6.dp),
            )
        }
        Spacer(Modifier.height(10.dp))

        if (state.staplesOffline) {
            Text("Showing saved suggestions while the catalogue reconnects.", color = Mint, fontSize = 12.sp)
            Spacer(Modifier.height(8.dp))
        }
        state.error?.let {
            InlineError(it, actionLabel = "Retry") { vm.loadStaples() }
            Spacer(Modifier.height(10.dp))
        }
        if (cards.isEmpty()) {
            EmptyHint(if (state.busy) "Loading suggestions…" else "No suggestions for this meal yet. Build a custom plate instead.")
        }
        cards.forEach { card ->
            StapleCard(
                card = vm.adjustedCard(card),
                selected = card.templateId in state.selectedTemplates,
                onToggle = { vm.toggleTemplate(card.templateId) },
                onPortion = { index, portion -> vm.setStaplePortion(card.templateId, index, portion) },
            )
            Spacer(Modifier.height(10.dp))
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun StapleCard(
    card: CommonCard,
    selected: Boolean,
    onToggle: () -> Unit,
    onPortion: (Int, Double) -> Unit,
) {
    val kcal = card.items.sumOf { it.estimateKcal }
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(if (selected) SelectedTint else CardRest)
            .border(1.dp, if (selected) Mint.copy(alpha = 0.7f) else Line, RoundedCornerShape(18.dp)),
    ) {
        Row(
            Modifier.fillMaxWidth().clickable(onClick = onToggle).padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(card.nameEn, color = Ink, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Spacer(Modifier.height(2.dp))
                Text(
                    card.items.joinToString(" · ") { item ->
                        if (item.defaultPortion == 1.0) item.nameEn else "${item.nameEn} ×${PortionMath.label(item.defaultPortion)}"
                    },
                    color = InkMuted,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                )
            }
            if (!selected) {
                Text("${formatCount(kcal)} kcal", color = InkMuted, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 10.dp))
            }
            SelectDot(selected)
        }
        if (selected) {
            Box(Modifier.fillMaxWidth().height(1.dp).background(Line))
            Column(Modifier.padding(14.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Adjust portions", color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, modifier = Modifier.weight(1f))
                    Text("${formatCount(kcal)} kcal", color = Mint, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
                card.items.forEachIndexed { index, item ->
                    Spacer(Modifier.height(14.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(item.nameEn, color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text(unitText(item.defaultPortion, item.unit), color = InkMuted, fontSize = 12.sp)
                        }
                        Text("${item.estimateKcal} kcal", color = InkMuted, fontSize = 12.sp)
                    }
                    Spacer(Modifier.height(8.dp))
                    PortionEditor(
                        portion = item.defaultPortion,
                        servingGrams = item.servingGrams,
                        onPortion = { onPortion(index, it) },
                    )
                }
            }
        }
    }
}

// ───────────────────────────── Build custom meal ─────────────────────────────

@Composable
fun BuildMealScreen(onBack: () -> Unit) {
    val vm = rememberFitViewModel()
    val state by vm.state.collectAsStateWithLifecycle()
    val custom = state.custom
    val totals = CalorieMath.plateTotals(custom.items)
    val target = state.targets?.calorieTarget
    val pct = if (target != null && target > 0) ((totals.kcal * 100.0) / target).roundToInt() else null
    var expandedKey by remember { mutableStateOf<String?>(null) }
    val canSave = !state.busy && custom.items.isNotEmpty()

    MealScaffold(
        contextLabel = "Meal builder",
        onBack = onBack,
        trailing = {
            if (custom.items.isNotEmpty()) {
                Text(
                    "Reset",
                    color = Mint,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clip(CircleShape).clickable {
                        expandedKey = null
                        vm.editCustom { it.copy(items = emptyList()) }
                    }.padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
        },
        footer = {
            PrimaryButton("Save to Your Usuals", onClick = { vm.saveCustom(false) }, enabled = canSave, showArrow = false)
            SecondaryButton("Save & log today", onClick = { if (canSave) vm.saveCustom(true) })
            Text(
                "Back to common meals",
                color = InkMuted,
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().clickable(onClick = onBack).padding(vertical = 8.dp),
            )
        },
    ) {
        Text("Build Custom Meal", color = Ink, fontSize = 28.sp, fontWeight = FontWeight.Bold, lineHeight = 33.sp)
        Spacer(Modifier.height(8.dp))
        Text(
            "Save a meal you eat often. Set the portion for each dish or use your own recipe.",
            color = InkMuted,
            fontSize = 14.sp,
            lineHeight = 20.sp,
        )
        Spacer(Modifier.height(16.dp))
        SegmentedToggle(
            options = Slots.map { SlotLabels.getValue(it) },
            selectedIndex = Slots.indexOf(custom.mealSlot),
            onSelect = { index ->
                val slot = Slots[index]
                vm.editCustom {
                    it.copy(
                        mealSlot = slot,
                        name = if (it.name.isBlank() || it.name.startsWith("Custom ")) "Custom ${ProfileRules.slotTitle(slot)} Plate" else it.name,
                    )
                }
            },
            modifier = Modifier.fillMaxWidth(),
            height = 44.dp,
        )
        Spacer(Modifier.height(14.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(CardRest)
                .border(1.dp, Line, RoundedCornerShape(14.dp))
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Meal name", color = InkMuted, fontSize = 12.sp)
            BasicTextField(
                value = custom.name,
                onValueChange = { value -> vm.editCustom { it.copy(name = value.take(60)) } },
                singleLine = true,
                textStyle = TextStyle(color = Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
                cursorBrush = SolidColor(Mint),
                modifier = Modifier.weight(1f).padding(start = 12.dp, top = 14.dp, bottom = 14.dp),
            )
            Icon(Icons.Filled.Edit, contentDescription = null, tint = InkMuted, modifier = Modifier.size(16.dp))
        }
        Spacer(Modifier.height(14.dp))

        if (custom.items.isEmpty()) {
            EmptyHint("No dishes yet. Add a dish to start building this meal.")
        }
        custom.items.forEach { item ->
            PlateRow(
                item = item,
                expanded = expandedKey == item.key,
                onToggle = { expandedKey = if (expandedKey == item.key) null else item.key },
                onChange = { updated ->
                    vm.editCustom { draft -> draft.copy(items = draft.items.map { if (it.key == item.key) updated else it }) }
                },
                onRemove = {
                    expandedKey = null
                    vm.editCustom { draft -> draft.copy(items = draft.items.filterNot { it.key == item.key }) }
                },
                onEditRecipe = { vm.editSavedRecipe(item) },
            )
            Spacer(Modifier.height(10.dp))
        }

        if (custom.items.isNotEmpty()) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(SelectedTint)
                    .border(1.dp, Mint.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
                    .padding(16.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Estimated meal total", color = Ink, fontSize = 14.sp, modifier = Modifier.weight(1f))
                    Text("${formatCount(totals.kcal)} kcal", color = Mint, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    MacroUnderline("PROTEIN", "${totals.proteinG.roundToInt()} g", Cyan)
                    MacroUnderline("CARBS", "${totals.carbsG.roundToInt()} g", Amber)
                    MacroUnderline("FAT", "${totals.fatG.roundToInt()} g", InkMuted)
                }
                if (pct != null && target != null) {
                    Spacer(Modifier.height(12.dp))
                    Text("$pct% of your ${formatCount(target)} kcal daily goal", color = InkMuted, fontSize = 12.sp)
                    Spacer(Modifier.height(6.dp))
                    Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(Canvas)) {
                        Box(
                            Modifier
                                .fillMaxWidth((pct / 100f).coerceIn(0.02f, 1f))
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(if (pct > 100) Amber else Mint),
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlineAction("Add dish", Icons.Filled.Add, Modifier.weight(1f)) { vm.openDishPicker(PickerMode.AddToPlate) }
            OutlineAction("Open recipe editor", Icons.Filled.Restaurant, Modifier.weight(1f)) { vm.openRecipe() }
        }
        if (custom.items.isNotEmpty()) {
            Text(
                "Log once without saving",
                color = Mint,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().clickable(enabled = canSave) { vm.logCustomOnce() }.padding(vertical = 14.dp),
            )
        }
        state.error?.let {
            Spacer(Modifier.height(8.dp))
            InlineError(it)
        }
        if (state.recipeLoading) EmptyHint("Opening recipe…")
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun PlateRow(
    item: PlateItem,
    expanded: Boolean,
    onToggle: () -> Unit,
    onChange: (PlateItem) -> Unit,
    onRemove: () -> Unit,
    onEditRecipe: () -> Unit,
) {
    val line = CalorieMath.line(item.kcalPerServing, item.proteinPer, item.carbsPer, item.fatPer, item.addedFatKcal, item.portion, item.oilLevel)
    val grams = item.servingGrams?.let { PortionMath.portionToGrams(item.portion, it) }
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(CardRest)
            .border(1.dp, if (expanded) Mint.copy(alpha = 0.5f) else Line, RoundedCornerShape(18.dp)),
    ) {
        Row(
            Modifier.fillMaxWidth().clickable(onClick = onToggle).padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(item.name, color = Ink, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(
                    listOfNotNull(grams?.let { "$it g" }, PortionMath.servingsText(item.portion), item.prep?.takeIf { it.isNotBlank() })
                        .joinToString(" · "),
                    color = InkMuted,
                    fontSize = 12.sp,
                )
            }
            Text("${line.kcal} kcal", color = Mint, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            if (!expanded) {
                Text(
                    "Adjust",
                    color = Ink,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .padding(start = 10.dp)
                        .clip(CircleShape)
                        .border(1.dp, Line, CircleShape)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }
        if (expanded) {
            Box(Modifier.fillMaxWidth().height(1.dp).background(Line))
            Column(Modifier.padding(14.dp)) {
                PortionEditor(
                    portion = item.portion,
                    servingGrams = item.servingGrams,
                    onPortion = { onChange(item.copy(portion = PortionMath.clampPortion(it))) },
                )
                if (item.oilLevel != null || item.addedFatKcal > 0) {
                    Spacer(Modifier.height(14.dp))
                    SectionLabel("Cooking oil", info = "Adjusts the cooking fat only, not the whole dish.")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("light" to "Light · 8 g", "normal" to "Normal · 14 g", "rich" to "Rich · 22 g").forEach { (level, label) ->
                            Pill(label, item.oilLevel == level || (item.oilLevel == null && level == "normal")) {
                                onChange(item.copy(oilLevel = level))
                            }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    if (item.userRecipeId != null) {
                        Text("Edit recipe", color = Mint, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable(onClick = onEditRecipe))
                    }
                    Text("Remove", color = Danger, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable(onClick = onRemove))
                }
            }
        }
    }
}

// ───────────────────────────── Dish picker ─────────────────────────────

@Composable
fun DishPickerScreen(onBack: () -> Unit) {
    val vm = rememberFitViewModel()
    val state by vm.state.collectAsStateWithLifecycle()
    val selected = state.dishes.firstOrNull { it.dishId == state.selectedDishId }
    val portion = state.dishPortion
    val addKcal = selected?.let { (it.kcal * portion).roundToInt() } ?: 0
    val verb = if (state.pickerMode == PickerMode.LogOnce) "Log" else "Add"

    MealScaffold(
        contextLabel = "Dish picker",
        onBack = onBack,
        footer = {
            PrimaryButton(
                if (selected != null) "$verb ${selected.nameEn} to meal · +$addKcal kcal" else "Choose a dish",
                onClick = { vm.confirmDish() },
                enabled = selected != null,
                showArrow = false,
            )
            SecondaryButton("Back to meal", onClick = onBack)
        },
    ) {
        Text("Add Dish to Combination", color = Ink, fontSize = 28.sp, fontWeight = FontWeight.Bold, lineHeight = 33.sp)
        Spacer(Modifier.height(8.dp))
        Text(
            "Search the catalogue, choose the portion, then add it to your meal. Edit recipe to use your own ingredients.",
            color = InkMuted,
            fontSize = 14.sp,
            lineHeight = 20.sp,
        )
        Spacer(Modifier.height(14.dp))
        SearchField(state.dishQuery, "Search dishes") { vm.searchDishes(it) }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("anda", "boiled", "omelette", "chai", "paratha").forEach { tag ->
                val on = state.dishTag == tag
                Pill("#$tag", on) { vm.searchDishes(state.dishQuery, if (on) null else tag) }
            }
        }
        Spacer(Modifier.height(14.dp))

        if (state.dishes.isEmpty()) {
            EmptyHint("No dishes match. Try another word, or create your own recipe.")
        }
        state.dishes.forEach { dish ->
            val isSelected = dish.dishId == state.selectedDishId
            val shownPortion = if (isSelected) portion else 1.0
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(if (isSelected) SelectedTint else CardRest)
                    .border(1.dp, if (isSelected) Mint.copy(alpha = 0.7f) else Line, RoundedCornerShape(18.dp))
                    .clickable { vm.selectDish(dish.dishId) }
                    .padding(14.dp),
            ) {
                Row(verticalAlignment = Alignment.Top) {
                    Column(Modifier.weight(1f)) {
                        Text(dish.nameEn, color = Ink, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            listOfNotNull(
                                dish.servingGrams?.let { "1 ${dish.unit} ≈ ${it.roundToInt()} g" } ?: "1 ${dish.unit}",
                                "${dish.kcal.roundToInt()} kcal",
                                dish.detail.takeIf { it.isNotBlank() && !isSelected },
                            ).joinToString(" · "),
                            color = InkMuted,
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                        )
                    }
                    Text(
                        "Edit recipe",
                        color = Mint,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .padding(start = 8.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .border(1.dp, Mint.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                            .clickable { vm.editDishAsRecipe(dish, shownPortion) }
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                    )
                }
                if (isSelected) {
                    Spacer(Modifier.height(14.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Portion", color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, modifier = Modifier.weight(1f))
                        Text("${addKcal} kcal", color = Mint, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                    Spacer(Modifier.height(10.dp))
                    PortionEditor(
                        portion = portion,
                        servingGrams = dish.servingGrams,
                        onPortion = { vm.setDishPortion(it) },
                    )
                    if (dish.preps.isNotEmpty()) {
                        Spacer(Modifier.height(14.dp))
                        Text("Preparation", color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        Spacer(Modifier.height(8.dp))
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            dish.preps.forEach { prep -> Pill(prep, state.dishPrep == prep) { vm.setDishPrep(prep) } }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        MacroUnderline("PROTEIN", "${(dish.proteinG * portion).roundToInt()} g", Cyan)
                        MacroUnderline("CARBS", "${(dish.carbsG * portion).roundToInt()} g", Amber)
                        MacroUnderline("FAT", "${(dish.fatG * portion).roundToInt()} g", InkMuted)
                    }
                } else if (dish.servingGrams == null) {
                    Spacer(Modifier.height(8.dp))
                    Text("Gram measurement unavailable for this dish.", color = InkMuted, fontSize = 11.sp)
                }
            }
        }
        Text(
            "Create a custom recipe",
            color = Mint,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().clickable { vm.openRecipe() }.padding(vertical = 12.dp),
        )
    }
}

// ───────────────────────────── Add ingredient ─────────────────────────────

@Composable
fun IngredientScreen(onBack: () -> Unit) {
    val vm = rememberFitViewModel()
    val state by vm.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { if (state.ingredients.isEmpty()) vm.searchIngredients("", "all") }
    val selected = state.ingredients.firstOrNull { it.id == state.selectedIngredientId }
    val qtyError = PortionMath.quantityError(state.ingredientQty, state.ingredientUnit)
    val grams = if (qtyError == null) PortionMath.toGrams(state.ingredientQty.toDouble(), state.ingredientUnit) else 0.0
    val factor = grams / 100.0
    val addKcal = selected?.let { (it.kcalPer100g * factor).roundToInt() } ?: 0

    MealScaffold(
        contextLabel = "Personal recipe",
        onBack = onBack,
        backIcon = Icons.Filled.Close,
        footer = {
            PrimaryButton(
                if (selected != null && qtyError == null) {
                    "Add ${state.ingredientQty} ${state.ingredientUnit} ${selected.nameEn} to recipe"
                } else "Add to recipe",
                onClick = { vm.confirmIngredient() },
                enabled = selected != null && qtyError == null,
                showArrow = false,
            )
            SecondaryButton("Cancel", onClick = onBack)
        },
    ) {
        Text("Add Ingredient", color = Ink, fontSize = 28.sp, fontWeight = FontWeight.Bold, lineHeight = 33.sp)
        Spacer(Modifier.height(8.dp))
        Text("Find an ingredient and enter the amount you measured.", color = InkMuted, fontSize = 14.sp, lineHeight = 20.sp)
        Spacer(Modifier.height(14.dp))
        SearchField(state.ingredientQuery, "Search ingredients, e.g. rice or chawal") {
            vm.searchIngredients(it, state.ingredientCategory)
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                "all" to "All",
                "protein" to "Protein",
                "veg" to "Vegetables",
                "dairy" to "Dairy & eggs",
                "spice" to "Spices",
                "fat" to "Oils & fats",
            ).forEach { (key, label) ->
                Pill(label, state.ingredientCategory == key) { vm.searchIngredients(state.ingredientQuery, key) }
            }
        }
        Spacer(Modifier.height(14.dp))

        if (state.ingredients.isEmpty()) EmptyHint("No ingredients match your search.")
        state.ingredients.forEach { item ->
            val isSelected = item.id == state.selectedIngredientId
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(if (isSelected) SelectedTint else CardRest)
                    .border(1.dp, if (isSelected) Mint.copy(alpha = 0.7f) else Line, RoundedCornerShape(18.dp))
                    .clickable { vm.selectIngredient(item.id) }
                    .padding(14.dp),
            ) {
                Text(item.nameEn, color = if (isSelected) Mint else Ink, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text(
                    listOfNotNull(item.detail.takeIf { it.isNotBlank() }, "${item.kcalPer100g.roundToInt()} kcal per 100 g").joinToString(" · "),
                    color = InkMuted,
                    fontSize = 12.sp,
                )
                if (isSelected) {
                    Spacer(Modifier.height(14.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AmountField(
                            value = state.ingredientQty,
                            onValue = { vm.setIngredientQty(it) },
                            suffix = state.ingredientUnit,
                            error = qtyError != null,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(Modifier.width(10.dp))
                        SegmentedToggle(
                            options = listOf("g", "oz", "kg"),
                            selectedIndex = listOf("g", "oz", "kg").indexOf(state.ingredientUnit),
                            onSelect = { vm.setIngredientUnit(listOf("g", "oz", "kg")[it]) },
                            modifier = Modifier.width(132.dp),
                            height = 44.dp,
                        )
                    }
                    qtyError?.let {
                        Spacer(Modifier.height(6.dp))
                        Text(it, color = Danger, fontSize = 12.sp)
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Pill("+50 g", false) { vm.nudgeIngredient(50.0) }
                        Pill("+100 g", false) { vm.nudgeIngredient(100.0) }
                        Pill("−50 g", false) { vm.nudgeIngredient(-50.0) }
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Canvas)
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Estimated energy", color = Ink, fontSize = 14.sp, modifier = Modifier.weight(1f))
                        Text(if (qtyError == null) "$addKcal kcal" else "—", color = Mint, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MacroBox("PROTEIN", if (qtyError == null) String.format(Locale.US, "%.1f g", item.proteinPer100g * factor) else "—", Mint, Modifier.weight(1f))
                        MacroBox("CARBS", if (qtyError == null) String.format(Locale.US, "%.1f g", item.carbsPer100g * factor) else "—", Cyan, Modifier.weight(1f))
                        MacroBox("FAT", if (qtyError == null) String.format(Locale.US, "%.1f g", item.fatPer100g * factor) else "—", Amber, Modifier.weight(1f))
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

// ───────────────────────────── Recipe editor ─────────────────────────────

@Composable
fun RecipeScreen(onBack: () -> Unit) {
    val vm = rememberFitViewModel()
    val state by vm.state.collectAsStateWithLifecycle()
    val recipe = state.recipe
    val editing = recipe.id != null || state.recipeTargetKey != null
    val badLines = remember { mutableStateListOf<String>() }
    val batch = recipe.basis == "batch"
    val canSave = !state.busy && recipe.name.isNotBlank() && recipe.lines.isNotEmpty() && badLines.isEmpty()

    MealScaffold(
        contextLabel = if (editing) "Edit recipe" else "New recipe",
        onBack = onBack,
        footer = {
            PrimaryButton(
                if (state.busy) "Saving…" else "Save personal recipe",
                onClick = { vm.saveRecipe(true) },
                enabled = canSave,
                showArrow = false,
            )
            SecondaryButton(if (editing) "Discard changes" else "Cancel", onClick = onBack)
            if (!editing) {
                Text(
                    "Save to library only",
                    color = Mint,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().clickable(enabled = canSave) { vm.saveRecipe(false) }.padding(vertical = 8.dp),
                )
            }
        },
    ) {
        Text(if (editing) "Edit Recipe" else "Create Recipe", color = Ink, fontSize = 28.sp, fontWeight = FontWeight.Bold, lineHeight = 33.sp)
        Spacer(Modifier.height(8.dp))
        Text("Change ingredients and amounts to match how you cook.", color = InkMuted, fontSize = 14.sp, lineHeight = 20.sp)
        Spacer(Modifier.height(16.dp))

        // Name + live per-serving energy
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(SelectedTint)
                .border(1.dp, Mint.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
                .padding(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BasicTextField(
                    value = recipe.name,
                    onValueChange = { value -> vm.editRecipe { it.copy(name = value.take(60)) } },
                    singleLine = true,
                    textStyle = TextStyle(color = Ink, fontSize = 17.sp, fontWeight = FontWeight.Bold),
                    cursorBrush = SolidColor(Mint),
                    modifier = Modifier.weight(1f),
                    decorationBox = { inner ->
                        if (recipe.name.isEmpty()) Text("Recipe name", color = InkMuted, fontSize = 17.sp)
                        inner()
                    },
                )
                Text("${recipe.perServingKcal.roundToInt()} kcal", color = Mint, fontWeight = FontWeight.Bold, fontSize = 22.sp, modifier = Modifier.padding(start = 12.dp))
            }
            Spacer(Modifier.height(4.dp))
            Text(
                "Per serving" + if (recipe.perServingGrams > 0) " · ~${recipe.perServingGrams.roundToInt()} g" else "",
                color = InkMuted,
                fontSize = 12.sp,
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MacroBox("PROTEIN", "${recipe.perServingProtein.roundToInt()} g", Mint, Modifier.weight(1f))
                MacroBox("CARBS", "${recipe.perServingCarbs.roundToInt()} g", Cyan, Modifier.weight(1f))
                MacroBox("FAT", "${recipe.perServingFat.roundToInt()} g", Amber, Modifier.weight(1f))
            }
        }

        Spacer(Modifier.height(14.dp))
        FieldCard {
            SectionLabel(
                "Recipe amounts",
                info = "One serving: the amounts below are what you eat. Whole batch: amounts are for the whole pot, divided by the number of servings.",
            )
            SegmentedToggle(
                options = listOf("One serving", "Whole batch"),
                selectedIndex = if (batch) 1 else 0,
                onSelect = { index -> vm.editRecipe { it.copy(basis = if (index == 0) "serving" else "batch") } },
                modifier = Modifier.fillMaxWidth(),
                height = 44.dp,
            )
            if (batch) {
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Servings", color = Ink, fontSize = 14.sp, modifier = Modifier.weight(1f))
                    RoundStepButton(plus = false, enabled = recipe.servings > 1, onClick = { vm.editRecipe { it.copy(servings = (it.servings - 1).coerceAtLeast(1)) } })
                    Text("${recipe.servings}", color = Ink, fontWeight = FontWeight.Bold, fontSize = 18.sp, modifier = Modifier.width(48.dp), textAlign = TextAlign.Center)
                    RoundStepButton(plus = true, enabled = recipe.servings < 50, onClick = { vm.editRecipe { it.copy(servings = (it.servings + 1).coerceAtMost(50)) } })
                }
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Cooked batch weight", color = Ink, fontSize = 14.sp, modifier = Modifier.weight(1f))
                    Text("Optional", color = InkMuted, fontSize = 12.sp, modifier = Modifier.padding(end = 10.dp))
                    AmountField(
                        value = recipe.batchGrams?.let { if (it == it.toInt().toDouble()) it.toInt().toString() else it.toString() }.orEmpty(),
                        onValue = { text ->
                            val cleaned = text.filter { it.isDigit() || it == '.' }.take(7)
                            vm.editRecipe { it.copy(batchGrams = cleaned.toDoubleOrNull()?.takeIf { v -> v > 0 }) }
                        },
                        suffix = "g",
                        error = false,
                        modifier = Modifier.width(120.dp),
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        FieldCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Ingredients", color = Ink, fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.weight(1f))
                Text(
                    "+ Add ingredient",
                    color = Mint,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    modifier = Modifier.clip(CircleShape).clickable { vm.openIngredients() }.padding(horizontal = 8.dp, vertical = 6.dp),
                )
            }
            if (recipe.lines.isEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text("No ingredients yet. Add the first one to see calories.", color = InkMuted, fontSize = 13.sp)
            }
            recipe.lines.forEachIndexed { index, line ->
                key("${index}_${line.ingredientId}_${line.name}") {
                    val rowKey = "${index}_${line.ingredientId}"
                    var text by remember { mutableStateOf(if (line.grams > 0) line.grams.roundToInt().toString() else "") }
                    val editable = line.grams > 0
                    val error = if (editable) PortionMath.quantityError(text, "g") else null
                    LaunchedEffect(error) {
                        if (error != null) { if (rowKey !in badLines) badLines.add(rowKey) } else badLines.remove(rowKey)
                    }
                    DisposableEffect(rowKey) { onDispose { badLines.remove(rowKey) } }
                    Box(Modifier.fillMaxWidth().padding(top = 12.dp).height(1.dp).background(Line))
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(line.name, color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                            Text(
                                "${line.kcal.roundToInt()} kcal · ${line.proteinG.roundToInt()} g protein",
                                color = InkMuted,
                                fontSize = 12.sp,
                            )
                        }
                        if (editable) {
                            AmountField(
                                value = text,
                                onValue = { input ->
                                    text = input.filter { it.isDigit() || it == '.' }.take(7)
                                    if (PortionMath.quantityError(text, "g") == null) vm.setRecipeLineGrams(index, text.toDouble())
                                },
                                suffix = "g",
                                error = error != null,
                                modifier = Modifier.width(110.dp),
                            )
                        } else {
                            Text("1 serving", color = InkMuted, fontSize = 13.sp)
                        }
                    }
                    error?.let { Text(it, color = Danger, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp)) }
                    Text(
                        "Remove",
                        color = Danger,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(top = 6.dp).clickable { vm.removeRecipeLine(index) },
                    )
                }
            }
        }
        state.error?.let {
            Spacer(Modifier.height(12.dp))
            InlineError(it)
        }
        Spacer(Modifier.height(8.dp))
    }
}

// ───────────────────────────── Shared pieces ─────────────────────────────

@Composable
private fun MealScaffold(
    contextLabel: String,
    onBack: () -> Unit,
    backIcon: ImageVector = Icons.AutoMirrored.Filled.ArrowBack,
    trailing: @Composable () -> Unit = {},
    footer: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    Column(Modifier.fillMaxSize().background(Canvas).statusBarsPadding().navigationBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(CardRest)
                    .border(1.dp, Line, CircleShape)
                    .clickable(onClick = onBack)
                    .semantics { contentDescription = "Back" },
                contentAlignment = Alignment.Center,
            ) {
                Icon(backIcon, contentDescription = null, tint = Ink, modifier = Modifier.size(18.dp))
            }
            Text("FitPath", color = Mint, fontWeight = FontWeight.Bold, fontSize = 18.sp, modifier = Modifier.padding(start = 12.dp))
            Spacer(Modifier.weight(1f))
            trailing()
            Text(contextLabel, color = InkMuted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 6.dp))
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp)) {
            content()
        }
        if (footer != null) {
            Box(Modifier.fillMaxWidth().height(1.dp).background(Line))
            Column(
                Modifier.fillMaxWidth().background(Canvas).padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) { footer() }
        }
    }
}

/**
 * Portion control shared by staples, dish picker and plate rows: gram field (when the catalogue
 * knows the serving weight) plus ½ / 1 / 1½ / 2 serving chips.
 */
@Composable
private fun PortionEditor(portion: Double, servingGrams: Double?, onPortion: (Double) -> Unit) {
    var text by remember { mutableStateOf(servingGrams?.let { PortionMath.portionToGrams(portion, it).toString() }.orEmpty()) }
    LaunchedEffect(portion, servingGrams) {
        if (servingGrams != null) {
            val grams = PortionMath.portionToGrams(portion, servingGrams)
            if (text.toIntOrNull() != grams) text = grams.toString()
        }
    }
    val typedPortion = if (servingGrams != null) text.toIntOrNull()?.let { PortionMath.gramsToPortion(it.toDouble(), servingGrams) } else null
    val outOfRange = servingGrams != null && (typedPortion == null || typedPortion < PortionMath.MIN_PORTION || typedPortion > PortionMath.MAX_PORTION)
    Column(Modifier.fillMaxWidth()) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
            PortionMath.servingChips.forEach { chip ->
                Pill(PortionMath.servingsText(chip), abs(portion - chip) < 0.01) { onPortion(chip) }
            }
        }
        if (servingGrams != null) {
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                AmountField(
                    value = text,
                    onValue = { input ->
                        text = input.filter { it.isDigit() }.take(5)
                        val grams = text.toIntOrNull()
                        if (grams != null && grams > 0) {
                            val p = PortionMath.gramsToPortion(grams.toDouble(), servingGrams)
                            if (p in PortionMath.MIN_PORTION..PortionMath.MAX_PORTION) onPortion(p)
                        }
                    },
                    suffix = "g",
                    error = outOfRange,
                    modifier = Modifier.width(120.dp),
                )
                Spacer(Modifier.weight(1f))
                Text(PortionMath.servingsText(portion), color = InkMuted, fontSize = 13.sp)
            }
            if (outOfRange) {
                Spacer(Modifier.height(4.dp))
                Text(
                    "Enter ${PortionMath.portionToGrams(PortionMath.MIN_PORTION, servingGrams)}–${PortionMath.portionToGrams(PortionMath.MAX_PORTION, servingGrams)} g.",
                    color = Danger,
                    fontSize = 12.sp,
                )
            }
        }
    }
}

@Composable
private fun AmountField(
    value: String,
    onValue: (String) -> Unit,
    suffix: String,
    error: Boolean,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Canvas)
            .border(1.dp, if (error) Danger else Line, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValue,
            singleLine = true,
            textStyle = TextStyle(color = Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.End),
            cursorBrush = SolidColor(Mint),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.weight(1f),
        )
        Text(suffix, color = InkMuted, fontSize = 13.sp, modifier = Modifier.padding(start = 8.dp))
    }
}

@Composable
private fun Pill(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .clip(CircleShape)
            .background(if (selected) Mint else Canvas)
            .border(1.dp, if (selected) Mint else Line, CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, color = if (selected) OnMint else Ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
private fun SelectDot(selected: Boolean) {
    if (selected) {
        Box(Modifier.size(26.dp).clip(CircleShape).background(Mint), contentAlignment = Alignment.Center) {
            Icon(Icons.Filled.Check, contentDescription = "Selected", tint = OnMint, modifier = Modifier.size(16.dp))
        }
    } else {
        Box(Modifier.size(26.dp).clip(CircleShape).border(1.5.dp, Line, CircleShape))
    }
}

@Composable
private fun OutlineAction(label: String, icon: ImageVector, modifier: Modifier, onClick: () -> Unit) {
    Row(
        modifier
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, Mint.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = Mint, modifier = Modifier.size(16.dp))
        Text("  $label", color = Mint, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
private fun EmptyHint(text: String) {
    Text(
        text,
        color = InkMuted,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, Line, RoundedCornerShape(14.dp))
            .padding(18.dp),
    )
}

@Composable
private fun InlineError(message: String, actionLabel: String? = null, onAction: () -> Unit = {}) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Danger.copy(alpha = 0.10f))
            .border(1.dp, Danger.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = Danger, modifier = Modifier.size(20.dp))
        Text(message, color = Ink, fontSize = 13.sp, lineHeight = 18.sp, modifier = Modifier.weight(1f).padding(start = 12.dp))
        if (actionLabel != null) {
            Text(actionLabel, color = Mint, fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.clickable(onClick = onAction).padding(start = 10.dp))
        }
    }
}

@Composable
private fun SearchField(value: String, hint: String, onChange: (String) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(CardRest)
            .border(1.dp, Line, RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Filled.Search, contentDescription = null, tint = InkMuted, modifier = Modifier.size(20.dp))
        BasicTextField(
            value = value,
            onValueChange = onChange,
            textStyle = TextStyle(color = Ink, fontSize = 15.sp),
            cursorBrush = SolidColor(Mint),
            modifier = Modifier.weight(1f).padding(horizontal = 10.dp, vertical = 14.dp),
            singleLine = true,
            decorationBox = { inner ->
                if (value.isEmpty()) Text(hint, color = InkMuted)
                inner()
            },
        )
        if (value.isNotEmpty()) {
            Icon(
                Icons.Filled.Close,
                contentDescription = "Clear search",
                tint = InkMuted,
                modifier = Modifier.size(20.dp).clickable { onChange("") },
            )
        }
    }
}

@Composable
private fun MacroUnderline(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = InkMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        Text(value, color = Ink, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        Box(Modifier.padding(top = 4.dp).width(36.dp).height(3.dp).clip(CircleShape).background(color))
    }
}

@Composable
private fun MacroBox(label: String, value: String, color: Color, modifier: Modifier) {
    Column(
        modifier.clip(RoundedCornerShape(12.dp)).background(Canvas).padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(label, color = InkMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        Text(value, color = color, fontWeight = FontWeight.Bold, fontSize = 15.sp)
    }
}

private fun unitText(portion: Double, unit: String): String {
    val plural = if (portion > 1.0 && !unit.endsWith("s")) "${unit}s" else unit
    return "${PortionMath.label(portion)} $plural"
}
