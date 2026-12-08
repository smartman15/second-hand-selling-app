package com.example.mtsaol.ui.screens.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mtsaol.ui.components.OsmLocationPickerDialog
import com.example.mtsaol.ui.theme.LoopyBgCream
import com.example.mtsaol.ui.theme.LoopyDarkTeal
import com.example.mtsaol.ui.theme.LoopyInputBorder
import com.example.mtsaol.ui.theme.LoopyMintBorder
import com.example.mtsaol.ui.theme.LoopyMintSoft
import com.example.mtsaol.ui.theme.LoopyTealMedium
import com.example.mtsaol.ui.theme.LoopyTextBody
import com.example.mtsaol.ui.theme.LoopyTextDark
import com.example.mtsaol.ui.theme.LoopyTextMuted

data class CustomerThread(
    val id: String,
    val customerName: String,
    val initials: String,
    val itemTitle: String,
    val timeLabel: String,
    val unreadCount: Int,
    val messages: MutableList<Pair<Boolean, String>>, // true = buyer/me, false = owner (simulasi)
    val itemId: String = "",
    val ownerId: String = ""
)

object DemoChatStore {
    val threads = androidx.compose.runtime.mutableStateListOf(
        CustomerThread(
            id = "c1",
            customerName = "Rina Wijaya",
            initials = "RW",
            itemTitle = "Fujifilm X-T30 II Mirrorless",
            timeLabel = "10:42",
            unreadCount = 0,
            messages = androidx.compose.runtime.mutableStateListOf(
                false to "Halo! Barang tersedia untuk Self Pickup."
            ),
            itemId = "22222222-2222-4222-8222-222222222201",
            ownerId = "11111111-1111-4111-8111-111111111101"
        )
    )

    fun openOrCreateThread(
        itemId: String,
        ownerId: String,
        ownerName: String,
        itemTitle: String
    ): CustomerThread {
        val existing = threads.find { it.itemId == itemId && it.ownerId == ownerId }
        if (existing != null) return existing

        val initials = ownerName.trim().split(" ").take(2)
            .mapNotNull { it.firstOrNull()?.uppercaseChar() }
            .joinToString("")
            .ifEmpty { "OW" }

        val created = CustomerThread(
            id = "chat_${itemId.take(8)}_${ownerId.take(8)}",
            customerName = ownerName.ifBlank { "Owner Loopy" },
            initials = initials,
            itemTitle = itemTitle,
            timeLabel = "Baru saja",
            unreadCount = 0,
            messages = androidx.compose.runtime.mutableStateListOf(
                false to "Halo! Silakan tanyakan detail atau jadwal Self Pickup untuk $itemTitle."
            ),
            itemId = itemId,
            ownerId = ownerId
        )
        threads.add(0, created)
        return created
    }
}

@Composable
fun CustomerChatListScreen(
    initialThreadId: String? = null,
    onBack: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var activeThread by remember(initialThreadId) {
        mutableStateOf(
            if (initialThreadId != null) DemoChatStore.threads.find { it.id == initialThreadId } else null
        )
    }
    var replyText by remember { mutableStateOf("") }

    val threads = DemoChatStore.threads

    // Jika sedang membuka ruang obrolan dengan salah satu customer
    val opened = activeThread
    if (opened != null) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(LoopyBgCream)
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Header Chat Room
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { activeThread = null }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = LoopyDarkTeal)
                }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(LoopyDarkTeal),
                    contentAlignment = Alignment.Center
                ) {
                    Text(opened.initials, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(opened.customerName, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = LoopyDarkTeal)
                    Text("Inquiring: ${opened.itemTitle}", fontSize = 11.sp, color = LoopyTealMedium)
                }
            }

            // Daftar Pesan
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(opened.messages) { (isOwner, msg) ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (isOwner) Arrangement.End else Arrangement.Start
                    ) {
                        Surface(
                            shape = RoundedCornerShape(
                                topStart = 16.dp,
                                topEnd = 16.dp,
                                bottomStart = if (isOwner) 16.dp else 4.dp,
                                bottomEnd = if (isOwner) 4.dp else 16.dp
                            ),
                            color = if (isOwner) LoopyDarkTeal else Color.White,
                            border = if (isOwner) null else BorderStroke(1.dp, LoopyInputBorder),
                            modifier = Modifier.fillMaxWidth(0.78f)
                        ) {
                            Text(
                                text = msg,
                                fontSize = 13.sp,
                                color = if (isOwner) Color.White else LoopyTextDark,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }

            // Input Balas Chat
            Surface(color = Color.White, shadowElevation = 8.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    var showMeetupMapDialog by remember { mutableStateOf(false) }

                    if (showMeetupMapDialog) {
                        OsmLocationPickerDialog(
                            title = "Pilih Lokasi Meetup",
                            onDismiss = { showMeetupMapDialog = false },
                            onConfirm = { address, lat, lon ->
                                showMeetupMapDialog = false
                                opened.messages.add(
                                    true to "📍 Meetup Proposal: $address (${"%.5f".format(lat)}, ${"%.5f".format(lon)})"
                                )
                            }
                        )
                    }

                    IconButton(onClick = { showMeetupMapDialog = true }) {
                        Icon(Icons.Outlined.LocationOn, contentDescription = "Pilih Lokasi Meetup", tint = LoopyDarkTeal)
                    }

                    OutlinedTextField(
                        value = replyText,
                        onValueChange = { replyText = it },
                        placeholder = { Text("Reply to ${opened.customerName}...", fontSize = 13.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = CircleShape,
                        color = LoopyDarkTeal,
                        modifier = Modifier
                            .size(46.dp)
                            .clickable {
                                if (replyText.isNotBlank()) {
                                    opened.messages.add(true to replyText.trim())
                                    replyText = ""
                                }
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = Color.White, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }
        return
    }

    // Halaman Daftar Chat Customer
    val filteredThreads = remember(threads, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) threads else threads.filter {
            it.customerName.lowercase().contains(q) || it.itemTitle.lowercase().contains(q)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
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
                    .size(42.dp)
                    .align(Alignment.CenterStart)
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = LoopyDarkTeal)
                }
            }

            Text(
                text = "Customer Chats",
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                color = LoopyDarkTeal,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search customer or item...", fontSize = 13.sp, color = LoopyTextMuted) },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = LoopyTextMuted) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White,
                focusedBorderColor = LoopyDarkTeal,
                unfocusedBorderColor = LoopyInputBorder
            ),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(14.dp))

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(filteredThreads, key = { it.id }) { thread ->
                val lastMessage = thread.messages.lastOrNull()?.second.orEmpty()
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, LoopyInputBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { activeThread = thread }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .background(LoopyDarkTeal),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(thread.initials, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(thread.customerName, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = LoopyDarkTeal)
                                Text(thread.timeLabel, fontSize = 11.sp, color = LoopyTextMuted)
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = LoopyMintSoft,
                                border = BorderStroke(1.dp, LoopyMintBorder)
                            ) {
                                Text(
                                    text = thread.itemTitle,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = LoopyDarkTeal,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = lastMessage,
                                fontSize = 12.sp,
                                color = LoopyTextBody,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (thread.unreadCount > 0) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(LoopyTealMedium),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("${thread.unreadCount}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            }
                        }
                    }
                }
            }
        }
    }
}