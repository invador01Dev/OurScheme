package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusEvent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.model.AssistanceType
import com.example.data.model.CategoryDefinition
import com.example.data.model.Scheme
import com.example.ui.components.LanguageSelectorRow
import com.example.ui.components.NonGovtDisclaimerBanner
import com.example.ui.components.SchemeCard
import com.example.ui.components.VoiceInputController
import com.example.ui.components.categoryIcon
import com.example.ui.localization.AppStrings
import com.example.ui.viewmodel.AuthorityFilter
import com.example.ui.viewmodel.HomeFilterState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    language: AppLanguage,
    categories: List<CategoryDefinition>,
    filterState: HomeFilterState,
    schemes: List<Scheme>,
    allSchemes: List<Scheme>,
    savedIds: Set<String>,
    recentIds: List<String>,
    compareIds: List<String>,
    onSelectLanguage: (AppLanguage) -> Unit,
    onQueryChange: (String) -> Unit,
    onSelectCategory: (String?) -> Unit,
    onSelectAssistanceType: (AssistanceType?) -> Unit,
    onSelectAuthority: (AuthorityFilter) -> Unit,
    onClearFilters: () -> Unit,
    onOpenScheme: (Scheme) -> Unit,
    onToggleSave: (Scheme) -> Unit,
    onToggleCompare: (String) -> Unit,
    onAskAiWithQuery: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val copy = AppStrings.forLanguage(language)
    val context = LocalContext.current
    val listState = rememberLazyListState()
    val searchBringIntoView = remember { BringIntoViewRequester() }
    val coroutineScope = rememberCoroutineScope()
    var isSearchFocused by remember { mutableStateOf(false) }
    val isImeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0

    LaunchedEffect(isSearchFocused, isImeVisible) {
        if (isSearchFocused && isImeVisible) {
            delay(80)
            listState.animateScrollToItem(2)
            searchBringIntoView.bringIntoView()
        }
    }
    val previewHero = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_hero_civic_banner)
    } else null

    val voiceController = remember(language) {
        VoiceInputController(
            context = context,
            onResult = { transcript ->
                onQueryChange(transcript)
            },
            onError = { msg ->
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            }
        )
    }
    DisposableEffect(voiceController) {
        onDispose { voiceController.stop() }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            voiceController.start(language)
        } else {
            Toast.makeText(context, "Microphone permission is needed for voice search.", Toast.LENGTH_SHORT).show()
        }
    }

    val recentSchemes = remember(recentIds, allSchemes) {
        recentIds.mapNotNull { id -> allSchemes.firstOrNull { it.id == id } }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                NonGovtDisclaimerBanner(text = copy.disclaimerShort)
            }

            // Editorial Hero Banner with overlaid wordmark & multilingual selector
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        AsyncImage(
                            model = R.drawable.img_hero_civic_banner,
                            contentDescription = "Indian citizens, modest solar-powered home, and green fields",
                            placeholder = previewHero,
                            error = previewHero,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(198.dp)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(198.dp)
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                                            MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                                            MaterialTheme.colorScheme.surface.copy(alpha = 0.18f)
                                        )
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.primary
                                ) {
                                    Text(
                                        text = "OurScheme",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Text(
                                        text = "TN + India",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Text(
                                text = copy.heroSubtitle,
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 3,
                                modifier = Modifier.fillMaxWidth(0.76f)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            LanguageSelectorRow(
                                selected = language,
                                onSelect = onSelectLanguage
                            )
                        }
                    }
                }
            }

            // Natural-Language Search + Voice Search + Quick AI CTA
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = filterState.query,
                        onValueChange = onQueryChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .bringIntoViewRequester(searchBringIntoView)
                            .onFocusEvent { state ->
                                isSearchFocused = state.isFocused
                                if (state.isFocused) {
                                    coroutineScope.launch {
                                        delay(120)
                                        searchBringIntoView.bringIntoView()
                                    }
                                }
                            }
                            .testTag("home_search_input"),
                        placeholder = {
                            Text(
                                text = copy.searchPlaceholder,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = "Search schemes",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        },
                        trailingIcon = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (filterState.query.isNotEmpty()) {
                                    IconButton(
                                        onClick = { onQueryChange("") },
                                        modifier = Modifier.testTag("home_search_clear")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Clear,
                                            contentDescription = "Clear search"
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        if (voiceController.isListening) {
                                            voiceController.stop()
                                        } else {
                                            val granted = ContextCompat.checkSelfPermission(
                                                context,
                                                Manifest.permission.RECORD_AUDIO
                                            ) == PackageManager.PERMISSION_GRANTED
                                            if (granted) voiceController.start(language)
                                            else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        }
                                    },
                                    modifier = Modifier.testTag("home_voice_search_button")
                                ) {
                                    Icon(
                                        imageVector = if (voiceController.isListening) Icons.Rounded.Stop else Icons.Outlined.Mic,
                                        contentDescription = if (voiceController.isListening) "Stop voice input" else "Voice search",
                                        tint = if (voiceController.isListening) {
                                            MaterialTheme.colorScheme.error
                                        } else {
                                            MaterialTheme.colorScheme.secondary
                                        }
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                        ),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = {
                                if (filterState.query.isNotBlank()) {
                                    onAskAiWithQuery(filterState.query)
                                }
                            }
                        )
                    )

                    // Direct AI Assistant banner card
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onAskAiWithQuery(filterState.query) }
                            .testTag("home_ask_ai_banner"),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primary,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (filterState.query.isBlank()) {
                                        copy.assistantTitle
                                    } else {
                                        "${copy.askAiButton}: \"${filterState.query.take(28)}\""
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Text(
                                    text = copy.assistantSubtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.ArrowForward,
                                contentDescription = "Open AI Assistant",
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                }
            }

            // Popular Categories
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = copy.categoriesHeading,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        if (filterState.selectedCategoryId != null) {
                            TextButton(
                                onClick = { onSelectCategory(null) },
                                modifier = Modifier.testTag("clear_category_button")
                            ) {
                                Text("Show all")
                            }
                        }
                    }

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(categories, key = { it.id }) { category ->
                            val selected = filterState.selectedCategoryId == category.id
                            Surface(
                                modifier = Modifier
                                    .clickable { onSelectCategory(category.id) }
                                    .testTag("category_card_${category.id}"),
                                shape = RoundedCornerShape(16.dp),
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surface
                                },
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant
                                    }
                                )
                            ) {
                                Column(
                                    modifier = Modifier
                                        .width(104.dp)
                                        .padding(horizontal = 8.dp, vertical = 12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (selected) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.surfaceContainer
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = categoryIcon(category.iconKey),
                                            contentDescription = category.label(language),
                                            tint = if (selected) MaterialTheme.colorScheme.onPrimary
                                            else MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                    Text(
                                        text = category.label(language),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Recently Viewed Strip (if available)
            if (recentSchemes.isNotEmpty() && filterState.query.isBlank()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = copy.recentlyViewedHeading,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(recentSchemes, key = { "recent_${it.id}" }) { scheme ->
                                Surface(
                                    modifier = Modifier
                                        .width(210.dp)
                                        .clickable { onOpenScheme(scheme) },
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(
                                            text = scheme.schemeCode,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.secondary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = scheme.title(language),
                                            style = MaterialTheme.typography.labelLarge,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Authority & Updated Filter Chips
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val chips = listOf(
                            AuthorityFilter.ALL to copy.allFilter,
                            AuthorityFilter.CENTRAL to copy.centralFilter,
                            AuthorityFilter.TAMIL_NADU to copy.tnFilter,
                            AuthorityFilter.RECENTLY_UPDATED to copy.updatedFilter
                        )
                        items(chips) { (filter, label) ->
                            val selected = filterState.authorityFilter == filter
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectAuthority(filter) },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                                ),
                                modifier = Modifier.testTag("authority_filter_${filter.name.lowercase()}")
                            )
                        }
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = filterState.selectedAssistanceType == null,
                                onClick = { onSelectAssistanceType(null) },
                                label = { Text("All Types") },
                                modifier = Modifier.testTag("assist_filter_all")
                            )
                        }
                        items(AssistanceType.entries, key = { "assist_${it.name}" }) { type ->
                            val selected = filterState.selectedAssistanceType == type
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectAssistanceType(type) },
                                label = { Text(type.label(language)) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                ),
                                modifier = Modifier.testTag("assist_filter_${type.name.lowercase()}")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${copy.schemesFoundPrefix} (${schemes.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        if (filterState.query.isNotBlank() ||
                            filterState.selectedCategoryId != null ||
                            filterState.selectedAssistanceType != null ||
                            filterState.authorityFilter != AuthorityFilter.ALL
                        ) {
                            TextButton(
                                onClick = onClearFilters,
                                modifier = Modifier.testTag("reset_filters_button")
                            ) {
                                Text("Reset")
                            }
                        }
                    }
                }
            }

            // Results or Empty State
            if (schemes.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = null,
                                modifier = Modifier.size(38.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = copy.noMatchesTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = copy.noMatchesSubtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedButton(onClick = onClearFilters) {
                                    Text("Reset Filters")
                                }
                                Button(
                                    onClick = { onAskAiWithQuery(filterState.query) },
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                                ) {
                                    Text(copy.askAiButton)
                                }
                            }
                        }
                    }
                }
            } else {
                items(schemes, key = { it.id }) { scheme ->
                    SchemeCard(
                        scheme = scheme,
                        language = language,
                        isSaved = scheme.id in savedIds,
                        isInCompare = scheme.id in compareIds,
                        onOpen = { onOpenScheme(scheme) },
                        onToggleSave = { onToggleSave(scheme) },
                        onToggleCompare = { onToggleCompare(scheme.id) },
                        categories = categories
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(76.dp)) }
        }
    }
}
