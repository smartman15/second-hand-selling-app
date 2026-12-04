package com.example.mtsaol.ui.screens.checkout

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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mtsaol.data.AppRepository
import com.example.mtsaol.data.OrderStatus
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
import com.example.mtsaol.ui.viewmodel.MainViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.example.mtsaol.ui.components.ChatBubbleIcon

@Composable
fun CheckoutReviewScreen(
    itemId: String,
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onOrderSubmitted: (String) -> Unit
) {
    val orders by viewModel.orders.collectAsState()
    val latestOrder = remember(orders, itemId) {
        orders.firstOrNull { it.itemId == itemId } ?: orders.firstOrNull()
    }
    val dateFormatter = remember { SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH) }

    var showChatDialog by remember { mutableStateOf(false) }
    var chatInput by remember { mutableStateOf("") }
    val chatMessages = remember {
        mutableStateListOf(
            "Owner: Halo! Terima kasih sudah mengajukan permintaan sewa di Loopy."
        )
    }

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
                    OutlinedButton(
                        onClick = { showChatDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, LoopyInputBorder),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        ChatBubbleIcon(tint = LoopyDarkTeal, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("View chat", fontWeight = FontWeight.Bold, color = LoopyDarkTeal)
                    }

                    Button(
                        onClick = { onOrderSubmitted("HOME") },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = LoopyDarkTeal),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text("Back to home", fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(LoopyMintSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = LoopyDarkTeal, modifier = Modifier.size(38.dp))
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "Rental request successfully sent!",
                fontSize = 19.sp,
                fontWeight = FontWeight.ExtraBold,
                color = LoopyTextDark,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "The owner will receive your request shortly and confirm it through the app.",
                fontSize = 12.sp,
                color = LoopyTextMuted,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(18.dp))

            if (latestOrder != null) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, LoopyInputBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RentalItemImage(
                                imageResName = latestOrder.itemImageResName,
                                imagePath = latestOrder.itemImagePath,
                                contentDescription = latestOrder.itemTitle,
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(latestOrder.id, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = LoopyTealMedium)
                                Text(latestOrder.itemTitle, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = LoopyTextDark)
                                Text("Owner: ${latestOrder.ownerName}", fontSize = 11.sp, color = LoopyTextMuted)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.Star, contentDescription = null, tint = LoopyStarYellow, modifier = Modifier.size(12.dp))
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text("4.9", fontSize = 11.sp, color = LoopyTextDark)
                                }
                            }
                        }

                        HorizontalDivider(color = LoopyInputBorder)

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Outlined.DateRange, contentDescription = null, tint = LoopyDarkTeal, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Column {
                                        Text("Rental period", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = LoopyTextDark)
                                        Text(
                                            text = "${dateFormatter.format(Date(latestOrder.startDateMillis))} - ${dateFormatter.format(Date(latestOrder.endDateMillis))}",
                                            fontSize = 10.sp,
                                            color = LoopyTextMuted
                                        )
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Outlined.Place, contentDescription = null, tint = LoopyDarkTeal, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Column {
                                        Text("Pickup method", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = LoopyTextDark)
                                        Text(latestOrder.deliveryMethod, fontSize = 10.sp, color = LoopyTextMuted)
                                    }
                                }
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                Text("Estimated total", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = LoopyTextDark)
                                Text(AppRepository.formatRupiah(latestOrder.totalPrice), fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = LoopyTextDark)
                                Text("Includes deposit", fontSize = 10.sp, color = LoopyTextMuted)
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = LoopyMintSoft,
                            border = BorderStroke(1.dp, LoopyMintBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Outlined.Info, contentDescription = null, tint = LoopyDarkTeal, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("What happens next", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = LoopyTextDark)
                                }

                                NextStepRow(
                                    title = "The owner will review your request",
                                    subtitle = "Typically within 1–5 hours. You will receive a notification once a decision is made."
                                )
                                NextStepRow(
                                    title = "If approved, proceed to make a payment",
                                    subtitle = "Make the payment according to the instructions provided."
                                )
                                NextStepRow(
                                    title = "Item ready for pickup / delivery as scheduled",
                                    subtitle = "Make sure to arrive at the agreed time to avoid cancellation."
                                )
                            }
                        }

                        if (latestOrder.status in listOf(OrderStatus.PENDING, OrderStatus.APPROVED)) {
                            Button(
                                onClick = {
                                    viewModel.updateOrderStatus(latestOrder.id, OrderStatus.CANCELLED)
                                    onOrderSubmitted("HOME")
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = LoopyRedSoft),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(46.dp)
                            ) {
                                Text("Cancel request", fontWeight = FontWeight.Bold, color = LoopyRedText)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showChatDialog) {
        AlertDialog(
            onDismissRequest = { showChatDialog = false },
            title = { Text("Chat with ${latestOrder?.ownerName ?: "Owner"}", fontWeight = FontWeight.Bold, color = LoopyTextDark) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    chatMessages.forEach { msg ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = LoopyMintSoft,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(msg, fontSize = 12.sp, color = LoopyTextDark, modifier = Modifier.padding(10.dp))
                        }
                    }
                    OutlinedTextField(
                        value = chatInput,
                        onValueChange = { chatInput = it },
                        placeholder = { Text("Tulis pesan ke pemilik...", fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (chatInput.isNotBlank()) {
                            chatMessages.add("You: ${chatInput.trim()}")
                            chatInput = ""
                        }
                    }
                ) {
                    Text("Send", color = LoopyDarkTeal, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showChatDialog = false }) {
                    Text("Close", color = LoopyTextMuted)
                }
            }
        )
    }
}

@Composable
private fun NextStepRow(title: String, subtitle: String) {
    Row(verticalAlignment = Alignment.Top) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(LoopyMintBorder),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.Person, contentDescription = null, tint = LoopyDarkTeal, modifier = Modifier.size(14.dp))
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = LoopyTextDark)
            Text(subtitle, fontSize = 10.sp, color = LoopyTextBody, lineHeight = 14.sp)
        }
    }
}