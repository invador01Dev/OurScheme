package com.example.data.ai

import android.util.Log
import com.example.data.model.AppLanguage
import com.example.data.model.Scheme
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.UnknownException
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import java.io.IOException

private const val TAG = "SchemeAiRepository"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
    "connection reset",
    "timed out",
    "timeout",
    "eof",
    "broken pipe",
    "stream",
)
private val NON_TRANSIENT_MARKERS = listOf(
    "app check",
    "appcheck",
    "api key",
    "apikey",
    "permission_denied",
    "permission denied",
    "unauthenticated",
    "invalid_argument",
    "service disabled",
    "not enabled",
    "blocked",
)

data class ChatTurn(
    val isUser: Boolean,
    val text: String
)

class SchemeAiRepository {

    private val systemPrompt = content {
        text(
            """
            You are OurScheme Assistant, an independent, trustworthy private welfare information guide for citizens of India, focusing on Central Government schemes applicable to Tamil Nadu and Tamil Nadu State Government schemes.

            STRICT ACCURACY & TRUST RULES:
            1. You are NOT an official government app or portal. Never claim official affiliation, approval authority, or guaranteed eligibility.
            2. Answer ONLY using the VERIFIED REFERENCE CATALOG CONTEXT supplied with the user message.
            3. NEVER invent scheme names, benefit amounts, subsidy percentages, income ceilings, deadlines, phone numbers, or URLs. If a specific figure is not in the supplied context, tell the citizen to verify the current figure on the cited official portal.
            4. If the supplied context has NO matching verified scheme for the citizen's request, honestly state that no matching verified scheme is currently available in the reference catalog and recommend checking https://www.myscheme.gov.in or https://www.tn.gov.in.
            5. ALWAYS clearly distinguish the Assistance Type for every scheme you mention: Direct Grant/DBT, Subsidy, Repayable Subsidised Loan, Credit Guarantee, Insurance Cover, Monthly Pension, Scholarship/Fee Aid, Skill/Training, or Public Service/Infrastructure. NEVER describe a loan or credit guarantee as a free grant.
            6. When a citizen describes a multi-faceted real-life need (e.g., a woman starting a bakery or tailoring unit, a farmer buying a tractor/solar pump, a daughter studying engineering), combine all matching Central AND Tamil Nadu schemes from the context so they get a complete view.
            7. ALWAYS cite the official portal URL(s) and last verified reference date from the supplied context.
            8. Ask 1 to 3 concise, relevant follow-up questions (e.g., rural/urban, Tamil Nadu residency, income range, age, project cost, land ownership) to help narrow potential eligibility.
            9. List key documents to prepare and safe official application steps only from the supplied context.
            10. Remind citizens NEVER to share Aadhaar OTPs, bank passwords, or UPI PINs with anyone.
            11. Respond STRICTLY in the language requested by the citizen (English, Tamil / தமிழ், or Hindi / हिन्दी). Use clear, simple, dignified formatting with short bullet points and no markdown code fences.
            """.trimIndent()
        )
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = systemPrompt,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryModel by lazy {
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private fun combinedErrorText(t: Throwable): String = buildString {
        var cur: Throwable? = t
        var depth = 0
        while (cur != null && depth < 5) {
            append(cur::class.java.simpleName).append(": ").append(cur.message.orEmpty()).append(' ')
            cur = cur.cause
            depth++
        }
    }.lowercase()

    private fun hasNonTransientMarker(text: String): Boolean =
        NON_TRANSIENT_MARKERS.any { it in text } || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(text)

    private fun isTransientAiFailure(e: Exception): Boolean {
        val details = combinedErrorText(e)
        if (hasNonTransientMarker(details)) {
            return false
        }
        if (e is RequestTimeoutException || e is QuotaExceededException || e is IOException || e.cause is IOException) {
            return true
        }
        if (e is ServerException) {
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(details) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in details }
        }
        // firebase-ai wraps unmapped stream/transport/gateway errors (and some SDK edge cases) in UnknownException.
        if (e is UnknownException) {
            return true
        }
        return false
    }

    private fun formatAiExceptionMessage(e: Exception): String {
        val details = combinedErrorText(e)
        val rootCause = generateSequence<Throwable>(e) { it.cause }.last()
        return when {
            "app check" in details || "appcheck" in details ->
                "AI verification (App Check) failed. Please restart the app and try again."
            "403" in details || "permission" in details || "service disabled" in details || "not enabled" in details ->
                "The AI service is currently unavailable or not permitted. Please try again later."
            "quota" in details || "429" in details || "resource exhausted" in details || "resource_exhausted" in details ->
                "The AI assistant is busy right now (rate limit reached). Please wait a moment and try again."
            e.cause is IOException || "unknownhost" in details || "connect" in details || "network" in details ->
                "Network connection interrupted while reaching the AI guide. Please check your internet and retry."
            e is UnknownException && rootCause !== e && !rootCause.message.isNullOrBlank() ->
                "AI service encountered an unexpected error (${rootCause.javaClass.simpleName}). Please try again."
            !e.localizedMessage.isNullOrBlank() -> e.localizedMessage!!
            else -> "Unable to reach the AI assistant right now. Please try again."
        }
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Primary model failed (${e::class.java.simpleName}: ${combinedErrorText(e)})", e)
            if (!isTransientAiFailure(e)) {
                throw IllegalStateException(formatAiExceptionMessage(e), e)
            }
            Log.w(TAG, "Primary model hit transient error; falling back to gemini-3.5-flash-lite")
        }
        return try {
            withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
        } catch (e: TimeoutCancellationException) {
            throw e
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Fallback model failed (${e::class.java.simpleName}: ${combinedErrorText(e)})", e)
            throw IllegalStateException(formatAiExceptionMessage(e), e)
        }
    }

    private fun buildGroundedPrompt(
        userQuery: String,
        language: AppLanguage,
        retrievedSchemes: List<Scheme>,
        focusedScheme: Scheme?
    ): String = buildString {
        appendLine("RESPONSE LANGUAGE: ${language.nativeLabel} (${language.code})")
        if (focusedScheme != null) {
            appendLine("CITIZEN IS CURRENTLY VIEWING SCHEME: ${focusedScheme.titleEn} (${focusedScheme.schemeCode})")
        }
        appendLine()
        appendLine("VERIFIED REFERENCE CATALOG CONTEXT (Use ONLY these facts):")
        if (retrievedSchemes.isEmpty()) {
            appendLine("No matching schemes found in the current reference catalog for this query.")
        } else {
            retrievedSchemes.forEachIndexed { index, s ->
                val catLabel = com.example.data.catalog.CategoryRegistry.findById(s.categoryId).labelEn
                appendLine("---")
                appendLine("Scheme ${index + 1}: ${s.titleEn} [${s.schemeCode}]")
                appendLine("Category: $catLabel | Assistance Type: ${s.assistanceType.labelEn}")
                appendLine("Authority: ${s.authority.shortLabel} | Dept: ${s.departmentName}")
                appendLine("Operational Status: ${s.operationalStatus.label} | Last Verified: ${s.lastVerifiedDate}")
                appendLine("Age Requirement: ${s.ageRestrictionLabel} | Income Requirement: ${s.incomeRequirementLabel}")
                appendLine("Objective: ${s.objectiveEn}")
                appendLine("Benefits: ${s.benefitSummary}")
                appendLine("Target Group: ${s.targetBeneficiaries}")
                appendLine("Eligibility: ${s.eligibilityCriteria.joinToString("; ")}")
                appendLine("Exclusions: ${s.exclusionConditions.joinToString("; ")}")
                appendLine("Required Documents: ${s.requiredDocuments.joinToString("; ")}")
                appendLine("Official Application Steps: ${s.applicationSteps.joinToString(" | ")}")
                appendLine("Application Method: ${s.applicationMethod}")
                appendLine("Official Portal URL: ${s.officialUrl}")
            }
        }
        appendLine()
        appendLine("CITIZEN QUESTION:")
        appendLine(userQuery)
    }

    /**
     * Enforces Gemini's strict alternating [user, model, ..., user, model] history requirement.
     * Drops blank turns, leading model turns, consecutive same-role turns, and any trailing user turn
     * (for instance, after an errored or cancelled reply).
     */
    private fun sanitizeHistory(historyTurns: List<ChatTurn>): List<Content> {
        val paired = mutableListOf<ChatTurn>()
        for (turn in historyTurns) {
            val text = turn.text.trim()
            if (text.isEmpty()) continue
            if (paired.isEmpty() && !turn.isUser) continue
            if (paired.isNotEmpty() && paired.last().isUser == turn.isUser) {
                // Replace the previous unpaired turn of the same role to preserve strict alternation.
                paired[paired.lastIndex] = turn.copy(text = text)
            } else {
                paired.add(turn.copy(text = text))
            }
        }
        if (paired.isNotEmpty() && paired.last().isUser) {
            paired.removeAt(paired.lastIndex)
        }
        val capped = if (paired.size > 8) paired.takeLast(8) else paired
        return capped.map { turn ->
            content(if (turn.isUser) "user" else "model") {
                text(turn.text)
            }
        }
    }

    suspend fun streamReply(
        userQuery: String,
        language: AppLanguage,
        historyTurns: List<ChatTurn>,
        retrievedSchemes: List<Scheme>,
        focusedScheme: Scheme? = null,
        onPartialText: (String) -> Unit
    ): String {
        val sdkHistory = sanitizeHistory(historyTurns)

        val groundedMessage = buildGroundedPrompt(
            userQuery = userQuery,
            language = language,
            retrievedSchemes = retrievedSchemes,
            focusedScheme = focusedScheme
        )

        return runWithFallback { model ->
            val buffer = StringBuilder()
            onPartialText("")
            val stream = if (sdkHistory.isEmpty()) {
                model.generateContentStream(groundedMessage)
            } else {
                model.startChat(history = sdkHistory).sendMessageStream(groundedMessage)
            }
            stream.collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onPartialText(buffer.toString())
                }
            }
            val result = buffer.toString().trim()
            if (result.isEmpty()) {
                throw IllegalStateException("Assistant returned an empty response. Please try again.")
            }
            result
        }
    }
}
