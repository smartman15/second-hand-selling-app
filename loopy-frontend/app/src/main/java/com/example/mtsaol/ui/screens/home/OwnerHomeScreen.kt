package com.example.mtsaol.ui.screens.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mtsaol.data.AppRepository
import com.example.mtsaol.ui.components.RentalItemImage
import com.example.mtsaol.ui.theme.LoopyBgCream
import com.example.mtsaol.ui.theme.LoopyDarkTeal
import com.example.mtsaol.ui.theme.LoopyInputBorder
import com.example.mtsaol.ui.theme.LoopyMintSoft
import com.example.mtsaol.ui.theme.LoopyTextDark
import com.example.mtsaol.ui.theme.LoopyTextMuted
import com.example.mtsaol.ui.viewmodel.MainViewModel

@Composable
fun OwnerHomeScreen(
    viewModel: MainViewModel,
    onPostNewItem: () -> Unit,
    onEditItem: (String) -> Unit,
    onSelectItem: (String) -> Unit
) {
    val currentUser by viewModel.currentUser.collectAsState()
    val myItems by viewModel.myItems.collectAsState()
    val isLoadingItems by viewModel.isLoadingItems.collectAsState()

    LaunchedEffect(Unit) {
        android.util.Log.d("LOOPY_DELETE_DEBUG", "OwnerHomeScreen LaunchedEffect -> fetchMyItems()")
        viewModel.fetchMyItems()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(LoopyBgCream),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Owner Mode",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = LoopyDarkTeal
                )
                Text(
                    text = "Halo, ${currentUser?.fullName?.ifBlank { "Owner" } ?: "Owner"}",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = LoopyTextDark
                )
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = onPostNewItem,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = LoopyDarkTeal),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Post New Item", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }

        item {
            Text(
                text = "My Listings (${myItems.size})",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = LoopyTextDark
            )
        }

        if (isLoadingItems && myItems.isEmpty()) {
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
        } else if (myItems.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, LoopyInputBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Belum ada barang yang Anda posting.",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = LoopyTextDark
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Tekan tombol Post New Item di atas untuk mulai menyewakan atau menjual barang.",
                            fontSize = 12.sp,
                            color = LoopyTextMuted
                        )
                    }
                }
            }
        } else {
            items(myItems, key = { it.id }) { item ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, LoopyInputBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectItem(item.id) }
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RentalItemImage(
                            imageResName = item.imageResName,
                            imagePath = item.imagePaths.firstOrNull().orEmpty(),
                            contentDescription = item.title,
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = LoopyTextDark,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${item.category} • ${item.transactionType}",
                                fontSize = 12.sp,
                                color = LoopyTextMuted
                            )
                            val priceText = if (item.transactionType == "SALE") {
                                item.sellingPrice?.let { AppRepository.formatRupiah(it) } ?: "Harga tidak tersedia"
                            } else {
                                if (item.pricePerDay > 0L) "${AppRepository.formatRupiah(item.pricePerDay)}/day" else "Harga tidak tersedia"
                            }
                            Text(
                                text = priceText,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = LoopyDarkTeal
                            )
                        }
                        IconButton(onClick = { onEditItem(item.id) }) {
                            Icon(Icons.Outlined.Edit, contentDescription = "Edit Item", tint = LoopyDarkTeal)
                        }
                    }
                }
            }
        }
    }
}
