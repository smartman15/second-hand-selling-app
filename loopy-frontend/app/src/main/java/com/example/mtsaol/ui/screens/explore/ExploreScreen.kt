package com.example.mtsaol.ui.screens.explore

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mtsaol.ui.screens.home.FigmaProductCard
import com.example.mtsaol.ui.theme.LoopyBgCream
import com.example.mtsaol.ui.theme.LoopyDarkTeal
import com.example.mtsaol.ui.theme.LoopyInputBorder
import com.example.mtsaol.ui.theme.LoopyRedText
import com.example.mtsaol.ui.theme.LoopyTealMedium
import com.example.mtsaol.ui.theme.LoopyTextDark
import com.example.mtsaol.ui.theme.LoopyTextMuted
import com.example.mtsaol.ui.viewmodel.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExploreScreen(
    viewModel: MainViewModel,
    onSelectItem: (String) -> Unit
) {
    val items by viewModel.items.collectAsState()
    val favoriteIds by viewModel.favoriteIds.collectAsState()
    val query by viewModel.exploreQuery.collectAsState()
    val selectedCategory by viewModel.exploreCategory.collectAsState()
    val maxPrice by viewModel.exploreMaxPrice.collectAsState()
    val onlyAvailable by viewModel.exploreOnlyAvailable.collectAsState()
    val sortOption by viewModel.exploreSort.collectAsState()

    var selectedSubcategory by remember { mutableStateOf("All") }
    var showFilterSheet by remember { mutableStateOf(false) }
    var showSortDialog by remember { mutableStateOf(false) }

    val categories = listOf("All", "Camera", "Electronics", "Outdoor", "Audio & Visual", "Home & Living")
    val subcategories = listOf("All", "RENTAL", "SALE", "BOTH")

    var selectedListingType by remember { mutableStateOf("ALL") }

    val filteredItems = remember(
        items, query, selectedCategory, selectedSubcategory, selectedListingType, maxPrice, onlyAvailable, sortOption
    ) {
        val q = query.trim().lowercase()
        val list = items.filter { item ->
            val matchQuery = q.isEmpty() ||
                    item.title.lowercase().contains(q) ||
                    item.category.lowercase().contains(q) ||
                    item.location.lowercase().contains(q)
            val matchCat = selectedCategory == "All" || item.category.equals(selectedCategory, ignoreCase = true)
            val matchSub = when (selectedSubcategory) {
                "RENTAL" -> item.transactionType == "RENT"
                "SALE" -> item.transactionType == "SALE"
                "BOTH" -> item.transactionType == "BOTH"
                else -> true
            }
            val matchType = when (selectedListingType) {
                "SALE" -> item.transactionType == "SALE" || item.transactionType == "BOTH"
                "RENT" -> item.transactionType == "RENT" || item.transactionType == "BOTH"
                "BOTH" -> item.transactionType == "BOTH"
                else -> true
            }
            val matchPrice = maxPrice == null || item.effectivePrice() <= maxPrice!!
            val matchStock = !onlyAvailable || item.stock > 0
            matchQuery && matchCat && matchSub && matchType && matchPrice && matchStock
        }
        val subSorted = when (selectedSubcategory) {
            "Popular" -> list.sortedByDescending { viewModel.appRepository.getAverageRating(it.id).second }
            "Best Rated" -> list.sortedWith(
                compareByDescending<com.example.mtsaol.data.RentalItem> { viewModel.appRepository.getAverageRating(it.id).first }
                    .thenByDescending { viewModel.appRepository.getAverageRating(it.id).second }
            )
            else -> list
        }
        when (sortOption) {
            "Harga Terendah" -> subSorted.sortedBy { it.effectivePrice() }
            "Harga Tertinggi" -> subSorted.sortedByDescending { it.effectivePrice() }
            else -> subSorted
        }
    }

    // Maksimal 6 barang (3 baris x 2 kolom)
    val chunkedItems = remember(filteredItems) { filteredItems.take(6).chunked(2) }

    // Satu LazyColumn penuh agar header, kategori, dan 6 produk ikut ter-scroll mulus
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(LoopyBgCream),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, top = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { viewModel.setExploreQuery(it) },
                        placeholder = { Text("Search....", fontSize = 13.sp, color = LoopyTextMuted) },
                        leadingIcon = {
                            Icon(Icons.Outlined.Search, contentDescription = null, tint = LoopyTextMuted, modifier = Modifier.size(18.dp))
                        },
                        trailingIcon = {
                            if (query.isNotEmpty()) {
                                IconButton(onClick = { viewModel.setExploreQuery("") }) {
                                    Icon(Icons.Outlined.Clear, contentDescription = "Clear", modifier = Modifier.size(16.dp))
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White,
                            focusedBorderColor = LoopyDarkTeal,
                            unfocusedBorderColor = Color.Transparent
                        ),
                        modifier = Modifier.weight(1f)
                    )

                    Surface(
                        shape = CircleShape,
                        color = Color.White,
                        shadowElevation = 2.dp,
                        modifier = Modifier.size(46.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (favoriteIds.isNotEmpty()) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = "Favorites",
                                tint = if (favoriteIds.isNotEmpty()) LoopyRedText else LoopyDarkTeal,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White,
                        shadowElevation = 1.dp,
                        modifier = Modifier
                            .weight(1.4f)
                            .height(40.dp)
                            .clickable { showSortDialog = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(sortOption, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = LoopyTextDark)
                            Text("⌄", fontSize = 15.sp, color = LoopyTextDark)
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White,
                        shadowElevation = 1.dp,
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .clickable { showFilterSheet = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Filters", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = LoopyTextDark)
                            Icon(Icons.Outlined.Settings, contentDescription = null, tint = LoopyTextMuted, modifier = Modifier.size(16.dp))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text("Category", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = LoopyTextDark)
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { cat ->
                        val selected = selectedCategory.equals(cat, ignoreCase = true)
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (selected) LoopyTealMedium else Color.White,
                            border = if (selected) null else BorderStroke(1.dp, LoopyInputBorder),
                            modifier = Modifier.clickable {
                                viewModel.setExploreCategory(cat)
                                selectedSubcategory = "All"
                            }
                        ) {
                            Text(
                                text = cat,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (selected) Color.White else LoopyTextDark,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text("Subcategory", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = LoopyTextDark)
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    subcategories.forEach { sub ->
                        val selected = selectedSubcategory.equals(sub, ignoreCase = true)
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (selected) LoopyTealMedium else Color.White,
                            border = if (selected) null else BorderStroke(1.dp, LoopyInputBorder),
                            modifier = Modifier.clickable {
                                selectedSubcategory = sub
                            }
                        ) {
                            Text(
                                text = sub,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (selected) Color.White else LoopyTextDark,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }

        if (chunkedItems.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Tidak ada barang ditemukan",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = LoopyTextDark
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Coba ubah kata kunci atau filter pencarian Anda.",
                            fontSize = 13.sp,
                            color = LoopyTextMuted
                        )
                    }
                }
            }
        } else {
            items(chunkedItems.size) { rowIndex ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    val rowItems = chunkedItems[rowIndex]
                    rowItems.forEach { item ->
                        val isFav = favoriteIds.contains(item.id)
                        val reviewsForItem = remember(item.id) { viewModel.appRepository.getReviewsForItem(item.id) }
                        val avgRating = remember(reviewsForItem) {
                            if (reviewsForItem.isEmpty()) 4.9 else reviewsForItem.map { it.rating }.average()
                        }
                        FigmaProductCard(
                            item = item,
                            isFavorite = isFav,
                            avgRating = avgRating,
                            reviewCount = reviewsForItem.size,
                            onToggleFavorite = { viewModel.toggleFavorite(item.id) },
                            onClick = { onSelectItem(item.id) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (rowItems.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }

    if (showSortDialog) {
        val options = listOf("Paling Sesuai", "Harga Terendah", "Harga Tertinggi")
        AlertDialog(
            onDismissRequest = { showSortDialog = false },
            title = { Text("Urutkan Berdasarkan", fontSize = 16.sp, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    options.forEach { option ->
                        TextButton(
                            onClick = {
                                viewModel.setExploreSort(option)
                                showSortDialog = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = option,
                                    fontSize = 14.sp,
                                    color = if (sortOption == option) LoopyDarkTeal else LoopyTextDark,
                                    fontWeight = if (sortOption == option) FontWeight.Bold else FontWeight.Normal
                                )
                                if (sortOption == option) {
                                    Text("✓", color = LoopyDarkTeal, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {}
        )
    }

    if (showFilterSheet) {
        var tempMaxPriceText by remember(maxPrice) { mutableStateOf(maxPrice?.toInt()?.toString() ?: "") }
        var tempOnlyAvailable by remember(onlyAvailable) { mutableStateOf(onlyAvailable) }

        ModalBottomSheet(
            onDismissRequest = { showFilterSheet = false }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 16.dp)
            ) {
                Text("Filter Pencarian", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = LoopyTextDark)

                Spacer(modifier = Modifier.height(16.dp))

                Text("Maksimum Harga / Hari (Rp)", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = LoopyTextDark)
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = tempMaxPriceText,
                    onValueChange = { tempMaxPriceText = it },
                    placeholder = { Text("Contoh: 200000", fontSize = 13.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { tempOnlyAvailable = !tempOnlyAvailable }
                ) {
                    Checkbox(
                        checked = tempOnlyAvailable,
                        onCheckedChange = { tempOnlyAvailable = it }
                    )
                    Text("Hanya tampilkan produk tersedia (Stok > 0)", fontSize = 14.sp, color = LoopyTextDark)
                }

                Spacer(modifier = Modifier.height(24.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    TextButton(
                        onClick = {
                            viewModel.clearExploreFilters()
                            tempMaxPriceText = ""
                            tempOnlyAvailable = false
                            showFilterSheet = false
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Reset", color = LoopyRedText)
                    }

                    TextButton(
                        onClick = {
                            viewModel.setExploreMaxPrice(tempMaxPriceText.toDoubleOrNull())
                            viewModel.setExploreOnlyAvailable(tempOnlyAvailable)
                            showFilterSheet = false
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Terapkan", color = LoopyDarkTeal, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}