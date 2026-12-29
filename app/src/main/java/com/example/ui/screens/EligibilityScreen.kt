package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusEvent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.AreaType
import com.example.data.model.CitizenProfileInput
import com.example.data.model.EligibilityOutcome
import com.example.data.model.EligibilityResult
import com.example.data.model.FamilyCircumstance
import com.example.data.model.HousingStatus
import com.example.data.model.IncomeBracket
import com.example.data.model.OccupationType
import com.example.data.model.Scheme
import com.example.ui.components.AssistanceTypeBadge
import com.example.ui.components.AuthorityBadge
import com.example.ui.components.NonGovtDisclaimerBanner
import com.example.ui.localization.AppStrings
import com.example.ui.theme.AmberInfo
import com.example.ui.theme.AmberInfoSoft
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun EligibilityScreen(
    language: AppLanguage,
    profile: CitizenProfileInput,
    results: List<EligibilityResult>,
    isSignedIn: Boolean,
    savedBanner: String?,
    onUpdateProfile: ((CitizenProfileInput) -> CitizenProfileInput) -> Unit,
    onEvaluate: () -> Unit,
    onSaveToCloud: () -> Unit,
    onOpenScheme: (Scheme) -> Unit,
    modifier: Modifier = Modifier
) {
    val copy = AppStrings.forLanguage(language)
    var ageText by remember(profile.age) { mutableStateOf(profile.age?.toString().orEmpty()) }
    val ageBringIntoView = remember { BringIntoViewRequester() }
    val coroutineScope = rememberCoroutineScope()
    var isAgeFocused by remember { mutableStateOf(false) }
    val isImeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0

    LaunchedEffect(isAgeFocused, isImeVisible) {
        if (isAgeFocused && isImeVisible) {
            delay(100)
            ageBringIntoView.bringIntoView()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = copy.eligibilityTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = copy.eligibilitySubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                NonGovtDisclaimerBanner(
                    text = "Guidance only — final eligibility is officially determined by the concerned government department after verification."
                )
            }

            // Form Card
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Tamil Nadu Resident Switch
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Tamil Nadu Resident",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "Include Tamil Nadu State welfare schemes",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = profile.isTamilNaduResident,
                                onCheckedChange = { checked ->
                                    onUpdateProfile { it.copy(isTamilNaduResident = checked) }
                                },
                                modifier = Modifier.testTag("elig_tn_switch")
                            )
                        }

                        // Area Type
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Area Classification", style = MaterialTheme.typography.titleSmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                AreaType.entries.forEach { area ->
                                    FilterChip(
                                        selected = profile.areaType == area,
                                        onClick = { onUpdateProfile { it.copy(areaType = area) } },
                                        label = { Text(area.label(language)) },
                                        modifier = Modifier.testTag("elig_area_${area.name.lowercase()}")
                                    )
                                }
                            }
                        }

                        // Age
                        OutlinedTextField(
                            value = ageText,
                            onValueChange = { raw ->
                                val digits = raw.filter { it.isDigit() }.take(3)
                                ageText = digits
                                onUpdateProfile { it.copy(age = digits.toIntOrNull()?.coerceIn(1, 120)) }
                            },
                            label = { Text("Age (years, optional)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .fillMaxWidth()
                                .bringIntoViewRequester(ageBringIntoView)
                                .onFocusEvent { state ->
                                    isAgeFocused = state.isFocused
                                    if (state.isFocused) {
                                        coroutineScope.launch {
                                            delay(120)
                                            ageBringIntoView.bringIntoView()
                                        }
                                    }
                                }
                                .testTag("elig_age_input")
                        )

                        // Income Bracket
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Approximate Annual Family Income", style = MaterialTheme.typography.titleSmall)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                IncomeBracket.entries.forEach { bracket ->
                                    FilterChip(
                                        selected = profile.incomeBracket == bracket,
                                        onClick = { onUpdateProfile { it.copy(incomeBracket = bracket) } },
                                        label = { Text(bracket.label(language)) }
                                    )
                                }
                            }
                        }

                        // Occupation
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Primary Occupation", style = MaterialTheme.typography.titleSmall)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                OccupationType.entries.forEach { occ ->
                                    FilterChip(
                                        selected = profile.occupation == occ,
                                        onClick = { onUpdateProfile { it.copy(occupation = occ) } },
                                        label = { Text(occ.label(language)) }
                                    )
                                }
                            }
                        }

                        // Housing Status
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Housing Status", style = MaterialTheme.typography.titleSmall)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                HousingStatus.entries.forEach { status ->
                                    FilterChip(
                                        selected = profile.housingStatus == status,
                                        onClick = { onUpdateProfile { it.copy(housingStatus = status) } },
                                        label = { Text(status.label(language)) }
                                    )
                                }
                            }
                        }

                        // Agricultural Land
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Owns Agricultural Land?", style = MaterialTheme.typography.titleSmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(null to "Not specified", true to "Yes", false to "No").forEach { (value, label) ->
                                    FilterChip(
                                        selected = profile.ownsAgriculturalLand == value,
                                        onClick = { onUpdateProfile { it.copy(ownsAgriculturalLand = value) } },
                                        label = { Text(label) }
                                    )
                                }
                            }
                        }

                        // Family Circumstances
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Household Circumstances (optional)", style = MaterialTheme.typography.titleSmall)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                FamilyCircumstance.entries.forEach { item ->
                                    val selected = item in profile.circumstances
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            onUpdateProfile { current ->
                                                val next = current.circumstances.toMutableSet()
                                                if (selected) next.remove(item) else next.add(item)
                                                current.copy(circumstances = next)
                                            }
                                        },
                                        label = { Text(item.label(language)) }
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = onEvaluate,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("evaluate_eligibility_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(imageVector = Icons.Rounded.FactCheck, contentDescription = null)
                            Spacer(modifier = Modifier.size(8.dp))
                            Text(copy.checkEligibilityBtn, style = MaterialTheme.typography.titleSmall)
                        }
                    }
                }
            }

            // Results
            if (results.isNotEmpty()) {
                item {
                    val potential = results.count { it.outcome == EligibilityOutcome.POTENTIALLY_ELIGIBLE }
                    val needsInfo = results.count { it.outcome == EligibilityOutcome.MORE_INFO_REQUIRED }

                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Screening Summary",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                SummaryStat("$potential", "Potentially Eligible", Modifier.weight(1f))
                                SummaryStat("$needsInfo", "Need More Info", Modifier.weight(1f))
                            }
                            if (isSignedIn) {
                                OutlinedButton(
                                    onClick = onSaveToCloud,
                                    modifier = Modifier.testTag("save_eligibility_cloud_btn")
                                ) {
                                    Icon(imageVector = Icons.Outlined.CloudDone, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.size(6.dp))
                                    Text("Save summary to account")
                                }
                            }
                            AnimatedVisibility(visible = savedBanner != null) {
                                Text(
                                    text = savedBanner.orEmpty(),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }

                items(results, key = { "elig_${it.scheme.id}" }) { result ->
                    EligibilityResultCard(
                        result = result,
                        language = language,
                        onOpen = { onOpenScheme(result.scheme) }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(76.dp)) }
        }
    }
}

@Composable
private fun SummaryStat(value: String, label: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun EligibilityResultCard(
    result: EligibilityResult,
    language: AppLanguage,
    onOpen: () -> Unit
) {
    val (bg, fg, icon) = when (result.outcome) {
        EligibilityOutcome.POTENTIALLY_ELIGIBLE -> Triple(
            MaterialTheme.colorScheme.tertiaryContainer,
            MaterialTheme.colorScheme.onTertiaryContainer,
            Icons.Outlined.CheckCircle
        )
        EligibilityOutcome.MORE_INFO_REQUIRED -> Triple(
            AmberInfoSoft,
            AmberInfo,
            Icons.Outlined.HelpOutline
        )
        EligibilityOutcome.LIKELY_NOT_ELIGIBLE -> Triple(
            MaterialTheme.colorScheme.surfaceContainerHigh,
            MaterialTheme.colorScheme.onSurfaceVariant,
            Icons.Outlined.ErrorOutline
        )
        EligibilityOutcome.CANNOT_DETERMINE -> Triple(
            MaterialTheme.colorScheme.surfaceContainer,
            MaterialTheme.colorScheme.onSurfaceVariant,
            Icons.Outlined.HelpOutline
        )
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AuthorityBadge(result.scheme.authority)
                    AssistanceTypeBadge(result.scheme.assistanceType, language)
                }
                Surface(shape = RoundedCornerShape(8.dp), color = bg) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(imageVector = icon, contentDescription = null, tint = fg, modifier = Modifier.size(14.dp))
                        Text(
                            text = result.outcome.label(language),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = fg
                        )
                    }
                }
            }

            Text(
                text = result.scheme.title(language),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = result.explanation,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (result.checks.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    result.checks.forEach { check ->
                        val checkColor = when (check.matched) {
                            true -> MaterialTheme.colorScheme.tertiary
                            false -> MaterialTheme.colorScheme.error
                            null -> AmberInfo
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Text(
                                text = when (check.matched) {
                                    true -> "✓"
                                    false -> "✕"
                                    null -> "?"
                                },
                                color = checkColor,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${check.label}: ${check.detail}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}
