@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.grittech.pathfit.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Balance
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.DirectionsBike
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Female
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Male
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Pool
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SportsTennis
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.Transgender
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Weekend
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.grittech.pathfit.domain.PaceLogic
import com.grittech.pathfit.domain.PlaceResolver
import com.grittech.pathfit.domain.ProfileRules
import com.grittech.pathfit.domain.WeightRules
import com.grittech.pathfit.model.RegionOption
import com.grittech.pathfit.R
import com.grittech.pathfit.ui.components.DisclaimerNote
import com.grittech.pathfit.ui.components.FieldCard
import com.grittech.pathfit.ui.components.LegalCopy
import com.grittech.pathfit.ui.components.OnboardHeader
import com.grittech.pathfit.ui.components.PrimaryButton
import com.grittech.pathfit.ui.components.RoundStepButton
import com.grittech.pathfit.ui.components.SectionLabel
import com.grittech.pathfit.ui.components.SegmentedToggle
import com.grittech.pathfit.ui.components.SelectedTint
import com.grittech.pathfit.ui.components.rememberFitViewModel
import com.grittech.pathfit.ui.theme.Amber
import com.grittech.pathfit.ui.theme.Canvas
import com.grittech.pathfit.ui.theme.CardHighest
import com.grittech.pathfit.ui.theme.CardRest
import com.grittech.pathfit.ui.theme.Cyan
import com.grittech.pathfit.ui.theme.Danger
import com.grittech.pathfit.ui.theme.Ink
import com.grittech.pathfit.ui.theme.InkMuted
import com.grittech.pathfit.ui.theme.Line
import com.grittech.pathfit.ui.theme.Mint
import com.grittech.pathfit.ui.theme.OnMint
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.roundToInt

private const val MIN_AGE_YEARS = 13

// ───────────────────────────── Step 1 · About you ─────────────────────────────

@Composable
fun AboutScreen(onNext: () -> Unit) {
    val vm = rememberFitViewModel()
    val draft = vm.state.collectAsStateWithLifecycle().value.draft
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var pickPlace by remember { mutableStateOf(false) }
    var placeQuery by remember { mutableStateOf("") }
    val deviceCountry = remember { PlaceResolver.supportedCountry(Locale.getDefault().country) }
    var browseCountry by remember { mutableStateOf(draft.countryCode.ifBlank { deviceCountry ?: "PK" }) }
    var browseRegion by remember {
        mutableStateOf(draft.regionKey ?: PlaceResolver.regionsFor(browseCountry).firstOrNull()?.key)
    }
    var detecting by remember { mutableStateOf(false) }
    var usingCurrent by rememberSaveable { mutableStateOf(false) }
    var locationHint by remember { mutableStateOf<String?>(null) }

    fun applyPlace(option: RegionOption, current: Boolean) {
        vm.editDraft {
            it.copy(locationLabel = option.label, countryCode = option.countryCode, regionKey = option.regionKey)
        }
        browseCountry = option.countryCode
        browseRegion = option.regionKey
        usingCurrent = current
        pickPlace = false
        locationHint = null
    }

    fun detectLocation() {
        if (detecting) return
        detecting = true
        locationHint = null
        scope.launch {
            when (val result = lookupDevicePlace(context)) {
                is PlaceLookup.Found -> applyPlace(result.place, current = true)
                PlaceLookup.NoPermission -> locationHint = "Location access is off. Search for your city instead."
                PlaceLookup.ServicesOff -> locationHint = "Turn on device location, or search for your city."
                PlaceLookup.Unavailable -> locationHint = "Couldn't detect your location. Search for your city instead."
            }
            detecting = false
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants ->
        if (grants.values.any { it }) detectLocation()
        else locationHint = "Location access was declined. Search for your city instead."
    }

    val hasPlace = draft.locationLabel.isNotBlank() && draft.countryCode.isNotBlank()

    OnboardScaffold(
        footer = {
            PrimaryButton(
                "Continue",
                onClick = {
                    vm.markStep("biometrics")
                    onNext()
                },
                enabled = draft.displayName.isNotBlank() && hasPlace,
            )
        },
    ) {
        OnboardHeader(1, "About You", "Personalize your profile and food catalog.")
        Spacer(Modifier.height(24.dp))

        SectionLabel("Name")
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(CardRest)
                .border(1.dp, Line, RoundedCornerShape(16.dp))
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Filled.Person, contentDescription = null, tint = InkMuted, modifier = Modifier.size(20.dp))
            BasicTextField(
                value = draft.displayName,
                onValueChange = { value -> vm.editDraft { it.copy(displayName = value.take(40)) } },
                singleLine = true,
                textStyle = TextStyle(color = Ink, fontSize = 16.sp),
                cursorBrush = SolidColor(Mint),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                modifier = Modifier.weight(1f).padding(horizontal = 10.dp, vertical = 16.dp),
                decorationBox = { inner ->
                    if (draft.displayName.isEmpty()) Text("What should we call you?", color = InkMuted)
                    inner()
                },
            )
        }

        Spacer(Modifier.height(20.dp))
        SectionLabel(
            "Location",
            info = "Your location tailors the food catalog to regional dishes and portion sizes. It is never shared.",
        )
        LocationCard(
            title = draft.locationLabel,
            detail = listOfNotNull(
                PlaceResolver.regionName(draft.regionKey),
                draft.countryCode.takeIf { it.isNotBlank() }?.let(PlaceResolver::countryName),
            ).distinct().joinToString(" · "),
            selected = hasPlace,
            current = usingCurrent && hasPlace,
            onClick = {
                placeQuery = ""
                pickPlace = true
            },
        )
        Spacer(Modifier.height(10.dp))
        CurrentLocationButton(
            selected = usingCurrent && hasPlace,
            detecting = detecting,
            onClick = {
                if (hasLocationPermission(context)) detectLocation()
                else permissionLauncher.launch(
                    arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION),
                )
            },
        )
        locationHint?.let {
            Spacer(Modifier.height(8.dp))
            Text(it, color = Amber, fontSize = 12.sp, lineHeight = 16.sp)
        }
    }

    if (pickPlace) {
        PlacePickerDialog(
            query = placeQuery,
            onQuery = { placeQuery = it },
            country = browseCountry,
            region = browseRegion,
            selectedLabel = draft.locationLabel,
            onCountry = { code ->
                browseCountry = code
                browseRegion = PlaceResolver.regionsFor(code).firstOrNull()?.key
                placeQuery = ""
            },
            onRegion = {
                browseRegion = it
                placeQuery = ""
            },
            onPick = { applyPlace(it, current = false) },
            onUseTyped = { applyPlace(PlaceResolver.custom(it, browseCountry), current = false) },
            onDismiss = { pickPlace = false },
        )
    }
}

@Composable
private fun LocationCard(title: String, detail: String, selected: Boolean, current: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) SelectedTint else CardRest)
            .border(1.dp, if (selected) Mint.copy(alpha = 0.7f) else Line, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Filled.LocationOn, contentDescription = null, tint = if (selected) Mint else InkMuted, modifier = Modifier.size(22.dp))
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Text(
                if (selected) title else "Select your city or area",
                color = if (selected) Ink else InkMuted,
                fontSize = 16.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (selected && detail.isNotBlank()) {
                Text(detail, color = InkMuted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        when {
            current -> Text(
                "Current",
                color = OnMint,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.clip(CircleShape).background(Mint).padding(horizontal = 9.dp, vertical = 3.dp),
            )
            selected -> Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = Mint, modifier = Modifier.size(22.dp))
            else -> Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = InkMuted, modifier = Modifier.size(22.dp))
        }
    }
}

@Composable
private fun CurrentLocationButton(selected: Boolean, detecting: Boolean, onClick: () -> Unit) {
    val tone = if (selected) Mint else Ink
    Row(
        Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) SelectedTint else Color.Transparent)
            .border(1.dp, if (selected) Mint.copy(alpha = 0.7f) else Line, RoundedCornerShape(14.dp))
            .clickable(enabled = !detecting, onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        when {
            detecting -> {
                CircularProgressIndicator(Modifier.size(18.dp), color = Mint, strokeWidth = 2.dp)
                Text("  Detecting location…", color = InkMuted, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
            selected -> {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = tone, modifier = Modifier.size(18.dp))
                Text("  Using current location", color = tone, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
            else -> {
                Icon(Icons.Filled.MyLocation, contentDescription = null, tint = tone, modifier = Modifier.size(18.dp))
                Text("  Use current location", color = tone, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun PlacePickerDialog(
    query: String,
    onQuery: (String) -> Unit,
    country: String,
    region: String?,
    selectedLabel: String,
    onCountry: (String) -> Unit,
    onRegion: (String) -> Unit,
    onPick: (RegionOption) -> Unit,
    onUseTyped: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var chooseCountry by remember { mutableStateOf(false) }
    val typed = query.trim()
    val catalog = PlaceResolver.hasRegionCatalog(country)
    val hits = when {
        !catalog -> emptyList()
        typed.isNotBlank() -> PlaceResolver.search(typed).filter { it.countryCode == country }
        else -> region?.let { PlaceResolver.citiesFor(it) }.orEmpty()
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            if (typed.isNotBlank()) TextButton(onClick = { onUseTyped(typed) }) { Text("Use “${typed.take(18)}”") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        title = { Text("Choose location") },
        text = {
            Column {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(CardRest)
                        .border(1.dp, Line, RoundedCornerShape(12.dp))
                        .clickable { chooseCountry = true }
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Country", color = InkMuted, fontSize = 12.sp)
                    Text(
                        PlaceResolver.countryName(country),
                        color = Ink,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f).padding(start = 12.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = InkMuted, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.height(10.dp))
                BasicTextField(
                    value = query,
                    onValueChange = onQuery,
                    singleLine = true,
                    textStyle = TextStyle(color = Ink, fontSize = 16.sp),
                    cursorBrush = SolidColor(Mint),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(CardRest)
                        .border(1.dp, Line, RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    decorationBox = { inner ->
                        if (query.isEmpty()) Text(if (catalog) "Search city or area" else "Type your city or area", color = InkMuted)
                        inner()
                    },
                )
                Spacer(Modifier.height(12.dp))
                if (catalog) {
                    Text("Region", color = InkMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PlaceResolver.regionsFor(country).forEach { node ->
                            ChoiceChip(node.name, node.key == region) { onRegion(node.key) }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("City", color = InkMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Column(Modifier.height(170.dp).verticalScroll(rememberScrollState())) {
                        hits.forEach { option ->
                            Text(
                                option.label,
                                color = if (option.label == selectedLabel) Mint else Ink,
                                modifier = Modifier.fillMaxWidth().clickable { onPick(option) }.padding(vertical = 12.dp),
                            )
                        }
                        if (hits.isEmpty()) {
                            Text(
                                if (typed.isNotBlank()) "Not in the list? Tap “Use” to continue with what you typed."
                                else "Select a region to see cities.",
                                color = InkMuted,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(vertical = 12.dp),
                            )
                        }
                    }
                } else {
                    Text(
                        "Enter your city or area, then tap “Use”. You can also continue with just your country.",
                        color = InkMuted,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                    )
                    Spacer(Modifier.height(12.dp))
                    ChoiceChip("Use ${PlaceResolver.countryName(country)} only", false) {
                        onPick(RegionOption(PlaceResolver.countryName(country), country, null))
                    }
                }
            }
        },
    )
    if (chooseCountry) {
        CountryListDialog(
            selected = country,
            onSelect = {
                chooseCountry = false
                onCountry(it)
            },
            onDismiss = { chooseCountry = false },
        )
    }
}

@Composable
private fun CountryListDialog(selected: String, onSelect: (String) -> Unit, onDismiss: () -> Unit) {
    var search by remember { mutableStateOf("") }
    val countries = PlaceResolver.searchCountries(search)
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } },
        title = { Text("Select country") },
        text = {
            Column {
                BasicTextField(
                    value = search,
                    onValueChange = { search = it },
                    singleLine = true,
                    textStyle = TextStyle(color = Ink, fontSize = 16.sp),
                    cursorBrush = SolidColor(Mint),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(CardRest)
                        .border(1.dp, Line, RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    decorationBox = { inner ->
                        if (search.isEmpty()) Text("Search countries", color = InkMuted)
                        inner()
                    },
                )
                Spacer(Modifier.height(8.dp))
                LazyColumn(Modifier.height(320.dp)) {
                    items(countries, key = { it.code }) { node ->
                        Row(
                            Modifier.fillMaxWidth().clickable { onSelect(node.code) }.padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                node.name,
                                color = if (node.code == selected) Mint else Ink,
                                fontWeight = if (node.code == selected) FontWeight.SemiBold else FontWeight.Normal,
                                modifier = Modifier.weight(1f),
                            )
                            if (node.code == selected) {
                                Icon(Icons.Filled.Check, contentDescription = null, tint = Mint, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                    if (countries.isEmpty()) {
                        item { Text("No country found.", color = InkMuted, modifier = Modifier.padding(vertical = 12.dp)) }
                    }
                }
            }
        },
    )
}

@Composable
private fun ChoiceChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Text(
        label,
        color = if (selected) OnMint else Ink,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier
            .clip(CircleShape)
            .background(if (selected) Mint else CardRest)
            .border(1.dp, if (selected) Mint else Line, CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
    )
}

// ───────────────────────────── Step 2 · Biometrics ─────────────────────────────

@Composable
fun BiometricsScreen(onNext: () -> Unit, onBack: () -> Unit) {
    val vm = rememberFitViewModel()
    val draft = vm.state.collectAsStateWithLifecycle().value.draft
    var showDate by remember { mutableStateOf(false) }
    val age = ProfileRules.ageYears(draft.dateOfBirth)
    val formulaSex = ProfileRules.formulaSex(draft.gender, draft.sexAtBirth)
    val canContinue = age != null && age >= MIN_AGE_YEARS && formulaSex != null

    OnboardScaffold(
        footer = {
            PrimaryButton("Continue", onClick = {
                vm.markStep("activity_goals")
                onNext()
            }, enabled = canContinue)
        },
    ) {
        OnboardHeader(2, "Your Biometrics", "Used to calibrate your calorie baseline.", onBack)
        Spacer(Modifier.height(24.dp))

        SectionLabel("Date of birth")
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(CardRest)
                .border(1.dp, Line, RoundedCornerShape(16.dp))
                .clickable { showDate = true }
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Filled.CalendarMonth, contentDescription = null, tint = InkMuted, modifier = Modifier.size(20.dp))
            Text(
                if (age != null) prettyDob(draft.dateOfBirth) else "Select date of birth",
                color = if (age != null) Ink else InkMuted,
                fontSize = 16.sp,
                modifier = Modifier.weight(1f).padding(start = 12.dp),
            )
            if (age != null) Text("$age yrs", color = InkMuted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
        if (age != null && age < 18) {
            Spacer(Modifier.height(8.dp))
            NoteRow(Icons.Filled.Warning, Amber, "Calorie targets stay paused under 18.")
        }

        Spacer(Modifier.height(24.dp))
        SectionLabel(
            "Gender",
            info = "Calorie equations use a male or female baseline. Choose Other if you prefer, then pick the formula that fits you best.",
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GenderOption("Male", Icons.Filled.Male, draft.gender == "male", Modifier.weight(1f)) {
                vm.editDraft { it.copy(gender = "male", sexAtBirth = "male") }
            }
            GenderOption("Female", Icons.Filled.Female, draft.gender == "female", Modifier.weight(1f)) {
                vm.editDraft { it.copy(gender = "female", sexAtBirth = "female") }
            }
            GenderOption("Other", Icons.Filled.Transgender, draft.gender == "other", Modifier.weight(1f)) {
                vm.editDraft {
                    if (it.gender == "other") it else it.copy(gender = "other", sexAtBirth = "")
                }
            }
        }
        AnimatedVisibility(draft.gender == "other") {
            Column {
                Spacer(Modifier.height(16.dp))
                SectionLabel(
                    "Calorie formula",
                    info = "Targets are calculated with a male or female baseline equation. Pick the closer match.",
                )
                SegmentedToggle(
                    options = listOf("Female-based", "Male-based"),
                    selectedIndex = when (draft.sexAtBirth) {
                        "female" -> 0
                        "male" -> 1
                        else -> -1
                    },
                    onSelect = { index -> vm.editDraft { it.copy(sexAtBirth = if (index == 0) "female" else "male") } },
                    modifier = Modifier.fillMaxWidth(),
                    height = 44.dp,
                )
            }
        }

        Spacer(Modifier.height(24.dp))
        HeightCard(
            heightCm = draft.heightCm,
            unit = draft.heightUnit,
            onUnit = { unit -> vm.editDraft { it.copy(heightUnit = unit) } },
            onHeight = { cm -> vm.editDraft { it.copy(heightCm = cm.coerceIn(120, 230)) } },
        )
    }

    if (showDate) {
        val utc = TimeZone.getTimeZone("UTC")
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = utc }
        val latest = Calendar.getInstance(utc).apply { add(Calendar.YEAR, -MIN_AGE_YEARS) }
        val earliestYear = 1920
        val startMonth = Calendar.getInstance(utc).apply { add(Calendar.YEAR, -25) }.timeInMillis
        val picker = rememberDatePickerState(
            initialSelectedDateMillis = runCatching { fmt.parse(draft.dateOfBirth)?.time }.getOrNull(),
            initialDisplayedMonthMillis = if (draft.dateOfBirth.isBlank()) startMonth else null,
            yearRange = earliestYear..latest.get(Calendar.YEAR),
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis <= latest.timeInMillis
                override fun isSelectableYear(year: Int) = year in earliestYear..latest.get(Calendar.YEAR)
            },
        )
        DatePickerDialog(
            onDismissRequest = { showDate = false },
            confirmButton = {
                TextButton(
                    enabled = picker.selectedDateMillis != null,
                    onClick = {
                        picker.selectedDateMillis?.let { millis -> vm.editDraft { it.copy(dateOfBirth = fmt.format(millis)) } }
                        showDate = false
                    },
                ) { Text("Set") }
            },
            dismissButton = { TextButton(onClick = { showDate = false }) { Text("Cancel") } },
        ) { DatePicker(state = picker) }
    }
}

@Composable
private fun GenderOption(label: String, icon: ImageVector, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier
            .height(76.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) SelectedTint else CardRest)
            .border(1.dp, if (selected) Mint.copy(alpha = 0.8f) else Line, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(icon, contentDescription = null, tint = if (selected) Mint else InkMuted, modifier = Modifier.size(24.dp))
        Spacer(Modifier.height(6.dp))
        Text(label, color = if (selected) Mint else Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun NoteRow(icon: ImageVector, tint: Color, text: String) {
    Row(verticalAlignment = Alignment.Top) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp).padding(top = 1.dp))
        Text(text, color = tint, fontSize = 12.sp, lineHeight = 16.sp, modifier = Modifier.padding(start = 8.dp))
    }
}

@Composable
private fun HeightCard(heightCm: Int, unit: String, onUnit: (String) -> Unit, onHeight: (Int) -> Unit) {
    val feet = unit == "ft"
    fun snap(cm: Int) = if (feet) ProfileRules.inchesToCm(ProfileRules.cmToTotalInches(cm)) else cm
    FieldCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Height", color = Ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            SegmentedToggle(
                options = listOf("cm", "ft"),
                selectedIndex = if (feet) 1 else 0,
                onSelect = { onUnit(if (it == 0) "cm" else "ft") },
                modifier = Modifier.width(112.dp),
                height = 36.dp,
            )
        }
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                if (feet) ProfileRules.cmToFeet(heightCm) else "$heightCm",
                color = Ink,
                fontSize = 40.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 44.sp,
            )
            Text(
                if (feet) "  ft · in" else "  cm",
                color = InkMuted,
                fontSize = 14.sp,
                modifier = Modifier.padding(bottom = 7.dp),
            )
        }
        Text(
            if (feet) "≈ $heightCm cm" else "≈ ${ProfileRules.cmToFeet(heightCm)}",
            color = Cyan,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            RoundStepButton(plus = false, onClick = { onHeight(ProfileRules.bumpHeightCm(heightCm, unit, -1)) })
            Slider(
                value = heightCm.toFloat(),
                onValueChange = { onHeight(snap(it.roundToInt())) },
                valueRange = 120f..230f,
                colors = mintSlider(),
                modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
            )
            RoundStepButton(plus = true, onClick = { onHeight(ProfileRules.bumpHeightCm(heightCm, unit, 1)) })
        }
    }
}

// ───────────────────────────── Step 3 · Activity & goal ─────────────────────────────

@Composable
fun ActivityScreen(onNext: () -> Unit, onBack: () -> Unit) {
    val vm = rememberFitViewModel()
    val draft = vm.state.collectAsStateWithLifecycle().value.draft
    OnboardScaffold(
        footer = {
            PrimaryButton("Continue", onClick = {
                vm.markStep("weight_goal")
                onNext()
            })
        },
    ) {
        OnboardHeader(3, "Activity & Goal", "How active you are and what you want to achieve.", onBack)
        Spacer(Modifier.height(20.dp))

        SectionLabel(
            "Daily activity",
            info = "Your usual week outside planned workouts. It sets your baseline calorie burn.",
        )
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ActivityRow("Sedentary", "Desk work, light steps", Icons.Filled.Weekend, draft.activityLevel == "sedentary") {
                vm.editDraft { it.copy(activityLevel = "sedentary") }
            }
            ActivityRow("Moderate", "Active 3–4 days a week", Icons.Filled.FitnessCenter, draft.activityLevel == "moderate") {
                vm.editDraft { it.copy(activityLevel = "moderate") }
            }
            ActivityRow("Active", "Intense training most days", Icons.Filled.DirectionsRun, draft.activityLevel == "active") {
                vm.editDraft { it.copy(activityLevel = "active") }
            }
        }

        Spacer(Modifier.height(16.dp))
        SectionLabel(
            "Primary goal",
            info = ProfileRules.strategyCopy(draft).let { "${it.first}. ${it.second}" } +
                " Weight loss uses a safe daily deficit, muscle gain a small surplus.",
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GoalTile("Weight loss", "Gradual fat loss", Icons.Filled.TrendingDown, draft.goal == "lose", Modifier.weight(1f)) { vm.setGoal("lose") }
            GoalTile("Maintain", "Keep your weight", Icons.Filled.Balance, draft.goal == "maintain", Modifier.weight(1f)) { vm.setGoal("maintain") }
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GoalTile("Build muscle", "Lean mass, strength", Icons.Filled.FitnessCenter, draft.goal == "build_muscle", Modifier.weight(1f)) { vm.setGoal("build_muscle") }
            GoalTile("Eat healthier", "Better nutrition", Icons.Filled.Favorite, draft.goal == "eat_healthier", Modifier.weight(1f)) { vm.setGoal("eat_healthier") }
        }
    }
}

@Composable
private fun ActivityRow(title: String, body: String, icon: ImageVector, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) SelectedTint else CardRest)
            .border(1.dp, if (selected) Mint.copy(alpha = 0.8f) else Line, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(32.dp).clip(RoundedCornerShape(9.dp)).background(if (selected) Mint.copy(alpha = 0.16f) else Canvas),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = if (selected) Mint else InkMuted, modifier = Modifier.size(17.dp))
        }
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Text(title, color = if (selected) Mint else Ink, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            Text(body, color = InkMuted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        RadioDot(selected)
    }
}

@Composable
private fun RadioDot(selected: Boolean) {
    if (selected) {
        Box(Modifier.size(20.dp).clip(CircleShape).background(Mint), contentAlignment = Alignment.Center) {
            Icon(Icons.Filled.Check, contentDescription = null, tint = OnMint, modifier = Modifier.size(13.dp))
        }
    } else {
        Box(Modifier.size(20.dp).clip(CircleShape).border(1.5.dp, Line, CircleShape))
    }
}

@Composable
private fun GoalTile(title: String, body: String, icon: ImageVector, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier
            .height(88.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) SelectedTint else CardRest)
            .border(1.dp, if (selected) Mint.copy(alpha = 0.8f) else Line, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(12.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = if (selected) Mint else InkMuted, modifier = Modifier.size(20.dp))
            Spacer(Modifier.weight(1f))
            RadioDot(selected)
        }
        Spacer(Modifier.weight(1f))
        Text(title, color = if (selected) Mint else Ink, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1)
        Text(body, color = InkMuted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

// ───────────────────────────── Step 4 · Weight ─────────────────────────────

@Composable
fun WeightScreen(onNext: () -> Unit, onBack: () -> Unit) {
    val vm = rememberFitViewModel()
    val draft = vm.state.collectAsStateWithLifecycle().value.draft
    val tracksTarget = draft.goal == "lose" || draft.goal == "build_muscle"
    val lb = draft.weightUnit == "lb"
    var confirm by remember { mutableStateOf(false) }

    // Start the goal on the correct side of the current weight when the user switched goals.
    androidx.compose.runtime.LaunchedEffect(draft.goal) {
        if (draft.goal == "lose" && draft.targetWeightKg >= draft.weightKg) {
            vm.editDraft { it.copy(targetWeightKg = roundHalf((it.weightKg - 5.0).coerceAtLeast(WeightRules.MIN_KG))) }
        } else if (draft.goal == "build_muscle" && draft.targetWeightKg <= draft.weightKg) {
            vm.editDraft { it.copy(targetWeightKg = roundHalf((it.weightKg + 3.0).coerceAtMost(WeightRules.MAX_KG))) }
        }
    }

    val check = WeightRules.check(if (tracksTarget) draft else draft.copy(targetWeightKg = draft.weightKg))
    val healthy = WeightRules.healthyRangeKg(draft.heightCm)

    fun proceed() {
        if (!tracksTarget) vm.editDraft { it.copy(targetWeightKg = it.weightKg) }
        vm.markStep("target_pace")
        onNext()
    }

    OnboardScaffold(
        footer = {
            PrimaryButton(
                if (tracksTarget) "Review goal" else "Continue",
                onClick = { if (tracksTarget) confirm = true else proceed() },
                enabled = check.ok,
            )
        },
    ) {
        OnboardHeader(
            4,
            "Your Weight",
            if (tracksTarget) "Where you are now and where you want to be." else "Your current weight.",
            onBack,
        )
        Spacer(Modifier.height(20.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Weight unit", color = Ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            SegmentedToggle(
                options = listOf("kg", "lb"),
                selectedIndex = if (lb) 1 else 0,
                onSelect = { index -> vm.editDraft { it.copy(weightUnit = if (index == 0) "kg" else "lb") } },
                modifier = Modifier.width(112.dp),
                height = 36.dp,
            )
        }
        Spacer(Modifier.height(14.dp))

        WeightEditor(
            label = "Current weight",
            value = draft.weightKg,
            caption = if (lb) "${fmt1(draft.weightKg)} kg" else "${ProfileRules.kgToLb(draft.weightKg)} lb",
            lb = lb,
            accent = Ink,
            icon = null,
            onChange = { kg -> vm.editDraft { it.copy(weightKg = kg) } },
        )
        if (tracksTarget) {
            Spacer(Modifier.height(16.dp))
            WeightEditor(
                label = "Goal weight",
                value = draft.targetWeightKg,
                caption = deltaCaption(check.deltaKg, lb),
                lb = lb,
                accent = Mint,
                icon = Icons.Filled.Flag,
                highlight = true,
                onChange = { kg -> vm.editDraft { it.copy(targetWeightKg = kg) } },
            )
            Spacer(Modifier.height(12.dp))
            Text(
                "Healthy range for your height: ${toDisplay(healthy.start, lb).roundToInt()}–${toDisplay(healthy.endInclusive, lb).roundToInt()} ${unitName(lb)}",
                color = InkMuted,
                fontSize = 12.sp,
            )
            check.error?.let {
                Spacer(Modifier.height(10.dp))
                NoteRow(Icons.Filled.Warning, Danger, it)
            }
            check.warning?.let {
                Spacer(Modifier.height(10.dp))
                NoteRow(Icons.Filled.Warning, Amber, it)
            }
        }
    }

    if (confirm) {
        val bmi = check.goalBmi
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text("Is this goal right?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SummaryRow("Current", "${fmt1(toDisplay(draft.weightKg, lb))} ${unitName(lb)}")
                    SummaryRow("Goal", "${fmt1(toDisplay(draft.targetWeightKg, lb))} ${unitName(lb)}", Mint)
                    SummaryRow("Change", "${if (check.deltaKg < 0) "−" else "+"}${fmt1(toDisplay(abs(check.deltaKg), lb))} ${unitName(lb)}")
                    check.weeks?.let { SummaryRow("Estimated time", "~$it weeks") }
                    if (bmi != null) SummaryRow("Goal BMI", "${fmt1(bmi)} · ${WeightRules.bmiCategory(bmi)}")
                    check.warning?.let {
                        Spacer(Modifier.height(2.dp))
                        NoteRow(Icons.Filled.Warning, Amber, it)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    confirm = false
                    proceed()
                }) { Text("Yes, continue") }
            },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text("Edit goal") } },
        )
    }
}

@Composable
private fun SummaryRow(label: String, value: String, tone: Color = Ink) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = InkMuted, fontSize = 14.sp, modifier = Modifier.weight(1f))
        Text(value, color = tone, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun WeightEditor(
    label: String,
    value: Double,
    caption: String,
    accent: Color,
    icon: ImageVector?,
    onChange: (Double) -> Unit,
    lb: Boolean,
    highlight: Boolean = false,
) {
    // [value] and [onChange] are always kg; the editor shows and steps in the chosen unit.
    val shown = toDisplay(value, lb)
    val step = if (lb) 1.0 else 0.5
    fun commit(display: Double) {
        val kg = fromDisplay(display, lb).coerceIn(WeightRules.MIN_KG, WeightRules.MAX_KG)
        onChange(if (lb) (kg * 100).roundToInt() / 100.0 else roundHalf(kg))
    }
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(if (highlight) SelectedTint else CardRest)
            .border(1.dp, if (highlight) Mint.copy(alpha = 0.5f) else Line, RoundedCornerShape(20.dp))
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, color = InkMuted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            if (icon != null) Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            RoundStepButton(plus = false, onClick = { commit(shown - step) })
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(fmt1(shown), color = accent, fontSize = 40.sp, fontWeight = FontWeight.Bold, lineHeight = 44.sp)
                    Text(" ${unitName(lb)}", color = InkMuted, fontSize = 14.sp, modifier = Modifier.padding(bottom = 7.dp))
                }
                Text(caption, color = if (highlight) Mint else InkMuted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
            RoundStepButton(plus = true, onClick = { commit(shown + step) })
        }
        Slider(
            value = shown.toFloat().coerceIn(toDisplay(WeightRules.MIN_KG, lb).toFloat(), toDisplay(200.0, lb).toFloat()),
            onValueChange = { commit(it.toDouble()) },
            valueRange = toDisplay(WeightRules.MIN_KG, lb).toFloat()..toDisplay(200.0, lb).toFloat(),
            colors = mintSlider(),
        )
    }
}

private const val LB_PER_KG = 2.20462

private fun toDisplay(kg: Double, lb: Boolean): Double = if (lb) kg * LB_PER_KG else kg

private fun fromDisplay(value: Double, lb: Boolean): Double = if (lb) value / LB_PER_KG else value

private fun unitName(lb: Boolean): String = if (lb) "lb" else "kg"

private fun deltaCaption(delta: Double, lb: Boolean): String = when {
    abs(delta) < 0.05 -> "Same as current"
    delta < 0 -> "${fmt1(toDisplay(abs(delta), lb))} ${unitName(lb)} to lose"
    else -> "${fmt1(toDisplay(delta, lb))} ${unitName(lb)} to gain"
}

// ───────────────────────────── Step 5 · Pace ─────────────────────────────

@Composable
fun PaceScreen(onNext: () -> Unit, onBack: () -> Unit) {
    val vm = rememberFitViewModel()
    val draft = vm.state.collectAsStateWithLifecycle().value.draft
    var useLbs by remember { mutableStateOf(draft.weightUnit == "lb") }
    val surplus = draft.goal == "build_muscle"
    val pinned = draft.goal == "maintain" || draft.goal == "eat_healthier"
    val snaps = PaceLogic.snapsFor(draft.goal)
    val index = snaps.indexOfFirst { it.first == draft.weeklyPaceKg }.let { if (it < 0) 1 else it }
    val burn = PaceLogic.burnOrSurplus(draft.goal, draft.weeklyPaceKg)
    val weeks = if (draft.weeklyPaceKg > 0) {
        Math.ceil(abs(draft.targetWeightKg - draft.weightKg) / draft.weeklyPaceKg).toInt()
    } else 0
    val factor = if (useLbs) 2.20462 else 1.0
    val unit = if (useLbs) "lb" else "kg"

    OnboardScaffold(
        footer = {
            PrimaryButton("Continue", onClick = {
                vm.markStep("diet_safeguards")
                onNext()
            })
        },
    ) {
        OnboardHeader(5, PaceLogic.headline(draft.goal), PaceLogic.subhead(draft.goal), onBack)
        Spacer(Modifier.height(20.dp))

        // Weekly pace: compact card
        FieldCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Speed, contentDescription = null, tint = Mint, modifier = Modifier.size(18.dp))
                Text(
                    if (surplus) "  Weekly surplus" else if (pinned) "  Weekly change" else "  Weekly deficit",
                    color = Ink,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    modifier = Modifier.weight(1f),
                )
                SegmentedToggle(
                    options = listOf("kg", "lb"),
                    selectedIndex = if (useLbs) 1 else 0,
                    onSelect = { useLbs = it == 1 },
                    modifier = Modifier.width(96.dp),
                    height = 32.dp,
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    if (pinned) "0.00" else String.format(Locale.US, "%s%.2f", if (surplus) "+" else "", draft.weeklyPaceKg * factor),
                    color = Mint,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.ExtraBold,
                    lineHeight = 36.sp,
                )
                Text(" $unit / week", color = InkMuted, fontSize = 13.sp, modifier = Modifier.padding(bottom = 5.dp))
                Spacer(Modifier.weight(1f))
                Text(
                    PaceLogic.badge(draft.goal, draft.weeklyPaceKg),
                    color = Mint,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    modifier = Modifier
                        .padding(bottom = 6.dp)
                        .clip(CircleShape)
                        .background(Mint.copy(alpha = 0.12f))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
            if (!pinned && weeks > 0) {
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.DateRange, contentDescription = null, tint = Cyan, modifier = Modifier.size(14.dp))
                    Text(
                        "  Goal in ~$weeks weeks (${fmt1(toDisplay(draft.targetWeightKg, useLbs))} ${unitName(useLbs)})",
                        color = Cyan,
                        fontSize = 12.sp,
                    )
                }
            }
            if (!pinned) {
                Slider(
                    value = index.toFloat(),
                    onValueChange = { value ->
                        val snap = snaps[value.roundToInt().coerceIn(0, snaps.lastIndex)]
                        vm.editDraft { it.copy(weeklyPaceKg = snap.first) }
                    },
                    valueRange = 0f..snaps.lastIndex.toFloat(),
                    steps = (snaps.size - 2).coerceAtLeast(0),
                    colors = mintSlider(),
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    snaps.forEachIndexed { i, (kg, label) ->
                        val selected = i == index
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                String.format(Locale.US, "%s%.2f", if (surplus) "+" else "", kg * factor),
                                color = if (selected) Mint else InkMuted,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(label, color = if (selected) Mint else InkMuted, fontSize = 10.sp)
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        SectionLabel(
            "Daily targets",
            info = "Regular walking supports your daily calorie burn and helps you keep muscle while losing weight.",
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            TargetTile(
                icon = Icons.Filled.DirectionsWalk,
                tint = Mint,
                label = "Steps",
                value = PaceLogic.stepsBand(draft.goal, draft.weeklyPaceKg),
                unit = "steps / day",
                caption = PaceLogic.movementCaption(draft.goal, draft.weeklyPaceKg),
                modifier = Modifier.weight(1f),
            )
            TargetTile(
                icon = if (surplus) Icons.Filled.Bolt else Icons.Filled.LocalFireDepartment,
                tint = if (surplus) Cyan else Amber,
                label = if (surplus) "Surplus" else if (pinned) "Energy" else "Burn",
                value = burn.first,
                unit = if (pinned) "" else "kcal / day",
                caption = burn.second,
                modifier = Modifier.weight(1f),
            )
        }

        if (!surplus && !pinned) {
            val exerciseKcal = (PaceLogic.burnMidKcal(draft.weeklyPaceKg) * 0.65).roundToInt()
            Spacer(Modifier.height(16.dp))
            SectionLabel(
                "Other ways to burn",
                info = "Minutes per day needed to burn about $exerciseKcal kcal at ${fmt1(draft.weightKg)} kg. Pick any activity you enjoy, or mix several; the total matters, not the type.",
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                maxItemsInEachRow = 2,
            ) {
                PaceLogic.workouts.forEach { workout ->
                    WorkoutTile(
                        icon = workoutIcon(workout.key),
                        name = workout.label,
                        minutes = PaceLogic.minutesFor(workout, draft.weightKg, exerciseKcal),
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

private fun workoutIcon(key: String): ImageVector = when (key) {
    "walk" -> Icons.Filled.DirectionsWalk
    "bike" -> Icons.Filled.DirectionsBike
    "swim" -> Icons.Filled.Pool
    "strength" -> Icons.Filled.FitnessCenter
    "hiit" -> Icons.Filled.Bolt
    "rope" -> Icons.Filled.Repeat
    "sport" -> Icons.Filled.SportsTennis
    else -> Icons.Filled.DirectionsRun
}

@Composable
private fun TargetTile(
    icon: ImageVector,
    tint: Color,
    label: String,
    value: String,
    unit: String,
    caption: String,
    modifier: Modifier,
) {
    Column(
        modifier
            .clip(RoundedCornerShape(18.dp))
            .background(CardRest)
            .border(1.dp, Line, RoundedCornerShape(18.dp))
            .padding(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
            Text("  $label", color = InkMuted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(8.dp))
        Text(value, color = Ink, fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        if (unit.isNotBlank()) Text(unit, color = Mint, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        Text(caption, color = InkMuted, fontSize = 11.sp, lineHeight = 15.sp)
    }
}

@Composable
private fun WorkoutTile(icon: ImageVector, name: String, minutes: Int, modifier: Modifier) {
    Row(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(CardRest)
            .border(1.dp, Line, RoundedCornerShape(14.dp))
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(32.dp).clip(CircleShape).background(Mint.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = Mint, modifier = Modifier.size(17.dp))
        }
        Column(Modifier.weight(1f).padding(start = 10.dp)) {
            Text(name, color = Ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("$minutes min / day", color = Mint, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

// ───────────────────────────── Step 6 · Diet ─────────────────────────────

@Composable
fun DietScreen(onBack: () -> Unit) {
    val vm = rememberFitViewModel()
    val state by vm.state.collectAsStateWithLifecycle()
    val draft = state.draft
    val patterns = listOf(
        Triple("all", "All", "All foods included"),
        Triple("vegetarian", "Vegetarian", "No meat or fish"),
        Triple("vegan", "Vegan", "100% plant-based"),
        Triple("omnivore", "Omnivore", "No dietary exclusions"),
    )
    OnboardScaffold(
        footer = {
            state.error?.let {
                Text(it, color = Danger, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            }
            PrimaryButton(
                if (state.busy) "Calculating…" else "Calculate Targets",
                onClick = { vm.calculateTargets() },
                enabled = !state.busy,
            )
            Text(
                "Skip for now",
                color = InkMuted,
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = !state.busy) {
                        vm.editDraft { it.copy(dietTypes = emptyList(), allergenFlags = emptyList()) }
                        vm.calculateTargets()
                    }
                    .padding(vertical = 8.dp),
            )
        },
    ) {
        OnboardHeader(6, "Diet & Safeguards", "Your eating pattern and any allergies.", onBack)
        Spacer(Modifier.height(20.dp))
        SectionLabel(
            "Dietary pattern",
            info = "Filters your food catalog so suggestions match how you eat.",
        )
        patterns.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(bottom = 10.dp)) {
                row.forEach { (key, title, body) ->
                    val selected = if (key == "all") draft.dietTypes.isEmpty() else draft.dietTypes.contains(dietValue(key))
                    DietTile(title, body, selected, Modifier.weight(1f)) {
                        vm.editDraft { current ->
                            current.copy(
                                dietTypes = when (key) {
                                    "all" -> emptyList()
                                    "vegetarian" -> listOf("vegetarian")
                                    "vegan" -> listOf("vegan")
                                    else -> listOf("non-vegetarian")
                                },
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        SectionLabel(
            "Allergens",
            info = "Foods containing these are hidden from your suggestions.",
            trailing = {
                Text(
                    if (draft.allergenFlags.isEmpty()) "None selected" else "${draft.allergenFlags.size} selected",
                    color = InkMuted,
                    fontSize = 12.sp,
                )
            },
        )
        val chips = listOf("none" to "None") + listOf("lactose", "gluten", "nuts", "eggs", "seafood", "soy").map {
            it to it.replaceFirstChar { c -> c.titlecase(Locale.US) }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            chips.forEach { (key, label) ->
                val on = if (key == "none") draft.allergenFlags.isEmpty() else key in draft.allergenFlags
                Row(
                    Modifier
                        .clip(CircleShape)
                        .background(if (on) Mint else CardRest)
                        .border(1.dp, if (on) Mint else Line, CircleShape)
                        .clickable {
                            vm.editDraft { current ->
                                if (key == "none") current.copy(allergenFlags = emptyList())
                                else {
                                    val next = current.allergenFlags.toMutableSet()
                                    if (!next.add(key)) next.remove(key)
                                    current.copy(allergenFlags = next.toList())
                                }
                            }
                        }
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        if (on) Icons.Filled.Check else Icons.Filled.Add,
                        contentDescription = null,
                        tint = if (on) OnMint else Ink,
                        modifier = Modifier.size(14.dp),
                    )
                    Text("  $label", color = if (on) OnMint else Ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        DisclaimerNote(text = stringResource(R.string.legal_allergen) + " " + stringResource(R.string.legal_short))
    }
}

private fun dietValue(key: String) = if (key == "omnivore") "non-vegetarian" else key

@Composable
private fun DietTile(title: String, body: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier
            .height(100.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(if (selected) SelectedTint else CardRest)
            .border(1.dp, if (selected) Mint else Line, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(12.dp),
    ) {
        Icon(
            if (selected) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (selected) Mint else InkMuted,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.weight(1f))
        Text(title, color = if (selected) Mint else Ink, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Text(body, color = InkMuted, fontSize = 12.sp)
    }
}

// ───────────────────────────── Shared ─────────────────────────────

@Composable
private fun OnboardScaffold(footer: @Composable () -> Unit, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize().background(Canvas).statusBarsPadding().navigationBarsPadding()) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp)) {
            content()
            Spacer(Modifier.height(12.dp))
        }
        Column(
            Modifier.fillMaxWidth().background(Canvas).padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) { footer() }
    }
}

@Composable
private fun mintSlider() = SliderDefaults.colors(
    thumbColor = Mint,
    activeTrackColor = Mint,
    inactiveTrackColor = CardHighest,
)

private fun fmt1(value: Double): String = String.format(Locale.US, "%.1f", value)

private fun roundHalf(value: Double): Double = (value * 2).roundToInt() / 2.0

private fun prettyDob(iso: String): String = runCatching {
    val date = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(iso) ?: return iso
    SimpleDateFormat("d MMM yyyy", Locale.US).format(date)
}.getOrDefault(iso)
