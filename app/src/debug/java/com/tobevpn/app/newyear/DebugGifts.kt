package com.tobevpn.app.newyear

import com.tobevpn.app.data.remote.dto.YearlyRewardDto

/**
 * Sample New Year gifts for the debug time travel (`--ei newyear_gift_n 0..5`),
 * to see how the gift screen lays out each kind of reward. Made-up codes and
 * names: the real ones come from the server and are not kept in this public
 * repository. Only in debug and fastDebug builds: release builds have an
 * empty list (src/release, src/playRelease).
 */
object DebugGifts {
    val all: List<YearlyRewardDto> = listOf(
        Triple("TEST-GIFT-1", "👑 Пример подарка с длинным названием", "+21 день"),
        Triple("TEST-GIFT-2", "🐺 Пример подарка", "+14 дней"),
        Triple("TEST-GIFT-3", "🤝 Пример подарка", "+14 дней"),
        Triple("TEST-GIFT-4", "🔄 Пример подарка", "+10 дней"),
        Triple("TEST-GIFT-5", "🗓️ Пример подарка", "+7 дней"),
        Triple("TEST-GIFT-6", "🎁 Новогодний подарок", "+3 дня"),
    ).map { (code, title, days) ->
        YearlyRewardDto(
            type = "promocode",
            code = code,
            title = title,
            description = "$days к подписке и сброс использованного трафика",
            expiresAt = "2027-01-31T17:00:00Z",
            claimed = false,
        )
    }
}
