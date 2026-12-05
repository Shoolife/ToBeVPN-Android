package com.tobevpn.app.data.remote.dto

import com.google.gson.annotations.SerializedName

/** GET /api/user/stats/yearly: the account's year, from 1 January (UTC). */
data class YearlyStatsDto(
    @SerializedName("period_start") val periodStart: String? = null,
    @SerializedName("period_end") val periodEnd: String? = null,
    @SerializedName("registered_at") val registeredAt: String? = null,
    @SerializedName("days_since_registration") val daysSinceRegistration: Int? = null,
    @SerializedName("invited_count") val invitedCount: Int = 0,
    @SerializedName("referral_rank") val referralRank: Int? = null,
    @SerializedName("invited_with_purchase_count") val invitedWithPurchaseCount: Int = 0,
    @SerializedName("referral_bonus_days") val referralBonusDays: Int = 0,
    @SerializedName("referral_bonus_points") val referralBonusPoints: Int = 0,
    @SerializedName("applied_promocode_count") val appliedPromocodeCount: Int = 0,
    @SerializedName("completed_task_count") val completedTaskCount: Int = 0,
    @SerializedName("purchase_count") val purchaseCount: Int = 0,
    @SerializedName("renewal_count") val renewalCount: Int = 0,
    @SerializedName("spent_by_currency") val spentByCurrency: Map<String, String>? = null,
    @SerializedName("traffic_lifetime_bytes") val trafficLifetimeBytes: Long? = null,
    /** Share of accounts with more traffic (all time), %, rounded up: 5 = the top 5%. */
    @SerializedName("traffic_percentile") val trafficPercentile: Int? = null,
    /** The New Year gift (a promo code), from 1 January; null before or for none. */
    val reward: YearlyRewardDto? = null,
)

data class YearlyRewardDto(
    /** "promocode" (the only kind the server gives). */
    val type: String? = null,
    val code: String? = null,
    val title: String? = null,
    val description: String? = null,
    @SerializedName("expires_at") val expiresAt: String? = null,
    val claimed: Boolean = false,
)
