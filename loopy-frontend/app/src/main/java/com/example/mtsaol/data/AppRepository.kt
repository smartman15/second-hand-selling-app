package com.example.mtsaol.data

import android.content.Context
import android.net.Uri
import com.example.mtsaol.data.remote.AddItemImageRequest
import com.example.mtsaol.data.remote.CancellationResponseDto
import com.example.mtsaol.data.remote.CategoryDto
import com.example.mtsaol.data.remote.CreateCancellationRequest
import com.example.mtsaol.data.remote.CreateExtensionRequest
import com.example.mtsaol.data.remote.CreateItemRequest
import com.example.mtsaol.data.remote.CreateOrderRequest
import com.example.mtsaol.data.remote.CreatePaymentRequest
import com.example.mtsaol.data.remote.CreateRentalRequest
import com.example.mtsaol.data.remote.CreateReviewRequest
import com.example.mtsaol.data.remote.DecideExtensionRequest
import com.example.mtsaol.data.remote.ExtensionResponseDto
import com.example.mtsaol.data.remote.ItemReviewsSummaryDto
import com.example.mtsaol.data.remote.NetworkModule
import com.example.mtsaol.data.remote.NetworkResult
import com.example.mtsaol.data.remote.OrderResponseDto
import com.example.mtsaol.data.remote.PayPenaltyRequest
import com.example.mtsaol.data.remote.PaymentResponseDto
import com.example.mtsaol.data.remote.RentalPenaltySummaryDto
import com.example.mtsaol.data.remote.RentalResponseDto
import com.example.mtsaol.data.remote.RequestPaymentProofUploadUrlRequest
import com.example.mtsaol.data.remote.RequestUploadUrlRequest
import com.example.mtsaol.data.remote.ReviewResponseDto
import com.example.mtsaol.data.remote.UpdateItemRequest
import com.example.mtsaol.data.remote.safeApiCall
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import java.util.concurrent.TimeUnit
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.text.NumberFormat
import java.util.Locale
import java.util.UUID

fun saveUriToInternalStorage(context: Context, uri: Uri): String? {
    return AppRepository.getInstance(context).persistImageUri(uri)
}

data class ItemImageUploadSummary(
    val uploadedUrls: List<String>,
    val errors: List<String>
) {
    val hasErrors: Boolean get() = errors.isNotEmpty()
}

class AppRepository private constructor(private val context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val apiService = NetworkModule.apiService
    private val storageUploadClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(60L, TimeUnit.SECONDS)
            .readTimeout(60L, TimeUnit.SECONDS)
            .writeTimeout(60L, TimeUnit.SECONDS)
            .build()
    }

    private val _categories = MutableStateFlow<List<CategoryDto>>(emptyList())
    val categories: StateFlow<List<CategoryDto>> = _categories.asStateFlow()

    private val _items = MutableStateFlow<List<RentalItem>>(emptyList())
    val items: StateFlow<List<RentalItem>> = _items.asStateFlow()

    private val _myItems = MutableStateFlow<List<RentalItem>>(emptyList())
    val myItems: StateFlow<List<RentalItem>> = _myItems.asStateFlow()

    private val _isLoadingItems = MutableStateFlow(false)
    val isLoadingItems: StateFlow<Boolean> = _isLoadingItems.asStateFlow()

    private val _itemsError = MutableStateFlow<String?>(null)
    val itemsError: StateFlow<String?> = _itemsError.asStateFlow()

    private val _totalItemsCount = MutableStateFlow(0)
    val totalItemsCount: StateFlow<Int> = _totalItemsCount.asStateFlow()

    private val _myOrders = MutableStateFlow<List<OrderResponseDto>>(emptyList())
    val myOrders: StateFlow<List<OrderResponseDto>> = _myOrders.asStateFlow()

    private val _incomingOrders = MutableStateFlow<List<OrderResponseDto>>(emptyList())
    val incomingOrders: StateFlow<List<OrderResponseDto>> = _incomingOrders.asStateFlow()

    private val _myRentals = MutableStateFlow<List<RentalResponseDto>>(emptyList())
    val myRentals: StateFlow<List<RentalResponseDto>> = _myRentals.asStateFlow()

    private val _incomingRentals = MutableStateFlow<List<RentalResponseDto>>(emptyList())
    val incomingRentals: StateFlow<List<RentalResponseDto>> = _incomingRentals.asStateFlow()

    private val _myCancellations = MutableStateFlow<List<CancellationResponseDto>>(emptyList())
    val myCancellations: StateFlow<List<CancellationResponseDto>> = _myCancellations.asStateFlow()

    private val _orders = MutableStateFlow<List<RentalOrder>>(emptyList())
    val orders: StateFlow<List<RentalOrder>> = _orders.asStateFlow()

    private val _reviews = MutableStateFlow<List<ReviewItem>>(emptyList())
    val reviews: StateFlow<List<ReviewItem>> = _reviews.asStateFlow()

    private val _favoriteIds = MutableStateFlow<Set<String>>(emptySet())
    val favoriteIds: StateFlow<Set<String>> = _favoriteIds.asStateFlow()

    private val _recentSearches = MutableStateFlow<List<String>>(emptyList())
    val recentSearches: StateFlow<List<String>> = _recentSearches.asStateFlow()

    private val _notifications = MutableStateFlow<List<AppNotification>>(emptyList())
    val notifications: StateFlow<List<AppNotification>> = _notifications.asStateFlow()

    init {
        loadAllData()
    }

    fun clearItemsError() {
        _itemsError.value = null
    }

    suspend fun fetchCategories(): NetworkResult<List<CategoryDto>> {
        return when (val result = safeApiCall { apiService.getCategories() }) {
            is NetworkResult.Success -> {
                _categories.value = result.data
                result
            }
            is NetworkResult.Error -> {
                _itemsError.value = result.message
                result
            }
        }
    }

    suspend fun fetchItems(
        page: Int? = null,
        limit: Int? = null,
        categoryId: String? = null,
        transactionType: String? = null
    ): NetworkResult<List<RentalItem>> {
        _isLoadingItems.value = true
        _itemsError.value = null
        return when (
            val result = safeApiCall {
                apiService.getItems(
                    page = page,
                    limit = limit,
                    categoryId = categoryId,
                    transactionType = transactionType
                )
            }
        ) {
            is NetworkResult.Success -> {
                val mapped = result.data.items.map { it.toRentalItem() }
                _items.value = if (page != null && page > 1) {
                    _items.value + mapped
                } else {
                    mapped
                }
                _totalItemsCount.value = result.data.total
                _isLoadingItems.value = false
                NetworkResult.Success(mapped)
            }
            is NetworkResult.Error -> {
                _isLoadingItems.value = false
                _itemsError.value = result.message
                result
            }
        }
    }

    suspend fun fetchItemById(itemId: String): NetworkResult<RentalItem> {
        return when (val result = safeApiCall { apiService.getItemById(itemId) }) {
            is NetworkResult.Success -> NetworkResult.Success(result.data.toRentalItem())
            is NetworkResult.Error -> result
        }
    }

    suspend fun fetchMyItems(): NetworkResult<List<RentalItem>> {
        _isLoadingItems.value = true
        _itemsError.value = null
        return when (val result = safeApiCall { apiService.getMyItems() }) {
            is NetworkResult.Success -> {
                android.util.Log.d("LOOPY_DELETE_DEBUG", "fetchMyItems rawCount=${result.data.size} statuses=${result.data.map { "${it.itemId}:${it.itemStatus}" }}")
                val mapped = result.data
                    .filter { !it.itemStatus.equals("INACTIVE", ignoreCase = true) }
                    .map { it.toRentalItem() }
                _myItems.value = mapped
                android.util.Log.d("LOOPY_DELETE_DEBUG", "fetchMyItems filteredCount=${mapped.size}")
                _isLoadingItems.value = false
                NetworkResult.Success(mapped)
            }
            is NetworkResult.Error -> {
                _isLoadingItems.value = false
                _itemsError.value = result.message
                result
            }
        }
    }

    suspend fun createItemRemote(request: CreateItemRequest): NetworkResult<RentalItem> {
        _isLoadingItems.value = true
        _itemsError.value = null
        return when (val result = safeApiCall { apiService.createItem(request) }) {
            is NetworkResult.Success -> {
                val created = result.data.toRentalItem()
                _items.value = listOf(created) + _items.value
                _myItems.value = listOf(created) + _myItems.value
                _isLoadingItems.value = false
                NetworkResult.Success(created)
            }
            is NetworkResult.Error -> {
                _isLoadingItems.value = false
                _itemsError.value = result.message
                result
            }
        }
    }

    suspend fun updateItemRemote(itemId: String, request: UpdateItemRequest): NetworkResult<RentalItem> {
        _isLoadingItems.value = true
        _itemsError.value = null
        return when (val result = safeApiCall { apiService.updateItem(itemId, request) }) {
            is NetworkResult.Success -> {
                val updated = result.data.toRentalItem()
                _items.value = _items.value.map { if (it.id == itemId) updated else it }
                _myItems.value = _myItems.value.map { if (it.id == itemId) updated else it }
                _isLoadingItems.value = false
                NetworkResult.Success(updated)
            }
            is NetworkResult.Error -> {
                _isLoadingItems.value = false
                _itemsError.value = result.message
                result
            }
        }
    }

    suspend fun deleteItemRemote(itemId: String): NetworkResult<Unit> {
        android.util.Log.d("LOOPY_DELETE_DEBUG", "AppRepository.deleteItemRemote start item=$itemId")
        _isLoadingItems.value = true
        _itemsError.value = null
        return when (val result = safeApiCall { apiService.deleteItem(itemId) }) {
            is NetworkResult.Success -> {
                android.util.Log.d("LOOPY_DELETE_DEBUG", "AppRepository.deleteItemRemote SUCCESS item=$itemId")
                _items.value = _items.value.filterNot { it.id == itemId }
                _myItems.value = _myItems.value.filterNot { it.id == itemId }
                _isLoadingItems.value = false
                result
            }
            is NetworkResult.Error -> {
                android.util.Log.e("LOOPY_DELETE_DEBUG", "AppRepository.deleteItemRemote ERROR item=$itemId msg=${result.message}")
                _isLoadingItems.value = false
                _itemsError.value = result.message
                result
            }
        }
    }

    suspend fun uploadItemImages(
        itemId: String,
        localFilePaths: List<String>
    ): ItemImageUploadSummary {
        val uploadedUrls = mutableListOf<String>()
        val errors = mutableListOf<String>()
        val maxBytes = 5 * 1024 * 1024L

        for ((index, path) in localFilePaths.withIndex()) {
            val label = "Gambar #${index + 1}"
            val file = File(path)
            if (!file.exists() || !file.isFile) {
                errors.add("$label: File tidak ditemukan.")
                continue
            }
            val fileSize = file.length()
            if (fileSize <= 0L) {
                errors.add("$label: File kosong.")
                continue
            }
            if (fileSize > maxBytes) {
                errors.add("$label: Ukuran file melebihi batas maksimal 5 MB.")
                continue
            }
            val mimeType = detectImageMimeType(file)
            if (mimeType == null) {
                errors.add("$label: Format harus JPEG, PNG, atau WebP.")
                continue
            }

            // 1. Request signed upload URL dari backend
            val urlResult = safeApiCall {
                apiService.requestItemImageUploadUrl(
                    itemId = itemId,
                    request = RequestUploadUrlRequest(
                        mimeType = mimeType,
                        fileSize = fileSize.toInt()
                    )
                )
            }
            if (urlResult is NetworkResult.Error) {
                errors.add("$label: Gagal mendapatkan URL unggah (${urlResult.message}).")
                continue
            }
            val uploadInfo = (urlResult as NetworkResult.Success).data
            val publicUrl = uploadInfo.publicUrl
            if (publicUrl.isNullOrBlank()) {
                errors.add("$label: Backend tidak mengembalikan publicUrl.")
                continue
            }

            // 2. Upload binary file ke Supabase Storage via HTTP PUT (tanpa JWT backend)
            val putResult = uploadBinaryToSignedUrl(
                signedUrl = uploadInfo.signedUrl,
                file = file,
                mimeType = mimeType
            )
            if (putResult is NetworkResult.Error) {
                errors.add("$label: Gagal mengunggah file ke storage (${putResult.message}).")
                continue
            }

            // 3. Daftarkan publicUrl ke item di backend
            val registerResult = safeApiCall {
                apiService.addItemImage(
                    itemId = itemId,
                    request = AddItemImageRequest(imageUrl = publicUrl)
                )
            }
            if (registerResult is NetworkResult.Error) {
                errors.add("$label: File sudah terunggah ke storage tetapi gagal didaftarkan ke item (${registerResult.message}).")
                continue
            }

            uploadedUrls.add(publicUrl)
        }

        if (uploadedUrls.isNotEmpty()) {
            _items.value = _items.value.map { item ->
                if (item.id == itemId) {
                    item.copy(imagePaths = (item.imagePaths + uploadedUrls).distinct())
                } else {
                    item
                }
            }
            _myItems.value = _myItems.value.map { item ->
                if (item.id == itemId) {
                    item.copy(imagePaths = (item.imagePaths + uploadedUrls).distinct())
                } else {
                    item
                }
            }
        }

        return ItemImageUploadSummary(
            uploadedUrls = uploadedUrls,
            errors = errors
        )
    }

    private suspend fun uploadBinaryToSignedUrl(
        signedUrl: String,
        file: File,
        mimeType: String
    ): NetworkResult<Unit> = withContext(Dispatchers.IO) {
        try {
            val requestBody = file.asRequestBody(mimeType.toMediaType())
            val request = Request.Builder()
                .url(signedUrl)
                .put(requestBody)
                .header("Content-Type", mimeType)
                .build()

            storageUploadClient.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    NetworkResult.Success(Unit)
                } else {
                    NetworkResult.Error(
                        message = "Storage HTTP ${response.code}",
                        code = response.code
                    )
                }
            }
        } catch (e: Exception) {
            NetworkResult.Error(
                message = e.localizedMessage ?: "Gagal mengunggah ke storage"
            )
        }
    }

    private fun detectImageMimeType(file: File): String? {
        return when (file.extension.lowercase(Locale.ROOT)) {
            "jpg", "jpeg" -> "image/jpeg"
            "png" -> "image/png"
            "webp" -> "image/webp"
            else -> null
        }
    }

    suspend fun fetchBuyerTransactions() {
        val ordersRes = safeApiCall { apiService.getMyOrders() }
        if (ordersRes is NetworkResult.Success) _myOrders.value = ordersRes.data
        val rentalsRes = safeApiCall { apiService.getMyRentals() }
        if (rentalsRes is NetworkResult.Success) _myRentals.value = rentalsRes.data
        val cancelRes = safeApiCall { apiService.getMyCancellations() }
        if (cancelRes is NetworkResult.Success) _myCancellations.value = cancelRes.data
    }

    suspend fun fetchOwnerTransactions() {
        val ordersRes = safeApiCall { apiService.getIncomingOrders() }
        if (ordersRes is NetworkResult.Success) _incomingOrders.value = ordersRes.data
        val rentalsRes = safeApiCall { apiService.getIncomingRentals() }
        if (rentalsRes is NetworkResult.Success) _incomingRentals.value = rentalsRes.data
        val cancelRes = safeApiCall { apiService.getMyCancellations() }
        if (cancelRes is NetworkResult.Success) _myCancellations.value = cancelRes.data
    }

    suspend fun createOrderRemote(itemId: String, shippingAddress: String?): NetworkResult<OrderResponseDto> {
        val res = safeApiCall { apiService.createOrder(CreateOrderRequest(itemId = itemId, shippingAddress = shippingAddress)) }
        if (res is NetworkResult.Success) {
            _myOrders.value = listOf(res.data) + _myOrders.value
        }
        return res
    }

    suspend fun createRentalRemote(
        itemId: String,
        startDate: String,
        endDate: String,
        shippingAddress: String?
    ): NetworkResult<RentalResponseDto> {
        val res = safeApiCall {
            apiService.createRental(
                CreateRentalRequest(
                    itemId = itemId,
                    startDate = startDate,
                    endDate = endDate,
                    shippingAddress = shippingAddress
                )
            )
        }
        if (res is NetworkResult.Success) {
            _myRentals.value = listOf(res.data) + _myRentals.value
        }
        return res
    }

    suspend fun submitPaymentWithProof(
        orderId: String? = null,
        rentalId: String? = null,
        paymentMethod: String,
        paymentAmount: Double,
        localFilePath: String
    ): NetworkResult<PaymentResponseDto> {
        val file = File(localFilePath)
        if (!file.exists() || !file.isFile || file.length() <= 0L) {
            return NetworkResult.Error("File bukti pembayaran tidak ditemukan.")
        }
        if (file.length() > 5 * 1024 * 1024L) {
            return NetworkResult.Error("Ukuran file bukti pembayaran maksimal 5 MB.")
        }
        val mimeType = detectImageMimeType(file)
            ?: return NetworkResult.Error("Format bukti pembayaran harus JPEG, PNG, atau WebP.")

        val urlRes = safeApiCall {
            apiService.requestPaymentProofUploadUrl(
                RequestPaymentProofUploadUrlRequest(
                    mimeType = mimeType,
                    fileSize = file.length().toInt(),
                    orderId = orderId,
                    rentalId = rentalId
                )
            )
        }
        if (urlRes is NetworkResult.Error) return urlRes
        val uploadInfo = (urlRes as NetworkResult.Success).data
        val proofRef = uploadInfo.publicUrl?.takeIf { it.isNotBlank() }
            ?: uploadInfo.path.takeIf { it.isNotBlank() }
            ?: return NetworkResult.Error("URL bukti pembayaran tidak tersedia.")

        val putRes = uploadBinaryToSignedUrl(uploadInfo.signedUrl, file, mimeType)
        if (putRes is NetworkResult.Error) return putRes

        return safeApiCall {
            apiService.submitPayment(
                CreatePaymentRequest(
                    orderId = orderId,
                    rentalId = rentalId,
                    paymentMethod = paymentMethod,
                    paymentAmount = paymentAmount,
                    proofUrl = proofRef
                )
            )
        }
    }

    suspend fun createCancellationRemote(
        orderId: String? = null,
        rentalId: String? = null,
        reason: String
    ): NetworkResult<CancellationResponseDto> {
        val res = safeApiCall {
            apiService.createCancellation(
                CreateCancellationRequest(
                    orderId = orderId,
                    rentalId = rentalId,
                    cancellationReason = reason
                )
            )
        }
        if (res is NetworkResult.Success) {
            _myCancellations.value = listOf(res.data) + _myCancellations.value
        }
        return res
    }

    suspend fun requestExtensionRemote(
        rentalId: String,
        requestedEndDate: String
    ): NetworkResult<ExtensionResponseDto> {
        return safeApiCall {
            apiService.requestExtension(rentalId, CreateExtensionRequest(requestedEndDate))
        }
    }

    suspend fun decideExtensionRemote(
        extensionId: String,
        decision: String
    ): NetworkResult<ExtensionResponseDto> {
        return safeApiCall {
            apiService.decideExtension(extensionId, DecideExtensionRequest(decision))
        }
    }

    suspend fun fetchItemReviews(itemId: String): NetworkResult<ItemReviewsSummaryDto> {
        return safeApiCall { apiService.getItemReviews(itemId) }
    }

    suspend fun fetchMyReviews(): NetworkResult<List<ReviewResponseDto>> {
        return safeApiCall { apiService.getMyReviews() }
    }

    suspend fun submitReviewRemote(
        orderId: String? = null,
        rentalId: String? = null,
        rating: Int,
        reviewDesc: String?
    ): NetworkResult<ReviewResponseDto> {
        return safeApiCall {
            apiService.createReview(
                CreateReviewRequest(
                    orderId = orderId,
                    rentalId = rentalId,
                    rating = rating,
                    reviewDesc = reviewDesc?.trim()?.takeIf { it.isNotEmpty() }
                )
            )
        }
    }

    suspend fun fetchRentalPenalty(rentalId: String): NetworkResult<RentalPenaltySummaryDto> {
        return safeApiCall { apiService.getRentalPenalty(rentalId) }
    }

    suspend fun payPenaltyWithProof(
        rentalId: String,
        paymentMethod: String,
        localFilePath: String
    ): NetworkResult<PaymentResponseDto> {
        val file = File(localFilePath)
        if (!file.exists() || !file.isFile || file.length() <= 0L) {
            return NetworkResult.Error("File bukti pembayaran denda tidak ditemukan.")
        }
        val mimeType = detectImageMimeType(file)
            ?: return NetworkResult.Error("Format bukti pembayaran harus JPEG, PNG, atau WebP.")

        val urlRes = safeApiCall {
            apiService.requestPaymentProofUploadUrl(
                RequestPaymentProofUploadUrlRequest(
                    mimeType = mimeType,
                    fileSize = file.length().toInt(),
                    rentalId = rentalId
                )
            )
        }
        if (urlRes is NetworkResult.Error) return urlRes
        val uploadInfo = (urlRes as NetworkResult.Success).data
        val proofRef = uploadInfo.publicUrl?.takeIf { it.isNotBlank() }
            ?: uploadInfo.path.takeIf { it.isNotBlank() }
            ?: return NetworkResult.Error("URL bukti pembayaran tidak tersedia.")

        val putRes = uploadBinaryToSignedUrl(uploadInfo.signedUrl, file, mimeType)
        if (putRes is NetworkResult.Error) return putRes

        return safeApiCall {
            apiService.payPenalty(
                rentalId = rentalId,
                request = PayPenaltyRequest(
                    paymentMethod = paymentMethod,
                    proofUrl = proofRef
                )
            )
        }
    }

    suspend fun confirmOrderReceivedRemote(orderId: String): NetworkResult<Unit> {
        val res = safeApiCall { apiService.confirmOrderReceived(orderId) }
        return when (res) {
            is NetworkResult.Success -> {
                fetchBuyerTransactions()
                NetworkResult.Success(Unit)
            }
            is NetworkResult.Error -> res
        }
    }

    suspend fun confirmRentalReceivedRemote(rentalId: String): NetworkResult<Unit> {
        val res = safeApiCall { apiService.confirmRentalReceived(rentalId) }
        return when (res) {
            is NetworkResult.Success -> {
                fetchBuyerTransactions()
                NetworkResult.Success(Unit)
            }
            is NetworkResult.Error -> res
        }
    }

    suspend fun confirmRentalReturnRemote(rentalId: String): NetworkResult<Unit> {
        val res = safeApiCall { apiService.confirmRentalReturn(rentalId) }
        return when (res) {
            is NetworkResult.Success -> {
                fetchOwnerTransactions()
                NetworkResult.Success(Unit)
            }
            is NetworkResult.Error -> res
        }
    }

    private fun loadAllData() {
        val isSeeded = prefs.getBoolean(KEY_INITIAL_SEEDED, false)
        if (!isSeeded) {
            val seedItems = createInitialSixItems()
            saveItems(seedItems)
            _items.value = seedItems

            val seedReviews = createInitialReviews(seedItems)
            saveReviews(seedReviews)
            _reviews.value = seedReviews

            prefs.edit().putBoolean(KEY_INITIAL_SEEDED, true).apply()
        } else {
            _items.value = loadItemsFromPrefs()
            _reviews.value = loadReviewsFromPrefs()
        }

        _orders.value = loadOrdersFromPrefs()
        _favoriteIds.value = loadFavoritesFromPrefs()
        _recentSearches.value = loadRecentSearchesFromPrefs()
        _notifications.value = loadNotificationsFromPrefs()
    }

    /**
     * Menyalin gambar yang dipilih dari galeri/kamera (content:// URI) ke penyimpanan internal aplikasi
     * agar gambar tetap ada secara permanen meski aplikasi ditutup atau emulator di-restart.
     */
    fun persistImageUri(uri: Uri): String? {
        return try {
            val dir = File(context.filesDir, "item_images")
            if (!dir.exists()) dir.mkdirs()
            val fileName = "img_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.jpg"
            val destFile = File(dir, fileName)
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            }
            if (destFile.exists() && destFile.length() > 0) destFile.absolutePath else null
        } catch (e: Exception) {
            null
        }
    }

    // --- ITEM MANAGEMENT ---

    fun addItem(item: RentalItem) {
        val updated = listOf(item) + _items.value
        _items.value = updated
        saveItems(updated)
    }

    fun updateItem(updatedItem: RentalItem) {
        val updated = _items.value.map { if (it.id == updatedItem.id) updatedItem else it }
        _items.value = updated
        saveItems(updated)
    }

    fun deleteItem(itemId: String, currentUserId: String): Boolean {
        val target = _items.value.find { it.id == itemId } ?: return false
        if (target.ownerId != currentUserId) return false
        val updated = _items.value.filterNot { it.id == itemId }
        _items.value = updated
        saveItems(updated)
        return true
    }

    fun getItemById(id: String): RentalItem? = _items.value.find { it.id == id }

    // --- FAVORITES ---

    fun toggleFavorite(itemId: String) {
        val current = _favoriteIds.value.toMutableSet()
        if (current.contains(itemId)) current.remove(itemId) else current.add(itemId)
        _favoriteIds.value = current
        prefs.edit().putStringSet(KEY_FAVORITES, current).apply()
    }

    fun isFavorite(itemId: String): Boolean = _favoriteIds.value.contains(itemId)

    // --- RECENT SEARCHES ---

    fun addRecentSearch(query: String) {
        val clean = query.trim()
        if (clean.isEmpty()) return
        val updated = (listOf(clean) + _recentSearches.value.filterNot { it.equals(clean, ignoreCase = true) }).take(8)
        _recentSearches.value = updated
        val arr = JSONArray(updated)
        prefs.edit().putString(KEY_RECENT_SEARCHES, arr.toString()).apply()
    }

    fun clearRecentSearches() {
        _recentSearches.value = emptyList()
        prefs.edit().remove(KEY_RECENT_SEARCHES).apply()
    }

    // --- BOOKING & AVAILABILITY VALIDATION ---

    fun getBookedQuantityInRange(itemId: String, startMillis: Long, endMillis: Long): Int {
        return _orders.value.filter { order ->
            order.itemId == itemId &&
                    order.status in listOf(OrderStatus.PENDING, OrderStatus.APPROVED, OrderStatus.PAID) &&
                    !(endMillis < order.startDateMillis || startMillis > order.endDateMillis)
        }.sumOf { it.quantity }
    }

    fun getAvailableStockForRange(itemId: String, startMillis: Long, endMillis: Long): Int {
        val item = getItemById(itemId) ?: return 0
        val booked = getBookedQuantityInRange(itemId, startMillis, endMillis)
        return (item.stock - booked).coerceAtLeast(0)
    }

    fun createRentalOrder(
        item: RentalItem,
        renter: UserAccount,
        rentUnit: RentUnit,
        startDateMillis: Long,
        endDateMillis: Long,
        durationCount: Int,
        quantity: Int,
        deliveryMethod: String,
        deliveryAddress: String,
        notes: String
    ): Result<RentalOrder> {
        if (item.ownerId == renter.id) {
            return Result.failure(IllegalStateException("Anda tidak dapat menyewa barang milik Anda sendiri."))
        }
        if (durationCount <= 0) {
            return Result.failure(IllegalArgumentException("Durasi penyewaan tidak valid."))
        }
        if (endDateMillis < startDateMillis) {
            return Result.failure(IllegalArgumentException("Tanggal selesai tidak boleh lebih awal dari tanggal mulai."))
        }
        val availableStock = getAvailableStockForRange(item.id, startDateMillis, endDateMillis)
        if (quantity > availableStock) {
            return Result.failure(IllegalStateException("Stok tidak mencukupi pada tanggal yang dipilih (tersisa $availableStock)."))
        }

        val unitPrice = item.effectivePrice(rentUnit)
        val subtotal = unitPrice * durationCount * quantity
        val serviceFee = (subtotal * 0.05).toLong().coerceAtLeast(5000L)
        val total = subtotal + serviceFee

        val order = RentalOrder(
            itemId = item.id,
            itemTitle = item.title,
            itemCategory = item.category,
            itemImageResName = item.imageResName,
            itemImagePath = item.imagePaths.firstOrNull().orEmpty(),
            renterId = renter.id,
            renterName = renter.fullName,
            ownerId = item.ownerId,
            ownerName = item.ownerName,
            rentUnit = rentUnit,
            startDateMillis = startDateMillis,
            endDateMillis = endDateMillis,
            durationCount = durationCount,
            quantity = quantity,
            unitPrice = unitPrice,
            subtotal = subtotal,
            serviceFee = serviceFee,
            totalPrice = total,
            deliveryMethod = deliveryMethod,
            deliveryAddress = deliveryAddress,
            notes = notes,
            status = OrderStatus.PENDING
        )

        val updatedOrders = listOf(order) + _orders.value
        _orders.value = updatedOrders
        saveOrders(updatedOrders)

        pushNotification(
            userId = item.ownerId,
            title = "Permintaan Sewa Baru",
            message = "${renter.fullName} mengajukan sewa untuk ${item.title}."
        )
        pushNotification(
            userId = renter.id,
            title = "Pengajuan Sewa Terkirim",
            message = "Pesanan ${order.id} untuk ${item.title} menunggu persetujuan pemilik."
        )

        return Result.success(order)
    }

    fun updateOrderStatus(orderId: String, newStatus: OrderStatus, actorUserId: String): Result<RentalOrder> {
        val current = _orders.value.find { it.id == orderId }
            ?: return Result.failure(IllegalArgumentException("Pesanan tidak ditemukan."))

        val validTransition = when (current.status) {
            OrderStatus.PENDING -> newStatus in listOf(OrderStatus.APPROVED, OrderStatus.REJECTED, OrderStatus.CANCELLED)
            OrderStatus.APPROVED -> newStatus in listOf(OrderStatus.PAID, OrderStatus.CANCELLED)
            OrderStatus.PAID -> newStatus == OrderStatus.COMPLETED
            else -> false
        }

        if (!validTransition) {
            return Result.failure(IllegalStateException("Perubahan status dari ${current.status.label} ke ${newStatus.label} tidak diizinkan."))
        }

        val updatedOrder = current.copy(
            status = newStatus,
            updatedAt = System.currentTimeMillis()
        )
        val updatedList = _orders.value.map { if (it.id == orderId) updatedOrder else it }
        _orders.value = updatedList
        saveOrders(updatedList)

        val targetNotifUser = if (actorUserId == current.ownerId) current.renterId else current.ownerId
        pushNotification(
            userId = targetNotifUser,
            title = "Status Pesanan Diperbarui",
            message = "Pesanan ${current.id} (${current.itemTitle}) kini berstatus ${newStatus.label}."
        )

        return Result.success(updatedOrder)
    }

    fun selectPaymentMethod(orderId: String, paymentMethod: String): RentalOrder? {
        val current = _orders.value.find { it.id == orderId } ?: return null
        val vaPrefix = when {
            paymentMethod.contains("BCA", ignoreCase = true) -> "8801"
            paymentMethod.contains("Mandiri", ignoreCase = true) -> "8902"
            paymentMethod.contains("BNI", ignoreCase = true) -> "8810"
            else -> "8850"
        }
        val vaNumber = current.virtualAccountNumber.ifEmpty {
            "$vaPrefix${(1000000000L..9999999999L).random()}"
        }
        val updated = current.copy(
            paymentMethod = paymentMethod,
            virtualAccountNumber = vaNumber,
            updatedAt = System.currentTimeMillis()
        )
        val updatedList = _orders.value.map { if (it.id == orderId) updated else it }
        _orders.value = updatedList
        saveOrders(updatedList)
        return updated
    }

    fun confirmDemoPayment(orderId: String): Result<RentalOrder> {
        val current = _orders.value.find { it.id == orderId }
            ?: return Result.failure(IllegalArgumentException("Order tidak ditemukan."))
        if (current.status != OrderStatus.APPROVED) {
            return Result.failure(IllegalStateException("Pembayaran hanya dapat dilakukan untuk pesanan yang sudah disetujui pemilik."))
        }
        if (current.paymentMethod.isBlank()) {
            return Result.failure(IllegalStateException("Silakan pilih metode pembayaran terlebih dahulu."))
        }

        val now = System.currentTimeMillis()
        val updated = current.copy(
            isPaid = true,
            paidAtMillis = now,
            status = OrderStatus.PAID,
            updatedAt = now
        )
        val updatedList = _orders.value.map { if (it.id == orderId) updated else it }
        _orders.value = updatedList
        saveOrders(updatedList)

        pushNotification(
            userId = current.ownerId,
            title = "Pembayaran Diterima",
            message = "${current.renterName} telah menyelesaikan pembayaran demo untuk ${current.itemTitle}."
        )

        return Result.success(updated)
    }

    // --- REVIEWS ---

    fun canUserReviewItem(itemId: String, userId: String): Boolean {
        val hasEligibleOrder = _orders.value.any {
            it.itemId == itemId &&
                    it.renterId == userId &&
                    it.status in listOf(OrderStatus.PAID, OrderStatus.COMPLETED)
        }
        val alreadyReviewed = _reviews.value.any { it.itemId == itemId && it.reviewerId == userId }
        return hasEligibleOrder && !alreadyReviewed
    }

    fun addReview(itemId: String, reviewer: UserAccount, rating: Int, comment: String): Result<ReviewItem> {
        if (!canUserReviewItem(itemId, reviewer.id)) {
            return Result.failure(IllegalStateException("Hanya penyewa yang telah menyewa barang ini yang dapat memberikan ulasan (1x per barang)."))
        }
        if (rating !in 1..5) {
            return Result.failure(IllegalArgumentException("Rating harus antara 1 sampai 5 bintang."))
        }
        if (comment.trim().length < 5) {
            return Result.failure(IllegalArgumentException("Komentar ulasan minimal 5 karakter."))
        }

        val review = ReviewItem(
            itemId = itemId,
            reviewerId = reviewer.id,
            reviewerName = reviewer.fullName,
            rating = rating,
            comment = comment.trim()
        )
        val updated = listOf(review) + _reviews.value
        _reviews.value = updated
        saveReviews(updated)
        return Result.success(review)
    }

    fun getReviewsForItem(itemId: String): List<ReviewItem> = _reviews.value.filter { it.itemId == itemId }

    fun getAverageRating(itemId: String): Pair<Double, Int> {
        val list = getReviewsForItem(itemId)
        if (list.isEmpty()) return Pair(0.0, 0)
        return Pair(list.map { it.rating }.average(), list.size)
    }

    // --- NOTIFICATIONS ---

    private fun pushNotification(userId: String, title: String, message: String) {
        val notif = AppNotification(userId = userId, title = title, message = message)
        val updated = listOf(notif) + _notifications.value
        _notifications.value = updated
        saveNotifications(updated)
    }

    fun markAllNotificationsRead(userId: String) {
        val updated = _notifications.value.map {
            if (it.userId == userId) it.copy(isRead = true) else it
        }
        _notifications.value = updated
        saveNotifications(updated)
    }

    // --- SERIALIZATION HELPERS ---

    private fun saveItems(list: List<RentalItem>) {
        val arr = JSONArray()
        list.forEach { item ->
            val specsObj = JSONObject()
            item.specifications.forEach { (k, v) -> specsObj.put(k, v) }

            val obj = JSONObject().apply {
                put("id", item.id)
                put("ownerId", item.ownerId)
                put("ownerName", item.ownerName)
                put("ownerLocation", item.ownerLocation)
                put("title", item.title)
                put("category", item.category)
                put("description", item.description)
                put("condition", item.condition)
                put("location", item.location)
                put("pricePerHour", item.pricePerHour)
                put("pricePerDay", item.pricePerDay)
                put("pricePerWeek", item.pricePerWeek)
                put("defaultRentUnit", item.defaultRentUnit.name)
                put("stock", item.stock)
                put("imageResName", item.imageResName)
                put("imagePaths", JSONArray(item.imagePaths))
                put("specifications", specsObj)
                put("includedItems", JSONArray(item.includedItems))
                put("rentalRules", JSONArray(item.rentalRules))
                put("deliveryMethods", JSONArray(item.deliveryMethods))
                put("availableFromMillis", item.availableFromMillis)
                put("availableUntilMillis", item.availableUntilMillis)
                put("minRentDuration", item.minRentDuration)
                put("maxRentDuration", item.maxRentDuration)
                put("createdAt", item.createdAt)
            }
            arr.put(obj)
        }
        prefs.edit().putString(KEY_ITEMS, arr.toString()).apply()
    }

    private fun loadItemsFromPrefs(): List<RentalItem> {
        val raw = prefs.getString(KEY_ITEMS, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            val result = mutableListOf<RentalItem>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val specsObj = obj.optJSONObject("specifications") ?: JSONObject()
                val specsMap = mutableMapOf<String, String>()
                specsObj.keys().forEach { k -> specsMap[k] = specsObj.getString(k) }

                result.add(
                    RentalItem(
                        id = obj.getString("id"),
                        ownerId = obj.getString("ownerId"),
                        ownerName = obj.getString("ownerName"),
                        ownerLocation = obj.optString("ownerLocation", "Jakarta"),
                        title = obj.getString("title"),
                        category = obj.getString("category"),
                        description = obj.getString("description"),
                        condition = obj.optString("condition", "Like New"),
                        location = obj.getString("location"),
                        pricePerHour = obj.optLong("pricePerHour", 0L),
                        pricePerDay = obj.optLong("pricePerDay", 0L),
                        pricePerWeek = obj.optLong("pricePerWeek", 0L),
                        defaultRentUnit = runCatching {
                            RentUnit.valueOf(obj.optString("defaultRentUnit", "DAY"))
                        }.getOrDefault(RentUnit.DAY),
                        stock = obj.optInt("stock", 1),
                        imageResName = obj.optString("imageResName", ""),
                        imagePaths = jsonArrayToStringList(obj.optJSONArray("imagePaths")),
                        specifications = specsMap,
                        includedItems = jsonArrayToStringList(obj.optJSONArray("includedItems")),
                        rentalRules = jsonArrayToStringList(obj.optJSONArray("rentalRules")),
                        deliveryMethods = jsonArrayToStringList(obj.optJSONArray("deliveryMethods")),
                        availableFromMillis = obj.optLong("availableFromMillis", System.currentTimeMillis()),
                        availableUntilMillis = obj.optLong("availableUntilMillis", System.currentTimeMillis() + 31536000000L),
                        minRentDuration = obj.optInt("minRentDuration", 1),
                        maxRentDuration = obj.optInt("maxRentDuration", 30),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }
            result
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun saveOrders(list: List<RentalOrder>) {
        val arr = JSONArray()
        list.forEach { o ->
            val obj = JSONObject().apply {
                put("id", o.id)
                put("itemId", o.itemId)
                put("itemTitle", o.itemTitle)
                put("itemCategory", o.itemCategory)
                put("itemImageResName", o.itemImageResName)
                put("itemImagePath", o.itemImagePath)
                put("renterId", o.renterId)
                put("renterName", o.renterName)
                put("ownerId", o.ownerId)
                put("ownerName", o.ownerName)
                put("rentUnit", o.rentUnit.name)
                put("startDateMillis", o.startDateMillis)
                put("endDateMillis", o.endDateMillis)
                put("durationCount", o.durationCount)
                put("quantity", o.quantity)
                put("unitPrice", o.unitPrice)
                put("subtotal", o.subtotal)
                put("serviceFee", o.serviceFee)
                put("totalPrice", o.totalPrice)
                put("deliveryMethod", o.deliveryMethod)
                put("deliveryAddress", o.deliveryAddress)
                put("notes", o.notes)
                put("paymentMethod", o.paymentMethod)
                put("virtualAccountNumber", o.virtualAccountNumber)
                put("isPaid", o.isPaid)
                if (o.paidAtMillis != null) put("paidAtMillis", o.paidAtMillis)
                put("status", o.status.name)
                put("createdAt", o.createdAt)
                put("updatedAt", o.updatedAt)
            }
            arr.put(obj)
        }
        prefs.edit().putString(KEY_ORDERS, arr.toString()).apply()
    }

    private fun loadOrdersFromPrefs(): List<RentalOrder> {
        val raw = prefs.getString(KEY_ORDERS, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            val list = mutableListOf<RentalOrder>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                list.add(
                    RentalOrder(
                        id = obj.getString("id"),
                        itemId = obj.getString("itemId"),
                        itemTitle = obj.getString("itemTitle"),
                        itemCategory = obj.optString("itemCategory", ""),
                        itemImageResName = obj.optString("itemImageResName", ""),
                        itemImagePath = obj.optString("itemImagePath", ""),
                        renterId = obj.getString("renterId"),
                        renterName = obj.getString("renterName"),
                        ownerId = obj.getString("ownerId"),
                        ownerName = obj.getString("ownerName"),
                        rentUnit = runCatching { RentUnit.valueOf(obj.optString("rentUnit", "DAY")) }.getOrDefault(RentUnit.DAY),
                        startDateMillis = obj.getLong("startDateMillis"),
                        endDateMillis = obj.getLong("endDateMillis"),
                        durationCount = obj.getInt("durationCount"),
                        quantity = obj.optInt("quantity", 1),
                        unitPrice = obj.getLong("unitPrice"),
                        subtotal = obj.getLong("subtotal"),
                        serviceFee = obj.getLong("serviceFee"),
                        totalPrice = obj.getLong("totalPrice"),
                        deliveryMethod = obj.optString("deliveryMethod", "Self Pickup"),
                        deliveryAddress = obj.optString("deliveryAddress", ""),
                        notes = obj.optString("notes", ""),
                        paymentMethod = obj.optString("paymentMethod", ""),
                        virtualAccountNumber = obj.optString("virtualAccountNumber", ""),
                        isPaid = obj.optBoolean("isPaid", false),
                        paidAtMillis = if (obj.has("paidAtMillis")) obj.getLong("paidAtMillis") else null,
                        status = runCatching { OrderStatus.valueOf(obj.getString("status")) }.getOrDefault(OrderStatus.PENDING),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                        updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
                    )
                )
            }
            list
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun saveReviews(list: List<ReviewItem>) {
        val arr = JSONArray()
        list.forEach { r ->
            arr.put(
                JSONObject().apply {
                    put("id", r.id)
                    put("itemId", r.itemId)
                    put("orderId", r.orderId)
                    put("reviewerId", r.reviewerId)
                    put("reviewerName", r.reviewerName)
                    put("rating", r.rating)
                    put("comment", r.comment)
                    put("createdAt", r.createdAt)
                }
            )
        }
        prefs.edit().putString(KEY_REVIEWS, arr.toString()).apply()
    }

    private fun loadReviewsFromPrefs(): List<ReviewItem> {
        val raw = prefs.getString(KEY_REVIEWS, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            val list = mutableListOf<ReviewItem>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                list.add(
                    ReviewItem(
                        id = obj.getString("id"),
                        itemId = obj.getString("itemId"),
                        orderId = obj.optString("orderId", ""),
                        reviewerId = obj.getString("reviewerId"),
                        reviewerName = obj.getString("reviewerName"),
                        rating = obj.getInt("rating"),
                        comment = obj.getString("comment"),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }
            list
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun saveNotifications(list: List<AppNotification>) {
        val arr = JSONArray()
        list.forEach { n ->
            arr.put(
                JSONObject().apply {
                    put("id", n.id)
                    put("userId", n.userId)
                    put("title", n.title)
                    put("message", n.message)
                    put("isRead", n.isRead)
                    put("createdAt", n.createdAt)
                }
            )
        }
        prefs.edit().putString(KEY_NOTIFICATIONS, arr.toString()).apply()
    }

    private fun loadNotificationsFromPrefs(): List<AppNotification> {
        val raw = prefs.getString(KEY_NOTIFICATIONS, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            val list = mutableListOf<AppNotification>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                list.add(
                    AppNotification(
                        id = obj.getString("id"),
                        userId = obj.getString("userId"),
                        title = obj.getString("title"),
                        message = obj.getString("message"),
                        isRead = obj.optBoolean("isRead", false),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }
            list
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun loadFavoritesFromPrefs(): Set<String> = prefs.getStringSet(KEY_FAVORITES, emptySet()) ?: emptySet()

    private fun loadRecentSearchesFromPrefs(): List<String> {
        val raw = prefs.getString(KEY_RECENT_SEARCHES, null) ?: return emptyList()
        return try {
            jsonArrayToStringList(JSONArray(raw))
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun jsonArrayToStringList(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        val list = mutableListOf<String>()
        for (i in 0 until arr.length()) {
            list.add(arr.getString(i))
        }
        return list
    }

    /**
     * Tepat 6 barang awal yang berbeda (hanya dimasukkan 1x saat database pertama kali diinisialisasi).
     */
    private fun createInitialSixItems(): List<RentalItem> {
        return listOf(
            RentalItem(
                id = "seed_item_1",
                ownerId = "seed_owner_1",
                ownerName = "Andi Pratama",
                ownerLocation = "Jakarta Selatan",
                title = "Sony Alpha A7 III Mirrorless Kit",
                category = "Camera",
                description = "Kamera full-frame mirrorless 24.2MP lengkap dengan lensa FE 28-70mm f/3.5-5.6 OSS. Sangat ideal untuk kebutuhan wedding, event, konten YouTube, dan fotografi profesional.",
                condition = "Like New",
                location = "Jakarta Selatan",
                pricePerHour = 45000L,
                pricePerDay = 250000L,
                pricePerWeek = 1500000L,
                defaultRentUnit = RentUnit.DAY,
                stock = 2,
                imageResName = "img_camera",
                specifications = mapOf(
                    "Sensor" to "24.2MP Full-Frame Exmor R CMOS",
                    "Lensa" to "Sony FE 28-70mm f/3.5-5.6 OSS",
                    "Video" to "4K HDR 30fps / Full HD 120fps",
                    "Baterai" to "2x NP-FZ100 Original"
                ),
                includedItems = listOf("Body Sony A7 III", "Lensa 28-70mm", "2 Baterai Original", "Dual Charger", "SD Card 64GB UHS-II", "Tas Kamera"),
                rentalRules = listOf("Wajib meninggalkan foto KTP aktif saat serah terima", "Dilarang terkena air hujan atau pasir langsung", "Keterlambatan pengembalian dikenakan denda 10%/jam"),
                deliveryMethods = listOf("Self Pickup", "Instant Courier")
            ),
            RentalItem(
                id = "seed_item_2",
                ownerId = "seed_owner_2",
                ownerName = "Nadia Kusuma",
                ownerLocation = "Jakarta Barat",
                title = "MacBook Pro M2 14-inch 16GB/512GB",
                category = "Electronics",
                description = "Laptop Apple MacBook Pro chip M2 Pro dengan layar Liquid Retina XDR 14 inci. Performa tinggi untuk video editing 4K, coding, desain 3D, maupun presentasi bisnis.",
                condition = "Excellent",
                location = "Jakarta Barat",
                pricePerHour = 40000L,
                pricePerDay = 220000L,
                pricePerWeek = 1300000L,
                defaultRentUnit = RentUnit.DAY,
                stock = 1,
                imageResName = "img_macbook",
                specifications = mapOf(
                    "Processor" to "Apple M2 Pro 10-Core CPU",
                    "RAM / Storage" to "16GB Unified Memory / 512GB SSD",
                    "Layar" to "14.2-inch Liquid Retina XDR",
                    "OS" to "macOS Sonoma"
                ),
                includedItems = listOf("Unit MacBook Pro 14\"", "MagSafe 3 Charger 67W", "USB-C Hub Multiport", "Hardcase Sleeve"),
                rentalRules = listOf("Dilarang menginstal software bajakan", "Logout akun pribadi sebelum pengembalian", "Kerusakan akibat cairan ditanggung penyewa"),
                deliveryMethods = listOf("Self Pickup", "Instant Courier")
            ),
            RentalItem(
                id = "seed_item_3",
                ownerId = "seed_owner_3",
                ownerName = "Bima Sakti Outdoor",
                ownerLocation = "Bandung",
                title = "Eiger Guardian 60L Carrier Backpack",
                category = "Outdoor",
                description = "Tas carrier kapasitas 60 liter dengan teknologi backsystem ergonomis dan rain cover bawaan. Nyaman untuk pendakian gunung 2-4 hari.",
                condition = "Good",
                location = "Bandung",
                pricePerHour = 10000L,
                pricePerDay = 55000L,
                pricePerWeek = 300000L,
                defaultRentUnit = RentUnit.DAY,
                stock = 4,
                imageResName = "img_backpack",
                specifications = mapOf(
                    "Kapasitas" to "60 Liter",
                    "Material" to "Nylon Ripstop Water-Repellent",
                    "Backsystem" to "Aerovent Trek Adjustable",
                    "Berat Kosong" to "1.85 kg"
                ),
                includedItems = listOf("Tas Carrier 60L", "Rain Cover Original", "2 Carabiner Alloy"),
                rentalRules = listOf("Kembalikan dalam kondisi bersih dan kering", "Tidak boleh dibebani lebih dari 25 kg"),
                deliveryMethods = listOf("Self Pickup", "Regular Courier")
            ),
            RentalItem(
                id = "seed_item_4",
                ownerId = "seed_owner_1",
                ownerName = "Andi Pratama",
                ownerLocation = "Jakarta Selatan",
                title = "GoPro Hero 12 Black Action Cam",
                category = "Camera",
                description = "Action camera tahan air hingga 10 meter dengan stabilisasi HyperSmooth 6.0 dan perekaman 5.3K60. Cocok untuk traveling, diving, dan motovlog.",
                condition = "Like New",
                location = "Jakarta Selatan",
                pricePerHour = 25000L,
                pricePerDay = 135000L,
                pricePerWeek = 780000L,
                defaultRentUnit = RentUnit.DAY,
                stock = 3,
                imageResName = "img_gopro",
                specifications = mapOf(
                    "Resolusi Video" to "5.3K 60fps / 4K 120fps",
                    "Stabilisasi" to "HyperSmooth 6.0 AutoBoost",
                    "Waterproof" to "Tanpa housing hingga 10m",
                    "Konektivitas" to "Wi-Fi, Bluetooth, USB-C"
                ),
                includedItems = listOf("GoPro Hero 12 Black", "2 Enduro Battery", "3-Way Tripod Grip", "MicroSD 128GB", "Waterproof Case"),
                rentalRules = listOf("Bilas dengan air tawar setelah dipakai di air laut", "Pastikan pintu baterai terkunci rapat sebelum masuk air"),
                deliveryMethods = listOf("Self Pickup", "Instant Courier")
            ),
            RentalItem(
                id = "seed_item_5",
                ownerId = "seed_owner_3",
                ownerName = "Bima Sakti Outdoor",
                ownerLocation = "Bogor",
                title = "Tenda Camping Dome Kapasitas 4 Orang",
                category = "Outdoor",
                description = "Tenda camping double-layer anti badai dengan frame aluminium alloy ringan. Mudah didirikan dalam 5 menit untuk keluarga atau grup pendaki.",
                condition = "Good",
                location = "Bogor",
                pricePerHour = 15000L,
                pricePerDay = 85000L,
                pricePerWeek = 480000L,
                defaultRentUnit = RentUnit.DAY,
                stock = 5,
                imageResName = "img_tent",
                specifications = mapOf(
                    "Kapasitas" to "4 Dewasa",
                    "Layer" to "Double Layer Waterproof PU 3000mm",
                    "Frame" to "Aluminium Alloy 8.5mm",
                    "Dimensi" to "210 x 210 x 135 cm"
                ),
                includedItems = listOf("Inner & Outer Tent", "2 Set Frame Alloy", "14 Pasak Aluminium", "Tali Guyline", "Tas Tenda"),
                rentalRules = listOf("Dilarang menyalakan kompor di dalam tenda", "Periksa kelengkapan pasak dan frame sebelum pulang"),
                deliveryMethods = listOf("Self Pickup", "Instant Courier")
            ),
            RentalItem(
                id = "seed_item_6",
                ownerId = "seed_owner_2",
                ownerName = "Nadia Kusuma",
                ownerLocation = "Tangerang",
                title = "Portable Projector Full HD Mini Cinema",
                category = "Audio & Visual",
                description = "Proyektor portabel Full HD 1080p dengan speaker stereo bawaan dan koneksi HDMI/Wi-Fi Screen Mirroring untuk nobar, presentasi, atau acara keluarga.",
                condition = "Like New",
                location = "Tangerang",
                pricePerHour = 30000L,
                pricePerDay = 150000L,
                pricePerWeek = 850000L,
                defaultRentUnit = RentUnit.DAY,
                stock = 2,
                imageResName = "img_hero_banner",
                specifications = mapOf(
                    "Resolusi Native" to "1920 x 1080 Full HD",
                    "Brightness" to "450 ANSI Lumens",
                    "Input" to "HDMI, USB, Wi-Fi Casting",
                    "Ukuran Proyeksi" to "40 - 150 inci"
                ),
                includedItems = listOf("Unit Proyektor", "Kabel Power", "Kabel HDMI 2m", "Remote Control", "Mini Tripod"),
                rentalRules = listOf("Gunakan di ruangan teduh/indoor untuk hasil optimal", "Biarkan kipas pendingin mati otomatis sebelum mencabut listrik"),
                deliveryMethods = listOf("Self Pickup", "Instant Courier")
            )
        )
    }

    private fun createInitialReviews(seedItems: List<RentalItem>): List<ReviewItem> {
        if (seedItems.size < 6) return emptyList()
        return listOf(
            ReviewItem(itemId = seedItems[0].id, reviewerId = "rev_1", reviewerName = "Dimas Saputra", rating = 5, comment = "Kamera mulus banget, baterai awet dan hasil foto tajam. Pemilik sangat responsif."),
            ReviewItem(itemId = seedItems[0].id, reviewerId = "rev_2", reviewerName = "Clara Wijaya", rating = 5, comment = "Lensa bersih tanpa jamur, siap pakai langsung untuk liputan event."),
            ReviewItem(itemId = seedItems[1].id, reviewerId = "rev_3", reviewerName = "Reza Mahendra", rating = 5, comment = "MacBook kencang banget buat render video 4K, charger original lengkap."),
            ReviewItem(itemId = seedItems[2].id, reviewerId = "rev_4", reviewerName = "Fajar Nugroho", rating = 4, comment = "Carrier nyaman di punggung meski bawa beban berat ke Gunung Gede."),
            ReviewItem(itemId = seedItems[3].id, reviewerId = "rev_5", reviewerName = "Sinta Maharani", rating = 5, comment = "Stabilisasi GoPro Hero 12 juara! Dipakai snorkeling aman tanpa bocor."),
            ReviewItem(itemId = seedItems[4].id, reviewerId = "rev_6", reviewerName = "Hendra Gunawan", rating = 4, comment = "Tenda luas dan tahan hujan deras semalaman di camp."),
            ReviewItem(itemId = seedItems[5].id, reviewerId = "rev_7", reviewerName = "Putri Ayu", rating = 5, comment = "Gambar proyektor terang dan jernih buat acara nobar di rumah.")
        )
    }

    companion object {
        private const val PREFS_NAME = "loopy_marketplace_prefs"
        private const val KEY_INITIAL_SEEDED = "initial_6_items_seeded_v1"
        private const val KEY_ITEMS = "rental_items_json_v1"
        private const val KEY_ORDERS = "rental_orders_json_v1"
        private const val KEY_REVIEWS = "rental_reviews_json_v1"
        private const val KEY_FAVORITES = "favorite_item_ids_v1"
        private const val KEY_RECENT_SEARCHES = "recent_searches_v1"
        private const val KEY_NOTIFICATIONS = "notifications_v1"

        @Volatile
        private var INSTANCE: AppRepository? = null

        fun getInstance(context: Context): AppRepository {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: AppRepository(context.applicationContext).also { INSTANCE = it }
            }
        }

        fun formatRupiah(amount: Long): String {
            val formatter = NumberFormat.getInstance(Locale("in", "ID"))
            return "Rp ${formatter.format(amount)}"
        }

        fun defaultImageResForCategory(category: String): String {
            return when (category.lowercase()) {
                "camera" -> "img_camera"
                "electronics" -> "img_macbook"
                "outdoor" -> "img_backpack"
                "audio & visual" -> "img_hero_banner"
                else -> "img_hero_banner"
            }
        }
    }

    fun insertIncomingDemoOrder(order: RentalOrder) {
        val updated = listOf(order) + _orders.value
        _orders.value = updated
        saveOrders(updated)
    }
}