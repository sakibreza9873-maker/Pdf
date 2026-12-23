package com.example.data.account

import android.content.Context
import androidx.annotation.Keep
import com.example.BuildConfig
import com.example.R
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.data.referral.ReferralStreakEngine
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

@Keep
@IgnoreExtraProperties
data class UserAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fsqId: String = "",
    val referralCode: String = "",
    val referredByUid: String = "",
    val referredByCode: String = "",
    val referredByName: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String? = null,
    val themeMode: String = "DARK",
    val language: String = "EN",
    val hapticFeedback: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val defaultPdfQuality: String = "RECOMMENDED",
    val defaultImageFormat: String = "PNG",
    val planTier: String = "FREE",
    @get:PropertyName("isAdFree") @PropertyName("isAdFree") val adFree: Boolean = false,
    @get:PropertyName("isBlocked") @PropertyName("isBlocked") val blocked: Boolean = false,
    @get:PropertyName("isCommentBlocked") @PropertyName("isCommentBlocked") val commentBlocked: Boolean = false,
    @get:PropertyName("referralBlocked") @PropertyName("referralBlocked") val referralBlocked: Boolean = false,
    val colorTheme: String = "TEAL_PROFESSIONAL",
    val subscriptionExpiresAtMs: Long = 0L,
    val activeSubscriptionId: String = "",
    val activePlanId: String = "",
    val activePlanName: String = "",
    val subscriptionCount: Int = 0,
    val walletPendingInr: Double = 0.0,
    val walletAvailableInr: Double = 0.0,
    val totalReferrals: Int = 0,
    val streakCount: Int = 0,
    val streakLastOpenDay: String = "",
    val streakStartAtMs: Long = 0L,
    val streakStatus: String = "NONE",
    val referralJoinedAtMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val isAdFree: Boolean get() = adFree
    val isBlocked: Boolean get() = blocked
    val isCommentBlocked: Boolean get() = commentBlocked
}

@Keep
@IgnoreExtraProperties
data class SupportTicket(
    @DocumentId val id: String = "",
    val userId: String = "",
    val category: String = "FEEDBACK",
    val subject: String = "",
    val message: String = "",
    val appVersion: String = "1.0",
    val status: String = "OPEN",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

class AccountRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id),
        ),
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing account storage.")

    fun observeAccount(userId: String): Flow<UserAccount?> = flow {
        val currentUid = requireUserId()
        check(currentUid == userId) { "Signed-in user mismatch" }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserAccount::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                },
        )
    }

    fun observeSupportTickets(userId: String): Flow<List<SupportTicket>> = flow {
        val currentUid = requireUserId()
        check(currentUid == userId) { "Signed-in user mismatch" }
        val path = "users/$userId/supportTickets"
        emitAll(
            db.collection("users").document(userId).collection("supportTickets")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SupportTicket::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                },
        )
    }

    private fun maskEmailHint(email: String): String {
        val trimmed = email.trim()
        val atIdx = trimmed.indexOf('@')
        if (atIdx <= 1) return trimmed.take(20)
        val local = trimmed.substring(0, atIdx)
        val domain = trimmed.substring(atIdx)
        val visible = local.take(2)
        return "$visible***$domain".take(40)
    }

    private suspend fun allocateUniqueFsqCode(
        uid: String,
        ownerName: String = "",
        ownerEmail: String = "",
    ): String {
        val safeName = ownerName.trim().take(60)
        val emailHint = maskEmailHint(ownerEmail)
        repeat(8) {
            val candidate = ReferralStreakEngine.generateFsqCode()
            val ref = db.collection("referralCodes").document(candidate)
            val snap = ref.get().await()
            if (!snap.exists()) {
                ref.set(
                    buildMap<String, Any> {
                        put("code", candidate)
                        put("ownerUid", uid)
                        if (safeName.isNotEmpty()) put("ownerName", safeName)
                        if (emailHint.isNotEmpty()) put("ownerEmailHint", emailHint)
                        put("createdAt", FieldValue.serverTimestamp())
                    },
                ).await()
                return candidate
            }
        }
        val fallback = "FSQ${uid.filter { it.isLetterOrDigit() }.uppercase().take(8).padEnd(8, '7')}"
        runCatching {
            db.collection("referralCodes").document(fallback).set(
                buildMap<String, Any> {
                    put("code", fallback)
                    put("ownerUid", uid)
                    if (safeName.isNotEmpty()) put("ownerName", safeName)
                    if (emailHint.isNotEmpty()) put("ownerEmailHint", emailHint)
                    put("createdAt", FieldValue.serverTimestamp())
                },
            ).await()
        }
        return fallback
    }

    suspend fun ensureAccountExists(
        firebaseUser: FirebaseUser,
        themeMode: String,
        colorTheme: String = "TEAL_PROFESSIONAL",
        language: String,
        hapticFeedback: Boolean,
        notificationsEnabled: Boolean,
        defaultPdfQuality: String,
        defaultImageFormat: String,
    ): Result<Unit> {
        val uid = firebaseUser.uid
        val path = "users/$uid"
        return try {
            val signedInUid = requireUserId()
            check(signedInUid == uid) { "Signed-in user mismatch" }
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            val safeName = (firebaseUser.displayName?.takeIf { it.isNotBlank() } ?: "Fasynq User").take(60)
            val safeEmail = (firebaseUser.email ?: "").take(120)
            if (!snap.exists()) {
                val fsqCode = allocateUniqueFsqCode(uid, safeName, safeEmail)
                val safePhoto = firebaseUser.photoUrl?.toString()?.take(500)
                val payload = buildMap<String, Any> {
                    put("userId", uid)
                    put("fsqId", fsqCode)
                    put("referralCode", fsqCode)
                    put("displayName", safeName)
                    put("email", safeEmail)
                    if (!safePhoto.isNullOrBlank()) {
                        put("photoUrl", safePhoto)
                    }
                    put("themeMode", themeMode.takeIf { it in VALID_THEMES } ?: "DARK")
                    put("language", language.takeIf { it in VALID_LANGUAGES } ?: "EN")
                    put("hapticFeedback", hapticFeedback)
                    put("notificationsEnabled", notificationsEnabled)
                    put("defaultPdfQuality", defaultPdfQuality.takeIf { it in VALID_QUALITIES } ?: "RECOMMENDED")
                    put("defaultImageFormat", defaultImageFormat.takeIf { it in VALID_IMG_FORMATS } ?: "PNG")
                    put("planTier", "FREE")
                    put("isAdFree", false)
                    put("isBlocked", false)
                    put("referralBlocked", false)
                    put("colorTheme", com.example.data.model.AppColorTheme.fromId(colorTheme).id)
                    put("subscriptionExpiresAtMs", 0L)
                    put("activeSubscriptionId", "")
                    put("subscriptionCount", 0)
                    put("walletPendingInr", 0.0)
                    put("walletAvailableInr", 0.0)
                    put("totalReferrals", 0)
                    put("streakCount", 0)
                    put("streakLastOpenDay", "")
                    put("streakStartAtMs", 0L)
                    put("streakStatus", "NONE")
                    put("referralJoinedAtMs", 0L)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.set(payload).await()
            } else {
                val existingCode = snap.getString("fsqId").orEmpty()
                if (existingCode.isBlank()) {
                    val fsqCode = allocateUniqueFsqCode(uid, safeName, safeEmail)
                    docRef.update(
                        mapOf(
                            "fsqId" to fsqCode,
                            "referralCode" to fsqCode,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfile(displayName: String): Result<Unit> {
        val cleaned = displayName.trim()
        if (cleaned.isEmpty() || cleaned.length > 60) {
            return Result.failure(IllegalArgumentException("Display name must be between 1 and 60 characters."))
        }
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}"
        return try {
            val verifiedUid = requireUserId()
            db.collection("users").document(verifiedUid).update(
                mapOf(
                    "displayName" to cleaned,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePreferences(
        themeMode: String,
        colorTheme: String = "TEAL_PROFESSIONAL",
        language: String,
        hapticFeedback: Boolean,
        notificationsEnabled: Boolean,
        defaultPdfQuality: String,
        defaultImageFormat: String,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}"
        return try {
            val verifiedUid = requireUserId()
            db.collection("users").document(verifiedUid).update(
                mapOf(
                    "themeMode" to (themeMode.takeIf { it in VALID_THEMES } ?: "DARK"),
                    "colorTheme" to com.example.data.model.AppColorTheme.fromId(colorTheme).id,
                    "language" to (language.takeIf { it in VALID_LANGUAGES } ?: "EN"),
                    "hapticFeedback" to hapticFeedback,
                    "notificationsEnabled" to notificationsEnabled,
                    "defaultPdfQuality" to (defaultPdfQuality.takeIf { it in VALID_QUALITIES } ?: "RECOMMENDED"),
                    "defaultImageFormat" to (defaultImageFormat.takeIf { it in VALID_IMG_FORMATS } ?: "PNG"),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitSupportTicket(
        category: String,
        subject: String,
        message: String,
    ): Result<Unit> {
        val cleanSubject = subject.trim()
        val cleanMessage = message.trim()
        if (cleanSubject.length !in 3..120) {
            return Result.failure(IllegalArgumentException("Subject must be between 3 and 120 characters."))
        }
        if (cleanMessage.length !in 5..1000) {
            return Result.failure(IllegalArgumentException("Message must be between 5 and 1000 characters."))
        }
        val safeCategory = category.takeIf { it in VALID_TICKET_CATEGORIES } ?: "FEEDBACK"
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/supportTickets"
        return try {
            val verifiedUid = requireUserId()
            val docRef = db.collection("users").document(verifiedUid)
                .collection("supportTickets").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "userId" to verifiedUid,
                    "category" to safeCategory,
                    "subject" to cleanSubject,
                    "message" to cleanMessage,
                    "appVersion" to BuildConfig.VERSION_NAME.take(20),
                    "status" to "OPEN",
                    "createdAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAccountData(): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}"
        return try {
            val verifiedUid = requireUserId()
            val tickets = db.collection("users").document(verifiedUid)
                .collection("supportTickets").get().await()
            for (doc in tickets.documents) {
                doc.reference.delete().await()
            }
            db.collection("users").document(verifiedUid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    companion object {
        private val VALID_THEMES = setOf("DARK", "LIGHT", "AMOLED", "SYSTEM")
        private val VALID_LANGUAGES = setOf("EN", "HI")
        private val VALID_QUALITIES = setOf("LOW", "RECOMMENDED", "HIGH")
        private val VALID_IMG_FORMATS = setOf("PNG", "JPG", "WEBP")
        private val VALID_TICKET_CATEGORIES = setOf("BUG", "FEEDBACK", "TOOL_REQUEST", "PRIVACY")
    }
}
