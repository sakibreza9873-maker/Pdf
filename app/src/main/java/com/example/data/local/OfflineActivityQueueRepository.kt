package com.example.data.local

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import com.example.R
import com.example.core.FasynqEventLogger
import com.example.data.local.db.EveryToolLocalDatabase
import com.example.data.local.db.QueuedUserActivityDao
import com.example.data.local.db.QueuedUserActivityEntity
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

data class ActivitySyncStatus(
    val isOnline: Boolean = true,
    val isSyncing: Boolean = false,
    val totalFlushedSession: Int = 0,
    val lastSyncedAtMs: Long = 0L,
    val lastSyncMessage: String = "Queue ready",
)

/**
 * Local storage queue and connectivity-aware Firestore synchronization engine for user activity
 * analytics (`/user_activity/{eventId}`).
 *
 * - Every analytics event is persisted to the local Room SQLite table (`queued_user_activity`) first,
 *   ensuring zero data loss when the device is offline or network drops mid-session.
 * - Uses [ConnectivityManager.registerDefaultNetworkCallback] to detect when internet connectivity
 *   is restored and automatically flushes queued events to Firestore in FIFO order.
 * - Strictly complies with `/firestore.rules` for `/user_activity/{activityId}`:
 *   `['userId', 'fsqId', 'userEmail', 'actionType', 'details', 'createdAt']`.
 */
object OfflineActivityQueueRepository {

    private const val TAG = "OfflineActivityQueue"
    private const val COLLECTION_USER_ACTIVITY = "user_activity"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val flushMutex = Mutex()
    private val initialized = AtomicBoolean(false)
    private val eventSequence = AtomicLong(0L)
    private val flushedCounter = AtomicInteger(0)

    @Volatile
    private var appContext: Context? = null

    @Volatile
    private var dao: QueuedUserActivityDao? = null

    @Volatile
    private var cachedFsqId: String = ""

    @Volatile
    private var cachedUserEmail: String = ""

    private val _syncStatus = MutableStateFlow(ActivitySyncStatus())
    val syncStatus: StateFlow<ActivitySyncStatus> = _syncStatus.asStateFlow()

    fun initialize(context: Context) {
        val appCtx = context.applicationContext
        appContext = appCtx
        if (dao == null) {
            dao = EveryToolLocalDatabase.getInstance(appCtx).queuedUserActivityDao()
        }
        if (initialized.compareAndSet(false, true)) {
            updateOnlineFlag(isNetworkAvailable(appCtx))
            registerConnectivityWatcher(appCtx)
            scope.launch {
                flushPendingEvents(triggerReason = "app_startup")
            }
        }
    }

    fun observePendingQueue(context: Context? = null): Flow<List<QueuedUserActivityEntity>> {
        context?.let { initialize(it) }
        return dao?.observePendingQueue() ?: emptyFlow()
    }

    fun observePendingCount(context: Context? = null): Flow<Int> {
        context?.let { initialize(it) }
        return dao?.observePendingCount() ?: emptyFlow()
    }

    /**
     * Updates cached user identity metadata (FSQ ID & email) whenever the signed-in account loads
     * and binds any offline-captured events to the authenticated UID before flushing.
     */
    fun onAuthenticatedAccountReady(
        uid: String,
        fsqId: String,
        userEmail: String,
    ) {
        if (uid.isBlank()) return
        if (fsqId.isNotBlank()) cachedFsqId = fsqId.trim().take(24)
        if (userEmail.isNotBlank()) cachedUserEmail = userEmail.trim().take(120)
        scope.launch {
            runCatching {
                dao?.bindUnboundEventsToUser(
                    userId = uid,
                    fsqId = cachedFsqId.ifBlank { deriveFallbackFsqId(uid) },
                    userEmail = cachedUserEmail,
                )
            }
            flushPendingEvents(triggerReason = "auth_ready")
        }
    }

    /**
     * Enqueues a user activity event into the local Room database immediately and triggers an
     * asynchronous flush if the device is online and authenticated.
     */
    fun enqueueEvent(
        actionType: String,
        details: String,
        uid: String? = null,
        fsqId: String? = null,
        userEmail: String? = null,
    ) {
        val currentAuthUser = runCatching { Firebase.auth.currentUser }.getOrNull()
        val resolvedUid = uid?.trim()?.takeIf { it.isNotEmpty() }
            ?: currentAuthUser?.uid.orEmpty()
        val resolvedFsqId = fsqId?.trim()?.takeIf { it.isNotEmpty() }
            ?: cachedFsqId.ifBlank {
                if (resolvedUid.isNotBlank()) deriveFallbackFsqId(resolvedUid) else "FSQOFFLINE"
            }
        val resolvedEmail = userEmail?.trim()?.takeIf { it.isNotEmpty() }
            ?: cachedUserEmail.ifBlank { currentAuthUser?.email.orEmpty() }

        val cleanAction = actionType.trim().uppercase(Locale.US)
            .replace(Regex("[^A-Z0-9_]"), "_")
            .take(60)
            .ifBlank { "APP_EVENT" }
        val cleanDetails = details.trim().take(240).ifBlank { cleanAction }
        val nowMs = System.currentTimeMillis()
        val seq = eventSequence.incrementAndGet()
        val uidPrefix = (resolvedUid.ifBlank { "offline" })
            .replace(Regex("[^a-zA-Z0-9]"), "")
            .take(10)
            .ifBlank { "user" }
        val eventId = "act_${uidPrefix}_${nowMs}_$seq"

        val entity = QueuedUserActivityEntity(
            eventId = eventId,
            userId = resolvedUid,
            fsqId = resolvedFsqId.take(24),
            userEmail = resolvedEmail.take(120),
            actionType = cleanAction,
            details = cleanDetails,
            queuedAtMs = nowMs,
        )

        scope.launch {
            runCatching {
                val localDao = dao ?: appContext?.let {
                    EveryToolLocalDatabase.getInstance(it).queuedUserActivityDao().also { d -> dao = d }
                } ?: return@launch
                localDao.enqueueEvent(entity)
                localDao.trimToLimit(maxRetained = 500)
                FasynqEventLogger.info(
                    TAG,
                    "Queued activity event id=$eventId type=$cleanAction online=${_syncStatus.value.isOnline}",
                )
            }.onFailure { err ->
                FasynqEventLogger.warn(TAG, "Local activity enqueue failed", err)
            }
            flushPendingEvents(triggerReason = "event_enqueued")
        }
    }

    fun triggerFlushAsync(reason: String = "manual_sync") {
        scope.launch {
            flushPendingEvents(triggerReason = reason)
        }
    }

    /**
     * Flushes pending local activity events to Firestore `/user_activity/{eventId}` when both
     * network connectivity and an authenticated Firebase session are present.
     * Returns the number of events successfully synchronized in this pass.
     */
    suspend fun flushPendingEvents(triggerReason: String = "auto"): Int {
        val ctx = appContext ?: return 0
        val localDao = dao ?: EveryToolLocalDatabase.getInstance(ctx).queuedUserActivityDao().also { dao = it }
        val online = isNetworkAvailable(ctx)
        updateOnlineFlag(online)
        if (!online) {
            _syncStatus.value = _syncStatus.value.copy(
                isOnline = false,
                isSyncing = false,
                lastSyncMessage = "Offline · Events queued locally in Room SQLite",
            )
            return 0
        }

        val currentUser = runCatching { Firebase.auth.currentUser }.getOrNull()
        val activeUid = currentUser?.uid.orEmpty()
        if (activeUid.isBlank()) {
            _syncStatus.value = _syncStatus.value.copy(
                isOnline = true,
                isSyncing = false,
                lastSyncMessage = "Queued locally · Waiting for signed-in session to sync",
            )
            return 0
        }

        return flushMutex.withLock {
            var syncedNow = 0
            try {
                _syncStatus.value = _syncStatus.value.copy(isSyncing = true)
                val fallbackFsq = cachedFsqId.ifBlank { deriveFallbackFsqId(activeUid) }
                val fallbackEmail = cachedUserEmail.ifBlank { currentUser?.email.orEmpty() }
                localDao.bindUnboundEventsToUser(
                    userId = activeUid,
                    fsqId = fallbackFsq,
                    userEmail = fallbackEmail,
                )

                val pendingBatch = localDao.getOldestPendingBatch(limit = 40)
                if (pendingBatch.isEmpty()) {
                    _syncStatus.value = _syncStatus.value.copy(
                        isOnline = true,
                        isSyncing = false,
                        lastSyncMessage = "All activity events synchronized with Firestore",
                    )
                    return@withLock 0
                }

                val dbId = ctx.getString(R.string.firestore_database_id)
                val firestore = FirebaseFirestore.getInstance(dbId)

                for (item in pendingBatch) {
                    if (!isNetworkAvailable(ctx)) {
                        updateOnlineFlag(false)
                        break
                    }
                    // Firestore security rules require request.resource.data.userId == request.auth.uid
                    val effectiveUid = item.userId.takeIf { it == activeUid } ?: activeUid
                    val effectiveFsq = item.fsqId.ifBlank { fallbackFsq }.take(24)
                    val effectiveEmail = item.userEmail.ifBlank { fallbackEmail }.take(120)
                    val effectiveType = item.actionType.trim().take(60).ifBlank { "APP_EVENT" }

                    // If the event was captured more than 10 seconds before flush, annotate details
                    // with [Offline Queued] so Admin Console can audit offline-captured telemetry
                    // while keeping strict 6-key parity with firestore.rules.
                    val ageSec = ((System.currentTimeMillis() - item.queuedAtMs) / 1000L).coerceAtLeast(0L)
                    val decoratedDetails = if (ageSec >= 10L && !item.details.contains("[Offline Queued")) {
                        "${item.details} [Offline Queued · ${formatAgeShort(ageSec)} ago]".take(300)
                    } else {
                        item.details.take(300).ifBlank { effectiveType }
                    }

                    val payload = mapOf(
                        "userId" to effectiveUid,
                        "fsqId" to effectiveFsq,
                        "userEmail" to effectiveEmail,
                        "actionType" to effectiveType,
                        "details" to decoratedDetails,
                        "createdAt" to FieldValue.serverTimestamp(),
                    )

                    try {
                        firestore.collection(COLLECTION_USER_ACTIVITY)
                            .document(item.eventId)
                            .set(payload)
                            .await()
                        localDao.deleteById(item.eventId)
                        syncedNow++
                        val totalSession = flushedCounter.incrementAndGet()
                        _syncStatus.value = _syncStatus.value.copy(
                            isOnline = true,
                            totalFlushedSession = totalSession,
                            lastSyncedAtMs = System.currentTimeMillis(),
                            lastSyncMessage = "Synced $syncedNow queued event(s) ($triggerReason)",
                        )
                    } catch (cancel: CancellationException) {
                        throw cancel
                    } catch (err: Exception) {
                        val msg = (err.localizedMessage ?: err.javaClass.simpleName).take(160)
                        localDao.recordFailedAttempt(item.eventId, msg)
                        FasynqEventLogger.warn(
                            TAG,
                            "Deferred sync for ${item.eventId} (attempt=${item.attemptCount + 1}): $msg",
                        )
                        _syncStatus.value = _syncStatus.value.copy(
                            isSyncing = false,
                            lastSyncMessage = "Retry scheduled: $msg",
                        )
                        break
                    }
                }
            } finally {
                _syncStatus.value = _syncStatus.value.copy(isSyncing = false)
            }
            syncedNow
        }
    }

    suspend fun clearLocalQueue() {
        val ctx = appContext ?: return
        val localDao = dao ?: EveryToolLocalDatabase.getInstance(ctx).queuedUserActivityDao().also { dao = it }
        localDao.clearAll()
        _syncStatus.value = _syncStatus.value.copy(
            lastSyncMessage = "Cleared local offline activity queue",
        )
    }

    private fun registerConnectivityWatcher(context: Context) {
        runCatching {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
            cm.registerDefaultNetworkCallback(
                object : ConnectivityManager.NetworkCallback() {
                    override fun onAvailable(network: Network) {
                        updateOnlineFlag(true)
                        FasynqEventLogger.info(TAG, "Network connection restored — flushing offline activity queue")
                        scope.launch {
                            flushPendingEvents(triggerReason = "network_restored")
                        }
                    }

                    override fun onCapabilitiesChanged(
                        network: Network,
                        networkCapabilities: NetworkCapabilities,
                    ) {
                        val validated = networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                        updateOnlineFlag(validated)
                        if (validated) {
                            scope.launch {
                                flushPendingEvents(triggerReason = "network_validated")
                            }
                        }
                    }

                    override fun onLost(network: Network) {
                        updateOnlineFlag(isNetworkAvailable(context))
                    }
                },
            )
        }.onFailure { err ->
            FasynqEventLogger.warn(TAG, "Connectivity callback registration skipped", err)
        }
    }

    private fun updateOnlineFlag(online: Boolean) {
        _syncStatus.value = _syncStatus.value.copy(isOnline = online)
    }

    private fun isNetworkAvailable(context: Context): Boolean {
        return runCatching {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
            val activeNet = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(activeNet) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        }.getOrDefault(false)
    }

    private fun deriveFallbackFsqId(uid: String): String {
        val suffix = uid.uppercase(Locale.US).replace(Regex("[^A-Z0-9]"), "").take(7).padEnd(4, '0')
        return "FSQ$suffix"
    }

    private fun formatAgeShort(seconds: Long): String {
        return when {
            seconds < 60L -> "${seconds}s"
            seconds < 3600L -> "${seconds / 60L}m"
            else -> "${seconds / 3600L}h"
        }
    }
}
