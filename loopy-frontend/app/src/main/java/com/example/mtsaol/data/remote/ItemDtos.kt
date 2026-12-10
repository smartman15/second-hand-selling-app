package com.example.mtsaol.data.remote

import com.example.mtsaol.data.RentUnit
import com.example.mtsaol.data.RentalItem

data class CategoryDto(
    val categoryId: String,
    val categoryName: String
)

data class ItemImageDto(
    val imageId: String,
    val itemId: String,
    val imageUrl: String
)

data class ItemSpecDto(
    val specId: String? = null,
    val itemId: String? = null,
    val specName: String,
    val specValue: String
)

data class ItemOwnerDto(
    val userId: String,
    val username: String,
    val name: String,
    val createdAt: String? = null
)

data class BackendItemDto(
    val itemId: String,
    val ownerId: String,
    val categoryId: String,
    val itemName: String,
    val description: String? = null,
    val condition: String,
    val originalPrice: Double,
    val sellingPrice: Double? = null,
    val rentalPrice: Double? = null,
    val transactionType: String, // SALE | RENT | BOTH
    val itemStatus: String,      // AVAILABLE | RESERVED | RENTED | SOLD | INACTIVE
    val createdAt: String = "",
    val updatedAt: String = "",
    val category: CategoryDto? = null,
    val owner: ItemOwnerDto? = null,
    val images: List<ItemImageDto> = emptyList(),
    val specifications: List<ItemSpecDto> = emptyList()
) {
    fun toRentalItem(): RentalItem {
        val dailyPrice = (rentalPrice ?: 0.0).toLong()
        val specMap = specifications.associate { it.specName to it.specValue }
        val derivedRules = listOfNotNull(
            specMap["Minimum Duration"]?.let { "Minimum duration: $it" },
            specMap["Maximum Duration"]?.let { "Maximum duration: $it" },
            specMap["Cancellation Policy"]?.let { "Cancellation: $it" },
            specMap["Late Return Policy"]?.let { "Late return: $it" },
            specMap["Damage Liability"]?.let { "Liability: $it" },
            specMap["Special Terms"]?.let { "Special terms: $it" }
        )
        return RentalItem(
            id = itemId,
            ownerId = ownerId,
            ownerName = owner?.name ?: "Pengguna Loopy",
            ownerLocation = "",
            title = itemName,
            category = category?.categoryName ?: "Lainnya",
            description = description ?: "",
            condition = condition,
            location = "",
            pricePerHour = 0L,
            pricePerDay = dailyPrice,
            pricePerWeek = 0L,
            defaultRentUnit = RentUnit.DAY,
            stock = if (itemStatus == "AVAILABLE") 1 else 0,
            imageResName = "",
            imagePaths = images.map { it.imageUrl },
            specifications = specMap,
            includedItems = emptyList(),
            rentalRules = derivedRules,
            deliveryMethods = emptyList(),
            transactionType = transactionType,
            sellingPrice = sellingPrice?.toLong()
        )
    }
}

data class PaginatedItemsDto(
    val items: List<BackendItemDto>,
    val total: Int,
    val page: Int,
    val limit: Int
)

data class CreateItemRequest(
    val categoryId: String,
    val itemName: String,
    val description: String? = null,
    val condition: String,
    val originalPrice: Double,
    val sellingPrice: Double? = null,
    val transactionType: String = "RENT", // SALE | RENT | BOTH
    val images: List<String>? = null,
    val specifications: List<ItemSpecDto>? = null
)

data class UpdateItemRequest(
    val categoryId: String? = null,
    val itemName: String? = null,
    val description: String? = null,
    val condition: String? = null,
    val originalPrice: Double? = null,
    val sellingPrice: Double? = null,
    val transactionType: String? = null, // SALE | RENT | BOTH
    val images: List<String>? = null,
    val specifications: List<ItemSpecDto>? = null
)

data class RequestUploadUrlRequest(
    val mimeType: String,
    val fileSize: Int
)

data class SignedUploadUrlDto(
    val signedUrl: String,
    val token: String,
    val path: String,
    val publicUrl: String? = null,
    val expiresInSeconds: Int
)

data class AddItemImageRequest(
    val imageUrl: String
)
