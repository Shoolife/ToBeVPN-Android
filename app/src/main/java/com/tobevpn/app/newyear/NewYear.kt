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
        val wear: Wear = Wear.FURHAT,
    )

    private const val PREFS = "newyear"
    private const val KEY_DECOR = "decor"
    private const val KEY_WEAR = "wear"
    private const val KEY_OFFER = "offer_year"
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
        // Snow is no longer kept between launches, and blowing at the phone
        // is gone: drop what older builds saved for them.
        prefs?.edit()?.remove(KEY_DRIFTS)?.remove("breath")?.apply()
        refresh()
    }

    /** Debug and fastDebug (smoothness checks) builds: as if December already. */
    private val preview get() = BuildConfig.DEBUG || BuildConfig.BUILD_TYPE == "fastDebug"

    fun inWindow(now: Calendar = Calendar.getInstance()): Boolean {
        if (preview) return true
        val month = now.get(Calendar.MONTH)
        return month == Calendar.DECEMBER ||
            (month == Calendar.JANUARY && now.get(Calendar.DAY_OF_MONTH) <= WINDOW_END_DAY_IN_JANUARY)
    }

    /** Midnight of the coming 1 January, local time. */
    fun nextNewYear(now: Calendar = Calendar.getInstance()): Long {
        val c = Calendar.getInstance()
        c.clear()
        c.set(now.get(Calendar.YEAR) + 1, Calendar.JANUARY, 1, 0, 0, 0)
        return c.timeInMillis
    }

    /** Whole days left until the New Year, counting today. */
    fun daysToNewYear(nowMillis: Long = System.currentTimeMillis()): Int =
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

    fun setWear(wear: Wear) {
        prefs?.edit()?.putString(KEY_WEAR, wear.key)?.apply()
        refresh()
    }

    /**
     * From 00:00 on 1 December (the phone's time) to the New Year, a
     * signed-in user with a paid plan is offered the New Year mood once a
     * season. Not if it is already on or the offer has been answered.
     */
    fun offerDue(paid: Boolean, now: Calendar = Calendar.getInstance()): Boolean {
        val p = prefs ?: return false
        if (!paid || state.value.enabled) return false
        if (!preview && now.get(Calendar.MONTH) != Calendar.DECEMBER) return false
        val year = Calendar.getInstance().apply { timeInMillis = nextNewYear(now) }.get(Calendar.YEAR)
        return p.getInt(KEY_OFFER, 0) != year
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
