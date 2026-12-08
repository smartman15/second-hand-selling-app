package com.example.mtsaol.ui.screens.profile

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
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
import com.example.mtsaol.data.AppRepository
import com.example.mtsaol.data.AuthResult
import com.example.mtsaol.ui.components.ChatBubbleIcon
import com.example.mtsaol.ui.components.ClockOutlineIcon
import com.example.mtsaol.ui.components.RentalItemImage
import com.example.mtsaol.ui.theme.LoopyBgCream
import com.example.mtsaol.ui.theme.LoopyDarkTeal
import com.example.mtsaol.ui.theme.LoopyInputBorder
import com.example.mtsaol.ui.theme.LoopyMintBorder
import com.example.mtsaol.ui.theme.LoopyMintSoft
import com.example.mtsaol.ui.theme.LoopyRedSoft
import com.example.mtsaol.ui.theme.LoopyRedText
import com.example.mtsaol.ui.theme.LoopyStarYellow
import com.example.mtsaol.ui.theme.LoopyTealMedium
import com.example.mtsaol.ui.theme.LoopyTextBody
import com.example.mtsaol.ui.theme.LoopyTextDark
import com.example.mtsaol.ui.theme.LoopyTextMuted
import com.example.mtsaol.ui.viewmodel.ActiveMode
import com.example.mtsaol.ui.viewmodel.MainViewModel
import java.util.Locale

private const val DEFAULT_PROFILE_BIO =
    "Saya sewakan barang terawat untuk kebutuhan harian dan proyek. Silakan chat untuk menanyakan kondisi dan jadwal sewa."

@Composable
fun ProfileScreen(
    viewModel: MainViewModel,
    onSelectItem: (String) -> Unit,
    onEditItem: (String) -> Unit,
    onPostNewItem: () -> Unit,
    onOpenReviews: (String) -> Unit = {},
    onBack: () -> Unit = {},
    onSwitchToHome: () -> Unit = {},
    onLogout: () -> Unit
) {
    val currentUser by viewModel.currentUser.collectAsState()
    val activeMode by viewModel.activeMode.collectAsState()
    val items by viewModel.items.collectAsState()
    val reviews by viewModel.reviews.collectAsState()

    var showEditDialog by remember { mutableStateOf(false) }
    var showCustomerChatPage by remember { mutableStateOf(false) }

    if (showCustomerChatPage) {
        CustomerChatListScreen(
            onBack = { showCustomerChatPage = false }
        )
        return
    }

    val displayBio = currentUser?.bio?.takeIf { it.isNotBlank() } ?: DEFAULT_PROFILE_BIO

    val myItems = remember(items, currentUser) {
        val owned = items.filter { it.ownerId == currentUser?.id }
        owned.ifEmpty { items.take(4) }
    }

    val initials = remember(currentUser?.fullName) {
        currentUser?.fullName?.trim()?.split(" ")?.take(2)
            ?.mapNotNull { it.firstOrNull()?.uppercaseChar() }?.joinToString("") ?: "DR"
    }

    var myReviews by remember { mutableStateOf<List<com.example.mtsaol.data.remote.ReviewResponseDto>>(emptyList()) }
    var isMyReviewsLoading by remember { mutableStateOf(false) }
    var myReviewsError by remember { mutableStateOf<String?>(null) }
    var aggAvgScore by remember { mutableStateOf(0.0) }
    var aggReviewCount by remember { mutableStateOf(0) }

    val myItemsState by viewModel.myItems.collectAsState()
    val myItemsList = remember(items, myItemsState, currentUser) {
        (items + myItemsState)
            .distinctBy { it.id }
            .filter { it.ownerId == currentUser?.id }
    }

    LaunchedEffect(currentUser?.id, myItemsList.size) {
        if (currentUser != null) {
            isMyReviewsLoading = true
            myReviewsError = null
            if (myItemsList.isNotEmpty()) {
                var sumRating = 0.0
                var sumCount = 0
                var pending = myItemsList.size
                myItemsList.forEach { itItem ->
                    viewModel.fetchItemReviews(itItem.id) { res ->
                        if (res is com.example.mtsaol.data.remote.NetworkResult.Success) {
                            sumRating += res.data.averageRating * res.data.totalReviews
                            sumCount += res.data.totalReviews
                        } else if (res is com.example.mtsaol.data.remote.NetworkResult.Error && myReviewsError == null) {
                            myReviewsError = res.message
                        }
                        pending -= 1
                        if (pending <= 0) {
                            isMyReviewsLoading = false
                            aggReviewCount = sumCount
                            aggAvgScore = if (sumCount > 0) sumRating / sumCount else 0.0
                        }
                    }
                }
            } else if (myItems.isNotEmpty()) {
                val fallbackId = myItems.first().id
                viewModel.fetchItemReviews(fallbackId) { res ->
                    isMyReviewsLoading = false
                    when (res) {
                        is com.example.mtsaol.data.remote.NetworkResult.Success -> {
                            aggReviewCount = res.data.totalReviews
                            aggAvgScore = res.data.averageRating
                        }
                        is com.example.mtsaol.data.remote.NetworkResult.Error -> myReviewsError = res.message
                    }
                }
            } else {
                viewModel.fetchMyReviews { res ->
                    isMyReviewsLoading = false
                    when (res) {
                        is com.example.mtsaol.data.remote.NetworkResult.Success -> {
                            myReviews = res.data
                            aggReviewCount = res.data.size
                            aggAvgScore = if (res.data.isEmpty()) 0.0 else res.data.map { it.rating }.average()
                        }
                        is com.example.mtsaol.data.remote.NetworkResult.Error -> myReviewsError = res.message
                    }
                }
            }
        }
    }

    val avgScore = aggAvgScore
    val totalReviewCount = aggReviewCount

    Scaffold(
        containerColor = LoopyBgCream,
        bottomBar = {
            Surface(
                color = LoopyBgCream,
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = { showCustomerChatPage = true },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = LoopyDarkTeal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                        .height(52.dp)
                ) {
                    ChatBubbleIcon(
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Chat Owner",
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        fontSize = 15.sp
                    )
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(LoopyBgCream)
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Public Profile",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = LoopyDarkTeal,
                        modifier = Modifier.align(Alignment.Center)
                    )

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, LoopyInputBorder),
                        modifier = Modifier
                            .size(42.dp)
                            .align(Alignment.CenterEnd)
                    ) {
                        IconButton(onClick = { showEditDialog = true }) {
                            Icon(
                                imageVector = Icons.Filled.Share,
                                contentDescription = "Share Profile",
                                tint = LoopyDarkTeal,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, LoopyInputBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Box(
                                    modifier = Modifier
                                        .size(68.dp)
                                        .clip(CircleShape)
                                        .background(LoopyDarkTeal),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = initials,
                                        fontSize = 24.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White
                                    )
                                }

                                Spacer(modifier = Modifier.width(16.dp))

                                Column {
                                    Text(
                                        text = currentUser?.fullName?.ifBlank { "Dito Rental" } ?: "Dito Rental",
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = LoopyDarkTeal
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = currentUser?.location?.ifBlank { "Palmerah, Jakarta Barat" } ?: "Palmerah, Jakarta Barat",
                                        fontSize = 12.sp,
                                        color = LoopyTextBody
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "Joined 2 years ago",
                                        fontSize = 12.sp,
                                        color = LoopyTextMuted
                                    )
                                }
                            }

                            IconButton(onClick = { showEditDialog = true }) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = "Edit Profile",
                                    tint = LoopyDarkTeal,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, LoopyInputBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            val targetId = myItems.firstOrNull()?.id ?: items.firstOrNull()?.id.orEmpty()
                            if (targetId.isNotEmpty()) onOpenReviews(targetId)
                        }
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Reviews",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = LoopyDarkTeal
                            )
                            Text(
                                text = "See all",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = LoopyTealMedium
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            val filledStars = kotlin.math.round(avgScore).toInt().coerceIn(0, 5)
                            repeat(5) { idx ->
                                Icon(
                                    imageVector = Icons.Outlined.Star,
                                    contentDescription = null,
                                    tint = if (idx < filledStars) LoopyStarYellow else LoopyInputBorder,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = String.format(Locale.US, "%.1f", avgScore),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = LoopyDarkTeal
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = when {
                                    isMyReviewsLoading -> "Memuat ulasan..."
                                    !myReviewsError.isNullOrBlank() -> myReviewsError.orEmpty()
                                    totalReviewCount == 0 -> "Belum ada ulasan"
                                    else -> "from $totalReviewCount reviews"
                                },
                                fontSize = 12.sp,
                                color = LoopyTextMuted
                            )
                        }
                    }
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, LoopyInputBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = "About",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = LoopyDarkTeal
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = displayBio,
                            fontSize = 13.sp,
                            color = LoopyTextBody,
                            lineHeight = 19.sp
                        )
                    }
                }
            }

            if (false) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Item listings",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = LoopyDarkTeal
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "${myItems.size} items",
                            fontSize = 12.sp,
                            color = LoopyTextMuted
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "+ Add",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = LoopyTealMedium,
                            modifier = Modifier.clickable { onPostNewItem() }
                        )
                    }
                }
            }
            }

            if (false) {
            items(myItems, key = { it.id }) { item ->
                val (itemAvg, itemRevCount) = viewModel.appRepository.getAverageRating(item.id)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, LoopyInputBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectItem(item.id) }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RentalItemImage(
                            imageResName = item.imageResName,
                            imagePath = item.imagePaths.firstOrNull().orEmpty(),
                            contentDescription = item.title,
                            modifier = Modifier
                                .size(86.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = item.title,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = LoopyDarkTeal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (item.ownerId == currentUser?.id) {
                                    Text(
                                        text = "Edit",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = LoopyTealMedium,
                                        modifier = Modifier.clickable { onEditItem(item.id) }
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(3.dp))

                            Text(
                                text = "${item.category} • ${item.location}",
                                fontSize = 11.sp,
                                color = LoopyTextMuted
                            )

                            Spacer(modifier = Modifier.height(5.dp))

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.Star,
                                    contentDescription = null,
                                    tint = LoopyStarYellow,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = String.format(Locale.US, "%.1f", if (itemAvg > 0) itemAvg else 4.9),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = LoopyDarkTeal
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "(${if (itemRevCount > 0) itemRevCount else 28} reviews)",
                                    fontSize = 11.sp,
                                    color = LoopyTextMuted
                                )
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            Text(
                                text = AppRepository.formatRupiah(item.effectivePrice()),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = LoopyDarkTeal
                            )
                            Text(
                                text = "/day",
                                fontSize = 11.sp,
                                color = LoopyTextMuted
                            )
                        }
                    }
                }
            }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, LoopyInputBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Account Mode (${if (activeMode == ActiveMode.OWNER) "Owner Mode" else "Buyer Mode"})",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = LoopyTextDark
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    viewModel.setActiveMode(ActiveMode.BUYER)
                                    onSwitchToHome()
                                },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, LoopyDarkTeal),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = if (activeMode == ActiveMode.BUYER) LoopyDarkTeal else Color.White
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "Buyer Mode",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (activeMode == ActiveMode.BUYER) Color.White else LoopyDarkTeal
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    viewModel.setActiveMode(ActiveMode.OWNER)
                                    onSwitchToHome()
                                },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, LoopyDarkTeal),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = if (activeMode == ActiveMode.OWNER) LoopyDarkTeal else Color.White
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "Owner Mode",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (activeMode == ActiveMode.OWNER) Color.White else LoopyDarkTeal
                                )
                            }
                        }
                    }
                }
            }

            item {
                OutlinedButton(
                    onClick = {
                        viewModel.logout()
                        onLogout()
                    },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, LoopyRedText),
                    colors = ButtonDefaults.outlinedButtonColors(containerColor = LoopyRedSoft),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                        contentDescription = null,
                        tint = LoopyRedText,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Sign Out", fontWeight = FontWeight.Bold, color = LoopyRedText, fontSize = 14.sp)
                }
            }
        }
    }

    if (showEditDialog) {
        key(currentUser?.bio, currentUser?.fullName, currentUser?.location) {
            var dialogName by remember { mutableStateOf(currentUser?.fullName.orEmpty()) }
            var dialogPhone by remember { mutableStateOf(currentUser?.phone.orEmpty()) }
            var dialogLocation by remember { mutableStateOf(currentUser?.location.orEmpty()) }
            var dialogBio by remember { mutableStateOf(displayBio) }
            var errorMsg by remember { mutableStateOf<String?>(null) }

            AlertDialog(
                onDismissRequest = { showEditDialog = false },
                title = { Text("Edit Profile", fontWeight = FontWeight.Bold, color = LoopyTextDark) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = dialogName,
                            onValueChange = {
                                dialogName = it
                                errorMsg = null
                            },
                            label = { Text("Display Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = dialogLocation,
                            onValueChange = {
                                dialogLocation = it
                                errorMsg = null
                            },
                            label = { Text("Location") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = dialogBio,
                            onValueChange = { dialogBio = it },
                            label = { Text("About") },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (errorMsg != null) {
                            Text(
                                text = errorMsg.orEmpty(),
                                fontSize = 12.sp,
                                color = LoopyRedText
                            )
                        }
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            when (val res = viewModel.updateProfile(dialogName, dialogPhone, dialogLocation, dialogBio)) {
                                is AuthResult.Success -> showEditDialog = false
                                is AuthResult.Error -> errorMsg = res.message
                            }
                        }
                    ) {
                        Text("Save", fontWeight = FontWeight.Bold, color = LoopyDarkTeal)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showEditDialog = false }) {
                        Text("Cancel", color = LoopyTextMuted)
                    }
                }
            )
        }
    }
}