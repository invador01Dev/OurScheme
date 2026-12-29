package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.model.EligibilityCheckDoc
import com.example.data.model.SavedSchemeDoc
import com.example.data.model.Scheme
import com.example.data.model.UserProfileDoc
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FirestoreSyncRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        check(!uid.isNullOrBlank()) { "Sign in with Google to sync data to cloud." }
        return uid
    }

    fun observeSavedSchemes(userId: String): Flow<List<SavedSchemeDoc>> = flow {
        if (userId.isBlank() || auth.currentUser?.uid != userId) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$userId/saved_schemes"
        emitAll(
            db.collection("users").document(userId).collection("saved_schemes")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SavedSchemeDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun upsertUserProfile(
        language: AppLanguage,
        residenceState: String = "Tamil Nadu",
        areaType: String = ""
    ): Result<Unit> {
        var docPath = "user_profiles/unauthenticated"
        return try {
            val uid = requireUserId()
            val user = auth.currentUser
            val docRef = db.collection("user_profiles").document(uid)
            docPath = docRef.path
            val displayName = (user?.displayName?.takeIf { it.isNotBlank() } ?: "Citizen User").take(80)
            val safeArea = if (areaType in setOf("", "rural", "urban")) areaType else ""

            val snapshot = docRef.get().await()
            if (snapshot.exists()) {
                val updatePayload = buildMap<String, Any> {
                    put("displayName", displayName)
                    put("preferredLanguage", language.code)
                    put("residenceState", residenceState.take(60))
                    put("areaType", safeArea)
                    put("updatedAt", FieldValue.serverTimestamp())
                    user?.email?.takeIf { it.isNotBlank() }?.let { put("email", it.take(160)) }
                }
                docRef.update(updatePayload).await()
            } else {
                val createPayload = buildMap<String, Any> {
                    put("userId", uid)
                    put("displayName", displayName)
                    put("preferredLanguage", language.code)
                    put("residenceState", residenceState.take(60))
                    put("areaType", safeArea)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                    user?.email?.takeIf { it.isNotBlank() }?.let { put("email", it.take(160)) }
                }
                docRef.set(createPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun getUserProfile(): Result<UserProfileDoc?> {
        var docPath = "user_profiles/unauthenticated"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("user_profiles").document(uid)
            docPath = docRef.path
            val doc = docRef.get().await()
            Result.success(
                doc.toObject(
                    UserProfileDoc::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveSchemeToCloud(scheme: Scheme, notes: String = ""): Result<Unit> {
        var docPath = "users/unauthenticated/saved_schemes/${scheme.id}"
        return try {
            val uid = requireUserId()
            require(scheme.id.isNotBlank() && scheme.officialUrl.startsWith("https://")) {
                "Invalid scheme metadata."
            }
            val docRef = db.collection("users").document(uid)
                .collection("saved_schemes").document(scheme.id)
            docPath = docRef.path

            val existing = docRef.get().await()
            val safeNotes = notes.take(500)
            if (existing.exists()) {
                val payload = buildMap<String, Any> {
                    put("schemeTitle", scheme.titleEn.take(180))
                    put("authority", scheme.authority.wireValue)
                    put("officialUrl", scheme.officialUrl.take(500))
                    put("notes", safeNotes)
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.update(payload).await()
            } else {
                val payload = buildMap<String, Any> {
                    put("userId", uid)
                    put("schemeId", scheme.id)
                    put("schemeTitle", scheme.titleEn.take(180))
                    put("authority", scheme.authority.wireValue)
                    put("officialUrl", scheme.officialUrl.take(500))
                    if (safeNotes.isNotEmpty()) put("notes", safeNotes)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun removeSavedSchemeFromCloud(schemeId: String): Result<Unit> {
        var docPath = "users/unauthenticated/saved_schemes/$schemeId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
                .collection("saved_schemes").document(schemeId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveEligibilityCheck(
        profileSummary: String,
        potentiallyEligibleCount: Int,
        needsInfoCount: Int,
        topSchemeIds: List<String>
    ): Result<Unit> {
        var docPath = "users/unauthenticated/eligibility_checks"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
                .collection("eligibility_checks").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "profileSummary" to profileSummary.ifBlank { "General check" }.take(400),
                "potentiallyEligibleCount" to potentiallyEligibleCount.coerceIn(0, 500),
                "needsInfoCount" to needsInfoCount.coerceIn(0, 500),
                "topSchemeIds" to topSchemeIds.take(20),
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    fun observeEligibilityChecks(userId: String): Flow<List<EligibilityCheckDoc>> = flow {
        if (userId.isBlank() || auth.currentUser?.uid != userId) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$userId/eligibility_checks"
        emitAll(
            db.collection("users").document(userId).collection("eligibility_checks")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        EligibilityCheckDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun deleteAllUserCloudData(): Result<Unit> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid"
            val savedSnap = db.collection("users").document(uid)
                .collection("saved_schemes").get().await()
            for (doc in savedSnap.documents) {
                doc.reference.delete().await()
            }
            val checksSnap = db.collection("users").document(uid)
                .collection("eligibility_checks").get().await()
            for (doc in checksSnap.documents) {
                doc.reference.delete().await()
            }
            db.collection("user_profiles").document(uid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
