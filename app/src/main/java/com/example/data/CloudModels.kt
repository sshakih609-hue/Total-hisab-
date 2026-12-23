package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfileDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val activeLedgerId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class LedgerDoc(
    @DocumentId val id: String = "",
    val name: String = "",
    val ownerId: String = "",
    val inviteCode: String = "",
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class InviteDoc(
    @DocumentId val id: String = "",
    val inviteCode: String = "",
    val ledgerId: String = "",
    val ledgerName: String = "",
    val ownerId: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class LedgerMemberDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val role: String = "member",
    val inviteCode: String = "",
    @ServerTimestamp val joinedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SharedSlipDoc(
    @DocumentId val id: String = "",
    val dateISO: String = "",
    val timeStr: String = "",
    val market: String = "",
    val session: String = "",
    val s1: Long = 0L,
    val s2: Long = 0L,
    val s3: Long = 0L,
    val total: Long = 0L,
    val map1: Map<String, Any> = emptyMap(),
    val map2: Map<String, Any> = emptyMap(),
    val map3: Map<String, Any> = emptyMap(),
    val rawText: String = "",
    val inTotal: Boolean = true,
    val inLoading: Boolean = true,
    val authorId: String = "",
    val authorName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toSlipRecord(): SlipRecord {
        val m1 = map1.toPositiveIntMap()
        val m2 = map2.toPositiveIntMap()
        val m3 = map3.toPositiveIntMap()
        // Use stable negative Long derived from Firestore doc ID so Compose keys stay unique and don't clash with Room IDs
        val syntheticId = -((id.hashCode().toLong() and 0x7FFFFFFFL) + 1L)
        return SlipRecord(
            id = syntheticId,
            dateISO = dateISO,
            timeStr = timeStr,
            market = market,
            session = session,
            s1 = s1.toInt(),
            s2 = s2.toInt(),
            s3 = s3.toInt(),
            total = total.toInt(),
            map1 = m1,
            map2 = m2,
            map3 = m3,
            rawText = rawText,
            inTotal = inTotal,
            inLoading = inLoading,
            cloudId = id,
            authorId = authorId,
            authorName = authorName,
        )
    }
}

private fun Map<String, Any>.toPositiveIntMap(): Map<String, Int> {
    val out = LinkedHashMap<String, Int>()
    for ((k, v) in this) {
        val n = (v as? Number)?.toInt() ?: 0
        if (n > 0) out[k] = n
    }
    return out
}
