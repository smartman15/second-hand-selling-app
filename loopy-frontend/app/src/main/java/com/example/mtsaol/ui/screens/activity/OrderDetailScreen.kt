package com.example.mtsaol.ui.screens.activity

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mtsaol.data.AppRepository
import com.example.mtsaol.data.OrderStatus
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
fun OrderDetailScreen(
    orderId: String,
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onProceedToPayment: (String) -> Unit,
    onOpenReview: (String) -> Unit
) {
    val orders by viewModel.orders.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()
    val order = remember(orders, orderId) { orders.find { it.id == orderId } }
    val dateFormatter = remember { SimpleDateFormat("dd MMM", Locale.ENGLISH) }

    if (order == null) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(LoopyBgCream)
                .systemBarsPadding()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Pesanan tidak ditemukan.", fontWeight = FontWeight.Bold, color = LoopyTextDark)
            Spacer(modifier = Modifier.height(12.dp))
            Button(onClick = onBack, colors = ButtonDefaults.buttonColors(containerColor = LoopyDarkTeal)) {
                Text("Kembali", color = Color.White)
            }
        }
        return
    }

    val isOwner = currentUser?.id == order.ownerId
    val isRenter = currentUser?.id == order.renterId

    val (badgeBg, badgeBorder, badgeText, statusText) = when (order.status) {
        OrderStatus.PENDING -> listOf(LoopyAmberSoft, Color(0xFFFDE68A), LoopyAmberText, "Awaiting Approval")
        OrderStatus.APPROVED -> listOf(LoopyRedSoft, Color(0xFFFECACA), LoopyRedText, "Awaiting Payment")
        OrderStatus.PAID -> listOf(LoopyMintSoft, LoopyMintBorder, LoopyTealMedium, "Active")
        OrderStatus.COMPLETED -> listOf(Color(0xFFF1F5F9), LoopyInputBorder, LoopyTextBody, "Completed")
        OrderStatus.REJECTED, OrderStatus.CANCELLED -> listOf(LoopyRedSoft, Color(0xFFFECACA), LoopyRedText, order.status.label)
    }

    Scaffold(
        containerColor = LoopyBgCream,
        topBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .systemBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.White,
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .size(40.dp)
                        .align(Alignment.CenterStart)
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = LoopyDarkTeal)
                    }
                }

                Text(
                    text = if (isOwner && order.status == OrderStatus.PENDING) "Request Detail" else "Order Detail",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = LoopyTextDark,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
        },
        bottomBar = {
            if (isOwner && order.status == OrderStatus.PENDING) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = { viewModel.updateOrderStatus(order.id, OrderStatus.REJECTED) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = LoopyRedSoft),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                    ) {
                        Text("Decline", fontWeight = FontWeight.Bold, color = LoopyRedText, fontSize = 15.sp)
                    }
                    Button(
                        onClick = { viewModel.updateOrderStatus(order.id, OrderStatus.APPROVED) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = LoopyDarkTeal),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                    ) {
                        Text("Approve", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 15.sp)
                    }
                }
            } else if (isRenter && order.status == OrderStatus.APPROVED) {
                // Persis My Activity (3) - Awaiting Payment.png: Cancel request + Pay now
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = {
                            viewModel.updateOrderStatus(order.id, OrderStatus.CANCELLED)
                            onBack()
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = LoopyRedSoft),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                    ) {
                        Text("Cancel request", fontWeight = FontWeight.Bold, color = LoopyRedText, fontSize = 14.sp)
                    }
                    Button(
                        onClick = { onProceedToPayment(order.id) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = LoopyDarkTeal),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                    ) {
                        Text("Pay now", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 15.sp)
                    }
                }
            } else if (isRenter && order.status == OrderStatus.PENDING) {
                Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
                    Button(
                        onClick = {
                            viewModel.updateOrderStatus(order.id, OrderStatus.CANCELLED)
                            onBack()
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = LoopyRedSoft),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text("Cancel request", fontWeight = FontWeight.Bold, color = LoopyRedText)
                    }
                }
            } else if (order.status == OrderStatus.PAID) {
                Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
                    Button(
                        onClick = { viewModel.updateOrderStatus(order.id, OrderStatus.COMPLETED) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = LoopyDarkTeal),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        Text("Complete Rental", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 15.sp)
                    }
                }
            } else if (isRenter && order.status == OrderStatus.COMPLETED) {
                Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
                    OutlinedButton(
                        onClick = { onOpenReview(order.itemId) },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, LoopyDarkTeal),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text("Write a Review", fontWeight = FontWeight.Bold, color = LoopyDarkTeal)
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
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color.White,
                border = BorderStroke(1.dp, LoopyInputBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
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
                                text = statusText as String,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = badgeText as Color,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }

                        Text(order.id, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = LoopyTealMedium)
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RentalItemImage(
                            imageResName = order.itemImageResName,
                            imagePath = order.itemImagePath,
                            contentDescription = order.itemTitle,
                            modifier = Modifier
                                .size(72.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(order.itemTitle, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = LoopyTextDark)
                            Text("RENTAL ITEM", fontSize = 10.sp, color = LoopyTextMuted)
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(AppRepository.formatRupiah(order.unitPrice), fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = LoopyTextDark)
                                Text(" ${order.rentUnit.suffix}", fontSize = 11.sp, color = LoopyTextMuted)
                            }
                        }
                    }

                    HorizontalDivider(color = LoopyInputBorder)

                    // Banner Peringatan Awaiting Payment persis My Activity (3) - Awaiting Payment.png
                    if (order.status == OrderStatus.APPROVED && isRenter) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = LoopyRedSoft,
                            border = BorderStroke(1.dp, Color(0xFFFECACA)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(Icons.Filled.Info, contentDescription = null, tint = LoopyRedText, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text("Awaiting Payment", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = LoopyRedText)
                                    Text(
                                        text = "Please complete payment before the deadline to confirm your rental.",
                                        fontSize = 11.sp,
                                        color = LoopyRedText.copy(alpha = 0.85f)
                                    )
                                }
                            }
                        }
                    }

                    // Order information
                    Text("Order information", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = LoopyTextDark)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Rental date", fontSize = 12.sp, color = LoopyTextMuted)
                        Text(
                            text = "${dateFormatter.format(Date(order.startDateMillis))} (${order.durationCount} ${order.rentUnit.label})",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = LoopyTextDark
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Delivery method", fontSize = 12.sp, color = LoopyTextMuted)
                        Text(order.deliveryMethod, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = LoopyTextDark)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Pickup location", fontSize = 12.sp, color = LoopyTextMuted)
                        Text(order.deliveryAddress.ifBlank { "Palmerah, Jakarta Barat" }, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = LoopyTextDark)
                    }

                    HorizontalDivider(color = LoopyInputBorder)

                    // Cost Breakdown
                    Text("Cost Breakdown", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = LoopyTextDark)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Rental price", fontSize = 12.sp, color = LoopyTextMuted)
                        Text(AppRepository.formatRupiah(order.subtotal), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = LoopyTextDark)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Delivery & Deposit", fontSize = 12.sp, color = LoopyTextMuted)
                        Text(AppRepository.formatRupiah(order.serviceFee), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = LoopyTextDark)
                    }

                    HorizontalDivider(color = LoopyInputBorder)

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Total", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = LoopyTextDark)
                        Text(AppRepository.formatRupiah(order.totalPrice), fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = LoopyTextDark)
                    }

                    HorizontalDivider(color = LoopyInputBorder)

                    // Contact Owner / Renter persis Figma
                    Text(if (isOwner) "Renter Detail" else "Contact Owner", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = LoopyTextDark)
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
                                    .background(LoopyTealMedium),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.Person, contentDescription = null, tint = Color.White)
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Rented by", fontSize = 10.sp, color = LoopyTextMuted)
                                Text(
                                    text = if (isOwner) order.renterName else order.ownerName,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = LoopyTealMedium
                                )
                                Text("Responds in ± 12 minutes", fontSize = 11.sp, color = LoopyTextMuted)
                            }
                        }
                        Icon(Icons.Outlined.Email, contentDescription = "Chat", tint = LoopyDarkTeal)
                    }
                }
            }
        }
    }
}