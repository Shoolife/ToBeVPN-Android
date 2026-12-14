package com.tobevpn.app.util

import com.tobevpn.app.data.local.TrafficLimitAlertState
import com.tobevpn.app.domain.model.UsageInfo
import kotlin.math.max

internal enum class TrafficRemainingThreshold(
    val percent: Int,
    val mask: Long,
) {
    TWENTY(percent = 20, mask = 1L),
    TEN(percent = 10, mask = 1L shl 1),
    FIVE(percent = 5, mask = 1L shl 2),
}

internal data class TrafficLimitAlertEvaluation(
    val state: TrafficLimitAlertState,
    val thresholdToNotify: TrafficRemainingThreshold? = null,
    /** A new allowance began (a new period, a bigger plan): earlier warnings no longer hold. */
    val allowanceRenewed: Boolean = false,
)

/**
 * Selects at most one alert for an observation. If usage jumps over several
 * boundaries between server synchronisations, only the most urgent crossed
 * boundary is shown and all less urgent boundaries are marked as handled.
 *
 * The thresholds already warned about are forgotten only when the allowance
 * is really renewed: the traffic left grows by at least max(1 GiB, 5% of the
 * limit) — a new period (usage back near zero) or a bigger plan. The limit and
 * usage are written by several sources (the account API, the panel, the
 * subscription's own header, the tunnel's local count) that can disagree a
 * little (GB against GiB, a counter a sync behind), so the values flip back
 * and forth between syncs; a flip is not a new allowance. Neither is a missing
 * or zero limit for a moment: it leaves the history as it was. (Treating any
 * change of the limit as a new period re-armed the 10% warning on every sync:
 * the same warning again and again, with its sound, on a trial at 6.7% left.)
 */
internal fun evaluateTrafficLimitAlert(
    usage: UsageInfo,
    previous: TrafficLimitAlertState,
): TrafficLimitAlertEvaluation {
    if (usage.bytesLimit <= 0L) {
        // Unlimited, or not known right now: nothing to warn about, and what
        // was already warned about stays so.
        return TrafficLimitAlertEvaluation(previous)
    }

    val used = usage.bytesUsed.coerceIn(0L, usage.bytesLimit)
    val remaining = usage.bytesLimit - used
    val renewed = previous.limitBytes > 0L && run {
        val previousRemaining = (previous.limitBytes - previous.lastUsedBytes).coerceAtLeast(0L)
        val tolerance = max(ONE_GIB, max(usage.bytesLimit, previous.limitBytes) / 20L)
        remaining - previousRemaining >= tolerance
    }
    val startingMask = if (renewed) 0L else previous.notifiedThresholdMask
    val remainingRatio = remaining.toDouble() / usage.bytesLimit.toDouble()
    val reached = TrafficRemainingThreshold.entries.filter { threshold ->
        remainingRatio <= threshold.percent / 100.0
    }
    val reachedMask = reached.fold(0L) { mask, threshold -> mask or threshold.mask }
    val newlyReached = reached.filter { threshold -> startingMask and threshold.mask == 0L }
    val thresholdToNotify = newlyReached.minByOrNull(TrafficRemainingThreshold::percent)

    return TrafficLimitAlertEvaluation(
        state = TrafficLimitAlertState(
            limitBytes = usage.bytesLimit,
            lastUsedBytes = used,
            notifiedThresholdMask = startingMask or reachedMask,
        ),
        thresholdToNotify = thresholdToNotify,
        allowanceRenewed = renewed,
    )
}

private const val ONE_GIB = 1024L * 1024L * 1024L
