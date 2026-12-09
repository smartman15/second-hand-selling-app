package com.example.mtsaol.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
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
import com.example.mtsaol.data.remote.CancellationResponseDto
import com.example.mtsaol.data.remote.CategoryDto
import com.example.mtsaol.data.remote.CreateItemRequest
import com.example.mtsaol.data.remote.ExtensionResponseDto
import com.example.mtsaol.data.remote.ItemReviewsSummaryDto
import com.example.mtsaol.data.remote.NetworkResult
import com.example.mtsaol.data.remote.OrderResponseDto
import com.example.mtsaol.data.remote.PaymentResponseDto
import com.example.mtsaol.data.remote.RentalPenaltySummaryDto
import com.example.mtsaol.data.remote.RentalResponseDto
import com.example.mtsaol.data.remote.ReviewResponseDto
import com.example.mtsaol.data.remote.UpdateItemRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class ActiveMode {
    BUYER,
    OWNER
}

sealed class StartupAuthState {
    data object Loading : StartupAuthState()
    data object Authenticated : StartupAuthState()
    data object Unauthenticated : StartupAuthState()
}

sealed class ItemSubmitResult {
    data class Success(val item: RentalItem) : ItemSubmitResult()
    data class PartialSuccess(val item: RentalItem, val imageErrors: List<String>) : ItemSubmitResult()
    data class Failure(val message: String) : ItemSubmitResult()
}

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
    val categories: StateFlow<List<CategoryDto>> = appRepository.categories
    val items: StateFlow<List<RentalItem>> = appRepository.items
    val myItems: StateFlow<List<RentalItem>> = appRepository.myItems
    val isLoadingItems: StateFlow<Boolean> = appRepository.isLoadingItems
    val itemsError: StateFlow<String?> = appRepository.itemsError
    val totalItemsCount: StateFlow<Int> = appRepository.totalItemsCount
    val myOrders: StateFlow<List<OrderResponseDto>> = appRepository.myOrders
    val incomingOrders: StateFlow<List<OrderResponseDto>> = appRepository.incomingOrders
    val myRentals: StateFlow<List<RentalResponseDto>> = appRepository.myRentals
    val incomingRentals: StateFlow<List<RentalResponseDto>> = appRepository.incomingRentals
    val myCancellations: StateFlow<List<CancellationResponseDto>> = appRepository.myCancellations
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

    private val modePrefs = application.getSharedPreferences("loopy_mode_prefs", android.content.Context.MODE_PRIVATE)
    private val _activeMode = MutableStateFlow(
        runCatching {
            ActiveMode.valueOf(modePrefs.getString("active_mode", ActiveMode.BUYER.name) ?: ActiveMode.BUYER.name)
        }.getOrDefault(ActiveMode.BUYER)
    )
    val activeMode: StateFlow<ActiveMode> = _activeMode.asStateFlow()

    private val _startupAuthState = MutableStateFlow<StartupAuthState>(StartupAuthState.Loading)
    val startupAuthState: StateFlow<StartupAuthState> = _startupAuthState.asStateFlow()

    private var hasLoadedInitialMarketplace = false

    init {
        if (authRepository.hasActiveToken()) {
            viewModelScope.launch {
                val res = authRepository.fetchCurrentUser()
                if (res is AuthResult.Success) {
                    _startupAuthState.value = StartupAuthState.Authenticated
                    loadInitialMarketplaceData()
                } else {
                    _startupAuthState.value = StartupAuthState.Unauthenticated
                }
            }
        } else {
            _startupAuthState.value = StartupAuthState.Unauthenticated
        }
    }

    private fun loadInitialMarketplaceData() {
        if (hasLoadedInitialMarketplace) return
        hasLoadedInitialMarketplace = true
        viewModelScope.launch {
            appRepository.fetchCategories()
            appRepository.fetchItems()
        }
    }

    fun register(
        fullName: String,
        email: String,
        phone: String,
        location: String,
        password: String,
        confirmPassword: String
    ): AuthResult = authRepository.register(fullName, email, phone, location, password, confirmPassword)

    fun registerRemote(
        fullName: String,
        email: String,
        password: String,
        confirmPassword: String,
        onResult: (AuthResult) -> Unit
    ) {
        viewModelScope.launch {
            val result = authRepository.registerRemote(
                fullName = fullName,
                email = email,
                password = password,
                confirmPassword = confirmPassword
            )
            onResult(result)
        }
    }

    fun login(email: String, password: String): AuthResult = authRepository.login(email, password)

    fun loginRemote(
        identifier: String,
        password: String,
        onResult: (AuthResult) -> Unit
    ) {
        viewModelScope.launch {
            val result = authRepository.loginRemote(identifier = identifier, password = password)
            if (result is AuthResult.Success) {
                _startupAuthState.value = StartupAuthState.Authenticated
                loadInitialMarketplaceData()
            }
            onResult(result)
        }
    }

    fun setActiveMode(mode: ActiveMode) {
        _activeMode.value = mode
        modePrefs.edit().putString("active_mode", mode.name).apply()
        if (mode == ActiveMode.OWNER) {
            fetchMyItems()
        }
    }

    fun fetchCategories() {
        viewModelScope.launch {
            appRepository.fetchCategories()
        }
    }

    fun fetchItems(
        page: Int? = null,
        limit: Int? = null,
        categoryId: String? = null,
        transactionType: String? = null
    ) {
        viewModelScope.launch {
            appRepository.fetchItems(
                page = page,
                limit = limit,
                categoryId = categoryId,
                transactionType = transactionType
            )
        }
    }

    fun fetchMyItems() {
        viewModelScope.launch {
            appRepository.fetchMyItems()
        }
    }

    fun createItemRemote(
        request: CreateItemRequest,
        onResult: (NetworkResult<RentalItem>) -> Unit = {}
    ) {
        viewModelScope.launch {
            val result = appRepository.createItemRemote(request)
            onResult(result)
        }
    }

    fun createItemWithImages(
        request: CreateItemRequest,
        localFilePaths: List<String>,
        onResult: (ItemSubmitResult) -> Unit
    ) {
        viewModelScope.launch {
            when (val createRes = appRepository.createItemRemote(request)) {
                is NetworkResult.Error -> {
                    onResult(ItemSubmitResult.Failure(createRes.message))
                }
                is NetworkResult.Success -> {
                    val createdItem = createRes.data
                    if (localFilePaths.isEmpty()) {
                        onResult(ItemSubmitResult.Success(createdItem))
                        return@launch
                    }

                    val uploadSummary = appRepository.uploadItemImages(
                        itemId = createdItem.id,
                        localFilePaths = localFilePaths
                    )
                    val updatedItem = appRepository.items.value.find { it.id == createdItem.id } ?: createdItem
                    if (uploadSummary.hasErrors) {
                        onResult(ItemSubmitResult.PartialSuccess(updatedItem, uploadSummary.errors))
                    } else {
                        onResult(ItemSubmitResult.Success(updatedItem))
                    }
                }
            }
        }
    }

    fun updateItemWithImages(
        itemId: String,
        request: UpdateItemRequest,
        newLocalFilePaths: List<String>,
        onResult: (ItemSubmitResult) -> Unit
    ) {
        viewModelScope.launch {
            when (val updateRes = appRepository.updateItemRemote(itemId, request)) {
                is NetworkResult.Error -> {
                    onResult(ItemSubmitResult.Failure(updateRes.message))
                }
                is NetworkResult.Success -> {
                    val updatedItem = updateRes.data
                    if (newLocalFilePaths.isEmpty()) {
                        onResult(ItemSubmitResult.Success(updatedItem))
                        return@launch
                    }

                    val uploadSummary = appRepository.uploadItemImages(
                        itemId = itemId,
                        localFilePaths = newLocalFilePaths
                    )
                    val syncedItem = appRepository.items.value.find { it.id == itemId } ?: updatedItem
                    if (uploadSummary.hasErrors) {
                        onResult(ItemSubmitResult.PartialSuccess(syncedItem, uploadSummary.errors))
                    } else {
                        onResult(ItemSubmitResult.Success(syncedItem))
                    }
                }
            }
        }
    }

    fun updateItemRemote(
        itemId: String,
        request: UpdateItemRequest,
        onResult: (NetworkResult<RentalItem>) -> Unit = {}
    ) {
        viewModelScope.launch {
            val result = appRepository.updateItemRemote(itemId, request)
            onResult(result)
        }
    }

    fun deleteItemRemote(
        itemId: String,
        onResult: (NetworkResult<Unit>) -> Unit = {}
    ) {
        viewModelScope.launch {
            val result = appRepository.deleteItemRemote(itemId)
            onResult(result)
        }
    }

    fun clearItemsError() = appRepository.clearItemsError()

    fun fetchBuyerTransactions() {
        viewModelScope.launch { appRepository.fetchBuyerTransactions() }
    }

    fun fetchOwnerTransactions() {
        viewModelScope.launch { appRepository.fetchOwnerTransactions() }
    }

    fun createOrderRemote(
        itemId: String,
        shippingAddress: String?,
        onResult: (NetworkResult<OrderResponseDto>) -> Unit
    ) {
        viewModelScope.launch {
            onResult(appRepository.createOrderRemote(itemId, shippingAddress))
        }
    }

    fun createRentalRemote(
        itemId: String,
        startDate: String,
        endDate: String,
        shippingAddress: String?,
        onResult: (NetworkResult<RentalResponseDto>) -> Unit
    ) {
        viewModelScope.launch {
            onResult(appRepository.createRentalRemote(itemId, startDate, endDate, shippingAddress))
        }
    }

    fun submitPaymentWithProof(
        orderId: String? = null,
        rentalId: String? = null,
        paymentMethod: String,
        paymentAmount: Double,
        localFilePath: String,
        onResult: (NetworkResult<PaymentResponseDto>) -> Unit
    ) {
        viewModelScope.launch {
            onResult(
                appRepository.submitPaymentWithProof(
                    orderId = orderId,
                    rentalId = rentalId,
                    paymentMethod = paymentMethod,
                    paymentAmount = paymentAmount,
                    localFilePath = localFilePath
                )
            )
        }
    }

    fun createCancellationRemote(
        orderId: String? = null,
        rentalId: String? = null,
        reason: String,
        onResult: (NetworkResult<CancellationResponseDto>) -> Unit
    ) {
        viewModelScope.launch {
            onResult(appRepository.createCancellationRemote(orderId, rentalId, reason))
        }
    }

    fun requestExtensionRemote(
        rentalId: String,
        requestedEndDate: String,
        onResult: (NetworkResult<ExtensionResponseDto>) -> Unit
    ) {
        viewModelScope.launch {
            onResult(appRepository.requestExtensionRemote(rentalId, requestedEndDate))
        }
    }

    fun decideExtensionRemote(
        extensionId: String,
        decision: String,
        onResult: (NetworkResult<ExtensionResponseDto>) -> Unit
    ) {
        viewModelScope.launch {
            onResult(appRepository.decideExtensionRemote(extensionId, decision))
        }
    }

    fun fetchItemById(
        itemId: String,
        onResult: (NetworkResult<RentalItem>) -> Unit
    ) {
        viewModelScope.launch {
            onResult(appRepository.fetchItemById(itemId))
        }
    }

    fun fetchItemReviews(
        itemId: String,
        onResult: (NetworkResult<ItemReviewsSummaryDto>) -> Unit
    ) {
        viewModelScope.launch {
            onResult(appRepository.fetchItemReviews(itemId))
        }
    }

    fun fetchMyReviews(
        onResult: (NetworkResult<List<ReviewResponseDto>>) -> Unit
    ) {
        viewModelScope.launch {
            onResult(appRepository.fetchMyReviews())
        }
    }

    fun submitReviewRemote(
        orderId: String? = null,
        rentalId: String? = null,
        rating: Int,
        reviewDesc: String?,
        onResult: (NetworkResult<ReviewResponseDto>) -> Unit
    ) {
        viewModelScope.launch {
            onResult(appRepository.submitReviewRemote(orderId, rentalId, rating, reviewDesc))
        }
    }

    fun fetchRentalPenalty(
        rentalId: String,
        onResult: (NetworkResult<RentalPenaltySummaryDto>) -> Unit
    ) {
        viewModelScope.launch {
            onResult(appRepository.fetchRentalPenalty(rentalId))
        }
    }

    fun payPenaltyWithProof(
        rentalId: String,
        paymentMethod: String,
        localFilePath: String,
        onResult: (NetworkResult<PaymentResponseDto>) -> Unit
    ) {
        viewModelScope.launch {
            onResult(appRepository.payPenaltyWithProof(rentalId, paymentMethod, localFilePath))
        }
    }

    fun confirmOrderReceivedRemote(orderId: String, onResult: (NetworkResult<Unit>) -> Unit) {
        viewModelScope.launch { onResult(appRepository.confirmOrderReceivedRemote(orderId)) }
    }

    fun confirmRentalReceivedRemote(rentalId: String, onResult: (NetworkResult<Unit>) -> Unit) {
        viewModelScope.launch { onResult(appRepository.confirmRentalReceivedRemote(rentalId)) }
    }

    fun confirmRentalReturnRemote(rentalId: String, onResult: (NetworkResult<Unit>) -> Unit) {
        viewModelScope.launch { onResult(appRepository.confirmRentalReturnRemote(rentalId)) }
    }

    fun updateProfile(fullName: String, phone: String, location: String, bio: String): AuthResult =
        authRepository.updateProfile(fullName, phone, location, bio)

    fun logout() {
        hasLoadedInitialMarketplace = false
        _startupAuthState.value = StartupAuthState.Unauthenticated
        viewModelScope.launch {
            authRepository.logoutRemote()
        }
    }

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