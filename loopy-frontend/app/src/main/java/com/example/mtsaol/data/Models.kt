package com.example.mtsaol.data

import java.util.UUID

enum class OrderStatus(val label: String) {
    PENDING("Awaiting Approval"),
    APPROVED("Awaiting Payment"),
    REJECTED("Rejected"),
    PAID("Active Rental"),
    COMPLETED("Completed"),
    CANCELLED("Cancelled")
}

enum class RentUnit(val label: String, val suffix: String) {
    HOUR("Per Hour", "/hr"),
    DAY("Per Day", "/day"),
    WEEK("Per Week", "/week")
}

data class UserAccount(
    val id: String = UUID.randomUUID().toString(),
    val fullName: String,
    val email: String,
    val phone: String = "",
    val location: String = "Jakarta Selatan",
    val bio: String = "",
    val passwordHash: String = "",
    val passwordSalt: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

data class ReviewItem(
    val id: String = UUID.randomUUID().toString(),
    val itemId: String,
    val orderId: String = "",
    val reviewerId: String,
    val reviewerName: String,
    val rating: Int,
    val comment: String,
    val createdAt: Long = System.currentTimeMillis()
)

data class RentalItem(
    val id: String = UUID.randomUUID().toString(),
    val ownerId: String,
    val ownerName: String,
    val ownerLocation: String,
    val title: String,
    val category: String,
    val description: String,
    val condition: String = "Like New",
    val location: String,
    val pricePerHour: Long = 0L,
    val pricePerDay: Long = 0L,
    val pricePerWeek: Long = 0L,
    val defaultRentUnit: RentUnit = RentUnit.DAY,
    val stock: Int = 1,
    val imageResName: String = "",
    val imagePaths: List<String> = emptyList(),
    val specifications: Map<String, String> = emptyMap(),
    val includedItems: List<String> = emptyList(),
    val rentalRules: List<String> = emptyList(),
    val deliveryMethods: List<String> = listOf("Self Pickup", "Courier Delivery"),
    val availableFromMillis: Long = System.currentTimeMillis(),
    val availableUntilMillis: Long = System.currentTimeMillis() + 365L * 24 * 60 * 60 * 1000,
    val minRentDuration: Int = 1,
    val maxRentDuration: Int = 30,
    val transactionType: String = "RENT",
    val sellingPrice: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
) {
    fun effectivePrice(unit: RentUnit = defaultRentUnit): Long {
        return when (unit) {
            RentUnit.HOUR -> if (pricePerHour > 0) pricePerHour else (pricePerDay / 8).coerceAtLeast(10000L)
            RentUnit.DAY -> if (pricePerDay > 0) pricePerDay else pricePerHour * 8
            RentUnit.WEEK -> if (pricePerWeek > 0) pricePerWeek else pricePerDay * 6
        }
    }
}

data class RentalOrder(
    val id: String = "ORD-${System.currentTimeMillis().toString().takeLast(6)}",
    val itemId: String,
    val itemTitle: String,
    val itemCategory: String,
    val itemImageResName: String = "",
    val itemImagePath: String = "",
    val renterId: String,
    val renterName: String,
    val ownerId: String,
    val ownerName: String,
    val rentUnit: RentUnit = RentUnit.DAY,
    val startDateMillis: Long,
    val endDateMillis: Long,
    val durationCount: Int,
    val quantity: Int = 1,
    val unitPrice: Long,
    val subtotal: Long,
    val serviceFee: Long,
    val totalPrice: Long,
    val deliveryMethod: String = "Self Pickup",
    val deliveryAddress: String = "",
    val notes: String = "",
    val paymentMethod: String = "",
    val virtualAccountNumber: String = "",
    val isPaid: Boolean = false,
    val paidAtMillis: Long? = null,
    val status: OrderStatus = OrderStatus.PENDING,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    val createdAtMillis: Long get() = createdAt
}

data class AppNotification(
    val id: String = UUID.randomUUID().toString(),
    val userId: String,
    val title: String,
    val message: String,
    val isRead: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)