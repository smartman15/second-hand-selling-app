package com.example.mtsaol.ui.screens.activity

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mtsaol.data.AppRepository
import com.example.mtsaol.ui.theme.LoopyBgCream
import com.example.mtsaol.ui.theme.LoopyDarkTeal
import com.example.mtsaol.ui.theme.LoopyInputBorder
import com.example.mtsaol.ui.theme.LoopyTextDark
import com.example.mtsaol.ui.theme.LoopyTextMuted
import com.example.mtsaol.ui.viewmodel.ActiveMode
import com.example.mtsaol.ui.viewmodel.MainViewModel

@Composable
fun MyActivityScreen(
    viewModel: MainViewModel,
    onOpenOrderDetail: (String) -> Unit,
    onOpenPayment: (String) -> Unit,
    onOpenTransactionDetail: (type: String, id: String) -> Unit = { _, _ -> }
) {
    val activeMode by viewModel.activeMode.collectAsState()
    val myOrders by viewModel.myOrders.collectAsState()
    val myRentals by viewModel.myRentals.collectAsState()
    val incomingOrders by viewModel.incomingOrders.collectAsState()
    val incomingRentals by viewModel.incomingRentals.collectAsState()
    val myCancellations by viewModel.myCancellations.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Rentals, 1 = Orders, 2 = Cancellations

    LaunchedEffect(activeMode) {
        if (activeMode == ActiveMode.OWNER) {
            viewModel.fetchOwnerTransactions()
        } else {
            viewModel.fetchBuyerTransactions()
        }
    }

    val rentalsList = if (activeMode == ActiveMode.OWNER) incomingRentals else myRentals
    val ordersList = if (activeMode == ActiveMode.OWNER) incomingOrders else myOrders

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(LoopyBgCream),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (activeMode == ActiveMode.OWNER) "Owner Activity" else "My Activity",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = LoopyTextDark
                )
                IconButton(
                    onClick = {
                        if (activeMode == ActiveMode.OWNER) {
                            viewModel.fetchOwnerTransactions()
                        } else {
                            viewModel.fetchBuyerTransactions()
                        }
                    }
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Refresh", tint = LoopyDarkTeal)
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { selectedTab = 0 },
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (selectedTab == 0) LoopyDarkTeal else Color.White
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = if (activeMode == ActiveMode.OWNER) "Incoming Rentals (${rentalsList.size})" else "My Rentals (${rentalsList.size})",
                        fontSize = 12.sp,
                        color = if (selectedTab == 0) Color.White else LoopyDarkTeal
                    )
                }
                OutlinedButton(
                    onClick = { selectedTab = 1 },
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (selectedTab == 1) LoopyDarkTeal else Color.White
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = if (activeMode == ActiveMode.OWNER) "Orders (${ordersList.size})" else "My Orders (${ordersList.size})",
                        fontSize = 11.sp,
                        color = if (selectedTab == 1) Color.White else LoopyDarkTeal
                    )
                }
                if (activeMode == ActiveMode.OWNER) {
                    OutlinedButton(
                        onClick = { selectedTab = 2 },
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (selectedTab == 2) LoopyDarkTeal else Color.White
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "Cancels (${myCancellations.size})",
                            fontSize = 11.sp,
                            color = if (selectedTab == 2) Color.White else LoopyDarkTeal
                        )
                    }
                }
            }
        }

        if (selectedTab == 0) {
            if (rentalsList.isEmpty()) {
                item { Text("Belum ada transaksi rental.", color = LoopyTextMuted, fontSize = 13.sp) }
            } else {
                items(rentalsList, key = { it.rentalId }) { rental ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, LoopyInputBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenTransactionDetail("RENTAL", rental.rentalId) }
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Rental #${rental.rentalId.take(8)}", fontWeight = FontWeight.Bold, color = LoopyTextDark)
                            Text("Periode: ${rental.startDate.take(10)} - ${rental.endDate.take(10)}", fontSize = 12.sp, color = LoopyTextMuted)
                            Text("${rental.rentalStatus} • ${AppRepository.formatRupiah(rental.totalPayment.toLong())}", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = LoopyDarkTeal)
                        }
                    }
                }
            }
        } else if (selectedTab == 1) {
            if (ordersList.isEmpty()) {
                item { Text("Belum ada transaksi pembelian.", color = LoopyTextMuted, fontSize = 13.sp) }
            } else {
                items(ordersList, key = { it.orderId }) { order ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, LoopyInputBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenTransactionDetail("ORDER", order.orderId) }
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Order #${order.orderId.take(8)}", fontWeight = FontWeight.Bold, color = LoopyTextDark)
                            Text("${order.orderStatus} • ${AppRepository.formatRupiah(order.totalPayment.toLong())}", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = LoopyDarkTeal)
                        }
                    }
                }
            }
        } else {
            if (myCancellations.isEmpty()) {
                item { Text("Belum ada permintaan pembatalan.", color = LoopyTextMuted, fontSize = 13.sp) }
            } else {
                items(myCancellations, key = { it.cancellationId }) { cancel ->
                    val txType = if (!cancel.rentalId.isNullOrBlank()) "RENTAL" else "ORDER"
                    val txId = cancel.rentalId ?: cancel.orderId.orEmpty()
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, LoopyInputBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = txId.isNotBlank()) {
                                onOpenTransactionDetail(txType, txId)
                            }
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Cancellation ($txType #${txId.take(8)})", fontWeight = FontWeight.Bold, color = LoopyTextDark)
                            Text("Alasan: ${cancel.cancellationReason}", fontSize = 12.sp, color = LoopyTextMuted)
                            if (cancel.createdAt.isNotBlank()) {
                                Text("Tanggal: ${cancel.createdAt.take(10)}", fontSize = 11.sp, color = LoopyTextMuted)
                            }
                            Text("Status: ${cancel.requestStatus} (Keputusan oleh Admin)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = LoopyDarkTeal)
                        }
                    }
                }
            }
        }
    }
}
