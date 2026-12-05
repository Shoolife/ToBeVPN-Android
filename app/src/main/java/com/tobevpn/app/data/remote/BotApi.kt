package com.tobevpn.app.data.remote

import com.tobevpn.app.data.remote.dto.ApiResponse
import com.tobevpn.app.data.remote.dto.AuthRequestDto
import com.tobevpn.app.data.remote.dto.AuthRequestResponseDto
import com.tobevpn.app.data.remote.dto.AuthStatusDto
import com.tobevpn.app.data.remote.dto.CurrentPlanDto
import com.tobevpn.app.data.remote.dto.DeviceTrafficDto
import com.tobevpn.app.data.remote.dto.DeviceRegisterRequestDto
import com.tobevpn.app.data.remote.dto.DeviceUnlinkRequestDto
import com.tobevpn.app.data.remote.dto.DeviceUnlinkResponseDto
import com.tobevpn.app.data.remote.dto.EnsureUserRequestDto
import com.tobevpn.app.data.remote.dto.EnsureUserResponseDto
import com.tobevpn.app.data.remote.dto.LinkedDevicesDto
import com.tobevpn.app.data.remote.dto.NotificationDetailDto
import com.tobevpn.app.data.remote.dto.NotificationItemDto
import com.tobevpn.app.data.remote.dto.NotificationReadDto
import com.tobevpn.app.data.remote.dto.PushRegistrationRequestDto
import com.tobevpn.app.data.remote.dto.PanelNodeDto
import com.tobevpn.app.data.remote.dto.PanelResponse
import com.tobevpn.app.data.remote.dto.PanelUserDto
import com.tobevpn.app.data.remote.dto.PurchasePlansDto
import com.tobevpn.app.data.remote.dto.PromocodeActivateRequestDto
import com.tobevpn.app.data.remote.dto.PromocodeActivationResultDto
import com.tobevpn.app.data.remote.dto.PromocodeHistoryDto
import com.tobevpn.app.data.remote.dto.ReferralsDto
import com.tobevpn.app.data.remote.dto.RemoteConfigDto
import com.tobevpn.app.data.remote.dto.SaveEmailRequestDto
import com.tobevpn.app.data.remote.dto.SetReferrerRequestDto
import com.tobevpn.app.data.remote.dto.SetReferrerResponseDto
import com.tobevpn.app.data.remote.dto.TvPairConfirmRequestDto
import com.tobevpn.app.data.remote.dto.TvPairCreateRequestDto
import com.tobevpn.app.data.remote.dto.TvPairCreateResponseDto
import com.tobevpn.app.data.remote.dto.TvPairStatusDto
import com.tobevpn.app.data.remote.dto.YearlyStatsDto
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Streaming

interface BotApi {

    @GET("api/config")
    suspend fun getConfig(): ApiResponse<RemoteConfigDto>

    // Current user's Telegram avatar as binary JPEG (not JSON). Rate-limited on
    // the server (20/min per device, cached 5 min) — fetch sparingly.
    @Streaming
    @GET("api/user/avatar")
    suspend fun getUserAvatar(): Response<ResponseBody>

    @POST("api/auth/request")
    suspend fun requestAuth(
        @Body request: AuthRequestDto,
    ): ApiResponse<AuthRequestResponseDto>

    @GET("api/auth/status")
    suspend fun checkAuthStatus(
        @Query("token") authToken: String,
    ): ApiResponse<AuthStatusDto>

    @GET("api/device/traffic")
    suspend fun getDeviceTraffic(): ApiResponse<DeviceTrafficDto>

    @GET("api/subscription/current-plan")
    suspend fun getCurrentPlan(): ApiResponse<CurrentPlanDto>

    @POST("api/device/register")
    suspend fun registerDevice(
        @Body request: DeviceRegisterRequestDto,
    ): ApiResponse<Unit>

    @POST("api/device/unlink")
    suspend fun unlinkDevice(
        @Body request: DeviceUnlinkRequestDto,
    ): ApiResponse<DeviceUnlinkResponseDto>

    @POST("api/device/logout")
    suspend fun logoutDevice(): ApiResponse<Unit>

    @GET("api/devices")
    suspend fun getDevices(): ApiResponse<LinkedDevicesDto>

    @POST("api/tv/pair/confirm")
    suspend fun confirmTvPairing(
        @Body request: TvPairConfirmRequestDto,
    ): ApiResponse<Unit>

    @POST("api/tv/pair/create")
    suspend fun createTvPairing(
        @Body request: TvPairCreateRequestDto = TvPairCreateRequestDto(),
    ): ApiResponse<TvPairCreateResponseDto>

    @GET("api/tv/pair/status")
    suspend fun checkTvPairingStatus(
        @Query("code") code: String,
    ): ApiResponse<TvPairStatusDto>

    // Device user management (business logic stays server-side)

    @POST("api/device/ensure-user")
    suspend fun ensureUser(
        @Body request: EnsureUserRequestDto = EnsureUserRequestDto(),
    ): ApiResponse<EnsureUserResponseDto>

    @POST("api/device/save-email")
    suspend fun saveEmail(
        @Body request: SaveEmailRequestDto,
    ): ApiResponse<Unit>

    // Panel proxy endpoints (token stays server-side)

    @GET("api/panel/user-by-telegram/{telegramId}")
    suspend fun getUserByTelegramId(
        @Path("telegramId") telegramId: Long,
    ): PanelResponse<List<PanelUserDto>>

    @GET("api/panel/nodes")
    suspend fun getNodes(): PanelResponse<List<PanelNodeDto>>

    // Purchase / tariff plans — server uses session identity.

    @GET("api/purchase/plans")
    suspend fun getPurchasePlans(): ApiResponse<PurchasePlansDto>

    // Promocodes — identity is resolved from the linked device session.

    @POST("api/user/promocodes/activate")
    suspend fun activatePromocode(
        @Body request: PromocodeActivateRequestDto,
    ): ApiResponse<PromocodeActivationResultDto>

    @GET("api/user/promocodes")
    suspend fun getAppliedPromocodes(
        @Query("limit") limit: Int = 20,
        @Query("offset") offset: Int = 0,
    ): ApiResponse<PromocodeHistoryDto>

    // The year's summary (from 1 January, UTC) — the account from the session
    // (linked to Telegram, else 403). `year`: asked of the server, for
    // January (ignored until then).
    @GET("api/user/stats/yearly")
    suspend fun getYearlyStats(
        @Query("year") year: Int? = null,
    ): Response<ApiResponse<YearlyStatsDto>>

    // Referral program — identity is resolved from the current device session.

    @GET("api/referrals")
    suspend fun getReferrals(
        @Query("limit") limit: Int = 20,
        @Query("offset") offset: Int = 0,
    ): ApiResponse<ReferralsDto>

    @POST("api/device/referrer")
    suspend fun setReferrer(
        @Body request: SetReferrerRequestDto,
    ): ApiResponse<SetReferrerResponseDto>

    // Announcements — the server picks the recipient from the session.
    // Response<> keeps the status (404, 429 with Retry-After) for the screens.

    @GET("api/device/notifications")
    suspend fun getNotifications(): Response<ApiResponse<List<NotificationItemDto>>>

    @GET("api/device/notifications/{id}")
    suspend fun getNotification(
        @Path("id") id: String,
    ): Response<ApiResponse<NotificationDetailDto>>

    @POST("api/device/notifications/{id}/read")
    suspend fun markNotificationRead(
        @Path("id") id: String,
    ): Response<ApiResponse<NotificationReadDto>>

    /** 204 No Content on success; the body is never parsed. */
    @PUT("api/device/push-registration")
    suspend fun registerPush(
        @Body request: PushRegistrationRequestDto,
    ): Response<Unit>
}
