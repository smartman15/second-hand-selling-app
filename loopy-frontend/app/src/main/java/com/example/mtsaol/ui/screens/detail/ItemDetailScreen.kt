package com.example.mtsaol.ui.screens.detail

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mtsaol.data.AppRepository
import com.example.mtsaol.ui.components.OsmLocationPickerDialog
import com.example.mtsaol.ui.components.RentalItemImage
import com.example.mtsaol.ui.screens.profile.CustomerChatListScreen
import com.example.mtsaol.ui.screens.profile.DemoChatStore
import com.example.mtsaol.ui.components.ChatBubbleIcon
import com.example.mtsaol.ui.theme.LoopyBgCream
import com.example.mtsaol.ui.theme.LoopyDarkTeal
import com.example.mtsaol.ui.theme.LoopyInputBorder
import com.example.mtsaol.ui.theme.LoopyMintBorder
import com.example.mtsaol.ui.theme.LoopyMintSoft
import com.example.mtsaol.ui.theme.LoopyRedText
import com.example.mtsaol.ui.theme.LoopyStarYellow
import com.example.mtsaol.ui.theme.LoopyTealMedium
import com.example.mtsaol.ui.theme.LoopyTextBody
import com.example.mtsaol.ui.theme.LoopyTextDark
import com.example.mtsaol.ui.theme.LoopyTextMuted
import com.example.mtsaol.data.remote.NetworkResult
import com.example.mtsaol.ui.viewmodel.ActiveMode
import com.example.mtsaol.ui.viewmodel.MainViewModel
import java.util.Locale

@Composable
fun ItemDetailScreen(
    itemId: String,
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onRentNow: (String) -> Unit,
    onBuyNow: (String) -> Unit = {},
    onEditItem: (String) -> Unit,
    onOpenReviews: (String) -> Unit
) {
    val context = LocalContext.current
    val items by viewModel.items.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()
    val activeMode by viewModel.activeMode.collectAsState()
    val favoriteIds by viewModel.favoriteIds.collectAsState()
    var showPickupMap by remember { mutableStateOf(false) }
    var showDemoChat by remember { mutableStateOf(false) }

    val cachedItem = remember(items, itemId) { items.find { it.id == itemId } }
    var fetchedItem by remember(itemId) { mutableStateOf<com.example.mtsaol.data.RentalItem?>(null) }
    var isFetchingItem by remember(itemId) { mutableStateOf(false) }

    LaunchedEffect(itemId, cachedItem) {
        if (cachedItem == null && fetchedItem == null && itemId.isNotBlank()) {
            isFetchingItem = true
            viewModel.fetchItemById(itemId) { res ->
                isFetchingItem = false
                if (res is NetworkResult.Success) {
                    fetchedItem = res.data
                }
            }
        }
    }

    val item = cachedItem ?: fetchedItem

    if (showDemoChat && item != null) {
        val thread = remember(item.id, item.ownerId) {
            DemoChatStore.openOrCreateThread(
                itemId = item.id,
                ownerId = item.ownerId,
                ownerName = item.ownerName,
                itemTitle = item.title
            )
        }
        CustomerChatListScreen(
            initialThreadId = thread.id,
            onBack = { showDemoChat = false }
        )
        return
    }

    if (item == null) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(LoopyBgCream)
                .systemBarsPadding()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = if (isFetchingItem) "Memuat Detail Barang..." else "Barang Tidak Ditemukan",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = LoopyTextDark
            )
            if (!isFetchingItem) {
                Spacer(modifier = Modifier.height(14.dp))
                Button(onClick = onBack, colors = ButtonDefaults.buttonColors(containerColor = LoopyDarkTeal)) {
                    Text("Kembali", color = Color.White)
                }
            }
        }
        return
    }

    val isOwner = currentUser?.id == item.ownerId
    val isFavorite = favoriteIds.contains(item.id)
    var reviewsSummary by remember { mutableStateOf<com.example.mtsaol.data.remote.ItemReviewsSummaryDto?>(null) }
    var isReviewsLoading by remember { mutableStateOf(false) }
    var reviewsError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(item.id) {
        isReviewsLoading = true
        reviewsError = null
        viewModel.fetchItemReviews(item.id) { res ->
            isReviewsLoading = false
            when (res) {
                is com.example.mtsaol.data.remote.NetworkResult.Success -> reviewsSummary = res.data
                is com.example.mtsaol.data.remote.NetworkResult.Error -> reviewsError = res.message
            }
        }
    }

    val itemReviews = reviewsSummary?.reviews.orEmpty()
    val avgRating = reviewsSummary?.averageRating ?: 0.0
    val totalReviewsCount = reviewsSummary?.totalReviews ?: itemReviews.size

    var selectedImageIdx by remember { mutableIntStateOf(0) }
    var isDescriptionExpanded by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showChatInfoDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = LoopyBgCream,
        bottomBar = {
            Surface(
                color = Color.White,
                shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                shadowElevation = 12.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (showPickupMap) {
                        val pLat = item.specifications["Pickup Latitude"]?.toDoubleOrNull()
                        val pLon = item.specifications["Pickup Longitude"]?.toDoubleOrNull()
                        val pAddr = item.specifications["Pickup Address"].orEmpty()
                        if (pLat != null && pLon != null) {
                            OsmLocationPickerDialog(
                                title = "Lokasi Self Pickup",
                                initialLatitude = pLat,
                                initialLongitude = pLon,
                                initialAddress = pAddr,
                                readOnly = true,
                                onDismiss = { showPickupMap = false },
                                onConfirm = { _, _, _ -> showPickupMap = false }
                            )
                        }
                    }

                    if (isOwner && activeMode == ActiveMode.OWNER) {
                        OutlinedButton(
                            onClick = { onEditItem(item.id) },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, LoopyDarkTeal),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                        ) {
                            Icon(Icons.Outlined.Edit, contentDescription = null, tint = LoopyDarkTeal, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Edit Item", fontWeight = FontWeight.Bold, color = LoopyDarkTeal)
                        }
                        Button(
                            onClick = { showDeleteDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFDE8E8)),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                        ) {
                            Icon(Icons.Outlined.Delete, contentDescription = null, tint = LoopyRedText, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Delete", fontWeight = FontWeight.Bold, color = LoopyRedText)
                        }
                    } else if (isOwner && activeMode == ActiveMode.BUYER) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFF3F4F6),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "Ini adalah listing milik Anda sendiri",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = LoopyTextMuted
                                )
                            }
                        }
                    } else {
                        OutlinedButton(
                            onClick = { showDemoChat = true },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, LoopyInputBorder),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            ChatBubbleIcon(
                                tint = LoopyDarkTeal,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                val pLat = item.specifications["Pickup Latitude"]?.toDoubleOrNull()
                                val pLon = item.specifications["Pickup Longitude"]?.toDoubleOrNull()
                                if (pLat != null && pLon != null) {
                                    showPickupMap = true
                                } else {
                                    showChatInfoDialog = true
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, LoopyInputBorder),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .weight(0.8f)
                                .height(48.dp)
                        ) {
                            Text("Location", fontSize = 13.sp, maxLines = 1, fontWeight = FontWeight.Bold, color = LoopyDarkTeal)
                        }

                        if (item.transactionType.equals("SALE", ignoreCase = true) || item.transactionType.equals("BOTH", ignoreCase = true)) {
                            Button(
                                onClick = { onBuyNow(item.id) },
                                enabled = item.stock > 0,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = LoopyDarkTeal),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Text("Buy Now", fontSize = 13.sp, maxLines = 1, fontWeight = FontWeight.Bold, color = Color.White)
                            }
                        }
                        if (item.transactionType.equals("RENT", ignoreCase = true) || item.transactionType.equals("BOTH", ignoreCase = true)) {
                            Button(
                                onClick = { onRentNow(item.id) },
                                enabled = item.stock > 0,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = LoopyDarkTeal),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .weight(1.1f)
                                    .height(48.dp)
                            ) {
                                Icon(Icons.Outlined.DateRange, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (item.stock > 0) "Choose date" else "Out of Stock",
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(310.dp)
                    .clip(RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp))
                    .background(Color(0xFFE7E5DE))
            ) {
                RentalItemImage(
                    imageResName = item.imageResName,
                    imagePath = item.imagePaths.getOrNull(selectedImageIdx).orEmpty(),
                    contentDescription = item.title,
                    modifier = Modifier.fillMaxSize()
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .systemBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(shape = CircleShape, color = Color.White, shadowElevation = 3.dp, modifier = Modifier.size(40.dp)) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = LoopyDarkTeal)
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(shape = CircleShape, color = Color.White, shadowElevation = 3.dp, modifier = Modifier.size(40.dp)) {
                            IconButton(
                                onClick = {
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(
                                            Intent.EXTRA_TEXT,
                                            "Sewa ${item.title} di Loopy (${AppRepository.formatRupiah(item.effectivePrice())}/day)"
                                        )
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "Bagikan Barang"))
                                }
                            ) {
                                Icon(Icons.Outlined.Share, contentDescription = "Share", tint = LoopyDarkTeal, modifier = Modifier.size(19.dp))
                            }
                        }

                        Surface(shape = CircleShape, color = Color.White, shadowElevation = 3.dp, modifier = Modifier.size(40.dp)) {
                            IconButton(onClick = { viewModel.toggleFavorite(item.id) }) {
                                Icon(
                                    imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                    contentDescription = "Favorite",
                                    tint = if (isFavorite) LoopyRedText else LoopyDarkTeal,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                // 3 Dots di bagian bawah tengah foto
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val count = (item.imagePaths.size).coerceAtLeast(3)
                    repeat(count.coerceAtMost(5)) { idx ->
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(if (idx == selectedImageIdx) Color.White else Color.White.copy(alpha = 0.5f))
                                .clickable { if (idx < item.imagePaths.size) selectedImageIdx = idx }
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp)
            ) {
                Text(
                    text = "${item.category}  •  ${item.condition}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = LoopyTextMuted
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = item.title,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = LoopyTextDark
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Star, contentDescription = null, tint = LoopyStarYellow, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = String.format(Locale.US, "%.1f", avgRating),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = LoopyTextDark
                    )
                    Text(
                        text = " ($totalReviewsCount reviews)",
                        fontSize = 12.sp,
                        color = LoopyTextMuted
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Icon(Icons.Outlined.LocationOn, contentDescription = null, tint = LoopyTextMuted, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(item.location, fontSize = 12.sp, color = LoopyTextMuted)
                }

                Spacer(modifier = Modifier.height(12.dp))

                val isSaleOnly = item.transactionType.equals("SALE", ignoreCase = true)
                val isBothTypes = item.transactionType.equals("BOTH", ignoreCase = true)

                when {
                    isSaleOnly -> {
                        Text(
                            text = AppRepository.formatRupiah(item.sellingPrice ?: 0L),
                            fontSize = 21.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = LoopyTextDark
                        )
                    }
                    isBothTypes -> {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    text = AppRepository.formatRupiah(item.effectivePrice()),
                                    fontSize = 21.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = LoopyTextDark
                                )
                                Text(
                                    text = " /day",
                                    fontSize = 13.sp,
                                    color = LoopyTextMuted,
                                    modifier = Modifier.padding(bottom = 2.dp)
                                )
                            }
                            if ((item.sellingPrice ?: 0L) > 0L) {
                                Text(
                                    text = "Beli ${AppRepository.formatRupiah(item.sellingPrice ?: 0L)}",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = LoopyDarkTeal
                                )
                            }
                        }
                    }
                    else -> {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = AppRepository.formatRupiah(item.effectivePrice()),
                                fontSize = 21.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = LoopyTextDark
                            )
                            Text(
                                text = " /day",
                                fontSize = 13.sp,
                                color = LoopyTextMuted,
                                modifier = Modifier.padding(bottom = 2.dp)
                            )
                        }
                    }
                }

                HorizontalDivider(color = LoopyInputBorder, modifier = Modifier.padding(vertical = 16.dp))

                // Descriptions & Conditions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Info, contentDescription = null, tint = LoopyDarkTeal, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Descriptions & Conditions", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = LoopyTextDark)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                val shownDesc = if (isDescriptionExpanded || item.description.length <= 125) {
                    item.description
                } else {
                    item.description.take(125) + "..."
                }
                Text(shownDesc, fontSize = 13.sp, color = LoopyTextBody, lineHeight = 19.sp)
                if (item.description.length > 125) {
                    Text(
                        text = if (isDescriptionExpanded) "Read Less" else "Read More",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = LoopyDarkTeal,
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .clickable { isDescriptionExpanded = !isDescriptionExpanded }
                    )
                }

                HorizontalDivider(color = LoopyInputBorder, modifier = Modifier.padding(vertical = 16.dp))

                // 2 Kolom Sejajar: Package Contents | Specifications persis Detail Barang.png
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = LoopyDarkTeal, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Package Contents", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = LoopyTextDark)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        val contents = item.includedItems.ifEmpty { listOf("Main unit", "Original accessories", "Carrying bag") }
                        contents.forEach { pkg ->
                            Text("•  $pkg", fontSize = 12.sp, color = LoopyTextBody, modifier = Modifier.padding(vertical = 2.dp))
                        }
                    }

                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .fillMaxHeight()
                            .background(LoopyInputBorder)
                    )

                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Settings, contentDescription = null, tint = LoopyDarkTeal, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Specifications", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = LoopyTextDark)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        val hiddenSpecKeys = setOf(
                            "Pickup Latitude",
                            "Pickup Longitude",
                            "Minimum Duration",
                            "Maximum Duration",
                            "Cancellation Policy",
                            "Late Return Policy",
                            "Damage Liability",
                            "Special Terms"
                        )
                        item.specifications
                            .filterKeys { it !in hiddenSpecKeys }
                            .forEach { (k, v) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(k, fontSize = 11.sp, color = LoopyTextMuted)
                                Text(v, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = LoopyTextDark)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Owner Card Soft Mint (#E7F0EC) persis Detail Barang.png
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = LoopyMintSoft,
                    border = BorderStroke(1.dp, LoopyMintBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(LoopyTealMedium),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.Person, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Rented by", fontSize = 11.sp, color = LoopyTextMuted)
                                Text(item.ownerName, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = LoopyTealMedium)
                                Text("Verified Owner • ${item.ownerLocation}", fontSize = 11.sp, color = LoopyTextMuted)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Rental Rules
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Info, contentDescription = null, tint = LoopyDarkTeal, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Rental Rules", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = LoopyTextDark)
                }
                Spacer(modifier = Modifier.height(8.dp))
                val rules = item.rentalRules.ifEmpty {
                    listOf(
                        "Use carefully and according to its function.",
                        "Late returns will incur a daily rate charge.",
                        "Original ID must be shown upon handover."
                    )
                }
                rules.forEach { rule ->
                    Text("•  $rule", fontSize = 12.sp, color = LoopyTextBody, modifier = Modifier.padding(vertical = 2.dp))
                }

                HorizontalDivider(color = LoopyInputBorder, modifier = Modifier.padding(vertical = 16.dp))

                // User Reviews Preview
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("User Reviews", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = LoopyTextDark)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { onOpenReviews(item.id) }
                    ) {
                        Text("View all", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = LoopyTextDark)
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = LoopyTextDark, modifier = Modifier.size(14.dp))
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                if (isReviewsLoading) {
                    Text("Memuat ulasan...", fontSize = 12.sp, color = LoopyTextMuted)
                } else if (!reviewsError.isNullOrBlank()) {
                    Text(reviewsError.orEmpty(), fontSize = 12.sp, color = LoopyRedText)
                } else if (itemReviews.isEmpty()) {
                    Text("Belum ada ulasan tertulis untuk barang ini.", fontSize = 12.sp, color = LoopyTextMuted)
                } else {
                    itemReviews.take(2).forEach { rev ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, LoopyInputBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = rev.user?.name?.ifBlank { rev.user.username } ?: "Pengguna",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = LoopyTealMedium
                                )
                                Row {
                                    repeat(rev.rating) {
                                        Icon(Icons.Filled.Star, contentDescription = null, tint = LoopyStarYellow, modifier = Modifier.size(13.dp))
                                    }
                                }
                                if (!rev.reviewDesc.isNullOrBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(rev.reviewDesc, fontSize = 12.sp, color = LoopyTextBody)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete Item?", fontWeight = FontWeight.Bold, color = LoopyTextDark) },
            text = { Text("Are you sure you want to delete this item? This action cannot be undone.", color = LoopyTextBody) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteItemRemote(item.id) { res ->
                            if (res is com.example.mtsaol.data.remote.NetworkResult.Success) {
                                showDeleteDialog = false
                                onBack()
                            } else {
                                showDeleteDialog = false
                            }
                        }
                    }
                ) {
                    Text("Delete", color = LoopyRedText, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Cancel", color = LoopyDarkTeal)
                }
            }
        )
    }

    if (showChatInfoDialog) {
        AlertDialog(
            onDismissRequest = { showChatInfoDialog = false },
            title = { Text("Chat with ${item.ownerName}", fontWeight = FontWeight.Bold, color = LoopyTextDark) },
            text = { Text("Fitur chat real-time antar pengguna belum terhubung pada build lokal ini. Gunakan kolom catatan di halaman Choose date untuk berkoordinasi dengan pemilik.", color = LoopyTextBody) },
            confirmButton = {
                TextButton(onClick = { showChatInfoDialog = false }) {
                    Text("Mengerti", color = LoopyDarkTeal, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}