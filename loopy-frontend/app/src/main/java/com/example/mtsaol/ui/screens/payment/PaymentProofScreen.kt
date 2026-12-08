package com.example.mtsaol.ui.screens.payment

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mtsaol.data.AppRepository
import com.example.mtsaol.data.remote.NetworkResult
import com.example.mtsaol.ui.theme.LoopyBgCream
import com.example.mtsaol.ui.theme.LoopyDarkTeal
import com.example.mtsaol.ui.theme.LoopyInputBorder
import com.example.mtsaol.ui.theme.LoopyRedText
import com.example.mtsaol.ui.theme.LoopyTextDark
import com.example.mtsaol.ui.theme.LoopyTextMuted
import com.example.mtsaol.ui.viewmodel.MainViewModel

@Composable
fun PaymentProofScreen(
    orderId: String? = null,
    rentalId: String? = null,
    amount: Double,
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onSuccess: () -> Unit
) {
    var selectedMethod by remember { mutableStateOf("BANK_TRANSFER") }
    var localProofPath by remember { mutableStateOf<String?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showSuccessDialog by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            localProofPath = viewModel.persistImage(uri)
        }
    }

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
                Text("Payment Proof", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = LoopyTextDark)
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color.White,
                border = BorderStroke(1.dp, LoopyInputBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Total Pembayaran", fontSize = 12.sp, color = LoopyTextMuted)
                    Text(
                        text = AppRepository.formatRupiah(amount.toLong()),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = LoopyDarkTeal
                    )
                    Text(
                        text = "Setelah bukti diunggah, pembayaran akan berstatus PENDING_VERIFICATION.",
                        fontSize = 12.sp,
                        color = LoopyTextMuted
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                listOf("BANK_TRANSFER", "QRIS").forEach { method ->
                    OutlinedButton(
                        onClick = { selectedMethod = method },
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (selectedMethod == method) LoopyDarkTeal else Color.White
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = if (method == "BANK_TRANSFER") "Bank Transfer" else "QRIS",
                            fontSize = 12.sp,
                            color = if (selectedMethod == method) Color.White else LoopyDarkTeal
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color.White,
                border = BorderStroke(1.dp, LoopyInputBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (selectedMethod == "BANK_TRANSFER") {
                        Text("Transfer Bank (Demo)", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = LoopyDarkTeal)
                        Text("Bank: BCA", fontSize = 12.sp, color = LoopyTextDark)
                        Text("No. Rekening: 8801-2345-6789 (a.n. PT Loopy Indonesia)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = LoopyTextDark)
                    } else {
                        Text("QRIS Demo (Simulasi)", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = LoopyDarkTeal)
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = LoopyBgCream,
                            border = BorderStroke(1.dp, LoopyInputBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text("[ QRIS DEMO CODE ]", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = LoopyDarkTeal)
                                Text("Simulasi QRIS Loopy • Bukan gateway pembayaran asli", fontSize = 11.sp, color = LoopyTextMuted)
                            }
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = {
                    picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = if (localProofPath != null) "Bukti Dipilih (Ganti Foto)" else "Pilih Foto Bukti Pembayaran",
                    color = LoopyDarkTeal
                )
            }

            if (!errorMessage.isNullOrBlank()) {
                Text(errorMessage!!, color = LoopyRedText, fontSize = 12.sp)
            }

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = {
                    if (isSubmitting) return@Button
                    val path = localProofPath
                    if (path.isNullOrBlank()) {
                        errorMessage = "Silakan pilih foto bukti pembayaran terlebih dahulu."
                        return@Button
                    }
                    isSubmitting = true
                    errorMessage = null
                    viewModel.submitPaymentWithProof(
                        orderId = orderId,
                        rentalId = rentalId,
                        paymentMethod = selectedMethod,
                        paymentAmount = amount,
                        localFilePath = path
                    ) { res ->
                        isSubmitting = false
                        when (res) {
                            is NetworkResult.Success -> showSuccessDialog = true
                            is NetworkResult.Error -> errorMessage = res.message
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
                    text = if (isSubmitting) "Mengunggah Bukti..." else "Submit Payment Proof",
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

    if (showSuccessDialog) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { },
            title = {
                Text(
                    text = "Bukti Pembayaran Berhasil Dikirim!",
                    fontWeight = FontWeight.Bold,
                    color = LoopyDarkTeal
                )
            },
            text = {
                Text("Pembayaran kamu berhasil dikirim")
            },
            confirmButton = {
                androidx.compose.material3.TextButton(
                    onClick = {
                        showSuccessDialog = false
                        onSuccess()
                    }
                ) {
                    Text("Kembali ke Home", fontWeight = FontWeight.Bold, color = LoopyDarkTeal)
                }
            }
        )
    }
}
