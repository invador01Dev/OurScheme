package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.ourSchemeDataStore by preferencesDataStore(name = "ourscheme_preferences")

class LocalPreferencesRepository(private val context: Context) {

    private val appContext = context.applicationContext

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language_code")
        val SAVED_SCHEME_IDS = stringSetPreferencesKey("saved_scheme_ids")
        val RECENT_SCHEME_IDS = stringPreferencesKey("recent_scheme_ids_csv")
        val CHECKED_DOCS_PREFIX = "checked_docs_"
    }

    val selectedLanguage: Flow<AppLanguage> = appContext.ourSchemeDataStore.data.map { prefs ->
        AppLanguage.fromCode(prefs[Keys.LANGUAGE])
    }

    val savedSchemeIds: Flow<Set<String>> = appContext.ourSchemeDataStore.data.map { prefs ->
        prefs[Keys.SAVED_SCHEME_IDS] ?: emptySet()
    }

    val recentlyViewedIds: Flow<List<String>> = appContext.ourSchemeDataStore.data.map { prefs ->
        prefs[Keys.RECENT_SCHEME_IDS]
            ?.split(",")
            ?.filter { it.isNotBlank() }
            ?: emptyList()
    }

    fun observeCheckedDocuments(schemeId: String): Flow<Set<String>> =
        appContext.ourSchemeDataStore.data.map { prefs ->
            prefs[stringSetPreferencesKey("${Keys.CHECKED_DOCS_PREFIX}$schemeId")] ?: emptySet()
        }

    suspend fun setLanguage(language: AppLanguage) {
        appContext.ourSchemeDataStore.edit { prefs ->
            prefs[Keys.LANGUAGE] = language.code
        }
    }

    suspend fun toggleSavedScheme(schemeId: String): Boolean {
        var nowSaved = false
        appContext.ourSchemeDataStore.edit { prefs ->
            val current = prefs[Keys.SAVED_SCHEME_IDS]?.toMutableSet() ?: mutableSetOf()
            nowSaved = if (current.contains(schemeId)) {
                current.remove(schemeId)
                false
            } else {
                current.add(schemeId)
                true
            }
            prefs[Keys.SAVED_SCHEME_IDS] = current
        }
        return nowSaved
    }

    suspend fun mergeRemoteSavedIds(remoteIds: Set<String>) {
        appContext.ourSchemeDataStore.edit { prefs ->
            val current = prefs[Keys.SAVED_SCHEME_IDS]?.toMutableSet() ?: mutableSetOf()
            current.addAll(remoteIds)
            prefs[Keys.SAVED_SCHEME_IDS] = current
        }
    }

    suspend fun recordRecentlyViewed(schemeId: String) {
        appContext.ourSchemeDataStore.edit { prefs ->
            val current = prefs[Keys.RECENT_SCHEME_IDS]
                ?.split(",")
                ?.filter { it.isNotBlank() }
                ?.toMutableList()
                ?: mutableListOf()
            current.remove(schemeId)
            current.add(0, schemeId)
            prefs[Keys.RECENT_SCHEME_IDS] = current.take(10).joinToString(",")
        }
    }

    suspend fun toggleDocumentChecked(schemeId: String, docName: String) {
        val key = stringSetPreferencesKey("${Keys.CHECKED_DOCS_PREFIX}$schemeId")
        appContext.ourSchemeDataStore.edit { prefs ->
            val current = prefs[key]?.toMutableSet() ?: mutableSetOf()
            if (current.contains(docName)) current.remove(docName) else current.add(docName)
            prefs[key] = current
        }
    }

    suspend fun clearAllLocalData() {
        appContext.ourSchemeDataStore.edit { prefs ->
            val lang = prefs[Keys.LANGUAGE]
            prefs.clear()
            if (lang != null) prefs[Keys.LANGUAGE] = lang
        }
    }
}
