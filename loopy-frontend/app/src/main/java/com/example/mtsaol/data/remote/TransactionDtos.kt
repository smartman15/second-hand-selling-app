package com.example.mtsaol.data.remote

data class CreateOrderRequest(
    val itemId: String,
    val shippingAddress: String? = null
)

data class OrderResponseDto(
    val orderId: String,
    val itemId: String,
    val buyerId: String,
    val ownerId: String,
    val shippingAddress: String = "",
    val orderPrice: Double = 0.0,
    val totalPayment: Double = 0.0,
    val orderStatus: String = "PENDING_PAYMENT",
    val paymentDeadline: String? = null,
    val meetupAddress: String? = null,
    val meetupStatus: String? = null,
    val createdAt: String = ""
)

data class RentalAvailabilityDto(
    val itemId: String,
    val available: Boolean,
    val reason: String? = null
)

data class CreateRentalRequest(
    val itemId: String,
    val startDate: String,
    val endDate: String,
    val shippingAddress: String? = null
)

data class RentalResponseDto(
    val rentalId: String,
    val itemId: String,
    val renterId: String,
    val ownerId: String,
    val startDate: String,
    val endDate: String,
    val rentalPrice: Double = 0.0,
    val totalPayment: Double = 0.0,
    val shippingAddress: String = "",
    val rentalStatus: String = "PENDING_PAYMENT",
    val paymentDeadline: String? = null,
    val meetupAddress: String? = null,
    val meetupStatus: String? = null,
    val createdAt: String = ""
)

data class RequestPaymentProofUploadUrlRequest(
    val mimeType: String,
    val fileSize: Int,
    val orderId: String? = null,
    val rentalId: String? = null,
    val rentalExtensionId: String? = null
)

data class CreatePaymentRequest(
    val orderId: String? = null,
    val rentalId: String? = null,
    val rentalExtensionId: String? = null,
    val paymentMethod: String,
    val paymentAmount: Double,
    val proofUrl: String
)

data class PaymentResponseDto(
    val paymentId: String,
    val orderId: String? = null,
    val rentalId: String? = null,
    val paymentMethod: String,
    val paymentAmount: Double,
    val proofUrl: String? = null,
    val paymentStatus: String,
    val createdAt: String = ""
)

data class CreateCancellationRequest(
    val orderId: String? = null,
    val rentalId: String? = null,
    val cancellationReason: String
)

data class CancellationResponseDto(
    val cancellationId: String,
    val orderId: String? = null,
    val rentalId: String? = null,
    val userId: String,
    val cancellationReason: String,
    val requestStatus: String,
    val createdAt: String = ""
)

data class CreateExtensionRequest(
    val requestedEndDate: String
)

data class DecideExtensionRequest(
    val decision: String // "APPROVED" | "REJECTED"
)

data class ExtensionResponseDto(
    val extensionId: String,
    val rentalId: String,
    val renterId: String,
    val requestedEndDate: String,
    val additionalCost: Double = 0.0,
    val extensionStatus: String,
    val createdAt: String = ""
)

data class CreateReviewRequest(
    val orderId: String? = null,
    val rentalId: String? = null,
    val rating: Int,
    val reviewDesc: String? = null
)

data class ReviewUserDto(
    val userId: String,
    val username: String,
    val name: String
)

data class ReviewResponseDto(
    val reviewId: String,
    val userId: String,
    val orderId: String? = null,
    val rentalId: String? = null,
    val rating: Int,
    val reviewDesc: String? = null,
    val createdAt: String = "",
    val user: ReviewUserDto? = null
)

data class ItemReviewsSummaryDto(
    val itemId: String,
    val averageRating: Double = 0.0,
    val totalReviews: Int = 0,
    val reviews: List<ReviewResponseDto> = emptyList()
)

data class PenaltyItemDto(
    val penaltyId: String,
    val rentalId: String,
    val lateHours: Int = 0,
    val penaltyPercentage: Double = 0.0,
    val penaltyAmount: Double = 0.0,
    val paymentStatus: String = "UNPAID",
    val paidAt: String? = null
)

data class RentalPenaltySummaryDto(
    val rentalId: String,
    val rentalStatus: String = "",
    val isCurrentlyOverdue: Boolean = false,
    val estimatedLateHours: Int = 0,
    val estimatedPenaltyAmount: Double = 0.0,
    val totalUnpaidAmount: Double = 0.0,
    val penalties: List<PenaltyItemDto> = emptyList()
)

data class PayPenaltyRequest(
    val paymentMethod: String,
    val proofUrl: String
)
