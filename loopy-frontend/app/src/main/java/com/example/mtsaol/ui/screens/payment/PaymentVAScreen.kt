package com.example.mtsaol.ui.screens.payment

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Info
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mtsaol.data.AppRepository
import com.example.mtsaol.ui.theme.LoopyAmberSoft
import com.example.mtsaol.ui.theme.LoopyAmberText
import com.example.mtsaol.ui.theme.LoopyBgCream
import com.example.mtsaol.ui.theme.LoopyDarkTeal
import com.example.mtsaol.ui.theme.LoopyInputBorder
import com.example.mtsaol.ui.theme.LoopyMintBorder
import com.example.mtsaol.ui.theme.LoopyMintSoft
import com.example.mtsaol.ui.theme.LoopyTealMedium
import com.example.mtsaol.ui.theme.LoopyTextBody
import com.example.mtsaol.ui.theme.LoopyTextDark
import com.example.mtsaol.ui.theme.LoopyTextMuted
import com.example.mtsaol.ui.viewmodel.MainViewModel
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.random.Random

@Composable
fun PaymentVAScreen(
    orderId: String,
    paymentMethod: String,
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onPaymentSuccess: (String) -> Unit
) {
    val orders by viewModel.orders.collectAsState()
    val order = remember(orders, orderId) { orders.find { it.id == orderId } }
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    val activeMethod = paymentMethod.ifBlank { order?.paymentMethod.orEmpty().ifBlank { "BCA Virtual Account" } }
    val isQris = activeMethod.contains("QRIS", ignoreCase = true)
    val isEwallet = activeMethod.contains("GoPay", ignoreCase = true) ||
            activeMethod.contains("OVO", ignoreCase = true) ||
            activeMethod.contains("DANA", ignoreCase = true) ||
            activeMethod.contains("Wallet", ignoreCase = true)

    var remainingSeconds by remember { mutableIntStateOf(if (isQris) 14 * 60 + 59 else 23 * 3600 + 59 * 60 + 38) }

    LaunchedEffect(Unit) {
        while (remainingSeconds > 0) {
            delay(1000L)
            remainingSeconds -= 1
        }
    }

    val hours = remainingSeconds / 3600
    val minutes = (remainingSeconds % 3600) / 60
    val seconds = remainingSeconds % 60
    val countdownFormatted = String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)

    val vaCode = remember(order) {
        val raw = order?.virtualAccountNumber.orEmpty().ifEmpty { "8801081294821123" }
        raw.chunked(4).joinToString(" ")
    }

    // Matriks QR acak 21x21 yang konsisten untuk orderId ini
    val qrMatrix = remember(orderId) {
        val rnd = Random(orderId.hashCode())
        Array(21) { r ->
            BooleanArray(21) { c ->
                val inTopLeft = r < 7 && c < 7
                val inTopRight = r < 7 && c >= 14
                val inBottomLeft = r >= 14 && c < 7
                if (inTopLeft || inTopRight || inBottomLeft) {
                    val lr = if (r >= 14) r - 14 else r
                    val lc = if (c >= 14) c - 14 else c
                    lr == 0 || lr == 6 || lc == 0 || lc == 6 || (lr in 2..4 && lc in 2..4)
                } else {
                    rnd.nextBoolean()
                }
            }
        }
    }

    val headerTitle = when {
        isQris -> "Payment - QRIS"
        isEwallet -> "Payment - E-Wallet"
        else -> "Payment - VA"
    }

    Scaffold(
        containerColor = LoopyBgCream,
        bottomBar = {
            Surface(
                color = Color.White,
                shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                shadowElevation = 12.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 14.dp)
                ) {
                    Button(
                        onClick = {
                            viewModel.confirmPayment(orderId, activeMethod)
                            onPaymentSuccess(orderId)
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = LoopyDarkTeal),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        Text(
                            text = if (isQris) "I Have Scanned QRIS" else "Check Payment Status",
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            fontSize = 15.sp
                        )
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
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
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
                    text = headerTitle,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = LoopyTextDark,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            // Timer Banner
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = LoopyAmberSoft,
                border = BorderStroke(1.dp, Color(0xFFFDE68A)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Outlined.DateRange, contentDescription = null, tint = LoopyAmberText, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text("Complete payment within", fontSize = 11.sp, color = LoopyTextBody)
                        Text(countdownFormatted, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = LoopyAmberText)
                    }
                }
            }

            when {
                // TAMPILAN QRIS RESMI LOOPY
                isQris -> {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, LoopyInputBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = LoopyDarkTeal
                                ) {
                                    Text(
                                        text = "QRIS",
                                        color = Color.White,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 13.sp,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                    )
                                }
                                Text(
                                    text = "GPN • All E-Wallet & M-Banking",
                                    fontSize = 11.sp,
                                    color = LoopyTextMuted
                                )
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Text(
                                text = "LOOPY RENTAL INDONESIA",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = LoopyDarkTeal
                            )
                            Text(
                                text = "NMID: ID102600889${orderId.filter { it.isDigit() }.take(4).ifEmpty { "1234" }}",
                                fontSize = 11.sp,
                                color = LoopyTextMuted
                            )

                            Spacer(modifier = Modifier.height(16.dp))

                            // Kotak Kode QR
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = Color.White,
                                border = BorderStroke(2.dp, LoopyDarkTeal),
                                modifier = Modifier.size(210.dp)
                            ) {
                                Canvas(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(16.dp)
                                ) {
                                    val cellSize = size.width / 21f
                                    for (r in 0 until 21) {
                                        for (c in 0 until 21) {
                                            if (qrMatrix[r][c]) {
                                                drawRect(
                                                    color = Color(0xFF123739),
                                                    topLeft = Offset(c * cellSize, r * cellSize),
                                                    size = Size(cellSize, cellSize)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Text(
                                text = "Scan QR di atas menggunakan GoPay, OVO, DANA, ShopeePay, BCA Mobile, atau Livin' by Mandiri",
                                fontSize = 11.sp,
                                color = LoopyTextBody,
                                textAlign = TextAlign.Center,
                                lineHeight = 16.sp
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            OutlinedButton(
                                onClick = {
                                    Toast.makeText(context, "Kode QRIS tersimpan ke galeri", Toast.LENGTH_SHORT).show()
                                },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, LoopyDarkTeal)
                            ) {
                                Text("Download QRIS Image", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = LoopyDarkTeal)
                            }
                        }
                    }
                }

                // TAMPILAN E-WALLET (GOPAY / OVO / DANA)
                isEwallet -> {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, LoopyInputBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(activeMethod, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = LoopyDarkTeal)
                                Surface(shape = RoundedCornerShape(50), color = LoopyMintSoft) {
                                    Text(
                                        text = "Instant Verification",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = LoopyTealMedium,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            HorizontalDivider(color = LoopyInputBorder)

                            Text("E-Wallet Payment Code / Phone Number", fontSize = 12.sp, color = LoopyTextMuted)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "0812-8890-${orderId.filter { it.isDigit() }.take(4).ifEmpty { "4412" }}",
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = LoopyDarkTeal
                                )
                                OutlinedButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString("081288904412"))
                                        Toast.makeText(context, "Nomor E-Wallet disalin", Toast.LENGTH_SHORT).show()
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, LoopyDarkTeal)
                                ) {
                                    Text("Copy", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = LoopyDarkTeal)
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = LoopyMintSoft,
                                border = BorderStroke(1.dp, LoopyMintBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("Cara Pembayaran E-Wallet:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = LoopyDarkTeal)
                                    Text("1. Buka aplikasi $activeMethod di ponsel Anda.", fontSize = 11.sp, color = LoopyTextBody)
                                    Text("2. Pilih menu Transfer / Bayar ke Merchant Loopy.", fontSize = 11.sp, color = LoopyTextBody)
                                    Text("3. Masukkan nominal sesuai Total Payment dan konfirmasi PIN.", fontSize = 11.sp, color = LoopyTextBody)
                                }
                            }
                        }
                    }
                }

                // TAMPILAN BANK VIRTUAL ACCOUNT
                else -> {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, LoopyInputBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(activeMethod, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = LoopyTextDark)
                            HorizontalDivider(color = LoopyInputBorder)
                            Text("Virtual Account Number", fontSize = 12.sp, color = LoopyTextMuted)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(vaCode, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = LoopyDarkTeal)
                                OutlinedButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(vaCode.replace(" ", "")))
                                        Toast.makeText(context, "Nomor VA disalin", Toast.LENGTH_SHORT).show()
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, LoopyDarkTeal)
                                ) {
                                    Text("Copy", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = LoopyDarkTeal)
                                }
                            }
                        }
                    }
                }
            }

            // Total Payment Card (Tampil di semua metode pembayaran)
            if (order != null) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, LoopyInputBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Total Payment", fontSize = 13.sp, color = LoopyTextMuted)
                            Text(
                                text = AppRepository.formatRupiah(order.totalPrice),
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = LoopyTealMedium
                            )
                        }
                        HorizontalDivider(color = LoopyInputBorder)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Info, contentDescription = null, tint = LoopyTealMedium, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Setelah menyelesaikan pembayaran, klik tombol di bawah untuk memverifikasi pesanan Anda.",
                                fontSize = 11.sp,
                                color = LoopyTextBody
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}