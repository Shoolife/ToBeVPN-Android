package com.tobevpn.app.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import java.net.URI
import java.net.URLDecoder
import java.net.URLEncoder

/**
 * Telegram web links (t.me) as Telegram's own deep links (tg://), so a link
 * opens straight in the Telegram app (any client, not only the one Android
 * verified for t.me) instead of a browser page that then asks to open
 * Telegram. As on the desktop (telegramLinks.ts): only the link shapes
 * Telegram documents are mapped, and only the parameters they take are
 * carried over; anything else stays a web link and opens in the browser.
 */
object TelegramDeepLinks {
    private val hosts = setOf("t.me", "telegram.me", "telegram.dog", "www.t.me", "www.telegram.me")
    private val username = Regex("^[A-Za-z][A-Za-z0-9_]{2,63}$")
    private val invite = Regex("^[A-Za-z0-9_-]{8,128}$")
    private val number = Regex("^\\d{1,20}$")

    /** First path parts that are t.me pages, not usernames. */
    private val reserved = setOf(
        "addemoji", "addlist", "addstickers", "addtheme", "auth", "bg", "boost", "c", "confirmphone",
        "contact", "giftcode", "invoice", "iv", "joinchat", "login", "m", "proxy", "s", "setlanguage",
        "share", "socks", "msg", "msg_url",
    )

    /** Parameters of a username link that Telegram's resolve link takes. */
    private val resolveParams = listOf(
        "start", "startapp", "startgroup", "startchannel", "admin", "text", "comment", "thread", "single",
    )
    private val flagParams = setOf("single")

    private fun enc(value: String) = URLEncoder.encode(value, "UTF-8").replace("+", "%20")

    private fun query(pairs: List<Pair<String, String?>>) =
        pairs.joinToString("&") { (key, value) -> if (value == null) key else "$key=${enc(value)}" }

    /** Query parameters in order; a key without "=" has an empty value. */
    private fun params(raw: String?): Map<String, String> {
        if (raw.isNullOrEmpty()) return emptyMap()
        val out = LinkedHashMap<String, String>()
        for (part in raw.split('&')) {
            if (part.isEmpty()) continue
            val key = URLDecoder.decode(part.substringBefore('='), "UTF-8")
            val value = if ('=' in part) URLDecoder.decode(part.substringAfter('='), "UTF-8") else ""
            if (key !in out) out[key] = value
        }
        return out
    }

    /** The tg:// deep link for a Telegram web link, or null when it is not one. */
    fun deepLink(value: String): String? {
        val uri = runCatching { URI(value.trim()) }.getOrNull() ?: return null
        val scheme = uri.scheme?.lowercase()
        if ((scheme != "https" && scheme != "http") ||
            uri.host?.lowercase() !in hosts ||
            uri.rawUserInfo != null ||
            uri.port != -1
        ) {
            return null
        }
        val parts = runCatching {
            // Only %XX is decoded in a path: "+" stays (t.me/+HASH is an invite).
            uri.rawPath.orEmpty().split('/').filter { it.isNotEmpty() }
                .map { URLDecoder.decode(it.replace("+", "%2B"), "UTF-8") }
        }.getOrNull() ?: return null
        val params = runCatching { params(uri.rawQuery) }.getOrNull() ?: return null
        val first = parts.getOrNull(0) ?: return null
        val second = parts.getOrNull(1)
        val third = parts.getOrNull(2)

        // t.me/+HASH and t.me/joinchat/HASH: an invite link.
        if (parts.size == 1 && first.startsWith("+") && invite.matches(first.drop(1))) {
            return "tg://join?" + query(listOf("invite" to first.drop(1)))
        }
        if (first == "joinchat" && parts.size == 2 && second != null && invite.matches(second)) {
            return "tg://join?" + query(listOf("invite" to second))
        }
        // t.me/share/url?url=…&text=…: the share sheet.
        if (first == "share" && (parts.size == 1 || (parts.size == 2 && second == "url"))) {
            val shared = params["url"]?.takeIf { it.isNotEmpty() } ?: return null
            val pairs = mutableListOf<Pair<String, String?>>("url" to shared)
            params["text"]?.takeIf { it.isNotEmpty() }?.let { pairs += "text" to it }
            return "tg://msg_url?" + query(pairs)
        }
        // t.me/c/CHANNEL/POST: a post of a private channel.
        if (first == "c" && parts.size == 3 && second != null && third != null &&
            number.matches(second) && number.matches(third)
        ) {
            return "tg://privatepost?" + query(listOf("channel" to second, "post" to third))
        }
        // t.me/s/USERNAME: the web preview of a channel; the channel itself.
        if (first == "s" && parts.size == 2 && second != null && username.matches(second)) {
            return "tg://resolve?" + query(listOf("domain" to second))
        }
        if (first.lowercase() in reserved || !username.matches(first) || parts.size > 2) return null

        val pairs = mutableListOf<Pair<String, String?>>("domain" to first)
        if (parts.size == 2 && second != null) {
            // t.me/USERNAME/123 is a post; t.me/USERNAME/app a bot's named Mini App.
            when {
                number.matches(second) -> pairs += "post" to second
                username.matches(second) -> pairs += "appname" to second
                else -> return null
            }
        }
        for (key in resolveParams) {
            val parameter = params[key] ?: continue
            if (key in flagParams && parameter.isEmpty()) pairs += key to null
            else if (parameter.isNotEmpty()) pairs += key to parameter
        }
        if ("direct" in params) pairs += "direct" to null
        return "tg://resolve?" + query(pairs)
    }

    /**
     * Opens a link outside the app: a Telegram web link through its tg://
     * deep link, falling back to the web link (a browser) when no Telegram
     * client takes it; anything else as it is. False when nothing opened it.
     */
    fun open(context: Context, url: String): Boolean {
        fun start(target: String): Boolean = try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(target)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: SecurityException) {
            false
        }
        val deep = deepLink(url)
        return (deep != null && start(deep)) || start(url)
    }
}
