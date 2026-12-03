package com.professor360.app.core.network

import com.professor360.app.BuildConfig
import com.professor360.app.core.model.*
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import okhttp3.Authenticator
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.Response
import okhttp3.Route
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.http.*
import java.util.concurrent.TimeUnit

interface Professor360Api {
    // Public & Auth
    @GET("colleges/public/")
    suspend fun getPublicInstitutions(@Query("q") query: String? = null): PaginatedResponse<InstitutionDto>

    @POST("auth/login/")
    suspend fun login(@Body request: LoginRequest): LoginResponse

    @POST("auth/refresh/")
    suspend fun refresh(@Body request: RefreshRequest): RefreshResponse

    @GET("auth/me/")
    suspend fun getMe(): UserDto

    @POST("auth/forgot-password/")
    suspend fun forgotPassword(@Body request: ForgotPasswordRequest): MessageResponse

    @POST("auth/reset-password/")
    suspend fun resetPassword(@Body request: ResetPasswordRequest): MessageResponse

    @POST("auth/change-password/")
    suspend fun changePassword(@Body request: ChangePasswordRequest): MessageResponse

    @GET("auth/faculty/profile/")
    suspend fun getFacultyProfile(): UserDto

    @Multipart
    @PATCH("auth/faculty/profile/")
    suspend fun updateFacultyProfile(
        @Part("qualification") qualification: RequestBody,
        @Part("phone") phone: RequestBody,
        @Part("bio") bio: RequestBody,
        @Part("experience_years") experienceYears: RequestBody?,
        @Part profilePicture: okhttp3.MultipartBody.Part? = null
    ): UserDto

    // Notifications & Support
    @GET("notifications/")
    suspend fun getNotifications(@Query("limit") limit: Int = 50): PaginatedResponse<NotificationDto>

    @GET("notifications/unread-count/")
    suspend fun getUnreadCount(): UnreadCountResponse

    @PATCH("notifications/{id}/read/")
    suspend fun markNotificationRead(@Path("id") id: String): MessageResponse

    @POST("notifications/mark-all-read/")
    suspend fun markAllNotificationsRead(): MessageResponse

    @GET("tickets/")
    suspend fun getTickets(): PaginatedResponse<SupportTicketDto>

    @Multipart
    @POST("tickets/")
    suspend fun createTicket(
        @Part("category") category: RequestBody,
        @Part("priority") priority: RequestBody,
        @Part("subject") subject: RequestBody,
        @Part("description") description: RequestBody
    ): SupportTicketDto

    // Super Admin (Platform Administration Only - Zero Academic Data)
    @GET("colleges/")
    suspend fun getColleges(): PaginatedResponse<InstitutionDto>

    @POST("colleges/")
    suspend fun createCollege(@Body request: CreateCollegeRequest): InstitutionDto

    @POST("colleges/{id}/activate/")
    suspend fun activateCollege(@Path("id") id: String): MessageResponse

    @POST("colleges/{id}/suspend/")
    suspend fun suspendCollege(@Path("id") id: String, @Body body: Map<String, String>): MessageResponse

    @POST("colleges/{id}/complete-setup/")
    suspend fun completeCollegeSetup(@Path("id") id: String): MessageResponse

    @DELETE("colleges/{id}/")
    suspend fun deleteCollege(@Path("id") id: String): MessageResponse

    @GET("plans/")
    suspend fun getPlatformPlans(): List<SubscriptionPlanDto>

    @POST("plans/")
    suspend fun createPlan(@Body request: CreatePlanRequest): SubscriptionPlanDto

    @PATCH("plans/{id}/")
    suspend fun updatePlan(@Path("id") id: String, @Body request: CreatePlanRequest): SubscriptionPlanDto

    @GET("subscriptions/")
    suspend fun getAllSubscriptions(): PaginatedResponse<SubscriptionDto>

    @GET("admin/billing/")
    suspend fun getAdminBillingSummary(): AdminBillingSummaryDto

    @GET("admin/system-health/")
    suspend fun getSystemHealth(): SystemHealthDto

    @GET("admin/maintenance/")
    suspend fun getMaintenanceMode(): MaintenanceModeDto

    @POST("admin/maintenance/")
    suspend fun setMaintenanceMode(@Body request: SetMaintenanceRequest): MaintenanceModeDto

    @POST("tickets/{id}/resolve/")
    suspend fun resolveTicket(@Path("id") id: String, @Body body: Map<String, String> = emptyMap()): MessageResponse

    @POST("tickets/{id}/close/")
    suspend fun closeTicket(@Path("id") id: String): MessageResponse

    // College Management & Billing
    @GET("billing/plans/")
    suspend fun getBillingPlans(): List<SubscriptionPlanDto>

    @GET("billing/subscription/")
    suspend fun getCurrentSubscription(@Query("college_id") collegeId: String? = null): SubscriptionDto

    @POST("billing/checkout/")
    suspend fun createCheckout(@Body request: CheckoutRequest): CheckoutResponse

    @POST("billing/reactivate/")
    suspend fun reactivateSubscription(): MessageResponse

    @GET("billing/payments/")
    suspend fun getPayments(@Query("college_id") collegeId: String? = null): List<PaymentDto>

    @GET("billing/invoices/")
    suspend fun getInvoices(@Query("college_id") collegeId: String? = null): List<InvoiceDto>

    @GET("colleges/current/")
    suspend fun getCurrentCollege(): InstitutionDto

    @PATCH("colleges/current/settings/")
    suspend fun updateCollegeSettings(@Body settings: Map<String, String>): InstitutionDto

    @GET("analytics/executive/")
    suspend fun getExecutiveAnalytics(): ExecutiveAnalyticsDto

    @GET("analytics/department-comparison/")
    suspend fun getDepartmentComparison(): List<DepartmentOverviewDto>

    // Departments & Users (IQAC / Management one-time IQAC setup)
    @GET("departments/")
    suspend fun getDepartments(): PaginatedResponse<DepartmentDto>

    @GET("departments/{id}/overview/")
    suspend fun getDepartmentOverview(@Path("id") id: String): DepartmentOverviewDto

    @GET("auth/users/")
    suspend fun getUsers(
        @Query("role") role: String? = null,
        @Query("department") department: String? = null
    ): PaginatedResponse<UserDto>

    @GET("auth/users/{id}/iqac-profile/")
    suspend fun getUserIqacProfile(@Path("id") id: String): IqacFacultyProfileDto

    @GET("invitations/")
    suspend fun getInvitations(): PaginatedResponse<InvitationDto>

    @POST("invitations/")
    suspend fun inviteUser(@Body request: CreateInvitationRequest): MessageResponse

    @POST("invitations/{id}/resend/")
    suspend fun resendInvitation(@Path("id") id: String): MessageResponse

    @POST("invitations/{id}/cancel/")
    suspend fun cancelInvitation(@Path("id") id: String): MessageResponse

    @POST("auth/register/faculty/")
    suspend fun registerUser(@Body request: CreateUserRequest): LoginResponse

    @PATCH("auth/users/{id}/{action}/")
    suspend fun toggleUserStatus(@Path("id") id: String, @Path("action") action: String): MessageResponse

    // Faculty Activities & Evidence
    @GET("activities/")
    suspend fun getActivities(): PaginatedResponse<ActivityDto>

    @POST("activities/")
    suspend fun createActivity(@Body request: CreateActivityRequest): ActivityDto

    @PATCH("activities/{id}/")
    suspend fun updateActivity(@Path("id") id: String, @Body request: CreateActivityRequest): ActivityDto

    @POST("activities/{id}/submit/")
    suspend fun submitActivity(@Path("id") id: String): ActivityDto

    @Multipart
    @POST("documents/")
    suspend fun uploadDocument(
        @Part("activity") activityId: RequestBody,
        @Part file: MultipartBody.Part,
        @Part("file_name") fileName: RequestBody,
        @Part("file_size") fileSize: RequestBody,
        @Part("mime_type") mimeType: RequestBody,
        @Part("document_type") documentType: RequestBody,
        @Part("is_primary") isPrimary: RequestBody
    ): EvidenceDocumentDto

    // Work Queues & Verifications
    @GET("work-queue/faculty/")
    suspend fun getFacultyWorkQueue(): WorkQueueResponse

    @GET("work-queue/incharge/")
    suspend fun getInchargeWorkQueue(): WorkQueueResponse

    @GET("work-queue/hod/")
    suspend fun getHodWorkQueue(): WorkQueueResponse

    @GET("work-queue/iqac/")
    suspend fun getIqacWorkQueue(): WorkQueueResponse

    @GET("verifications/")
    suspend fun getVerifications(): PaginatedResponse<VerificationRecordDto>

    @GET("verifications/{id}/")
    suspend fun getVerificationDetail(@Path("id") id: String): VerificationRecordDto

    @POST("verifications/{id}/incharge-verify/")
    suspend fun inchargeVerify(@Path("id") id: String, @Body request: VerificationDecisionRequest): MessageResponse

    @POST("verifications/{id}/hod-verify/")
    suspend fun hodVerify(@Path("id") id: String, @Body request: VerificationDecisionRequest): MessageResponse

    @POST("verifications/{id}/iqac-verify/")
    suspend fun iqacVerify(@Path("id") id: String, @Body request: VerificationDecisionRequest): MessageResponse

    // Reports & Criteria
    @GET("academic-years/")
    suspend fun getAcademicYears(): PaginatedResponse<AcademicYearDto>

    @GET("criteria/")
    suspend fun getCriteria(): PaginatedResponse<CriterionDto>

    @GET("aqar/dashboard/")
    suspend fun getAqarDashboard(): AqarDashboardDto

    @GET("report-types/")
    suspend fun getReportTypes(): PaginatedResponse<ReportTypeDto>

    @GET("reports/history/")
    suspend fun getReportsHistory(): PaginatedResponse<ReportHistoryDto>

    @POST("reports/generate/")
    suspend fun generateReport(@Body request: GenerateReportRequest): ReportHistoryDto
}

object NetworkModule {
    private val _sessionExpiredEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val sessionExpiredEvents = _sessionExpiredEvents.asSharedFlow()

    val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        isLenient = true
        encodeDefaults = true
    }

    fun createApi(tokenManager: TokenManager): Professor360Api {
        val logging = HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BASIC
            else HttpLoggingInterceptor.Level.NONE
        }

        val authInterceptor = Interceptor { chain ->
            val original = chain.request()
            val path = original.url.encodedPath
            val isPublic = path.endsWith("colleges/public/") ||
                path.endsWith("auth/login/") ||
                path.endsWith("auth/refresh/") ||
                path.endsWith("auth/forgot-password/") ||
                path.endsWith("auth/reset-password/")

            val builder = original.newBuilder()
            if (!isPublic) {
                val token = runBlocking { tokenManager.getAccessToken() }
                if (!token.isNullOrBlank()) {
                    builder.header("Authorization", "Bearer $token")
                }
            }
            chain.proceed(builder.build())
        }

        // Separate client for token refresh without authenticator recursion
        val refreshClient = OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .build()

        val refreshRetrofit = Retrofit.Builder()
            .baseUrl(BuildConfig.BASE_API_URL)
            .client(refreshClient)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(Professor360Api::class.java)

        val tokenAuthenticator = object : Authenticator {
            override fun authenticate(route: Route?, response: Response): Request? {
                if (responseCount(response) >= 2) {
                    runBlocking { tokenManager.clearAuth() }
                    _sessionExpiredEvents.tryEmit(Unit)
                    return null
                }
                val path = response.request.url.encodedPath
                if (path.endsWith("auth/login/") || path.endsWith("auth/refresh/")) {
                    return null
                }
                val refreshToken = runBlocking { tokenManager.getRefreshToken() } ?: run {
                    _sessionExpiredEvents.tryEmit(Unit)
                    return null
                }
                return try {
                    val refreshed = runBlocking { refreshRetrofit.refresh(RefreshRequest(refreshToken)) }
                    if (refreshed.access.isNotBlank()) {
                        runBlocking { tokenManager.updateAccessToken(refreshed.access) }
                        response.request.newBuilder()
                            .header("Authorization", "Bearer ${refreshed.access}")
                            .build()
                    } else {
                        runBlocking { tokenManager.clearAuth() }
                        _sessionExpiredEvents.tryEmit(Unit)
                        null
                    }
                } catch (_: Exception) {
                    runBlocking { tokenManager.clearAuth() }
                    _sessionExpiredEvents.tryEmit(Unit)
                    null
                }
            }

            private fun responseCount(response: Response): Int {
                var result = 1
                var prior = response.priorResponse
                while (prior != null) {
                    result++
                    prior = prior.priorResponse
                }
                return result
            }
        }

        val okHttp = OkHttpClient.Builder()
            .addInterceptor(authInterceptor)
            .addInterceptor(logging)
            .authenticator(tokenAuthenticator)
            .connectTimeout(25, TimeUnit.SECONDS)
            .readTimeout(35, TimeUnit.SECONDS)
            .writeTimeout(45, TimeUnit.SECONDS)
            .build()

        return Retrofit.Builder()
            .baseUrl(BuildConfig.BASE_API_URL)
            .client(okHttp)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(Professor360Api::class.java)
    }
}
