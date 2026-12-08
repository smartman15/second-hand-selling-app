package com.example.mtsaol.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.AccountBox
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mtsaol.data.AppRepository
import com.example.mtsaol.data.RentalItem
import com.example.mtsaol.ui.components.RentalItemImage
import com.example.mtsaol.ui.theme.LoopyAmber
import com.example.mtsaol.ui.theme.LoopyBgCream
import com.example.mtsaol.ui.theme.LoopyDarkTeal
import com.example.mtsaol.ui.theme.LoopyRedText
import com.example.mtsaol.ui.theme.LoopyStarYellow
import com.example.mtsaol.ui.theme.LoopyTealMedium
import com.example.mtsaol.ui.theme.LoopyTextBody
import com.example.mtsaol.ui.theme.LoopyTextDark
import com.example.mtsaol.ui.theme.LoopyTextMuted
import com.example.mtsaol.ui.viewmodel.MainViewModel
import java.util.Locale

data class HomeCategoryItem(val title: String, val filterValue: String, val icon: ImageVector)

@Composable
fun HomeScreen(
    viewModel: MainViewModel,
    onOpenSearch: () -> Unit,
    onSelectCategory: (String) -> Unit,
    onSeeAllExplore: () -> Unit,
    onSelectItem: (String) -> Unit
) {
    val currentUser by viewModel.currentUser.collectAsState()
    val items by viewModel.items.collectAsState()
    val backendCategories by viewModel.categories.collectAsState()
    val isLoadingItems by viewModel.isLoadingItems.collectAsState()
    val itemsError by viewModel.itemsError.collectAsState()
    val favoriteIds by viewModel.favoriteIds.collectAsState()
    val notifications by viewModel.notifications.collectAsState()

    var showNotificationsDialog by remember { mutableStateOf(false) }
    var showFavoritesDialog by remember { mutableStateOf(false) }
    var bannerIndex by remember { mutableIntStateOf(0) }

    val userNotifications = remember(notifications, currentUser) {
        notifications.filter { it.userId == currentUser?.id }
    }
    val unreadCount = userNotifications.count { !it.isRead }

    val categories = remember(backendCategories) {
        if (backendCategories.isNotEmpty()) {
            backendCategories.map { cat ->
                val icon = when {
                    cat.categoryName.contains("Camera", ignoreCase = true) -> Icons.Outlined.AccountBox
                    cat.categoryName.contains("Outdoor", ignoreCase = true) -> Icons.Outlined.Place
                    cat.categoryName.contains("Audio", ignoreCase = true) -> Icons.Outlined.PlayArrow
                    cat.categoryName.contains("Home", ignoreCase = true) -> Icons.Outlined.Home
                    else -> Icons.Outlined.Build
                }
                HomeCategoryItem(cat.categoryName, cat.categoryName, icon)
            }
        } else {
            listOf(
                HomeCategoryItem("Electronics", "Electronics", Icons.Outlined.Build),
                HomeCategoryItem("Camera", "Camera", Icons.Outlined.AccountBox),
                HomeCategoryItem("Outdoor", "Outdoor", Icons.Outlined.Place),
                HomeCategoryItem("Audio", "Audio & Visual", Icons.Outlined.PlayArrow),
                HomeCategoryItem("Home", "Home & Living", Icons.Outlined.Home)
            )
        }
    }

    val recommendedItems = remember(items, currentUser) {
        items.filter { it.ownerId != currentUser?.id }.distinctBy { it.id }
    }

    val firstName = currentUser?.fullName?.trim()?.split(" ")?.firstOrNull().orEmpty().ifEmpty { "Rina" }
    val userLocation = currentUser?.location?.ifBlank { "Palmerah, Jakarta Barat" } ?: "Palmerah, Jakarta Barat"

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(LoopyBgCream),
        contentPadding = PaddingValues(bottom = 28.dp)
    ) {
        // Header Top sesuai Home Page.png
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Hello, $firstName!",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = LoopyTextDark
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.LocationOn,
                                contentDescription = null,
                                tint = LoopyDarkTeal,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = userLocation,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = LoopyTextBody
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(
                            shape = CircleShape,
                            color = Color.White,
                            shadowElevation = 3.dp,
                            modifier = Modifier.size(44.dp)
                        ) {
                            IconButton(onClick = { showFavoritesDialog = true }) {
                                Icon(
                                    imageVector = if (favoriteIds.isNotEmpty()) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                    contentDescription = "Favorites",
                                    tint = if (favoriteIds.isNotEmpty()) LoopyRedText else LoopyDarkTeal,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }

                        Surface(
                            shape = CircleShape,
                            color = Color.White,
                            shadowElevation = 3.dp,
                            modifier = Modifier.size(44.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    currentUser?.id?.let { viewModel.appRepository.markAllNotificationsRead(it) }
                                    showNotificationsDialog = true
                                }
                            ) {
                                BadgedBox(
                                    badge = {
                                        if (unreadCount > 0) {
                                            Badge { Text(unreadCount.toString()) }
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Notifications,
                                        contentDescription = "Notifications",
                                        tint = LoopyDarkTeal,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Search Bar Putih melengkung sesuai Figma
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clickable { onOpenSearch() }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = "Search",
                                tint = LoopyTextMuted,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Search....",
                                fontSize = 14.sp,
                                color = LoopyTextMuted
                            )
                        }
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = "Filter",
                            tint = LoopyTextMuted,
                            modifier = Modifier
                                .size(20.dp)
                                .clickable { onSeeAllExplore() }
                        )
                    }
                }
            }
        }

        // Hero Banner (#123739 dengan teks "Butuh Sesuatu? Sewa aja.")
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = LoopyDarkTeal,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .clickable { bannerIndex = (bannerIndex + 1) % 2 }
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1.15f)) {
                            Text(
                                text = buildAnnotatedString {
                                    withStyle(SpanStyle(color = Color.White)) {
                                        append(if (bannerIndex == 0) "Temukan Barang Impian?\n" else "Butuh Barang Sementara?\n")
                                    }
                                    withStyle(SpanStyle(color = LoopyAmber)) {
                                        append(if (bannerIndex == 0) "Beli aja." else "Sewa aja.")
                                    }
                                },
                                fontSize = 19.sp,
                                fontWeight = FontWeight.ExtraBold,
                                lineHeight = 24.sp
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (bannerIndex == 0) {
                                    "Temukan dan beli barang yang kamu butuhkan dengan mudah di Loopy."
                                } else {
                                    "Sewa perlengkapan kamera, elektronik, dan outdoor berkualitas di sekitarmu."
                                },
                                fontSize = 11.sp,
                                color = Color(0xFFD5E2DD),
                                lineHeight = 15.sp
                            )
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        Box(
                            modifier = Modifier
                                .size(92.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(LoopyTealMedium.copy(alpha = 0.45f))
                        ) {
                            val bannerImage = if (bannerIndex == 0) "img_macbook" else "img_camera"
                            RentalItemImage(
                                imageResName = bannerImage,
                                imagePath = "",
                                contentDescription = "Banner Item",
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    // 3 Dots Indicator di bawah banner persis Figma
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(top = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        repeat(2) { dot ->
                            Box(
                                modifier = Modifier
                                    .size(if (dot == bannerIndex) 6.dp else 5.dp)
                                    .clip(CircleShape)
                                    .background(if (dot == bannerIndex) Color.White else Color.White.copy(alpha = 0.35f))
                            )
                        }
                    }
                }
            }
        }

        // Categories Section persis Home Page.png
        item {
            Column(modifier = Modifier.padding(top = 18.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Categories",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = LoopyTextDark
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { onSeeAllExplore() }
                    ) {
                        Text(
                            text = "View all",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = LoopyTextDark
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = LoopyTextDark,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    categories.forEach { cat ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White,
                            shadowElevation = 2.dp,
                            modifier = Modifier
                                .size(width = 76.dp, height = 78.dp)
                                .clickable { onSelectCategory(cat.filterValue) }
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(6.dp)
                            ) {
                                Icon(
                                    imageVector = cat.icon,
                                    contentDescription = cat.title,
                                    tint = LoopyDarkTeal,
                                    modifier = Modifier.size(26.dp)
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = cat.title,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = LoopyTextDark,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // Recommendations for you Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Recommendations for you",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = LoopyTextDark
                    )
                    Text(
                        text = "Popular rented items",
                        fontSize = 12.sp,
                        color = LoopyTextMuted
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable { onSeeAllExplore() }
                ) {
                    Text(
                        text = "View all",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = LoopyTextDark
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = LoopyTextDark,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }

        if (isLoadingItems && recommendedItems.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = LoopyDarkTeal)
                }
            }
        } else if (itemsError != null && recommendedItems.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = itemsError ?: "Gagal memuat rekomendasi barang.",
                        color = LoopyTextMuted,
                        fontSize = 13.sp
                    )
                    Button(
                        onClick = {
                            viewModel.fetchCategories()
                            viewModel.fetchItems()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = LoopyDarkTeal)
                    ) {
                        Text("Coba Lagi", color = Color.White)
                    }
                }
            }
        } else if (!isLoadingItems && recommendedItems.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 28.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Belum ada barang tersedia.",
                        color = LoopyTextMuted,
                        fontSize = 13.sp
                    )
                }
            }
        } else {
            val rows = recommendedItems.chunked(2)
            items(rows.size) { rowIdx ->
                val pair = rows[rowIdx]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    pair.forEach { item ->
                        val (avgRating, count) = viewModel.appRepository.getAverageRating(item.id)
                        FigmaProductCard(
                            item = item,
                            isFavorite = favoriteIds.contains(item.id),
                            avgRating = avgRating,
                            reviewCount = count,
                            onToggleFavorite = { viewModel.toggleFavorite(item.id) },
                            onClick = { onSelectItem(item.id) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (pair.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }

    if (showNotificationsDialog) {
        AlertDialog(
            onDismissRequest = { showNotificationsDialog = false },
            title = { Text("Notifications", fontWeight = FontWeight.Bold, color = LoopyTextDark) },
            text = {
                if (userNotifications.isEmpty()) {
                    Text("Belum ada notifikasi baru.", color = LoopyTextBody)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        userNotifications.take(6).forEach { notif ->
                            Column {
                                Text(notif.title, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = LoopyTextDark)
                                Text(notif.message, fontSize = 12.sp, color = LoopyTextBody)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showNotificationsDialog = false }) {
                    Text("Tutup", color = LoopyDarkTeal, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    if (showFavoritesDialog) {
        val favItems = items.filter { favoriteIds.contains(it.id) }
        AlertDialog(
            onDismissRequest = { showFavoritesDialog = false },
            title = { Text("Saved Favorites (${favItems.size})", fontWeight = FontWeight.Bold, color = LoopyTextDark) },
            text = {
                if (favItems.isEmpty()) {
                    Text("Belum ada barang favorit.", color = LoopyTextBody)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        favItems.forEach { fav ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        showFavoritesDialog = false
                                        onSelectItem(fav.id)
                                    },
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(fav.title, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = LoopyTextDark, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${AppRepository.formatRupiah(fav.effectivePrice())}${fav.defaultRentUnit.suffix}", fontSize = 12.sp, color = LoopyTealMedium)
                                }
                                Text("Buka", fontSize = 12.sp, color = LoopyDarkTeal, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showFavoritesDialog = false }) {
                    Text("Tutup", color = LoopyDarkTeal, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
fun FigmaProductCard(
    item: RentalItem,
    isFavorite: Boolean,
    avgRating: Double,
    reviewCount: Int,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.clickable { onClick() }
    ) {
        // Foto kotak sudut melengkung 16.dp dengan tombol hati lingkaran di pojok kanan atas persis Figma
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(162.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFFE7E5DE))
        ) {
            RentalItemImage(
                imageResName = item.imageResName,
                imagePath = item.imagePaths.firstOrNull().orEmpty(),
                contentDescription = item.title,
                modifier = Modifier.fillMaxSize()
            )

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = LoopyDarkTeal.copy(alpha = 0.9f),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
            ) {
                Text(
                    text = item.transactionType,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }

            Surface(
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.85f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .size(28.dp)
                    .clickable { onToggleFavorite() }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = "Favorite",
                        tint = if (isFavorite) LoopyRedText else LoopyDarkTeal,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = item.title,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = LoopyTextDark,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(3.dp))

        // Baris lokasi & rating persis Figma: "📍 Palmerah   ★ 4.9 (28)"
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Outlined.LocationOn,
                    contentDescription = null,
                    tint = LoopyTextMuted,
                    modifier = Modifier.size(12.dp)
                )
                Spacer(modifier = Modifier.width(2.dp))
                Text(
                    text = item.location.substringBefore(","),
                    fontSize = 11.sp,
                    color = LoopyTextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.Star,
                    contentDescription = null,
                    tint = LoopyStarYellow,
                    modifier = Modifier.size(12.dp)
                )
                Spacer(modifier = Modifier.width(2.dp))
                Text(
                    text = if (reviewCount > 0) String.format(Locale.US, "%.1f (%d)", avgRating, reviewCount) else "4.9 (12)",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = LoopyTextDark
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        when (item.transactionType.uppercase()) {
            "SALE" -> {
                val salePrice = item.sellingPrice
                Text(
                    text = if (salePrice != null && salePrice > 0L) {
                        AppRepository.formatRupiah(salePrice)
                    } else {
                        "Harga tidak tersedia"
                    },
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = LoopyTextDark
                )
            }
            "BOTH" -> {
                val rentPrice = item.effectivePrice()
                val salePrice = item.sellingPrice
                Column {
                    if (rentPrice > 0L) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = AppRepository.formatRupiah(rentPrice),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = LoopyTextDark
                            )
                            Text(
                                text = item.defaultRentUnit.suffix,
                                fontSize = 11.sp,
                                color = LoopyTextMuted,
                                modifier = Modifier.padding(start = 2.dp, bottom = 1.dp)
                            )
                        }
                    }
                    if (salePrice != null && salePrice > 0L) {
                        Text(
                            text = "Beli ${AppRepository.formatRupiah(salePrice)}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = LoopyTealMedium
                        )
                    }
                    if (rentPrice <= 0L && (salePrice == null || salePrice <= 0L)) {
                        Text(
                            text = "Harga tidak tersedia",
                            fontSize = 12.sp,
                            color = LoopyTextMuted
                        )
                    }
                }
            }
            else -> {
                val rentPrice = item.effectivePrice()
                if (rentPrice > 0L) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = AppRepository.formatRupiah(rentPrice),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = LoopyTextDark
                        )
                        Text(
                            text = item.defaultRentUnit.suffix,
                            fontSize = 11.sp,
                            color = LoopyTextMuted,
                            modifier = Modifier.padding(start = 2.dp, bottom = 1.dp)
                        )
                    }
                } else {
                    Text(
                        text = "Harga tidak tersedia",
                        fontSize = 12.sp,
                        color = LoopyTextMuted
                    )
                }
            }
        }
    }
}