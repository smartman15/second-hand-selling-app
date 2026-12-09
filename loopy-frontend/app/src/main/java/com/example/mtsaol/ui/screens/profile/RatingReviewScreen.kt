package com.example.mtsaol.ui.screens.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mtsaol.ui.theme.LoopyBgCream
import com.example.mtsaol.ui.theme.LoopyDarkTeal
import com.example.mtsaol.ui.theme.LoopyInputBorder
import com.example.mtsaol.ui.theme.LoopyMintBorder
import com.example.mtsaol.ui.theme.LoopyMintSoft
import com.example.mtsaol.ui.theme.LoopyRedText
import com.example.mtsaol.ui.theme.LoopyStarYellow
import com.example.mtsaol.ui.theme.LoopyTextBody
import com.example.mtsaol.ui.theme.LoopyTextDark
import com.example.mtsaol.ui.theme.LoopyTextMuted
import com.example.mtsaol.data.remote.ItemReviewsSummaryDto
import com.example.mtsaol.data.remote.NetworkResult
import com.example.mtsaol.ui.viewmodel.MainViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class SampleUiReview(
    val id: String,
    val initials: String,
    val name: String,
    val dateLabel: String,
    val productName: String,
    val rating: Int,
    val comment: String,
    val asOwner: Boolean
)

@Composable
fun RatingReviewScreen(
    itemId: String,
    viewModel: MainViewModel,
    onBack: () -> Unit
) {
    val items by viewModel.items.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()
    val myOrders by viewModel.myOrders.collectAsState()
    val myRentals by viewModel.myRentals.collectAsState()

    var reviewsSummary by remember { mutableStateOf<ItemReviewsSummaryDto?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }
    var submitError by remember { mutableStateOf<String?>(null) }

    val reviewableOrder = remember(myOrders, itemId) {
        myOrders.firstOrNull { order ->
            order.itemId == itemId && order.orderStatus in setOf("ACTIVE", "COMPLETED")
        }
    }
    val reviewableRental = remember(myRentals, itemId) {
        myRentals.firstOrNull { rental ->
            rental.itemId == itemId && rental.rentalStatus in setOf("ACTIVE", "COMPLETED")
        }
    }
    val canSubmitReview = reviewableOrder != null || reviewableRental != null

    fun loadReviews() {
        if (itemId.isBlank()) return
        isLoading = true
        errorMessage = null
        viewModel.fetchItemReviews(itemId) { res ->
            isLoading = false
            when (res) {
                is NetworkResult.Success -> reviewsSummary = res.data
                is NetworkResult.Error -> errorMessage = res.message
            }
        }
    }

    LaunchedEffect(itemId) {
        loadReviews()
    }

    var selectedRoleTab by remember { mutableIntStateOf(0) } // 0: Sebagai Pemilik, 1: Sebagai Penyewa
    var selectedStarFilter by remember { mutableIntStateOf(0) } // 0: Semua, 5, 4, 3
    var sortOrder by remember { mutableStateOf("Terbaru") }
    var showSortDialog by remember { mutableStateOf(false) }
    var showWriteDialog by remember { mutableStateOf(false) }
    var ratingInput by remember { mutableIntStateOf(5) }
    var commentInput by remember { mutableStateOf("") }

    val dateFormatter = remember { SimpleDateFormat("dd MMM yyyy", Locale("id", "ID")) }

    val combinedReviews = remember(reviewsSummary, items, itemId) {
        val prod = items.find { it.id == itemId }?.title ?: "Produk Loopy"
        reviewsSummary?.reviews.orEmpty().map { rev ->
            val reviewerName = rev.user?.name?.ifBlank { rev.user.username } ?: "Pengguna"
            val init = reviewerName.trim().split(" ").take(2)
                .mapNotNull { it.firstOrNull()?.uppercaseChar() }.joinToString("").ifEmpty { "LP" }
            val dateLabel = rev.createdAt.take(10).ifBlank { dateFormatter.format(Date()) }
            SampleUiReview(
                id = rev.reviewId,
                initials = init,
                name = reviewerName,
                dateLabel = dateLabel,
                productName = prod,
                rating = rev.rating,
                comment = rev.reviewDesc.orEmpty(),
                asOwner = true
            )
        }
    }

    val displayedReviews = remember(combinedReviews, selectedRoleTab, selectedStarFilter, sortOrder) {
        val byRole = combinedReviews.filter { if (selectedRoleTab == 0) it.asOwner else !it.asOwner }
        val byStar = byRole.filter { selectedStarFilter == 0 || it.rating == selectedStarFilter }
        when (sortOrder) {
            "Rating Tertinggi" -> byStar.sortedByDescending { it.rating }
            "Rating Terendah" -> byStar.sortedBy { it.rating }
            else -> byStar
        }
    }

    val distribution = listOf(
        Triple(5, 110, 0.86f),
        Triple(4, 14, 0.12f),
        Triple(3, 3, 0.04f),
        Triple(2, 1, 0.02f),
        Triple(1, 0, 0.0f)
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(LoopyBgCream)
            .systemBarsPadding()
    ) {
        // Header Top persis Rating & review.png
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color.White,
                border = BorderStroke(1.dp, LoopyInputBorder),
                modifier = Modifier.size(42.dp)
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = LoopyDarkTeal,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Text(
                text = "Ulasan Saya",
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                color = LoopyDarkTeal
            )

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color.White,
                border = BorderStroke(1.dp, LoopyInputBorder),
                modifier = Modifier.size(42.dp)
            ) {
                IconButton(onClick = { showWriteDialog = true }) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = "Filter / Write",
                        tint = LoopyDarkTeal,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // Card Distribusi Rating 4.8 dari 5 (persis Rating & review.png)
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, LoopyInputBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(0.95f)) {
                            Text(
                                text = "4.8",
                                fontSize = 32.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = LoopyDarkTeal
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                repeat(5) {
                                    Icon(
                                        imageVector = Icons.Outlined.Star,
                                        contentDescription = null,
                                        tint = LoopyStarYellow,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("dari 5", fontSize = 11.sp, color = LoopyTextMuted)
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "128",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = LoopyDarkTeal
                            )
                            Text(
                                text = "Total ulasan",
                                fontSize = 11.sp,
                                color = LoopyTextMuted
                            )
                        }

                        Column(
                            modifier = Modifier.weight(1.25f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            distribution.forEach { (starNum, count, ratio) ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "$starNum",
                                        fontSize = 11.sp,
                                        color = LoopyTextMuted,
                                        modifier = Modifier.width(12.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(50))
                                            .background(LoopyMintSoft)
                                    ) {
                                        if (ratio > 0f) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth(ratio)
                                                    .fillMaxHeight()
                                                    .clip(RoundedCornerShape(50))
                                                    .background(LoopyStarYellow)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "$count",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = LoopyDarkTeal,
                                        modifier = Modifier.width(24.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Segmented Tab: Sebagai Pemilik | Sebagai Penyewa
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = LoopyMintSoft,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.fillMaxWidth().padding(4.dp)) {
                        listOf(0 to "Sebagai Pemilik", 1 to "Sebagai Penyewa").forEach { (idx, title) ->
                            val active = selectedRoleTab == idx
                            Surface(
                                shape = RoundedCornerShape(11.dp),
                                color = if (active) Color(0xFFD8E6DF) else Color.Transparent,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { selectedRoleTab = idx }
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(vertical = 10.dp)
                                ) {
                                    Text(
                                        text = title,
                                        fontSize = 13.sp,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                        color = if (active) LoopyDarkTeal else LoopyTextMuted
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Filter Pills: Semua | 5 Bintang | 4 Bintang | 3 Bintang
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        0 to "Semua",
                        5 to "5 Bintang",
                        4 to "4 Bintang",
                        3 to "3 Bintang"
                    ).forEach { (star, label) ->
                        val selected = selectedStarFilter == star
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (selected) Color(0xFF425958) else Color.White,
                            border = if (selected) null else BorderStroke(1.dp, LoopyInputBorder),
                            modifier = Modifier.clickable { selectedStarFilter = star }
                        ) {
                            Text(
                                text = label,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (selected) Color.White else LoopyTextDark,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            // Baris Urutkan + Dropdown Terbaru v
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Urutkan",
                        fontSize = 13.sp,
                        color = LoopyTextMuted
                    )

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, LoopyInputBorder),
                        modifier = Modifier.clickable { showSortDialog = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = sortOrder,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = LoopyDarkTeal
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("⌄", fontSize = 14.sp, color = LoopyDarkTeal)
                        }
                    }
                }
            }

            // Daftar Kartu Ulasan persis Rating & review.png
            items(displayedReviews, key = { it.id }) { rev ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, LoopyInputBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(LoopyMintSoft),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = rev.initials,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = LoopyDarkTeal
                                    )
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Column {
                                    Text(
                                        text = rev.name,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = LoopyDarkTeal
                                    )
                                    Text(
                                        text = rev.dateLabel,
                                        fontSize = 11.sp,
                                        color = LoopyTextMuted
                                    )
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                repeat(rev.rating) {
                                    Icon(
                                        imageVector = Icons.Outlined.Star,
                                        contentDescription = null,
                                        tint = LoopyStarYellow,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Chip Nama Produk
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = LoopyMintSoft
                        ) {
                            Text(
                                text = rev.productName,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = LoopyDarkTeal,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = rev.comment,
                            fontSize = 13.sp,
                            color = LoopyDarkTeal,
                            lineHeight = 19.sp
                        )
                    }
                }
            }
        }
    }

    if (showSortDialog) {
        AlertDialog(
            onDismissRequest = { showSortDialog = false },
            title = { Text("Urutkan Ulasan", fontWeight = FontWeight.Bold, color = LoopyDarkTeal) },
            text = {
                Column {
                    listOf("Terbaru", "Rating Tertinggi", "Rating Terendah").forEach { opt ->
                        TextButton(
                            onClick = {
                                sortOrder = opt
                                showSortDialog = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(opt, color = LoopyDarkTeal, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            },
            confirmButton = {}
        )
    }

    if (showWriteDialog) {
        AlertDialog(
            onDismissRequest = { showWriteDialog = false },
            title = { Text("Tulis Ulasan Baru", fontWeight = FontWeight.Bold, color = LoopyDarkTeal) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        (1..5).forEach { star ->
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = "Star $star",
                                tint = if (star <= ratingInput) LoopyStarYellow else LoopyInputBorder,
                                modifier = Modifier
                                    .size(30.dp)
                                    .clickable { ratingInput = star }
                            )
                        }
                    }
                    if (!canSubmitReview) {
                        Text(
                            text = "Hanya transaksi dengan status ACTIVE atau COMPLETED yang dapat diberi ulasan.",
                            fontSize = 12.sp,
                            color = LoopyRedText
                        )
                    }
                    if (!submitError.isNullOrBlank()) {
                        Text(
                            text = submitError.orEmpty(),
                            fontSize = 12.sp,
                            color = LoopyRedText
                        )
                    }
                    OutlinedTextField(
                        value = commentInput,
                        onValueChange = { commentInput = it },
                        placeholder = { Text("Tulis ulasan pengalaman sewa...") },
                        minLines = 3,
                        enabled = !isSubmitting,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = canSubmitReview && !isSubmitting,
                    onClick = {
                        if (isSubmitting || !canSubmitReview) return@TextButton
                        isSubmitting = true
                        submitError = null
                        viewModel.submitReviewRemote(
                            orderId = reviewableOrder?.orderId,
                            rentalId = if (reviewableOrder == null) reviewableRental?.rentalId else null,
                            rating = ratingInput,
                            reviewDesc = commentInput.trim().ifBlank { null }
                        ) { res ->
                            isSubmitting = false
                            when (res) {
                                is NetworkResult.Success -> {
                                    commentInput = ""
                                    showWriteDialog = false
                                    loadReviews()
                                }
                                is NetworkResult.Error -> {
                                    submitError = res.message
                                }
                            }
                        }
                    }
                ) {
                    Text(
                        text = if (isSubmitting) "Mengirim..." else "Kirim",
                        fontWeight = FontWeight.Bold,
                        color = if (canSubmitReview && !isSubmitting) LoopyDarkTeal else LoopyTextMuted
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showWriteDialog = false }) {
                    Text("Batal", color = LoopyTextMuted)
                }
            }
        )
    }
}