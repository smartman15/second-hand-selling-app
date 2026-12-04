package com.example.mtsaol.ui.screens.checkout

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
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.mtsaol.data.AppRepository
import com.example.mtsaol.data.RentUnit
import com.example.mtsaol.ui.components.InteractiveRentalCalendar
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
import com.example.mtsaol.ui.viewmodel.PendingCheckoutDraft
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.ceil

@Composable
fun CheckoutScreen(
    itemId: String,
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onProceedToReview: (String) -> Unit
) {
    val items by viewModel.items.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()
    val item = remember(items, itemId) { items.find { it.id == itemId } } ?: return

    val defaultStart = remember {
        Calendar.getInstance().apply {
            add(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
    val defaultEnd = remember {
        defaultStart + (2L * 24L * 60L * 60L * 1000L)
    }

    var selectedRentUnit by remember { mutableStateOf(RentUnit.DAY) }
    var startDateMillis by remember { mutableStateOf<Long?>(defaultStart) }
    var endDateMillis by remember { mutableStateOf<Long?>(defaultEnd) }
    var hoursCount by remember { mutableIntStateOf(4) }
    var showCalendarDialog by remember { mutableStateOf(false) }
    var showReviewModal by remember { mutableStateOf(false) }

    var selectedDelivery by remember { mutableStateOf("Self-pickup") }
    var deliveryAddress by remember { mutableStateOf(currentUser?.location?.ifBlank { "Jl. Raya Kb. Jeruk No. 27, Kemanggisan" } ?: "Jl. Raya Kb. Jeruk No. 27, Kemanggisan") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val dateFormatter = remember { SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH) }
    val shortDateFormatter = remember { SimpleDateFormat("d/M/yyyy", Locale.ENGLISH) }

    val dayCount = remember(startDateMillis, endDateMillis) {
        if (startDateMillis != null && endDateMillis != null && endDateMillis!! >= startDateMillis!!) {
            val diff = endDateMillis!! - startDateMillis!!
            ((diff / (24L * 60 * 60 * 1000L)).toInt() + 1).coerceAtLeast(1)
        } else {
            1
        }
    }

    val durationCount = when (selectedRentUnit) {
        RentUnit.HOUR -> hoursCount
        RentUnit.DAY -> dayCount
        RentUnit.WEEK -> ceil(dayCount / 7.0).toInt().coerceAtLeast(1)
    }

    val effectiveEndMillis = when {
        selectedRentUnit == RentUnit.HOUR && startDateMillis != null -> startDateMillis!!
        endDateMillis != null -> endDateMillis!!
        startDateMillis != null -> startDateMillis!!
        else -> defaultEnd
    }

    val unitPrice = item.effectivePrice(selectedRentUnit)
    val rentalFee = unitPrice * durationCount
    val deliveryFee = if (selectedDelivery == "Self-pickup") 0L else 20000L
    val rentalSubtotal = rentalFee + deliveryFee
    val refundableDeposit = (unitPrice * 0.5).toLong().coerceAtLeast(20000L)
    val estimatedTotal = rentalSubtotal + refundableDeposit

    Scaffold(
        containerColor = LoopyBgCream,
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(LoopyBgCream)
                    .systemBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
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

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.align(Alignment.Center)
                    ) {
                        Text(
                            text = "Send rental request",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = LoopyTextDark
                        )
                        Text(
                            text = "Let the owner know you're interested in renting this item.",
                            fontSize = 11.sp,
                            color = LoopyTextMuted
                        )
                    }
                }
            }
        },
        bottomBar = {
            Surface(
                color = Color.White,
                shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
                shadowElevation = 14.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Estimated total", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = LoopyTealMedium)
                        Text(
                            text = AppRepository.formatRupiah(estimatedTotal),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = LoopyTextDark
                        )
                        Text("Including refundable deposit", fontSize = 11.sp, color = LoopyTextMuted)
                    }

                    Button(
                        onClick = {
                            if (startDateMillis == null) {
                                errorMessage = "Pilih tanggal sewa terlebih dahulu."
                                return@Button
                            }
                            if (selectedDelivery != "Self-pickup" && deliveryAddress.trim().length < 5) {
                                errorMessage = "Masukkan alamat pengiriman yang lengkap."
                                return@Button
                            }
                            val available = viewModel.appRepository.getAvailableStockForRange(
                                item.id, startDateMillis!!, effectiveEndMillis
                            )
                            if (available <= 0) {
                                errorMessage = "Stok barang tidak tersedia pada tanggal tersebut."
                                return@Button
                            }
                            errorMessage = null
                            showReviewModal = true
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = LoopyDarkTeal),
                        modifier = Modifier.height(50.dp)
                    ) {
                        Text("Review request", fontWeight = FontWeight.Bold, color = Color.White)
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (errorMessage != null) {
                Surface(color = LoopyRedSoft, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(errorMessage!!, color = LoopyRedText, fontSize = 12.sp, modifier = Modifier.padding(12.dp))
                }
            }

            // Item Summary Card persis Checkout #1.png
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                border = BorderStroke(1.dp, LoopyInputBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RentalItemImage(
                        imageResName = item.imageResName,
                        imagePath = item.imagePaths.firstOrNull().orEmpty(),
                        contentDescription = item.title,
                        modifier = Modifier
                            .size(76.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.category.uppercase(), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = LoopyTextMuted)
                        Text(item.title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = LoopyTextDark)
                        Text("Owner: ${item.ownerName}", fontSize = 11.sp, color = LoopyTextMuted)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Star, contentDescription = null, tint = LoopyStarYellow, modifier = Modifier.size(12.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("4.9 • ${item.location.substringBefore(",")}", fontSize = 11.sp, color = LoopyTextMuted)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(AppRepository.formatRupiah(unitPrice), fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = LoopyTextDark)
                            Text(selectedRentUnit.suffix, fontSize = 11.sp, color = LoopyTextMuted)
                        }
                    }
                }
            }

            HorizontalDivider(color = LoopyInputBorder)

            // Select rate and duration
            Column {
                Text("Select rate and duration", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = LoopyTextDark)
                Text("Prices may vary depending on duration and rate type.", fontSize = 11.sp, color = LoopyTextMuted)
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, LoopyInputBorder)
                    ) {
                        Row(modifier = Modifier.padding(3.dp)) {
                            listOf(
                                RentUnit.HOUR to "hourly",
                                RentUnit.DAY to "daily",
                                RentUnit.WEEK to "weekly"
                            ).forEach { (unit, label) ->
                                val active = selectedRentUnit == unit
                                Surface(
                                    shape = RoundedCornerShape(9.dp),
                                    color = if (active) LoopyMintSoft else Color.Transparent,
                                    border = if (active) BorderStroke(1.dp, LoopyMintBorder) else null,
                                    modifier = Modifier.clickable {
                                        selectedRentUnit = unit
                                        if (unit == RentUnit.HOUR && startDateMillis != null) {
                                            endDateMillis = startDateMillis
                                        }
                                    }
                                ) {
                                    Text(
                                        text = label,
                                        fontSize = 12.sp,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                        color = LoopyTextDark,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(AppRepository.formatRupiah(unitPrice), fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = LoopyTextDark)
                        Text(selectedRentUnit.suffix, fontSize = 11.sp, color = LoopyTextMuted)
                    }
                }
            }

            HorizontalDivider(color = LoopyInputBorder)

            // Select dates persis Checkout #1.png
            Column {
                Text("Select dates", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = LoopyTextDark)
                Text("Select start and end dates based on item availability.", fontSize = 11.sp, color = LoopyTextMuted)
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, LoopyInputBorder),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { showCalendarDialog = true }
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("Start date", fontSize = 10.sp, color = LoopyTextMuted)
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.DateRange, contentDescription = null, tint = LoopyDarkTeal, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = dateFormatter.format(Date(startDateMillis ?: defaultStart)),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = LoopyTextDark
                                )
                            }
                        }
                    }

                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = LoopyTextDark, modifier = Modifier.size(18.dp))

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, LoopyInputBorder),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { showCalendarDialog = true }
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("End date", fontSize = 10.sp, color = LoopyTextMuted)
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.DateRange, contentDescription = null, tint = LoopyDarkTeal, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = dateFormatter.format(Date(effectiveEndMillis)),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = LoopyTextDark
                                )
                            }
                        }
                    }
                }

                if (selectedRentUnit == RentUnit.HOUR) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Durasi Jam: $hoursCount jam", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = LoopyTextDark)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { if (hoursCount > 1) hoursCount -= 1 }) { Text("-") }
                            OutlinedButton(onClick = { if (hoursCount < 24) hoursCount += 1 }) { Text("+") }
                        }
                    }
                }
            }

            HorizontalDivider(color = LoopyInputBorder)

            // Delivery method persis Checkout #1.png
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Delivery method", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = LoopyTextDark)
                Text("Choose a pickup method that suits your needs.", fontSize = 11.sp, color = LoopyTextMuted)

                val isPickup = selectedDelivery == "Self-pickup"
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    border = BorderStroke(if (isPickup) 1.5.dp else 1.dp, if (isPickup) LoopyDarkTeal else LoopyInputBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selectedDelivery = "Self-pickup" }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Filled.LocationOn, contentDescription = null, tint = LoopyDarkTeal, modifier = Modifier.size(22.dp))
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Self-pickup", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = LoopyTextDark)
                                Text(item.location, fontSize = 12.sp, color = LoopyTextMuted)
                            }
                        }
                        RadioButton(
                            selected = isPickup,
                            onClick = { selectedDelivery = "Self-pickup" },
                            colors = RadioButtonDefaults.colors(selectedColor = LoopyDarkTeal)
                        )
                    }
                }

                val isDelivered = selectedDelivery != "Self-pickup"
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    border = BorderStroke(if (isDelivered) 1.5.dp else 1.dp, if (isDelivered) LoopyDarkTeal else LoopyInputBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selectedDelivery = "Delivered by owner" }
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Outlined.Place, contentDescription = null, tint = LoopyDarkTeal, modifier = Modifier.size(22.dp))
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text("Delivered by owner (max. 7 km)", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = LoopyTextDark)
                                    Text("+ Rp 20.000", fontSize = 12.sp, color = LoopyTextMuted)
                                }
                            }
                            RadioButton(
                                selected = isDelivered,
                                onClick = { selectedDelivery = "Delivered by owner" },
                                colors = RadioButtonDefaults.colors(selectedColor = LoopyDarkTeal)
                            )
                        }

                        if (isDelivered) {
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = deliveryAddress,
                                onValueChange = { deliveryAddress = it },
                                singleLine = true,
                                shape = RoundedCornerShape(10.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = LoopyBgCream,
                                    unfocusedContainerColor = LoopyBgCream,
                                    focusedBorderColor = LoopyDarkTeal,
                                    unfocusedBorderColor = LoopyInputBorder
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            // Price details Card persis Checkout #1.png
            Column {
                Text("Price details", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = LoopyTextDark)
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, LoopyInputBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Rental fee ($durationCount ${selectedRentUnit.label})", fontSize = 13.sp, color = LoopyTextBody)
                            Text(AppRepository.formatRupiah(rentalFee), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = LoopyTextDark)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Delivery fee", fontSize = 13.sp, color = LoopyTextBody)
                            Text(AppRepository.formatRupiah(deliveryFee), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = LoopyTextDark)
                        }

                        HorizontalDivider(color = LoopyInputBorder)

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text("Rental subtotal", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = LoopyTealMedium)
                                Text("Charges applied for the rental", fontSize = 10.sp, color = LoopyTextMuted)
                            }
                            Text(AppRepository.formatRupiah(rentalSubtotal), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = LoopyTextDark)
                        }

                        // Refundable deposit soft mint box persis Figma
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = LoopyMintSoft,
                            border = BorderStroke(1.dp, LoopyMintBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = LoopyTealMedium, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text("Refundable deposit", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = LoopyTealMedium)
                                        Text("Returned after rental is completed.", fontSize = 10.sp, color = LoopyTextBody)
                                    }
                                }
                                Text(AppRepository.formatRupiah(refundableDeposit), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = LoopyTextDark)
                            }
                        }

                        HorizontalDivider(color = LoopyInputBorder)

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text("Estimated total", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = LoopyTextDark)
                                Text("Including refundable deposit", fontSize = 10.sp, color = LoopyTextMuted)
                            }
                            Text(AppRepository.formatRupiah(estimatedTotal), fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = LoopyTextDark)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    // Calendar Picker Dialog
    if (showCalendarDialog) {
        Dialog(onDismissRequest = { showCalendarDialog = false }) {
            Surface(shape = RoundedCornerShape(20.dp), color = Color.White) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Pilih Tanggal Sewa", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = LoopyTextDark)
                    Spacer(modifier = Modifier.height(8.dp))
                    InteractiveRentalCalendar(
                        startDateMillis = startDateMillis,
                        endDateMillis = effectiveEndMillis,
                        onDateSelected = { clickedMillis ->
                            if (selectedRentUnit == RentUnit.HOUR) {
                                startDateMillis = clickedMillis
                                endDateMillis = clickedMillis
                            } else {
                                if (startDateMillis == null || (endDateMillis != null && endDateMillis != startDateMillis)) {
                                    startDateMillis = clickedMillis
                                    endDateMillis = clickedMillis
                                } else if (clickedMillis < startDateMillis!!) {
                                    startDateMillis = clickedMillis
                                    endDateMillis = clickedMillis
                                } else {
                                    endDateMillis = clickedMillis
                                }
                            }
                        }
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = { showCalendarDialog = false },
                        colors = ButtonDefaults.buttonColors(containerColor = LoopyDarkTeal),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Terapkan Tanggal", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    // Modal Dialog "Review rental request" persis Checkout #2.png
    if (showReviewModal) {
        Dialog(onDismissRequest = { showReviewModal = false }) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color.White,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Review rental request",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = LoopyTextDark
                    )
                    Text(item.title, fontSize = 15.sp, color = LoopyTextBody)
                    HorizontalDivider(color = LoopyInputBorder)

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            text = "${shortDateFormatter.format(Date(startDateMillis!!))} - ${shortDateFormatter.format(Date(effectiveEndMillis))}",
                            fontSize = 13.sp,
                            color = LoopyTextBody
                        )
                        Text("$durationCount ${selectedRentUnit.label}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = LoopyTextDark)
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Rental fee", fontSize = 13.sp, color = LoopyTextBody)
                        Text(AppRepository.formatRupiah(rentalFee), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = LoopyTextDark)
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Delivery fee", fontSize = 13.sp, color = LoopyTextBody)
                        Text(AppRepository.formatRupiah(deliveryFee), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = LoopyTextDark)
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Refundable deposit", fontSize = 13.sp, color = LoopyTextBody)
                        Text(AppRepository.formatRupiah(refundableDeposit), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = LoopyTextDark)
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Total charge", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = LoopyTextBody)
                        Text(AppRepository.formatRupiah(estimatedTotal), fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = LoopyTextDark)
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Button(
                        onClick = {
                            viewModel.setCheckoutDraft(
                                PendingCheckoutDraft(
                                    itemId = item.id,
                                    rentUnit = selectedRentUnit,
                                    startDateMillis = startDateMillis!!,
                                    endDateMillis = effectiveEndMillis,
                                    durationCount = durationCount,
                                    quantity = 1
                                )
                            )
                            val result = viewModel.createRentalOrder(
                                item = item,
                                rentUnit = selectedRentUnit,
                                startDateMillis = startDateMillis!!,
                                endDateMillis = effectiveEndMillis,
                                durationCount = durationCount,
                                quantity = 1,
                                deliveryMethod = selectedDelivery,
                                deliveryAddress = if (selectedDelivery == "Self-pickup") item.location else deliveryAddress,
                                notes = ""
                            )
                            result.onSuccess { createdOrder ->
                                if (kotlin.random.Random.nextBoolean()) {
                                    viewModel.updateOrderStatus(createdOrder.id, com.example.mtsaol.data.OrderStatus.APPROVED)
                                }
                                showReviewModal = false
                                onProceedToReview(item.id)
                            }.onFailure { err ->
                                showReviewModal = false
                                errorMessage = err.message
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = LoopyDarkTeal),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text("Send request", fontWeight = FontWeight.Bold, color = Color.White, textAlign = TextAlign.Center)
                    }

                    OutlinedButton(
                        onClick = { showReviewModal = false },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, LoopyInputBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                    ) {
                        Text("Back", fontWeight = FontWeight.Bold, color = LoopyTextDark)
                    }
                }
            }
        }
    }
}