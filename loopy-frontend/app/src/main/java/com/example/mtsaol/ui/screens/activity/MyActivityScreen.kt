package com.example.mtsaol.ui.screens.activity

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mtsaol.data.AppRepository
import com.example.mtsaol.data.OrderStatus
import com.example.mtsaol.data.RentalOrder
import com.example.mtsaol.ui.components.RentalItemImage
import com.example.mtsaol.ui.theme.LoopyAmberSoft
import com.example.mtsaol.ui.theme.LoopyAmberText
import com.example.mtsaol.ui.theme.LoopyBgCream
import com.example.mtsaol.ui.theme.LoopyDarkTeal
import com.example.mtsaol.ui.theme.LoopyInputBorder
import com.example.mtsaol.ui.theme.LoopyMintBorder
import com.example.mtsaol.ui.theme.LoopyMintSoft
import com.example.mtsaol.ui.theme.LoopyRedSoft
import com.example.mtsaol.ui.theme.LoopyRedText
import com.example.mtsaol.ui.theme.LoopyTealMedium
import com.example.mtsaol.ui.theme.LoopyTextBody
import com.example.mtsaol.ui.theme.LoopyTextDark
import com.example.mtsaol.ui.theme.LoopyTextMuted
import com.example.mtsaol.ui.viewmodel.MainViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MyActivityScreen(
    viewModel: MainViewModel,
    onOpenOrderDetail: (String) -> Unit,
    onOpenPayment: (String) -> Unit
) {
    val currentUser by viewModel.currentUser.collectAsState()
    val orders by viewModel.orders.collectAsState()

    androidx.compose.runtime.LaunchedEffect(currentUser?.id) {
        viewModel.ensureIncomingRentalRequests()
    }

    var selectedTabIndex by remember { mutableIntStateOf(0) } // 0: My Rentals, 1: Rental Requests
    var searchText by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("All") }

    val dateFormatter = remember { SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH) }

    val roleOrders = remember(orders, currentUser, selectedTabIndex) {
        if (selectedTabIndex == 0) {
            orders.filter { it.renterId == currentUser?.id }
        } else {
            orders.filter { it.ownerId == currentUser?.id }
        }
    }

    val filteredOrders = remember(roleOrders, searchText, statusFilter) {
        val q = searchText.trim().lowercase()
        roleOrders.filter { order ->
            val matchSearch = q.isEmpty() ||
                    order.itemTitle.lowercase().contains(q) ||
                    order.id.lowercase().contains(q)
            val matchFilter = when (statusFilter) {
                "Needs action" -> order.status in listOf(OrderStatus.PENDING, OrderStatus.APPROVED)
                "Active" -> order.status == OrderStatus.PAID
                "Completed" -> order.status in listOf(OrderStatus.COMPLETED, OrderStatus.REJECTED, OrderStatus.CANCELLED)
                else -> true
            }
            matchSearch && matchFilter
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(LoopyBgCream)
    ) {
        // Header My Activity persis Figma
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            Text(
                text = "My Activity",
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                color = LoopyTextDark,
                modifier = Modifier.align(Alignment.Center)
            )

            Surface(
                shape = CircleShape,
                color = Color.White,
                shadowElevation = 2.dp,
                modifier = Modifier
                    .size(40.dp)
                    .align(Alignment.CenterEnd)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Notifications, contentDescription = "Notifications", tint = LoopyDarkTeal, modifier = Modifier.size(20.dp))
                }
            }
        }

        // Top Segmented Tab (My Rentals | Rental Requests) persis Figma
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = LoopyMintSoft,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth()) {
                listOf(0 to "My Rentals", 1 to "Rental Requests").forEach { (idx, title) ->
                    val active = selectedTabIndex == idx
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { selectedTabIndex = idx }
                            .padding(top = 12.dp)
                    ) {
                        Text(
                            text = title,
                            fontSize = 14.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = if (active) LoopyTextDark else LoopyTextBody
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.5.dp)
                                .background(if (active) LoopyDarkTeal else Color.Transparent)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Search input
        OutlinedTextField(
            value = searchText,
            onValueChange = { searchText = it },
            placeholder = { Text("Search item or transaction ID", fontSize = 12.sp, color = LoopyTextMuted) },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = LoopyTextMuted, modifier = Modifier.size(18.dp)) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White,
                focusedBorderColor = LoopyDarkTeal,
                unfocusedBorderColor = Color.Transparent
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Filter Pills (All | Needs action | Active | Completed)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("All", "Needs action", "Active", "Completed").forEach { filter ->
                val selected = statusFilter == filter
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (selected) LoopyTealMedium else Color.White,
                    border = if (selected) null else BorderStroke(1.dp, LoopyInputBorder),
                    modifier = Modifier.clickable { statusFilter = filter }
                ) {
                    Text(
                        text = filter,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (selected) Color.White else LoopyTextDark,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (filteredOrders.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = if (selectedTabIndex == 0) "Belum Ada Penyewaan" else "Belum Ada Permintaan Sewa",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = LoopyTextDark
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Transaksi penyewaan yang sesuai filter akan tampil di sini.",
                    fontSize = 12.sp,
                    color = LoopyTextMuted
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filteredOrders, key = { it.id }) { order ->
                    FigmaOrderCard(
                        order = order,
                        isIncomingRequest = selectedTabIndex == 1,
                        dateFormatter = dateFormatter,
                        onOpenDetail = { onOpenOrderDetail(order.id) },
                        onOpenPayment = { onOpenPayment(order.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun FigmaOrderCard(
    order: RentalOrder,
    isIncomingRequest: Boolean,
    dateFormatter: SimpleDateFormat,
    onOpenDetail: () -> Unit,
    onOpenPayment: () -> Unit
) {
    val (badgeBg, badgeBorder, badgeText, statusLabel) = when (order.status) {
        OrderStatus.PENDING -> listOf(LoopyAmberSoft, Color(0xFFFDE68A), LoopyAmberText, "Awaiting Approval")
        OrderStatus.APPROVED -> listOf(LoopyRedSoft, Color(0xFFFECACA), LoopyRedText, "Awaiting Payment")
        OrderStatus.PAID -> listOf(LoopyMintSoft, LoopyMintBorder, LoopyTealMedium, "Active")
        OrderStatus.COMPLETED -> listOf(Color(0xFFF1F5F9), LoopyInputBorder, LoopyTextBody, "Completed")
        OrderStatus.REJECTED, OrderStatus.CANCELLED -> listOf(LoopyRedSoft, Color(0xFFFECACA), LoopyRedText, order.status.label)
    }

    val footerText = when (order.status) {
        OrderStatus.PENDING -> if (isIncomingRequest) "Tap to approve or decline request" else "Owner has time to review request"
        OrderStatus.APPROVED -> if (!isIncomingRequest) "Tap to complete payment now" else "Waiting for renter payment"
        OrderStatus.PAID -> "Return item on ${dateFormatter.format(Date(order.endDateMillis))}"
        OrderStatus.COMPLETED -> "Ended on ${dateFormatter.format(Date(order.endDateMillis))}"
        else -> "Transaction closed"
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = BorderStroke(1.dp, LoopyInputBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpenDetail() }
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = badgeBg as Color,
                    border = BorderStroke(1.dp, badgeBorder as Color)
                ) {
                    Text(
                        text = statusLabel as String,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = badgeText as Color,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }

                Text(
                    text = order.id,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = LoopyTealMedium
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                RentalItemImage(
                    imageResName = order.itemImageResName,
                    imagePath = order.itemImagePath,
                    contentDescription = order.itemTitle,
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(order.itemTitle, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = LoopyTextDark)
                    Spacer(modifier = Modifier.height(3.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.DateRange, contentDescription = null, tint = LoopyTextMuted, modifier = Modifier.size(13.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${dateFormatter.format(Date(order.startDateMillis))} - ${dateFormatter.format(Date(order.endDateMillis))} • ${order.durationCount} ${order.rentUnit.label}",
                            fontSize = 11.sp,
                            color = LoopyTextMuted
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = AppRepository.formatRupiah(order.totalPrice),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = LoopyTextDark
                    )
                }
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = LoopyTextDark)
            }

            HorizontalDivider(color = LoopyInputBorder, modifier = Modifier.padding(vertical = 10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(footerText, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = LoopyTextDark)
                Text("View detail", fontSize = 11.sp, color = LoopyTextMuted)
            }
        }
    }
}