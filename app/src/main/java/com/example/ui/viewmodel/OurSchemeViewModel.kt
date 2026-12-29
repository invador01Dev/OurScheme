package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.ChatTurn
import com.example.data.ai.SchemeAiRepository
import com.example.data.catalog.CategoryRegistry
import com.example.data.catalog.VerifiedSchemeCatalog
import com.example.data.engine.EligibilityEngine
import com.example.data.engine.SchemeRetriever
import com.example.data.firebase.FirestoreSyncRepository
import com.example.data.firebase.authStateFlow
import com.example.data.local.LocalPreferencesRepository
import com.example.data.model.AppLanguage
import com.example.data.model.AssistanceType
import com.example.data.model.CategoryDefinition
import com.example.data.model.ChatMessage
import com.example.data.model.CitizenProfileInput
import com.example.data.model.EligibilityCheckDoc
import com.example.data.model.EligibilityOutcome
import com.example.data.model.EligibilityResult
import com.example.data.model.Scheme
import com.example.data.model.SchemeAuthority
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

private const val TAG = "OurSchemeVM"

enum class AuthorityFilter {
    ALL, CENTRAL, TAMIL_NADU, RECENTLY_UPDATED
}

data class HomeFilterState(
    val query: String = "",
    val selectedCategoryId: String? = null,
    val selectedAssistanceType: AssistanceType? = null,
    val authorityFilter: AuthorityFilter = AuthorityFilter.ALL
)

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class OurSchemeViewModel(
    private val localPrefs: LocalPreferencesRepository,
    private val firestoreSync: FirestoreSyncRepository,
    private val aiRepository: SchemeAiRepository = SchemeAiRepository(),
    private val auth: FirebaseAuth = Firebase.auth
) : ViewModel() {

    val allSchemes: List<Scheme> = VerifiedSchemeCatalog.allSchemes

    private val _categories = MutableStateFlow(CategoryRegistry.defaultCategories)
    val categories: StateFlow<List<CategoryDefinition>> = _categories.asStateFlow()

    val selectedLanguage: StateFlow<AppLanguage> = localPrefs.selectedLanguage
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), AppLanguage.ENGLISH)

    val savedSchemeIds: StateFlow<Set<String>> = localPrefs.savedSchemeIds
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptySet())

    val recentlyViewedIds: StateFlow<List<String>> = localPrefs.recentlyViewedIds
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    val currentUser: StateFlow<FirebaseUser?> = auth.authStateFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), auth.currentUser)

    // Observe cloud saved schemes strictly when authenticated; never query when unauthenticated.
    val cloudSavedIds: StateFlow<Set<String>> = currentUser
        .flatMapLatest { user ->
            if (user == null || user.uid.isBlank()) {
                flowOf(emptySet())
            } else {
                firestoreSync.observeSavedSchemes(user.uid)
                    .catch { error ->
                        if (error is CancellationException) throw error
                        Log.w(TAG, "Cloud saved schemes listener error", error)
                        emit(emptyList())
                    }
                    .combine(flowOf(Unit)) { docs, _ ->
                        val ids = docs.map { it.schemeId }.toSet()
                        if (ids.isNotEmpty()) {
                            localPrefs.mergeRemoteSavedIds(ids)
                        }
                        ids
                    }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptySet())

    val cloudEligibilityChecks: StateFlow<List<EligibilityCheckDoc>> = currentUser
        .flatMapLatest { user ->
            if (user == null || user.uid.isBlank()) {
                flowOf(emptyList())
            } else {
                firestoreSync.observeEligibilityChecks(user.uid)
                    .catch { error ->
                        if (error is CancellationException) throw error
                        Log.w(TAG, "Cloud eligibility checks error", error)
                        emit(emptyList())
                    }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    private val _homeFilter = MutableStateFlow(HomeFilterState())
    val homeFilter: StateFlow<HomeFilterState> = _homeFilter.asStateFlow()

    val filteredSchemes: StateFlow<List<Scheme>> = _homeFilter
        .combine(selectedLanguage) { filter, _ ->
            var list = allSchemes
            if (filter.selectedCategoryId != null) {
                list = list.filter { it.categoryId == filter.selectedCategoryId }
            }
            if (filter.selectedAssistanceType != null) {
                list = list.filter { it.assistanceType == filter.selectedAssistanceType }
            }
            list = when (filter.authorityFilter) {
                AuthorityFilter.ALL -> list
                AuthorityFilter.CENTRAL -> list.filter { it.authority == SchemeAuthority.CENTRAL }
                AuthorityFilter.TAMIL_NADU -> list.filter { it.authority == SchemeAuthority.TAMIL_NADU }
                AuthorityFilter.RECENTLY_UPDATED -> list.filter { it.isRecentlyUpdated }
            }
            if (filter.query.isNotBlank()) {
                SchemeRetriever.filterForHome(list, filter.query)
            } else {
                list
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), allSchemes)

    // Compare tray (up to 3 schemes)
    private val _compareIds = MutableStateFlow<List<String>>(listOf("pmay_g", "pmay_u_2", "tn_kki"))
    val compareIds: StateFlow<List<String>> = _compareIds.asStateFlow()

    // Eligibility state
    private val _citizenProfile = MutableStateFlow(CitizenProfileInput())
    val citizenProfile: StateFlow<CitizenProfileInput> = _citizenProfile.asStateFlow()

    private val _eligibilityResults = MutableStateFlow<List<EligibilityResult>>(emptyList())
    val eligibilityResults: StateFlow<List<EligibilityResult>> = _eligibilityResults.asStateFlow()

    private val _eligibilitySavedBanner = MutableStateFlow<String?>(null)
    val eligibilitySavedBanner: StateFlow<String?> = _eligibilitySavedBanner.asStateFlow()

    // AI Conversational Assistant state
    private val _chatMessages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val chatMessages: StateFlow<List<ChatMessage>> = _chatMessages.asStateFlow()

    private val _isAiStreaming = MutableStateFlow(false)
    val isAiStreaming: StateFlow<Boolean> = _isAiStreaming.asStateFlow()

    private val _focusedSchemeForAi = MutableStateFlow<Scheme?>(null)
    val focusedSchemeForAi: StateFlow<Scheme?> = _focusedSchemeForAi.asStateFlow()

    private var activeAiJob: Job? = null

    private val _syncMessage = MutableStateFlow<String?>(null)
    val syncMessage: StateFlow<String?> = _syncMessage.asStateFlow()

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            localPrefs.setLanguage(language)
            if (auth.currentUser != null) {
                firestoreSync.upsertUserProfile(language)
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _homeFilter.value = _homeFilter.value.copy(query = query)
    }

    fun selectCategory(categoryId: String?) {
        val current = _homeFilter.value.selectedCategoryId
        _homeFilter.value = _homeFilter.value.copy(
            selectedCategoryId = if (current == categoryId) null else categoryId
        )
    }

    fun selectAssistanceType(type: AssistanceType?) {
        val current = _homeFilter.value.selectedAssistanceType
        _homeFilter.value = _homeFilter.value.copy(
            selectedAssistanceType = if (current == type) null else type
        )
    }

    fun setAuthorityFilter(filter: AuthorityFilter) {
        _homeFilter.value = _homeFilter.value.copy(authorityFilter = filter)
    }

    fun clearHomeFilters() {
        _homeFilter.value = HomeFilterState()
    }

    fun recordSchemeViewed(schemeId: String) {
        viewModelScope.launch {
            localPrefs.recordRecentlyViewed(schemeId)
        }
    }

    fun toggleSavedScheme(scheme: Scheme) {
        viewModelScope.launch {
            val nowSaved = localPrefs.toggleSavedScheme(scheme.id)
            if (auth.currentUser != null) {
                val res = if (nowSaved) {
                    firestoreSync.saveSchemeToCloud(scheme)
                } else {
                    firestoreSync.removeSavedSchemeFromCloud(scheme.id)
                }
                res.onFailure {
                    _syncMessage.value = "Saved locally. Cloud sync error: ${it.localizedMessage ?: "retry later"}"
                }
            }
        }
    }

    fun onSignedInSync() {
        viewModelScope.launch {
            firestoreSync.upsertUserProfile(selectedLanguage.value)
            val savedNow = savedSchemeIds.value
            for (id in savedNow) {
                VerifiedSchemeCatalog.findById(id)?.let { scheme ->
                    firestoreSync.saveSchemeToCloud(scheme)
                }
            }
            _syncMessage.value = "Cloud sync active with your Google account."
        }
    }

    fun clearSyncMessage() {
        _syncMessage.value = null
    }

    fun toggleCompareScheme(schemeId: String) {
        val current = _compareIds.value.toMutableList()
        if (current.contains(schemeId)) {
            current.remove(schemeId)
        } else {
            if (current.size >= 3) current.removeAt(0)
            current.add(schemeId)
        }
        _compareIds.value = current
    }

    fun observeCheckedDocs(schemeId: String) = localPrefs.observeCheckedDocuments(schemeId)

    fun toggleDocumentChecked(schemeId: String, docName: String) {
        viewModelScope.launch {
            localPrefs.toggleDocumentChecked(schemeId, docName)
        }
    }

    fun updateCitizenProfile(transform: (CitizenProfileInput) -> CitizenProfileInput) {
        _citizenProfile.value = transform(_citizenProfile.value)
        _eligibilitySavedBanner.value = null
    }

    fun runEligibilityEvaluation() {
        val results = EligibilityEngine.evaluateAll(
            schemes = allSchemes,
            profile = _citizenProfile.value,
            lang = selectedLanguage.value
        )
        _eligibilityResults.value = results
    }

    fun saveEligibilityCheckToCloud() {
        val results = _eligibilityResults.value
        if (results.isEmpty() || auth.currentUser == null) return
        val p = _citizenProfile.value
        val summary = buildString {
            append(if (p.isTamilNaduResident) "TN" else "Other State")
            append(" · ${p.areaType.labelEn}")
            p.age?.let { append(" · Age $it") }
            append(" · ${p.occupation.labelEn}")
            append(" · ${p.incomeBracket.labelEn}")
        }
        val pot = results.count { it.outcome == EligibilityOutcome.POTENTIALLY_ELIGIBLE }
        val info = results.count { it.outcome == EligibilityOutcome.MORE_INFO_REQUIRED }
        val topIds = results
            .filter { it.outcome == EligibilityOutcome.POTENTIALLY_ELIGIBLE || it.outcome == EligibilityOutcome.MORE_INFO_REQUIRED }
            .take(5)
            .map { it.scheme.id }
        viewModelScope.launch {
            val res = firestoreSync.saveEligibilityCheck(summary, pot, info, topIds)
            _eligibilitySavedBanner.value = if (res.isSuccess) {
                "Assessment saved securely to your account."
            } else {
                "Unable to save right now. Please try again."
            }
        }
    }

    fun setFocusedSchemeForAi(scheme: Scheme?) {
        _focusedSchemeForAi.value = scheme
    }

    fun clearChat() {
        activeAiJob?.cancel()
        _isAiStreaming.value = false
        _chatMessages.value = emptyList()
        _focusedSchemeForAi.value = null
    }

    fun askAi(rawQuery: String, focusedScheme: Scheme? = _focusedSchemeForAi.value) {
        val query = rawQuery.trim()
        if (query.isEmpty()) return

        activeAiJob?.cancel()

        val priorHistory = _chatMessages.value
            .filter { !it.isError && !it.isStreaming && it.text.isNotBlank() }
            .map { ChatTurn(isUser = it.isUser, text = it.text) }

        val userMessage = ChatMessage(
            id = UUID.randomUUID().toString(),
            isUser = true,
            text = query
        )
        val assistantMsgId = UUID.randomUUID().toString()
        val retrieved = buildList {
            if (focusedScheme != null) add(focusedScheme)
            val fromQuery = SchemeRetriever.retrieve(
                query = query,
                schemes = allSchemes,
                topK = 6
            )
            for (s in fromQuery) {
                if (none { it.id == s.id }) add(s)
            }
        }.take(6)

        val placeholder = ChatMessage(
            id = assistantMsgId,
            isUser = false,
            text = "",
            citedSchemes = retrieved,
            isStreaming = true
        )

        _chatMessages.value = _chatMessages.value + userMessage + placeholder
        _isAiStreaming.value = true

        val currentLang = selectedLanguage.value

        activeAiJob = viewModelScope.launch {
            try {
                val finalReply = aiRepository.streamReply(
                    userQuery = query,
                    language = currentLang,
                    historyTurns = priorHistory,
                    retrievedSchemes = retrieved,
                    focusedScheme = focusedScheme,
                    onPartialText = { partial ->
                        updateAssistantMessage(assistantMsgId) {
                            it.copy(text = partial, isStreaming = true, isError = false)
                        }
                    }
                )
                updateAssistantMessage(assistantMsgId) {
                    it.copy(text = finalReply, isStreaming = false, isError = false)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI request timed out", e)
                updateAssistantMessage(assistantMsgId) {
                    it.copy(
                        text = "The AI service took too long to respond. Please check your connection and try again.",
                        isStreaming = false,
                        isError = true
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val causeInfo = e.cause?.let { " | cause=${it::class.java.simpleName}: ${it.message}" }.orEmpty()
                Log.e(TAG, "AI request failed (${e::class.java.simpleName}: ${e.message}$causeInfo)", e)
                updateAssistantMessage(assistantMsgId) {
                    it.copy(
                        text = e.localizedMessage
                            ?: "Unable to reach the AI assistant right now. Please try again.",
                        isStreaming = false,
                        isError = true
                    )
                }
            } finally {
                _isAiStreaming.value = false
            }
        }
    }

    private fun updateAssistantMessage(id: String, transform: (ChatMessage) -> ChatMessage) {
        _chatMessages.value = _chatMessages.value.map { msg ->
            if (msg.id == id) transform(msg) else msg
        }
    }

    fun deleteAllData(onDone: (String) -> Unit) {
        viewModelScope.launch {
            localPrefs.clearAllLocalData()
            _chatMessages.value = emptyList()
            _eligibilityResults.value = emptyList()
            if (auth.currentUser != null) {
                val res = firestoreSync.deleteAllUserCloudData()
                if (res.isSuccess) onDone("Local & cloud data deleted.")
                else onDone("Local data cleared. Cloud deletion failed: ${res.exceptionOrNull()?.localizedMessage}")
            } else {
                onDone("All local bookmarks, history, and checklists cleared.")
            }
        }
    }
}
