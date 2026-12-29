package xyz.siwane.shizucorefetch.auth

import xyz.siwane.shizucorefetch.BuildConfig

import android.net.Uri
import java.net.URLEncoder

/**
 * إعدادات مصادقة GitHub الحقيقية عبر OAuth App الكلاسيكي.
 * هذا النظام يسمح للتطبيق بالحصول على صلاحية public_repo الشاملة،
 * مما يتيح للمستخدمين نشر التعليقات على أي مستودع في المتجر دون قيود.
 */
object GitHubAuth {

    // ⚠️ تنبيه: ضع هنا الـ Client ID الخاص بتطبيق الـ (OAuth App) وليس الـ (GitHub App)
    val CLIENT_ID = BuildConfig.OAUTH_CLIENT_ID 
    const val REDIRECT_URI = "shizufetch://callback"

    // الصلاحيات المطلوبة: قراءة بيانات المستخدم + التعامل مع الـ Issues/التعليقات + الريبوهات العامة
    const val SCOPE = "read:user user:email public_repo"

    const val AUTHORIZE_URL = "https://github.com/login/oauth/authorize"
    const val TOKEN_URL = "https://github.com/login/oauth/access_token"

    // مسار الوركر الكلاسيكي OAuth المخصص للتبادل الآمن
    val BACKEND_TOKEN_EXCHANGE_URL = "${BuildConfig.AUTH_WORKER_URL}/api/auth/oauth"

    // مسار تبادل التوكن مع Firebase
    val FIREBASE_TOKEN_EXCHANGE_URL = "${BuildConfig.AUTH_WORKER_URL}/api/auth/firebase-token"

    fun generateState(): String {
        val allowedChars = ('A'..'Z') + ('a'..'z') + ('0'..'9')
        val random = java.security.SecureRandom()
        return (1..32).map { allowedChars[random.nextInt(allowedChars.size)] }.joinToString("")
    }

    fun buildAuthorizeUrl(state: String): String {
        val enc = { s: String -> URLEncoder.encode(s, "UTF-8") }
        return buildString {
            append(AUTHORIZE_URL)
            append("?client_id=").append(enc(CLIENT_ID))
            append("&redirect_uri=").append(enc(REDIRECT_URI))
            append("&scope=").append(enc(SCOPE))
            append("&state=").append(enc(state))
            append("&allow_signup=true")
        }
    }

    fun isRedirect(url: String): Boolean {
        val uri = Uri.parse(url)
        return uri.scheme == "shizufetch" && uri.encodedAuthority == "callback" && uri.path.isNullOrEmpty() && uri.fragment == null
    }

    fun extractParam(url: String, name: String): String? {
        return Uri.parse(url).getQueryParameter(name)
    }
}
