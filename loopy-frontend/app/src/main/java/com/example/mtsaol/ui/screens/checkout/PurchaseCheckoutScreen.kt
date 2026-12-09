package com.example.mtsaol.ui.screens.checkout

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.example.mtsaol.data.remote.NetworkResult
import com.example.mtsaol.ui.components.RentalItemImage
import com.example.mtsaol.ui.theme.LoopyBgCream
import com.example.mtsaol.ui.theme.LoopyDarkTeal
import com.example.mtsaol.ui.theme.LoopyInputBorder
import com.example.mtsaol.ui.theme.LoopyRedText
import com.example.mtsaol.ui.theme.LoopyTextDark
import com.example.mtsaol.ui.theme.LoopyTextMuted
import com.example.mtsaol.ui.viewmodel.MainViewModel

@Composable
fun PurchaseCheckoutScreen(
    itemId: String,
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onOrderCreated: (orderId: String, amount: Double) -> Unit
) {
    val items by viewModel.items.collectAsState()
    val item = items.find { it.id == itemId }
    var address by remember { mutableStateOf("") }
    var isSubmitting by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Scaffold(containerColor = LoopyBgCream) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = LoopyDarkTeal)
                }
                Text("Purchase Checkout", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = LoopyTextDark)
            }

            if (item == null) {
                Text("Item tidak ditemukan.", color = LoopyTextMuted)
                return@Column
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color.White,
                border = BorderStroke(1.dp, LoopyInputBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    RentalItemImage(
                        imageResName = item.imageResName,
                        imagePath = item.imagePaths.firstOrNull().orEmpty(),
                        contentDescription = item.title,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(item.title, fontWeight = FontWeight.Bold, color = LoopyTextDark)
                        Text(item.category, fontSize = 12.sp, color = LoopyTextMuted)
                        val price = item.sellingPrice ?: 0L
                        Text(
                            text = if (price > 0L) AppRepository.formatRupiah(price) else "Harga tidak tersedia",
                            fontWeight = FontWeight.ExtraBold,
                            color = LoopyDarkTeal
                        )
                    }
                }
            }

            OutlinedTextField(
                value = address,
                onValueChange = { address = it },
                label = { Text("Catatan Pengambilan (min. 5 karakter)") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            if (!errorMessage.isNullOrBlank()) {
                Text(errorMessage!!, color = LoopyRedText, fontSize = 12.sp)
            }

            Button(
                onClick = {
                    if (isSubmitting) return@Button
                    if (address.trim().length < 5) {
                        errorMessage = "Masukkan catatan pengambilan minimal 5 karakter."
                        return@Button
                    }
                    isSubmitting = true
                    errorMessage = null
                    viewModel.createOrderRemote(item.id, address.trim()) { res ->
                        isSubmitting = false
                        when (res) {
                            is NetworkResult.Success -> onOrderCreated(res.data.orderId, res.data.totalPayment)
                            is NetworkResult.Error -> {
                                errorMessage = if (res.code == 409) {
                                    "Item ini sedang dipesan/tidak tersedia. Jika Anda sudah membuat pesanan sebelumnya, buka tab Orders untuk membayar atau membatalkannya."
                                } else {
                                    res.message
                                }
                            }
                        }
                    }
                },
                enabled = !isSubmitting,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = LoopyDarkTeal),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text(
                    text = if (isSubmitting) "Membuat Pesanan..." else "Create Order & Pay",
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
