package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CompareArrows
import androidx.compose.material.icons.outlined.FactCheck
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.catalog.VerifiedSchemeCatalog
import com.example.data.firebase.FirestoreSyncRepository
import com.example.data.firebase.attemptAutoSignIn
import com.example.data.firebase.configureAppCheck
import com.example.data.local.LocalPreferencesRepository
import com.example.data.model.Scheme
import com.example.ui.localization.AppStrings
import com.example.ui.screens.AssistantScreen
import com.example.ui.screens.CompareScreen
import com.example.ui.screens.EligibilityScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ProfileSavedScreen
import com.example.ui.screens.SchemeDetailScreen
import com.example.ui.theme.OurSchemeTheme
import com.example.ui.viewmodel.OurSchemeViewModel

private const val ROUTE_HOME = "home"
private const val ROUTE_ASSISTANT = "assistant"
private const val ROUTE_ELIGIBILITY = "eligibility"
private const val ROUTE_COMPARE = "compare"
private const val ROUTE_SAVED = "saved"
private const val ROUTE_DETAIL = "scheme_detail"

private data class NavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before setContent, ViewModels, or any Firebase call.
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            OurSchemeTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    OurSchemeApp()
                }
            }
        }
    }
}

@Composable
private fun OurSchemeApp() {
    val viewModel: OurSchemeViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                OurSchemeViewModel(
                    localPrefs = LocalPreferencesRepository(app),
                    firestoreSync = FirestoreSyncRepository(app)
                )
            }
        }
    )

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    // Trigger silent Google credential check on startup without blocking anonymous discovery.
    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            scope = scope,
            onAuthSuccess = { viewModel.onSignedInSync() }
        )
    }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val language by viewModel.selectedLanguage.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val homeFilter by viewModel.homeFilter.collectAsStateWithLifecycle()
    val filteredSchemes by viewModel.filteredSchemes.collectAsStateWithLifecycle()
    val savedIds by viewModel.savedSchemeIds.collectAsStateWithLifecycle()
    val cloudSavedIds by viewModel.cloudSavedIds.collectAsStateWithLifecycle()
    val recentIds by viewModel.recentlyViewedIds.collectAsStateWithLifecycle()
    val compareIds by viewModel.compareIds.collectAsStateWithLifecycle()
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val savedChecks by viewModel.cloudEligibilityChecks.collectAsStateWithLifecycle()
    val citizenProfile by viewModel.citizenProfile.collectAsStateWithLifecycle()
    val eligibilityResults by viewModel.eligibilityResults.collectAsStateWithLifecycle()
    val eligibilitySavedBanner by viewModel.eligibilitySavedBanner.collectAsStateWithLifecycle()
    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val isAiStreaming by viewModel.isAiStreaming.collectAsStateWithLifecycle()
    val focusedSchemeForAi by viewModel.focusedSchemeForAi.collectAsStateWithLifecycle()
    val syncMessage by viewModel.syncMessage.collectAsStateWithLifecycle()

    val effectiveSavedIds = remember(savedIds, cloudSavedIds) { savedIds + cloudSavedIds }
    val copy = AppStrings.forLanguage(language)

    val tabs = listOf(
        NavTab(ROUTE_HOME, copy.tabHome, Icons.Rounded.Home, Icons.Outlined.Home),
        NavTab(ROUTE_ASSISTANT, copy.tabAssistant, Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome),
        NavTab(ROUTE_ELIGIBILITY, copy.tabEligibility, Icons.Rounded.FactCheck, Icons.Outlined.FactCheck),
        NavTab(ROUTE_COMPARE, copy.tabCompare, Icons.Rounded.CompareArrows, Icons.Outlined.CompareArrows),
        NavTab(ROUTE_SAVED, copy.tabSaved, Icons.Rounded.Bookmark, Icons.Outlined.BookmarkBorder),
    )

    val showChrome = currentRoute in tabs.map { it.route }

    val navigateToTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val openSchemeDetail: (Scheme) -> Unit = { scheme ->
        viewModel.recordSchemeViewed(scheme.id)
        navController.navigate("$ROUTE_DETAIL/${scheme.id}")
    }

    val density = LocalDensity.current
    val isImeVisible = WindowInsets.ime.getBottom(density) > 0

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing.exclude(WindowInsets.ime),
            floatingActionButton = {
                if (showChrome && currentRoute != ROUTE_ASSISTANT && !isImeVisible) {
                    ExtendedFloatingActionButton(
                        onClick = { navigateToTab(ROUTE_ASSISTANT) },
                        icon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null) },
                        text = { Text(copy.askAiButton) },
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary,
                        modifier = Modifier.testTag("fab_ask_ai")
                    )
                }
            },
            bottomBar = {
                if (showChrome && !useRail && !isImeVisible) {
                    NavigationBar {
                        tabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                modifier = Modifier.testTag("nav_tab_${tab.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
            ) {
                if (showChrome && useRail) {
                    NavigationRail {
                        tabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                modifier = Modifier.testTag("rail_tab_${tab.route}")
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = ROUTE_HOME,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(ROUTE_HOME) {
                        HomeScreen(
                            language = language,
                            categories = categories,
                            filterState = homeFilter,
                            schemes = filteredSchemes,
                            allSchemes = viewModel.allSchemes,
                            savedIds = effectiveSavedIds,
                            recentIds = recentIds,
                            compareIds = compareIds,
                            onSelectLanguage = viewModel::setLanguage,
                            onQueryChange = viewModel::updateSearchQuery,
                            onSelectCategory = viewModel::selectCategory,
                            onSelectAssistanceType = viewModel::selectAssistanceType,
                            onSelectAuthority = viewModel::setAuthorityFilter,
                            onClearFilters = viewModel::clearHomeFilters,
                            onOpenScheme = openSchemeDetail,
                            onToggleSave = viewModel::toggleSavedScheme,
                            onToggleCompare = viewModel::toggleCompareScheme,
                            onAskAiWithQuery = { q ->
                                navigateToTab(ROUTE_ASSISTANT)
                                if (q.isNotBlank()) viewModel.askAi(q)
                            }
                        )
                    }

                    composable(ROUTE_ASSISTANT) {
                        AssistantScreen(
                            language = language,
                            messages = chatMessages,
                            isStreaming = isAiStreaming,
                            focusedScheme = focusedSchemeForAi,
                            onSelectLanguage = viewModel::setLanguage,
                            onSendMessage = { q -> viewModel.askAi(q) },
                            onClearChat = viewModel::clearChat,
                            onClearFocusedScheme = { viewModel.setFocusedSchemeForAi(null) },
                            onOpenScheme = openSchemeDetail
                        )
                    }

                    composable(ROUTE_ELIGIBILITY) {
                        EligibilityScreen(
                            language = language,
                            profile = citizenProfile,
                            results = eligibilityResults,
                            isSignedIn = currentUser != null,
                            savedBanner = eligibilitySavedBanner,
                            onUpdateProfile = viewModel::updateCitizenProfile,
                            onEvaluate = viewModel::runEligibilityEvaluation,
                            onSaveToCloud = viewModel::saveEligibilityCheckToCloud,
                            onOpenScheme = openSchemeDetail
                        )
                    }

                    composable(ROUTE_COMPARE) {
                        CompareScreen(
                            language = language,
                            categories = categories,
                            allSchemes = viewModel.allSchemes,
                            selectedIds = compareIds,
                            onToggleScheme = viewModel::toggleCompareScheme,
                            onOpenScheme = openSchemeDetail
                        )
                    }

                    composable(ROUTE_SAVED) {
                        ProfileSavedScreen(
                            language = language,
                            allSchemes = viewModel.allSchemes,
                            savedIds = effectiveSavedIds,
                            compareIds = compareIds,
                            currentUser = currentUser,
                            savedChecks = savedChecks,
                            syncMessage = syncMessage,
                            onSelectLanguage = viewModel::setLanguage,
                            onOpenScheme = openSchemeDetail,
                            onToggleSave = viewModel::toggleSavedScheme,
                            onToggleCompare = viewModel::toggleCompareScheme,
                            onSignedInSync = viewModel::onSignedInSync,
                            onClearSyncMessage = viewModel::clearSyncMessage,
                            onDeleteAllData = viewModel::deleteAllData,
                            categories = categories
                        )
                    }

                    composable(
                        route = "$ROUTE_DETAIL/{schemeId}",
                        arguments = listOf(navArgument("schemeId") { type = NavType.StringType })
                    ) { entry ->
                        val schemeId = entry.arguments?.getString("schemeId").orEmpty()
                        val scheme = VerifiedSchemeCatalog.findById(schemeId)
                        if (scheme == null) {
                            LaunchedEffect(Unit) { navController.popBackStack() }
                        } else {
                            val checkedDocs by viewModel.observeCheckedDocs(scheme.id)
                                .collectAsState(initial = emptySet())
                            SchemeDetailScreen(
                                scheme = scheme,
                                language = language,
                                categories = categories,
                                isSaved = scheme.id in effectiveSavedIds,
                                isInCompare = scheme.id in compareIds,
                                checkedDocs = checkedDocs,
                                onBack = { navController.popBackStack() },
                                onToggleSave = { viewModel.toggleSavedScheme(scheme) },
                                onToggleCompare = { viewModel.toggleCompareScheme(scheme.id) },
                                onToggleDocChecked = { doc -> viewModel.toggleDocumentChecked(scheme.id, doc) },
                                onAskAi = {
                                    viewModel.setFocusedSchemeForAi(scheme)
                                    navigateToTab(ROUTE_ASSISTANT)
                                    viewModel.askAi(
                                        rawQuery = "Explain ${scheme.titleEn}, who may be eligible, what documents I need, and how to apply officially.",
                                        focusedScheme = scheme
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
