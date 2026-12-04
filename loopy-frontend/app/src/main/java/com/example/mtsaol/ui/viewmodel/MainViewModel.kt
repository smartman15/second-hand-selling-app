package com.example.mtsaol.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import com.example.mtsaol.data.AppNotification
import com.example.mtsaol.data.AppRepository
import com.example.mtsaol.data.AuthRepository
import com.example.mtsaol.data.AuthResult
import com.example.mtsaol.data.OrderStatus
import com.example.mtsaol.data.RentUnit
import com.example.mtsaol.data.RentalItem
import com.example.mtsaol.data.RentalOrder
import com.example.mtsaol.data.ReviewItem
import com.example.mtsaol.data.UserAccount
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class PendingCheckoutDraft(
    val itemId: String,
    val rentUnit: RentUnit,
    val startDateMillis: Long,
    val endDateMillis: Long,
    val durationCount: Int,
    val quantity: Int
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    val authRepository = AuthRepository.getInstance(application)
    val appRepository = AppRepository.getInstance(application)

    val currentUser: StateFlow<UserAccount?> = authRepository.currentUser
    val items: StateFlow<List<RentalItem>> = appRepository.items
    val orders: StateFlow<List<RentalOrder>> = appRepository.orders
    val reviews: StateFlow<List<ReviewItem>> = appRepository.reviews
    val favoriteIds: StateFlow<Set<String>> = appRepository.favoriteIds
    val recentSearches: StateFlow<List<String>> = appRepository.recentSearches
    val notifications: StateFlow<List<AppNotification>> = appRepository.notifications

    private val _selectedCategoryFilter = MutableStateFlow("All")
    val selectedCategoryFilter: StateFlow<String> = _selectedCategoryFilter.asStateFlow()

    private val _exploreQuery = MutableStateFlow("")
    val exploreQuery: StateFlow<String> = _exploreQuery.asStateFlow()

    val exploreCategory: StateFlow<String> = _selectedCategoryFilter.asStateFlow()

    private val _exploreMaxPrice = MutableStateFlow<Double?>(null)
    val exploreMaxPrice: StateFlow<Double?> = _exploreMaxPrice.asStateFlow()

    private val _exploreOnlyAvailable = MutableStateFlow(false)
    val exploreOnlyAvailable: StateFlow<Boolean> = _exploreOnlyAvailable.asStateFlow()

    private val _exploreSort = MutableStateFlow("Paling Sesuai")
    val exploreSort: StateFlow<String> = _exploreSort.asStateFlow()

    private val _checkoutDraft = MutableStateFlow<PendingCheckoutDraft?>(null)
    val checkoutDraft: StateFlow<PendingCheckoutDraft?> = _checkoutDraft.asStateFlow()

    fun setCategoryFilter(category: String) {
        _selectedCategoryFilter.value = category
    }

    fun setExploreQuery(query: String) {
        _exploreQuery.value = query
    }

    fun setExploreCategory(category: String) {
        _selectedCategoryFilter.value = category
    }

    fun setExploreMaxPrice(maxPrice: Double?) {
        _exploreMaxPrice.value = maxPrice
    }

    fun setExploreOnlyAvailable(onlyAvailable: Boolean) {
        _exploreOnlyAvailable.value = onlyAvailable
    }

    fun setExploreSort(sortOption: String) {
        _exploreSort.value = sortOption
    }

    fun clearExploreFilters() {
        _exploreQuery.value = ""
        _selectedCategoryFilter.value = "All"
        _exploreMaxPrice.value = null
        _exploreOnlyAvailable.value = false
        _exploreSort.value = "Paling Sesuai"
    }

    fun setCheckoutDraft(draft: PendingCheckoutDraft) {
        _checkoutDraft.value = draft
    }

    fun register(
        fullName: String,
        email: String,
        phone: String,
        location: String,
        password: String,
        confirmPassword: String
    ): AuthResult = authRepository.register(fullName, email, phone, location, password, confirmPassword)

    fun login(email: String, password: String): AuthResult = authRepository.login(email, password)

    fun updateProfile(fullName: String, phone: String, location: String, bio: String): AuthResult =
        authRepository.updateProfile(fullName, phone, location, bio)

    fun logout() = authRepository.logout()

    fun persistImage(uri: Uri): String? = appRepository.persistImageUri(uri)

    fun addItem(item: RentalItem) = appRepository.addItem(item)

    fun updateItem(item: RentalItem) = appRepository.updateItem(item)

    fun deleteItem(itemId: String): Boolean {
        val uid = currentUser.value?.id ?: return false
        return appRepository.deleteItem(itemId, uid)
    }

    fun toggleFavorite(itemId: String) = appRepository.toggleFavorite(itemId)

    fun addRecentSearch(query: String) = appRepository.addRecentSearch(query)

    fun clearRecentSearches() = appRepository.clearRecentSearches()

    fun createRentalOrder(
        item: RentalItem,
        rentUnit: RentUnit,
        startDateMillis: Long,
        endDateMillis: Long,
        durationCount: Int,
        quantity: Int,
        deliveryMethod: String,
        deliveryAddress: String,
        notes: String
    ): Result<RentalOrder> {
        val user = currentUser.value ?: return Result.failure(IllegalStateException("Silakan login terlebih dahulu."))
        return appRepository.createRentalOrder(
            item = item,
            renter = user,
            rentUnit = rentUnit,
            startDateMillis = startDateMillis,
            endDateMillis = endDateMillis,
            durationCount = durationCount,
            quantity = quantity,
            deliveryMethod = deliveryMethod,
            deliveryAddress = deliveryAddress,
            notes = notes
        )
    }

    fun updateOrderStatus(orderId: String, newStatus: OrderStatus): Result<RentalOrder> {
        val uid = currentUser.value?.id ?: return Result.failure(IllegalStateException("Sesi login tidak valid."))
        return appRepository.updateOrderStatus(orderId, newStatus, uid)
    }

    fun selectPaymentMethod(orderId: String, method: String): RentalOrder? =
        appRepository.selectPaymentMethod(orderId, method)

    fun confirmDemoPayment(orderId: String): Result<RentalOrder> =
        appRepository.confirmDemoPayment(orderId)

    fun confirmPayment(orderId: String, method: String) {
        selectPaymentMethod(orderId, method)
        confirmDemoPayment(orderId)
    }

    fun publishOrUpdateItem(
        existingItemId: String?,
        title: String,
        category: String,
        condition: String,
        description: String,
        pricePerHour: Long,
        pricePerDay: Long,
        pricePerWeek: Long?,
        defaultRentUnit: RentUnit,
        stock: Int,
        location: String,
        imageResName: String,
        imagePaths: List<String>,
        specifications: Map<String, String>,
        includedItems: List<String>,
        rentalRules: List<String>
    ) {
        val user = currentUser.value
        val ownerId = user?.id ?: "guest_user"
        val ownerName = user?.fullName ?: "Pemilik Loopy"
        val ownerLocation = user?.location ?: location

        val targetId = existingItemId ?: java.util.UUID.randomUUID().toString()
        val item = RentalItem(
            id = targetId,
            ownerId = ownerId,
            ownerName = ownerName,
            ownerLocation = ownerLocation,
            title = title,
            category = category,
            condition = condition,
            description = description,
            location = location,
            pricePerHour = pricePerHour,
            pricePerDay = pricePerDay,
            pricePerWeek = pricePerWeek ?: 0L,
            defaultRentUnit = defaultRentUnit,
            stock = stock,
            imageResName = imageResName,
            imagePaths = imagePaths,
            specifications = specifications,
            includedItems = includedItems,
            rentalRules = rentalRules
        )

        if (existingItemId != null) {
            updateItem(item)
        } else {
            addItem(item)
        }
    }

    fun addReview(itemId: String, rating: Int, comment: String): Result<ReviewItem> {
        val user = currentUser.value ?: return Result.failure(IllegalStateException("Silakan login terlebih dahulu."))
        return appRepository.addReview(itemId, user, rating, comment)
    }

    // Tambahkan fungsi ini di dalam MainViewModel.kt:
    fun ensureIncomingRentalRequests() {
        val user = currentUser.value ?: return
        val existingIncoming = orders.value.any { it.ownerId == user.id }
        if (existingIncoming) return

        val targetItems = items.value.filter { it.ownerId == user.id }.ifEmpty { items.value.take(2) }
        val renters = listOf("Ayu Rahma", "Dimas Saputra", "Sinta Maharani")
        val now = System.currentTimeMillis()
        val dayMs = 86_400_000L

        targetItems.take(2).forEachIndexed { idx, item ->
            val sampleOrder = RentalOrder(
                itemId = item.id,
                itemTitle = item.title,
                itemCategory = item.category,
                itemImageResName = item.imageResName,
                itemImagePath = item.imagePaths.firstOrNull().orEmpty(),
                renterId = "renter_random_${idx + 1}",
                renterName = renters[idx % renters.size],
                ownerId = user.id,
                ownerName = user.fullName,
                rentUnit = RentUnit.DAY,
                startDateMillis = now + dayMs,
                endDateMillis = now + (dayMs * (2 + idx)),
                durationCount = 2 + idx,
                quantity = 1,
                unitPrice = item.effectivePrice(),
                subtotal = item.effectivePrice() * (2 + idx),
                serviceFee = 10000L,
                totalPrice = (item.effectivePrice() * (2 + idx)) + 10000L,
                deliveryMethod = "Self Pickup",
                deliveryAddress = user.location.ifBlank { "Palmerah, Jakarta Barat" },
                notes = "Mohon konfirmasi ketersediaan unit ya kak.",
                status = OrderStatus.PENDING
            )
            appRepository.insertIncomingDemoOrder(sampleOrder)
        }
    }
}