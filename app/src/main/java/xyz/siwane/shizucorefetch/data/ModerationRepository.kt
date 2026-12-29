package xyz.siwane.shizucorefetch.data

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/** معلومات حظر مستخدم أو تطبيق: نهائي (expiresAt == null) أو مؤقت (expiresAt محدد) */
data class BanInfo(
    val bannedAt: Timestamp? = null,
    val bannedBy: String = "",
    val reason: String = "",
    val expiresAt: Timestamp? = null
) {
    /** true إذا كان الحظر لا يزال ساري المفعول الآن (نهائي، أو مؤقت وماتجاوزش مدته بعد) */
    val isActive: Boolean
        get() {
            val exp = expiresAt ?: return true
            return exp.toDate().time > System.currentTimeMillis()
        }
}

/**
 * نظام الحظر الحقيقي (مستخدمين وتطبيقات) عبر Firestore. القراءة مفتوحة للجميع
 * (كل عميل خاصو يتحقق من حالة الحظر بنفسه)، والكتابة محصورة على الأدمن
 * (uid == 'gh_elhizazi1') عبر Security Rules — نفس نمط المصادقة المستعمل
 * أصلاً فـ RatingsRepository (Firebase Custom Token مبني على GitHub OAuth).
 *
 * بنية المجموعات:
 *  banned_users/{login}      -> { bannedAt, bannedBy, reason, expiresAt? }
 *  banned_apps/{owner_repo}  -> { bannedAt, bannedBy, reason, expiresAt? }
 */
class ModerationRepository(private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()) {

    private fun toBanInfo(snapshot: DocumentSnapshot): BanInfo? {
        if (!snapshot.exists()) return null
        return BanInfo(
            bannedAt = snapshot.getTimestamp("bannedAt"),
            bannedBy = snapshot.getString("bannedBy") ?: "",
            reason = snapshot.getString("reason") ?: "",
            expiresAt = snapshot.getTimestamp("expiresAt")
        )
    }

    private fun expiryFromDurationDays(durationDays: Int?): Timestamp? {
        if (durationDays == null || durationDays <= 0) return null
        val nowSeconds = Timestamp.now().seconds
        return Timestamp(nowSeconds + durationDays.toLong() * 86400L, 0)
    }

    /** يستمع لحظر مستخدم معين حظياً (Snapshot Listener) — null يعني غير محظور */
    fun observeUserBan(login: String): Flow<BanInfo?> = callbackFlow {
        val ref = firestore.collection("banned_users").document(login.lowercase())
        val registration = ref.addSnapshotListener { snapshot, error ->
            if (error != null || snapshot == null) {
                trySend(null)
                return@addSnapshotListener
            }
            trySend(toBanInfo(snapshot))
        }
        awaitClose { registration.remove() }
    }

    /** فحص لحظي (نقطي) لحظر مستخدم، مستعمل قبل نشر تعليق */
    suspend fun getUserBan(login: String): BanInfo? {
        if (login.isBlank()) return null
        val doc = firestore.collection("banned_users").document(login.lowercase()).get().await()
        return toBanInfo(doc)
    }

    /** يستمع لكل التطبيقات المحظورة حالياً (نشيطة فقط — الحظر المؤقت المنتهي ما كيبانش) */
    fun observeBannedApps(): Flow<Set<String>> = callbackFlow {
        val ref = firestore.collection("banned_apps")
        val registration = ref.addSnapshotListener { snapshot, error ->
            if (error != null || snapshot == null) {
                trySend(emptySet())
                return@addSnapshotListener
            }
            val now = System.currentTimeMillis()
            val active = snapshot.documents.filter { doc ->
                val expiresAt = doc.getTimestamp("expiresAt")
                expiresAt == null || expiresAt.toDate().time > now
            }.map { AppBanKeys.listingId(it.id,it.getString("appId")) }.toSet()
            trySend(active)
        }
        awaitClose { registration.remove() }
    }

    /** يستمع لكل المستخدمين المحظورين حالياً (نشيطة فقط) — مستعمل فلوحة الأدمن لعرض شارة "محظور" */
    fun observeBannedUsers(): Flow<Set<String>> = callbackFlow {
        val ref = firestore.collection("banned_users")
        val registration = ref.addSnapshotListener { snapshot, error ->
            if (error != null || snapshot == null) {
                trySend(emptySet())
                return@addSnapshotListener
            }
            val now = System.currentTimeMillis()
            val active = snapshot.documents.filter { doc ->
                val expiresAt = doc.getTimestamp("expiresAt")
                expiresAt == null || expiresAt.toDate().time > now
            }.map { it.id }.toSet()
            trySend(active)
        }
        awaitClose { registration.remove() }
    }

    suspend fun getAppBan(appId: String): BanInfo? {
        if (appId.isBlank()) return null
        val doc = firestore.collection("banned_apps").document(AppBanKeys.document(appId)).get().await()
        return toBanInfo(doc)
    }

    suspend fun banUser(login: String, adminLogin: String, reason: String, durationDays: Int?) {
        require(login.isNotBlank()) { "login فارغ" }
        val data = mutableMapOf<String, Any>(
            "bannedAt" to Timestamp.now(),
            "bannedBy" to adminLogin,
            "reason" to reason
        )
        expiryFromDurationDays(durationDays)?.let { data["expiresAt"] = it }
        firestore.collection("banned_users").document(login.lowercase()).set(data).await()
    }

    suspend fun unbanUser(login: String) {
        if (login.isBlank()) return
        firestore.collection("banned_users").document(login.lowercase()).delete().await()
    }

    suspend fun banApp(appId: String, adminLogin: String, reason: String, durationDays: Int?, name: String = "", packageName: String = "") {
        require(appId.isNotBlank()) { "appId فارغ" }
        val data = mutableMapOf<String, Any>(
            "appId" to AppBanKeys.normalize(appId),
            "appName" to name.take(120),
            "packageName" to packageName.take(200),
            "bannedAt" to Timestamp.now(),
            "bannedBy" to adminLogin,
            "reason" to reason
        )
        expiryFromDurationDays(durationDays)?.let { data["expiresAt"] = it }
        firestore.collection("banned_apps").document(AppBanKeys.document(appId)).set(data).await()
    }

    suspend fun unbanApp(appId: String) {
        if (appId.isBlank()) return
        firestore.collection("banned_apps").document(AppBanKeys.document(appId)).delete().await()
    }
}
