package com.tobevpn.app.newyear

import android.content.Context
import android.content.SharedPreferences
import com.tobevpn.app.BuildConfig
import java.util.Calendar
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * The New Year decor, as on the desktop app (src/session/season.ts): whether
 * it is on, which parts, what the power button wears, and the offer made on
 * 1 December. Everything seasonal asks only this object.
 *   on = inside 1 December – 14 January (the phone's date) AND the user
 *        turned it on (the offer, or the switch in Settings).
 * Debug builds behave as if it were already December, to try it any day.
 */
object NewYear {
    /** Each part of the decor, on or off on its own (all on by default). */
    enum class Part(val key: String) {
        SNOW("snow"), LOGO("logo"), OUTFIT("outfit"), FROST("frost"), COUNTDOWN("countdown"), SPLASH("splash"),
        SCENES("scenes"),
        // The secrets: their switches show only once each is found, so the
        // settings give none of them away.
        FIREWORKS("fireworks"), SNOWBALLS("snowballs"), YEAR_FLIP("year_flip"), ABOUT_HAT("about_hat"),
        ACHIEVEMENTS("achievements_shown"),
    }
    enum class Wear(val key: String) { SCARF("scarf"), HAT("hat"), FURHAT("furhat") }

    data class State(
        val enabled: Boolean = false,
        val active: Boolean = false,
        val snow: Boolean = true,
        val logo: Boolean = true,
        val outfit: Boolean = true,
        val frost: Boolean = true,
        val countdown: Boolean = true,
        val splash: Boolean = true,
        /** The moments on the power button (on: the moon; off: the snow globe). */
        val scenes: Boolean = true,
        val fireworks: Boolean = true,
        val snowballs: Boolean = true,
        val yearFlip: Boolean = true,
        val aboutHat: Boolean = true,
        /** The achievements' badge and cards (they are still earned, quietly). */
        val achievementsShown: Boolean = true,
        /** The title's fireworks have been seen (their switch shows). */
        val fireworksFound: Boolean = false,
        val wear: Wear = Wear.FURHAT,
    )

    private const val PREFS = "newyear"
    private const val KEY_DECOR = "decor"
    private const val KEY_WEAR = "wear"
    private const val KEY_OFFER = "offer_year"
    private const val KEY_ACH_THIEF = "achievement_thief"
    private const val KEY_ACH_THIEF_AT = "achievement_thief_at"
    private const val KEY_ACH_SANTA = "achievement_santa"
    private const val KEY_ACH_SANTA_AT = "achievement_santa_at"
    private const val KEY_ACH_HAT = "achievement_hat"
    private const val KEY_ACH_HAT_AT = "achievement_hat_at"
    private const val KEY_ACH_SPEED = "achievement_speed"
    private const val KEY_ACH_SPEED_AT = "achievement_speed_at"
    private const val KEY_ACH_YEAR = "achievement_year"
    private const val KEY_ACH_SNOWBALL = "achievement_snowball"
    private const val KEY_ACH_SNOWBALL_AT = "achievement_snowball_at"
    private const val KEY_WREATH = "avatar_wreath"
    private const val KEY_ACH_MIRACLE = "achievement_miracle"
    private const val KEY_ACH_SALUTE = "achievement_salute"
    private const val KEY_ACH_SALUTE_AT = "achievement_salute_at"
    private const val KEY_ACH_SWEEP = "achievement_sweep"
    private const val KEY_FOUND_FIREWORKS = "found_fireworks"
    private const val KEY_ACH_SWEEP_AT = "achievement_sweep_at"
    private const val KEY_ACH_MIRACLE_AT = "achievement_miracle_at"
    private const val KEY_ACH_YEAR_AT = "achievement_year_at"
    /** Where older builds kept the drifts between launches (now removed). */
    private const val KEY_DRIFTS = "drifts"
    private const val WINDOW_END_DAY_IN_JANUARY = 14

    private var prefs: SharedPreferences? = null
    private var appContext: Context? = null
    private val _state = MutableStateFlow(State())

    /** Whether the frost shows now, as Compose state (read while drawing). */
    val decorOn = androidx.compose.runtime.mutableStateOf(false)
    val state: StateFlow<State> = _state.asStateFlow()

    /** Bumped to play the startup splash again (the New Year turned on). */
    private val _replaySplash = MutableStateFlow(0)
    val replaySplash: StateFlow<Int> = _replaySplash.asStateFlow()

    /** Bumped when the decor is turned on from off: the snow starts afresh. */
    private val _freshSnow = MutableStateFlow(0)
    val freshSnow: StateFlow<Int> = _freshSnow.asStateFlow()

    fun init(context: Context) {
        if (prefs != null) return
        appContext = context.applicationContext
        prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        savedOffset = prefs?.getLong(KEY_OFFSET, 0L) ?: 0L
        refreshAchievements()
        _avatarWreath.value = prefs?.getString(KEY_WREATH, null)
        // Snow is no longer kept between launches, and blowing at the phone
        // is gone: drop what older builds saved for them.
        prefs?.edit()?.remove(KEY_DRIFTS)?.remove("breath")?.apply()
        refresh()
    }

    // ---- The time, from the server, not the phone's clock: moving the clock
    // must not change the countdown, the holidays or the offer. Each answer
    // from the app's server carries its time (the Date header); it is tied
    // to the monotonic clock (time since boot, which no clock change
    // touches). Until the first answer after a restart, the last known
    // difference from the phone's clock; never synced, the phone's clock.
    private const val KEY_OFFSET = "server_offset"
    @Volatile private var anchorServer = 0L
    @Volatile private var anchorElapsed = 0L
    @Volatile private var savedOffset = 0L

    /** The server's time now (ms), as best known (in a debug time travel, the travelled one). */
    fun nowMillis(): Long {
        travelTo?.let { return it + (android.os.SystemClock.elapsedRealtime() - travelAt) }
        return if (anchorElapsed != 0L) anchorServer + (android.os.SystemClock.elapsedRealtime() - anchorElapsed)
        else System.currentTimeMillis() + savedOffset
    }

    // ---- Debug and fastDebug builds only: a time travel, to see the holidays
    // as users will (e.g. the last seconds of 31 December and the midnight).
    // The clock runs on from the moment given; the "as if December" preview
    // is off meanwhile, so everything goes by the real rules and dates.
    @Volatile private var travelTo: Long? = null
    @Volatile private var travelAt = 0L
    /** With a time travel: one of the server's six gifts (0–5, ALEX's table), activated without the server; -1 none. */
    @Volatile var debugGift = -1
        private set
    val debugFakeReward get() = debugGift >= 0

    fun debugTimeTravel(toMillis: Long?, gift: Int) {
        if (!BuildConfig.DEBUG && BuildConfig.BUILD_TYPE != "fastDebug") return
        travelTo = toMillis
        travelAt = android.os.SystemClock.elapsedRealtime()
        debugGift = gift
        refresh()
    }

    fun nowCalendar(): Calendar = Calendar.getInstance().apply { timeInMillis = nowMillis() }

    /** An answer from the app's server said it is `serverMillis` (its Date header). */
    fun learnServerTime(serverMillis: Long) {
        if (serverMillis <= 0L) return
        anchorServer = serverMillis
        anchorElapsed = android.os.SystemClock.elapsedRealtime()
        val offset = serverMillis - System.currentTimeMillis()
        if (kotlin.math.abs(offset - savedOffset) > 5_000L) {
            val far = kotlin.math.abs(offset - savedOffset) > 60_000L
            savedOffset = offset
            prefs?.edit()?.putLong(KEY_OFFSET, offset)?.apply()
            // The phone's clock was well off: whether it is the holidays
            // may now read differently.
            if (far) android.os.Handler(android.os.Looper.getMainLooper()).post { refresh() }
        }
    }

    /** Debug and fastDebug (smoothness checks) builds: as if December already. */
    internal val preview get() = (BuildConfig.DEBUG || BuildConfig.BUILD_TYPE == "fastDebug") && travelTo == null

    fun inWindow(now: Calendar = nowCalendar()): Boolean {
        if (preview) return true
        val month = now.get(Calendar.MONTH)
        return month == Calendar.DECEMBER ||
            (month == Calendar.JANUARY && now.get(Calendar.DAY_OF_MONTH) <= WINDOW_END_DAY_IN_JANUARY)
    }

    /** The year's summary («Ваш 2026 с ToBeVPN»): 1–14 January, for the year
     *  just gone (debug builds: any day, for the current year). */
    fun summaryShown(now: Calendar = nowCalendar()): Boolean =
        preview || (now.get(Calendar.MONTH) == Calendar.JANUARY &&
            now.get(Calendar.DAY_OF_MONTH) <= WINDOW_END_DAY_IN_JANUARY)

    fun summaryYear(now: Calendar = nowCalendar()): Int =
        if (now.get(Calendar.MONTH) == Calendar.JANUARY) now.get(Calendar.YEAR) - 1 else now.get(Calendar.YEAR)

    /** The countdown (to Santa's workshop) gives its place to the summary in
     *  January: nothing left to count (debug builds: as in January). */
    fun countdownShown(now: Calendar = nowCalendar()): Boolean = !summaryShown(now)

    /** Midnight of the coming 1 January, local time. */
    fun nextNewYear(now: Calendar = nowCalendar()): Long {
        val c = Calendar.getInstance()
        c.clear()
        c.set(now.get(Calendar.YEAR) + 1, Calendar.JANUARY, 1, 0, 0, 0)
        return c.timeInMillis
    }

    /** Whole days left until the New Year, counting today. */
    fun daysToNewYear(nowMillis: Long = nowMillis()): Int =
        maxOf(1, Math.ceil((nextNewYear() - nowMillis) / 86_400_000.0).toInt())

    fun refresh() {
        val p = prefs ?: return
        val enabled = p.getString(KEY_DECOR, null) == "on"
        _state.value = State(
            enabled = enabled,
            active = enabled && inWindow(),
            snow = p.getBoolean(Part.SNOW.key, true),
            logo = p.getBoolean(Part.LOGO.key, true),
            outfit = p.getBoolean(Part.OUTFIT.key, true),
            frost = p.getBoolean(Part.FROST.key, true),
            countdown = p.getBoolean(Part.COUNTDOWN.key, true),
            splash = p.getBoolean(Part.SPLASH.key, true),
            scenes = p.getBoolean(Part.SCENES.key, true),
            fireworks = p.getBoolean(Part.FIREWORKS.key, true),
            snowballs = p.getBoolean(Part.SNOWBALLS.key, true),
            yearFlip = p.getBoolean(Part.YEAR_FLIP.key, true),
            aboutHat = p.getBoolean(Part.ABOUT_HAT.key, true),
            achievementsShown = p.getBoolean(Part.ACHIEVEMENTS.key, true),
            fireworksFound = p.getBoolean(KEY_FOUND_FIREWORKS, false),
            wear = Wear.entries.firstOrNull { it.key == p.getString(KEY_WEAR, null) } ?: Wear.FURHAT,
        )
        decorOn.value = _state.value.active && _state.value.frost
        // The frost patterns, baked ahead in the background.
        if (decorOn.value) appContext?.let { FrostAtlas.ensure(it) }
    }

    fun setEnabled(enabled: Boolean) {
        val p = prefs ?: return
        val wasOn = p.getString(KEY_DECOR, null) == "on"
        p.edit().putString(KEY_DECOR, if (enabled) "on" else "off").apply()
        if (enabled && !wasOn) {
            // Turned on: the snow begins on bare ground.
            _freshSnow.value += 1
        }
        refresh()
    }

    fun setPart(part: Part, enabled: Boolean) {
        prefs?.edit()?.putBoolean(part.key, enabled)?.apply()
        refresh()
    }

    /** The title's fireworks seen for the first time: their switch appears in the settings. */
    fun markFireworksFound() {
        val p = prefs ?: return
        if (p.getBoolean(KEY_FOUND_FIREWORKS, false)) return
        p.edit().putBoolean(KEY_FOUND_FIREWORKS, true).apply()
        refresh()
    }

    fun setWear(wear: Wear) {
        prefs?.edit()?.putString(KEY_WEAR, wear.key)?.apply()
        refresh()
    }

    /**
     * From 00:00 on 1 December (the phone's time) to the New Year, a
     * signed-in user with a paid plan is offered the New Year mood once a
     * season. Not if it is already on or the offer has been answered.
     */
    fun offerDue(paid: Boolean, now: Calendar = nowCalendar()): Boolean {
        val p = prefs ?: return false
        if (!paid || state.value.enabled) return false
        if (!preview && now.get(Calendar.MONTH) != Calendar.DECEMBER) return false
        val year = Calendar.getInstance().apply { timeInMillis = nextNewYear(now) }.get(Calendar.YEAR)
        return p.getInt(KEY_OFFER, 0) != year
    }

    /**
     * The achievement for scaring the thief off in Santa's workshop: true
     * the first time (it is shown then), false once it is had.
     */
    fun unlockThiefAchievement(): Boolean {
        val p = prefs ?: return false
        if (p.getBoolean(KEY_ACH_THIEF, false)) return false
        p.edit().putBoolean(KEY_ACH_THIEF, true).putLong(KEY_ACH_THIEF_AT, nowMillis()).apply()
        refreshAchievements()
        return true
    }

    /** An achievement the user has (earned at, ms; 0 when not known). */
    data class Achievement(val id: String, val earnedAt: Long)

    private val _achievements = MutableStateFlow<List<Achievement>>(emptyList())
    /** The achievements had, for the badge on the account card and its list. */
    val achievements: StateFlow<List<Achievement>> = _achievements.asStateFlow()

    private fun refreshAchievements() {
        val p = prefs ?: return
        _achievements.value = buildList {
            if (p.getBoolean(KEY_ACH_THIEF, false)) add(Achievement(ACHIEVEMENT_THIEF, p.getLong(KEY_ACH_THIEF_AT, 0L)))
            if (p.getBoolean(KEY_ACH_SANTA, false)) add(Achievement(ACHIEVEMENT_SANTA, p.getLong(KEY_ACH_SANTA_AT, 0L)))
            if (p.getBoolean(KEY_ACH_HAT, false)) add(Achievement(ACHIEVEMENT_HAT, p.getLong(KEY_ACH_HAT_AT, 0L)))
            if (p.getBoolean(KEY_ACH_SPEED, false)) add(Achievement(ACHIEVEMENT_SPEED, p.getLong(KEY_ACH_SPEED_AT, 0L)))
            if (p.getBoolean(KEY_ACH_YEAR, false)) add(Achievement(ACHIEVEMENT_YEAR, p.getLong(KEY_ACH_YEAR_AT, 0L)))
            if (p.getBoolean(KEY_ACH_SNOWBALL, false)) add(Achievement(ACHIEVEMENT_SNOWBALL, p.getLong(KEY_ACH_SNOWBALL_AT, 0L)))
            if (p.getBoolean(KEY_ACH_MIRACLE, false)) add(Achievement(ACHIEVEMENT_MIRACLE, p.getLong(KEY_ACH_MIRACLE_AT, 0L)))
            if (p.getBoolean(KEY_ACH_SALUTE, false)) add(Achievement(ACHIEVEMENT_SALUTE, p.getLong(KEY_ACH_SALUTE_AT, 0L)))
            if (p.getBoolean(KEY_ACH_SWEEP, false)) add(Achievement(ACHIEVEMENT_SWEEP, p.getLong(KEY_ACH_SWEEP_AT, 0L)))
        }
    }

    const val ACHIEVEMENT_THIEF = "thief"
    const val ACHIEVEMENT_SANTA = "santa"
    const val ACHIEVEMENT_HAT = "hat"
    const val ACHIEVEMENT_SPEED = "speed"
    const val ACHIEVEMENT_YEAR = "year"
    const val ACHIEVEMENT_SNOWBALL = "snowball"
    const val ACHIEVEMENT_MIRACLE = "miracle"
    const val ACHIEVEMENT_SALUTE = "salute"
    const val ACHIEVEMENT_SWEEP = "sweep"

    /** Speed tests in the history for "Speed demon". */
    const val SPEED_TESTS_FOR_ACHIEVEMENT = 10

    // An achievement earned away from its own screen (the speed tests): the
    // app shows its card over whatever screen is open.
    private val _justEarned = kotlinx.coroutines.flow.MutableStateFlow<String?>(null)
    val justEarned: StateFlow<String?> = _justEarned.asStateFlow()
    fun earnedShown() {
        _justEarned.value = null
    }

    /**
     * A speed test saved, [tests] in the history now: at 10, during the New
     * Year decor, "Speed demon" (the first time only; its card shown).
     */
    fun speedTestSaved(tests: Int) {
        if (tests < SPEED_TESTS_FOR_ACHIEVEMENT || !_state.value.active) return
        val p = prefs ?: return
        if (p.getBoolean(KEY_ACH_SPEED, false)) return
        p.edit().putBoolean(KEY_ACH_SPEED, true).putLong(KEY_ACH_SPEED_AT, nowMillis()).apply()
        refreshAchievements()
        _justEarned.value = ACHIEVEMENT_SPEED
    }

    /** Pulled the hat off the logo in About (a hand put it back): true the first time. */
    fun unlockHatAchievement(): Boolean {
        val p = prefs ?: return false
        if (p.getBoolean(KEY_ACH_HAT, false)) return false
        p.edit().putBoolean(KEY_ACH_HAT, true).putLong(KEY_ACH_HAT_AT, nowMillis()).apply()
        refreshAchievements()
        return true
    }

    /**
     * Pelted one's own avatar with snow until Santa's hand wiped it: true the
     * first time (its card shown over the screen). It opens the avatar wreaths.
     */
    fun unlockSnowballAchievement(): Boolean {
        val p = prefs ?: return false
        if (p.getBoolean(KEY_ACH_SNOWBALL, false)) return false
        p.edit().putBoolean(KEY_ACH_SNOWBALL, true).putLong(KEY_ACH_SNOWBALL_AT, nowMillis()).apply()
        refreshAchievements()
        _justEarned.value = ACHIEVEMENT_SNOWBALL
        return true
    }

    /** Saw Santa's sleigh fly across the moon (the VPN coming on): the first time, its card shown. */
    fun unlockMiracleAchievement() {
        val p = prefs ?: return
        if (p.getBoolean(KEY_ACH_MIRACLE, false)) return
        p.edit().putBoolean(KEY_ACH_MIRACLE, true).putLong(KEY_ACH_MIRACLE_AT, nowMillis()).apply()
        refreshAchievements()
        _justEarned.value = ACHIEVEMENT_MIRACLE
    }

    /** Three volleys of fireworks in the sky at once (the title tapped): the first time, its card shown. */
    fun unlockSaluteAchievement() {
        val p = prefs ?: return
        if (p.getBoolean(KEY_ACH_SALUTE, false)) return
        p.edit().putBoolean(KEY_ACH_SALUTE, true).putLong(KEY_ACH_SALUTE_AT, nowMillis()).apply()
        refreshAchievements()
        _justEarned.value = ACHIEVEMENT_SALUTE
    }

    /** Whether the snow clearer is had: Home's snow stops checking for it. */
    fun hasSweepAchievement(): Boolean = prefs?.getBoolean(KEY_ACH_SWEEP, false) ?: true

    /** Every block on Home swept clean of a good fall of snow at once: the first time, its card shown. */
    fun unlockSweepAchievement() {
        val p = prefs ?: return
        if (p.getBoolean(KEY_ACH_SWEEP, false)) return
        p.edit().putBoolean(KEY_ACH_SWEEP, true).putLong(KEY_ACH_SWEEP_AT, nowMillis()).apply()
        refreshAchievements()
        _justEarned.value = ACHIEVEMENT_SWEEP
    }

    private val _avatarWreath = MutableStateFlow<String?>(null)
    /** The wreath round the avatar (a [AvatarWreath] key), null for none. */
    val avatarWreath: StateFlow<String?> = _avatarWreath.asStateFlow()
    fun setAvatarWreath(key: String?) {
        prefs?.edit()?.putString(KEY_WREATH, key)?.apply()
        _avatarWreath.value = key
    }

    /** Turned the year over on the copyright line in About: true the first time. */
    fun unlockYearAchievement(): Boolean {
        val p = prefs ?: return false
        if (p.getBoolean(KEY_ACH_YEAR, false)) return false
        p.edit().putBoolean(KEY_ACH_YEAR, true).putLong(KEY_ACH_YEAR_AT, nowMillis()).apply()
        refreshAchievements()
        return true
    }

    /** Found Santa (tapped him in the achievements' window: he winks): true the first time. */
    fun unlockSantaAchievement(): Boolean {
        val p = prefs ?: return false
        if (p.getBoolean(KEY_ACH_SANTA, false)) return false
        p.edit().putBoolean(KEY_ACH_SANTA, true).putLong(KEY_ACH_SANTA_AT, nowMillis()).apply()
        refreshAchievements()
        return true
    }

    fun markOfferAnswered() {
        val year = Calendar.getInstance().apply { timeInMillis = nextNewYear() }.get(Calendar.YEAR)
        prefs?.edit()?.putInt(KEY_OFFER, year)?.apply()
    }

    /** Accepting: everything on, the New Year hat on the button; then the splash again. */
    fun acceptOffer() {
        val edit = prefs?.edit() ?: return
        for (part in Part.entries) edit.putBoolean(part.key, true)
        edit.putString(KEY_WEAR, Wear.FURHAT.key).apply()
        markOfferAnswered()
        setEnabled(true)
        _replaySplash.value += 1
    }

}
