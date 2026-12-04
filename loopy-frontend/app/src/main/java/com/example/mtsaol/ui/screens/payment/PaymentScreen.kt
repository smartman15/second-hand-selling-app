package com.example.mtsaol.ui.screens.payment

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.outlined.AccountBox
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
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
fun PaymentScreen(
    orderId: String,
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onProceedToVA: (String, String) -> Unit
) {
    val orders by viewModel.orders.collectAsState()
    val order = remember(orders, orderId) { orders.find { it.id == orderId } }
    var selectedMethod by remember { mutableStateOf("Virtual Account (BCA)") }
    var showBreakdownDialog by remember { mutableStateOf(false) }

    val dateFormatter = remember { SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH) }

    if (order == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(LoopyBgCream)
                .systemBarsPadding(),
            contentAlignment = Alignment.Center
        ) {
            Button(onClick = onBack, colors = ButtonDefaults.buttonColors(containerColor = LoopyDarkTeal)) {
                Text("Kembali", color = Color.White)
            }
        }
        return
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
                    text = "Payment",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = LoopyTextDark,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
        },
        bottomBar = {
            Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp)) {
                Button(
                    onClick = { onProceedToVA(order.id, selectedMethod) },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = LoopyDarkTeal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Text("Proceed with Payment", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 15.sp)
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top Summary Card persis My Activity (4) - Payment.png
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color.White,
                border = BorderStroke(1.dp, LoopyInputBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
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
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(AppRepository.formatRupiah(order.unitPrice), fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = LoopyTextDark)
                                Text(" ${order.rentUnit.suffix}", fontSize = 11.sp, color = LoopyTextMuted)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Total Payment", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = LoopyTextDark)
                            Text(
                                text = AppRepository.formatRupiah(order.totalPrice),
                                fontSize = 22.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = LoopyTextDark
                            )
                        }

                        OutlinedButton(
                            onClick = { showBreakdownDialog = true },
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, LoopyInputBorder)
                        ) {
                            Text("View details", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = LoopyTextDark)
                        }
                    }
                }
            }

            HorizontalDivider(color = LoopyInputBorder)

            Text("Payment Method", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = LoopyTextDark)

            // 1. Virtual Account (BCA)
            val isBca = selectedMethod == "Virtual Account (BCA)"
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (isBca) LoopyMintSoft else Color.White,
                border = BorderStroke(if (isBca) 1.5.dp else 1.dp, if (isBca) LoopyDarkTeal else LoopyInputBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { selectedMethod = "Virtual Account (BCA)" }
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("BCA", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = Color(0xFF00529C), modifier = Modifier.width(48.dp))
                        Column {
                            Text("Virtual Account (BCA)", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = LoopyTextDark)
                            Text("Pay with BCA Virtual Account", fontSize = 11.sp, color = LoopyTextMuted)
                        }
                    }
                    RadioButton(
                        selected = isBca,
                        onClick = { selectedMethod = "Virtual Account (BCA)" },
                        colors = RadioButtonDefaults.colors(selectedColor = LoopyDarkTeal)
                    )
                }
            }

            // 2. QRIS
            val isQris = selectedMethod == "QRIS"
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (isQris) LoopyMintSoft else Color.White,
                border = BorderStroke(if (isQris) 1.5.dp else 1.dp, if (isQris) LoopyDarkTeal else LoopyInputBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { selectedMethod = "QRIS" }
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("QRIS", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = LoopyTextDark, modifier = Modifier.width(48.dp))
                        Column {
                            Text("QRIS", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = LoopyTextDark)
                            Text("Pay with QRIS from any bank", fontSize = 11.sp, color = LoopyTextMuted)
                        }
                    }
                    RadioButton(
                        selected = isQris,
                        onClick = { selectedMethod = "QRIS" },
                        colors = RadioButtonDefaults.colors(selectedColor = LoopyDarkTeal)
                    )
                }
            }

            // 3. E-Wallet Balance
            val isEwallet = selectedMethod == "E-Wallet Balance"
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (isEwallet) LoopyMintSoft else Color.White,
                border = BorderStroke(if (isEwallet) 1.5.dp else 1.dp, if (isEwallet) LoopyDarkTeal else LoopyInputBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { selectedMethod = "E-Wallet Balance" }
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(modifier = Modifier.width(48.dp)) {
                            Icon(Icons.Outlined.AccountBox, contentDescription = null, tint = LoopyDarkTeal, modifier = Modifier.size(26.dp))
                        }
                        Column {
                            Text("E-Wallet Balance", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = LoopyTextDark)
                            Text("GoPay, OVO, DANA, ShopeePay, etc.", fontSize = 11.sp, color = LoopyTextMuted)
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("DANA", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF118EEA))
                                Text("gopay", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF00AED6))
                                Text("SPay", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFFEE4D2D))
                                Text("+ others", fontSize = 10.sp, color = LoopyTextMuted)
                            }
                        }
                    }
                    RadioButton(
                        selected = isEwallet,
                        onClick = { selectedMethod = "E-Wallet Balance" },
                        colors = RadioButtonDefaults.colors(selectedColor = LoopyDarkTeal)
                    )
                }
            }
        }
    }

    if (showBreakdownDialog) {
        AlertDialog(
            onDismissRequest = { showBreakdownDialog = false },
            title = { Text("Payment Details", fontWeight = FontWeight.Bold, color = LoopyTextDark) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Rental Fee: ${AppRepository.formatRupiah(order.subtotal)}")
                    Text("Delivery & Deposit: ${AppRepository.formatRupiah(order.serviceFee)}")
                    Text("Total: ${AppRepository.formatRupiah(order.totalPrice)}", fontWeight = FontWeight.Bold, color = LoopyTealMedium)
                }
            },
            confirmButton = {
                TextButton(onClick = { showBreakdownDialog = false }) {
                    Text("Close", color = LoopyDarkTeal, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}