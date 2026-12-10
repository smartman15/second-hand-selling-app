package com.example.mtsaol.ui.screens.activity

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mtsaol.data.AppRepository
import com.example.mtsaol.data.remote.ExtensionResponseDto
import com.example.mtsaol.data.remote.NetworkModule
import com.example.mtsaol.data.remote.NetworkResult
import com.example.mtsaol.data.remote.RentalPenaltySummaryDto
import com.example.mtsaol.data.remote.safeApiCall
import com.example.mtsaol.ui.theme.LoopyBgCream
import com.example.mtsaol.ui.theme.LoopyDarkTeal
import com.example.mtsaol.ui.theme.LoopyInputBorder
import com.example.mtsaol.ui.theme.LoopyRedText
import com.example.mtsaol.ui.theme.LoopyTextDark
import com.example.mtsaol.ui.theme.LoopyTextMuted
import com.example.mtsaol.ui.viewmodel.MainViewModel
import java.io.File

@Composable
fun TransactionDetailScreen(
    txType: String, // "ORDER" | "RENTAL"
    txId: String,
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onPayNow: (orderId: String?, rentalId: String?, amount: Double) -> Unit,
    onOpenItem: (String) -> Unit = {},
    onOpenReviews: (String) -> Unit = {}
) {
    val currentUser by viewModel.currentUser.collectAsState()
    val myOrders by viewModel.myOrders.collectAsState()
    val incomingOrders by viewModel.incomingOrders.collectAsState()
    val myRentals by viewModel.myRentals.collectAsState()
    val incomingRentals by viewModel.incomingRentals.collectAsState()
    val myCancellations by viewModel.myCancellations.collectAsState()

    val order = (myOrders + incomingOrders).find { it.orderId == txId }
    val rental = (myRentals + incomingRentals).find { it.rentalId == txId }

    var extensions by remember { mutableStateOf<List<ExtensionResponseDto>>(emptyList()) }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }
    var showCancelDialog by remember { mutableStateOf(false) }
    var cancelReason by remember { mutableStateOf("") }
    var showExtendDialog by remember { mutableStateOf(false) }
    var extendDate by remember { mutableStateOf("") }
    var isActionLoading by remember { mutableStateOf(false) }

    val context = LocalContext.current
    var penaltySummary by remember { mutableStateOf<RentalPenaltySummaryDto?>(null) }
    var isPenaltyLoading by remember { mutableStateOf(false) }
    var penaltyError by remember { mutableStateOf<String?>(null) }
    var showPayPenaltyDialog by remember { mutableStateOf(false) }
    var penaltyPaymentMethod by remember { mutableStateOf("BANK_TRANSFER") }
    var penaltyProofFilePath by remember { mutableStateOf<String?>(null) }
    var penaltyProofFileName by remember { mutableStateOf<String?>(null) }
    var isPayingPenalty by remember { mutableStateOf(false) }
    var payPenaltyError by remember { mutableStateOf<String?>(null) }

    val penaltyProofPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val outFile = File(context.cacheDir, "penalty_proof_${System.currentTimeMillis()}.jpg")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    outFile.outputStream().use { output -> input.copyTo(output) }
                }
                penaltyProofFilePath = outFile.absolutePath
                penaltyProofFileName = outFile.name
                payPenaltyError = null
            } catch (e: Exception) {
                payPenaltyError = "Gagal membaca file bukti pembayaran."
            }
        }
    }

    LaunchedEffect(txType, txId) {
        if (txType == "RENTAL") {
            isPenaltyLoading = true
            penaltyError = null
            viewModel.fetchRentalPenalty(txId) { res ->
                isPenaltyLoading = false
                when (res) {
                    is NetworkResult.Success -> penaltySummary = res.data
                    is NetworkResult.Error -> penaltyError = res.message
                }
            }
        }
    }

    LaunchedEffect(txType, txId) {
        if (txType == "RENTAL") {
            val res = safeApiCall { NetworkModule.apiService.getRentalExtensions(txId) }
            if (res is NetworkResult.Success) extensions = res.data
        }
    }

    Scaffold(containerColor = LoopyBgCream) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = LoopyDarkTeal)
                }
                Text(
                    text = if (txType == "ORDER") "Order Detail" else "Rental Detail",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = LoopyTextDark
                )
            }

            if (txType == "ORDER" && order != null) {
                val isBuyer = order.buyerId == currentUser?.id
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, LoopyInputBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Order ID: ${order.orderId.take(8)}...", fontSize = 12.sp, color = LoopyTextMuted)
                        Text("Status: ${order.orderStatus}", fontWeight = FontWeight.Bold, color = LoopyDarkTeal)
                        Text("Total: ${AppRepository.formatRupiah(order.totalPayment.toLong())}", fontWeight = FontWeight.ExtraBold, color = LoopyTextDark)
                        if (order.shippingAddress.isNotBlank()) {
                            Text("Catatan Pickup: ${order.shippingAddress}", fontSize = 13.sp, color = LoopyTextDark)
                        }
                    }
                }

                if (order.itemId.isNotBlank()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onOpenItem(order.itemId) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Lihat Item", color = LoopyDarkTeal, fontWeight = FontWeight.SemiBold)
                        }
                        if (isBuyer && order.orderStatus in setOf("ACTIVE", "COMPLETED")) {
                            Button(
                                onClick = { onOpenReviews(order.itemId) },
                                colors = ButtonDefaults.buttonColors(containerColor = LoopyDarkTeal),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Tulis Ulasan", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                if (isBuyer && order.orderStatus == "PENDING_PAYMENT") {
                    Button(
                        onClick = { onPayNow(order.orderId, null, order.totalPayment) },
                        colors = ButtonDefaults.buttonColors(containerColor = LoopyDarkTeal),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Pay Now", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }

                if (isBuyer && order.orderStatus == "SHIPPED") {
                    Button(
                        onClick = {
                            if (isActionLoading) return@Button
                            isActionLoading = true
                            viewModel.confirmOrderReceivedRemote(order.orderId) { res ->
                                isActionLoading = false
                                feedbackMessage = if (res is NetworkResult.Success) {
                                    "Pesanan selesai (COMPLETED)."
                                } else {
                                    (res as NetworkResult.Error).message
                                }
                            }
                        },
                        enabled = !isActionLoading,
                        colors = ButtonDefaults.buttonColors(containerColor = LoopyDarkTeal),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (isActionLoading) "Memproses..." else "Confirm Received", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }

                if (isBuyer && order.orderStatus in listOf("PENDING_PAYMENT", "PENDING_VERIFICATION", "PAID", "PROCESSING", "ACTIVE")) {
                    OutlinedButton(
                        onClick = { showCancelDialog = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Request Cancellation", color = LoopyRedText)
                    }
                }

                val cancel = myCancellations.find { it.orderId == order.orderId }
                if (cancel != null) {
                    Text("Cancellation Status: ${cancel.requestStatus} (${cancel.cancellationReason})", fontSize = 12.sp, color = LoopyTextMuted)
                }
            } else if (txType == "RENTAL" && rental != null) {
                val isRenter = rental.renterId == currentUser?.id
                val isOwner = rental.ownerId == currentUser?.id

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, LoopyInputBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Rental ID: ${rental.rentalId.take(8)}...", fontSize = 12.sp, color = LoopyTextMuted)
                        Text("Status: ${rental.rentalStatus}", fontWeight = FontWeight.Bold, color = LoopyDarkTeal)
                        Text("Periode: ${rental.startDate.take(10)} s/d ${rental.endDate.take(10)}", fontSize = 13.sp, color = LoopyTextDark)
                        Text("Total: ${AppRepository.formatRupiah(rental.totalPayment.toLong())}", fontWeight = FontWeight.ExtraBold, color = LoopyTextDark)
                    }
                }

                if (rental.itemId.isNotBlank()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onOpenItem(rental.itemId) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Lihat Item", color = LoopyDarkTeal, fontWeight = FontWeight.SemiBold)
                        }
                        if (isRenter && rental.rentalStatus in setOf("ACTIVE", "COMPLETED")) {
                            Button(
                                onClick = { onOpenReviews(rental.itemId) },
                                colors = ButtonDefaults.buttonColors(containerColor = LoopyDarkTeal),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Tulis Ulasan", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                if (isRenter && rental.rentalStatus == "PENDING_PAYMENT") {
                    Button(
                        onClick = { onPayNow(null, rental.rentalId, rental.totalPayment) },
                        colors = ButtonDefaults.buttonColors(containerColor = LoopyDarkTeal),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Pay Now", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }

                if (isRenter && rental.rentalStatus == "SHIPPED") {
                    Button(
                        onClick = {
                            if (isActionLoading) return@Button
                            isActionLoading = true
                            viewModel.confirmRentalReceivedRemote(rental.rentalId) { res ->
                                isActionLoading = false
                                feedbackMessage = if (res is NetworkResult.Success) {
                                    "Barang diterima, rental aktif (ACTIVE)."
                                } else {
                                    (res as NetworkResult.Error).message
                                }
                            }
                        },
                        enabled = !isActionLoading,
                        colors = ButtonDefaults.buttonColors(containerColor = LoopyDarkTeal),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (isActionLoading) "Memproses..." else "Confirm Received", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }

                if (isOwner && rental.rentalStatus in listOf("ACTIVE", "OVERDUE")) {
                    Button(
                        onClick = {
                            if (isActionLoading) return@Button
                            isActionLoading = true
                            viewModel.confirmRentalReturnRemote(rental.rentalId) { res ->
                                isActionLoading = false
                                feedbackMessage = when (res) {
                                    is NetworkResult.Success -> "Pengembalian dikonfirmasi, rental selesai (COMPLETED)."
                                    is NetworkResult.Error -> if (res.code == 409) {
                                        "Penyewa belum mengajukan pengembalian barang. Minta penyewa menekan tombol Return Item terlebih dahulu."
                                    } else {
                                        res.message
                                    }
                                }
                            }
                        },
                        enabled = !isActionLoading,
                        colors = ButtonDefaults.buttonColors(containerColor = LoopyDarkTeal),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (isActionLoading) "Memproses..." else "Confirm Return", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }

                if (isRenter && rental.rentalStatus in listOf("PAID", "DELIVERED", "ACTIVE")) {
                    OutlinedButton(
                        onClick = { showExtendDialog = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Request Extension", color = LoopyDarkTeal)
                    }
                }

                if (isRenter && rental.rentalStatus in listOf("PENDING_PAYMENT", "PENDING_VERIFICATION", "PAID", "PROCESSING")) {
                    OutlinedButton(
                        onClick = { showCancelDialog = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Request Cancellation", color = LoopyRedText)
                    }
                }

                // Informasi Overdue & Penalty
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, LoopyInputBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Informasi Overdue & Denda", fontWeight = FontWeight.Bold, color = LoopyDarkTeal)
                        if (isPenaltyLoading) {
                            Text("Memuat informasi denda...", fontSize = 12.sp, color = LoopyTextMuted)
                        } else if (!penaltyError.isNullOrBlank()) {
                            Text(penaltyError.orEmpty(), fontSize = 12.sp, color = LoopyRedText)
                        } else if (penaltySummary != null) {
                            val summary = penaltySummary!!
                            Text(
                                text = if (summary.isCurrentlyOverdue) "Status Overdue: TERLAMBAT" else "Status Overdue: Tidak terlambat",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (summary.isCurrentlyOverdue) LoopyRedText else LoopyDarkTeal
                            )
                            Text("Estimasi Keterlambatan: ${summary.estimatedLateHours} jam", fontSize = 12.sp, color = LoopyTextDark)
                            Text("Estimasi Denda: ${AppRepository.formatRupiah(summary.estimatedPenaltyAmount.toLong())}", fontSize = 12.sp, color = LoopyTextDark)
                            Text("Total Belum Dibayar: ${AppRepository.formatRupiah(summary.totalUnpaidAmount.toLong())}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = LoopyTextDark)
                            if (summary.penalties.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                summary.penalties.forEach { pen ->
                                    Text(
                                        text = "• Denda ${AppRepository.formatRupiah(pen.penaltyAmount.toLong())} (${pen.lateHours} jam) — ${pen.paymentStatus}",
                                        fontSize = 12.sp,
                                        color = if (pen.paymentStatus == "UNPAID") LoopyRedText else LoopyDarkTeal
                                    )
                                }
                            }
                        }
                    }
                }

                val hasUnpaidPenalty = (penaltySummary?.totalUnpaidAmount ?: 0.0) > 0.0 ||
                    penaltySummary?.penalties?.any { it.paymentStatus == "UNPAID" } == true
                if (isRenter && hasUnpaidPenalty) {
                    Button(
                        onClick = {
                            payPenaltyError = null
                            showPayPenaltyDialog = true
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = LoopyRedText),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Pay Penalty", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }

                if (extensions.isNotEmpty()) {
                    Text("Rental Extensions", fontWeight = FontWeight.Bold, color = LoopyTextDark)
                    extensions.forEach { ext ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, LoopyInputBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Perpanjang s/d: ${ext.requestedEndDate.take(10)}", fontWeight = FontWeight.SemiBold)
                                Text("Status: ${ext.extensionStatus} • Biaya: ${AppRepository.formatRupiah(ext.additionalCost.toLong())}", fontSize = 12.sp, color = LoopyTextMuted)
                                if (isOwner && ext.extensionStatus == "PENDING") {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = {
                                                viewModel.decideExtensionRemote(ext.extensionId, "APPROVED") { res ->
                                                    if (res is NetworkResult.Success) {
                                                        feedbackMessage = "Extension disetujui"
                                                        extensions = extensions.map { if (it.extensionId == ext.extensionId) res.data else it }
                                                        viewModel.fetchOwnerTransactions()
                                                    } else {
                                                        feedbackMessage = (res as NetworkResult.Error).message
                                                    }
                                                }
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = LoopyDarkTeal),
                                            modifier = Modifier.weight(1f)
                                        ) { Text("Approve", color = Color.White) }
                                        OutlinedButton(
                                            onClick = {
                                                viewModel.decideExtensionRemote(ext.extensionId, "REJECTED") { res ->
                                                    if (res is NetworkResult.Success) {
                                                        feedbackMessage = "Extension ditolak"
                                                        extensions = extensions.map { if (it.extensionId == ext.extensionId) res.data else it }
                                                        viewModel.fetchOwnerTransactions()
                                                    } else {
                                                        feedbackMessage = (res as NetworkResult.Error).message
                                                    }
                                                }
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) { Text("Reject", color = LoopyRedText) }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                Text("Data transaksi tidak ditemukan.", color = LoopyTextMuted)
            }

            if (!feedbackMessage.isNullOrBlank()) {
                Text(feedbackMessage!!, color = LoopyDarkTeal, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }

    if (showPayPenaltyDialog && rental != null) {
        val methods = listOf("BANK_TRANSFER", "EWALLET", "VIRTUAL_ACCOUNT")
        AlertDialog(
            onDismissRequest = { if (!isPayingPenalty) showPayPenaltyDialog = false },
            title = { Text("Bayar Denda Keterlambatan", fontWeight = FontWeight.Bold, color = LoopyDarkTeal) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Total Denda: ${AppRepository.formatRupiah((penaltySummary?.totalUnpaidAmount ?: 0.0).toLong())}",
                        fontWeight = FontWeight.Bold,
                        color = LoopyTextDark
                    )
                    Text("Metode Pembayaran:", fontSize = 12.sp, color = LoopyTextMuted)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        methods.forEach { method ->
                            val selected = penaltyPaymentMethod == method
                            OutlinedButton(
                                onClick = { penaltyPaymentMethod = method },
                                border = BorderStroke(1.dp, if (selected) LoopyDarkTeal else LoopyInputBorder),
                                enabled = !isPayingPenalty
                            ) {
                                Text(
                                    text = method.replace("_", " "),
                                    fontSize = 10.sp,
                                    color = if (selected) LoopyDarkTeal else LoopyTextMuted
                                )
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = { penaltyProofPicker.launch("image/*") },
                        enabled = !isPayingPenalty,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(penaltyProofFileName ?: "Pilih Bukti Pembayaran (Gambar)")
                    }
                    if (!payPenaltyError.isNullOrBlank()) {
                        Text(payPenaltyError.orEmpty(), fontSize = 12.sp, color = LoopyRedText)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !isPayingPenalty,
                    onClick = {
                        if (isPayingPenalty) return@TextButton
                        val proofPath = penaltyProofFilePath
                        if (penaltyPaymentMethod.isBlank()) {
                            payPenaltyError = "Pilih metode pembayaran terlebih dahulu."
                            return@TextButton
                        }
                        if (proofPath.isNullOrBlank()) {
                            payPenaltyError = "Pilih file bukti pembayaran terlebih dahulu."
                            return@TextButton
                        }
                        isPayingPenalty = true
                        payPenaltyError = null
                        viewModel.payPenaltyWithProof(
                            rentalId = rental.rentalId,
                            paymentMethod = penaltyPaymentMethod,
                            localFilePath = proofPath
                        ) { res ->
                            isPayingPenalty = false
                            when (res) {
                                is NetworkResult.Success -> {
                                    showPayPenaltyDialog = false
                                    penaltyProofFilePath = null
                                    penaltyProofFileName = null
                                    feedbackMessage = "Pembayaran denda berhasil dikirim dan terverifikasi otomatis."
                                    viewModel.fetchRentalPenalty(rental.rentalId) { refreshRes ->
                                        if (refreshRes is NetworkResult.Success) {
                                            penaltySummary = refreshRes.data
                                        }
                                    }
                                }
                                is NetworkResult.Error -> {
                                    payPenaltyError = res.message
                                }
                            }
                        }
                    }
                ) {
                    Text(if (isPayingPenalty) "Mengirim..." else "Kirim Bukti", fontWeight = FontWeight.Bold, color = LoopyDarkTeal)
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !isPayingPenalty,
                    onClick = { showPayPenaltyDialog = false }
                ) {
                    Text("Batal")
                }
            }
        )
    }

    if (showCancelDialog) {
        AlertDialog(
            onDismissRequest = { showCancelDialog = false },
            title = { Text("Request Cancellation", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = cancelReason,
                    onValueChange = { cancelReason = it },
                    label = { Text("Alasan pembatalan") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (cancelReason.trim().length < 5) return@Button
                    showCancelDialog = false
                    viewModel.createCancellationRemote(
                        orderId = if (txType == "ORDER") txId else null,
                        rentalId = if (txType == "RENTAL") txId else null,
                        reason = cancelReason.trim()
                    ) { res ->
                        feedbackMessage = if (res is NetworkResult.Success) {
                            "Pengajuan pembatalan berhasil diproses."
                        } else {
                            (res as NetworkResult.Error).message
                        }
                    }
                }) { Text("Kirim") }
            },
            dismissButton = {
                TextButton(onClick = { showCancelDialog = false }) { Text("Batal") }
            }
        )
    }

    if (showExtendDialog) {
        AlertDialog(
            onDismissRequest = { showExtendDialog = false },
            title = { Text("Request Rental Extension", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = extendDate,
                    onValueChange = { extendDate = it },
                    label = { Text("Tanggal selesai baru (YYYY-MM-DD)") },
                    placeholder = { Text("2026-12-20") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (extendDate.trim().length < 10) return@Button
                    showExtendDialog = false
                    viewModel.requestExtensionRemote(txId, extendDate.trim()) { res ->
                        feedbackMessage = if (res is NetworkResult.Success) {
                            "Permintaan perpanjangan terkirim."
                        } else {
                            (res as NetworkResult.Error).message
                        }
                    }
                }) { Text("Kirim") }
            },
            dismissButton = {
                TextButton(onClick = { showExtendDialog = false }) { Text("Batal") }
            }
        )
    }
}
