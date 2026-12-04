package com.example.mtsaol.ui.screens.payment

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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mtsaol.data.AppRepository
import com.example.mtsaol.ui.components.RentalItemImage
import com.example.mtsaol.ui.theme.LoopyBgCream
import com.example.mtsaol.ui.theme.LoopyDarkTeal
import com.example.mtsaol.ui.theme.LoopyInputBorder
import com.example.mtsaol.ui.theme.LoopyMintSoft
import com.example.mtsaol.ui.theme.LoopyTealMedium
import com.example.mtsaol.ui.theme.LoopyTextDark
import com.example.mtsaol.ui.theme.LoopyTextMuted
import com.example.mtsaol.ui.viewmodel.MainViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun PaymentSuccessScreen(
    orderId: String,
    viewModel: MainViewModel,
    onOpenOrderDetail: (String) -> Unit,
    onBackHome: () -> Unit
) {
    val orders by viewModel.orders.collectAsState()
    val order = remember(orders, orderId) { orders.find { it.id == orderId } }
    val dateFormatter = remember { SimpleDateFormat("dd MMM", Locale.ENGLISH) }
    val fullDateTimeFormatter = remember { SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.ENGLISH) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(LoopyBgCream)
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(16.dp))

        Box(
            modifier = Modifier
                .size(104.dp)
                .clip(CircleShape)
                .background(LoopyMintSoft),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(68.dp)
                    .clip(CircleShape)
                    .background(LoopyTealMedium),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Check, contentDescription = "Success", tint = Color.White, modifier = Modifier.size(38.dp))
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = "Payment Successful!",
            fontSize = 24.sp,
            fontWeight = FontWeight.ExtraBold,
            color = LoopyTextDark
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Your order has been paid and is being processed by the owner.",
            fontSize = 13.sp,
            color = LoopyTextMuted,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(24.dp))

        if (order != null) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color.White,
                border = BorderStroke(1.dp, LoopyInputBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RentalItemImage(
                            imageResName = order.itemImageResName,
                            imagePath = order.itemImagePath,
                            contentDescription = order.itemTitle,
                            modifier = Modifier
                                .size(68.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(order.itemTitle, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = LoopyTextDark)
                            Text(
                                text = "${dateFormatter.format(Date(order.startDateMillis))} (${order.durationCount} ${order.rentUnit.label})",
                                fontSize = 11.sp,
                                color = LoopyTextMuted
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = AppRepository.formatRupiah(order.totalPrice),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = LoopyTealMedium
                            )
                        }
                    }

                    HorizontalDivider(color = LoopyInputBorder)

                    Column {
                        Text("Transaction Number", fontSize = 11.sp, color = LoopyTextMuted)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text("#TRX${order.id.removePrefix("SWN-")}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = LoopyTextDark)
                    }

                    HorizontalDivider(color = LoopyInputBorder)

                    Column {
                        Text("Payment Method", fontSize = 11.sp, color = LoopyTextMuted)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(order.paymentMethod.ifBlank { "BCA Virtual Account" }, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = LoopyTextDark)
                    }

                    HorizontalDivider(color = LoopyInputBorder)

                    Column {
                        Text("Payment date", fontSize = 11.sp, color = LoopyTextMuted)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(fullDateTimeFormatter.format(Date(order.createdAtMillis)), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = LoopyTextDark)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        Button(
            onClick = { onOpenOrderDetail(orderId) },
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = LoopyDarkTeal),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
        ) {
            Text("View item", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 15.sp)
        }

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedButton(
            onClick = onBackHome,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, LoopyInputBorder),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
        ) {
            Text("Back to Home", fontWeight = FontWeight.Bold, color = LoopyTextDark, fontSize = 15.sp)
        }
    }
}