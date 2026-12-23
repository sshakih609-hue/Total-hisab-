package com.example.data

import android.content.Context
import com.example.R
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
import java.security.SecureRandom
import java.util.UUID

class SharedLedgerRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id),
        ),
    )

    private val random = SecureRandom()

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        }
        return uid
    }

    private fun sanitizeName(raw: String, fallback: String = "Friend"): String {
        val trimmed = raw.trim().take(50)
        return if (trimmed.isEmpty()) fallback else trimmed
    }

    private fun generateInviteCode(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return buildString(6) {
            repeat(6) {
                append(alphabet[random.nextInt(alphabet.length)])
            }
        }
    }

    private fun generateSafeDocId(prefix: String): String =
        "${prefix}_${UUID.randomUUID().toString().replace("-", "").take(16)}"

    suspend fun ensureUserProfile(displayName: String): Result<UserProfileDoc> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val cleanName = sanitizeName(displayName, "User")
            val docRef = db.collection("users").document(uid)
            path = docRef.path
            val snap = docRef.get().await()
            if (snap.exists()) {
                val existing = snap.toObject(UserProfileDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                Result.success(existing ?: UserProfileDoc(id = uid, userId = uid, displayName = cleanName))
            } else {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to cleanName,
                    "activeLedgerId" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload).await()
                Result.success(UserProfileDoc(id = uid, userId = uid, displayName = cleanName))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun setActiveLedgerId(ledgerId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val safeId = ledgerId.trim().take(128)
            val docRef = db.collection("users").document(uid)
            path = docRef.path
            docRef.update(
                mapOf(
                    "activeLedgerId" to safeId,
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

    fun observeUserLedgers(userId: String): Flow<List<LedgerDoc>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "ledgers"
        emitAll(
            db.collection(path)
                .whereArrayContains("memberUids", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(LedgerDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt ?: it.createdAt }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                },
        )
    }

    fun observeLedgerMembers(ledgerId: String, isOwner: Boolean): Flow<List<LedgerMemberDoc>> = flow {
        if (ledgerId.isBlank() || !isOwner) {
            emit(emptyList())
            return@flow
        }
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "ledgers/$ledgerId/members"
        emitAll(
            db.collection("ledgers").document(ledgerId).collection("members")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(LedgerMemberDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareBy<LedgerMemberDoc> { if (it.role == "owner") 0 else 1 }.thenBy { it.displayName })
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                },
        )
    }

    fun observeLedgerSlips(ledgerId: String, isOwner: Boolean): Flow<List<SlipRecord>> = flow {
        if (ledgerId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "ledgers/$ledgerId/slips"
        val baseRef = db.collection("ledgers").document(ledgerId).collection("slips")
        val query = if (isOwner) baseRef else baseRef.whereEqualTo("authorId", uid)
        emitAll(
            query
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(SharedSlipDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt }
                        .map { it.toSlipRecord() }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                },
        )
    }

    suspend fun createLedger(rawName: String, ownerName: String): Result<LedgerDoc> {
        var path = "ledgers"
        return try {
            val uid = requireUserId()
            val cleanName = rawName.trim().take(60)
            require(cleanName.isNotEmpty()) { "Group name cannot be empty" }
            val cleanOwnerName = sanitizeName(ownerName, "Owner")
            val ledgerId = generateSafeDocId("grp")
            val inviteCode = generateInviteCode()
            path = "ledgers/$ledgerId"

            val ledgerRef = db.collection("ledgers").document(ledgerId)
            val inviteRef = db.collection("invites").document(inviteCode)
            val memberRef = ledgerRef.collection("members").document(uid)

            val batch = db.batch()
            batch.set(
                ledgerRef,
                mapOf(
                    "name" to cleanName,
                    "ownerId" to uid,
                    "inviteCode" to inviteCode,
                    "memberUids" to listOf(uid),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.set(
                inviteRef,
                mapOf(
                    "inviteCode" to inviteCode,
                    "ledgerId" to ledgerId,
                    "ledgerName" to cleanName,
                    "ownerId" to uid,
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.set(
                memberRef,
                mapOf(
                    "userId" to uid,
                    "displayName" to cleanOwnerName,
                    "role" to "owner",
                    "inviteCode" to inviteCode,
                    "joinedAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.commit().await()
            Result.success(
                LedgerDoc(
                    id = ledgerId,
                    name = cleanName,
                    ownerId = uid,
                    inviteCode = inviteCode,
                    memberUids = listOf(uid),
                ),
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinLedgerByCode(rawCode: String, displayName: String): Result<String> {
        var path = "invites"
        return try {
            val uid = requireUserId()
            val code = rawCode.trim().uppercase().filter { it.isLetterOrDigit() }
            require(code.length in 6..10) { "Enter a valid 6-character invite code" }
            val cleanName = sanitizeName(displayName, "Friend")

            val inviteRef = db.collection("invites").document(code)
            path = inviteRef.path
            val inviteSnap = inviteRef.get().await()
            if (!inviteSnap.exists()) {
                return Result.failure(IllegalArgumentException("Invalid invite code"))
            }
            val invite = inviteSnap.toObject(InviteDoc::class.java)
                ?: return Result.failure(IllegalArgumentException("Invalid invite code"))
            if (!invite.active) {
                return Result.failure(IllegalStateException("This invite code is inactive"))
            }
            val ledgerId = invite.ledgerId
            require(ledgerId.isNotBlank()) { "Invite target missing" }

            val ledgerRef = db.collection("ledgers").document(ledgerId)
            val memberRef = ledgerRef.collection("members").document(uid)
            path = ledgerRef.path

            val batch = db.batch()
            batch.set(
                memberRef,
                mapOf(
                    "userId" to uid,
                    "displayName" to cleanName,
                    "role" to "member",
                    "inviteCode" to code,
                    "joinedAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.update(
                ledgerRef,
                mapOf(
                    "memberUids" to FieldValue.arrayUnion(uid),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.commit().await()
            Result.success(ledgerId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun leaveLedger(ledgerId: String): Result<Unit> {
        val path = "ledgers/$ledgerId"
        return try {
            val uid = requireUserId()
            val ledgerRef = db.collection("ledgers").document(ledgerId)
            val memberRef = ledgerRef.collection("members").document(uid)
            val batch = db.batch()
            batch.update(
                ledgerRef,
                mapOf(
                    "memberUids" to FieldValue.arrayRemove(uid),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.delete(memberRef)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun removeMember(ledgerId: String, memberUid: String): Result<Unit> {
        val path = "ledgers/$ledgerId/members/$memberUid"
        return try {
            val uid = requireUserId()
            require(memberUid.isNotBlank() && memberUid != uid) { "Cannot remove self here" }
            val ledgerRef = db.collection("ledgers").document(ledgerId)
            val memberRef = ledgerRef.collection("members").document(memberUid)
            val batch = db.batch()
            batch.update(
                ledgerRef,
                mapOf(
                    "memberUids" to FieldValue.arrayRemove(memberUid),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.delete(memberRef)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun postSlip(
        ledgerId: String,
        dateISO: String,
        timeStr: String,
        market: String,
        session: String,
        parsed: ParsedResult,
        rawText: String,
        authorName: String,
    ): Result<Unit> {
        var path = "ledgers/$ledgerId/slips"
        return try {
            val uid = requireUserId()
            require(ledgerId.isNotBlank()) { "Ledger ID required" }
            val slipId = generateSafeDocId("slp")
            val docRef = db.collection("ledgers").document(ledgerId).collection("slips").document(slipId)
            path = docRef.path

            val payload = mapOf(
                "dateISO" to dateISO.take(10),
                "timeStr" to timeStr.take(10),
                "market" to market.take(40),
                "session" to session.take(30),
                "s1" to parsed.s1.toLong(),
                "s2" to parsed.s2.toLong(),
                "s3" to parsed.s3.toLong(),
                "total" to parsed.total.toLong(),
                "map1" to parsed.map1.mapValues { it.value.toLong() },
                "map2" to parsed.map2.mapValues { it.value.toLong() },
                "map3" to parsed.map3.mapValues { it.value.toLong() },
                "rawText" to rawText.take(10000),
                "inTotal" to true,
                "inLoading" to true,
                "authorId" to uid,
                "authorName" to sanitizeName(authorName, "Friend"),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateSlipToggles(
        ledgerId: String,
        cloudSlipId: String,
        inTotal: Boolean,
        inLoading: Boolean,
    ): Result<Unit> {
        val path = "ledgers/$ledgerId/slips/$cloudSlipId"
        return try {
            requireUserId()
            require(cloudSlipId.isNotBlank()) { "Cloud slip ID blank" }
            db.collection("ledgers").document(ledgerId)
                .collection("slips").document(cloudSlipId)
                .update(
                    mapOf(
                        "inTotal" to inTotal,
                        "inLoading" to inLoading,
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

    suspend fun setToggleForSlips(
        ledgerId: String,
        slips: List<SlipRecord>,
        inTotalValue: Boolean? = null,
        inLoadingValue: Boolean? = null,
    ): Result<Unit> {
        val path = "ledgers/$ledgerId/slips"
        return try {
            requireUserId()
            val batch = db.batch()
            slips.filter { it.cloudId.isNotBlank() }.take(400).forEach { slip ->
                val ref = db.collection("ledgers").document(ledgerId).collection("slips").document(slip.cloudId)
                val map = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
                if (inTotalValue != null) map["inTotal"] = inTotalValue
                if (inLoadingValue != null) map["inLoading"] = inLoadingValue
                batch.update(ref, map)
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteSlip(ledgerId: String, cloudSlipId: String): Result<Unit> {
        val path = "ledgers/$ledgerId/slips/$cloudSlipId"
        return try {
            requireUserId()
            require(cloudSlipId.isNotBlank()) { "Cloud slip ID blank" }
            db.collection("ledgers").document(ledgerId)
                .collection("slips").document(cloudSlipId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteSlipsBatch(ledgerId: String, cloudSlipIds: List<String>): Result<Unit> {
        val path = "ledgers/$ledgerId/slips"
        return try {
            requireUserId()
            val clean = cloudSlipIds.filter { it.isNotBlank() }.take(400)
            if (clean.isEmpty()) return Result.success(Unit)
            val batch = db.batch()
            clean.forEach { id ->
                batch.delete(db.collection("ledgers").document(ledgerId).collection("slips").document(id))
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
