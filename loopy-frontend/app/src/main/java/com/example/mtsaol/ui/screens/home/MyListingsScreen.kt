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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mtsaol.ui.components.RentalItemImage
import com.example.mtsaol.ui.theme.LoopyBgCream
import com.example.mtsaol.ui.theme.LoopyDarkTeal
import com.example.mtsaol.ui.theme.LoopyInputBorder
import com.example.mtsaol.ui.theme.LoopyRedText
import com.example.mtsaol.ui.theme.LoopyTextDark
import com.example.mtsaol.ui.theme.LoopyTextMuted
import com.example.mtsaol.ui.viewmodel.MainViewModel

@Composable
fun MyListingsScreen(
    viewModel: MainViewModel,
    onEditItem: (String) -> Unit,
    onSelectItem: (String) -> Unit
) {
    val myItems by viewModel.myItems.collectAsState()
    val isLoading by viewModel.isLoadingItems.collectAsState()
    val itemsError by viewModel.itemsError.collectAsState()
    var itemToDelete by remember { mutableStateOf<com.example.mtsaol.data.RentalItem?>(null) }
    var isDeleting by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.fetchMyItems()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(LoopyBgCream),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "My Listings (${myItems.size})",
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                color = LoopyTextDark
            )
        }

        if (!itemsError.isNullOrBlank()) {
            item {
                Text(itemsError.orEmpty(), color = LoopyRedText, fontSize = 12.sp)
            }
        }

        if (isLoading && myItems.isEmpty()) {
            item {
                Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = LoopyDarkTeal)
                }
            }
        } else if (myItems.isEmpty()) {
            item {
                Text("Belum ada barang milik Anda.", color = LoopyTextMuted, fontSize = 14.sp)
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
                                .size(60.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.title, fontWeight = FontWeight.Bold, color = LoopyTextDark, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${item.category} • ${item.transactionType}", fontSize = 12.sp, color = LoopyTextMuted)
                        }
                        IconButton(onClick = { onEditItem(item.id) }) {
                            Icon(Icons.Outlined.Edit, contentDescription = "Edit", tint = LoopyDarkTeal)
                        }
                        IconButton(
                            enabled = !isDeleting,
                            onClick = {
                                android.util.Log.d("LOOPY_DELETE_DEBUG", "Trash icon clicked for item=${item.id}")
                                itemToDelete = item
                            }
                        ) {
                            Icon(Icons.Outlined.Delete, contentDescription = "Delete", tint = LoopyRedText)
                        }
                    }
                }
            }
        }
    }

    val targetItem = itemToDelete
    if (targetItem != null) {
        android.util.Log.d("LOOPY_DELETE_DEBUG", "Confirm dialog rendered for item=${targetItem.id}")
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { if (!isDeleting) itemToDelete = null },
            title = { Text("Delete Item?", fontWeight = FontWeight.Bold, color = LoopyDarkTeal) },
            text = { Text("Are you sure you want to delete this item? This action cannot be undone.") },
            confirmButton = {
                androidx.compose.material3.TextButton(
                    enabled = !isDeleting,
                    onClick = {
                        if (isDeleting) return@TextButton
                        android.util.Log.d("LOOPY_DELETE_DEBUG", "Dialog Delete confirmed for item=${targetItem.id}")
                        isDeleting = true
                        viewModel.deleteItemRemote(targetItem.id)
                        isDeleting = false
                        itemToDelete = null
                    }
                ) {
                    Text(if (isDeleting) "Deleting..." else "Delete", color = LoopyRedText, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(
                    enabled = !isDeleting,
                    onClick = { itemToDelete = null }
                ) {
                    Text("Cancel", color = LoopyTextMuted)
                }
            }
        )
    }
}
