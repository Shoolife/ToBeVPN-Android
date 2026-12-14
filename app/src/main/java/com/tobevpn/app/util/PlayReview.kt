package com.tobevpn.app.util

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.edit
import com.google.android.play.core.review.ReviewManagerFactory
import com.google.android.play.core.ktx.launchReview
import com.google.android.play.core.ktx.requestReview
import com.tobevpn.app.BuildConfig
import kotlinx.coroutines.CancellationException

/**
 * Rating the app on Google Play.
 *
 * Play does not tell an app whether the user has rated it, with how many
 * stars, or even whether its review dialog was shown: it decides that itself
 * (and limits how often). So the in-app dialog is only asked for, once per
 * occasion, and only in the Play build (elsewhere the app was not installed
 * from Play and the dialog never comes).
 */
object PlayReview {
    /** The store listing's package: the debug builds' own id has a suffix. */
    private const val PACKAGE = "com.tobevpn.app"
    private const val PREFS = "play_review"

    /** After the New Year gift is activated: Play's own review dialog, once per [occasion]. */
    suspend fun askOnce(activity: Activity, occasion: String) {
        if (!BuildConfig.PLAY_DISTRIBUTION) return
        val prefs = activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val key = "asked_$occasion"
        if (prefs.getBoolean(key, false)) return
        prefs.edit { putBoolean(key, true) }
        try {
            val manager = ReviewManagerFactory.create(activity)
            val info = manager.requestReview()
            manager.launchReview(activity, info)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // No dialog this time: nothing to tell the user, the app goes on.
        }
    }

    /**
     * «Rate the app» in About: Play's review dialog with its stars. Play does
     * not say whether it showed it; when the flow ends at once (under a
     * second: no dialog was up), the app's page on Play opens instead, so the
     * button never does nothing. Outside the Play build: the page straight away.
     */
    suspend fun askNow(activity: Activity) {
        if (!BuildConfig.PLAY_DISTRIBUTION) {
            openListing(activity)
            return
        }
        val started = android.os.SystemClock.elapsedRealtime()
        val shown = try {
            val manager = ReviewManagerFactory.create(activity)
            val info = manager.requestReview()
            val launched = android.os.SystemClock.elapsedRealtime()
            manager.launchReview(activity, info)
            android.os.SystemClock.elapsedRealtime() - launched > 1_000
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
        if (!shown) openListing(activity)
    }

    /** The app's page on Google Play (the Play app, else the browser). */
    fun openListing(context: Context) {
        val market = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$PACKAGE"))
            .setPackage("com.android.vending")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val web = Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$PACKAGE"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(market) }
            .recoverCatching { context.startActivity(web) }
    }
}
