package com.example.mtsaol.data.remote

import okhttp3.ResponseBody
import retrofit2.Call
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface ApiService {
    @GET(".")
    suspend fun healthCheck(): Response<ResponseBody>

    // Auth
    @POST("auth/register")
    suspend fun register(@Body request: RegisterRequest): Response<AuthResponseDto>

    @POST("auth/login")
    suspend fun login(@Body request: LoginRequest): Response<AuthResponseDto>

    @POST("auth/refresh")
    fun refreshTokenSync(@Body request: RefreshTokenRequest): Call<AuthTokensDto>

    @POST("auth/logout")
    suspend fun logout(): Response<Unit>

    @GET("users/me")
    suspend fun getMe(): Response<BackendUserDto>

    // Categories
    @GET("categories")
    suspend fun getCategories(): Response<List<CategoryDto>>

    // Items
    @GET("items")
    suspend fun getItems(
        @Query("page") page: Int? = null,
        @Query("limit") limit: Int? = null,
        @Query("categoryId") categoryId: String? = null,
        @Query("transactionType") transactionType: String? = null
    ): Response<PaginatedItemsDto>

    @GET("items/search")
    suspend fun searchItems(
        @Query("q") query: String? = null,
        @Query("page") page: Int? = null,
        @Query("limit") limit: Int? = null,
        @Query("categoryId") categoryId: String? = null
    ): Response<PaginatedItemsDto>

    @GET("items/me")
    suspend fun getMyItems(): Response<List<BackendItemDto>>

    @GET("items/{itemId}")
    suspend fun getItemById(@Path("itemId") itemId: String): Response<BackendItemDto>

    @POST("items")
    suspend fun createItem(@Body request: CreateItemRequest): Response<BackendItemDto>

    @PUT("items/{itemId}")
    suspend fun updateItem(
        @Path("itemId") itemId: String,
        @Body request: UpdateItemRequest
    ): Response<BackendItemDto>

    @DELETE("items/{itemId}")
    suspend fun deleteItem(@Path("itemId") itemId: String): Response<Unit>

    @POST("items/{itemId}/images/upload-url")
    suspend fun requestItemImageUploadUrl(
        @Path("itemId") itemId: String,
        @Body request: RequestUploadUrlRequest
    ): Response<SignedUploadUrlDto>

    @POST("items/{itemId}/images")
    suspend fun addItemImage(
        @Path("itemId") itemId: String,
        @Body request: AddItemImageRequest
    ): Response<ItemImageDto>

    // Maps (Nominatim & OSRM via backend)
    @GET("maps/search")
    suspend fun searchPlaces(@Query("input") input: String): Response<List<PlaceAutocompleteItemDto>>

    @GET("maps/places/{placeId}")
    suspend fun getPlaceDetails(@Path("placeId") placeId: String): Response<ResolvedPlaceDto>

    @GET("maps/geocode")
    suspend fun reverseGeocode(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double
    ): Response<ResolvedPlaceDto>

    @GET("maps/distance")
    suspend fun getDistance(
        @Query("originLat") originLat: Double,
        @Query("originLon") originLon: Double,
        @Query("destLat") destLat: Double,
        @Query("destLon") destLon: Double
    ): Response<DistanceEstimateDto>

    // Orders (Buy)
    @POST("orders")
    suspend fun createOrder(@Body request: CreateOrderRequest): Response<OrderResponseDto>

    @GET("orders/me")
    suspend fun getMyOrders(): Response<List<OrderResponseDto>>

    @GET("orders/incoming")
    suspend fun getIncomingOrders(): Response<List<OrderResponseDto>>

    @GET("orders/{orderId}")
    suspend fun getOrderById(@Path("orderId") orderId: String): Response<OrderResponseDto>

    // Rentals
    @GET("items/{itemId}/availability")
    suspend fun checkRentalAvailability(
        @Path("itemId") itemId: String,
        @Query("startDate") startDate: String,
        @Query("endDate") endDate: String
    ): Response<RentalAvailabilityDto>

    @POST("rentals")
    suspend fun createRental(@Body request: CreateRentalRequest): Response<RentalResponseDto>

    @GET("rentals/me")
    suspend fun getMyRentals(): Response<List<RentalResponseDto>>

    @GET("rentals/incoming")
    suspend fun getIncomingRentals(): Response<List<RentalResponseDto>>

    @GET("rentals/{rentalId}")
    suspend fun getRentalById(@Path("rentalId") rentalId: String): Response<RentalResponseDto>

    // Payments
    @POST("payments/proof-upload-url")
    suspend fun requestPaymentProofUploadUrl(
        @Body request: RequestPaymentProofUploadUrlRequest
    ): Response<SignedUploadUrlDto>

    @POST("payments")
    suspend fun submitPayment(@Body request: CreatePaymentRequest): Response<PaymentResponseDto>

    @GET("payments/me")
    suspend fun getMyPayments(): Response<List<PaymentResponseDto>>

    // Cancellations
    @POST("cancellations")
    suspend fun createCancellation(@Body request: CreateCancellationRequest): Response<CancellationResponseDto>

    @GET("cancellations/me")
    suspend fun getMyCancellations(): Response<List<CancellationResponseDto>>

    // Extensions
    @POST("rentals/{rentalId}/extensions")
    suspend fun requestExtension(
        @Path("rentalId") rentalId: String,
        @Body request: CreateExtensionRequest
    ): Response<ExtensionResponseDto>

    @GET("rentals/{rentalId}/extensions")
    suspend fun getRentalExtensions(@Path("rentalId") rentalId: String): Response<List<ExtensionResponseDto>>

    @retrofit2.http.PATCH("extensions/{extensionId}/decision")
    suspend fun decideExtension(
        @Path("extensionId") extensionId: String,
        @Body request: DecideExtensionRequest
    ): Response<ExtensionResponseDto>

    // Reviews
    @POST("reviews")
    suspend fun createReview(@Body request: CreateReviewRequest): Response<ReviewResponseDto>

    @GET("items/{itemId}/reviews")
    suspend fun getItemReviews(@Path("itemId") itemId: String): Response<ItemReviewsSummaryDto>

    @GET("users/me/reviews")
    suspend fun getMyReviews(): Response<List<ReviewResponseDto>>

    // Penalties
    @GET("rentals/{rentalId}/penalty")
    suspend fun getRentalPenalty(@Path("rentalId") rentalId: String): Response<RentalPenaltySummaryDto>

    @POST("rentals/{rentalId}/penalty/payment")
    suspend fun payPenalty(
        @Path("rentalId") rentalId: String,
        @Body request: PayPenaltyRequest
    ): Response<PaymentResponseDto>

    // Transaction Completion
    @POST("orders/{orderId}/confirm-received")
    suspend fun confirmOrderReceived(@Path("orderId") orderId: String): Response<ResponseBody>

    @POST("rentals/{rentalId}/confirm-received")
    suspend fun confirmRentalReceived(@Path("rentalId") rentalId: String): Response<ResponseBody>

    @POST("rentals/{rentalId}/confirm-return")
    suspend fun confirmRentalReturn(@Path("rentalId") rentalId: String): Response<ResponseBody>
}
