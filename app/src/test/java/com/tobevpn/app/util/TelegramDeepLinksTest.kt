package com.tobevpn.app.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** The same cases as the desktop's scripts/telegram-links.test.mjs. */
class TelegramDeepLinksTest {
    private fun d(url: String) = TelegramDeepLinks.deepLink(url)

    @Test
    fun `a username opens its chat with the parameters Telegram takes`() {
        assertEquals("tg://resolve?domain=meow_meow_vpn", d("https://t.me/meow_meow_vpn"))
        assertEquals("tg://resolve?domain=meow_meow_vpn&direct", d("https://t.me/meow_meow_vpn?direct"))
        assertEquals("tg://resolve?domain=meow_meow_vpn_bot&start=ref_123", d("https://t.me/meow_meow_vpn_bot?start=ref_123"))
        assertEquals("tg://resolve?domain=SomeBot&startapp=x%20y", d("http://telegram.me/SomeBot?startapp=x%20y"))
        assertEquals("tg://resolve?domain=meow_meow_vpn", d("https://t.me/meow_meow_vpn?utm=1"))
    }

    @Test
    fun `posts, Mini Apps, invites, shares and private posts`() {
        assertEquals("tg://resolve?domain=meow_meow_vpn&post=42", d("https://t.me/meow_meow_vpn/42"))
        assertEquals("tg://resolve?domain=SomeBot&appname=shop&startapp=a", d("https://t.me/SomeBot/shop?startapp=a"))
        assertEquals("tg://join?invite=AbCdEf123456", d("https://t.me/+AbCdEf123456"))
        assertEquals("tg://join?invite=AbCdEf123456", d("https://t.me/joinchat/AbCdEf123456"))
        assertEquals("tg://msg_url?url=https%3A%2F%2Fexample.com&text=hi%20there", d("https://t.me/share/url?url=https%3A%2F%2Fexample.com&text=hi%20there"))
        assertEquals("tg://privatepost?channel=123&post=45", d("https://t.me/c/123/45"))
        assertEquals("tg://resolve?domain=meow_meow_vpn", d("https://t.me/s/meow_meow_vpn"))
    }

    @Test
    fun `other links stay web links`() {
        assertNull(d("https://example.com/meow"))
        assertNull(d("https://t.me/login/123"))
        assertNull(d("https://t.me:8443/meow_meow_vpn"))
        assertNull(d("mailto:a@b.c"))
        assertNull(d("https://t.me/a/b/c"))
    }
}
