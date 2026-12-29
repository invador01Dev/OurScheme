package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.catalog.CategoryRegistry
import com.example.data.model.AppLanguage
import com.example.data.model.CategoryDefinition
import com.example.data.model.Scheme
import com.example.ui.components.AssistanceTypeBadge
import com.example.ui.components.AuthorityBadge
import com.example.ui.components.NonGovtDisclaimerBanner
import com.example.ui.localization.AppStrings

@Composable
fun CompareScreen(
    language: AppLanguage,
    categories: List<CategoryDefinition> = CategoryRegistry.defaultCategories,
    allSchemes: List<Scheme>,
    selectedIds: List<String>,
    onToggleScheme: (String) -> Unit,
    onOpenScheme: (Scheme) -> Unit,
    modifier: Modifier = Modifier
) {
    val copy = AppStrings.forLanguage(language)
    val selectedSchemes = selectedIds.mapNotNull { id -> allSchemes.firstOrNull { it.id == id } }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 960.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = copy.compareTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = copy.compareSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                NonGovtDisclaimerBanner(
                    text = "Factual comparison from reference records — no unsupported recommendations are made."
                )
            }

            // Selection chips
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Select schemes (${selectedSchemes.size}/3)",
                        style = MaterialTheme.typography.titleSmall
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(allSchemes, key = { "cmp_pick_${it.id}" }) { scheme ->
                            val selected = scheme.id in selectedIds
                            FilterChip(
                                selected = selected,
                                onClick = { onToggleScheme(scheme.id) },
                                label = { Text(scheme.schemeCode) },
                                modifier = Modifier.testTag("compare_pick_${scheme.id}")
                            )
                        }
                    }
                }
            }

            if (selectedSchemes.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Tap up to 3 scheme codes above to compare eligibility, benefits, documents, and official application methods side by side.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(20.dp)
                        )
                    }
                }
            } else {
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            selectedSchemes.forEach { scheme ->
                                Column(
                                    modifier = Modifier
                                        .width(230.dp)
                                        .clickable { onOpenScheme(scheme) },
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    AuthorityBadge(scheme.authority)
                                    AssistanceTypeBadge(scheme.assistanceType, language)
                                    Text(
                                        text = scheme.title(language),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    HorizontalDivider()
                                    CompareRow("Category", CategoryRegistry.findById(scheme.categoryId, categories).label(language))
                                    CompareRow("Assistance Type", scheme.assistanceType.label(language))
                                    CompareRow("Status", "${scheme.operationalStatus.label}\n(${scheme.lastVerifiedDate})")
                                    CompareRow("Target Group", scheme.targetBeneficiaries)
                                    CompareRow("Benefits", scheme.benefitSummary)
                                    CompareRow("Age Requirement", scheme.ageRestrictionLabel)
                                    CompareRow("Income Requirement", scheme.incomeRequirementLabel)
                                    CompareRow(
                                        "Key Eligibility",
                                        scheme.eligibilityCriteria.joinToString("\n• ", prefix = "• ")
                                    )
                                    CompareRow(
                                        "Documents",
                                        scheme.requiredDocuments.take(4).joinToString("\n• ", prefix = "• ")
                                    )
                                    CompareRow("Application Method", scheme.applicationMethod)
                                    CompareRow("Official URL", scheme.officialUrl)
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(76.dp)) }
        }
    }
}

@Composable
private fun CompareRow(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        HorizontalDivider(
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}
