package com.example.mtsaol.ui.screens.post

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mtsaol.data.AppRepository
import com.example.mtsaol.data.RentUnit
import com.example.mtsaol.ui.components.RentalItemImage
import com.example.mtsaol.ui.theme.LoopyBgCream
import com.example.mtsaol.ui.theme.LoopyDarkTeal
import com.example.mtsaol.ui.theme.LoopyInputBorder
import com.example.mtsaol.ui.theme.LoopyMintBorder
import com.example.mtsaol.ui.theme.LoopyMintSoft
import com.example.mtsaol.ui.theme.LoopyRedText
import com.example.mtsaol.ui.theme.LoopyTealMedium
import com.example.mtsaol.ui.theme.LoopyTextBody
import com.example.mtsaol.ui.theme.LoopyTextDark
import com.example.mtsaol.ui.theme.LoopyTextMuted
import com.example.mtsaol.ui.viewmodel.MainViewModel
import java.util.UUID

private data class RateTypeEntry(
    val id: String = UUID.randomUUID().toString(),
    val unit: RentUnit,
    val price: Long,
    val isPrimary: Boolean,
    val description: String = ""
)

private data class PackageContentEntry(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val qty: Int
)

private data class CategorySpecTemplate(
    val labels: List<String>,
    val defaults: List<String>,
    val options: List<List<String>>,
    val defaultPackages: List<PackageContentEntry>
)

private fun getSpecTemplateForCategory(category: String): CategorySpecTemplate {
    return when (category) {
        "Electronics" -> CategorySpecTemplate(
            labels = listOf("Device type", "Processor / Chip", "RAM / Storage", "Screen / Display"),
            defaults = listOf("Handphone", "Snapdragon / Apple A-Series", "8GB / 256GB", "6.1\" OLED 120Hz"),
            options = listOf(
                listOf("Handphone", "Laptop", "Tablet", "Gaming Console", "Monitor"),
                listOf("Snapdragon / Apple A-Series", "Apple M2 / M3", "Intel Core i7 / Ryzen 7", "Standard Chipset"),
                listOf("8GB / 128GB", "8GB / 256GB", "16GB / 512GB", "32GB / 1TB"),
                listOf("6.1\" OLED 120Hz", "6.7\" AMOLED", "14\" Retina / IPS", "15.6\" FHD")
            ),
            defaultPackages = listOf(
                PackageContentEntry(name = "Unit utama", qty = 1),
                PackageContentEntry(name = "Kabel charger & adapter", qty = 1),
                PackageContentEntry(name = "Case / Sleeve pelindung", qty = 1)
            )
        )
        "Outdoor" -> CategorySpecTemplate(
            labels = listOf("Gear type", "Capacity / Size", "Material", "Weather resistance"),
            defaults = listOf("Camping Tent", "4 Persons / 60L", "Ripstop Nylon", "Waterproof PU 3000mm"),
            options = listOf(
                listOf("Camping Tent", "Carrier Backpack", "Hiking Gear", "Bicycle"),
                listOf("2 Persons / 40L", "4 Persons / 60L", "6 Persons / 80L", "All Size"),
                listOf("Ripstop Nylon", "Polyester Canvas", "Aluminium Alloy", "Carbon Frame"),
                listOf("Waterproof PU 3000mm", "Water-Repellent", "Windproof", "Standard Outdoor")
            ),
            defaultPackages = listOf(
                PackageContentEntry(name = "Unit utama", qty = 1),
                PackageContentEntry(name = "Tas penyimpanan", qty = 1),
                PackageContentEntry(name = "Aksesori pendukung", qty = 1)
            )
        )
        "Audio & Visual" -> CategorySpecTemplate(
            labels = listOf("Equipment type", "Output / Resolution", "Connectivity", "Power source"),
            defaults = listOf("Portable Projector", "Full HD 1080p", "HDMI & Wi-Fi", "AC Power / Rechargeable"),
            options = listOf(
                listOf("Portable Projector", "Bluetooth Speaker", "Wireless Mic", "Studio Lighting"),
                listOf("Full HD 1080p", "4K UHD", "100W Stereo", "24-bit Audio"),
                listOf("HDMI & Wi-Fi", "Bluetooth 5.3", "USB-C / XLR", "Wireless Receiver"),
                listOf("AC Power / Rechargeable", "Built-in Battery", "USB-C Powered", "AA Battery")
            ),
            defaultPackages = listOf(
                PackageContentEntry(name = "Unit utama", qty = 1),
                PackageContentEntry(name = "Kabel power & koneksi", qty = 1),
                PackageContentEntry(name = "Remote / Tas", qty = 1)
            )
        )
        "Home & Living" -> CategorySpecTemplate(
            labels = listOf("Item type", "Dimensions / Capacity", "Material", "Power / Usage"),
            defaults = listOf("Home Appliance", "Medium / Standard", "ABS & Stainless Steel", "Low Watt (< 500W)"),
            options = listOf(
                listOf("Home Appliance", "Cleaning Tool", "Kitchen Gear", "Furniture"),
                listOf("Compact / Mini", "Medium / Standard", "Large", "Heavy Duty"),
                listOf("ABS & Stainless Steel", "Wood & Metal", "Fabric", "Tempered Glass"),
                listOf("Low Watt (< 500W)", "Rechargeable Cordless", "Manual / Non-Electric", "Standard 220V")
            ),
            defaultPackages = listOf(
                PackageContentEntry(name = "Unit utama", qty = 1),
                PackageContentEntry(name = "Buku panduan & aksesori", qty = 1)
            )
        )
        else -> CategorySpecTemplate(
            labels = listOf("Camera type", "Sensor", "Video", "Lens type"),
            defaults = listOf("Mirrorless", "APS-C 26.1 MP", "4K 30 fps", "Kit 10-56mm"),
            options = listOf(
                listOf("Mirrorless", "DSLR", "Compact", "Action Cam"),
                listOf("APS-C 26.1 MP", "Full Frame 24.2 MP", "Full Frame 33 MP", "Micro Four Thirds"),
                listOf("4K 30 fps", "4K 60 fps", "Full HD 120 fps", "6K Open Gate"),
                listOf("Kit 10-56mm", "Kit 18-55mm", "Prime 35mm f/1.4", "Body Only")
            ),
            defaultPackages = listOf(
                PackageContentEntry(name = "Camera body", qty = 1),
                PackageContentEntry(name = "Lensa kit", qty = 1),
                PackageContentEntry(name = "Baterai", qty = 2),
                PackageContentEntry(name = "Charger & strap", qty = 1)
            )
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostItemScreen(
    editItemId: String?,
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onDone: () -> Unit,
    onViewPublishedItem: (String) -> Unit = {}
) {
    val items by viewModel.items.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()
    val existingItem = remember(items, editItemId) { items.find { it.id == editItemId } }

    var currentStep by remember { mutableIntStateOf(1) }
    var publishedItemId by remember { mutableStateOf(existingItem?.id ?: UUID.randomUUID().toString()) }

    // Step 1 States
    var title by remember(existingItem) { mutableStateOf(existingItem?.title.orEmpty()) }
    var brandModel by remember { mutableStateOf("") }
    var category by remember(existingItem) { mutableStateOf(existingItem?.category.orEmpty()) }
    var subcategory by remember { mutableStateOf("") }
    var condition by remember(existingItem) { mutableStateOf(existingItem?.condition.orEmpty()) }
    var description by remember(existingItem) { mutableStateOf(existingItem?.description.orEmpty()) }
    var stockText by remember(existingItem) { mutableStateOf((existingItem?.stock ?: 1).toString()) }
    val selectedImagePaths = remember(existingItem) {
        mutableStateListOf<String>().apply { addAll(existingItem?.imagePaths.orEmpty()) }
    }
    var activeStep1Dropdown by remember { mutableStateOf<String?>(null) }

    val primaryRate = remember { mutableStateOf<RateTypeEntry?>(null) }
    val effectiveCategory = category.ifBlank { "Camera" }
    val effectiveSubcategory = subcategory.ifBlank {
        when (effectiveCategory) {
            "Electronics" -> "Handphone"
            "Outdoor" -> "Camping Tent"
            "Audio & Visual" -> "Projector"
            "Home & Living" -> "Home Appliance"
            else -> "Mirrorless"
        }
    }
    val specTemplate = remember(effectiveCategory) { getSpecTemplateForCategory(effectiveCategory) }

    // Step 2 States (Dinamis mengikuti kategori)
    var specType by remember(existingItem) {
        mutableStateOf(existingItem?.specifications?.values?.elementAtOrNull(0) ?: "Mirrorless")
    }
    var specSensor by remember(existingItem) {
        mutableStateOf(existingItem?.specifications?.values?.elementAtOrNull(1) ?: "APS-C 26.1 MP")
    }
    var specVideo by remember(existingItem) {
        mutableStateOf(existingItem?.specifications?.values?.elementAtOrNull(2) ?: "4K 30 fps")
    }
    var specLens by remember(existingItem) {
        mutableStateOf(existingItem?.specifications?.values?.elementAtOrNull(3) ?: "Kit 10-56mm")
    }
    var activeSpecDropdown by remember { mutableStateOf<String?>(null) }

    val packageContents = remember(existingItem) {
        mutableStateListOf<PackageContentEntry>().apply {
            if (existingItem != null && existingItem.includedItems.isNotEmpty()) {
                existingItem.includedItems.forEach { raw ->
                    add(PackageContentEntry(name = raw, qty = 1))
                }
            } else {
                addAll(getSpecTemplateForCategory(existingItem?.category ?: "Camera").defaultPackages)
            }
        }
    }
    var showPackageDialog by remember { mutableStateOf(false) }
    var editingPackageEntry by remember { mutableStateOf<PackageContentEntry?>(null) }

    // Step 3: Price & Availability States
    val rateEntries = remember(existingItem) {
        mutableStateListOf<RateTypeEntry>().apply {
            if (existingItem != null) {
                if (existingItem.pricePerDay > 0L) {
                    add(RateTypeEntry(unit = RentUnit.DAY, price = existingItem.pricePerDay, isPrimary = true))
                }
                if (existingItem.pricePerWeek > 0L) {
                    add(RateTypeEntry(unit = RentUnit.WEEK, price = existingItem.pricePerWeek, isPrimary = existingItem.pricePerDay <= 0L))
                }
                if (existingItem.pricePerHour > 0L) {
                    add(RateTypeEntry(unit = RentUnit.HOUR, price = existingItem.pricePerHour, isPrimary = false))
                }
            } else {
                add(RateTypeEntry(unit = RentUnit.DAY, price = 120000L, isPrimary = true))
                add(RateTypeEntry(unit = RentUnit.WEEK, price = 600000L, isPrimary = false))
            }
        }
    }
    primaryRate.value = rateEntries.firstOrNull { it.isPrimary } ?: rateEntries.firstOrNull()

    var showAddRateSheet by remember { mutableStateOf(false) }
    var editingRateEntry by remember { mutableStateOf<RateTypeEntry?>(null) }
    var depositNominalText by remember { mutableStateOf("200000") }
    var availStartDay by remember { mutableStateOf<Int?>(4) }
    var availEndDay by remember { mutableStateOf<Int?>(22) }

    // Step 4: Rental Rules States
    var minDurationLabel by remember { mutableStateOf("1 day") }
    var maxDurationLabel by remember { mutableStateOf("14 day") }
    var cancellationPolicy by remember { mutableStateOf("Moderate (3-7 days)") }
    var lateReturnPolicy by remember { mutableStateOf("Rp 25.000 / hour") }
    var damageLiability by remember { mutableStateOf("Borne by renter") }
    var specialTerms by remember { mutableStateOf("") }
    var activeRuleDropdown by remember { mutableStateOf<String?>(null) }

    // Step 5: Delivery Method States
    var selfPickupEnabled by remember { mutableStateOf(true) }
    var pickupAddress by remember(existingItem, currentUser) {
        mutableStateOf(
            existingItem?.location?.ifBlank { "Jl. Raya Kb. Jeruk No. 27, Kemanggisan, Palmerah" }
                ?: currentUser?.location?.ifBlank { "Jl. Raya Kb. Jeruk No. 27, Kemanggisan, Palmerah" }
                ?: "Jl. Raya Kb. Jeruk No. 27, Kemanggisan, Palmerah"
        )
    }
    var deliveredByOwnerEnabled by remember { mutableStateOf(true) }
    var maxDistanceLabel by remember { mutableStateOf("7 km") }
    var deliveryFeeText by remember { mutableStateOf("20000") }
    var showDistanceDialog by remember { mutableStateOf(false) }

    // Step 6: Review & Post Dialog
    var showRulesSummaryDialog by remember { mutableStateOf(false) }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris: List<Uri> ->
        uris.forEach { uri ->
            if (selectedImagePaths.size < 10) {
                viewModel.persistImage(uri)?.let { savedPath ->
                    if (!selectedImagePaths.contains(savedPath)) selectedImagePaths.add(savedPath)
                }
            }
        }
    }

    val currentPrimaryRate = primaryRate.value

    // Step 7: Success!
    if (currentStep == 7) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(LoopyBgCream)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(modifier = Modifier.height(12.dp))

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier.size(120.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val rayColor = Color(0xFF2D6E5E)
                        val stroke = 3.dp.toPx()
                        drawLine(rayColor, Offset(size.width * 0.72f, size.height * 0.14f), Offset(size.width * 0.78f, size.height * 0.04f), stroke, StrokeCap.Round)
                        drawLine(rayColor, Offset(size.width * 0.82f, size.height * 0.28f), Offset(size.width * 0.92f, size.height * 0.22f), stroke, StrokeCap.Round)
                        drawLine(rayColor, Offset(size.width * 0.85f, size.height * 0.48f), Offset(size.width * 0.96f, size.height * 0.50f), stroke, StrokeCap.Round)
                        drawLine(rayColor, Offset(size.width * 0.16f, size.height * 0.68f), Offset(size.width * 0.05f, size.height * 0.70f), stroke, StrokeCap.Round)
                        drawLine(rayColor, Offset(size.width * 0.25f, size.height * 0.85f), Offset(size.width * 0.16f, size.height * 0.93f), stroke, StrokeCap.Round)
                    }
                    Box(
                        modifier = Modifier
                            .size(92.dp)
                            .clip(CircleShape)
                            .background(LoopyMintSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF2D6E5E)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.Check, contentDescription = "Success", tint = Color.White, modifier = Modifier.size(34.dp))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Success!",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = LoopyDarkTeal
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Your item has been published and is ready\nto be rented.",
                    fontSize = 13.sp,
                    color = LoopyTextBody,
                    textAlign = TextAlign.Center,
                    lineHeight = 19.sp
                )

                Spacer(modifier = Modifier.height(22.dp))

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, LoopyInputBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RentalItemImage(
                            imageResName = existingItem?.imageResName ?: AppRepository.defaultImageResForCategory(effectiveCategory),
                            imagePath = selectedImagePaths.firstOrNull().orEmpty(),
                            contentDescription = title,
                            modifier = Modifier
                                .size(82.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            Text(
                                text = title.ifBlank { "Fujifilm X-T30 II" },
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = LoopyDarkTeal
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = "$effectiveCategory • $effectiveSubcategory",
                                fontSize = 12.sp,
                                color = LoopyTextMuted
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    text = AppRepository.formatRupiah(currentPrimaryRate?.price ?: 120000L),
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFF2D6E5E)
                                )
                                Text(
                                    text = currentPrimaryRate?.unit?.suffix ?: "/day",
                                    fontSize = 11.sp,
                                    color = LoopyTextMuted,
                                    modifier = Modifier.padding(start = 2.dp, bottom = 2.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = LoopyMintSoft,
                    border = BorderStroke(1.dp, LoopyMintBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Info,
                            contentDescription = null,
                            tint = LoopyDarkTeal,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Important note",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = LoopyDarkTeal
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = "You can manage availability logistics or change item information at any time via the Manage Listings page.",
                                fontSize = 11.sp,
                                color = LoopyTextBody,
                                lineHeight = 16.sp
                            )
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        onViewPublishedItem(publishedItemId)
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = LoopyDarkTeal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Text("View item", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 15.sp)
                }

                OutlinedButton(
                    onClick = onDone,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, LoopyInputBorder),
                    colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.White),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Text("Back to Home", fontWeight = FontWeight.Bold, color = LoopyDarkTeal, fontSize = 15.sp)
                }
            }
        }
        return
    }

    Scaffold(
        containerColor = LoopyBgCream,
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(LoopyBgCream)
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, LoopyInputBorder),
                        modifier = Modifier
                            .size(40.dp)
                            .align(Alignment.CenterStart)
                    ) {
                        IconButton(
                            onClick = {
                                if (currentStep > 1) currentStep -= 1 else onBack()
                            }
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = LoopyDarkTeal)
                        }
                    }

                    Text(
                        text = if (existingItem != null) "Edit Item" else "Post Item",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = LoopyDarkTeal,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // 6-Node Stepper Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    for (step in 1..6) {
                        val active = step <= currentStep
                        Box(
                            modifier = Modifier
                                .size(13.dp)
                                .clip(CircleShape)
                                .background(if (active) Color(0xFF2D6E5E) else Color(0xFFD0DDD7))
                                .clickable { currentStep = step }
                        )
                        if (step < 6) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(2.dp)
                                    .background(if (step < currentStep) Color(0xFF2D6E5E) else Color(0xFFD0DDD7))
                            )
                        }
                    }
                }
            }
        },
        bottomBar = {
            Surface(
                color = LoopyBgCream,
                modifier = Modifier.fillMaxWidth()
            ) {
                val handleContinue: () -> Unit = {
                    if (currentStep == 1 && title.trim().isEmpty()) {
                        title = "Fujifilm X-T30 II"
                    }
                    if (currentStep < 6) {
                        currentStep += 1
                    } else {
                        val finalTitle = title.trim().ifEmpty { "Fujifilm X-T30 II" }
                        val dayPrice = rateEntries.find { it.unit == RentUnit.DAY }?.price ?: currentPrimaryRate?.price ?: 120000L
                        val weekPrice = rateEntries.find { it.unit == RentUnit.WEEK }?.price
                        val hourPrice = rateEntries.find { it.unit == RentUnit.HOUR }?.price ?: 0L
                        val parsedContents = packageContents.map {
                            if (it.qty > 1) "${it.qty}x ${it.name}" else it.name
                        }
                        val rulesList = listOf(
                            "Minimum duration: $minDurationLabel (Max: $maxDurationLabel)",
                            "Cancellation: $cancellationPolicy",
                            "Late return fee: $lateReturnPolicy",
                            "Liability: $damageLiability"
                        ) + listOfNotNull(specialTerms.trim().takeIf { it.isNotEmpty() })

                        viewModel.publishOrUpdateItem(
                            existingItemId = existingItem?.id,
                            title = finalTitle,
                            category = effectiveCategory,
                            condition = condition.ifBlank { "Like New" },
                            description = description.ifBlank {
                                "Kondisi terawat dan siap pakai untuk kebutuhan harian maupun proyek."
                            },
                            pricePerHour = hourPrice,
                            pricePerDay = dayPrice,
                            pricePerWeek = weekPrice,
                            defaultRentUnit = currentPrimaryRate?.unit ?: RentUnit.DAY,
                            stock = stockText.toIntOrNull()?.coerceAtLeast(1) ?: 1,
                            location = pickupAddress.substringAfterLast(",").trim().ifEmpty { "Palmerah" },
                            imageResName = existingItem?.imageResName ?: AppRepository.defaultImageResForCategory(effectiveCategory),
                            imagePaths = selectedImagePaths.toList(),
                            specifications = mapOf(
                                specTemplate.labels[0] to specType,
                                specTemplate.labels[1] to specSensor,
                                specTemplate.labels[2] to specVideo,
                                specTemplate.labels[3] to specLens
                            ) + if (brandModel.isNotBlank()) mapOf("Brand & model" to brandModel) else emptyMap(),
                            includedItems = parsedContents,
                            rentalRules = rulesList
                        )
                        val savedItem = viewModel.items.value.firstOrNull { it.title == finalTitle }
                        publishedItemId = savedItem?.id ?: existingItem?.id ?: publishedItemId
                        currentStep = 7
                    }
                }

                if (currentStep == 1) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 20.dp, vertical = 14.dp)
                    ) {
                        Button(
                            onClick = handleContinue,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = LoopyDarkTeal),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                        ) {
                            Text(
                                text = "Continue",
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                fontSize = 15.sp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = { currentStep -= 1 },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, LoopyDarkTeal),
                            colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.White),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = LoopyDarkTeal, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Back", fontWeight = FontWeight.Bold, color = LoopyDarkTeal, fontSize = 15.sp)
                        }

                        Button(
                            onClick = handleContinue,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = LoopyDarkTeal),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                        ) {
                            Text(
                                text = if (currentStep == 6) "Post item" else "Continue",
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                fontSize = 15.sp
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            when (currentStep) {
                // =================================================================
                // STEP 1: Item Details
                // =================================================================
                1 -> {
                    item {
                        StepSectionHeader(
                            title = "Item Details",
                            subtitle = "Complete the main information about the item."
                        )
                    }

                    // Photo Upload Grid: 1 Besar + 4 Kecil (2x2) + Kotak Tombol "+"
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Item photos (min. 3 photos)",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = LoopyDarkTeal
                                )
                                Text(
                                    text = "${selectedImagePaths.size}/10",
                                    fontSize = 12.sp,
                                    color = LoopyTextMuted
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(104.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                // Slot 0: Foto Utama Besar di Kiri
                                PhotoThumbnailSlot(
                                    imagePath = selectedImagePaths.getOrNull(0),
                                    onAddClick = { imagePickerLauncher.launch(arrayOf("image/*")) },
                                    onRemoveClick = {
                                        if (selectedImagePaths.isNotEmpty()) selectedImagePaths.removeAt(0)
                                    },
                                    modifier = Modifier
                                        .weight(1.15f)
                                        .fillMaxHeight()
                                )

                                // Kolom Tengah 1: Slot 1 & Slot 2
                                Column(
                                    modifier = Modifier
                                        .weight(0.62f)
                                        .fillMaxHeight(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    PhotoThumbnailSlot(
                                        imagePath = selectedImagePaths.getOrNull(1),
                                        onAddClick = { imagePickerLauncher.launch(arrayOf("image/*")) },
                                        onRemoveClick = {
                                            if (selectedImagePaths.size > 1) selectedImagePaths.removeAt(1)
                                        },
                                        compact = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f)
                                    )
                                    PhotoThumbnailSlot(
                                        imagePath = selectedImagePaths.getOrNull(2),
                                        onAddClick = { imagePickerLauncher.launch(arrayOf("image/*")) },
                                        onRemoveClick = {
                                            if (selectedImagePaths.size > 2) selectedImagePaths.removeAt(2)
                                        },
                                        compact = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f)
                                    )
                                }

                                // Kolom Tengah 2: Slot 3 & Slot 4
                                Column(
                                    modifier = Modifier
                                        .weight(0.62f)
                                        .fillMaxHeight(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    PhotoThumbnailSlot(
                                        imagePath = selectedImagePaths.getOrNull(3),
                                        onAddClick = { imagePickerLauncher.launch(arrayOf("image/*")) },
                                        onRemoveClick = {
                                            if (selectedImagePaths.size > 3) selectedImagePaths.removeAt(3)
                                        },
                                        compact = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f)
                                    )
                                    PhotoThumbnailSlot(
                                        imagePath = selectedImagePaths.getOrNull(4),
                                        onAddClick = { imagePickerLauncher.launch(arrayOf("image/*")) },
                                        onRemoveClick = {
                                            if (selectedImagePaths.size > 4) selectedImagePaths.removeAt(4)
                                        },
                                        compact = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f)
                                    )
                                }

                                // Kotak Tombol "+" di Kanan
                                Surface(
                                    onClick = { imagePickerLauncher.launch(arrayOf("image/*")) },
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color(0xFFF2EFE7),
                                    border = BorderStroke(1.dp, LoopyInputBorder),
                                    modifier = Modifier
                                        .weight(0.95f)
                                        .fillMaxHeight()
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.Add,
                                            contentDescription = "Add Photo",
                                            tint = LoopyDarkTeal,
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(color = LoopyInputBorder)
                        }
                    }

                    // Form Fields Step 1
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                RequiredFieldLabel("Item name", required = true)
                                OutlinedTextField(
                                    value = title,
                                    onValueChange = { title = it },
                                    placeholder = { Text("Type in item name....", fontSize = 13.sp, color = LoopyTextMuted) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = Color.White,
                                        unfocusedContainerColor = Color.White,
                                        focusedBorderColor = LoopyDarkTeal,
                                        unfocusedBorderColor = LoopyInputBorder
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                RequiredFieldLabel("Brand & model", required = false)
                                OutlinedTextField(
                                    value = brandModel,
                                    onValueChange = { brandModel = it },
                                    placeholder = { Text("Type in item brand....", fontSize = 13.sp, color = LoopyTextMuted) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = Color.White,
                                        unfocusedContainerColor = Color.White,
                                        focusedBorderColor = LoopyDarkTeal,
                                        unfocusedBorderColor = LoopyInputBorder
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                RequiredFieldLabel("Category", required = true)
                                FigmaDropdownBox(
                                    value = category,
                                    placeholder = "Choose category...",
                                    onClick = { activeStep1Dropdown = "category" }
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                RequiredFieldLabel("Subcategory", required = true)
                                FigmaDropdownBox(
                                    value = subcategory,
                                    placeholder = "Choose subcategory...",
                                    onClick = { activeStep1Dropdown = "subcategory" }
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                RequiredFieldLabel("Item condition", required = true)
                                FigmaDropdownBox(
                                    value = condition,
                                    placeholder = "Choose condition...",
                                    onClick = { activeStep1Dropdown = "condition" }
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                RequiredFieldLabel("Brief description", required = true)
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color.White,
                                    border = BorderStroke(1.dp, LoopyInputBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(bottom = 8.dp)) {
                                        OutlinedTextField(
                                            value = description,
                                            onValueChange = { if (it.length <= 5000) description = it },
                                            placeholder = { Text("Type in item description....", fontSize = 13.sp, color = LoopyTextMuted) },
                                            minLines = 3,
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedContainerColor = Color.White,
                                                unfocusedContainerColor = Color.White,
                                                focusedBorderColor = Color.Transparent,
                                                unfocusedBorderColor = Color.Transparent
                                            ),
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        Text(
                                            text = "${description.length}/5000",
                                            fontSize = 11.sp,
                                            color = LoopyTextMuted,
                                            textAlign = TextAlign.End,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // =================================================================
                // STEP 2: Specifications (Dinamis mengikuti kategori)
                // =================================================================
                2 -> {
                    item {
                        StepSectionHeader(
                            title = "Specifications",
                            subtitle = "Select and fill in specifications relevant to the item's category.\n(Attributes are displayed according to the category)."
                        )
                    }

                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "$effectiveCategory Specifications",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = LoopyDarkTeal
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Min)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .padding(start = 6.dp, end = 12.dp, top = 4.dp, bottom = 4.dp)
                                        .width(1.dp)
                                        .fillMaxHeight()
                                        .background(LoopyInputBorder)
                                )

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    SpecDropdownField(
                                        label = specTemplate.labels[0],
                                        value = specType,
                                        onClick = { activeSpecDropdown = "type" }
                                    )
                                    SpecDropdownField(
                                        label = specTemplate.labels[1],
                                        value = specSensor,
                                        onClick = { activeSpecDropdown = "sensor" }
                                    )
                                    SpecDropdownField(
                                        label = specTemplate.labels[2],
                                        value = specVideo,
                                        onClick = { activeSpecDropdown = "video" }
                                    )
                                    SpecDropdownField(
                                        label = specTemplate.labels[3],
                                        value = specLens,
                                        onClick = { activeSpecDropdown = "lens" }
                                    )
                                }
                            }
                        }
                    }

                    // Section: Package Contents
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Column {
                                Text(
                                    text = "Package Contents",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = LoopyDarkTeal
                                )
                                Text(
                                    text = "Add the equipment included in the rental.",
                                    fontSize = 11.sp,
                                    color = LoopyTextMuted
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Min)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .padding(start = 6.dp, end = 12.dp, top = 4.dp, bottom = 4.dp)
                                        .width(1.dp)
                                        .fillMaxHeight()
                                        .background(LoopyInputBorder)
                                )

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = Color.White,
                                        border = BorderStroke(1.dp, LoopyInputBorder),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column {
                                            packageContents.forEachIndexed { index, entry ->
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = entry.name,
                                                        fontSize = 13.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = LoopyDarkTeal,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    Text(
                                                        text = entry.qty.toString(),
                                                        fontSize = 13.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = LoopyDarkTeal,
                                                        modifier = Modifier.padding(horizontal = 16.dp)
                                                    )
                                                    Icon(
                                                        imageVector = Icons.Filled.Edit,
                                                        contentDescription = "Edit Content",
                                                        tint = LoopyDarkTeal,
                                                        modifier = Modifier
                                                            .size(18.dp)
                                                            .clickable {
                                                                editingPackageEntry = entry
                                                                showPackageDialog = true
                                                            }
                                                    )
                                                    Spacer(modifier = Modifier.width(12.dp))
                                                    Icon(
                                                        imageVector = Icons.Filled.Delete,
                                                        contentDescription = "Delete Content",
                                                        tint = LoopyDarkTeal,
                                                        modifier = Modifier
                                                            .size(18.dp)
                                                            .clickable {
                                                                packageContents.remove(entry)
                                                            }
                                                    )
                                                }
                                                if (index < packageContents.lastIndex) {
                                                    HorizontalDivider(color = LoopyInputBorder)
                                                }
                                            }
                                        }
                                    }

                                    Surface(
                                        onClick = {
                                            editingPackageEntry = null
                                            showPackageDialog = true
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        color = Color(0xFFF2EFE7),
                                        border = BorderStroke(1.dp, LoopyInputBorder),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(vertical = 12.dp),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Filled.Add, contentDescription = null, tint = LoopyDarkTeal, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Add item", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = LoopyDarkTeal)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // =================================================================
                // STEP 3: Price & Availability
                // =================================================================
                3 -> {
                    item {
                        StepSectionHeader(
                            title = "Price & Availability",
                            subtitle = "Set the rental rate, deposit, and item availability."
                        )
                    }

                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Rate Types", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = LoopyDarkTeal)
                            Text("Add one or more rental rate types.", fontSize = 11.sp, color = LoopyTextMuted)

                            rateEntries.forEach { entry ->
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = Color.White,
                                        border = BorderStroke(1.dp, LoopyInputBorder),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = if (entry.isPrimary) 8.dp else 0.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(40.dp)
                                                        .clip(CircleShape)
                                                        .background(LoopyMintSoft),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(Icons.Outlined.DateRange, contentDescription = null, tint = LoopyDarkTeal, modifier = Modifier.size(19.dp))
                                                }
                                                Spacer(modifier = Modifier.width(12.dp))
                                                Column {
                                                    Text(
                                                        text = when (entry.unit) {
                                                            RentUnit.HOUR -> "Per hour"
                                                            RentUnit.DAY -> "Per day"
                                                            RentUnit.WEEK -> "Per week"
                                                        },
                                                        fontSize = 11.sp,
                                                        color = LoopyTextMuted
                                                    )
                                                    Text(
                                                        text = AppRepository.formatRupiah(entry.price).replace(" ", ""),
                                                        fontSize = 16.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = LoopyDarkTeal
                                                    )
                                                }
                                            }

                                            Row {
                                                IconButton(
                                                    onClick = {
                                                        editingRateEntry = entry
                                                        showAddRateSheet = true
                                                    }
                                                ) {
                                                    Icon(Icons.Filled.Edit, contentDescription = "Edit Rate", tint = LoopyDarkTeal, modifier = Modifier.size(18.dp))
                                                }
                                                if (rateEntries.size > 1) {
                                                    IconButton(
                                                        onClick = { rateEntries.remove(entry) }
                                                    ) {
                                                        Icon(Icons.Filled.Delete, contentDescription = "Delete Rate", tint = LoopyDarkTeal, modifier = Modifier.size(18.dp))
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    if (entry.isPrimary) {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = LoopyMintSoft,
                                            border = BorderStroke(1.dp, LoopyMintBorder),
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(end = 14.dp)
                                        ) {
                                            Text(
                                                text = "Main price",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF2D6E5E),
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            Surface(
                                onClick = {
                                    editingRateEntry = null
                                    showAddRateSheet = true
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = Color(0xFFF3EFE6),
                                border = BorderStroke(1.dp, LoopyInputBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 12.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null, tint = LoopyDarkTeal, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Add rate type", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = LoopyDarkTeal)
                                }
                            }
                        }
                    }

                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = LoopyMintSoft,
                            border = BorderStroke(1.dp, LoopyMintBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = LoopyDarkTeal, modifier = Modifier.size(22.dp))
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text("Security deposit (optional)", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = LoopyDarkTeal)
                                        Text("Set the deposit separately from the rental price.", fontSize = 11.sp, color = LoopyTextBody)
                                    }
                                }

                                Text("Deposit nominal (Rp)", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = LoopyDarkTeal)
                                OutlinedTextField(
                                    value = depositNominalText,
                                    onValueChange = { depositNominalText = it },
                                    leadingIcon = { Text("Rp", fontWeight = FontWeight.Bold, color = LoopyDarkTeal) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = Color.White,
                                        unfocusedContainerColor = Color.White,
                                        focusedBorderColor = LoopyDarkTeal,
                                        unfocusedBorderColor = LoopyInputBorder
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }

                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Availability", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = LoopyDarkTeal)
                            Text("Tap start date and end date to set availability.", fontSize = 11.sp, color = LoopyTextMuted)

                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = Color.White,
                                border = BorderStroke(1.dp, LoopyInputBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                        Text("October ⌄", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = LoopyDarkTeal)
                                        Text("2026 ⌄", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = LoopyDarkTeal)
                                    }

                                    Spacer(modifier = Modifier.height(12.dp))

                                    val daysOfWeek = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        daysOfWeek.forEach { d ->
                                            Text(d, fontSize = 11.sp, color = LoopyTextMuted, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))

                                    val calendarCells = listOf(
                                        listOf(0, 0, 0, 0, 1, 2, 3),
                                        listOf(4, 5, 6, 7, 8, 9, 10),
                                        listOf(11, 12, 13, 14, 15, 16, 17),
                                        listOf(18, 19, 20, 21, 22, 23, 24),
                                        listOf(25, 26, 27, 28, 29, 30, 31)
                                    )

                                    calendarCells.forEach { week ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 3.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            week.forEach { day ->
                                                if (day == 0) {
                                                    Box(modifier = Modifier.weight(1f).height(30.dp))
                                                } else {
                                                    val start = availStartDay
                                                    val end = availEndDay
                                                    val isStartOrEnd = day == start || day == end
                                                    val isInRange = start != null && end != null && day in start..end

                                                    val cellBg = when {
                                                        isStartOrEnd -> Color(0xFF2D6E5E)
                                                        isInRange -> LoopyMintSoft
                                                        else -> Color.Transparent
                                                    }

                                                    Box(
                                                        contentAlignment = Alignment.Center,
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .height(30.dp)
                                                            .padding(horizontal = 1.dp)
                                                            .clip(RoundedCornerShape(8.dp))
                                                            .background(cellBg)
                                                            .clickable {
                                                                when {
                                                                    start == null || end != null -> {
                                                                        availStartDay = day
                                                                        availEndDay = null
                                                                    }
                                                                    day < start -> {
                                                                        availEndDay = start
                                                                        availStartDay = day
                                                                    }
                                                                    day == start -> {
                                                                        availEndDay = day
                                                                    }
                                                                    else -> {
                                                                        availEndDay = day
                                                                    }
                                                                }
                                                            }
                                                    ) {
                                                        Text(
                                                            text = day.toString(),
                                                            fontSize = 12.sp,
                                                            fontWeight = if (isInRange || isStartOrEnd) FontWeight.Bold else FontWeight.Normal,
                                                            color = if (isStartOrEnd) Color.White else LoopyTextDark
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // =================================================================
                // STEP 4: Rental Rules
                // =================================================================
                4 -> {
                    item {
                        StepSectionHeader(
                            title = "Rental Rules",
                            subtitle = "Set the applicable rental terms."
                        )
                    }

                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            RuleSimpleDropdown(
                                label = "Minimum rental duration",
                                value = minDurationLabel,
                                onClick = { activeRuleDropdown = "min" }
                            )

                            RuleSimpleDropdown(
                                label = "Maximum rental duration (optional)",
                                value = maxDurationLabel,
                                onClick = { activeRuleDropdown = "max" }
                            )

                            RuleDetailCard(
                                label = "Cancellation policies",
                                value = cancellationPolicy,
                                helperText = "Cancellations 3-7 days before the rental date will incur a 50% fee.",
                                onClick = { activeRuleDropdown = "cancel" }
                            )

                            RuleDetailCard(
                                label = "Late return",
                                value = lateReturnPolicy,
                                helperText = "Fee is calculated per hour of delay.",
                                onClick = { activeRuleDropdown = "late" }
                            )

                            RuleDetailCard(
                                label = "Damage & loss liability",
                                value = damageLiability,
                                helperText = "The renter is responsible for any damage or loss, unless it is due to the owner's fault.",
                                onClick = { activeRuleDropdown = "damage" }
                            )

                            Text("Special terms (optional)", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = LoopyDarkTeal)
                            OutlinedTextField(
                                value = specialTerms,
                                onValueChange = { specialTerms = it },
                                placeholder = { Text("Example: no smoking near the item, etc.", fontSize = 12.sp, color = LoopyTextMuted) },
                                minLines = 3,
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = Color.White,
                                    unfocusedContainerColor = Color.White,
                                    focusedBorderColor = LoopyDarkTeal,
                                    unfocusedBorderColor = LoopyInputBorder
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                // =================================================================
                // STEP 5: Delivery Method
                // =================================================================
                5 -> {
                    item {
                        StepSectionHeader(
                            title = "Delivery Method",
                            subtitle = "Choose how the item will be rented out."
                        )
                    }

                    item {
                        Surface(
                            onClick = { selfPickupEnabled = !selfPickupEnabled },
                            shape = RoundedCornerShape(16.dp),
                            color = if (selfPickupEnabled) LoopyMintSoft else Color.White,
                            border = BorderStroke(1.2.dp, if (selfPickupEnabled) LoopyDarkTeal else LoopyInputBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        Icon(Icons.Filled.LocationOn, contentDescription = null, tint = LoopyDarkTeal, modifier = Modifier.size(22.dp))
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column {
                                            Text("Self-pickup", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = LoopyDarkTeal)
                                            Text("The renter picks up the item at your location.", fontSize = 11.sp, color = LoopyTextBody)
                                        }
                                    }
                                    Icon(
                                        imageVector = if (selfPickupEnabled) Icons.Filled.CheckCircle else Icons.Outlined.Info,
                                        contentDescription = null,
                                        tint = if (selfPickupEnabled) LoopyDarkTeal else LoopyTextMuted,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }

                                if (selfPickupEnabled) {
                                    OutlinedTextField(
                                        value = pickupAddress,
                                        onValueChange = { pickupAddress = it },
                                        leadingIcon = { Icon(Icons.Filled.LocationOn, contentDescription = null, tint = LoopyRedText, modifier = Modifier.size(18.dp)) },
                                        trailingIcon = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = LoopyDarkTeal) },
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedContainerColor = Color.White,
                                            unfocusedContainerColor = Color.White,
                                            focusedBorderColor = LoopyDarkTeal,
                                            unfocusedBorderColor = LoopyInputBorder
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Surface(
                            onClick = { deliveredByOwnerEnabled = !deliveredByOwnerEnabled },
                            shape = RoundedCornerShape(16.dp),
                            color = if (deliveredByOwnerEnabled) LoopyMintSoft else Color.White,
                            border = BorderStroke(1.2.dp, if (deliveredByOwnerEnabled) LoopyDarkTeal else LoopyInputBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        Icon(Icons.Outlined.Settings, contentDescription = null, tint = LoopyDarkTeal, modifier = Modifier.size(22.dp))
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column {
                                            Text("Delivered by owner", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = LoopyDarkTeal)
                                            Text("You deliver the item to the renter's address.", fontSize = 11.sp, color = LoopyTextBody)
                                        }
                                    }
                                    Icon(
                                        imageVector = if (deliveredByOwnerEnabled) Icons.Filled.CheckCircle else Icons.Outlined.Info,
                                        contentDescription = null,
                                        tint = if (deliveredByOwnerEnabled) LoopyDarkTeal else LoopyTextMuted,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }

                                if (deliveredByOwnerEnabled) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = Color.White,
                                        border = BorderStroke(1.dp, LoopyInputBorder),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Text("Maximum distance", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = LoopyDarkTeal)
                                            Surface(
                                                onClick = { showDistanceDialog = true },
                                                shape = RoundedCornerShape(10.dp),
                                                color = Color.White,
                                                border = BorderStroke(1.dp, LoopyInputBorder),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text(maxDistanceLabel, fontSize = 13.sp, color = LoopyDarkTeal)
                                                    Text("⌄", fontSize = 14.sp, color = LoopyDarkTeal)
                                                }
                                            }

                                            HorizontalDivider(color = LoopyInputBorder)

                                            Text("Delivery fee", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = LoopyDarkTeal)
                                            OutlinedTextField(
                                                value = deliveryFeeText,
                                                onValueChange = { deliveryFeeText = it },
                                                leadingIcon = { Text("Rp", fontWeight = FontWeight.Bold, color = LoopyDarkTeal) },
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                singleLine = true,
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // =================================================================
                // STEP 6: Review & Post item
                // =================================================================
                6 -> {
                    item {
                        StepSectionHeader(
                            title = "Review & Post item",
                            subtitle = "Review your item details before publishing."
                        )
                    }

                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, LoopyInputBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RentalItemImage(
                                    imageResName = existingItem?.imageResName ?: AppRepository.defaultImageResForCategory(effectiveCategory),
                                    imagePath = selectedImagePaths.firstOrNull().orEmpty(),
                                    contentDescription = title,
                                    modifier = Modifier
                                        .size(82.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                )
                                Spacer(modifier = Modifier.width(14.dp))
                                Column {
                                    Text(
                                        text = title.ifBlank { "Fujifilm X-T30 II" },
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = LoopyDarkTeal
                                    )
                                    Text("$effectiveCategory • $effectiveSubcategory", fontSize = 12.sp, color = LoopyTextMuted)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(verticalAlignment = Alignment.Bottom) {
                                        Text(
                                            text = AppRepository.formatRupiah(currentPrimaryRate?.price ?: 120000L),
                                            fontSize = 17.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color(0xFF2D6E5E)
                                        )
                                        Text("/day", fontSize = 11.sp, color = LoopyTextMuted, modifier = Modifier.padding(start = 2.dp, bottom = 2.dp))
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, LoopyInputBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(LoopyDarkTeal),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Outlined.Info, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text("Main Informations", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = LoopyDarkTeal)
                                }

                                ReviewColonRow(specTemplate.labels[0], specType)
                                ReviewColonRow(specTemplate.labels[1], specSensor)
                                ReviewColonRow(specTemplate.labels[2], specVideo)
                                ReviewColonRow(specTemplate.labels[3], specLens)

                                HorizontalDivider(color = LoopyInputBorder)

                                Row(modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text("Contents", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = LoopyDarkTeal)
                                        packageContents.take(4).forEach { c ->
                                            Text(
                                                text = if (c.qty > 1) "${c.qty}x ${c.name}" else c.name,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = LoopyDarkTeal
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text("Specifications", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = LoopyDarkTeal)
                                        Text("${specTemplate.labels[0]}: $specType", fontSize = 11.sp, color = LoopyTextBody)
                                        Text("${specTemplate.labels[1]}: $specSensor", fontSize = 11.sp, color = LoopyTextBody)
                                        Text("${specTemplate.labels[2]}: $specVideo", fontSize = 11.sp, color = LoopyTextBody)
                                        Text("${specTemplate.labels[3]}: $specLens", fontSize = 11.sp, color = LoopyTextBody)
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, LoopyInputBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(LoopyDarkTeal),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("$", color = Color.White, fontWeight = FontWeight.Bold)
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text("Price & Availability", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = LoopyDarkTeal)
                                }

                                rateEntries.forEach { r ->
                                    ReviewColonRow("Rate per duration", "${AppRepository.formatRupiah(r.price)} ${r.unit.suffix}")
                                }
                                ReviewColonRow("Minimum duration", minDurationLabel)
                                val displayStart = availStartDay ?: 4
                                val displayEnd = availEndDay ?: displayStart
                                ReviewColonRow("Availability", "$displayStart Oct 2026 - $displayEnd Oct 2026")
                            }
                        }
                    }

                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, LoopyInputBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(LoopyDarkTeal),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Filled.LocationOn, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text("Delivery Method", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = LoopyDarkTeal)
                                }

                                if (selfPickupEnabled) {
                                    ReviewColonRow("Self-pickup", pickupAddress)
                                }
                                if (deliveredByOwnerEnabled) {
                                    val feeVal = deliveryFeeText.toLongOrNull() ?: 20000L
                                    ReviewColonRow("Delivered", "${AppRepository.formatRupiah(feeVal)} (radius $maxDistanceLabel)")
                                }
                            }
                        }
                    }

                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, LoopyInputBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(LoopyDarkTeal),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text("Rental Rules & Policies", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = LoopyDarkTeal)
                                }
                                Text(
                                    text = "Duration, cancellation, late returns, damage, and others.",
                                    fontSize = 12.sp,
                                    color = LoopyTextMuted
                                )
                                Surface(
                                    onClick = { showRulesSummaryDialog = true },
                                    shape = RoundedCornerShape(12.dp),
                                    color = LoopyMintSoft,
                                    border = BorderStroke(1.dp, LoopyMintBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("View details", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = LoopyDarkTeal)
                                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = LoopyDarkTeal)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Dialog Dropdown Step 1 (Category, Subcategory, Item Condition)
    if (activeStep1Dropdown != null) {
        val (dialogTitle, options) = when (activeStep1Dropdown) {
            "category" -> "Choose Category" to listOf("Camera", "Electronics", "Outdoor", "Audio & Visual", "Home & Living")
            "subcategory" -> "Choose Subcategory" to when (category) {
                "Electronics" -> listOf("Handphone", "Laptop", "Tablet", "Gaming Console", "Monitor")
                "Outdoor" -> listOf("Camping Tent", "Hiking Gear", "Bicycle", "Action Camera")
                "Audio & Visual" -> listOf("Speaker", "Microphone", "Projector", "Lighting")
                "Home & Living" -> listOf("Projector Home", "Vacuum Cleaner", "Coffee Maker", "Air Purifier")
                else -> listOf("Mirrorless", "DSLR", "Lens", "Tripod & Gimbal")
            }
            else -> "Choose Item Condition" to listOf("Like New", "Good", "Well-Used")
        }
        AlertDialog(
            onDismissRequest = { activeStep1Dropdown = null },
            title = { Text(dialogTitle, fontWeight = FontWeight.Bold, color = LoopyDarkTeal) },
            text = {
                Column {
                    options.forEach { opt ->
                        TextButton(
                            onClick = {
                                when (activeStep1Dropdown) {
                                    "category" -> {
                                        category = opt
                                        subcategory = ""
                                        val tpl = getSpecTemplateForCategory(opt)
                                        specType = tpl.defaults[0]
                                        specSensor = tpl.defaults[1]
                                        specVideo = tpl.defaults[2]
                                        specLens = tpl.defaults[3]
                                        if (existingItem == null) {
                                            packageContents.clear()
                                            packageContents.addAll(tpl.defaultPackages)
                                        }
                                    }
                                    "subcategory" -> subcategory = opt
                                    "condition" -> condition = opt
                                }
                                activeStep1Dropdown = null
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(opt, color = LoopyDarkTeal, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            },
            confirmButton = {}
        )
    }

    // Dialog Dropdown Step 2 (Specifications dinamis sesuai kategori)
    if (activeSpecDropdown != null) {
        val (dialogTitle, options) = when (activeSpecDropdown) {
            "type" -> specTemplate.labels[0] to specTemplate.options[0]
            "sensor" -> specTemplate.labels[1] to specTemplate.options[1]
            "video" -> specTemplate.labels[2] to specTemplate.options[2]
            else -> specTemplate.labels[3] to specTemplate.options[3]
        }
        AlertDialog(
            onDismissRequest = { activeSpecDropdown = null },
            title = { Text(dialogTitle, fontWeight = FontWeight.Bold, color = LoopyDarkTeal) },
            text = {
                Column {
                    options.forEach { opt ->
                        TextButton(
                            onClick = {
                                when (activeSpecDropdown) {
                                    "type" -> specType = opt
                                    "sensor" -> specSensor = opt
                                    "video" -> specVideo = opt
                                    "lens" -> specLens = opt
                                }
                                activeSpecDropdown = null
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(opt, color = LoopyDarkTeal, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            },
            confirmButton = {}
        )
    }

    // Dialog Tambah / Edit Package Contents pada Step 2
    if (showPackageDialog) {
        var itemNameInput by remember(editingPackageEntry) { mutableStateOf(editingPackageEntry?.name.orEmpty()) }
        var itemQtyInput by remember(editingPackageEntry) { mutableStateOf((editingPackageEntry?.qty ?: 1).toString()) }

        AlertDialog(
            onDismissRequest = { showPackageDialog = false },
            title = {
                Text(
                    text = if (editingPackageEntry != null) "Edit Package Item" else "Add Package Item",
                    fontWeight = FontWeight.Bold,
                    color = LoopyDarkTeal
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = itemNameInput,
                        onValueChange = { itemNameInput = it },
                        label = { Text("Item Name") },
                        placeholder = { Text("e.g. Memory Card 64GB") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = itemQtyInput,
                        onValueChange = { itemQtyInput = it },
                        label = { Text("Quantity") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val cleanName = itemNameInput.trim()
                        val parsedQty = itemQtyInput.toIntOrNull()?.coerceAtLeast(1) ?: 1
                        if (cleanName.isNotEmpty()) {
                            val target = editingPackageEntry
                            if (target != null) {
                                val idx = packageContents.indexOfFirst { it.id == target.id }
                                if (idx >= 0) packageContents[idx] = target.copy(name = cleanName, qty = parsedQty)
                            } else {
                                packageContents.add(PackageContentEntry(name = cleanName, qty = parsedQty))
                            }
                        }
                        showPackageDialog = false
                    }
                ) {
                    Text("Save", fontWeight = FontWeight.Bold, color = LoopyDarkTeal)
                }
            },
            dismissButton = {
                TextButton(onClick = { showPackageDialog = false }) {
                    Text("Cancel", color = LoopyTextMuted)
                }
            }
        )
    }

    // Bottom Sheet: Add rate type
    if (showAddRateSheet) {
        var modalUnit by remember(editingRateEntry) { mutableStateOf(editingRateEntry?.unit ?: RentUnit.DAY) }
        var modalPriceText by remember(editingRateEntry) { mutableStateOf((editingRateEntry?.price ?: 120000L).toString()) }
        var modalPrimary by remember(editingRateEntry) { mutableStateOf(editingRateEntry?.isPrimary ?: true) }
        var modalDesc by remember(editingRateEntry) { mutableStateOf(editingRateEntry?.description.orEmpty()) }

        ModalBottomSheet(
            onDismissRequest = { showAddRateSheet = false },
            containerColor = Color.White
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Add rate type", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = LoopyDarkTeal)
                    IconButton(onClick = { showAddRateSheet = false }) {
                        Icon(Icons.Filled.Close, contentDescription = "Close", tint = LoopyDarkTeal)
                    }
                }

                Text("Select rate and duration", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = LoopyDarkTeal)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        RentUnit.HOUR to "hourly",
                        RentUnit.DAY to "daily",
                        RentUnit.WEEK to "weekly"
                    ).forEach { (unitOption, label) ->
                        val active = modalUnit == unitOption
                        Surface(
                            onClick = { modalUnit = unitOption },
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) LoopyMintSoft else Color.White,
                            border = BorderStroke(1.dp, if (active) LoopyDarkTeal else LoopyInputBorder),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 11.dp)) {
                                Text(label, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = LoopyDarkTeal)
                            }
                        }
                    }
                }

                Text("Rate nominal", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = LoopyDarkTeal)
                OutlinedTextField(
                    value = modalPriceText,
                    onValueChange = { modalPriceText = it },
                    leadingIcon = { Text("Rp", fontWeight = FontWeight.Bold, color = LoopyDarkTeal) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Display as primary price", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = LoopyDarkTeal)
                        Text("(on the item detail page)", fontSize = 11.sp, color = LoopyTextMuted)
                    }
                    Switch(
                        checked = modalPrimary,
                        onCheckedChange = { modalPrimary = it },
                        colors = SwitchDefaults.colors(checkedTrackColor = LoopyDarkTeal)
                    )
                }

                Text("Description (optional)", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = LoopyDarkTeal)
                OutlinedTextField(
                    value = modalDesc,
                    onValueChange = { if (it.length <= 100) modalDesc = it },
                    placeholder = { Text("Example: Daily price already includes accessories and insurance.", fontSize = 12.sp) },
                    minLines = 2,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = {
                        val parsedPrice = modalPriceText.toLongOrNull() ?: 120000L
                        if (modalPrimary) {
                            for (i in rateEntries.indices) {
                                rateEntries[i] = rateEntries[i].copy(isPrimary = false)
                            }
                        }
                        val target = editingRateEntry
                        if (target != null) {
                            val idx = rateEntries.indexOfFirst { it.id == target.id }
                            if (idx >= 0) {
                                rateEntries[idx] = target.copy(
                                    unit = modalUnit,
                                    price = parsedPrice,
                                    isPrimary = modalPrimary,
                                    description = modalDesc
                                )
                            }
                        } else {
                            rateEntries.add(
                                RateTypeEntry(
                                    unit = modalUnit,
                                    price = parsedPrice,
                                    isPrimary = modalPrimary,
                                    description = modalDesc
                                )
                            )
                        }
                        showAddRateSheet = false
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = LoopyDarkTeal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text("Save", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 15.sp)
                }
                Spacer(modifier = Modifier.height(14.dp))
            }
        }
    }

    if (activeRuleDropdown != null) {
        val options = when (activeRuleDropdown) {
            "min" -> listOf("1 hour", "1 day", "2 days", "3 days")
            "max" -> listOf("7 day", "14 day", "30 day", "No limit")
            "cancel" -> listOf("Flexible (24 hours)", "Moderate (3-7 days)", "Strict (Non-refundable)")
            "late" -> listOf("Rp 15.000 / hour", "Rp 25.000 / hour", "Rp 50.000 / hour")
            else -> listOf("Borne by renter", "Shared 50% / 50%", "Covered by deposit")
        }
        AlertDialog(
            onDismissRequest = { activeRuleDropdown = null },
            title = { Text("Select Option", fontWeight = FontWeight.Bold, color = LoopyDarkTeal) },
            text = {
                Column {
                    options.forEach { opt ->
                        TextButton(
                            onClick = {
                                when (activeRuleDropdown) {
                                    "min" -> minDurationLabel = opt
                                    "max" -> maxDurationLabel = opt
                                    "cancel" -> cancellationPolicy = opt
                                    "late" -> lateReturnPolicy = opt
                                    "damage" -> damageLiability = opt
                                }
                                activeRuleDropdown = null
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(opt, color = LoopyDarkTeal, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            },
            confirmButton = {}
        )
    }

    if (showDistanceDialog) {
        AlertDialog(
            onDismissRequest = { showDistanceDialog = false },
            title = { Text("Maximum Delivery Distance", fontWeight = FontWeight.Bold, color = LoopyDarkTeal) },
            text = {
                Column {
                    listOf("3 km", "5 km", "7 km", "10 km", "15 km").forEach { dist ->
                        TextButton(
                            onClick = {
                                maxDistanceLabel = dist
                                showDistanceDialog = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(dist, color = LoopyDarkTeal, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            },
            confirmButton = {}
        )
    }

    if (showRulesSummaryDialog) {
        AlertDialog(
            onDismissRequest = { showRulesSummaryDialog = false },
            title = { Text("Rental Rules & Policies", fontWeight = FontWeight.Bold, color = LoopyDarkTeal) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("• Minimum duration: $minDurationLabel", fontSize = 13.sp, color = LoopyTextDark)
                    Text("• Maximum duration: $maxDurationLabel", fontSize = 13.sp, color = LoopyTextDark)
                    Text("• Cancellation: $cancellationPolicy", fontSize = 13.sp, color = LoopyTextDark)
                    Text("• Late return: $lateReturnPolicy", fontSize = 13.sp, color = LoopyTextDark)
                    Text("• Liability: $damageLiability", fontSize = 13.sp, color = LoopyTextDark)
                }
            },
            confirmButton = {
                TextButton(onClick = { showRulesSummaryDialog = false }) {
                    Text("Close", fontWeight = FontWeight.Bold, color = LoopyDarkTeal)
                }
            }
        )
    }
}

@Composable
private fun PhotoThumbnailSlot(
    imagePath: String?,
    onAddClick: () -> Unit,
    onRemoveClick: () -> Unit,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val radius = if (compact) 10.dp else 14.dp
    Surface(
        onClick = onAddClick,
        shape = RoundedCornerShape(radius),
        color = Color(0xFFF2EFE7),
        border = BorderStroke(1.dp, LoopyInputBorder),
        modifier = modifier
    ) {
        if (!imagePath.isNullOrBlank()) {
            Box(modifier = Modifier.fillMaxSize()) {
                RentalItemImage(
                    imageResName = "cam_fujifilm_xt30",
                    imagePath = imagePath,
                    contentDescription = "Uploaded Photo",
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(3.dp)
                        .size(if (compact) 15.dp else 20.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.6f))
                        .clickable { onRemoveClick() }
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Remove Photo",
                        tint = Color.White,
                        modifier = Modifier.size(if (compact) 10.dp else 13.dp)
                    )
                }
            }
        } else {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = "Empty Photo Slot",
                    tint = LoopyTextMuted.copy(alpha = 0.5f),
                    modifier = Modifier.size(if (compact) 14.dp else 20.dp)
                )
            }
        }
    }
}

@Composable
private fun RequiredFieldLabel(label: String, required: Boolean) {
    Text(
        text = buildAnnotatedString {
            withStyle(style = SpanStyle(color = LoopyDarkTeal, fontWeight = FontWeight.Bold)) {
                append(label)
            }
            if (required) {
                withStyle(style = SpanStyle(color = LoopyDarkTeal, fontWeight = FontWeight.Bold)) {
                    append(" *")
                }
            }
        },
        fontSize = 13.sp
    )
}

@Composable
private fun FigmaDropdownBox(
    value: String,
    placeholder: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = Color.White,
        border = BorderStroke(1.dp, LoopyInputBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = value.ifBlank { placeholder },
                fontSize = 13.sp,
                color = if (value.isBlank()) LoopyTextMuted else LoopyDarkTeal,
                fontWeight = if (value.isBlank()) FontWeight.Normal else FontWeight.SemiBold
            )
            Icon(
                imageVector = Icons.Filled.KeyboardArrowDown,
                contentDescription = null,
                tint = LoopyTextMuted,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun SpecDropdownField(
    label: String,
    value: String,
    onClick: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = LoopyTealMedium
        )
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(12.dp),
            color = Color.White,
            border = BorderStroke(1.dp, LoopyInputBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 13.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = value,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = LoopyDarkTeal
                )
                Icon(
                    imageVector = Icons.Filled.KeyboardArrowDown,
                    contentDescription = null,
                    tint = LoopyTextMuted,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun StepSectionHeader(title: String, subtitle: String) {
    Column {
        Text(title, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = LoopyDarkTeal)
        Spacer(modifier = Modifier.height(3.dp))
        Text(subtitle, fontSize = 12.sp, color = LoopyTextMuted, lineHeight = 17.sp)
        Spacer(modifier = Modifier.height(10.dp))
        HorizontalDivider(color = LoopyInputBorder)
    }
}

@Composable
private fun RuleSimpleDropdown(label: String, value: String, onClick: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = LoopyDarkTeal)
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(14.dp),
            color = Color.White,
            border = BorderStroke(1.dp, LoopyInputBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(value, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = LoopyDarkTeal)
                Text("⌄", fontSize = 16.sp, color = LoopyDarkTeal)
            }
        }
    }
}

@Composable
private fun RuleDetailCard(label: String, value: String, helperText: String, onClick: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = LoopyDarkTeal)
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(14.dp),
            color = Color.White,
            border = BorderStroke(1.dp, LoopyInputBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(value, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = LoopyDarkTeal)
                    Text("⌄", fontSize = 16.sp, color = LoopyDarkTeal)
                }
                HorizontalDivider(color = LoopyInputBorder)
                Text(helperText, fontSize = 11.sp, color = LoopyTextMuted, lineHeight = 16.sp)
            }
        }
    }
}

@Composable
private fun ReviewColonRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(label, fontSize = 12.sp, color = LoopyTextMuted, modifier = Modifier.weight(0.45f))
        Text(":", fontSize = 12.sp, color = LoopyTextMuted, modifier = Modifier.width(12.dp))
        Text(value, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = LoopyDarkTeal, modifier = Modifier.weight(0.55f))
    }
}