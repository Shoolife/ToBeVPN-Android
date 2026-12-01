package com.tobevpn.app.presentation.navigation

import kotlinx.serialization.Serializable

@Serializable
object MainRoute

@Serializable
object ServerListRoute

@Serializable
object AuthRoute

@Serializable
object SettingsRoute

@Serializable
object StatsRoute

@Serializable
object SpeedTestRoute

@Serializable
object SpeedTestHistoryRoute

@Serializable
object OnboardingRoute

@Serializable
object AppFilterRoute

@Serializable
object PersonalizationRoute

@Serializable
object DisplayScaleTextRoute

@Serializable
object NewYearDecorRoute

@Serializable
object ServerListViewRoute

@Serializable
object SettingsTransferRoute

@Serializable
object AdvancedRoute

@Serializable
object SupportRoute

@Serializable
object AboutRoute

@Serializable
object ReferralsRoute

@Serializable
object PromocodesRoute

@Serializable
object RouterRoute

@Serializable
object NotificationsRoute

@Serializable
data class NotificationDetailRoute(val id: String)
