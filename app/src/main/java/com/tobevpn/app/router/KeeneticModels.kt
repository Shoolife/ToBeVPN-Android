package com.tobevpn.app.router

/**
 * Keenetic models whole-home VPN is being prepared for: the routers that run
 * Xray from Entware, after XKeen's list (github.com/jameszeroX/XKeen, wiki
 * Routers-Info). Netcraze is Keenetic's Russian name: NC-1012 is KN-1012.
 * The model is the number on the router's label ("Модель KN-1610"); the
 * name in its login answer is not enough, since one name ("Extra") covers
 * models in and out of the list, and the owner can rename the router.
 */
object KeeneticModels {

    enum class Arch {
        /** Fast enough for a home connection; the models to test first. */
        AARCH64,

        /** Budget models: VPN works, at a lower speed. */
        MIPSEL,

        /** Budget models: VPN works, at a lower speed. */
        MIPS,
    }

    private val supported: Map<String, Arch> = buildMap {
        listOf("4210", "2710", "1811", "1812", "1012", "1013", "3811", "3812", "2312", "4110")
            .forEach { put(it, Arch.AARCH64) }
        listOf(
            "1010", "1011", "1810", "1910", "1912", "1913", "2610", "2310", "2311",
            "3810", "2910", "2012", "2113", "3611", "1212", "1711", "1713",
        ).forEach { put(it, Arch.MIPSEL) }
        listOf("2510", "2410", "2010", "2112", "2110", "3610")
            .forEach { put(it, Arch.MIPS) }
    }

    /**
     * The model number from what the owner typed: "KN-1610", "nc 1012",
     * "1810" all give the four digits; null when it is not a Keenetic or
     * Netcraze model number.
     */
    fun parse(input: String): String? {
        val text = input.trim().uppercase()
        val match = MODEL.matchEntire(text) ?: return null
        return match.groupValues[1]
    }

    /**
     * The model as the owner wrote it on screen: "NC-1012" for a Netcraze
     * label, "KN-1012" otherwise; null when it is not a model number.
     */
    fun label(input: String): String? {
        val number = parse(input) ?: return null
        val prefix = if (input.trim().uppercase().startsWith("NC")) "NC" else "KN"
        return "$prefix-$number"
    }

    /** The list's processor family for a model number, or null when the model is not in the list. */
    fun archOf(number: String): Arch? = supported[number]

    /** How many models are in the list. */
    val count: Int get() = supported.size

    private val MODEL = Regex("""(?:(?:KN|NC)\s*-?\s*)?(\d{4})""")
}
