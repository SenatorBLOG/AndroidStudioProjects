package com.breatheonline.breathe.data.api

import okhttp3.ResponseBody
import com.breatheonline.breathe.data.models.SupportRequest
import com.breatheonline.breathe.data.models.CreateCommentRequest
import com.breatheonline.breathe.data.models.CommentDto
import com.breatheonline.breathe.data.models.AuthResponse
import com.breatheonline.breathe.data.models.ChallengeDto
import com.breatheonline.breathe.data.models.ChallengeRecommendationDto
import com.breatheonline.breathe.data.models.CoachMessageRequest
import com.breatheonline.breathe.data.models.CoachMessageResponse
import com.breatheonline.breathe.data.models.CreatePinRequest
import com.breatheonline.breathe.data.models.CreatePostRequest
import com.breatheonline.breathe.data.models.CreateSessionRequest
import com.breatheonline.breathe.data.models.GlobePinDto
import com.breatheonline.breathe.data.models.GlobeStatsDto
import com.breatheonline.breathe.data.models.HealthConnectImportRequest
import com.breatheonline.breathe.data.models.IntegrationStatusDto
import com.breatheonline.breathe.data.models.LeaderboardEntryDto
import com.breatheonline.breathe.data.models.LikeResponse
import com.breatheonline.breathe.data.models.SleepStoryRequest
import com.breatheonline.breathe.data.models.SleepStoryResponse
import com.breatheonline.breathe.data.models.LoginRequest
import com.breatheonline.breathe.data.models.NlpAnalyzeRequest
import com.breatheonline.breathe.data.models.NlpInsights
import com.breatheonline.breathe.data.models.PinLikeResponse
import com.breatheonline.breathe.data.models.PostDto
import com.breatheonline.breathe.data.models.PostsPage
import com.breatheonline.breathe.data.models.RegisterRequest
import com.breatheonline.breathe.data.models.RemoteSession
import com.breatheonline.breathe.data.models.ReportRequest
import com.breatheonline.breathe.data.models.UpdateProfileRequest
import com.breatheonline.breathe.data.models.User
import com.breatheonline.breathe.data.models.UserChallengeDto
import com.google.gson.annotations.SerializedName
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface ApiService {

    // ── Auth (no token required) ──────────────────────────────────────────────

    @PATCH("auth/me")
    suspend fun updateProfile(
        @Body request: UpdateProfileRequest,
    ): Response<User>

    /** Emails a reset link; the same answer whether or not the account exists. */
    @POST("auth/forgot-password")
    suspend fun forgotPassword(@Body body: Map<String, String>): Response<Unit>

    @POST("auth/check-reset-code")
    suspend fun checkResetCode(@Body body: Map<String, String>): Response<Unit>

    @POST("auth/reset-password")
    suspend fun resetPassword(@Body body: Map<String, String>): Response<AuthResponse>

    /** Signed-in change: {"currentPassword", "newPassword"}. */
    @POST("auth/change-password")
    suspend fun changePassword(@Body body: Map<String, String>): Response<Unit>

    @GET("achievements")
    suspend fun getWebsiteBadges(): Response<List<com.breatheonline.breathe.data.models.WebsiteBadge>>

    @POST("auth/login")
    suspend fun login(
        @Body request: LoginRequest,
    ): Response<AuthResponse>

    @POST("auth/register")
    suspend fun register(
        @Body request: RegisterRequest,
    ): Response<AuthResponse>

    @POST("auth/google")
    suspend fun loginWithGoogle(
        @Body request: GoogleLoginRequest,
    ): Response<AuthResponse>

    // ── User (Bearer token added automatically by the OkHttp interceptor) ─────

    @GET("auth/me")
    suspend fun getProfile(): Response<User>

    @GET("users/me/export")
    suspend fun exportData(): Response<ResponseBody>

    @DELETE("users/me")
    suspend fun deleteAccount(): Response<Unit>

    // ── Sessions ──────────────────────────────────────────────────────────────

    @GET("sessions")
    suspend fun getSessions(): Response<List<RemoteSession>>

    @POST("sessions")
    suspend fun createSession(
        @Body request: CreateSessionRequest,
    ): Response<RemoteSession>

    @DELETE("sessions/{id}")
    suspend fun deleteSession(@Path("id") id: String): Response<Unit>

    // ── Journal / NLP ─────────────────────────────────────────────────────────

    @POST("billing/google-play/verify")
    suspend fun verifyGooglePlay(@Body body: com.breatheonline.breathe.data.models.VerifyPurchaseRequest): Response<com.breatheonline.breathe.data.models.VerifyPurchaseResponse>

    @GET("nlp/insights")
    suspend fun getNlpInsights(): Response<NlpInsights>

    @POST("nlp/analyze/{sessionId}")
    suspend fun analyzeNotes(@Path("sessionId") sessionId: String, @Body body: NlpAnalyzeRequest): Response<Unit>

    // ── Challenges ────────────────────────────────────────────────────────────

    @GET("challenges")
    suspend fun getChallenges(): Response<List<ChallengeDto>>

    @GET("challenges/my")
    suspend fun getMyChallenges(): Response<List<UserChallengeDto>>

    @GET("challenges/recommend")
    suspend fun getChallengeRecommendation(@Query("language") language: String): Response<ChallengeRecommendationDto>

    @POST("challenges/{slug}/join")
    suspend fun joinChallenge(@Path("slug") slug: String): Response<UserChallengeDto>

    @POST("challenges/{id}/checkin")
    suspend fun checkIn(@Path("id") challengeId: String): Response<UserChallengeDto>

    @DELETE("challenges/{id}")
    suspend fun abandonChallenge(@Path("id") challengeId: String): Response<Unit>

    // ── AI Coach ──────────────────────────────────────────────────────────────

    @POST("coach/message")
    suspend fun sendCoachMessage(
        @Body request: CoachMessageRequest,
    ): Response<CoachMessageResponse>

    @POST("coach/sleep-story")
    suspend fun generateSleepStory(@Body request: SleepStoryRequest): Response<SleepStoryResponse>

    // ── Leaderboard ───────────────────────────────────────────────────────────

    @GET("leaderboard")
    suspend fun getLeaderboard(@Query("type") type: String): Response<List<LeaderboardEntryDto>>

    // ── Community posts ───────────────────────────────────────────────────────

    @GET("posts")
    suspend fun getPosts(
        @Query("category") category: String? = null,
        @Query("tag")      tag:      String? = null,
        @Query("page")     page:     Int     = 1,
        @Query("limit")    limit:    Int     = 20,
    ): Response<PostsPage>

    @POST("posts/{id}/like")
    suspend fun togglePostLike(@Path("id") postId: String): Response<LikeResponse>

    @POST("posts")
    suspend fun createPost(@Body request: CreatePostRequest): Response<PostDto>

    @POST("posts/{id}/report")
    suspend fun reportPost(@Path("id") postId: String, @Body request: ReportRequest): Response<Unit>

    @DELETE("posts/{id}")
    suspend fun deletePost(@Path("id") postId: String): Response<Unit>

    @GET("posts/{id}/comments")
    suspend fun getComments(@Path("id") postId: String): Response<List<CommentDto>>

    @POST("posts/{id}/comments")
    suspend fun createComment(@Path("id") postId: String, @Body request: CreateCommentRequest): Response<CommentDto>

    @POST("posts/{postId}/comments/{commentId}/like")
    suspend fun toggleCommentLike(@Path("postId") postId: String, @Path("commentId") commentId: String): Response<com.breatheonline.breathe.data.models.LikeResponse>

    /** Popular tags and posts of the last weeks, as in the website's sidebar. */
    @GET("community/sidebar")
    suspend fun getCommunitySidebar(): Response<com.breatheonline.breathe.data.models.CommunitySidebar>

    @DELETE("posts/{postId}/comments/{commentId}")
    suspend fun deleteComment(@Path("postId") postId: String, @Path("commentId") commentId: String): Response<Unit>

    // ── Globe pins ────────────────────────────────────────────────────────────

    @GET("globe")
    suspend fun getGlobePins(
        @Query("technique") technique: String? = null,
        @Query("limit")     limit:     Int     = 100,
    ): Response<List<GlobePinDto>>

    @GET("globe/stats")
    suspend fun getGlobeStats(): Response<GlobeStatsDto>

    /** One place with its photo; the list comes without photos. */
    @GET("globe/{id}")
    suspend fun getPin(@Path("id") pinId: String): Response<GlobePinDto>

    @DELETE("globe/{id}")
    suspend fun deletePin(@Path("id") pinId: String): Response<Unit>

    @POST("globe/{id}/like")
    suspend fun likePin(@Path("id") pinId: String): Response<PinLikeResponse>

    @POST("globe")
    suspend fun createPin(@Body request: CreatePinRequest): Response<GlobePinDto>

    @POST("globe/{id}/report")
    suspend fun reportPin(@Path("id") pinId: String, @Body request: ReportRequest): Response<Unit>

    // ── Moderation ────────────────────────────────────────────────────────────

    @POST("users/{id}/block")
    suspend fun blockUser(@Path("id") userId: String): Response<Unit>

    // ── Support ───────────────────────────────────────────────────────────────

    @POST("support")
    suspend fun contactSupport(@Body request: SupportRequest): Response<Unit>

    // ── Integrations ──────────────────────────────────────────────────────────

    @GET("integrations/status")
    suspend fun getIntegrationStatus(): Response<List<IntegrationStatusDto>>

    @POST("integrations/sync")
    suspend fun syncIntegrations(): Response<Unit>

    @DELETE("integrations/{provider}")
    suspend fun disconnectIntegration(@Path("provider") provider: String): Response<Unit>

    /** Daily Health Connect summaries; the server merges them into its history. */
    @POST("integrations/health-connect")
    suspend fun uploadHealthConnect(@Body data: com.breatheonline.breathe.data.health.HealthUpload): Response<Unit>

    @POST("integrations/apple-health")
    suspend fun importHealthData(@Body data: HealthConnectImportRequest): Response<Unit>
}

// Google Login Request
data class GoogleLoginRequest(
    @SerializedName("idToken")
    val accessToken: String
)
